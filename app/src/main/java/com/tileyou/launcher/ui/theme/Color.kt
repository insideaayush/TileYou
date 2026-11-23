package com.tileyou.launcher.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Lumia-inspired accent palette used to tint tiles into a colourful mosaic.
 * A future pass can derive these from each app's icon or from the wallpaper
 * for a purer Material You feel.
 */
val LumiaAccents = listOf(
    Color(0xFF0078D7), // blue
    Color(0xFF00A2E8), // cyan
    Color(0xFF00B294), // teal
    Color(0xFF00B053), // green
    Color(0xFF7FBA00), // lime
    Color(0xFFF0A30A), // amber
    Color(0xFFE74856), // red
    Color(0xFF9A0089), // magenta
    Color(0xFF5C2D91), // purple
    Color(0xFF1F8A70)  // deep teal
)

fun accentFor(packageName: String): Color {
    val index = Math.floorMod(packageName.hashCode(), LumiaAccents.size)
    return LumiaAccents[index]
}
