package com.tileyou.launcher.ui.intro

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.R
import kotlin.math.roundToInt

data class GuideAnchors(
    val tune: Rect = Rect.Zero,
    val settings: Rect = Rect.Zero,
    val tile: Rect = Rect.Zero
)

private enum class GuideStep { WELCOME, FEATURES, RESIZE, APPEARANCE, SETTINGS, HOME }

/**
 * First-run walkthrough. A dim layer leaves a hole on the real control for
 * each step, and the welcome step shows a drawn picture of the tiles.
 */
@Composable
fun WelcomeGuide(
    anchors: GuideAnchors,
    needsAccess: Boolean,
    accessDone: Boolean,
    isHome: Boolean,
    onAllow: () -> Unit,
    onSetHome: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = GuideStep.entries
    var index by rememberSaveable { mutableIntStateOf(0) }
    val safeIndex = index.coerceIn(0, steps.lastIndex)
    if (safeIndex != index) index = safeIndex
    val step = steps[safeIndex]
    val scheme = MaterialTheme.colorScheme
    val last = safeIndex == steps.lastIndex
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var origin by remember { mutableStateOf(Offset.Zero) }
    val rootHole = when (step) {
        GuideStep.WELCOME, GuideStep.HOME -> null
        GuideStep.FEATURES -> anchors.tile.takeIf { it.width > 1f }
        GuideStep.RESIZE -> anchors.tile.takeIf { it.width > 1f }?.let { cornerOf(it, rtl, with(density) { 52.dp.toPx() }) }
        GuideStep.APPEARANCE -> anchors.tune.takeIf { it.width > 1f }
        GuideStep.SETTINGS -> anchors.settings.takeIf { it.width > 1f }
    }
    val hole = rootHole?.translate(-origin.x, -origin.y)
    val asking = step == GuideStep.SETTINGS && needsAccess && !accessDone
    val settingHome = step == GuideStep.HOME && !isHome

    BackHandler(enabled = index > 0) { index -= 1 }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
    ) {
        val placeBelow = hole != null && hole.center.y < constraints.maxHeight * 0.55f
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {}
        ) {
            drawRect(Color.Black.copy(alpha = 0.62f))
            if (hole != null) {
                val pad = 8.dp.toPx()
                val spot = Rect(
                    hole.left - pad,
                    hole.top - pad,
                    hole.right + pad,
                    hole.bottom + pad
                )
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = spot.topLeft,
                    size = spot.size,
                    cornerRadius = CornerRadius(22.dp.toPx()),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.95f),
                    topLeft = spot.topLeft,
                    size = spot.size,
                    cornerRadius = CornerRadius(22.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        Column(
            modifier = Modifier
                .align(
                    when {
                        hole == null -> Alignment.Center
                        placeBelow -> Alignment.BottomCenter
                        else -> Alignment.TopCenter
                    }
                )
                .then(
                    if (hole == null) Modifier.padding(horizontal = 28.dp)
                    else if (placeBelow) Modifier.navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
                    else Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 12.dp)
                )
                .fillMaxWidth()
                .background(scheme.surfaceContainerHigh, RoundedCornerShape(28.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            if (step == GuideStep.WELCOME) {
                TileShowcase(Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(16.dp))
            }
            if (step == GuideStep.FEATURES) {
                FeatureStrip(Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(14.dp))
            }
            Text(
                text = stringResource(step.title),
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraLight,
                color = scheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    if (step == GuideStep.HOME && isHome) R.string.intro_home_ready else step.body
                ),
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = scheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (index > 0) {
                    TextButton(onClick = { index -= 1 }) { Text(stringResource(R.string.intro_back)) }
                } else {
                    Spacer(Modifier.size(1.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    steps.forEachIndexed { i, _ ->
                        Box(
                            Modifier
                                .size(if (i == index) 7.dp else 5.dp)
                                .background(
                                    if (i == index) scheme.primary else scheme.onSurface.copy(alpha = 0.25f),
                                    CircleShape
                                )
                        )
                    }
                }
                if (!last) {
                    TextButton(onClick = onFinish) { Text(stringResource(R.string.intro_skip)) }
                } else {
                    Spacer(Modifier.size(1.dp))
                }
            }
            Button(
                onClick = {
                    when {
                        asking -> onAllow()
                        settingHome -> onSetHome()
                        last -> onFinish()
                        else -> index += 1
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(
                        when {
                            asking -> R.string.intro_allow
                            settingHome -> R.string.intro_set_home
                            last -> R.string.intro_start
                            else -> R.string.intro_next
                        }
                    )
                )
            }
            if (asking || settingHome) {
                TextButton(
                    onClick = { if (asking) index += 1 else onFinish() },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(stringResource(R.string.intro_not_now))
                }
            }
        }
    }
}

private fun cornerOf(tile: Rect, rtl: Boolean, span: Float): Rect {
    val left = if (rtl) tile.left else tile.right - span
    return Rect(left, tile.bottom - span, left + span, tile.bottom)
}

@Composable
private fun TileShowcase(modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Swatch(Color(0xFFBCF0B4))
                Swatch(Color(0xFFF6F9F0))
                Swatch(Color(0xFFBCF0B4))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Swatch(Color(0xFF4D7B49))
                Swatch(Color(0xFFFFDEA6))
                Swatch(Color(0xFF4D7B49))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Swatch(Color(0xFF4D7B49))
                Swatch(Color(0xFFF6F9F0))
                Swatch(Color(0xFF4D7B49))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .size(width = 86.dp, height = 54.dp)
                    .background(Color(0xFF3B6939), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("2", color = Color(0xFFF6F9F0), fontSize = 26.sp, fontWeight = FontWeight.Light)
            }
            Box(
                Modifier
                    .size(width = 86.dp, height = 54.dp)
                    .background(Color(0xFF1F241D), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(28.dp).background(Color(0xFFFFDEA6), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size(12.dp)) {
                        val path = Path().apply {
                            moveTo(size.width * 0.25f, 0f)
                            lineTo(size.width, size.height / 2f)
                            lineTo(size.width * 0.25f, size.height)
                            close()
                        }
                        drawPath(path, Color(0xFF1F241D))
                    }
                }
            }
        }
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(Modifier.size(22.dp).background(color, RoundedCornerShape(6.dp)))
}

@Composable
private fun FeatureStrip(modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FeatureChip(Icons.Outlined.Phone, Color(0xFFD1E4FF))
        FeatureChip(Icons.Outlined.ChatBubbleOutline, Color(0xFFFFDADA))
        FeatureChip(Icons.Outlined.CalendarMonth, Color(0xFFBCF0B4))
        FeatureChip(Icons.Outlined.Image, Color(0xFFFFDEA6))
        FeatureChip(Icons.Outlined.MusicNote, Color(0xFFF6F9F0))
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, color: Color) {
    Box(
        Modifier.size(36.dp).background(color, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF1F241D), modifier = Modifier.size(18.dp))
    }
}

private val GuideStep.title: Int
    get() = when (this) {
        GuideStep.WELCOME -> R.string.intro_welcome
        GuideStep.HOME -> R.string.intro_home
        GuideStep.FEATURES -> R.string.intro_features
        GuideStep.RESIZE -> R.string.intro_resize
        GuideStep.APPEARANCE -> R.string.intro_appearance
        GuideStep.SETTINGS -> R.string.intro_settings
    }

private val GuideStep.body: Int
    get() = when (this) {
        GuideStep.WELCOME -> R.string.intro_welcome_body
        GuideStep.HOME -> R.string.intro_home_body
        GuideStep.FEATURES -> R.string.intro_features_body
        GuideStep.RESIZE -> R.string.intro_resize_body
        GuideStep.APPEARANCE -> R.string.intro_appearance_body
        GuideStep.SETTINGS -> R.string.intro_settings_body
    }
