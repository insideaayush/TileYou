package com.tileyou.launcher.ui.home.tiles

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.data.AppInfo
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private val TimeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

private fun nextAlarmHm(context: Context): String? {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
    val next = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) am.nextAlarmClock else null
    return next?.triggerTime?.let { TimeFmt.format(Date(it)) }
}

/** Clock live tile: flips between the app icon and a single-line time. */
@Composable
fun ClockTile(
    tile: Tile,
    app: AppInfo?,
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val alarm = remember { nextAlarmHm(context) }
    var time by remember { mutableStateOf(TimeFmt.format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            time = TimeFmt.format(Date())
            delay(1_000)
        }
    }
    val showB = !isEditMode && liveFaceVisible(tick, tile.order)
    val isSmall = tile.size == TileSize.SMALL
    val glyphSize = iconSizeFor(tile.size, LocalIconScale.current, LocalMidColumns.current)

    TileShell(
        role = roleForOrder(tile.order),
        size = tile.size,
        shape = shape,
        label = if (isSmall) null else app?.label,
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
        FlipFace(showB = showB, modifier = Modifier.fillMaxSize()) { faceB ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (!faceB && app != null) {
                    AppGlyph(
                        app = app,
                        tint = onColor,
                        size = glyphSize
                    )
                } else {
                    Text(
                        text = if (faceB && alarm != null) alarm else time,
                        color = onColor,
                        fontSize = if (isSmall || tile.size == TileSize.STRIP) 20.sp else 36.sp,
                        fontWeight = FontWeight.Light,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}
