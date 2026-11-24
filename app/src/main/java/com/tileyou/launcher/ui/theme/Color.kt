package com.tileyou.launcher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.model.TileRole
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize

/** How home tiles are filled. Theme uses the Monet scheme. Frost is separate. */
enum class TileFill { THEME, CUSTOM }

/** Starting point for a custom set of the four tile colors. */
val DefaultCustomTileColors = listOf(
    Color(0xFFD3E4FE),
    Color(0xFFE8DEF8),
    Color(0xFFFFD8E4),
    Color(0xFFE1E3E4)
)

data class TilePaint(
    val fill: TileFill = TileFill.THEME,
    val custom: List<Color> = DefaultCustomTileColors,
    val frosted: Boolean = false,
    /** Mix the tile color into the glass. Off is a clear frost. */
    val tint: Boolean = true,
    /** Dark icons and labels, for a light glass tile. */
    val darkContent: Boolean = true
)

val LocalTilePaint = staticCompositionLocalOf { TilePaint() }

/** Resolve a tile's tonal role into its background and on-color. */
fun roleColors(scheme: ColorScheme, role: TileRole): Pair<Color, Color> = when (role) {
    TileRole.PRIMARY -> scheme.primary to scheme.onPrimary
    TileRole.PRIMARY_CONTAINER -> scheme.primaryContainer to scheme.onPrimaryContainer
    TileRole.SECONDARY_CONTAINER -> scheme.secondaryContainer to scheme.onSecondaryContainer
    TileRole.TERTIARY_CONTAINER -> scheme.tertiaryContainer to scheme.onTertiaryContainer
    TileRole.CONTAINER -> scheme.surfaceContainerHigh to scheme.onSurface
}

/** The four colors a custom palette cycles, in tile order. */
fun TileRole.customIndex(): Int = when (this) {
    TileRole.PRIMARY, TileRole.PRIMARY_CONTAINER -> 0
    TileRole.SECONDARY_CONTAINER -> 1
    TileRole.TERTIARY_CONTAINER -> 2
    TileRole.CONTAINER -> 3
}

fun tileColors(scheme: ColorScheme, role: TileRole, paint: TilePaint): Pair<Color, Color> {
    val (base, on) = when (paint.fill) {
        TileFill.CUSTOM -> {
            val bg = paint.custom.getOrElse(role.customIndex()) { DefaultCustomTileColors[role.customIndex()] }
            val ink = if (bg.luminance() > 0.55f) Color(0xFF1C1B1F) else Color.White
            bg to ink
        }
        TileFill.THEME -> roleColors(scheme, role)
    }
    if (!paint.frosted) return base to on
    if (!paint.tint) {
        return if (paint.darkContent) {
            Color.White.copy(alpha = 0.28f) to Color(0xFF1C1B1F)
        } else {
            Color.Black.copy(alpha = 0.22f) to Color.White
        }
    }
    return base.copy(alpha = 0.62f) to on
}

/** Corner radius per shape × size (§4). */
fun tileRadius(shape: TileShape, size: TileSize): Dp {
    val large = size == TileSize.MEDIUM || size == TileSize.WIDE
    return when (shape) {
        TileShape.ROUND -> if (large) 26.dp else 20.dp
        TileShape.SOFT -> if (large) 14.dp else 10.dp
        TileShape.SQUARE -> 0.dp
    }
}

/** Tile shape chosen by the user, provided via composition local. */
val LocalTileShape = staticCompositionLocalOf { TileShape.ROUND }

/** Whether live tiles are enabled, provided via composition local. */
val LocalLiveTiles = staticCompositionLocalOf { true }
