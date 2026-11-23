package com.tileyou.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.ui.theme.DarkMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.prefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "prefs")

/** User preferences: tile shape, dark mode, live tiles, and first-run seeding. */
class PrefsStore(private val context: Context) {

    private val shapeKey = stringPreferencesKey("tile_shape")
    private val darkModeKey = stringPreferencesKey("dark_mode")
    private val liveKey = booleanPreferencesKey("live_tiles")
    private val seededKey = booleanPreferencesKey("seeded")

    val shape: Flow<TileShape> = context.prefsDataStore.data.map { p ->
        runCatching { TileShape.valueOf(p[shapeKey] ?: "ROUND") }.getOrDefault(TileShape.ROUND)
    }

    val darkMode: Flow<DarkMode> = context.prefsDataStore.data.map { p ->
        runCatching { DarkMode.valueOf(p[darkModeKey] ?: "SYSTEM") }.getOrDefault(DarkMode.SYSTEM)
    }

    val liveTiles: Flow<Boolean> = context.prefsDataStore.data.map { p -> p[liveKey] ?: true }

    val seeded: Flow<Boolean> = context.prefsDataStore.data.map { p -> p[seededKey] ?: false }

    suspend fun setShape(shape: TileShape) {
        context.prefsDataStore.edit { it[shapeKey] = shape.name }
    }

    suspend fun setDarkMode(mode: DarkMode) {
        context.prefsDataStore.edit { it[darkModeKey] = mode.name }
    }

    suspend fun setLiveTiles(enabled: Boolean) {
        context.prefsDataStore.edit { it[liveKey] = enabled }
    }

    suspend fun setSeeded() {
        context.prefsDataStore.edit { it[seededKey] = true }
    }
}
