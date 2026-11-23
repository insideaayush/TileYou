package com.tileyou.launcher.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tileyou.launcher.ui.drawer.AppDrawer
import com.tileyou.launcher.ui.home.HomeScreen

@Composable
fun LauncherApp(viewModel: LauncherViewModel = viewModel()) {
    val homeTiles by viewModel.homeTiles.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()

    var showDrawer by remember { mutableStateOf(false) }

    if (showDrawer) {
        AppDrawer(
            apps = viewModel.allApps,
            pinnedPackages = homeTiles.map { it.tile.packageName }.toSet(),
            onLaunch = viewModel::launch,
            onPin = { viewModel.pin(it.packageName) },
            onUnpin = { pkg ->
                homeTiles.firstOrNull { it.tile.packageName == pkg }
                    ?.let { viewModel.unpin(it.tile) }
            },
            onClose = { showDrawer = false },
            modifier = Modifier.fillMaxSize()
        )
    } else {
        HomeScreen(
            homeTiles = homeTiles,
            isEditMode = isEditMode,
            onTileTap = { homeTile ->
                if (isEditMode) {
                    viewModel.cycleSize(homeTile.tile)
                } else {
                    homeTile.app?.let(viewModel::launch)
                }
            },
            onTileLongPress = { viewModel.setEditMode(true) },
            onRemoveTile = viewModel::unpin,
            onOpenDrawer = { showDrawer = true },
            onDoneEditing = { viewModel.setEditMode(false) },
            modifier = Modifier.fillMaxSize()
        )
    }
}
