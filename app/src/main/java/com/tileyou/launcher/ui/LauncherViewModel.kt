package com.tileyou.launcher.ui

import android.app.Application
import android.content.Intent
import android.content.pm.LauncherApps
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.data.AppShortcut
import com.tileyou.launcher.data.AppsRepository
import com.tileyou.launcher.data.PinnedTilesStore
import com.tileyou.launcher.data.ShortcutRepository
import com.tileyou.launcher.data.PrefsStore
import com.tileyou.launcher.live.LiveCenter
import com.tileyou.launcher.live.LiveKind
import com.tileyou.launcher.live.liveKind
import com.tileyou.launcher.model.DefaultMidColumns
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.model.tileId
import com.tileyou.launcher.ui.theme.BackgroundKind
import com.tileyou.launcher.ui.theme.BackgroundStyle
import com.tileyou.launcher.ui.theme.WallpaperBackdrop
import com.tileyou.launcher.ui.theme.DarkMode
import com.tileyou.launcher.ui.theme.DefaultCustomTileColors
import com.tileyou.launcher.ui.theme.TileFill
import com.tileyou.launcher.ui.theme.IconScaleDefault
import com.tileyou.launcher.ui.theme.IconScaleMax
import com.tileyou.launcher.ui.theme.IconScaleMin
import com.tileyou.launcher.ui.theme.SystemTheme
import com.tileyou.launcher.ui.theme.TileTheme
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private companion object {
        val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val systemWrite = Any()
    }

    private val appsRepository = AppsRepository(application)
    private val shortcutRepository = ShortcutRepository(application)
    private val store = PinnedTilesStore(application)
    private val prefs = PrefsStore(application)
    private val shortcutGate = Mutex()
    private var shortcutCallback: LauncherApps.Callback? = null

    val allApps: List<AppInfo> = appsRepository.loadApps()
    val shortcuts = MutableStateFlow<Map<String, List<AppShortcut>>>(emptyMap())

    private val tiles = MutableStateFlow<List<Tile>>(emptyList())

    val homeTiles: StateFlow<List<HomeTile>> = combine(tiles, shortcuts) { list, actions ->
        list.map { tile ->
            val shortcut = tile.shortcutId?.let { id ->
                actions[tile.packageName]?.firstOrNull { it.id == id }
                    ?: AppShortcut(
                        packageName = tile.packageName,
                        id = id,
                        label = tile.shortcutLabel.orEmpty().ifBlank { id },
                        icon = null
                    )
            }
            HomeTile(tile, allApps.firstOrNull { it.packageName == tile.packageName }, shortcut)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unpinnedApps: StateFlow<List<AppInfo>> = tiles
        .map { pinned ->
            allApps.filter { app ->
                pinned.none { it.packageName == app.packageName && it.shortcutId == null }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, allApps)

    val isEditMode = MutableStateFlow(false)

    val shape: StateFlow<TileShape> = prefs.shape.stateIn(viewModelScope, SharingStarted.Eagerly, TileShape.ROUND)
    val darkMode: StateFlow<DarkMode> = prefs.darkMode.stateIn(viewModelScope, SharingStarted.Eagerly, DarkMode.SYSTEM)
    val liveTiles: StateFlow<Boolean> = prefs.liveTiles.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    private val backgroundState = MutableStateFlow(BackgroundStyle())
    val background: StateFlow<BackgroundStyle> = backgroundState
    private var backgroundTouched = false
    private var backgroundSave: Job? = null
    private val backdrop = WallpaperBackdrop(application)
    val wallpaperImage = backdrop.image
    val wallpaperBlurred = backdrop.blurred
    private val themeState = MutableStateFlow(TileTheme.SYSTEM)
    val theme: StateFlow<TileTheme> = themeState
    private var themeTouched = false
    private val tileFillState = MutableStateFlow(TileFill.THEME)
    val tileFill: StateFlow<TileFill> = tileFillState
    private var tileFillTouched = false
    private val tileFrostedState = MutableStateFlow(false)
    val tileFrosted: StateFlow<Boolean> = tileFrostedState
    private var tileFrostedTouched = false
    private val frostTintState = MutableStateFlow(true)
    val frostTint: StateFlow<Boolean> = frostTintState
    private var frostTintTouched = false
    private val customTileState = MutableStateFlow(DefaultCustomTileColors)
    val customTileColors: StateFlow<List<Color>> = customTileState
    private var customTouched = false
    private var customReady = false
    private var customSave: Job? = null
    private val iconScaleState = MutableStateFlow(IconScaleDefault)
    val iconScale: StateFlow<Float> = iconScaleState
    val homeColumns: StateFlow<Int> = prefs.homeColumns.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        DefaultMidColumns
    )
    private var themeObserver: ContentObserver? = null
    /** Style this process just wrote, so the echo of that write is not treated as a system change. */
    @Volatile private var expectStyle: String? = null
    /** Last style seen in the setting, so an unchanged echo does not snap the panel back to System. */
    @Volatile private var lastSeenStyle: String? = null
    private val themeEpoch = AtomicInteger()
    @Volatile private var applyingSystem = false
    val introDone: StateFlow<Boolean?> = prefs.introDone
        .map { done -> done as Boolean? }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private var iconScaleSave: Job? = null
    private var tileSave: Job? = null

    init {
        val currentStyle = SystemTheme.readStyle(application)
        expectStyle = currentStyle
        lastSeenStyle = currentStyle
        LiveCenter.start(application)
        backdrop.start(viewModelScope)
        watchSystemTheme()
        watchShortcuts()
        viewModelScope.launch { refreshShortcuts() }
        viewModelScope.launch {
            prefs.theme.collect { stored ->
                if (!themeTouched) themeState.value = stored
            }
        }
        viewModelScope.launch {
            val fill = prefs.tileFill.first()
            val colors = prefs.customTileColors.first() ?: return@launch
            if (tileFillTouched) return@launch
            if (fill == TileFill.CUSTOM || fill == TileFill.SINGLE) publishAccent(colors)
        }
        viewModelScope.launch { prefs.migrateTileFrost() }
        viewModelScope.launch {
            prefs.background.collect { stored ->
                if (!backgroundTouched) backgroundState.value = stored
            }
        }
        viewModelScope.launch {
            prefs.tileFill.collect { stored ->
                if (!tileFillTouched) tileFillState.value = stored
            }
        }
        viewModelScope.launch {
            prefs.tileFrosted.collect { stored ->
                if (!tileFrostedTouched) tileFrostedState.value = stored
            }
        }
        viewModelScope.launch {
            prefs.frostTint.collect { stored ->
                if (!frostTintTouched) frostTintState.value = stored
            }
        }
        viewModelScope.launch {
            prefs.customTileColors.collect { stored ->
                if (stored != null) {
                    customReady = true
                    if (!customTouched) customTileState.value = stored
                }
            }
        }
        viewModelScope.launch {
            prefs.migrateIconScale()
            iconScaleState.value = prefs.iconScale.first()
            val seeded = prefs.seeded.first()
            val saved = store.tiles.first()
            if (!seeded && saved.isEmpty()) {
                val auto = buildAutoTiles()
                tiles.value = auto
                store.save(auto)
                prefs.setSeeded()
            } else {
                tiles.value = saved
            }
            store.tiles.collect { tiles.value = it }
        }
    }

    fun launch(app: AppInfo) {
        runCatching { getApplication<Application>().startActivity(app.launchIntent) }
    }

    fun launchShortcut(shortcut: AppShortcut) {
        shortcutRepository.launch(shortcut)
    }

    fun refreshShortcuts() {
        val packages = allApps.map { it.packageName }.toSet()
        viewModelScope.launch {
            val loaded = shortcutGate.withLock {
                withContext(Dispatchers.IO) { shortcutRepository.load(packages) }
            }
            shortcuts.value = loaded
        }
    }

    fun pin(packageName: String, size: TileSize = TileSize.MEDIUM) {
        val current = tiles.value
        if (current.any { it.packageName == packageName && it.shortcutId == null }) return
        setTiles(
            current + Tile(
                id = packageName,
                packageName = packageName,
                size = size,
                order = current.size
            )
        )
    }

    fun pinShortcut(shortcut: AppShortcut) {
        val current = tiles.value
        val id = tileId(shortcut.packageName, shortcut.id)
        if (current.any { it.id == id }) return
        setTiles(
            current + Tile(
                id = id,
                packageName = shortcut.packageName,
                size = TileSize.MEDIUM,
                order = current.size,
                shortcutId = shortcut.id,
                shortcutLabel = shortcut.label
            )
        )
    }

    fun unpin(tile: Tile) {
        setTiles(tiles.value.filterNot { it.id == tile.id })
    }

    fun unpinShortcut(shortcut: AppShortcut) {
        setTiles(tiles.value.filterNot { it.id == tileId(shortcut.packageName, shortcut.id) })
    }

    fun cycleSize(tile: Tile) {
        val sizes = listOf(TileSize.SMALL, TileSize.MEDIUM, TileSize.WIDE, TileSize.STRIP)
        val nextIndex = (sizes.indexOf(tile.size) + 1) % sizes.size
        resize(tile, sizes[nextIndex])
    }

    fun resize(tile: Tile, size: TileSize) {
        val current = tiles.value
        val existing = current.find { it.id == tile.id } ?: return
        if (existing.size == size) return
        tiles.value = current.map { if (it.id == tile.id) it.copy(size = size) else it }
        tileSave?.cancel()
        tileSave = viewModelScope.launch {
            delay(200)
            store.save(tiles.value)
        }
    }

    fun setEditMode(enabled: Boolean) {
        isEditMode.value = enabled
    }

    fun finishIntro() {
        viewModelScope.launch { prefs.setIntroDone(true) }
    }

    suspend fun finishIntroNow() {
        prefs.setIntroDone(true)
    }

    fun replayIntro() {
        viewModelScope.launch { prefs.setIntroDone(false) }
    }

    fun setShape(shape: TileShape) {
        viewModelScope.launch { prefs.setShape(shape) }
    }

    fun setDarkMode(mode: DarkMode) {
        viewModelScope.launch { prefs.setDarkMode(mode) }
    }

    fun setLiveTiles(enabled: Boolean) {
        viewModelScope.launch { prefs.setLiveTiles(enabled) }
    }

    fun setBackgroundKind(kind: BackgroundKind) {
        pushBackground(backgroundState.value.copy(kind = kind), debounce = false)
    }

    fun setWallpaperBlur(blur: Boolean) {
        pushBackground(backgroundState.value.copy(blur = blur), debounce = false)
    }

    fun setSolidColor(dark: Boolean, color: Int?) {
        val current = backgroundState.value
        val next = if (dark) current.copy(solidDark = color) else current.copy(solidLight = color)
        pushBackground(next, debounce = color != null)
    }

    private fun pushBackground(next: BackgroundStyle, debounce: Boolean) {
        backgroundTouched = true
        backgroundState.value = next
        backgroundSave?.cancel()
        backgroundSave = viewModelScope.launch {
            if (debounce) delay(160)
            prefs.setBackground(backgroundState.value)
        }
    }

    fun setTileFill(fill: TileFill) {
        tileFillTouched = true
        tileFillState.value = fill
        viewModelScope.launch { prefs.setTileFill(fill) }
    }

    fun setTileFrosted(enabled: Boolean) {
        tileFrostedTouched = true
        tileFrostedState.value = enabled
        viewModelScope.launch { prefs.setTileFrosted(enabled) }
    }

    fun setFrostTint(enabled: Boolean) {
        frostTintTouched = true
        frostTintState.value = enabled
        viewModelScope.launch { prefs.setFrostTint(enabled) }
    }

    /** Switch to a custom palette, seeding it from the current theme the first time. */
    fun beginCustomTiles(seed: List<Color>) {
        tileFillTouched = true
        tileFillState.value = TileFill.CUSTOM
        viewModelScope.launch {
            prefs.setTileFill(TileFill.CUSTOM)
            val colors = if (customReady) {
                customTileState.value
            } else {
                customReady = true
                val stored = prefs.customTileColors.first()
                if (stored != null) {
                    if (!customTouched) customTileState.value = stored
                    customTileState.value
                } else {
                    customTouched = true
                    customTileState.value = seed
                    prefs.setCustomTileColors(seed)
                    seed
                }
            }
            publishAccent(colors)
        }
    }

    /** One color for every tile. The four slots stay equal so custom can split them later. */
    fun useSingleTileColor(color: Color) {
        tileFillTouched = true
        tileFillState.value = TileFill.SINGLE
        customTouched = true
        customReady = true
        val next = List(4) { color }
        customTileState.value = next
        customSave?.cancel()
        customSave = viewModelScope.launch {
            delay(160)
            if (tileFillState.value != TileFill.SINGLE) return@launch
            prefs.setTileFill(TileFill.SINGLE)
            prefs.setCustomTileColors(next)
            publishAccent(next)
        }
    }

    fun setCustomTileColor(index: Int, color: Color) {
        if (index !in 0..3) return
        customTouched = true
        customReady = true
        val next = customTileState.value.toMutableList()
        next[index] = color
        customTileState.value = next
        customSave?.cancel()
        customSave = viewModelScope.launch {
            delay(160)
            if (tileFillState.value != TileFill.CUSTOM) return@launch
            val colors = customTileState.value
            prefs.setCustomTileColors(colors)
            publishAccent(colors)
        }
    }

    private fun publishAccent(colors: List<Color>) {
        val seed = colors.getOrNull(1) ?: colors.firstOrNull() ?: return
        val fill = tileFillState.value
        if (fill != TileFill.CUSTOM && fill != TileFill.SINGLE) return
        val epoch = themeEpoch.get()
        val argb = seed.toArgb()
        persistScope.launch {
            synchronized(systemWrite) {
                if (epoch != themeEpoch.get()) return@launch
                if (tileFillState.value != TileFill.CUSTOM && tileFillState.value != TileFill.SINGLE) return@launch
                expectStyle = "TONAL_SPOT"
                lastSeenStyle = "TONAL_SPOT"
                applyingSystem = true
                try {
                    SystemTheme.applySeed(getApplication(), argb)
                } finally {
                    applyingSystem = false
                }
            }
        }
    }

    fun importWallpaper(uri: Uri) {
        backdrop.import(uri, viewModelScope)
    }

    override fun onCleared() {
        themeObserver?.let { getApplication<Application>().contentResolver.unregisterContentObserver(it) }
        themeObserver = null
        shortcutCallback?.let { callback ->
            getApplication<Application>().getSystemService(LauncherApps::class.java)
                ?.unregisterCallback(callback)
        }
        shortcutCallback = null
        backdrop.stop()
        super.onCleared()
    }

    fun moveTile(id: String, toIndex: Int) {
        val current = tiles.value.toMutableList()
        val from = current.indexOfFirst { it.id == id }
        if (from < 0 || toIndex !in current.indices || from == toIndex) return
        val item = current.removeAt(from)
        current.add(toIndex, item)
        tiles.value = current.mapIndexed { index, tile -> tile.copy(order = index) }
    }

    fun persistTiles() {
        viewModelScope.launch { store.save(tiles.value) }
    }

    fun setTheme(theme: TileTheme) {
        themeEpoch.incrementAndGet()
        themeTouched = true
        tileFillTouched = true
        themeState.value = theme
        tileFillState.value = TileFill.THEME
        val systemName = SystemTheme.systemName(theme)
        // Fidelity, content, and neutral stay on the launcher. The phone has
        // no style by those names, and writing one makes later styles stop.
        synchronized(systemWrite) {
            applyingSystem = true
            try {
                when {
                    systemName != null -> {
                        expectStyle = systemName
                        lastSeenStyle = systemName
                        if (!SystemTheme.apply(getApplication(), systemName)) {
                            val actual = SystemTheme.readStyle(getApplication())
                            expectStyle = actual
                            lastSeenStyle = actual
                        }
                    }
                    theme == TileTheme.SYSTEM -> {
                        val current = SystemTheme.readStyle(getApplication())
                        expectStyle = current
                        lastSeenStyle = current
                        SystemTheme.followWallpaper(getApplication())
                    }
                }
            } finally {
                applyingSystem = false
            }
        }
        themeState.value = theme
        runBlocking {
            prefs.setTheme(theme)
            prefs.setTileFill(TileFill.THEME)
        }
    }

    private fun watchSystemTheme() {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                if (applyingSystem) return
                val style = SystemTheme.readStyle(getApplication()) ?: return
                if (style == expectStyle || style == lastSeenStyle) {
                    lastSeenStyle = style
                    return
                }
                lastSeenStyle = style
                expectStyle = style
                if (tileFillState.value != TileFill.THEME || theme.value == TileTheme.SYSTEM) return
                val epoch = themeEpoch.get()
                themeTouched = true
                tileFillTouched = true
                themeState.value = TileTheme.SYSTEM
                tileFillState.value = TileFill.THEME
                persistScope.launch {
                    if (epoch != themeEpoch.get()) return@launch
                    prefs.setTheme(TileTheme.SYSTEM)
                    prefs.setTileFill(TileFill.THEME)
                }
            }
        }
        themeObserver = observer
        getApplication<Application>().contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(SystemTheme.SETTING),
            false,
            observer
        )
    }

    fun setIconScale(factor: Float) {
        val next = factor.coerceIn(IconScaleMin, IconScaleMax)
        iconScaleState.value = next
        iconScaleSave?.cancel()
        iconScaleSave = viewModelScope.launch {
            delay(160)
            prefs.setIconScale(next)
        }
    }

    fun setHomeColumns(count: Int) {
        val next = count.coerceIn(2, 4)
        viewModelScope.launch { prefs.setHomeColumns(next) }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { getApplication<Application>().startActivity(intent) }
    }

    fun uninstall(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { getApplication<Application>().startActivity(intent) }
    }

    private fun setTiles(next: List<Tile>) {
        tiles.value = next
        viewModelScope.launch { store.save(next) }
    }

    /**
     * Auto-fill: tier 1 is the essential default list, tier 2 is most-used apps
     * (usage stats when granted, otherwise a curated popular list), tier 3 is
     * random installed apps until the screen is full. Picks the first installed
     * package per essential category so it works across OEM dialers/browsers.
     */
    private val essentialCategories = listOf(
        listOf("com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer", "com.oneplus.dialer", "com.oplus.contacts"),
        listOf("com.google.android.gm", "com.android.email", "com.microsoft.office.outlook", "com.samsung.android.email.provider"),
        listOf("com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging"),
        listOf("com.android.chrome", "com.google.android.browser", "com.android.browser", "org.mozilla.firefox", "com.microsoft.emmx"),
        listOf("com.google.android.apps.maps"),
        listOf("com.android.camera2", "com.google.android.GoogleCamera", "com.sec.android.app.camera"),
        listOf("com.google.android.apps.photos"),
        listOf("com.google.android.deskclock", "com.android.deskclock", "com.sec.android.app.clockpackage"),
        listOf("com.google.android.calendar", "com.samsung.android.calendar"),
        listOf("com.android.settings"),
        listOf("com.google.android.youtube"),
        listOf("com.android.vending"),
        listOf("com.google.android.contacts", "com.android.contacts")
    )

    private val popularApps = listOf(
        "com.spotify.music", "com.whatsapp", "com.instagram.android", "org.telegram.messenger",
        "com.twitter.android", "com.netflix.mediaclient", "com.google.android.apps.youtube.music",
        "com.snapchat.android", "com.facebook.katana", "com.reddit.frontpage", "com.discord"
    )

    private val heroPackages = setOf(
        "com.google.android.apps.photos", "com.google.android.apps.maps", "com.google.android.youtube"
    )

    private fun sizeFor(pkg: String): TileSize = when (liveKind(pkg)) {
        LiveKind.CALENDAR -> TileSize.STRIP
        LiveKind.PHOTOS, LiveKind.MUSIC, LiveKind.MESSAGES -> TileSize.MEDIUM
        else -> if (pkg in heroPackages) TileSize.MEDIUM else TileSize.SMALL
    }

    private fun buildAutoTiles(): List<Tile> {
        val target = 20
        val installed = allApps.map { it.packageName }.toSet()
        val picked = linkedSetOf<String>()

        // Tier 1: essentials
        essentialCategories.forEach { candidates ->
            candidates.firstOrNull { it in installed }?.let { picked += it }
        }

        // Tier 2: most-used (usage stats) else popular list
        val mostUsed = appsRepository.loadMostUsed(8).filter { it in installed && it !in picked }
        val tier2 = if (mostUsed.isNotEmpty()) mostUsed else popularApps.filter { it in installed && it !in picked }
        tier2.forEach { if (picked.size < target) picked += it }

        // Tier 3: random fill
        val remaining = allApps.map { it.packageName }.filter { it !in picked }.shuffled()
        remaining.forEach { if (picked.size < target) picked += it }

        return picked.mapIndexed { index, pkg ->
            Tile(id = pkg, packageName = pkg, size = sizeFor(pkg), order = index)
        }
    }

    private fun watchShortcuts() {
        val apps = getApplication<Application>().getSystemService(LauncherApps::class.java) ?: return
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: android.os.UserHandle) {
                refreshShortcuts()
            }

            override fun onPackageAdded(packageName: String, user: android.os.UserHandle) {
                refreshShortcuts()
            }

            override fun onPackageChanged(packageName: String, user: android.os.UserHandle) {
                refreshShortcuts()
            }

            override fun onPackagesAvailable(
                packageNames: Array<out String>,
                user: android.os.UserHandle,
                replacing: Boolean
            ) {
                refreshShortcuts()
            }

            override fun onPackagesUnavailable(
                packageNames: Array<out String>,
                user: android.os.UserHandle,
                replacing: Boolean
            ) {
            }

            override fun onShortcutsChanged(
                packageName: String,
                shortcuts: MutableList<android.content.pm.ShortcutInfo>,
                user: android.os.UserHandle
            ) {
                refreshShortcuts()
            }
        }
        shortcutCallback = callback
        apps.registerCallback(callback)
    }
}
