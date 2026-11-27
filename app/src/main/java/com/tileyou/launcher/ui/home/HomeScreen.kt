package com.tileyou.launcher.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tileyou.launcher.R
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.PlacedTile
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.model.gridColumnsFor
import com.tileyou.launcher.model.packTiles
import com.tileyou.launcher.live.LiveKind
import com.tileyou.launcher.live.liveKind
import com.tileyou.launcher.ui.components.LookAndSettings
import com.tileyou.launcher.ui.home.tiles.ClockTile
import com.tileyou.launcher.ui.home.tiles.SystemLiveTile
import com.tileyou.launcher.ui.live.rememberTicker
import com.tileyou.launcher.ui.theme.LocalLiveTiles
import com.tileyou.launcher.ui.theme.LocalTileShape
import com.tileyou.launcher.ui.theme.pageInk
import com.tileyou.launcher.ui.theme.pageTextStyle
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val TimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val WeekdayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
private val DateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

@Composable
fun HomeScreen(
    homeTiles: List<HomeTile>,
    isEditMode: Boolean,
    onTileTap: (HomeTile) -> Unit,
    onTileLongPress: (Tile) -> Unit,
    onRemoveTile: (Tile) -> Unit,
    onResizeTile: (Tile, TileSize) -> Unit,
    onMoveTile: (String, Int) -> Unit,
    onDragFinished: () -> Unit,
    onDoneEditing: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenTileYouSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAllApps: () -> Unit,
    onTuneBounds: (Rect) -> Unit = {},
    onSettingsBounds: (Rect) -> Unit = {},
    onTileBounds: (Rect) -> Unit = {},
    onClearWallpaper: Boolean = false,
    wallpaperDarkText: Boolean = false,
    solidDarkText: Boolean? = null,
    midColumns: Int = 2,
    modifier: Modifier = Modifier
) {
    val shape = LocalTileShape.current
    val liveEnabled = LocalLiveTiles.current
    val tick = rememberTicker(enabled = liveEnabled)
    val contrast = onClearWallpaper || solidDarkText != null
    val ink = pageInk(contrast, solidDarkText ?: wallpaperDarkText)
    val muted = if (contrast) ink.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val textStyle = pageTextStyle(onClearWallpaper, wallpaperDarkText)

    BoxWithConstraints(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        val editMode = rememberUpdatedState(isEditMode)
        val dismiss = rememberUpdatedState(onDoneEditing)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (!editMode.value) return@awaitEachGesture
                        var total = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            if (!change.pressed) {
                                if (abs(total.x) <= slop && abs(total.y) <= slop) dismiss.value()
                                break
                            }
                            total += change.position - change.previousPosition
                            if (abs(total.x) > slop || abs(total.y) > slop) break
                        }
                    }
                }
                .padding(horizontal = 16.dp)
        ) {
            Header(
                isEditMode = isEditMode,
                ink = ink,
                muted = muted,
                textStyle = textStyle,
                onOpenCustomize = onOpenCustomize,
                onOpenTileYouSettings = onOpenTileYouSettings,
                onOpenSystemSettings = onOpenSystemSettings,
                onTuneBounds = onTuneBounds,
                onSettingsBounds = onSettingsBounds,
                onDoneEditing = onDoneEditing
            )
            Spacer(Modifier.height(12.dp))
            if (GlanceChips(onOpenClock = { })) {
                Spacer(Modifier.height(16.dp))
            }
            TileGrid(
                homeTiles = homeTiles,
                isEditMode = isEditMode,
                liveEnabled = liveEnabled,
                emptyColor = muted,
                emptyStyle = textStyle,
                shape = shape,
                tick = tick,
                onTileTap = onTileTap,
                onTileLongPress = onTileLongPress,
                onRemoveTile = onRemoveTile,
                onResizeTile = onResizeTile,
                onMoveTile = onMoveTile,
                onDragFinished = onDragFinished,
                onTileBounds = onTileBounds,
                midColumns = midColumns
            )
            Spacer(Modifier.height(96.dp).navigationBarsPadding())
        }

        Dock(
            onOpenSearch = onOpenSearch,
            onOpenAllApps = onOpenAllApps,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun Header(
    isEditMode: Boolean,
    ink: Color,
    muted: Color,
    textStyle: TextStyle,
    onOpenCustomize: () -> Unit,
    onOpenTileYouSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onTuneBounds: (Rect) -> Unit,
    onSettingsBounds: (Rect) -> Unit,
    onDoneEditing: () -> Unit
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            val untilNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
            kotlinx.coroutines.delay(untilNextMinute.coerceAtLeast(1_000L))
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isEditMode) {
            Text(
                text = stringResource(R.string.edit_home),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = (-0.6).sp,
                color = ink,
                style = textStyle,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(20.dp)
            ) {
                androidx.compose.material3.Button(
                    onClick = onDoneEditing,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(stringResource(R.string.done))
                }
            }
        } else {
            Text(
                text = now.format(TimeFmt),
                fontSize = 48.sp,
                fontWeight = FontWeight.ExtraLight,
                letterSpacing = (-1.2).sp,
                lineHeight = 48.sp,
                color = ink,
                style = textStyle
            )
            Column(modifier = Modifier.weight(1f).padding(start = 14.dp, end = 12.dp)) {
                Text(
                    text = now.format(WeekdayFmt).lowercase(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = muted,
                    style = textStyle
                )
                Text(
                    text = now.format(DateFmt).lowercase(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = ink,
                    style = textStyle
                )
            }
            LookAndSettings(
                onOpenCustomize = onOpenCustomize,
                onOpenTileYouSettings = onOpenTileYouSettings,
                onOpenSystemSettings = onOpenSystemSettings,
                onTuneBounds = onTuneBounds,
                onSettingsBounds = onSettingsBounds
            )
        }
    }
}

@Composable
private fun TileGrid(
    homeTiles: List<HomeTile>,
    isEditMode: Boolean,
    liveEnabled: Boolean,
    emptyColor: Color,
    emptyStyle: TextStyle,
    shape: TileShape,
    tick: Int,
    onTileTap: (HomeTile) -> Unit,
    onTileLongPress: (Tile) -> Unit,
    onRemoveTile: (Tile) -> Unit,
    onResizeTile: (Tile, TileSize) -> Unit,
    onMoveTile: (String, Int) -> Unit,
    onDragFinished: () -> Unit,
    onTileBounds: (Rect) -> Unit,
    midColumns: Int
) {
    val columns = gridColumnsFor(midColumns)
    val gap = 8.dp
    val move: AnimationSpec<Dp> = remember {
        tween(durationMillis = 180, easing = FastOutSlowInEasing)
    }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var draggingId by remember { mutableStateOf<String?>(null) }
    var hoverIndex by remember { mutableStateOf(-1) }
    val origin = remember { mutableStateOf(Offset.Zero) }
    val finger = remember { mutableStateOf(Offset.Zero) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellSize = (maxWidth - gap * (columns - 1)) / columns
        // A square cell makes small and medium tiles square. The gap cancels on
        // a 2×2 medium tile, so its outer shape is square too.
        val rowHeight = cellSize
        val tiles = homeTiles.map { it.tile }
        val fromIndex = draggingId?.let { id -> tiles.indexOfFirst { it.id == id } } ?: -1
        val shown = if (fromIndex >= 0 && hoverIndex in tiles.indices && hoverIndex != fromIndex) {
            packTiles(movedTiles(tiles, fromIndex, hoverIndex), columns)
        } else {
            packTiles(tiles, columns)
        }
        val totalRows = shown.maxOfOrNull { it.row + it.tile.size.spanRows(columns) } ?: 0
        val anchorId = shown.minByOrNull { it.row * 8 + it.col }?.tile?.id
        val gridHeight by animateDpAsState(
            targetValue = rowHeight * totalRows + gap * maxOf(0, totalRows - 1),
            animationSpec = move,
            label = "gridHeight"
        )

        fun topLeft(list: List<PlacedTile>, id: String): Offset {
            val item = list.firstOrNull { it.tile.id == id } ?: return Offset.Zero
            return with(density) {
                Offset(
                    ((cellSize + gap) * item.col).toPx(),
                    ((rowHeight + gap) * item.row).toPx()
                )
            }
        }

        if (homeTiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp)
                    .onGloballyPositioned { onTileBounds(it.boundsInRoot()) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.empty_hint),
                    style = MaterialTheme.typography.bodyLarge.merge(emptyStyle),
                    color = emptyColor
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
            ) {
                shown.forEach { placedTile ->
                    val homeTile = homeTiles.firstOrNull { it.tile.id == placedTile.tile.id } ?: return@forEach
                    val id = placedTile.tile.id
                    val dragging = draggingId == id
                    key(id) {
                        val targetX = (cellSize + gap) * placedTile.col
                        val targetY = (rowHeight + gap) * placedTile.row
                        val span = placedTile.tile.size.spanColumns(columns)
                        val rows = placedTile.tile.size.spanRows(columns)
                        val targetW = cellSize * span + gap * (span - 1)
                        val targetH = rowHeight * rows + gap * (rows - 1)
                        val posSpec = if (dragging) snap() else move
                        val animX by animateDpAsState(targetX, posSpec, label = "x")
                        val animY by animateDpAsState(targetY, posSpec, label = "y")
                        val w by animateDpAsState(targetW, move, label = "w")
                        val h by animateDpAsState(targetH, move, label = "h")
                        val tileModifier = Modifier
                            .then(
                                if (id == anchorId) {
                                    Modifier.onGloballyPositioned { onTileBounds(it.boundsInRoot()) }
                                } else {
                                    Modifier
                                }
                            )
                            .zIndex(if (dragging) 2f else 0f)
                            .offset {
                                if (draggingId == id) {
                                    IntOffset(origin.value.x.roundToInt(), origin.value.y.roundToInt())
                                } else {
                                    IntOffset(animX.toPx().roundToInt(), animY.toPx().roundToInt())
                                }
                            }
                            .size(w, h)

                        val dragStart = {
                            settleJob?.cancel()
                            origin.value = topLeft(packTiles(tiles, columns), id)
                            finger.value = Offset.Zero
                            hoverIndex = tiles.indexOfFirst { it.id == id }
                            draggingId = id
                        }
                        val dragDelta: (Offset) -> Unit = drag@{ delta ->
                            finger.value += delta
                            val item = tiles.firstOrNull { it.id == id } ?: return@drag
                            val span = item.size.spanColumns(columns)
                            val rows = item.size.spanRows(columns)
                            val half = with(density) {
                                Offset(
                                    (cellSize * span + gap * (span - 1)).toPx(),
                                    (rowHeight * rows + gap * (rows - 1)).toPx()
                                )
                            } / 2f
                            val next = bestInsertion(
                                tiles = tiles,
                                draggingId = id,
                                center = origin.value + finger.value + half,
                                cellSize = cellSize,
                                rowHeight = rowHeight,
                                gap = gap,
                                density = density,
                                current = hoverIndex,
                                columns = columns
                            )
                            if (next != hoverIndex) hoverIndex = next
                        }
                        val dragTranslation = {
                            if (draggingId == id) finger.value else Offset.Zero
                        }
                        val dragEnd = {
                            val from = tiles.indexOfFirst { it.id == id }
                            val target = hoverIndex
                            val landing = if (from >= 0 && target in tiles.indices && target != from) {
                                val reordered = movedTiles(tiles, from, target)
                                onMoveTile(id, target)
                                onDragFinished()
                                topLeft(packTiles(reordered, columns), id) - origin.value
                            } else {
                                Offset.Zero
                            }
                            hoverIndex = -1
                            val start = finger.value
                            settleJob = scope.launch {
                                val travel = Animatable(start, Offset.VectorConverter)
                                travel.animateTo(landing, tween(180, easing = FastOutSlowInEasing)) {
                                    finger.value = value
                                }
                                if (draggingId == id) {
                                    draggingId = null
                                    finger.value = Offset.Zero
                                }
                            }
                        }

                        val kind = if (liveEnabled && placedTile.tile.shortcutId == null) {
                            liveKind(placedTile.tile.packageName)
                        } else {
                            null
                        }
                        if (kind == LiveKind.CLOCK) {
                            ClockTile(
                                tile = placedTile.tile,
                                app = homeTile.app,
                                shape = shape,
                                tick = tick,
                                isEditMode = isEditMode,
                                onTap = { onTileTap(homeTile) },
                                onLongPress = { onTileLongPress(homeTile.tile) },
                                onRemove = { onRemoveTile(homeTile.tile) },
                                onResize = { next -> onResizeTile(homeTile.tile, next) },
                                isDragging = dragging,
                                dragTranslation = dragTranslation,
                                onDragStart = dragStart,
                                onDragDelta = dragDelta,
                                onDragEnd = dragEnd,
                                modifier = tileModifier
                            )
                        } else if (kind != null) {
                            SystemLiveTile(
                                tile = placedTile.tile,
                                app = homeTile.app,
                                kind = kind,
                                shape = shape,
                                tick = tick,
                                isEditMode = isEditMode,
                                onTap = { onTileTap(homeTile) },
                                onLongPress = { onTileLongPress(homeTile.tile) },
                                onRemove = { onRemoveTile(homeTile.tile) },
                                onResize = { next -> onResizeTile(homeTile.tile, next) },
                                isDragging = dragging,
                                dragTranslation = dragTranslation,
                                onDragStart = dragStart,
                                onDragDelta = dragDelta,
                                onDragEnd = dragEnd,
                                modifier = tileModifier
                            )
                        } else {
                            AppTile(
                                homeTile = homeTile,
                                shape = shape,
                                isEditMode = isEditMode,
                                onTap = { onTileTap(homeTile) },
                                onLongPress = { onTileLongPress(homeTile.tile) },
                                onRemove = { onRemoveTile(homeTile.tile) },
                                onResize = { next -> onResizeTile(homeTile.tile, next) },
                                isDragging = dragging,
                                dragTranslation = dragTranslation,
                                onDragStart = dragStart,
                                onDragDelta = dragDelta,
                                onDragEnd = dragEnd,
                                modifier = tileModifier
                            )
                        }
                    }
                }
            }
        }
    }
}


private operator fun Offset.div(scale: Float) = Offset(x / scale, y / scale)

private fun movedTiles(tiles: List<Tile>, from: Int, to: Int): List<Tile> {
    if (from == to || from !in tiles.indices || to !in tiles.indices) return tiles
    return tiles.toMutableList().apply { add(to, removeAt(from)) }
}

/** Picks the list index whose packed slot sits closest to the finger, and keeps the current slot until another is clearly closer. */
private fun bestInsertion(
    tiles: List<Tile>,
    draggingId: String,
    center: Offset,
    cellSize: Dp,
    rowHeight: Dp,
    gap: Dp,
    density: Density,
    current: Int,
    columns: Int
): Int {
    val from = tiles.indexOfFirst { it.id == draggingId }
    if (from < 0) return current
    val stay = if (current in tiles.indices) current else from
    fun distance(index: Int): Float {
        val placed = packTiles(movedTiles(tiles, from, index), columns)
        val slot = slotCenter(placed, draggingId, cellSize, rowHeight, gap, density, columns)
        val dx = slot.x - center.x
        val dy = slot.y - center.y
        return sqrt(dx * dx + dy * dy)
    }
    val stayDist = distance(stay)
    var closest = stay
    var closestDist = stayDist
    for (index in tiles.indices) {
        if (index == stay) continue
        val d = distance(index)
        if (d < closestDist) {
            closest = index
            closestDist = d
        }
    }
    val margin = with(density) { 20.dp.toPx() }
    return if (closest != stay && stayDist - closestDist > margin) closest else stay
}

private fun slotCenter(
    placed: List<PlacedTile>,
    id: String,
    cellSize: Dp,
    rowHeight: Dp,
    gap: Dp,
    density: Density,
    columns: Int
): Offset {
    val item = placed.firstOrNull { it.tile.id == id } ?: return Offset.Zero
    val span = item.tile.size.spanColumns(columns)
    val rows = item.tile.size.spanRows(columns)
    val topLeft = with(density) {
        Offset(((cellSize + gap) * item.col).toPx(), ((rowHeight + gap) * item.row).toPx())
    }
    val size = with(density) {
        Offset(
            (cellSize * span + gap * (span - 1)).toPx(),
            (rowHeight * rows + gap * (rows - 1)).toPx()
        )
    }
    return topLeft + size / 2f
}
