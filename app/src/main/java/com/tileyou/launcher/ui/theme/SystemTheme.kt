package com.tileyou.launcher.ui.theme

import android.content.Context
import android.provider.Settings
import android.util.Log
import org.json.JSONObject

/**
 * The phone's wallpaper color style. Only names [android.content.theming.ThemeStyle]
 * accepts are written. An unknown name, such as FIDELITY, crashes the system wallpaper app.
 */
object SystemTheme {
    const val SETTING = "theme_customization_overlay_packages"
    private const val STYLE = "android.theme.customization.theme_style"
    private const val SOURCE = "android.theme.customization.color_source"
    private const val BOTH = "android.theme.customization.color_both"
    private const val PALETTE = "android.theme.customization.system_palette"
    private const val ACCENT = "android.theme.customization.accent_color"
    private const val HOME = "home_wallpaper"
    private const val PRESET = "preset"

    /**
     * Styles the system applies phone-wide. Fidelity, content, and neutral are
     * not here: writing them makes later style changes stop applying.
     */
    private val systemNames = mapOf(
        TileTheme.TONAL_SPOT to "TONAL_SPOT",
        TileTheme.VIBRANT to "VIBRANT",
        TileTheme.EXPRESSIVE to "EXPRESSIVE",
        TileTheme.RAINBOW to "RAINBOW",
        TileTheme.FRUIT_SALAD to "FRUIT_SALAD",
        TileTheme.MONOCHROME to "MONOCHROMATIC"
    )

    private val appliedStyles = systemNames.values.toSet()

    fun readStyle(context: Context): String? {
        val raw = runCatching {
            Settings.Secure.getString(context.contentResolver, SETTING)
        }.getOrNull() ?: return null
        return runCatching {
            JSONObject(raw).optString(STYLE).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    /** The system style name for this tile theme, or null when it must stay on the launcher. */
    fun systemName(theme: TileTheme): String? = systemNames[theme]

    /** Keep the wallpaper as the color source and change only the style. */
    fun apply(context: Context, styleName: String): Boolean {
        if (styleName !in appliedStyles) return false
        return edit(context) { json ->
            clearPreset(json)
            json.put(STYLE, styleName)
        }
    }

    /** Drop a custom seed so the wallpaper colors drive the phone again. */
    fun followWallpaper(context: Context): Boolean = edit(context) { json ->
        clearPreset(json)
    }

    /**
     * Build the phone accent from one chosen color. The second custom swatch,
     * or the single color, is that seed.
     */
    fun applySeed(context: Context, argb: Int): Boolean = edit(context) { json ->
        val hex = "%06X".format(argb and 0xFFFFFF)
        json.put(PALETTE, hex)
        json.put(ACCENT, hex)
        json.put(SOURCE, PRESET)
        // Tonal keeps the chosen hue. A style such as mono would turn it gray.
        json.put(STYLE, "TONAL_SPOT")
    }

    private fun clearPreset(json: JSONObject) {
        json.remove(PALETTE)
        json.remove(ACCENT)
        json.put(SOURCE, HOME)
    }

    private fun edit(context: Context, change: (JSONObject) -> Unit): Boolean {
        return runCatching {
            val current = Settings.Secure.getString(context.contentResolver, SETTING)
            val json = if (current.isNullOrBlank()) JSONObject() else JSONObject(current)
            if (!json.has(BOTH)) json.put(BOTH, "1")
            change(json)
            json.put("_applied_timestamp", System.currentTimeMillis())
            val written = Settings.Secure.putString(
                context.contentResolver,
                SETTING,
                json.toString()
            )
            if (!written) error("system color style was not written")
        }.onFailure { Log.w(TAG, "system color style", it) }.isSuccess
    }

    private const val TAG = "TileYou"
}
