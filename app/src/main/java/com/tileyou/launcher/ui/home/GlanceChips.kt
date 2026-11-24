package com.tileyou.launcher.ui.home

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Glance row. Battery is intentionally not shown. Returns false when there is nothing to show. */
@Composable
fun GlanceChips(onOpenClock: () -> Unit, modifier: Modifier = Modifier): Boolean {
    val context = LocalContext.current
    val alarm = remember { nextAlarm(context) }
    if (alarm == null) return false

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GlanceChip(Icons.Outlined.Alarm, alarm, onOpenClock)
    }
    return true
}

private fun nextAlarm(context: Context): String? {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
    val next = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) am.nextAlarmClock else null
    return next?.triggerTime?.let {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
    }
}

@Composable
private fun GlanceChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.height(32.dp)
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface
            )
        }
    }
}
