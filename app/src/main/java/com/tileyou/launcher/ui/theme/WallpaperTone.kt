package com.tileyou.launcher.ui.theme

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Bumps when the system wallpaper changes so tile colors are read again. */
@Composable
fun rememberWallpaperGeneration(): Int {
    val context = LocalContext.current
    var generation by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val manager = WallpaperManager.getInstance(context)
        val listener = WallpaperManager.OnColorsChangedListener { _, _ -> generation++ }
        manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        onDispose { manager.removeOnColorsChangedListener(listener) }
    }
    return generation
}

/** True when the system wallpaper is light enough for dark text and status icons. */
@Composable
fun rememberWallpaperDarkText(enabled: Boolean): Boolean {
    val context = LocalContext.current
    var darkText by remember { mutableStateOf(false) }
    DisposableEffect(enabled, context) {
        if (!enabled) {
            darkText = false
            return@DisposableEffect onDispose {}
        }
        val manager = WallpaperManager.getInstance(context)
        fun read() {
            val colors = runCatching {
                manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()
            darkText = colors.supportsDarkText()
        }
        read()
        val listener = WallpaperManager.OnColorsChangedListener { _, which ->
            if (which == 0 || which and WallpaperManager.FLAG_SYSTEM != 0) read()
        }
        manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        onDispose { manager.removeOnColorsChangedListener(listener) }
    }
    return darkText
}

private fun WallpaperColors?.supportsDarkText(): Boolean {
    if (this == null) return false
    return (colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
}
