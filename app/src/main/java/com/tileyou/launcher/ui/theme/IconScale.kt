package com.tileyou.launcher.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.model.DefaultMidColumns
import com.tileyou.launcher.model.TileSize

/** Smallest glyph scale. Matches the previous "small" step. */
const val IconScaleMin = 1f

/**
 * Default glyph scale. This is the previous "large" step, used as the
 * middle of the icon-size slider.
 */
const val IconScaleDefault = 1.58f

/** Largest glyph scale. Sits as far above the default as the default sits above the minimum. */
const val IconScaleMax = 2.16f

val LocalIconScale = staticCompositionLocalOf { IconScaleDefault }

/** How many mid-size tiles fit across the home screen. */
val LocalMidColumns = staticCompositionLocalOf { DefaultMidColumns }

fun iconSizeFor(tileSize: TileSize, factor: Float, midColumns: Int = DefaultMidColumns): Dp {
    val base = when (tileSize) {
        TileSize.SMALL -> 40.dp
        TileSize.MEDIUM -> 56.dp
        TileSize.WIDE -> 48.dp
        TileSize.STRIP -> 36.dp
    }
    val fit = 2f / midColumns.coerceIn(2, 4)
    return base * factor.coerceIn(IconScaleMin, IconScaleMax) * fit
}
