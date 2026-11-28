package com.tileyou.launcher.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.R
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.packTiles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs

/** How far the last screen will give before a new one opens. */
const val NewPageStretchDp = 72f

/**
 * The dragged tile's gesture stays on the screen it started on. This bridge carries
 * the finger position to an overlay, and the frame loop scrolls, turns pages, and
 * opens a temporary screen from it.
 */
class HomeDragBridge {
    var active by mutableStateOf(false)
    var closing by mutableStateOf(false)
    var placed by mutableStateOf(false)
    var homeTile by mutableStateOf<HomeTile?>(null)
    var tileId by mutableStateOf<String?>(null)
    var sourcePageId by mutableStateOf<String?>(null)
    var visualTopLeft by mutableStateOf(Offset.Zero)
    var tileWidth by mutableStateOf(0f)
    var tileHeight by mutableStateOf(0f)
    var originX by mutableStateOf(0f)
    var originY by mutableStateOf(0f)
    var hoverPageId by mutableStateOf<String?>(null)
    var hoverIndex by mutableStateOf(0)
    var stretchPx by mutableStateOf(0f)
    var anchorScroll by mutableStateOf(0)
    var anchorProgress by mutableStateOf(0f)
    var anchorStretch by mutableStateOf(0f)
    var anchorReady by mutableStateOf(false)
    /** Keeps the gesture tile from scrolling or sliding out of the clipped pager. */
    var compensationX by mutableStateOf(0f)
    var pageJob: Job? = null
    /** Window x of the finger. NaN until the root tracker has seen it. */
    var fingerX: Float = Float.NaN
    /** Screen created by this drag. Kept if the finger is still on the right when it lifts. */
    var openingPageId: String? = null
    val grids = mutableMapOf<String, PageGrid>()

    fun begin(
        tile: HomeTile,
        pageId: String,
        origin: Offset,
        width: Float,
        height: Float,
        window: Offset,
        index: Int,
        scroll: Int
    ) {
        homeTile = tile
        tileId = tile.tile.id
        sourcePageId = pageId
        originX = origin.x
        originY = origin.y
        tileWidth = width
        tileHeight = height
        visualTopLeft = window + origin
        placed = true
        hoverPageId = pageId
        hoverIndex = index
        closing = false
        stretchPx = 0f
        anchorScroll = scroll
        anchorReady = false
        compensationX = 0f
        fingerX = Float.NaN
        openingPageId = null
        active = true
    }

    /** [topLeft] is the tile's top-left in the window, from the latest pointer event. */
    fun locate(topLeft: Offset) {
        if (!active || closing) return
        visualTopLeft = topLeft
        placed = true
    }

    fun end() {
        pageJob?.cancel()
        pageJob = null
        active = false
        closing = false
        placed = false
        homeTile = null
        tileId = null
        sourcePageId = null
        hoverPageId = null
        stretchPx = 0f
        anchorReady = false
        compensationX = 0f
        fingerX = Float.NaN
        openingPageId = null
        tileWidth = 0f
        tileHeight = 0f
    }
}

class PageGrid {
    var window: Offset = Offset.Zero
    var cell: Float = 0f
    var row: Float = 0f
    var gap: Float = 0f
    var columns: Int = 4
    var scroll: ScrollState? = null
}

val LocalHomeDrag = staticCompositionLocalOf { HomeDragBridge() }

/** Drop callback the screen-level watcher invokes if the tile's own gesture is clipped away. */
class DragDrop(var drop: (String, String, Int) -> Unit = { _, _, _ -> })

/**
 * Follows the finger from the root of the screen, which does not scroll or clip.
 * The tile's own gesture normally does this too. If that node slides out of the
 * pager, this keeps the tile on the finger until the finger lifts.
 */
fun Modifier.followHomeDrag(
    bridge: HomeDragBridge,
    rootInWindow: () -> Offset,
    drop: DragDrop
): Modifier = pointerInput(bridge) {
    var tracking = false
    var pointerId: PointerId? = null
    var fingerStart = Offset.Zero
    var visualStart = Offset.Zero
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (!bridge.active) {
                tracking = false
                pointerId = null
                continue
            }
            val change = pointerId?.let { id -> event.changes.firstOrNull { it.id == id } }
                ?: event.changes.firstOrNull()
            if (change == null) continue
            if (pointerId == null) pointerId = change.id
            val finger = rootInWindow() + change.position
            bridge.fingerX = finger.x
            if (!tracking) {
                tracking = true
                fingerStart = finger
                visualStart = bridge.visualTopLeft
            }
            if (!change.pressed) {
                val id = bridge.tileId
                val page = bridge.hoverPageId
                if (id != null && page != null) drop.drop(id, page, bridge.hoverIndex)
                else bridge.end()
                tracking = false
                pointerId = null
            } else {
                bridge.locate(visualStart + (finger - fingerStart))
            }
        }
    }
}

/**
 * Index into the tiles on a screen with the dragged tile removed. The current slot
 * stays until another is clearly closer, so the hole does not flicker.
 */
fun insertionIndex(
    tiles: List<Tile>,
    incoming: Tile,
    center: Offset,
    cell: Float,
    row: Float,
    gap: Float,
    columns: Int,
    current: Int,
    marginPx: Float
): Int {
    val base = tiles.filter { it.id != incoming.id }
    val stay = current.coerceIn(0, base.size)
    fun distance(index: Int): Float {
        val list = base.toMutableList().apply { add(index, incoming) }
        val item = packTiles(list, columns).first { it.tile.id == incoming.id }
        val span = item.tile.size.spanColumns(columns)
        val rows = item.tile.size.spanRows(columns)
        val cx = (cell + gap) * item.col + (cell * span + gap * (span - 1)) / 2f
        val cy = (row + gap) * item.row + (row * rows + gap * (rows - 1)) / 2f
        val dx = cx - center.x
        val dy = cy - center.y
        return dx * dx + dy * dy
    }
    val stayDistance = distance(stay)
    var best = stay
    var bestDistance = stayDistance
    for (index in 0..base.size) {
        if (index == stay) continue
        val d = distance(index)
        if (d < bestDistance) {
            best = index
            bestDistance = d
        }
    }
    val margin = marginPx * marginPx
    return if (best != stay && stayDistance - bestDistance > margin) best else stay
}

/**
 * While a tile is held: scroll the screen under it, turn to the next home screen
 * after a short dwell at the edge, and on the last screen resist before opening
 * a blank one. All apps is never a drop target. The left edge of the first screen
 * does nothing.
 */
suspend fun CoroutineScope.driveHomeDrag(
    bridge: HomeDragBridge,
    pagerOrigin: () -> Offset,
    widthPx: () -> Float,
    heightPx: () -> Float,
    density: Float,
    pageIds: () -> List<String>,
    progress: Animatable<Float, AnimationVector1D>,
    settle: AnimationSpec<Float>,
    pageCount: () -> Int,
    maxPages: Int,
    tilesOn: (String) -> List<Tile>,
    isProvisional: (String) -> Boolean,
    createPage: () -> String?,
    discardPage: suspend (String) -> Unit,
    haptic: () -> Unit
) {
    val edge = 36f * density
    val zone = 64f * density
    val maxStretch = NewPageStretchDp * density
    val dock = 132f * density
    var edgeDir = 0
    var edgeSince = 0L
    var readyAt = 0L
    var stretchHold = 0L
    var createCooldownUntil = 0L
    var suppressDiscardUntil = 0L
    var startCenterX = 0f
    var startCenterReady = false
    var startFingerX = Float.NaN
    while (isActive && bridge.active) {
        val now = withFrameNanos { it }
        if (!bridge.active || bridge.closing || !bridge.placed) continue
        val width = widthPx()
        val height = heightPx()
        if (width < 1f || bridge.tileWidth < 1f) continue
        val ids = pageIds()
        if (ids.isEmpty()) continue
        val origin = pagerOrigin()
        val centerX = bridge.visualTopLeft.x + bridge.tileWidth / 2f
        val centerY = bridge.visualTopLeft.y + bridge.tileHeight / 2f
        val localX = centerX - origin.x
        if (!startCenterReady) {
            startCenterX = centerX
            startCenterReady = true
        }
        val draggedLeft = startCenterX - centerX > 32f * density
        val draggedRight = centerX - startCenterX > 32f * density
        if (startFingerX.isNaN() && !bridge.fingerX.isNaN()) startFingerX = bridge.fingerX
        val pointerLocal = if (bridge.fingerX.isNaN()) localX else bridge.fingerX - origin.x
        val fingerMovedRight = !startFingerX.isNaN() && !bridge.fingerX.isNaN() &&
            bridge.fingerX - startFingerX > 32f * density
        val movedRight = draggedRight || fingerMovedRight
        val prog = progress.value
        val stretch = bridge.stretchPx

        var found = 0
        for (index in ids.indices) {
            val left = origin.x + (index - prog) * width - stretch
            if (centerX >= left) found = index
        }
        val previousId = bridge.hoverPageId
        val previousIndex = previousId?.let { ids.indexOf(it) } ?: -1
        if (previousIndex >= 0 && previousIndex != found) {
            val boundary = origin.x + (maxOf(previousIndex, found) - prog) * width - stretch
            val margin = 24f * density
            val crossed = if (found > previousIndex) centerX > boundary + margin else centerX < boundary - margin
            if (!crossed) found = previousIndex
        }
        // Stay on the new screen while the finger is still on the right. The tile's
        // own coordinates jump when the pager moves, so the finger is the authority.
        val openingId = bridge.openingPageId
        val openingIndex = openingId?.let { ids.indexOf(it) } ?: -1
        val fingerOnRight = pointerLocal >= width * 0.4f
        if (openingIndex >= 0 && fingerOnRight) found = openingIndex
        if (prog > ids.lastIndex + 0.15f) {
            bridge.pageJob?.cancel()
            bridge.pageJob = null
            progress.snapTo(ids.lastIndex.toFloat())
        }
        val pending = bridge.openingPageId
        if (!bridge.closing && pending != null && ids.contains(pending)) {
            val index = ids.indexOf(pending)
            if (index in ids.indices && bridge.pageJob?.isActive != true && abs(progress.value - index) > 0.05f) {
                bridge.pageJob = launch { progress.animateTo(index.toFloat(), settle) }
            }
        }
        val hoverId = ids[found.coerceIn(0, ids.lastIndex)]
        if (hoverId != bridge.hoverPageId) {
            bridge.hoverIndex = 0
            bridge.hoverPageId = hoverId
        }
        val incoming = bridge.homeTile?.tile
        val grid = bridge.grids[hoverId]
        if (incoming != null && grid != null && grid.cell > 1f && grid.window != Offset.Zero) {
            val local = Offset(centerX - grid.window.x, centerY - grid.window.y)
            bridge.hoverIndex = insertionIndex(
                tiles = tilesOn(hoverId),
                incoming = incoming,
                center = local,
                cell = grid.cell,
                row = grid.row,
                gap = grid.gap,
                columns = grid.columns,
                current = bridge.hoverIndex,
                marginPx = 20f * density
            )
        }

        val scroll = grid?.scroll
        if (scroll != null) {
            val localTop = bridge.visualTopLeft.y - origin.y
            val localBottom = localTop + bridge.tileHeight
            when {
                localTop < zone -> {
                    val depth = ((zone - localTop) / zone).coerceIn(0f, 1f)
                    scroll.dispatchRawDelta(-(1.5f + 4.5f * depth) * density)
                }
                localBottom > height - dock -> {
                    val depth = ((localBottom - (height - dock)) / zone).coerceIn(0f, 1f)
                    scroll.dispatchRawDelta((1.5f + 4.5f * depth) * density)
                }
            }
        }

        val onLast = found == ids.lastIndex
        val tileIntoRight = if (draggedRight) (localX - (width - edge)).coerceAtLeast(0f) else 0f
        val fingerIntoRight = if (movedRight) (pointerLocal - (width - edge)).coerceAtLeast(0f) else 0f
        val intoRight = maxOf(tileIntoRight, fingerIntoRight)
        val intoLeft = draggedLeft && localX < edge
        val noNext = found >= ids.lastIndex
        val atMax = pageCount() >= maxPages
        if (bridge.openingPageId == null && onLast && noNext && intoRight > 0f && !atMax && now >= createCooldownUntil && bridge.pageJob?.isActive != true) {
            val depth = (intoRight / edge).coerceIn(0f, 1f)
            val target = depth * maxStretch
            bridge.stretchPx += (target - bridge.stretchPx) * 0.35f
            if (depth > 0.72f && bridge.stretchPx > maxStretch * 0.55f) {
                if (stretchHold == 0L) stretchHold = now
                if (now - stretchHold > 320_000_000L) {
                    val created = createPage()
                    stretchHold = 0L
                    bridge.stretchPx = 0f
                    if (created != null) {
                        haptic()
                        createCooldownUntil = now + 600_000_000L
                        suppressDiscardUntil = now + 150_000_000L
                        bridge.openingPageId = created
                        bridge.hoverPageId = created
                        bridge.hoverIndex = 0
                    }
                }
            } else {
                stretchHold = 0L
            }
        } else {
            if (bridge.stretchPx > 0f) {
                bridge.stretchPx *= 0.65f
                if (bridge.stretchPx < 1f) bridge.stretchPx = 0f
            }
            stretchHold = 0L
            val dir = when {
                intoLeft && found > 0 -> -1
                intoRight > 0f && found < ids.lastIndex -> 1
                else -> 0
            }
            val busy = bridge.pageJob?.isActive == true
            if (dir == 0 || busy || now < readyAt) {
                edgeDir = 0
            } else if (dir != edgeDir) {
                edgeDir = dir
                edgeSince = now
            } else if (now - edgeSince > 400_000_000L && !bridge.closing) {
                val targetIndex = (found + dir).coerceIn(0, ids.lastIndex)
                haptic()
                edgeDir = 0
                readyAt = now + 320_000_000L
                bridge.pageJob?.cancel()
                bridge.pageJob = launch { progress.animateTo(targetIndex.toFloat(), settle) }
            }
        }

        val opening = bridge.openingPageId
        if (opening != null && !fingerOnRight && now > suppressDiscardUntil && bridge.stretchPx < 1f) {
            bridge.openingPageId = null
            bridge.pageJob?.cancel()
            bridge.pageJob = null
            discardPage(opening)
        }
    }
}

@Composable
fun NewPageEdge(widthPx: Float, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val maxPx = with(density) { NewPageStretchDp.dp.toPx() }
    val fraction = if (maxPx <= 0f) 0f else (widthPx / maxPx).coerceIn(0f, 1f)
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.width(with(density) { widthPx.toDp() }).fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(3.dp)
                .fillMaxHeight(0.42f)
                .background(
                    scheme.primary.copy(alpha = 0.35f + 0.65f * fraction),
                    RoundedCornerShape(2.dp)
                )
        )
        if (fraction > 0.45f) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.add_screen),
                tint = scheme.primary.copy(alpha = ((fraction - 0.45f) / 0.55f).coerceIn(0f, 1f))
            )
        }
    }
}
