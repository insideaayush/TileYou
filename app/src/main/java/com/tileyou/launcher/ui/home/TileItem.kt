package com.tileyou.launcher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.R
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.ui.components.AppIcon
import com.tileyou.launcher.ui.theme.accentFor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TileItem(
    homeTile: HomeTile,
    isEditMode: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val app = homeTile.app
    val tileColor = remember(app?.packageName) { accentFor(app?.packageName ?: "") }
    val shape = RoundedCornerShape(18.dp)
    val isSmall = homeTile.tile.size == TileSize.SMALL

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .background(tileColor)
    ) {
        val iconSize = minOf(maxWidth, maxHeight) * when (homeTile.tile.size) {
            TileSize.SMALL -> 0.62f
            TileSize.MEDIUM -> 0.48f
            TileSize.WIDE -> 0.30f
            TileSize.LARGE -> 0.40f
        }

        if (app != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AppIcon(app = app, size = iconSize)
                if (!isSmall) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "?",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        if (isEditMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { onRemove() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.unpin),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
