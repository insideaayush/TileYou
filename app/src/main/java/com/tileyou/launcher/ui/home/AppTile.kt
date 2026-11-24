package com.tileyou.launcher.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.ui.components.AppGlyph
import com.tileyou.launcher.ui.theme.LocalIconScale
import com.tileyou.launcher.ui.theme.iconSizeFor

/** A static app tile: monochrome glyph + bottom-left label (§1 / §4). */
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
    modifier: Modifier = Modifier
) {
    val app = homeTile.app
    val size = homeTile.tile.size
    val label = app?.label ?: "?"
    val glyphSize = iconSizeFor(size, LocalIconScale.current)

    TileShell(
        role = homeTile.role,
        size = size,
        shape = shape,
        label = label,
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
        modifier = modifier
    ) { onColor ->
        if (app != null) {
            val alignment = when (size) {
                TileSize.WIDE, TileSize.STRIP -> Alignment.CenterStart
                else -> Alignment.Center
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = alignment) {
                AppGlyph(app = app, tint = onColor, size = glyphSize)
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "?",
                    color = onColor,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}
