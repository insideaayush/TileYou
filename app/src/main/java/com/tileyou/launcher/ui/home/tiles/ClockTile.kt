package com.tileyou.launcher.ui.home.tiles

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.TileSize
import com.tileyou.launcher.model.roleForOrder
import com.tileyou.launcher.ui.home.TileShell
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TimeFmt = SimpleDateFormat("HH:mm", Locale.US)

private fun nextAlarmHm(context: Context): String? {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
    val next = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) am.nextAlarmClock else null
    return next?.triggerTime?.let { TimeFmt.format(Date(it)) }
}

/** The Clock live tile (§5): flips between the clock glyph and the next alarm / time. */
@Composable
fun ClockTile(
    tile: Tile,
    shape: TileShape,
    tick: Int,
    isEditMode: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onRemove: () -> Unit,
    onResize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val alarm = remember { nextAlarmHm(context) }
    val now = remember { TimeFmt.format(Date()) }
    val showB = tick % 3 == 2 // §5 faceB formula for clock
    val isSmall = tile.size == TileSize.SMALL

    TileShell(
        role = roleForOrder(tile.order),
        size = tile.size,
        shape = shape,
        label = if (isSmall) null else "clock",
        isEditMode = isEditMode,
        onTap = onTap,
        onLongPress = onLongPress,
        onRemove = onRemove,
        onResize = onResize,
        modifier = modifier
    ) { onColor ->
        FlipFace(showB = showB, modifier = Modifier.fillMaxSize()) { faceB ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (faceB) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = alarm ?: now,
                            color = onColor,
                            fontSize = if (isSmall) 22.sp else 40.sp,
                            fontWeight = FontWeight.Light,
                            lineHeight = 42.sp
                        )
                        Text(
                            text = if (alarm != null) "alarm" else "now",
                            color = onColor,
                            fontSize = 11.sp
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = "clock",
                        tint = onColor
                    )
                }
            }
        }
    }
}
