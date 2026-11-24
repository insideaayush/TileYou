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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Shared with the tile gesture so a picked-up tile keeps the finger. */
class TileGestureGate {
    var dragClaimed: Boolean = false
}

val LocalTileGestureGate = staticCompositionLocalOf { TileGestureGate() }

/**
 * Drags between home (0) and all-apps (1). The page position tracks the finger;
 * a flick or a release past the midpoint settles with a spring.
 */
fun Modifier.fingerPageSwipe(
    progress: Animatable<Float, AnimationVector1D>,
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

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if ((!enabled.value || gate.dragClaimed) && horizontal != true) break
                if (!change.pressed) {
                    if (horizontal == true) {
                        change.consume()
                        val vx = tracker.calculateVelocity().x
                        val target = when {
                            vx < -900f -> 1f
                            vx > 900f -> 0f
                            current >= 0.45f -> 1f
                            else -> 0f
                        }
                        scope.launch {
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
                current = (current - delta.x / width).coerceIn(0f, 1f)
                val next = current
                scope.launch { progress.snapTo(next) }
            }
        }
    }
}
