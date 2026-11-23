package com.tileyou.launcher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.R
import com.tileyou.launcher.model.TileRole
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.ui.theme.roleColors
import com.tileyou.launcher.ui.theme.tileRadius

/**
 * Shared chrome for every tile: tonal role background, correct corner radius,
 * press scale, edit-mode remove + resize handles, and the bottom-left label.
 * The smallest (1×1) tile has no label, matching Lumia small-tile anatomy.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TileShell(
    role: TileRole,
    size: TileSize,
    shape: TileShape,
    label: String?,
    isEditMode: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onRemove: () -> Unit,
    onResize: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(Color) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val (background, onColor) = roleColors(scheme, role)
    val corner = tileRadius(shape, size)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(150),
        label = "tilePress"
    )

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(corner))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onTap,
                onLongClick = onLongPress
            )
            .background(background)
    ) {
        val horizontal = if (size == TileSize.SMALL) 10.dp else if (size == TileSize.STRIP) 16.dp else 14.dp
        val vertical = if (size == TileSize.STRIP) 0.dp else if (size == TileSize.SMALL) 12.dp else 16.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontal, vertical = vertical)
        ) {
            content(onColor)
            if (label != null && size != TileSize.STRIP && size != TileSize.SMALL) {
                Text(
                    text = label,
                    color = onColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }
        }

        if (isEditMode) {
            EditHandle(
                icon = Icons.Filled.Close,
                description = stringResource(R.string.unpin),
                alignment = Alignment.TopEnd,
                onClick = onRemove
            )
            EditHandle(
                icon = Icons.Outlined.OpenWith,
                description = stringResource(R.string.resize),
                alignment = Alignment.BottomEnd,
                onClick = onResize
            )
        }
    }
}

@Composable
private fun BoxScope.EditHandle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    alignment: Alignment,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .align(alignment)
            .padding(4.dp)
            .size(24.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
    }
}
