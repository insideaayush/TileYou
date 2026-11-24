package com.tileyou.launcher.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.google.android.material.color.utilities.DynamicScheme
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.SchemeContent
import com.google.android.material.color.utilities.SchemeExpressive
import com.google.android.material.color.utilities.SchemeFidelity
import com.google.android.material.color.utilities.SchemeFruitSalad
import com.google.android.material.color.utilities.SchemeMonochrome
import com.google.android.material.color.utilities.SchemeNeutral
import com.google.android.material.color.utilities.SchemeRainbow
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.google.android.material.color.utilities.SchemeVibrant

/**
 * Monet styles Android uses for wallpaper-based Material You color.
 * System follows the scheme the user already picked in wallpaper & style.
 */
enum class TileTheme(val label: String) {
    SYSTEM("system"),
    TONAL_SPOT("tonal"),
    VIBRANT("vibrant"),
    EXPRESSIVE("expressive"),
    FIDELITY("fidelity"),
    CONTENT("content"),
    NEUTRAL("neutral"),
    RAINBOW("rainbow"),
    FRUIT_SALAD("fruit"),
    MONOCHROME("mono")
}

fun tileColorScheme(context: Context, theme: TileTheme, dark: Boolean): ColorScheme {
    if (theme == TileTheme.SYSTEM || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            seedColorScheme(Seed.SAGE, dark)
        }
    }
    val seed = wallpaperSeed(context) ?: return if (dark) {
        dynamicDarkColorScheme(context)
    } else {
        dynamicLightColorScheme(context)
    }
    val hct = Hct.fromInt(seed)
    val scheme: DynamicScheme = when (theme) {
        TileTheme.SYSTEM,
        TileTheme.TONAL_SPOT -> SchemeTonalSpot(hct, dark, 0.0)
        TileTheme.VIBRANT -> SchemeVibrant(hct, dark, 0.0)
        TileTheme.EXPRESSIVE -> SchemeExpressive(hct, dark, 0.0)
        TileTheme.FIDELITY -> SchemeFidelity(hct, dark, 0.0)
        TileTheme.CONTENT -> SchemeContent(hct, dark, 0.0)
        TileTheme.NEUTRAL -> SchemeNeutral(hct, dark, 0.0)
        TileTheme.RAINBOW -> SchemeRainbow(hct, dark, 0.0)
        TileTheme.FRUIT_SALAD -> SchemeFruitSalad(hct, dark, 0.0)
        TileTheme.MONOCHROME -> SchemeMonochrome(hct, dark, 0.0)
    }
    return scheme.toCompose()
}

private fun wallpaperSeed(context: Context): Int? {
    val colors = runCatching {
        WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
    }.getOrNull() ?: return null
    return colors.primaryColor.toArgb()
}

private fun DynamicScheme.toCompose(): ColorScheme {
    val colors = MaterialDynamicColors()
    fun tone(color: com.google.android.material.color.utilities.DynamicColor): Color =
        Color(color.getArgb(this@toCompose))
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = tone(colors.primary()),
        onPrimary = tone(colors.onPrimary()),
        primaryContainer = tone(colors.primaryContainer()),
        onPrimaryContainer = tone(colors.onPrimaryContainer()),
        secondary = tone(colors.secondary()),
        onSecondary = tone(colors.onSecondary()),
        secondaryContainer = tone(colors.secondaryContainer()),
        onSecondaryContainer = tone(colors.onSecondaryContainer()),
        tertiary = tone(colors.tertiary()),
        onTertiary = tone(colors.onTertiary()),
        tertiaryContainer = tone(colors.tertiaryContainer()),
        onTertiaryContainer = tone(colors.onTertiaryContainer()),
        background = tone(colors.background()),
        onBackground = tone(colors.onBackground()),
        surface = tone(colors.surface()),
        onSurface = tone(colors.onSurface()),
        surfaceVariant = tone(colors.surfaceVariant()),
        onSurfaceVariant = tone(colors.onSurfaceVariant()),
        outline = tone(colors.outline()),
        surfaceContainerLowest = tone(colors.surfaceContainerLowest()),
        surfaceContainerLow = tone(colors.surfaceContainerLow()),
        surfaceContainer = tone(colors.surfaceContainer()),
        surfaceContainerHigh = tone(colors.surfaceContainerHigh()),
        surfaceContainerHighest = tone(colors.surfaceContainerHighest())
    )
}
