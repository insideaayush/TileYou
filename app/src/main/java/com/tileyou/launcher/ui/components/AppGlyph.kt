package com.tileyou.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.util.asBitmap

/**
 * A monochrome app glyph: Material Symbols outline for known apps, otherwise the
 * app's real icon tinted to a solid silhouette (§1 rule: no brand colors).
 */
@Composable
fun AppGlyph(
    app: AppInfo,
    tint: Color,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val vector = outlinedIconFor(app.packageName)
    if (vector != null) {
        Icon(
            imageVector = vector,
            contentDescription = app.label,
            tint = tint,
            modifier = modifier.size(size)
        )
    } else {
        val painter = remember(app.packageName) {
            BitmapPainter(app.icon.asBitmap().asImageBitmap())
        }
        Image(
            painter = painter,
            contentDescription = app.label,
            colorFilter = ColorFilter.tint(tint, BlendMode.SrcIn),
            modifier = modifier.size(size)
        )
    }
}
