package com.tileyou.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlin.math.abs
import kotlin.math.floor
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Shared with the tile gesture so a picked-up tile keeps the finger. */
class TileGestureGate {
    var dragClaimed: Boolean = false

    /**
     * Set for the whole tile drag, including after the tile's own gesture is
     * clipped away. Cleared only once the drop has parked on a home screen.
     */
    var pagingBlocked: Boolean = false
    var fling: Job? = null
}

val LocalTileGestureGate = staticCompositionLocalOf { TileGestureGate() }

/**
 * Drags across home screens and then all apps. [pageCount] includes all apps as
 * the last stop. The page position tracks the finger; a flick or a release past
 * the midpoint settles one stop with a spring.
 */
fun Modifier.fingerPageSwipe(
    progress: Animatable<Float, AnimationVector1D>,
    pageCount: State<Int>,
    gate: TileGestureGate,
    enabled: State<Boolean>
): Modifier = pointerInput(progress, gate) {
    coroutineScope {
        val scope = this
        awaitEachGesture {
            if (!enabled.value) {
                awaitFirstDown(requireUnconsumed = true)
                return@awaitEachGesture
            }
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial
            )
            val slop = viewConfiguration.touchSlop
            val width = size.width.toFloat().coerceAtLeast(1f)
            var totalX = 0f
            var totalY = 0f
            var horizontal: Boolean? = null
            var current = progress.value
            val tracker = VelocityTracker()
            var follow: kotlinx.coroutines.Job? = null

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!enabled.value || gate.dragClaimed || gate.pagingBlocked) {
                    follow?.cancel()
                    gate.fling?.cancel()
                    break
                }
                if (!change.pressed) {
                    if (horizontal == true && !gate.pagingBlocked && !gate.dragClaimed) {
                        change.consume()
                        val vx = tracker.calculateVelocity().x
                        val max = (pageCount.value - 1).coerceAtLeast(0).toFloat()
                        val base = floor(current).coerceIn(0f, max)
                        val next = (base + 1f).coerceAtMost(max)
                        val target = when {
                            vx < -900f -> next
                            vx > 900f -> base
                            current - base >= 0.45f -> next
                            else -> base
                        }
                        follow?.cancel()
                        gate.fling?.cancel()
                        gate.fling = scope.launch {
                            if (gate.pagingBlocked || gate.dragClaimed) return@launch
                            progress.animateTo(
                                target,
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                    break
                }

                val delta = change.position - change.previousPosition
                totalX += delta.x
                totalY += delta.y
                if (horizontal == null) {
                    if (abs(totalX) < slop && abs(totalY) < slop) continue
                    horizontal = abs(totalX) > abs(totalY)
                    if (horizontal != true) break
                }
                change.consume()
                tracker.addPosition(change.uptimeMillis, change.position)
                val max = (pageCount.value - 1).coerceAtLeast(0).toFloat()
                current = (current - delta.x / width).coerceIn(0f, max)
                val next = current
                follow?.cancel()
                follow = scope.launch { progress.snapTo(next) }
            }
        }
    }
}
