package com.tileyou.launcher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.data.AppShortcut
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.ui.components.AppGlyph
import com.tileyou.launcher.ui.theme.LocalIconScale
import com.tileyou.launcher.ui.theme.LocalMidColumns
import com.tileyou.launcher.ui.theme.iconSizeFor

/** A static app tile: monochrome glyph and a bottom-left label. A pinned action uses its own name. */
@Composable
fun AppTile(
    homeTile: HomeTile,
    shape: TileShape,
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
    modifier: Modifier = Modifier
) {
    val app = homeTile.app
    val shortcut = homeTile.shortcut
    val size = homeTile.tile.size
    val label = shortcut?.label?.takeIf { it.isNotBlank() } ?: app?.label ?: "?"
    val glyphSize = iconSizeFor(size, LocalIconScale.current, LocalMidColumns.current)

    TileShell(
        role = homeTile.role,
        size = size,
        shape = shape,
        label = if (size == TileSize.STRIP) null else label,
        isEditMode = isEditMode,
        onTap = onTap,
        onLongPress = onLongPress,
        onRemove = onRemove,
        onResize = onResize,
        isDragging = isDragging,
        dragTranslation = dragTranslation,
        onDragStart = onDragStart,
        onDragDelta = onDragDelta,
        onDragEnd = onDragEnd,
        onDragLocate = onDragLocate,
        gestures = gestures,
        modifier = modifier
    ) { onColor ->
        if (app != null && size == TileSize.STRIP) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                TileMark(app, shortcut, onColor, glyphSize)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = label,
                    color = onColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (app != null || shortcut != null) {
            val alignment = when (size) {
                TileSize.WIDE, TileSize.STRIP -> Alignment.CenterStart
                else -> Alignment.Center
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = alignment) {
                if (app != null) {
                    TileMark(app, shortcut, onColor, glyphSize)
                } else {
                    Text(text = "?", color = onColor, style = MaterialTheme.typography.titleLarge)
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "?", color = onColor, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun TileMark(app: AppInfo, shortcut: AppShortcut?, tint: Color, size: Dp) {
    val icon = shortcut?.icon
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = shortcut.label,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size)
        )
    } else {
        AppGlyph(app = app, tint = tint, size = size)
    }
}
