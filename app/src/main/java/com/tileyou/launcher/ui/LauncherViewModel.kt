package com.tileyou.launcher.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.data.AppsRepository
import com.tileyou.launcher.data.PinnedTilesStore
import com.tileyou.launcher.data.PrefsStore
import com.tileyou.launcher.live.LiveCenter
import com.tileyou.launcher.live.LiveKind
import com.tileyou.launcher.live.liveKind
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.ui.theme.BackgroundKind
import com.tileyou.launcher.ui.theme.BackgroundStyle
import com.tileyou.launcher.ui.theme.WallpaperBackdrop
import com.tileyou.launcher.ui.theme.DarkMode
import com.tileyou.launcher.ui.theme.DefaultCustomTileColors
import com.tileyou.launcher.ui.theme.TileFill
import com.tileyou.launcher.ui.theme.IconScaleDefault
import com.tileyou.launcher.ui.theme.IconScaleMax
import com.tileyou.launcher.ui.theme.IconScaleMin
import com.tileyou.launcher.ui.theme.TileTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appsRepository = AppsRepository(application)
    private val store = PinnedTilesStore(application)
    private val prefs = PrefsStore(application)

    val allApps: List<AppInfo> = appsRepository.loadApps()

    private val tiles = MutableStateFlow<List<Tile>>(emptyList())

    val homeTiles: StateFlow<List<HomeTile>> = tiles
        .map { list ->
            list.map { tile ->
                HomeTile(tile, allApps.firstOrNull { it.packageName == tile.packageName })
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unpinnedApps: StateFlow<List<AppInfo>> = tiles
        .map { pinned ->
            allApps.filter { app -> pinned.none { it.packageName == app.packageName } }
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
    val theme: StateFlow<TileTheme> = prefs.theme.stateIn(viewModelScope, SharingStarted.Eagerly, TileTheme.SYSTEM)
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
    private var iconScaleSave: Job? = null
    private var tileSave: Job? = null

    init {
        LiveCenter.start(application)
        backdrop.start(viewModelScope)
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

    fun pin(packageName: String, size: TileSize = TileSize.MEDIUM) {
        val current = tiles.value
        if (current.any { it.packageName == packageName }) return
        setTiles(
            current + Tile(
                id = packageName,
                packageName = packageName,
                size = size,
                order = current.size
            )
        )
    }

    fun unpin(tile: Tile) {
        setTiles(tiles.value.filterNot { it.id == tile.id })
    }

    fun cycleSize(tile: Tile) {
        val sizes = listOf(TileSize.SMALL, TileSize.MEDIUM, TileSize.WIDE)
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
            if (customReady) return@launch
            val stored = prefs.customTileColors.first()
            customReady = true
            if (stored != null) {
                if (!customTouched) customTileState.value = stored
            } else {
                customTouched = true
                customTileState.value = seed
                prefs.setCustomTileColors(seed)
            }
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
            prefs.setCustomTileColors(customTileState.value)
        }
    }

    fun importWallpaper(uri: Uri) {
        backdrop.import(uri, viewModelScope)
    }

    override fun onCleared() {
        backdrop.stop()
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
        tileFillTouched = true
        tileFillState.value = TileFill.THEME
        viewModelScope.launch {
            prefs.setTheme(theme)
            prefs.setTileFill(TileFill.THEME)
        }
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
}
