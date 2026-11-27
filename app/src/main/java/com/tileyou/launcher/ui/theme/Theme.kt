package com.tileyou.launcher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** How the user wants dark mode resolved (§7 Personalize). */
enum class DarkMode { SYSTEM, LIGHT, DARK }

fun DarkMode.isDark(systemDark: Boolean): Boolean = when (this) {
    DarkMode.SYSTEM -> systemDark
    DarkMode.LIGHT -> false
    DarkMode.DARK -> true
}

/**
 * Typography per §3. Roboto Flex is the system `sans-serif` on Android 12+;
 * we set the light weights and lowercase usage here. Headlines are big, thin, light.
 */
val TileTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 60.sp, lineHeight = 60.sp, fontWeight = FontWeight.ExtraLight,
        letterSpacing = (-0.03).em
    ),
    headlineLarge = TextStyle(
        fontSize = 42.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraLight,
        letterSpacing = (-0.03).em
    ),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Normal),
    bodyLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun TileYouTheme(
    darkMode: DarkMode = DarkMode.SYSTEM,
    theme: TileTheme = TileTheme.SYSTEM,
    accentSeed: Color? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = darkMode.isDark(systemDark)
    val context = LocalContext.current
    val wallpaperGeneration = rememberWallpaperGeneration()
    val colorScheme = remember(theme, dark, wallpaperGeneration, accentSeed) {
        tileColorScheme(context, theme, dark, accentSeed?.let { it.toArgb() })
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TileTypography,
        content = content
    )
}
