package com.tileyou.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.tileyou.launcher.model.DefaultMidColumns
import com.tileyou.launcher.model.DefaultPageId
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.ui.theme.BackgroundKind
import com.tileyou.launcher.ui.theme.BackgroundStyle
import com.tileyou.launcher.ui.theme.DarkMode
import com.tileyou.launcher.ui.theme.IconScaleDefault
import com.tileyou.launcher.ui.theme.IconScaleMax
import com.tileyou.launcher.ui.theme.IconScaleMin
import com.tileyou.launcher.ui.theme.TileFill
import com.tileyou.launcher.ui.theme.TileTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.prefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "prefs")

/** User preferences: tile shape, dark mode, live tiles, and first-run seeding. */
class PrefsStore(private val context: Context) {

    private val shapeKey = stringPreferencesKey("tile_shape")
    private val darkModeKey = stringPreferencesKey("dark_mode")
    private val liveKey = booleanPreferencesKey("live_tiles")
    private val wallpaperKey = booleanPreferencesKey("show_wallpaper")
    private val backgroundKey = stringPreferencesKey("background_mode")
    private val backgroundKindKey = stringPreferencesKey("background_kind")
    private val wallpaperBlurKey = booleanPreferencesKey("wallpaper_blur")
    private val solidLightKey = intPreferencesKey("solid_light")
    private val solidLightSetKey = booleanPreferencesKey("solid_light_set")
    private val solidDarkKey = intPreferencesKey("solid_dark")
    private val solidDarkSetKey = booleanPreferencesKey("solid_dark_set")
    private val tileFillKey = stringPreferencesKey("tile_fill")
    private val tileFrostedKey = booleanPreferencesKey("tile_frosted")
    private val frostTintKey = booleanPreferencesKey("tile_frost_tint")
    private val customTileKey = stringPreferencesKey("custom_tile_colors")
    private val seededKey = booleanPreferencesKey("seeded")
    private val introKey = booleanPreferencesKey("intro_walkthrough")
    private val themeKey = stringPreferencesKey("tile_theme")
    private val iconScaleKey = stringPreferencesKey("icon_scale")
    private val iconScaleFactorKey = floatPreferencesKey("icon_scale_factor")
    private val iconScaleVersionKey = intPreferencesKey("icon_scale_version")
    private val homeColumnsKey = intPreferencesKey("home_columns")
    private val currentPageKey = stringPreferencesKey("current_page")
    private val autoPinKey = booleanPreferencesKey("auto_pin_new_apps")

    val shape: Flow<TileShape> = context.prefsDataStore.data.map { p ->
        runCatching { TileShape.valueOf(p[shapeKey] ?: "ROUND") }.getOrDefault(TileShape.ROUND)
    }

    val darkMode: Flow<DarkMode> = context.prefsDataStore.data.map { p ->
        runCatching { DarkMode.valueOf(p[darkModeKey] ?: "SYSTEM") }.getOrDefault(DarkMode.SYSTEM)
    }

    val liveTiles: Flow<Boolean> = context.prefsDataStore.data.map { p -> p[liveKey] ?: true }

    val background: Flow<BackgroundStyle> = context.prefsDataStore.data.map { p ->
        val kindName = p[backgroundKindKey]
        if (kindName != null) {
            val kind = runCatching { BackgroundKind.valueOf(kindName) }.getOrDefault(BackgroundKind.SOLID)
            BackgroundStyle(
                kind = kind,
                blur = p[wallpaperBlurKey] ?: false,
                solidLight = if (p[solidLightSetKey] == true) p[solidLightKey] else null,
                solidDark = if (p[solidDarkSetKey] == true) p[solidDarkKey] else null
            )
        } else {
            when (p[backgroundKey]) {
                "CLEAR" -> BackgroundStyle(BackgroundKind.WALLPAPER, blur = false)
                "FROSTED" -> BackgroundStyle(BackgroundKind.WALLPAPER, blur = true)
                null -> if (p[wallpaperKey] == true) {
                    BackgroundStyle(BackgroundKind.WALLPAPER, blur = false)
                } else {
                    BackgroundStyle()
                }
                else -> BackgroundStyle()
            }
        }
    }

    val tileFill: Flow<TileFill> = context.prefsDataStore.data.map { p ->
        when (p[tileFillKey]) {
            TileFill.CUSTOM.name -> TileFill.CUSTOM
            TileFill.SINGLE.name -> TileFill.SINGLE
            else -> TileFill.THEME
        }
    }

    val tileFrosted: Flow<Boolean> = context.prefsDataStore.data.map { p ->
        p[tileFrostedKey] ?: (p[tileFillKey] == "FROSTED")
    }

    val frostTint: Flow<Boolean> = context.prefsDataStore.data.map { p ->
        p[frostTintKey] ?: true
    }

    val customTileColors: Flow<List<Color>?> = context.prefsDataStore.data.map { p ->
        decodeColors(p[customTileKey])
    }

    val seeded: Flow<Boolean> = context.prefsDataStore.data.map { p -> p[seededKey] ?: false }

    val introDone: Flow<Boolean> = context.prefsDataStore.data.map { p -> p[introKey] ?: false }

    val theme: Flow<TileTheme> = context.prefsDataStore.data.map { p ->
        runCatching { TileTheme.valueOf(p[themeKey] ?: "SYSTEM") }.getOrDefault(TileTheme.SYSTEM)
    }

    val iconScale: Flow<Float> = context.prefsDataStore.data.map { p ->
        val version = p[iconScaleVersionKey] ?: 1
        val factor = if (version >= 3) {
            p[iconScaleFactorKey] ?: IconScaleDefault
        } else {
            legacyIconScale(p[iconScaleKey])
        }
        factor.coerceIn(IconScaleMin, IconScaleMax)
    }

    val autoPinNewApps: Flow<Boolean> = context.prefsDataStore.data.map { p -> p[autoPinKey] ?: false }

    val homeColumns: Flow<Int> = context.prefsDataStore.data.map { p ->
        (p[homeColumnsKey] ?: DefaultMidColumns).coerceIn(2, 4)
    }

    suspend fun setShape(shape: TileShape) {
        context.prefsDataStore.edit { it[shapeKey] = shape.name }
    }

    suspend fun setDarkMode(mode: DarkMode) {
        context.prefsDataStore.edit { it[darkModeKey] = mode.name }
    }

    suspend fun setLiveTiles(enabled: Boolean) {
        context.prefsDataStore.edit { it[liveKey] = enabled }
    }

    suspend fun setBackground(style: BackgroundStyle) {
        context.prefsDataStore.edit {
            it[backgroundKindKey] = style.kind.name
            it[wallpaperBlurKey] = style.blur
            val light = style.solidLight
            if (light != null) {
                it[solidLightKey] = light
                it[solidLightSetKey] = true
            } else {
                it.remove(solidLightKey)
                it[solidLightSetKey] = false
            }
            val dark = style.solidDark
            if (dark != null) {
                it[solidDarkKey] = dark
                it[solidDarkSetKey] = true
            } else {
                it.remove(solidDarkKey)
                it[solidDarkSetKey] = false
            }
            it.remove(backgroundKey)
            it.remove(wallpaperKey)
        }
    }

    suspend fun setTileFill(fill: TileFill) {
        context.prefsDataStore.edit { it[tileFillKey] = fill.name }
    }

    suspend fun setTileFrosted(enabled: Boolean) {
        context.prefsDataStore.edit { it[tileFrostedKey] = enabled }
    }

    suspend fun setFrostTint(enabled: Boolean) {
        context.prefsDataStore.edit { it[frostTintKey] = enabled }
    }

    /** The old frosted swatch becomes the separate frost switch, tint on. */
    suspend fun migrateTileFrost() {
        context.prefsDataStore.edit { prefs ->
            if (prefs[tileFillKey] == "FROSTED" && prefs[tileFrostedKey] == null) {
                prefs[tileFrostedKey] = true
                prefs[frostTintKey] = true
                prefs[tileFillKey] = TileFill.THEME.name
            }
        }
    }

    suspend fun setCustomTileColors(colors: List<Color>) {
        context.prefsDataStore.edit { it[customTileKey] = encodeColors(colors) }
    }

    suspend fun setTheme(theme: TileTheme) {
        context.prefsDataStore.edit { it[themeKey] = theme.name }
    }

    suspend fun setIconScale(factor: Float) {
        context.prefsDataStore.edit {
            it[iconScaleFactorKey] = factor.coerceIn(IconScaleMin, IconScaleMax)
            it[iconScaleVersionKey] = 3
        }
    }

    suspend fun setAutoPinNewApps(enabled: Boolean) {
        context.prefsDataStore.edit { it[autoPinKey] = enabled }
    }

    suspend fun setHomeColumns(count: Int) {
        context.prefsDataStore.edit { it[homeColumnsKey] = count.coerceIn(2, 4) }
    }

    val currentPage: Flow<String> = context.prefsDataStore.data.map { p ->
        p[currentPageKey] ?: DefaultPageId
    }

    suspend fun setCurrentPage(id: String) {
        context.prefsDataStore.edit { it[currentPageKey] = id }
    }

    /** Map the old named steps onto the slider. The old large step becomes the default. */
    suspend fun migrateIconScale() {
        context.prefsDataStore.edit { prefs ->
            if ((prefs[iconScaleVersionKey] ?: 1) >= 3) return@edit
            prefs[iconScaleFactorKey] = legacyIconScale(prefs[iconScaleKey])
            prefs[iconScaleVersionKey] = 3
        }
    }

    private fun encodeColors(colors: List<Color>): String =
        colors.joinToString(",") { "%08X".format(it.toArgb()) }

    private fun decodeColors(raw: String?): List<Color>? {
        val parts = raw?.split(",") ?: return null
        if (parts.size != 4) return null
        return parts.map { part ->
            val argb = runCatching { part.toLong(16).toInt() }.getOrNull() ?: return null
            Color(argb)
        }
    }

    private fun legacyIconScale(name: String?): Float = when (name) {
        "MEDIUM" -> 1.32f
        else -> IconScaleDefault
    }

    suspend fun setIntroDone(done: Boolean = true) {
        context.prefsDataStore.edit { it[introKey] = done }
    }

    suspend fun setSeeded() {
        context.prefsDataStore.edit { it[seededKey] = true }
    }
}
