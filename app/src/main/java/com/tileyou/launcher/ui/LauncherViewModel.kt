package com.tileyou.launcher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.data.AppsRepository
import com.tileyou.launcher.data.PinnedTilesStore
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appsRepository = AppsRepository(application)
    private val store = PinnedTilesStore(application)

    /** Snapshot of installed apps. Refreshing on package changes is a later step. */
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

    init {
        viewModelScope.launch {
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
        val sizes = TileSize.entries
        val nextIndex = (sizes.indexOf(tile.size) + 1) % sizes.size
        resize(tile, sizes[nextIndex])
    }

    fun resize(tile: Tile, size: TileSize) {
        setTiles(tiles.value.map { if (it.id == tile.id) it.copy(size = size) else it })
    }

    fun setEditMode(enabled: Boolean) {
        isEditMode.value = enabled
    }

    private fun setTiles(next: List<Tile>) {
        tiles.value = next
        viewModelScope.launch { store.save(next) }
    }
}
