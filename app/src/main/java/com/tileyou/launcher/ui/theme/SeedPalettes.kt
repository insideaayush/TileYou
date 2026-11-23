package com.tileyou.launcher.ui.theme

import android.graphics.Color as AColor
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** The four seed palettes from the design spec §2. */
enum class Seed(val label: String) { SAGE("sage"), OCEAN("ocean"), ROSE("rose"), AMBER("amber") }

private fun hex(s: String): Color = Color(AColor.parseColor(s))

private fun build(colors: Map<String, Color>, dark: Boolean): ColorScheme {
    fun c(key: String) = colors.getValue(key)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c("primary"),
        onPrimary = c("onPrimary"),
        primaryContainer = c("primaryContainer"),
        onPrimaryContainer = c("onPrimaryContainer"),
        secondaryContainer = c("secondaryContainer"),
        onSecondaryContainer = c("onSecondaryContainer"),
        tertiaryContainer = c("tertiaryContainer"),
        onTertiaryContainer = c("onTertiaryContainer"),
        background = c("surface"),
        surface = c("surface"),
        onBackground = c("onSurface"),
        onSurface = c("onSurface"),
        surfaceVariant = c("container"),
        onSurfaceVariant = c("onSurfaceVariant"),
        surfaceContainerHigh = c("container"),
        outline = c("outline")
    )
}

private val palettes: Map<Pair<Seed, Boolean>, Map<String, Color>> = mapOf(
    (Seed.SAGE to false) to mapOf(
        "surface" to hex("#F6F9F0"), "container" to hex("#E3EADC"), "outline" to hex("#72796F"),
        "onSurface" to hex("#191D17"), "onSurfaceVariant" to hex("#424940"),
        "primary" to hex("#3B6939"), "onPrimary" to hex("#FFFFFF"),
        "primaryContainer" to hex("#BCF0B4"), "onPrimaryContainer" to hex("#002204"),
        "secondaryContainer" to hex("#D7E8CD"), "onSecondaryContainer" to hex("#121F0E"),
        "tertiaryContainer" to hex("#BCEBEE"), "onTertiaryContainer" to hex("#002022")
    ),
    (Seed.SAGE to true) to mapOf(
        "surface" to hex("#11140F"), "container" to hex("#1F241D"), "outline" to hex("#8C9388"),
        "onSurface" to hex("#E1E4DA"), "onSurfaceVariant" to hex("#C2C8BC"),
        "primary" to hex("#A1D39A"), "onPrimary" to hex("#0A390F"),
        "primaryContainer" to hex("#235024"), "onPrimaryContainer" to hex("#BCF0B4"),
        "secondaryContainer" to hex("#3C4B37"), "onSecondaryContainer" to hex("#D7E8CD"),
        "tertiaryContainer" to hex("#1E4D50"), "onTertiaryContainer" to hex("#BCEBEE")
    ),
    (Seed.OCEAN to false) to mapOf(
        "surface" to hex("#F7F9FF"), "container" to hex("#E2E7F0"), "outline" to hex("#73777F"),
        "onSurface" to hex("#191C20"), "onSurfaceVariant" to hex("#43474E"),
        "primary" to hex("#36618E"), "onPrimary" to hex("#FFFFFF"),
        "primaryContainer" to hex("#D1E4FF"), "onPrimaryContainer" to hex("#001D36"),
        "secondaryContainer" to hex("#D7E3F7"), "onSecondaryContainer" to hex("#101C2B"),
        "tertiaryContainer" to hex("#F2DAFF"), "onTertiaryContainer" to hex("#251431")
    ),
    (Seed.OCEAN to true) to mapOf(
        "surface" to hex("#111418"), "container" to hex("#1E2126"), "outline" to hex("#8D9199"),
        "onSurface" to hex("#E1E2E8"), "onSurfaceVariant" to hex("#C3C6CF"),
        "primary" to hex("#A0CAFD"), "onPrimary" to hex("#003258"),
        "primaryContainer" to hex("#194975"), "onPrimaryContainer" to hex("#D1E4FF"),
        "secondaryContainer" to hex("#3B4858"), "onSecondaryContainer" to hex("#D7E3F7"),
        "tertiaryContainer" to hex("#523F5F"), "onTertiaryContainer" to hex("#F2DAFF")
    ),
    (Seed.ROSE to false) to mapOf(
        "surface" to hex("#FFF8F7"), "container" to hex("#F5E5E4"), "outline" to hex("#857374"),
        "onSurface" to hex("#22191A"), "onSurfaceVariant" to hex("#524344"),
        "primary" to hex("#8F4A4E"), "onPrimary" to hex("#FFFFFF"),
        "primaryContainer" to hex("#FFDADA"), "onPrimaryContainer" to hex("#3B0810"),
        "secondaryContainer" to hex("#F5DDDB"), "onSecondaryContainer" to hex("#2C1515"),
        "tertiaryContainer" to hex("#FFDCC1"), "onTertiaryContainer" to hex("#2E1500")
    ),
    (Seed.ROSE to true) to mapOf(
        "surface" to hex("#1A1112"), "container" to hex("#2A1F20"), "outline" to hex("#A08C8D"),
        "onSurface" to hex("#F0DEDF"), "onSurfaceVariant" to hex("#D7C1C2"),
        "primary" to hex("#FFB3B5"), "onPrimary" to hex("#561D23"),
        "primaryContainer" to hex("#733338"), "onPrimaryContainer" to hex("#FFDADA"),
        "secondaryContainer" to hex("#5D3F40"), "onSecondaryContainer" to hex("#FFDAD9"),
        "tertiaryContainer" to hex("#6C3A0C"), "onTertiaryContainer" to hex("#FFDCC1")
    ),
    (Seed.AMBER to false) to mapOf(
        "surface" to hex("#FFF8F2"), "container" to hex("#F3E9DC"), "outline" to hex("#807667"),
        "onSurface" to hex("#1F1B13"), "onSurfaceVariant" to hex("#4E4639"),
        "primary" to hex("#7C5800"), "onPrimary" to hex("#FFFFFF"),
        "primaryContainer" to hex("#FFDEA6"), "onPrimaryContainer" to hex("#271900"),
        "secondaryContainer" to hex("#F4E0BF"), "onSecondaryContainer" to hex("#261A04"),
        "tertiaryContainer" to hex("#D1EBC3"), "onTertiaryContainer" to hex("#0D2007")
    ),
    (Seed.AMBER to true) to mapOf(
        "surface" to hex("#17130B"), "container" to hex("#262117"), "outline" to hex("#9A8F80"),
        "onSurface" to hex("#EBE1D4"), "onSurfaceVariant" to hex("#D1C5B4"),
        "primary" to hex("#F0BF5B"), "onPrimary" to hex("#412D00"),
        "primaryContainer" to hex("#5E4200"), "onPrimaryContainer" to hex("#FFDEA6"),
        "secondaryContainer" to hex("#55452A"), "onSecondaryContainer" to hex("#F4E0BF"),
        "tertiaryContainer" to hex("#384C30"), "onTertiaryContainer" to hex("#D1EBC3")
    )
)

fun seedColorScheme(seed: Seed, dark: Boolean): ColorScheme =
    build(palettes.getValue(seed to dark), dark)
