package com.tileyou.launcher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.model.TileRole
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize

/** Resolve a tile's tonal role into its background and on-color. */
fun roleColors(scheme: ColorScheme, role: TileRole): Pair<Color, Color> = when (role) {
    TileRole.PRIMARY -> scheme.primary to scheme.onPrimary
    TileRole.PRIMARY_CONTAINER -> scheme.primaryContainer to scheme.onPrimaryContainer
    TileRole.SECONDARY_CONTAINER -> scheme.secondaryContainer to scheme.onSecondaryContainer
    TileRole.TERTIARY_CONTAINER -> scheme.tertiaryContainer to scheme.onTertiaryContainer
    TileRole.CONTAINER -> scheme.surfaceContainerHigh to scheme.onSurface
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
