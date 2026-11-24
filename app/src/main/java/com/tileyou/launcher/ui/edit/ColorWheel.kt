package com.tileyou.launcher.ui.edit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val WheelSize = 232.dp
private val WheelInset = 18.dp

/** Hue around the wheel, saturation out from the center, brightness on the bar. */
@Composable
fun ColorWheel(color: Color, onChange: (Color) -> Unit) {
    val incoming = color.toHsv()
    var hue by remember { mutableFloatStateOf(incoming[0]) }
    var saturation by remember { mutableFloatStateOf(incoming[1]) }
    SideEffect {
        if (incoming[2] > 0.02f) {
            hue = incoming[0]
            saturation = incoming[1]
        }
    }
    val value = incoming[2]
    val insetPx = with(LocalDensity.current) { WheelInset.toPx() }
    val insetNow = rememberUpdatedState(insetPx)
    val valueNow = rememberUpdatedState(value)
    val hueNow = rememberUpdatedState(hue)
    val saturationNow = rememberUpdatedState(saturation)
    val onChangeNow = rememberUpdatedState(onChange)
    val hueBrush = remember {
        Brush.sweepGradient(
            0f to Color.Red,
            0.17f to Color.Yellow,
            0.33f to Color.Green,
            0.5f to Color.Cyan,
            0.67f to Color.Blue,
            0.83f to Color.Magenta,
            1f to Color.Red
        )
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .size(WheelSize)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        onChangeNow.value(
                            wheelColor(down.position, size.width.toFloat(), insetNow.value, valueNow.value)
                        )
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            onChangeNow.value(
                                wheelColor(change.position, size.width.toFloat(), insetNow.value, valueNow.value)
                            )
                        }
                    }
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - insetPx
            drawCircle(brush = hueBrush, radius = radius, center = center)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White, Color.Transparent),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.12f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            val angle = Math.toRadians(hue.toDouble())
            val thumb = center + Offset(
                (cos(angle) * saturation * radius).toFloat(),
                (sin(angle) * saturation * radius).toFloat()
            )
            drawCircle(color = Color.White, radius = 14.dp.toPx(), center = thumb)
            drawCircle(color = color, radius = 10.dp.toPx(), center = thumb)
            drawCircle(
                color = Color.Black.copy(alpha = 0.28f),
                radius = 14.dp.toPx(),
                center = thumb,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
        Canvas(
            modifier = Modifier
                .padding(top = 18.dp)
                .width(WheelSize - WheelInset * 2)
                .height(22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black, Color.hsv(hue, saturation.coerceIn(0f, 1f), 1f))
                    )
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        onChangeNow.value(
                            barColor(down.position.x, size.width.toFloat(), hueNow.value, saturationNow.value)
                        )
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            onChangeNow.value(
                                barColor(change.position.x, size.width.toFloat(), hueNow.value, saturationNow.value)
                            )
                        }
                    }
                }
        ) {
            val x = (value.coerceIn(0f, 1f) * size.width).coerceIn(11.dp.toPx(), size.width - 11.dp.toPx())
            val center = Offset(x, size.height / 2f)
            drawCircle(color = Color.White, radius = 9.dp.toPx(), center = center)
            drawCircle(color = color, radius = 6.dp.toPx(), center = center)
            drawCircle(
                color = Color.Black.copy(alpha = 0.28f),
                radius = 9.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

private fun wheelColor(position: Offset, width: Float, inset: Float, value: Float): Color {
    val center = width / 2f
    val radius = (center - inset).coerceAtLeast(1f)
    val dx = position.x - center
    val dy = position.y - center
    val dist = (hypot(dx, dy) / radius).coerceIn(0f, 1f)
    var hue = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    if (hue < 0f) hue += 360f
    return hsvColor(hue, dist, value)
}

private fun barColor(x: Float, width: Float, hue: Float, saturation: Float): Color {
    return hsvColor(hue, saturation, (x / width).coerceIn(0f, 1f))
}

private fun hsvColor(hue: Float, saturation: Float, value: Float): Color {
    return Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf(hue, saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
        )
    )
}

private fun Color.toHsv(): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (red * 255).roundToInt().coerceIn(0, 255),
        (green * 255).roundToInt().coerceIn(0, 255),
        (blue * 255).roundToInt().coerceIn(0, 255),
        hsv
    )
    return hsv
}
