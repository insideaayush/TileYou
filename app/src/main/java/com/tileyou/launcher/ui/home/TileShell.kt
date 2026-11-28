package com.tileyou.launcher.ui.home

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.R
import com.tileyou.launcher.model.TileRole
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.model.gridColumnsFor
import com.tileyou.launcher.ui.LocalTileGestureGate
import com.tileyou.launcher.ui.TileGestureGate
import com.tileyou.launcher.ui.theme.LocalMidColumns
import com.tileyou.launcher.ui.theme.LocalTilePaint
import com.tileyou.launcher.ui.theme.tileColors
import com.tileyou.launcher.ui.theme.tileRadius
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Shared chrome for every tile: tonal role background, correct corner radius,
 * press scale, edit-mode remove + resize handles, and the bottom-left label.
 * The smallest (1×1) tile has no label, matching Lumia small-tile anatomy.
 */
@Composable
fun TileShell(
    role: TileRole,
    size: TileSize,
    shape: TileShape,
    label: String?,
    isEditMode: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onRemove: () -> Unit,
    onResize: (TileSize) -> Unit,
    isDragging: Boolean = false,
    dragTranslation: () -> Offset = { Offset.Zero },
    onDragStart: () -> Unit = {},
    onDragDelta: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragLocate: (Offset) -> Unit = {},
    gestures: Boolean = true,
    insetContent: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(Color) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val paint = LocalTilePaint.current
    val (background, onColor) = tileColors(scheme, role, paint)
    val corner by animateDpAsState(tileRadius(shape, size), tween(180), label = "corner")

    val pressedState = remember { mutableStateOf(false) }
    val pressed by pressedState
    val scale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.16f
            pressed && !isEditMode -> 0.96f
            else -> 1f
        },
        animationSpec = tween(if (isDragging) 140 else 120),
        label = "tilePress"
    )

    val editing = rememberUpdatedState(isEditMode)
    val tapState = rememberUpdatedState(onTap)
    val longPressState = rememberUpdatedState(onLongPress)
    val dragStartState = rememberUpdatedState(onDragStart)
    val dragDeltaState = rememberUpdatedState(onDragDelta)
    val dragEndState = rememberUpdatedState(onDragEnd)
    val dragLocateState = rememberUpdatedState(onDragLocate)
    val resizeState = rememberUpdatedState(onResize)
    val tileSize = rememberUpdatedState(size)
    val originInWindow = remember { mutableStateOf(Offset.Zero) }
    val gate = LocalTileGestureGate.current
    val view = LocalView.current
    val excludePx = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }
    val gridColumns = gridColumnsFor(LocalMidColumns.current)
    val excludeBack = isEditMode && gestures

    Box(
        modifier = modifier
            .then(
                if (excludeBack) {
                    Modifier.systemGestureExclusion { coords ->
                        val w = coords.size.width.toFloat()
                        val h = coords.size.height.toFloat()
                        Rect(
                            left = (w - excludePx).coerceAtLeast(0f),
                            top = (h - excludePx).coerceAtLeast(0f),
                            right = w,
                            bottom = h
                        )
                    }
                } else {
                    Modifier
                }
            )
            .onGloballyPositioned { originInWindow.value = it.positionInWindow() }
            .semantics {
                onClick {
                    tapState.value()
                    true
                }
                onLongClick {
                    longPressState.value()
                    true
                }
            }
            .then(
                if (gestures) {
                    Modifier.tileGesture(
                        gate = gate,
                        view = view,
                        editing = editing,
                        pressed = pressedState,
                        onTap = tapState,
                        onLongPress = longPressState,
                        onDragStart = dragStartState,
                        onDragDelta = dragDeltaState,
                        onDragEnd = dragEndState,
                        onDragLocate = dragLocateState,
                        onResize = resizeState,
                        tileSize = tileSize,
                        gridColumns = gridColumns,
                        originInWindow = originInWindow
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset {
                    val pan = dragTranslation()
                    IntOffset(pan.x.roundToInt(), pan.y.roundToInt())
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin.Center
                    shadowElevation = if (scale > 1.01f) 16.dp.toPx() else 0f
                    this.shape = RoundedCornerShape(18.dp)
                    clip = false
                }
                .clip(RoundedCornerShape(corner))
                .background(background)
        ) {
            val horizontal = when {
                !insetContent -> 0.dp
                size == TileSize.SMALL -> 8.dp
                size == TileSize.STRIP -> 16.dp
                else -> 12.dp
            }
            val vertical = when {
                !insetContent || size == TileSize.STRIP -> 0.dp
                size == TileSize.SMALL -> 6.dp
                else -> 12.dp
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontal, vertical = vertical)
            ) {
                content(onColor)
                if (label != null && size != TileSize.STRIP && size != TileSize.SMALL) {
                    Text(
                        text = label,
                        color = onColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                }
            }

            if (isEditMode && !isDragging) {
                EditHandle(
                    icon = Icons.Filled.Close,
                    description = stringResource(R.string.unpin),
                    alignment = Alignment.TopEnd,
                    onClick = onRemove
                )
                ResizeGrip(color = onColor)
            }
        }
    }
}

/**
 * One finger owns the tile from touch-down through drop. A long press picks the
 * tile up and keeps dragging; swapping modifiers when edit mode turns on would
 * drop that finger. The gesture node stays put for the same reason.
 */
private fun Modifier.tileGesture(
    gate: TileGestureGate,
    view: View,
    editing: State<Boolean>,
    pressed: MutableState<Boolean>,
    onTap: State<() -> Unit>,
    onLongPress: State<() -> Unit>,
    onDragStart: State<() -> Unit>,
    onDragDelta: State<(Offset) -> Unit>,
    onDragEnd: State<() -> Unit>,
    onDragLocate: State<(Offset) -> Unit>,
    onResize: State<(TileSize) -> Unit>,
    tileSize: State<TileSize>,
    gridColumns: Int,
    originInWindow: MutableState<Offset>
): Modifier = pointerInput(gate, gridColumns) {
    val slop = viewConfiguration.touchSlop
    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
    awaitEachGesture {
        val half = (size.height / 2f).coerceAtLeast(1f)
        val handle = minOf(40.dp.toPx(), half)
        val resizeZone = minOf(36.dp.toPx(), half)
        val down = awaitFirstDown(requireUnconsumed = false)
        val inEdit = editing.value
        val onResizeGrip = inEdit &&
            size.width > 0 &&
            down.position.x > size.width - resizeZone &&
            down.position.y > size.height - resizeZone
        if (onResizeGrip) {
            gate.dragClaimed = true
            val startSize = tileSize.value
            val widthPx = size.width.toFloat()
            val heightPx = size.height.toFloat()
            val gapPx = 8.dp.toPx()
            val startWindow = originInWindow.value + down.position
            var applied = startSize
            var moved = false
            try {
                down.consume()
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    change.consume()
                    val total = originInWindow.value + change.position - startWindow
                    if (abs(total.x) > slop || abs(total.y) > slop) moved = true
                    val next = sizeAfterDrag(startSize, widthPx, heightPx, total, gapPx, gridColumns)
                    if (next != applied) {
                        applied = next
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onResize.value(next)
                    }
                }
            } finally {
                gate.dragClaimed = false
                if (!moved) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onResize.value(nextTapSize(startSize))
                }
            }
            return@awaitEachGesture
        }
        val onClose = inEdit && size.width > 0 &&
            down.position.x > size.width - handle &&
            down.position.y < handle
        if (onClose) return@awaitEachGesture

        pressed.value = true
        var dragging = false
        var released = false
        val grab = down.position
        var local = down.position
        fun publish() {
            onDragLocate.value(originInWindow.value + local - grab)
        }
        fun claim(initial: Offset, enterEdit: Boolean) {
            dragging = true
            gate.dragClaimed = true
            gate.pagingBlocked = true
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            if (enterEdit) onLongPress.value()
            onDragStart.value()
            if (initial != Offset.Zero) onDragDelta.value(initial)
            publish()
        }
        try {
            if (inEdit) {
                down.consume()
                var total = Offset.Zero
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        change.consume()
                        released = true
                        if (!dragging) onTap.value()
                        break
                    }
                    val delta = change.position - change.previousPosition
                    change.consume()
                    total += delta
                    local = change.position
                    if (!dragging && (abs(total.x) > slop || abs(total.y) > slop)) {
                        claim(total, enterEdit = false)
                    } else if (dragging && delta != Offset.Zero) {
                        onDragDelta.value(delta)
                    }
                }
            } else {
                var total = Offset.Zero
                var pickedUp = false
                try {
                    withTimeout(longPressTimeout) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || change.isConsumed) return@withTimeout
                            if (!change.pressed) {
                                onTap.value()
                                return@withTimeout
                            }
                            total += change.position - change.previousPosition
                            local = change.position
                            if (abs(total.x) > slop || abs(total.y) > slop) return@withTimeout
                        }
                    }
                } catch (_: PointerEventTimeoutCancellationException) {
                    pickedUp = true
                }
                if (pickedUp) {
                    claim(total, enterEdit = true)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            released = true
                            break
                        }
                        change.consume()
                        local = change.position
                        val delta = change.position - change.previousPosition
                        if (delta != Offset.Zero) onDragDelta.value(delta)
                    }
                }
            }
        } finally {
            pressed.value = false
            if (dragging && released) {
                gate.dragClaimed = false
                onDragEnd.value()
            } else if (dragging) {
                // The page scrolled or slid under the finger and clipped this node.
                // A screen-level watcher keeps the drag until the finger lifts.
                gate.dragClaimed = false
            }
        }
    }
}

@Composable
private fun BoxScope.ResizeGrip(color: Color) {
    val description = stringResource(R.string.resize)
    Canvas(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(7.dp)
            .size(18.dp)
            .semantics { contentDescription = description }
    ) {
        val stroke = 2.dp.toPx()
        val inset = 1.dp.toPx()
        val step = 5.5.dp.toPx()
        repeat(3) { index ->
            val shift = inset + index * step
            drawLine(
                color = color,
                start = Offset(size.width - shift, size.height - inset),
                end = Offset(size.width - inset, size.height - shift),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun nextTapSize(size: TileSize): TileSize = when (size) {
    TileSize.SMALL -> TileSize.MEDIUM
    TileSize.MEDIUM -> TileSize.WIDE
    TileSize.WIDE -> TileSize.STRIP
    TileSize.STRIP -> TileSize.SMALL
}

private fun sizeAfterDrag(
    start: TileSize,
    widthPx: Float,
    heightPx: Float,
    total: Offset,
    gapPx: Float,
    gridColumns: Int
): TileSize {
    val spanCols = start.spanColumns(gridColumns)
    val spanRows = start.spanRows(gridColumns)
    val cellW = ((widthPx - gapPx * (spanCols - 1)) / spanCols).coerceAtLeast(1f)
    val cellH = ((heightPx - gapPx * (spanRows - 1)) / spanRows).coerceAtLeast(1f)
    val cols = (spanCols + total.x / (cellW + gapPx)).coerceIn(1f, gridColumns.toFloat())
    val rows = (spanRows + total.y / (cellH + gapPx)).coerceIn(1f, 2f)
    val growing = total.x + total.y >= 0f
    var best = TileSize.SMALL
    var bestScore = Float.POSITIVE_INFINITY
    var bestArea = 0
    for (option in TileSize.entries) {
        val optionCols = option.spanColumns(gridColumns)
        val optionRows = option.spanRows(gridColumns)
        val dc = optionCols - cols
        val dr = optionRows - rows
        val score = dc * dc + dr * dr
        val area = optionCols * optionRows
        val closer = score < bestScore - 0.001f
        val tied = abs(score - bestScore) <= 0.001f &&
            (if (growing) area > bestArea else area < bestArea)
        if (closer || tied) {
            best = option
            bestScore = score
            bestArea = area
        }
    }
    return best
}

@Composable
private fun BoxScope.EditHandle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    alignment: Alignment,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .align(alignment)
            .padding(4.dp)
            .size(24.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
    }
}
