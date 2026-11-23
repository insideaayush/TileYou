package com.tileyou.launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** How the user wants dark mode resolved (§7 Personalize). */
enum class DarkMode { SYSTEM, LIGHT, DARK }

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
    seed: Seed = Seed.SAGE,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (darkMode) {
        DarkMode.SYSTEM -> systemDark
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (dark) androidx.compose.material3.dynamicDarkColorScheme(context)
            else androidx.compose.material3.dynamicLightColorScheme(context)
        }
        else -> seedColorScheme(seed, dark)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TileTypography,
        content = content
    )
}
