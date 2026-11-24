package com.tileyou.launcher.ui.home.tiles

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private val FlipOut = CubicBezierEasing(0.4f, 0f, 1f, 1f)
private val FlipIn = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * Lumia-style live flip: the face hinges on its top edge, swings up, then the
 * next face swings back down. 550 ms total, camera 500 dp (§5 / §8).
 */
@Composable
fun FlipFace(
    showB: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (faceB: Boolean) -> Unit
) {
    val rotation = remember { Animatable(0f) }
    var displayed by remember { mutableStateOf(showB) }
    val density = LocalDensity.current

    LaunchedEffect(showB) {
        if (displayed == showB && rotation.value == 0f) return@LaunchedEffect
        rotation.animateTo(-80f, tween(durationMillis = 220, easing = FlipOut))
        displayed = showB
        rotation.snapTo(80f)
        rotation.animateTo(0f, tween(durationMillis = 330, easing = FlipIn))
    }

    Box(
        modifier.graphicsLayer {
            rotationX = rotation.value
            transformOrigin = TransformOrigin(0.5f, 0f)
            cameraDistance = with(density) { 500.dp.toPx() }
            alpha = 1f - (abs(rotation.value) / 80f) * 0.45f
        }
    ) {
        content(displayed)
    }
}
