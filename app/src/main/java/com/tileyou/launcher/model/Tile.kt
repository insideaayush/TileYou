package com.tileyou.launcher.model

import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.data.AppShortcut

/**
 * Tile sizes. The home grid is measured in mid-size tiles: 2, 3, or 4 across.
 * Each mid-size tile is two cells wide, so the cell grid is twice that.
 * A wide tile is two mid-size tiles across. A strip spans the whole row.
 */
enum class TileSize(val columns: Int, val rows: Int) {
    SMALL(1, 1),
    MEDIUM(2, 2),
    WIDE(4, 2),
    STRIP(4, 1);

    /** Cells this size occupies. A strip always takes the whole row. */
    fun spanColumns(gridColumns: Int): Int {
        val grid = gridColumns.coerceAtLeast(1)
        return if (this == STRIP) grid else columns.coerceIn(1, grid)
    }

    /**
     * Rows this size occupies. On the densest grid a one-cell strip would be too
     * short to read, so it keeps about the same height as the original bar.
     */
    fun spanRows(gridColumns: Int): Int = if (this == STRIP && gridColumns >= 8) 2 else rows
}

/** How many mid-size tiles fit on a row. Two matches the original home screen. */
const val DefaultMidColumns = 2

fun gridColumnsFor(midColumns: Int): Int = midColumns.coerceIn(2, 4) * 2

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
    val order: Int = 0,
    /** Set when this tile launches one of the app's own actions instead of the app. */
    val shortcutId: String? = null,
    val shortcutLabel: String? = null
)

/** Stable id for an app tile, or for one pinned action of that app. */
fun tileId(packageName: String, shortcutId: String? = null): String =
    if (shortcutId.isNullOrBlank()) packageName else "$packageName\u001f$shortcutId"

/** A tile joined with the app it points at (null if the app was uninstalled). */
data class HomeTile(
    val tile: Tile,
    val app: AppInfo?,
    val shortcut: AppShortcut? = null
) {
    val role: TileRole get() = roleForOrder(tile.order)
}

data class PlacedTile(val tile: Tile, val col: Int, val row: Int)

/**
 * Dense row-major packer. Places each tile at the topmost position (leftmost on
 * ties) where it fits, so holes are backfilled.
 */
fun packTiles(tiles: List<Tile>, columns: Int = gridColumnsFor(DefaultMidColumns)): List<PlacedTile> {
    val grid = columns.coerceAtLeast(1)
    val colHeights = IntArray(grid) { 0 }
    return tiles.map { tile ->
        val w = tile.size.spanColumns(grid)
        val h = tile.size.spanRows(grid)
        var bestCol = 0
        var bestRow = Int.MAX_VALUE
        for (c in 0..(grid - w)) {
            var max = 0
            for (i in c until c + w) if (colHeights[i] > max) max = colHeights[i]
            if (max < bestRow) { bestRow = max; bestCol = c }
        }
        for (i in bestCol until bestCol + w) colHeights[i] = bestRow + h
        PlacedTile(tile, bestCol, bestRow)
    }
}
