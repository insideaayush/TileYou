package com.tileyou.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle

/** Solid theme color, or the wallpaper. Blur is a switch on the wallpaper. */
enum class BackgroundKind { SOLID, WALLPAPER }

data class BackgroundStyle(
    val kind: BackgroundKind = BackgroundKind.SOLID,
    val blur: Boolean = false,
    /** Null keeps that mode's theme color. */
    val solidLight: Int? = null,
    val solidDark: Int? = null
) {
    val showsClearWallpaper: Boolean get() = kind == BackgroundKind.WALLPAPER && !blur

    fun solidFor(dark: Boolean): Int? = if (dark) solidDark else solidLight
}

fun Color.prefersDarkContent(): Boolean = luminance() > 0.55f

@Composable
fun pageInk(onClearWallpaper: Boolean, darkText: Boolean): Color {
    if (!onClearWallpaper) return MaterialTheme.colorScheme.onSurface
    return if (darkText) Color(0xFF1C1B1F) else Color.White
}

@Composable
fun pageTextStyle(onClearWallpaper: Boolean, darkText: Boolean): TextStyle {
    if (!onClearWallpaper) return TextStyle.Default
    val shadow = if (darkText) Color.White.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.5f)
    return TextStyle(shadow = Shadow(color = shadow, blurRadius = 16f))
}
