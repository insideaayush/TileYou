package com.tileyou.launcher.live

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.CallLog
import android.provider.MediaStore
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.util.Size
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NowPlaying(
    val packageName: String,
    val title: String,
    val artist: String,
    val playing: Boolean,
    val art: ImageBitmap?
)

data class MissedCalls(val count: Int, val name: String?)

data class NextEvent(val title: String, val whenLabel: String, val count: Int)

data class MessagePeek(val ownerPackage: String?, val from: String, val text: String, val count: Int)

/** Process-wide live data for the system tiles. */
object LiveCenter {
    val music: StateFlow<NowPlaying?> get() = musicState
    val missed: StateFlow<MissedCalls?> get() = missedState
    val event: StateFlow<NextEvent?> get() = eventState
    val message: StateFlow<MessagePeek?> get() = messageState
    val photo: StateFlow<ImageBitmap?> get() = photoState

    private val musicState = MutableStateFlow<NowPlaying?>(null)
    private val missedState = MutableStateFlow<MissedCalls?>(null)
    private val eventState = MutableStateFlow<NextEvent?>(null)
    private val messageState = MutableStateFlow<MessagePeek?>(null)
    private val photoState = MutableStateFlow<ImageBitmap?>(null)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val main = Handler(Looper.getMainLooper())
    private var started = false
    private var appContext: Context? = null
    private var refreshJob: Job? = null
    private var listener: NotificationListenerService? = null
    private var sessions: MediaSessionManager? = null
    private val sessionCallbacks = mutableListOf<Pair<MediaController, MediaController.Callback>>()
    private var activeControllers: List<MediaController> = emptyList()
    private var notificationPeek: MessagePeek? = null
    private var smsPeek: MessagePeek? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        watch(list.orEmpty())
    }

    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        appContext = app
        val resolver = app.contentResolver
        val observer = object : ContentObserver(main) {
            override fun onChange(selfChange: Boolean) {
                schedule(app)
            }
        }
        runCatching { resolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, observer) }
        runCatching { resolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer) }
        runCatching { resolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer) }
        runCatching { resolver.registerContentObserver(Uri.parse("content://sms"), true, observer) }
        schedule(app)
        scope.launch {
            while (true) {
                delay(60_000)
                schedule(app)
            }
        }
    }

    fun refresh(context: Context) {
        schedule(context.applicationContext)
    }

    fun photosPermission(): String = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    fun uses(context: Context, permission: String): Boolean = usable(context, permission)

    fun usesNotifications(context: Context): Boolean =
        listenerEnabled(context) && !prefs(context).getBoolean(DISABLED_LISTENER, false)

    fun hasChosenPhoto(context: Context): Boolean =
        !prefs(context).getString(PHOTO_URI, null).isNullOrBlank()

    fun setRuntimeEnabled(context: Context, permission: String, enabled: Boolean) {
        prefs(context).edit().putBoolean(disabledKey(permission), !enabled).apply()
        refresh(context)
    }

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(DISABLED_LISTENER, !enabled).apply()
        if (!enabled) {
            musicState.value = null
            notificationPeek = null
            publishMessage()
        } else {
            listener?.let { publishNotifications(it) }
            if (activeControllers.isNotEmpty()) publishMusic(activeControllers)
        }
    }

    fun setChosenPhoto(context: Context, uri: Uri?) {
        if (uri == null) return
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        prefs(context).edit().putString(PHOTO_URI, uri.toString()).apply()
        refresh(context)
    }

    fun clearChosenPhoto(context: Context) {
        val existing = prefs(context).getString(PHOTO_URI, null)
        if (existing != null) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(existing),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        prefs(context).edit().remove(PHOTO_URI).apply()
        refresh(context)
    }

    fun notificationSettingsIntent(context: Context): Intent {
        val component = ComponentName(context, TileListenerService::class.java).flattenToString()
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun missingPermissions(context: Context, packages: Collection<String>): List<String> {
        val kinds = packages.mapNotNull { liveKind(it) }.toSet()
        val wants = mutableListOf<String>()
        if (LiveKind.CALENDAR in kinds) wants += Manifest.permission.READ_CALENDAR
        if (LiveKind.PHONE in kinds) wants += Manifest.permission.READ_CALL_LOG
        if (LiveKind.MESSAGES in kinds) wants += Manifest.permission.READ_SMS
        if (LiveKind.PHOTOS in kinds) {
            wants += if (Build.VERSION.SDK_INT >= 33) {
                Manifest.permission.READ_MEDIA_IMAGES
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
        }
        return wants.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
    }

    fun wantsListener(packages: Collection<String>): Boolean =
        packages.any { liveKind(it) == LiveKind.MUSIC || liveKind(it) == LiveKind.MESSAGES }

    fun listenerEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        return flat.contains(context.packageName)
    }

    fun attachListener(service: NotificationListenerService) {
        listener = service
        val manager = service.getSystemService(MediaSessionManager::class.java) ?: return
        val component = ComponentName(service, TileListenerService::class.java)
        runCatching { sessions?.removeOnActiveSessionsChangedListener(sessionsListener) }
        sessions = manager
        runCatching {
            manager.addOnActiveSessionsChangedListener(sessionsListener, component, main)
            watch(manager.getActiveSessions(component))
        }
        publishNotifications(service)
    }

    fun detachListener() {
        runCatching { sessions?.removeOnActiveSessionsChangedListener(sessionsListener) }
        activeControllers = emptyList()
        clearControllers()
        sessions = null
        listener = null
        notificationPeek = null
        musicState.value = null
        publishMessage()
    }

    fun onNotificationsChanged() {
        listener?.let { publishNotifications(it) }
    }

    fun toggle(packageName: String) = transport(packageName) { controls ->
        val playing = activeControllers.find { it.packageName == packageName }
            ?.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) controls.pause() else controls.play()
    }

    fun skip(packageName: String, next: Boolean) = transport(packageName) { controls ->
        if (next) controls.skipToNext() else controls.skipToPrevious()
    }

    private fun transport(packageName: String, block: (android.media.session.MediaController.TransportControls) -> Unit) {
        val controller = activeControllers.find { it.packageName == packageName } ?: return
        runCatching { block(controller.transportControls) }
    }

    private fun schedule(context: Context) {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            delay(200)
            withContext(Dispatchers.IO) {
                eventState.value = queryEvent(context)
                missedState.value = queryMissed(context)
                photoState.value = queryPhoto(context)
                smsPeek = querySms(context)
            }
            publishMessage()
        }
    }

    private fun watch(controllers: List<MediaController>) {
        activeControllers = controllers
        clearControllers()
        controllers.forEach { controller ->
            val callback = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) = publishMusic(controllers)
                override fun onPlaybackStateChanged(state: PlaybackState?) = publishMusic(controllers)
            }
            controller.registerCallback(callback, main)
            sessionCallbacks += controller to callback
        }
        publishMusic(controllers)
    }

    private fun clearControllers() {
        sessionCallbacks.forEach { (controller, callback) ->
            runCatching { controller.unregisterCallback(callback) }
        }
        sessionCallbacks.clear()
    }

    private fun publishMusic(controllers: List<MediaController>) {
        val context = appContext
        if (context != null && prefs(context).getBoolean(DISABLED_LISTENER, false)) {
            musicState.value = null
            return
        }
        val chosen = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()
        musicState.value = chosen?.let { runCatching { it.toNowPlaying() }.getOrNull() }
    }

    private fun publishNotifications(service: NotificationListenerService) {
        val context = appContext
        if (context != null && prefs(context).getBoolean(DISABLED_LISTENER, false)) {
            notificationPeek = null
            publishMessage()
            return
        }
        val notes = runCatching { service.activeNotifications }.getOrNull().orEmpty().filter { sbn ->
            val category = sbn.notification.category
            category == android.app.Notification.CATEGORY_MESSAGE || isMessagePackage(sbn.packageName)
        }
        val sbn = notes.lastOrNull { note ->
            note.notification.extras.getCharSequence(NotificationCompat.EXTRA_TITLE)?.isNotBlank() == true
        }
        notificationPeek = sbn?.let { posted ->
            val extras = posted.notification.extras
            val title = extras.getCharSequence(NotificationCompat.EXTRA_TITLE)?.toString().orEmpty()
            val text = extras.getCharSequence(NotificationCompat.EXTRA_TEXT)?.toString().orEmpty()
            val count = notes.count { it.packageName == posted.packageName }.coerceAtLeast(1)
            MessagePeek(posted.packageName, title, text, count)
        }
        publishMessage()
    }

    private fun publishMessage() {
        val note = notificationPeek
        val sms = smsPeek
        messageState.value = when {
            note != null && sms != null -> note.copy(count = maxOf(note.count, sms.count))
            else -> note ?: sms
        }
    }
}

private fun MediaController.toNowPlaying(): NowPlaying? {
    val data = metadata ?: return null
    val title = data.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: return null
    val artist = data.getString(MediaMetadata.METADATA_KEY_ARTIST)
        ?: data.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
    val playing = playbackState?.state == PlaybackState.STATE_PLAYING
    val raw = runCatching { data.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) }.getOrNull()
        ?: runCatching { data.getBitmap(MediaMetadata.METADATA_KEY_ART) }.getOrNull()
    return NowPlaying(packageName, title, artist, playing, raw?.let { runCatching { it.asTileArt() }.getOrNull() })
}

private fun Bitmap.asTileArt(max: Int = 512): ImageBitmap {
    val software = if (config == Bitmap.Config.HARDWARE) {
        copy(Bitmap.Config.ARGB_8888, false)
    } else {
        this
    }
    val longest = maxOf(software.width, software.height).coerceAtLeast(1)
    val scaled = if (longest <= max) {
        software.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        val scale = max.toFloat() / longest
        Bitmap.createScaledBitmap(
            software,
            (software.width * scale).toInt().coerceAtLeast(1),
            (software.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }
    return scaled.asImageBitmap()
}

private const val PREFS = "tileyou_live"
private const val DISABLED_LISTENER = "disabled_listener"
private const val PHOTO_URI = "photo_uri"

private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

private fun disabledKey(permission: String) = "disabled_$permission"

private fun granted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun usable(context: Context, permission: String): Boolean =
    granted(context, permission) && !prefs(context).getBoolean(disabledKey(permission), false)

private fun queryEvent(context: Context): NextEvent? {
    if (!usable(context, Manifest.permission.READ_CALENDAR)) return null
    val zone = ZoneId.systemDefault()
    val start = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
    val end = start + 14L * 24 * 60 * 60 * 1000
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
        android.content.ContentUris.appendId(it, start)
        android.content.ContentUris.appendId(it, end)
    }.build()
    val cursor = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Events.ALL_DAY
            ),
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC"
        )
    }.getOrNull() ?: return null
    val now = System.currentTimeMillis()
    val today = LocalDate.now(zone)
    cursor.use {
        if (!it.moveToFirst()) return null
        val titleIdx = it.getColumnIndex(CalendarContract.Instances.TITLE)
        val beginIdx = it.getColumnIndex(CalendarContract.Instances.BEGIN)
        val endIdx = it.getColumnIndex(CalendarContract.Instances.END)
        val allDayIdx = it.getColumnIndex(CalendarContract.Events.ALL_DAY)
        var count = 0
        var chosen: NextEvent? = null
        do {
            if (beginIdx < 0) continue
            val begin = it.getLong(beginIdx)
            val finish = if (endIdx >= 0) it.getLong(endIdx) else begin
            val allDay = allDayIdx >= 0 && it.getInt(allDayIdx) == 1
            if (!allDay && finish < now) continue
            if (allDay) {
                val day = Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
                if (day.isBefore(today)) continue
            }
            val title = if (titleIdx >= 0) it.getString(titleIdx).orEmpty() else ""
            if (title.isBlank()) continue
            val eventDay = if (allDay) {
                Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
            } else {
                Instant.ofEpochMilli(begin).atZone(zone).toLocalDate()
            }
            if (eventDay == today) count++
            if (chosen == null) chosen = NextEvent(title, eventWhen(begin, allDay, zone, today), 0)
        } while (it.moveToNext())
        return chosen?.copy(count = count)
    }
}

private fun eventWhen(begin: Long, allDay: Boolean, zone: ZoneId, today: LocalDate): String {
    val date = if (allDay) {
        Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
    } else {
        Instant.ofEpochMilli(begin).atZone(zone).toLocalDate()
    }
    val day = when (date) {
        today -> "today"
        today.plusDays(1) -> "tomorrow"
        else -> date.format(DateTimeFormatter.ofPattern("EEE"))
    }
    if (allDay) return day
    val time = Instant.ofEpochMilli(begin).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm"))
    return "$day $time"
}

private fun queryMissed(context: Context): MissedCalls? {
    if (!usable(context, Manifest.permission.READ_CALL_LOG)) return null
    val cursor = runCatching {
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER),
            "${CallLog.Calls.TYPE}=? AND ${CallLog.Calls.NEW}=?",
            arrayOf(CallLog.Calls.MISSED_TYPE.toString(), "1"),
            "${CallLog.Calls.DATE} DESC"
        )
    }.getOrNull() ?: return null
    cursor.use {
        if (!it.moveToFirst()) return null
        val nameIdx = it.getColumnIndex(CallLog.Calls.CACHED_NAME)
        val numberIdx = it.getColumnIndex(CallLog.Calls.NUMBER)
        val name = (if (nameIdx >= 0) it.getString(nameIdx) else null)
            ?.takeIf { value -> value.isNotBlank() }
            ?: (if (numberIdx >= 0) it.getString(numberIdx) else null)
        return MissedCalls(it.count, name)
    }
}

private fun querySms(context: Context): MessagePeek? {
    if (!usable(context, Manifest.permission.READ_SMS)) return null
    val cursor = runCatching {
        context.contentResolver.query(
            Uri.parse("content://sms/inbox"),
            arrayOf("address", "body"),
            "read=0",
            null,
            "date DESC"
        )
    }.getOrNull() ?: return null
    cursor.use {
        if (!it.moveToFirst()) return null
        val fromIdx = it.getColumnIndex("address")
        val bodyIdx = it.getColumnIndex("body")
        val from = if (fromIdx >= 0) it.getString(fromIdx).orEmpty() else ""
        val body = if (bodyIdx >= 0) it.getString(bodyIdx).orEmpty() else ""
        if (from.isBlank() && body.isBlank()) return null
        return MessagePeek(ownerPackage = null, from = from.ifBlank { "message" }, text = body, count = it.count)
    }
}

private fun queryPhoto(context: Context): ImageBitmap? {
    chosenPhotoUri(context)?.let { uri ->
        decodePhoto(context, uri)?.let { return it }
    }
    if (!usable(context, LiveCenter.photosPermission())) return null
    val cursor = runCatching {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )
    }.getOrNull() ?: return null
    val uri = cursor.use {
        if (!it.moveToFirst()) return null
        val id = it.getLong(it.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
        android.content.ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
    }
    val bitmap = runCatching {
        context.contentResolver.loadThumbnail(uri, Size(1080, 1080), null)
    }.getOrNull() ?: return null
    return runCatching { bitmap.asTileArt(1080) }.getOrNull()
}

private fun chosenPhotoUri(context: Context): Uri? =
    prefs(context).getString(PHOTO_URI, null)?.takeIf { it.isNotBlank() }?.let(Uri::parse)

private fun decodePhoto(context: Context, uri: Uri): ImageBitmap? {
    val bitmap = runCatching {
        val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
        android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = maxOf(info.size.width, info.size.height).coerceAtLeast(1)
            val max = 1080
            if (longest > max) {
                val scale = max.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
        }
    }.getOrNull() ?: return null
    return runCatching { bitmap.asTileArt(1080) }.getOrNull()
}
