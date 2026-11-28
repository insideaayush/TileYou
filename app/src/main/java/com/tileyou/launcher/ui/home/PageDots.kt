package com.tileyou.launcher.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.R
import com.tileyou.launcher.ui.theme.pageInk

/** Bullets for the home screens. Tap one to jump. Hold one to manage screens. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PageDots(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    onHold: () -> Unit,
    onClearWallpaper: Boolean,
    darkText: Boolean,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val ink = pageInk(onClearWallpaper, darkText)
    Row(
        modifier = modifier.height(32.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            key(index) {
                PageDot(
                    index = index,
                    selected = index == selected,
                    ink = ink,
                    onSelect = { onSelect(index) },
                    onHold = onHold
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageDot(
    index: Int,
    selected: Boolean,
    ink: androidx.compose.ui.graphics.Color,
    onSelect: () -> Unit,
    onHold: () -> Unit
) {
    val width by animateDpAsState(if (selected) 18.dp else 7.dp, label = "dot")
    val description = stringResource(R.string.screen_number, index + 1)
    Box(
        modifier = Modifier
            .width(32.dp)
            .height(32.dp)
            .semantics { contentDescription = description }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSelect,
                onLongClick = onHold
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(width = width, height = 7.dp)
                .clip(CircleShape)
                .background(ink.copy(alpha = if (selected) 0.95f else 0.38f))
        )
    }
}
