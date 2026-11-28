package com.tileyou.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tileyou.launcher.model.DefaultPageId
import com.tileyou.launcher.model.HomePage
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.model.tileId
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
    private val pagesKey = stringPreferencesKey("home_pages_json")

    val tiles: Flow<List<Tile>> = context.tileDataStore.data.map { prefs ->
        decode(prefs[tilesKey])
    }

    val pages: Flow<List<HomePage>> = context.tileDataStore.data.map { prefs ->
        decodePages(prefs[pagesKey])
    }

    suspend fun save(tiles: List<Tile>) {
        context.tileDataStore.edit { prefs ->
            prefs[tilesKey] = encode(tiles)
        }
    }

    suspend fun savePages(pages: List<HomePage>) {
        context.tileDataStore.edit { prefs ->
            prefs[pagesKey] = encodePages(pages.filter { !it.provisional })
        }
    }

    private fun encode(tiles: List<Tile>): String {
        val array = JSONArray()
        tiles.forEach { tile ->
            val obj = JSONObject()
                .put("package", tile.packageName)
                .put("size", tile.size.name)
                .put("order", tile.order)
            if (!tile.shortcutId.isNullOrBlank()) {
                obj.put("shortcut", tile.shortcutId)
                obj.put("label", tile.shortcutLabel.orEmpty())
            }
            if (tile.pageId != DefaultPageId) obj.put("page", tile.pageId)
            array.put(obj)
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
                val shortcutId = obj.optString("shortcut").takeIf { it.isNotBlank() }
                Tile(
                    id = tileId(packageName, shortcutId),
                    packageName = packageName,
                    size = runCatching { TileSize.valueOf(obj.optString("size")) }
                        .getOrDefault(TileSize.MEDIUM),
                    order = obj.optInt("order", 0),
                    shortcutId = shortcutId,
                    shortcutLabel = obj.optString("label").takeIf { it.isNotBlank() },
                    pageId = obj.optString("page").takeIf { it.isNotBlank() } ?: DefaultPageId
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun encodePages(pages: List<HomePage>): String {
        val array = JSONArray()
        pages.forEach { page ->
            array.put(
                JSONObject()
                    .put("id", page.id)
                    .put("hidden", page.hidden)
                    .put("fromPages", page.fromPages == true)
            )
        }
        return array.toString()
    }

    private fun decodePages(json: String?): List<HomePage> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                HomePage(
                    id = id,
                    hidden = obj.optBoolean("hidden", false),
                    fromPages = if (obj.has("fromPages")) obj.optBoolean("fromPages") else null
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
