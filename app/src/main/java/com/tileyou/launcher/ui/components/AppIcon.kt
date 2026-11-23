package com.tileyou.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.util.asBitmap

@Composable
fun AppIcon(app: AppInfo, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val painter = remember(app.packageName) {
        BitmapPainter(app.icon.asBitmap().asImageBitmap())
    }
    Image(
        painter = painter,
        contentDescription = app.label,
        modifier = modifier.size(size)
    )
}
