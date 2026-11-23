package com.tileyou.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.tileDataStore: DataStore<Preferences> by preferencesDataStore(name = "tiles")

/**
 * Persists the pinned-tile layout. Uses DataStore with a small JSON encoding so the
 * MVP has no code-gen dependency; it can be swapped for Room later.
 */
class PinnedTilesStore(private val context: Context) {

    private val tilesKey = stringPreferencesKey("pinned_tiles_json")

    val tiles: Flow<List<Tile>> = context.tileDataStore.data.map { prefs ->
        decode(prefs[tilesKey])
    }

    suspend fun save(tiles: List<Tile>) {
        context.tileDataStore.edit { prefs ->
            prefs[tilesKey] = encode(tiles)
        }
    }

    private fun encode(tiles: List<Tile>): String {
        val array = JSONArray()
        tiles.forEach { tile ->
            array.put(
                JSONObject()
                    .put("package", tile.packageName)
                    .put("size", tile.size.name)
                    .put("order", tile.order)
            )
        }
        return array.toString()
    }

    private fun decode(json: String?): List<Tile> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val packageName = obj.optString("package").takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                Tile(
                    id = packageName,
                    packageName = packageName,
                    size = runCatching { TileSize.valueOf(obj.optString("size")) }
                        .getOrDefault(TileSize.MEDIUM),
                    order = obj.optInt("order", 0)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
