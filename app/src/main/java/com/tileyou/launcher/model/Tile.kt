package com.tileyou.launcher.model

import com.tileyou.launcher.data.AppInfo

/**
 * Tile sizes per §4. Only three sizes plus the calendar strip.
 * The home grid is four columns wide; a strip spans all four in a single row.
 */
enum class TileSize(val columns: Int, val rows: Int) {
    SMALL(1, 1),
    MEDIUM(2, 2),
    WIDE(4, 2),
    STRIP(4, 1)
}

/** User-chosen corner treatment (§4). */
enum class TileShape { ROUND, SOFT, SQUARE }

/** Tonal color role a tile occupies (§2 / §4). */
enum class TileRole { PRIMARY, PRIMARY_CONTAINER, SECONDARY_CONTAINER, TERTIARY_CONTAINER, CONTAINER }

/**
 * Pinned apps take roles from this cycle by pin order (§4). Solid `primary` is
 * reserved for hero tiles (weather, calendar strip, all-apps button, letter tiles).
 */
private val RoleCycle = listOf(
    TileRole.PRIMARY_CONTAINER,
    TileRole.SECONDARY_CONTAINER,
    TileRole.TERTIARY_CONTAINER,
    TileRole.CONTAINER
)

fun roleForOrder(order: Int): TileRole =
    RoleCycle[Math.floorMod(order, RoleCycle.size)]

data class Tile(
    val id: String,
    val packageName: String,
    val size: TileSize = TileSize.MEDIUM,
    val order: Int = 0
)

/** A tile joined with the app it points at (null if the app was uninstalled). */
data class HomeTile(val tile: Tile, val app: AppInfo?) {
    val role: TileRole get() = roleForOrder(tile.order)
}

data class PlacedTile(val tile: Tile, val col: Int, val row: Int)

/**
 * Dense row-major packer over a fixed 4-column grid (§4). Places each tile at the
 * topmost position (leftmost on ties) where it fits, so holes are backfilled.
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
            for (i in c until c + w) if (colHeights[i] > max) max = colHeights[i]
            if (max < bestRow) { bestRow = max; bestCol = c }
        }
        for (i in bestCol until bestCol + w) colHeights[i] = bestRow + h
        PlacedTile(tile, bestCol, bestRow)
    }
}
