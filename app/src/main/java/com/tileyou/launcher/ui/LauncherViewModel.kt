package com.tileyou.launcher.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.data.AppsRepository
import com.tileyou.launcher.data.PinnedTilesStore
import com.tileyou.launcher.data.PrefsStore
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.ui.theme.DarkMode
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

    init {
        viewModelScope.launch {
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
        setTiles(tiles.value.map { if (it.id == tile.id) it.copy(size = size) else it })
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

    private val calendarPackages = setOf(
        "com.google.android.calendar", "com.samsung.android.calendar", "com.android.calendar"
    )

    private val heroPackages = setOf(
        "com.google.android.apps.photos", "com.google.android.apps.maps", "com.google.android.youtube"
    )

    private fun sizeFor(pkg: String): TileSize = when {
        pkg in calendarPackages -> TileSize.STRIP
        pkg in heroPackages -> TileSize.MEDIUM
        else -> TileSize.SMALL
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
