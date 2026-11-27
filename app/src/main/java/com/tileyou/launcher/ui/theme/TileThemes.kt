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
import com.tileyou.launcher.monet.dynamiccolor.ColorSpec.SpecVersion
import com.tileyou.launcher.monet.dynamiccolor.DynamicScheme
import com.tileyou.launcher.monet.dynamiccolor.DynamicScheme.Platform
import com.tileyou.launcher.monet.hct.Hct
import com.tileyou.launcher.monet.scheme.SchemeContent
import com.tileyou.launcher.monet.scheme.SchemeExpressive
import com.tileyou.launcher.monet.scheme.SchemeFidelity
import com.tileyou.launcher.monet.scheme.SchemeFruitSalad
import com.tileyou.launcher.monet.scheme.SchemeMonochrome
import com.tileyou.launcher.monet.scheme.SchemeNeutral
import com.tileyou.launcher.monet.scheme.SchemeRainbow
import com.tileyou.launcher.monet.scheme.SchemeTonalSpot
import com.tileyou.launcher.monet.scheme.SchemeVibrant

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

fun tileColorScheme(
    context: Context,
    theme: TileTheme,
    dark: Boolean,
    seedOverride: Int? = null
): ColorScheme {
    if (seedOverride == null && (theme == TileTheme.SYSTEM || Build.VERSION.SDK_INT < Build.VERSION_CODES.S)) {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            seedColorScheme(Seed.SAGE, dark)
        }
    }
    val seed = seedOverride ?: wallpaperSeed(context) ?: return if (dark) {
        dynamicDarkColorScheme(context)
    } else {
        dynamicLightColorScheme(context)
    }
    val scheme = if (seedOverride != null) {
        monetScheme(TileTheme.TONAL_SPOT, seed, dark)
    } else {
        monetScheme(theme, seed, dark)
    }
    return scheme.toCompose()
}

/** The 2025 spec is what this phone applies. Older styles stay on the 2021 spec. */
private fun monetScheme(theme: TileTheme, seed: Int, dark: Boolean): DynamicScheme {
    val hct = Hct.fromInt(seed)
    val spec = SpecVersion.SPEC_2025
    val platform = Platform.PHONE
    return when (theme) {
        TileTheme.SYSTEM,
        TileTheme.TONAL_SPOT -> SchemeTonalSpot(hct, dark, 0.0, spec, platform)
        TileTheme.VIBRANT -> SchemeVibrant(hct, dark, 0.0, spec, platform)
        TileTheme.EXPRESSIVE -> SchemeExpressive(hct, dark, 0.0, spec, platform)
        TileTheme.FIDELITY -> SchemeFidelity(hct, dark, 0.0, spec, platform)
        TileTheme.CONTENT -> SchemeContent(hct, dark, 0.0, spec, platform)
        TileTheme.NEUTRAL -> SchemeNeutral(hct, dark, 0.0, spec, platform)
        TileTheme.RAINBOW -> SchemeRainbow(hct, dark, 0.0, spec, platform)
        TileTheme.FRUIT_SALAD -> SchemeFruitSalad(hct, dark, 0.0, spec, platform)
        TileTheme.MONOCHROME -> SchemeMonochrome(hct, dark, 0.0, spec, platform)
    }
}

private fun wallpaperSeed(context: Context): Int? {
    val colors = runCatching {
        WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
    }.getOrNull() ?: return null
    return colors.primaryColor.toArgb()
}

private fun DynamicScheme.toCompose(): ColorScheme {
    fun argb(value: Int) = Color(value)
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = argb(primary),
        onPrimary = argb(onPrimary),
        primaryContainer = argb(primaryContainer),
        onPrimaryContainer = argb(onPrimaryContainer),
        secondary = argb(secondary),
        onSecondary = argb(onSecondary),
        secondaryContainer = argb(secondaryContainer),
        onSecondaryContainer = argb(onSecondaryContainer),
        tertiary = argb(tertiary),
        onTertiary = argb(onTertiary),
        tertiaryContainer = argb(tertiaryContainer),
        onTertiaryContainer = argb(onTertiaryContainer),
        background = argb(background),
        onBackground = argb(onBackground),
        surface = argb(surface),
        onSurface = argb(onSurface),
        surfaceVariant = argb(surfaceVariant),
        onSurfaceVariant = argb(onSurfaceVariant),
        outline = argb(outline),
        surfaceContainerLowest = argb(surfaceContainerLowest),
        surfaceContainerLow = argb(surfaceContainerLow),
        surfaceContainer = argb(surfaceContainer),
        surfaceContainerHigh = argb(surfaceContainerHigh),
        surfaceContainerHighest = argb(surfaceContainerHighest)
    )
}
