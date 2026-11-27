package com.tileyou.launcher.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Clear and frosted home backgrounds painted by the launcher.
 * The system blur behind the window turns itself off whenever another window
 * appears, which flashes the sharp wallpaper. Android also refuses to hand a
 * launcher the current wallpaper file, so the picture is the one chosen here.
 * Choosing one here writes the same picture to the home and lock screens.
 */
class WallpaperBackdrop(context: Context) {
    private val app = context.applicationContext
    private val source = File(app.filesDir, "wallpaper-source")
    private val idFile = File(app.filesDir, "wallpaper-source.id")
    private val incoming = File(app.filesDir, "wallpaper-incoming")
    private val gate = Mutex()
    private val imageState = MutableStateFlow<ImageBitmap?>(null)
    private val softState = MutableStateFlow<ImageBitmap?>(null)
    private var applying = false
    private var ownChange = false
    private var shownId: Int? = null
    private var listener: WallpaperManager.OnColorsChangedListener? = null

    val image: StateFlow<ImageBitmap?> = imageState
    val blurred: StateFlow<ImageBitmap?> = softState

    fun start(scope: CoroutineScope) {
        app.cacheDir.listFiles()?.forEach { old ->
            if (old.name.startsWith("frosted-")) old.delete()
        }
        scope.launch(Dispatchers.IO) { ensureWallpaper() }
        val manager = WallpaperManager.getInstance(app)
        val colorsListener = WallpaperManager.OnColorsChangedListener { _, which ->
            if (which == 0 || which and (WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK) != 0) {
                scope.launch(Dispatchers.IO) { ensureWallpaper() }
            }
        }
        listener = colorsListener
        manager.addOnColorsChangedListener(colorsListener, Handler(Looper.getMainLooper()))
    }

    fun stop() {
        val colorsListener = listener ?: return
        listener = null
        WallpaperManager.getInstance(app).removeOnColorsChangedListener(colorsListener)
    }

    /** Copy immediately. The photo-picker grant can end when this call returns. */
    fun import(uri: Uri, scope: CoroutineScope) {
        val copied = runCatching {
            app.contentResolver.openInputStream(uri)?.use { input ->
                incoming.outputStream().use { input.copyTo(it) }
            } != null
        }.getOrDefault(false)
        if (!copied) return
        scope.launch(Dispatchers.IO) { publishIncoming() }
    }

    private suspend fun ensureWallpaper() {
        gate.withLock {
            if (applying) return
            if (ownChange) {
                ownChange = false
                currentWallpaperId()?.let {
                    idFile.writeText(it.toString())
                    shownId = it
                }
                if (imageState.value == null) decode(source)?.let { publishBitmaps(it) }
                return
            }
            if (source.exists()) {
                val stored = readId()
                val current = currentWallpaperId()
                if (stored != null && current != null && stored != current) {
                    source.delete()
                    idFile.delete()
                    imageState.value = null
                    softState.value = null
                    shownId = null
                } else {
                    if (imageState.value == null) decode(source)?.let { publishBitmaps(it) }
                    shownId = stored
                    return
                }
            }
            val id = currentWallpaperId()
            if (imageState.value != null && id != null && id == shownId) return
            val bitmap = readSystemWallpaper() ?: return
            publishBitmaps(bitmap)
            shownId = id
        }
    }

    private suspend fun publishIncoming() {
        gate.withLock { applying = true }
        val bitmap = runCatching { decode(incoming) }.getOrNull()
        if (bitmap == null) {
            incoming.delete()
            gate.withLock { applying = false }
            return
        }
        publishBitmaps(bitmap)
        gate.withLock {
            try {
                ownChange = true
                if (source.exists()) source.delete()
                if (!incoming.renameTo(source)) {
                    incoming.copyTo(source, overwrite = true)
                    incoming.delete()
                }
                val manager = WallpaperManager.getInstance(app)
                applyToHomeAndLock(manager)
                currentWallpaperId()?.let {
                    idFile.writeText(it.toString())
                    shownId = it
                }
            } finally {
                applying = false
            }
        }
    }

    private fun publishBitmaps(bitmap: Bitmap) {
        val fitted = bitmap.fit(MAX_EDGE)
        softState.value = fitted.softened().asImageBitmap()
        imageState.value = fitted.asImageBitmap()
    }

    /** The system wallpaper screen shows the same picture on the home and lock screens. */
    private fun applyToHomeAndLock(manager: WallpaperManager) {
        val both = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        val combined = runCatching {
            source.inputStream().use { stream ->
                manager.setStream(stream, null, true, both)
            }
        }
        if (combined.isSuccess) return
        Log.w(TAG, "set home and lock wallpaper", combined.exceptionOrNull())
        runCatching {
            source.inputStream().use { stream ->
                manager.setStream(stream, null, true, WallpaperManager.FLAG_SYSTEM)
            }
        }.onFailure { Log.w(TAG, "set home wallpaper", it) }
        runCatching {
            source.inputStream().use { stream ->
                manager.setStream(stream, null, true, WallpaperManager.FLAG_LOCK)
            }
        }.onFailure { Log.w(TAG, "set lock wallpaper", it) }
    }

    private fun readSystemWallpaper(): Bitmap? {
        val manager = WallpaperManager.getInstance(app)
        val fromFile = runCatching {
            manager.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { descriptor ->
                BitmapFactory.decodeFileDescriptor(descriptor.fileDescriptor)
            }
        }.onFailure { Log.w(TAG, "wallpaper file", it) }.getOrNull()
        if (fromFile != null) return fromFile.software()
        val drawable = runCatching { manager.drawable }
            .onFailure { Log.w(TAG, "wallpaper drawable", it) }
            .getOrNull() ?: return null
        return drawable.toSoftwareBitmap()
    }

    private fun readId(): Int? = idFile.takeIf { it.exists() }?.readText()?.trim()?.toIntOrNull()

    private fun currentWallpaperId(): Int? =
        runCatching { WallpaperManager.getInstance(app).getWallpaperId(WallpaperManager.FLAG_SYSTEM) }
            .getOrNull()
            ?.takeIf { it >= 0 }
}

@Composable
fun LauncherBackdrop(
    style: BackgroundStyle,
    solid: Color,
    image: ImageBitmap?,
    blurred: ImageBitmap?
) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        when {
            style.kind == BackgroundKind.SOLID -> Box(Modifier.fillMaxSize().background(solid))
            style.kind == BackgroundKind.WALLPAPER && style.blur -> {
                val picture = blurred ?: image
                if (picture != null) {
                    val radius = with(LocalDensity.current) { 28.dp.toPx() }
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            if (blurred == null) {
                                renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                        }
                    ) {
                        Image(
                            bitmap = picture,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Box(Modifier.fillMaxSize().background(scheme.background.copy(alpha = 0.34f)))
                }
            }
            image != null -> Image(
                bitmap = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

private fun decode(file: File): Bitmap? {
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE) sample *= 2
    val decoded = BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sample }
    ) ?: return null
    return rotate(file, decoded).fit(MAX_EDGE)
}

private fun rotate(file: File, bitmap: Bitmap): Bitmap {
    val degrees = runCatching {
        when (ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }.getOrDefault(0)
    if (degrees == 0) return bitmap
    val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated != bitmap) bitmap.recycle()
    return rotated
}

private fun Bitmap.software(): Bitmap =
    if (config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false) else this

private fun Drawable.toSoftwareBitmap(): Bitmap? {
    val existing = (this as? BitmapDrawable)?.bitmap?.software()
    if (existing != null) return existing
    val width = intrinsicWidth.takeIf { it > 0 } ?: return null
    val height = intrinsicHeight.takeIf { it > 0 } ?: return null
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, width, height)
    draw(canvas)
    return bitmap
}

/** Shrink and scale back up so the wallpaper is visibly soft without a window blur flag. */
private fun Bitmap.softened(): Bitmap {
    val longest = max(width, height).coerceAtLeast(1)
    val scale = 72f / longest
    val w = (width * scale).roundToInt().coerceAtLeast(1)
    val h = (height * scale).roundToInt().coerceAtLeast(1)
    val small = Bitmap.createScaledBitmap(this, w, h, true)
    val large = Bitmap.createScaledBitmap(small, width, height, true)
    if (small != large) small.recycle()
    return large
}

private fun Bitmap.fit(maxEdge: Int): Bitmap {
    val edge = max(width, height)
    if (edge <= maxEdge) return this
    val scale = maxEdge.toFloat() / edge
    val fitted = Bitmap.createScaledBitmap(
        this,
        (width * scale).roundToInt().coerceAtLeast(1),
        (height * scale).roundToInt().coerceAtLeast(1),
        true
    )
    if (fitted != this) recycle()
    return fitted
}

private const val MAX_EDGE = 2400
private const val TAG = "TileYou"
