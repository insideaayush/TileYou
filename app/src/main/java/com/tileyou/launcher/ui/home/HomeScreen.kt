package com.tileyou.launcher.ui.home

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tileyou.launcher.R
import com.tileyou.launcher.model.HomeTile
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

private val TimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val WeekdayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
private val DateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

@Composable
fun HomeScreen(
    pageId: String,
    homeTiles: List<HomeTile>,
    isEditMode: Boolean,
    onTileTap: (HomeTile) -> Unit,
    onTileLongPress: (Tile) -> Unit,
    onRemoveTile: (Tile) -> Unit,
    onResizeTile: (Tile, TileSize) -> Unit,
    onPlaceTile: (String, String, Int) -> Unit,
    onDoneEditing: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenTileYouSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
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

    val scroll = rememberScrollState()
    BoxWithConstraints(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        val editMode = rememberUpdatedState(isEditMode)
        val dismiss = rememberUpdatedState(onDoneEditing)
        Column(
            modifier = Modifier
                .verticalScroll(scroll)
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
                pageId = pageId,
                scroll = scroll,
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
                onPlaceTile = onPlaceTile,
                onTileBounds = onTileBounds,
                midColumns = midColumns
            )
            // Clears the fixed page dots and search bar.
            Spacer(Modifier.height(132.dp).navigationBarsPadding())
        }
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
    pageId: String,
    scroll: ScrollState,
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
    onPlaceTile: (String, String, Int) -> Unit,
    onTileBounds: (Rect) -> Unit,
    midColumns: Int
) {
    val columns = gridColumnsFor(midColumns)
    val gap = 8.dp
    val move: AnimationSpec<Dp> = remember {
        tween(durationMillis = 180, easing = FastOutSlowInEasing)
    }
    val density = LocalDensity.current
    val bridge = LocalHomeDrag.current
    val spot = remember(pageId) { PageGrid() }
    DisposableEffect(pageId) {
        onDispose { bridge.grids.remove(pageId) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellSize = (maxWidth - gap * (columns - 1)) / columns
        // A square cell makes small and medium tiles square. The gap cancels on
        // a 2×2 medium tile, so its outer shape is square too.
        val rowHeight = cellSize
        val cellPx = with(density) { cellSize.toPx() }
        val rowPx = with(density) { rowHeight.toPx() }
        val gapPx = with(density) { gap.toPx() }
        SideEffect {
            spot.cell = cellPx
            spot.row = rowPx
            spot.gap = gapPx
            spot.columns = columns
            spot.scroll = scroll
            bridge.grids[pageId] = spot
        }

        val dragId = bridge.tileId
        val ownsDrag = bridge.active && bridge.sourcePageId == pageId && dragId != null
        val hovering = bridge.active && bridge.hoverPageId == pageId
        val incoming = if (bridge.active) bridge.homeTile?.tile else null
        val base = homeTiles.map { it.tile }.filter { !(ownsDrag && it.id == dragId) }
        val layout = if (hovering && incoming != null) {
            val at = bridge.hoverIndex.coerceIn(0, base.size)
            base.toMutableList().apply { add(at, incoming) }
        } else {
            base
        }
        val placed = packTiles(layout, columns)
        val placedById = placed.associateBy { it.tile.id }
        val totalRows = placed.maxOfOrNull { it.row + it.tile.size.spanRows(columns) } ?: 0
        val contentHeight = if (layout.isEmpty()) {
            0.dp
        } else {
            rowHeight * totalRows + gap * maxOf(0, totalRows - 1)
        }
        val held = bridge.homeTile?.tile
        val heldHeight = if (ownsDrag && held != null) {
            val rows = held.size.spanRows(columns)
            with(density) { bridge.originY.toDp() } + rowHeight * rows + gap * (rows - 1)
        } else {
            0.dp
        }
        val gridHeight by animateDpAsState(
            targetValue = maxOf(contentHeight, heldHeight),
            animationSpec = move,
            label = "gridHeight"
        )
        val showGrid = homeTiles.isNotEmpty() || (hovering && incoming != null)
        val anchorId = homeTiles.minByOrNull { it.tile.order }?.tile?.id

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (showGrid) Modifier.heightIn(min = gridHeight) else Modifier.padding(vertical = 48.dp))
                .onGloballyPositioned { spot.window = it.positionInWindow() }
        ) {
            if (!showGrid) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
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
                placed.forEach { item ->
                    if (homeTiles.any { it.tile.id == item.tile.id }) return@forEach
                    key(item.tile.id) {
                        val span = item.tile.size.spanColumns(columns)
                        val rows = item.tile.size.spanRows(columns)
                        val holeX = (cellSize + gap) * item.col
                        val holeY = (rowHeight + gap) * item.row
                        val holeW = cellSize * span + gap * (span - 1)
                        val holeH = rowHeight * rows + gap * (rows - 1)
                        val animX by animateDpAsState(holeX, move, label = "holeX")
                        val animY by animateDpAsState(holeY, move, label = "holeY")
                        Box(
                            Modifier
                                .offset {
                                    IntOffset(animX.toPx().roundToInt(), animY.toPx().roundToInt())
                                }
                                .size(holeW, holeH)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        )
                    }
                }
                homeTiles.forEach { homeTile ->
                    val id = homeTile.tile.id
                    val draggingThis = ownsDrag && id == dragId
                    val item = placedById[id]
                    if (!draggingThis && item == null) return@forEach
                    key(id) {
                        val span = homeTile.tile.size.spanColumns(columns)
                        val rows = homeTile.tile.size.spanRows(columns)
                        val targetX = if (item != null) (cellSize + gap) * item.col else 0.dp
                        val targetY = if (item != null) (rowHeight + gap) * item.row else 0.dp
                        val targetW = cellSize * span + gap * (span - 1)
                        val targetH = rowHeight * rows + gap * (rows - 1)
                        val animX by animateDpAsState(targetX, move, label = "x")
                        val animY by animateDpAsState(targetY, move, label = "y")
                        val w by animateDpAsState(targetW, move, label = "w")
                        val h by animateDpAsState(targetH, move, label = "h")
                        val holdX = if (draggingThis) bridge.originX + bridge.compensationX else 0f
                        val holdY = if (draggingThis) {
                            bridge.originY + (scroll.value - bridge.anchorScroll)
                        } else {
                            0f
                        }
                        val tileModifier = Modifier
                            .then(
                                if (id == anchorId && !draggingThis) {
                                    Modifier.onGloballyPositioned { onTileBounds(it.boundsInRoot()) }
                                } else {
                                    Modifier
                                }
                            )
                            .zIndex(if (draggingThis) 1f else 0f)
                            .offset {
                                if (draggingThis) {
                                    IntOffset(holdX.roundToInt(), holdY.roundToInt())
                                } else {
                                    IntOffset(animX.toPx().roundToInt(), animY.toPx().roundToInt())
                                }
                            }
                            .size(if (draggingThis) targetW else w, if (draggingThis) targetH else h)
                            .graphicsLayer { alpha = if (draggingThis) 0f else 1f }

                        val dragStart = {
                            val packed = packTiles(homeTiles.map { it.tile }, columns)
                            val at = packed.firstOrNull { it.tile.id == id }
                            val origin = if (at == null) {
                                Offset.Zero
                            } else {
                                with(density) {
                                    Offset(
                                        ((cellSize + gap) * at.col).toPx(),
                                        ((rowHeight + gap) * at.row).toPx()
                                    )
                                }
                            }
                            val index = homeTiles.indexOfFirst { it.tile.id == id }.coerceAtLeast(0)
                            bridge.begin(
                                tile = homeTile,
                                pageId = pageId,
                                origin = origin,
                                width = with(density) { targetW.toPx() },
                                height = with(density) { targetH.toPx() },
                                window = spot.window,
                                index = index,
                                scroll = scroll.value
                            )
                        }
                        val dragEnd = {
                            bridge.closing = true
                            if (bridge.tileId == id) {
                                val page = bridge.hoverPageId ?: pageId
                                onPlaceTile(id, page, bridge.hoverIndex.coerceAtLeast(0))
                            }
                            bridge.end()
                        }
                        val locate: (Offset) -> Unit = { bridge.locate(it) }
                        val kind = if (liveEnabled && homeTile.tile.shortcutId == null) {
                            liveKind(homeTile.tile.packageName)
                        } else {
                            null
                        }
                        if (kind == LiveKind.CLOCK) {
                            ClockTile(
                                tile = homeTile.tile,
                                app = homeTile.app,
                                shape = shape,
                                tick = tick,
                                isEditMode = isEditMode,
                                onTap = { onTileTap(homeTile) },
                                onLongPress = { onTileLongPress(homeTile.tile) },
                                onRemove = { onRemoveTile(homeTile.tile) },
                                onResize = { next -> onResizeTile(homeTile.tile, next) },
                                isDragging = draggingThis,
                                onDragStart = dragStart,
                                onDragDelta = {},
                                onDragEnd = dragEnd,
                                onDragLocate = locate,
                                modifier = tileModifier
                            )
                        } else if (kind != null) {
                            SystemLiveTile(
                                tile = homeTile.tile,
                                app = homeTile.app,
                                kind = kind,
                                shape = shape,
                                tick = tick,
                                isEditMode = isEditMode,
                                onTap = { onTileTap(homeTile) },
                                onLongPress = { onTileLongPress(homeTile.tile) },
                                onRemove = { onRemoveTile(homeTile.tile) },
                                onResize = { next -> onResizeTile(homeTile.tile, next) },
                                isDragging = draggingThis,
                                onDragStart = dragStart,
                                onDragDelta = {},
                                onDragEnd = dragEnd,
                                onDragLocate = locate,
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
                                isDragging = draggingThis,
                                onDragStart = dragStart,
                                onDragDelta = {},
                                onDragEnd = dragEnd,
                                onDragLocate = locate,
                                modifier = tileModifier
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DraggedTileOverlay(homeTile: HomeTile, modifier: Modifier = Modifier) {
    val shape = LocalTileShape.current
    val live = LocalLiveTiles.current
    val tick = rememberTicker(enabled = live)
    val kind = if (live && homeTile.tile.shortcutId == null) liveKind(homeTile.tile.packageName) else null
    val tile = homeTile.tile
    if (kind == LiveKind.CLOCK) {
        ClockTile(
            tile = tile,
            app = homeTile.app,
            shape = shape,
            tick = tick,
            isEditMode = true,
            onTap = {},
            onLongPress = {},
            onRemove = {},
            onResize = {},
            isDragging = true,
            gestures = false,
            modifier = modifier
        )
    } else if (kind != null) {
        SystemLiveTile(
            tile = tile,
            app = homeTile.app,
            kind = kind,
            shape = shape,
            tick = tick,
            isEditMode = true,
            onTap = {},
            onLongPress = {},
            onRemove = {},
            onResize = {},
            isDragging = true,
            gestures = false,
            modifier = modifier
        )
    } else {
        AppTile(
            homeTile = homeTile,
            shape = shape,
            isEditMode = true,
            onTap = {},
            onLongPress = {},
            onRemove = {},
            onResize = {},
            isDragging = true,
            gestures = false,
            modifier = modifier
        )
    }
}
