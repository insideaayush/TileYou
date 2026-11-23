package com.tileyou.launcher.model

import com.tileyou.launcher.data.AppInfo

/**
 * Tile sizes in grid cells, mirroring the classic Lumia start screen.
 * The home grid is four columns wide.
 */
enum class TileSize(val columns: Int, val rows: Int) {
    SMALL(1, 1),
    MEDIUM(2, 2),
    WIDE(4, 2),
    LARGE(4, 4)
}

data class Tile(
    val id: String,
    val packageName: String,
    val size: TileSize = TileSize.MEDIUM,
    val order: Int = 0
)

/** A tile joined with the app it points at (null if the app was uninstalled). */
data class HomeTile(val tile: Tile, val app: AppInfo?)

data class PlacedTile(val tile: Tile, val col: Int, val row: Int)

/**
 * Packs tiles into a fixed-width grid the way a Lumia start screen does:
 * place each tile at the topmost position (leftmost on ties) where it fits,
 * so wide and large tiles occupy multiple cells without overlapping.
 */
fun packTiles(tiles: List<Tile>, columns: Int = 4): List<PlacedTile> {
    val colHeights = IntArray(columns) { 0 }
    return tiles.map { tile ->
        val w = tile.size.columns.coerceIn(1, columns)
        val h = tile.size.rows
        var bestCol = 0
        var bestRow = Int.MAX_VALUE
        for (c in 0..(columns - w)) {
            var max = 0
            for (i in c until c + w) {
                if (colHeights[i] > max) max = colHeights[i]
            }
            if (max < bestRow) {
                bestRow = max
                bestCol = c
            }
        }
        for (i in bestCol until bestCol + w) {
            colHeights[i] = bestRow + h
        }
        PlacedTile(tile, bestCol, bestRow)
    }
}
