package com.tileyou.launcher.ui.home.tiles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.live.LiveCenter
import com.tileyou.launcher.live.LiveKind
import com.tileyou.launcher.live.MessagePeek
import com.tileyou.launcher.live.NextEvent
import com.tileyou.launcher.live.NowPlaying
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.model.roleForOrder
import com.tileyou.launcher.ui.components.AppGlyph
import com.tileyou.launcher.ui.home.TileShell
import com.tileyou.launcher.ui.live.liveFaceVisible
import com.tileyou.launcher.ui.theme.LocalIconScale
import com.tileyou.launcher.ui.theme.LocalMidColumns
import com.tileyou.launcher.ui.theme.iconSizeFor
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SystemLiveTile(
    tile: Tile,
    app: AppInfo?,
    kind: LiveKind,
    shape: TileShape,
    tick: Int,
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
    val music by LiveCenter.music.collectAsStateWithLifecycle()
    val missed by LiveCenter.missed.collectAsStateWithLifecycle()
    val event by LiveCenter.event.collectAsStateWithLifecycle()
    val message by LiveCenter.message.collectAsStateWithLifecycle()
    val photo by LiveCenter.photo.collectAsStateWithLifecycle()
    val playingHere = music?.takeIf { it.packageName == tile.packageName }
    val hasFace = when (kind) {
        LiveKind.PHONE -> (missed?.count ?: 0) > 0
        LiveKind.MESSAGES -> message.matches(tile.packageName) && (message?.count ?: 0) > 0
        LiveKind.CALENDAR -> if (tile.size == TileSize.SMALL) (event?.count ?: 0) > 0 else true
        LiveKind.PHOTOS -> photo != null
        LiveKind.MUSIC -> playingHere != null
        LiveKind.CLOCK -> false
    }
    val showB = !isEditMode && hasFace && (
        (kind == LiveKind.MUSIC && playingHere != null && tile.size != TileSize.SMALL) ||
            liveFaceVisible(tick, tile.order)
        )
    val glyphSize = iconSizeFor(tile.size, LocalIconScale.current, LocalMidColumns.current)

    TileShell(
        role = roleForOrder(tile.order),
        size = tile.size,
        shape = shape,
        label = null,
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
        insetContent = kind != LiveKind.MUSIC && kind != LiveKind.PHOTOS,
        modifier = modifier
    ) { onColor ->
        FlipFace(showB = showB, modifier = Modifier.fillMaxSize()) { faceB ->
            if (!faceB && app != null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AppGlyph(app = app, tint = onColor, size = glyphSize)
                }
            } else {
                when (kind) {
                    LiveKind.PHONE -> PhoneFace(missed?.count ?: 0, missed?.name, tile.size, onColor)
                    LiveKind.MESSAGES -> message?.let { MessageFace(it, tile.size, onColor) }
                    LiveKind.CALENDAR -> CalendarFace(event, tile.size, onColor)
                    LiveKind.PHOTOS -> photo?.let {
                        Image(
                            bitmap = it,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    LiveKind.MUSIC -> music?.let { MusicFace(it, tile.size, onColor) }
                    LiveKind.CLOCK -> Unit
                }
            }
        }
    }
}

private fun MessagePeek?.matches(packageName: String): Boolean {
    val peek = this ?: return false
    return peek.ownerPackage == null || peek.ownerPackage == packageName
}

@Composable
private fun CountFace(count: Int, onColor: Color) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = count.toString(),
            color = onColor,
            fontSize = 32.sp,
            fontWeight = FontWeight.Light,
            maxLines = 1
        )
    }
}

@Composable
private fun PhoneFace(count: Int, name: String?, size: TileSize, onColor: Color) {
    if (size == TileSize.SMALL) {
        CountFace(count, onColor)
        return
    }
    if (size == TileSize.STRIP) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Text(count.toString(), color = onColor, fontSize = 28.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("missed", color = onColor.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1)
                if (!name.isNullOrBlank()) {
                    Text(name, color = onColor, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        return
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text(
            text = count.toString(),
            color = onColor,
            fontSize = if (size == TileSize.WIDE) 48.sp else 36.sp,
            fontWeight = FontWeight.Light,
            maxLines = 1
        )
        Text("missed", color = onColor.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 1)
        if (!name.isNullOrBlank()) {
            Text(
                text = name,
                color = onColor,
                fontSize = if (size == TileSize.WIDE) 16.sp else 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MessageFace(peek: MessagePeek, size: TileSize, onColor: Color) {
    if (size == TileSize.SMALL) {
        CountFace(peek.count, onColor)
        return
    }
    if (size == TileSize.STRIP) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Text(peek.count.toString(), color = onColor, fontSize = 28.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(peek.from, color = onColor, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (peek.text.isNotBlank()) {
                    Text(peek.text, color = onColor.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        return
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text(
            text = peek.from,
            color = onColor,
            fontSize = if (size == TileSize.WIDE) 18.sp else 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (peek.text.isNotBlank()) {
            Text(
                text = peek.text,
                color = onColor.copy(alpha = 0.8f),
                fontSize = 14.sp,
                lineHeight = 18.sp,
                maxLines = if (size == TileSize.WIDE) 3 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CalendarFace(event: NextEvent?, size: TileSize, onColor: Color) {
    if (size == TileSize.SMALL) {
        CountFace(event?.count ?: 0, onColor)
        return
    }
    val today = LocalDate.now()
    val weekday = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).lowercase()
    if (size == TileSize.MEDIUM) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text(weekday, color = onColor.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1)
            Text(today.dayOfMonth.toString(), color = onColor, fontSize = 36.sp, fontWeight = FontWeight.Light, maxLines = 1)
            if (event != null) {
                Text(event.title, color = onColor, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(event.whenLabel, color = onColor.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1)
            }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val short = size != TileSize.WIDE && maxHeight < 64.dp
        val daySize = when {
            size == TileSize.WIDE -> 44.sp
            short -> 22.sp
            else -> 32.sp
        }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column {
                if (!short) {
                    Text(weekday, color = onColor.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1)
                }
                Text(
                    today.dayOfMonth.toString(),
                    color = onColor,
                    fontSize = daySize,
                    fontWeight = FontWeight.Light,
                    maxLines = 1
                )
            }
            if (event != null) {
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(event.title, color = onColor, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = if (size == TileSize.WIDE) 2 else 1, overflow = TextOverflow.Ellipsis)
                    if (!short) {
                        Text(event.whenLabel, color = onColor.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicFace(now: NowPlaying, size: TileSize, onColor: Color) {
    val art = now.art
    if (art != null) {
        when (size) {
            TileSize.SMALL -> Box(Modifier.fillMaxSize()) {
                AlbumCover(art, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    TransportButton(
                        icon = if (now.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        description = if (now.playing) "pause" else "play",
                        tint = Color.White,
                        onArt = true,
                        button = 52.dp
                    ) { LiveCenter.toggle(now.packageName) }
                }
            }
            TileSize.MEDIUM -> Box(Modifier.fillMaxSize()) {
                AlbumCover(art, Modifier.fillMaxSize())
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                        .padding(start = 12.dp, end = 6.dp, top = 36.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(now.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (now.artist.isNotBlank()) {
                            Text(now.artist, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    PlayButton(now, onArt = true)
                }
            }
            TileSize.WIDE -> Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                AlbumCover(art, Modifier.albumSlot())
                Column(
                    modifier = Modifier.weight(1f).padding(start = 14.dp, end = 6.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(now.title, color = onColor, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (now.artist.isNotBlank()) {
                        Text(now.artist, color = onColor.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TransportButton(Icons.Filled.SkipPrevious, "previous", onColor) {
                            LiveCenter.skip(now.packageName, next = false)
                        }
                        PlayButton(now, onArt = false, tint = onColor)
                        TransportButton(Icons.Filled.SkipNext, "next", onColor) {
                            LiveCenter.skip(now.packageName, next = true)
                        }
                    }
                }
            }
            TileSize.STRIP -> Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                AlbumCover(art, Modifier.albumSlot())
                Text(
                    now.title,
                    color = onColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                )
                PlayButton(now, onArt = false, tint = onColor)
            }
        }
        return
    }
    Box(
        Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (size == TileSize.STRIP) 16.dp else 12.dp,
                vertical = if (size == TileSize.STRIP) 0.dp else 12.dp
            )
    ) {
        if (size == TileSize.SMALL) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PlayButton(now, onArt = false, tint = onColor)
            }
            return@Box
        }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(now.title, color = onColor, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (size != TileSize.MEDIUM && now.artist.isNotBlank()) {
                    Text(now.artist, color = onColor.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (size == TileSize.WIDE) {
                TransportButton(Icons.Filled.SkipPrevious, "previous", onColor) { LiveCenter.skip(now.packageName, next = false) }
            }
            PlayButton(now, onArt = false, tint = onColor)
            if (size == TileSize.WIDE) {
                TransportButton(Icons.Filled.SkipNext, "next", onColor) { LiveCenter.skip(now.packageName, next = true) }
            }
        }
    }
}

/** Whole cover, with its left edge on the tile’s left edge. */
@Composable
private fun AlbumCover(art: ImageBitmap, modifier: Modifier) {
    Image(
        bitmap = art,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        alignment = Alignment.CenterStart,
        modifier = modifier
    )
}

/** Square slot the height of the tile, starting at the tile’s left edge. */
private fun Modifier.albumSlot(): Modifier =
    fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true)

@Composable
private fun PlayButton(now: NowPlaying, onArt: Boolean, tint: Color = Color.White) {
    TransportButton(
        icon = if (now.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
        description = if (now.playing) "pause" else "play",
        tint = tint,
        onArt = onArt
    ) { LiveCenter.toggle(now.packageName) }
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onArt: Boolean = false,
    button: androidx.compose.ui.unit.Dp = 40.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(button)
            .clip(CircleShape)
            .then(if (onArt) Modifier.background(Color.Black.copy(alpha = 0.45f)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(button * 0.55f))
    }
}
