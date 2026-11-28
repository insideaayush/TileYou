package com.tileyou.launcher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.R
import com.tileyou.launcher.model.HomePage
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.MaxHomePages
import com.tileyou.launcher.model.gridColumnsFor
import com.tileyou.launcher.model.packTiles

/**
 * Every home screen, including hidden ones. A new screen is empty, and it is
 * the only screen allowed to stay empty. The last visible screen cannot be
 * hidden or deleted.
 */
@Composable
fun PageOverview(
    pages: List<HomePage>,
    tilesFor: (HomePage) -> List<HomeTile>,
    currentPageId: String,
    midColumns: Int,
    onAdd: () -> Unit,
    onReorder: (List<String>) -> Unit,
    onDelete: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
    appear: Float,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val visibleCount = pages.count { !it.hidden }
    val gridState = rememberLazyGridState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    // The held card reorders a local copy. The real order changes once, on release.
    var order by remember { mutableStateOf(pages.map { it.id }) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var grabOffset by remember { mutableStateOf(Offset.Zero) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(pages) {
        if (draggingId == null) order = pages.map { it.id }
    }
    val shown = pages.associateBy { it.id }.let { byId ->
        order.mapNotNull { byId[it] } + pages.filter { it.id !in order }
    }
    // Only the last screen may be empty, so an empty last screen stays put.
    val latestPinnedLast by rememberUpdatedState(shown.lastOrNull()?.takeIf { tilesFor(it).isEmpty() }?.id)
    val latestShown by rememberUpdatedState(shown)
    val latestReorder by rememberUpdatedState(onReorder)

    fun retarget() {
        val held = draggingId ?: return
        val pinnedLast = latestPinnedLast
        val byId = latestShown.associateBy { it.id }
        val hit = gridState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            pointer.x >= item.offset.x && pointer.x < item.offset.x + item.size.width &&
                pointer.y >= item.offset.y && pointer.y < item.offset.y + item.size.height
        } ?: return
        val key = hit.key as? String ?: return
        if (key == held || key == pinnedLast || byId[key] == null) return
        val from = order.indexOf(held)
        val to = order.indexOf(key)
        if (from < 0 || to < 0) return
        order = order.toMutableList().apply { add(to, removeAt(from)) }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    LaunchedEffect(draggingId) {
        if (draggingId == null) return@LaunchedEffect
        val edge = with(density) { 96.dp.toPx() }
        val speed = with(density) { 14.dp.toPx() }
        while (true) {
            withFrameNanos { }
            val height = gridState.layoutInfo.viewportSize.height.toFloat()
            val y = pointer.y
            val delta = when {
                y < edge -> -speed * ((edge - y) / edge).coerceIn(0f, 1f)
                y > height - edge -> speed * ((y - (height - edge)) / edge).coerceIn(0f, 1f)
                else -> 0f
            }
            if (delta != 0f && gridState.scrollBy(delta) != 0f) retarget()
        }
    }
    var seen by remember { mutableIntStateOf(pages.size) }
    LaunchedEffect(pages.size) {
        if (pages.size > seen && pages.isNotEmpty()) {
            gridState.animateScrollToItem(pages.lastIndex)
        }
        seen = pages.size
    }
    val opened = appear.coerceIn(0f, 1f)
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = opened
                val scale = 0.94f + 0.06f * opened
                scaleX = scale
                scaleY = scale
                translationY = (1f - opened) * 28.dp.toPx()
            }
            .background(scheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.screens),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraLight,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = onDismiss) {
                    Text(stringResource(R.string.done))
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { start ->
                                val hit = gridState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                    start.x >= item.offset.x && start.x < item.offset.x + item.size.width &&
                                        start.y >= item.offset.y && start.y < item.offset.y + item.size.height
                                }
                                val key = hit?.key as? String
                                val current = latestShown
                                if (hit != null && key != null && key != latestPinnedLast && current.any { it.id == key }) {
                                    order = current.map { it.id }
                                    draggingId = key
                                    pointer = start
                                    grabOffset = start - Offset(hit.offset.x.toFloat(), hit.offset.y.toFloat())
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onDrag = { change, amount ->
                                if (draggingId != null) {
                                    change.consume()
                                    pointer += amount
                                    retarget()
                                }
                            },
                            onDragEnd = {
                                if (draggingId != null) {
                                    draggingId = null
                                    latestReorder(order)
                                }
                            },
                            onDragCancel = {
                                if (draggingId != null) {
                                    draggingId = null
                                    latestReorder(order)
                                }
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    ),
                contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(shown, key = { _, page -> page.id }) { index, page ->
                    val canDelete = pages.size > 1 && (page.hidden || visibleCount > 1)
                    val canToggle = page.hidden || visibleCount > 1
                    val held = page.id == draggingId
                    PageCard(
                        modifier = if (held) {
                            Modifier
                                .zIndex(1f)
                                .graphicsLayer {
                                    val at = gridState.layoutInfo.visibleItemsInfo
                                        .firstOrNull { it.key == page.id }
                                    if (at != null) {
                                        translationX = pointer.x - grabOffset.x - at.offset.x
                                        translationY = pointer.y - grabOffset.y - at.offset.y
                                    }
                                    scaleX = 1.05f
                                    scaleY = 1.05f
                                    shadowElevation = 12.dp.toPx()
                                    shape = RoundedCornerShape(22.dp)
                                    clip = false
                                }
                        } else {
                            Modifier.animateItem()
                        },
                        page = page,
                        number = index + 1,
                        tiles = tilesFor(page),
                        midColumns = midColumns,
                        selected = page.id == currentPageId,
                        canDelete = canDelete,
                        canToggle = canToggle,
                        onOpen = { if (draggingId == null) onOpen(page.id) },
                        onDelete = { if (draggingId == null) onDelete(page.id) },
                        onToggleHidden = { if (draggingId == null) onToggleHidden(page.id) }
                    )
                }
                val last = shown.lastOrNull()
                val lastIsOpen = last != null && !last.hidden && tilesFor(last).isEmpty()
                if (pages.size < MaxHomePages && !lastIsOpen) {
                    item(key = "add") {
                        AddPageCard(onAdd = onAdd, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun PageCard(
    page: HomePage,
    number: Int,
    tiles: List<HomeTile>,
    midColumns: Int,
    selected: Boolean,
    canDelete: Boolean,
    canToggle: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onToggleHidden: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .graphicsLayer { alpha = if (page.hidden) 0.45f else 1f }
                .clip(shape)
                .background(scheme.surface.copy(alpha = 0.94f))
                .then(
                    if (selected && !page.hidden) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onOpen)
        ) {
            PagePreview(tiles = tiles, midColumns = midColumns)
            if (canDelete) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(scheme.inverseSurface)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.delete_screen),
                        tint = scheme.inverseOnSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (page.hidden) {
                stringResource(R.string.screen_hidden)
            } else {
                number.toString()
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        IconButton(
            onClick = onToggleHidden,
            enabled = canToggle
        ) {
            Icon(
                imageVector = if (page.hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = stringResource(
                    if (page.hidden) R.string.show_screen else R.string.hide_screen
                ),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (canToggle) 1f else 0.35f)
            )
        }
    }
}

@Composable
private fun AddPageCard(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.add_screen),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.add_screen),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(text = " ", fontSize = 13.sp)
        Spacer(Modifier.height(48.dp))
    }
}

@Composable
private fun PagePreview(
    tiles: List<HomeTile>,
    midColumns: Int
) {
    val columns = gridColumnsFor(midColumns)
    val placed = packTiles(tiles.map { it.tile }, columns)
    val rows = placed.maxOfOrNull { it.row + it.tile.size.spanRows(columns) } ?: 0
    if (placed.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.screen_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().padding(10.dp)) {
        val gap = 3.dp
        val byWidth = (maxWidth - gap * (columns - 1)) / columns
        val byHeight = if (rows > 0) (maxHeight - gap * (rows - 1)) / rows else byWidth
        val cell = if (byWidth < byHeight) byWidth else byHeight
        val color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
        placed.forEach { item ->
            val span = item.tile.size.spanColumns(columns)
            val spanRows = item.tile.size.spanRows(columns)
            Box(
                Modifier
                    .padding(
                        start = (cell + gap) * item.col,
                        top = (cell + gap) * item.row
                    )
                    .size(
                        width = cell * span + gap * (span - 1),
                        height = cell * spanRows + gap * (spanRows - 1)
                    )
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}
