package com.tileyou.launcher.ui.home.tiles

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The M3 emphasized-decelerate easing used for live-tile flips (§8). */
private val FlipEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * Top-hinged face flip (§5 / §8): the incoming face grows from the top edge with
 * a squash + fade, approximating the X-axis hinge rotation while keeping the
 * transition cheap and stable.
 */
@Composable
fun FlipFace(
    showB: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (faceB: Boolean) -> Unit
) {
    AnimatedContent(
        targetState = showB,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(550, easing = FlipEasing)) +
                scaleIn(
                    initialScale = 0.85f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = tween(550, easing = FlipEasing)
                )) togetherWith fadeOut(tween(550, easing = FlipEasing))
        },
        label = "flip"
    ) { faceB ->
        content(faceB)
    }
}
