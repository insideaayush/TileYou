package com.tileyou.launcher.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tileyou.launcher.ui.drawer.AppDrawer
import com.tileyou.launcher.ui.edit.PersonalizeSheet
import com.tileyou.launcher.ui.home.HomeScreen
import com.tileyou.launcher.ui.theme.LocalLiveTiles
import com.tileyou.launcher.ui.theme.LocalTileShape
import com.tileyou.launcher.ui.theme.TileYouTheme

private enum class Screen { HOME, ALL_APPS }

@Composable
fun LauncherApp(viewModel: LauncherViewModel = viewModel()) {
    val homeTiles by viewModel.homeTiles.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val shape by viewModel.shape.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val liveTiles by viewModel.liveTiles.collectAsStateWithLifecycle()

    var screen by remember { mutableStateOf(Screen.HOME) }
    var focusSearch by remember { mutableStateOf(false) }
    var showPersonalize by remember { mutableStateOf(false) }

    TileYouTheme(darkMode = darkMode) {
        CompositionLocalProvider(
            LocalTileShape provides shape,
            LocalLiveTiles provides liveTiles
        ) {
            when (screen) {
                Screen.HOME -> HomeScreen(
                    homeTiles = homeTiles,
                    isEditMode = isEditMode,
                    onTileTap = { homeTile ->
                        if (isEditMode) viewModel.cycleSize(homeTile.tile)
                        else homeTile.app?.let(viewModel::launch)
                    },
                    onTileLongPress = { viewModel.setEditMode(true) },
                    onRemoveTile = viewModel::unpin,
                    onResizeTile = viewModel::cycleSize,
                    onDoneEditing = { viewModel.setEditMode(false) },
                    onOpenCustomize = { showPersonalize = true },
                    onOpenSearch = { focusSearch = true; screen = Screen.ALL_APPS },
                    onOpenAllApps = { focusSearch = false; screen = Screen.ALL_APPS },
                    modifier = Modifier.fillMaxSize()
                )

                Screen.ALL_APPS -> AppDrawer(
                    apps = viewModel.allApps,
                    pinnedPackages = homeTiles.map { it.tile.packageName }.toSet(),
                    focusSearch = focusSearch,
                    onLaunch = viewModel::launch,
                    onPin = { viewModel.pin(it.packageName) },
                    onUnpin = { pkg ->
                        homeTiles.firstOrNull { it.tile.packageName == pkg }
                            ?.let { viewModel.unpin(it.tile) }
                    },
                    onAppInfo = viewModel::openAppInfo,
                    onUninstall = viewModel::uninstall,
                    onBack = { screen = Screen.HOME },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (showPersonalize) {
                PersonalizeSheet(
                    shape = shape,
                    darkMode = darkMode,
                    liveTiles = liveTiles,
                    onShape = viewModel::setShape,
                    onDarkMode = viewModel::setDarkMode,
                    onLiveTiles = viewModel::setLiveTiles,
                    onDismiss = { showPersonalize = false }
                )
            }
        }
    }
}
