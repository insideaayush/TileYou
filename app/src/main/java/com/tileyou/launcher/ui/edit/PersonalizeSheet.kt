package com.tileyou.launcher.ui.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.R
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.ui.theme.DarkMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalizeSheet(
    shape: TileShape,
    darkMode: DarkMode,
    liveTiles: Boolean,
    onShape: (TileShape) -> Unit,
    onDarkMode: (DarkMode) -> Unit,
    onLiveTiles: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
            Text(
                text = stringResource(R.string.personalize),
                fontSize = 22.sp,
                fontWeight = FontWeight.Normal,
                color = scheme.onSurface
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.tile_shape),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TileShape.entries.forEach { option ->
                    val selected = option == shape
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh)
                            .clickable { onShape(option) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = option.name.lowercase(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) scheme.onSecondaryContainer else scheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SettingRow(
                title = stringResource(R.string.dark_theme),
                checked = darkMode == DarkMode.DARK,
                onChecked = { onDarkMode(if (it) DarkMode.DARK else DarkMode.SYSTEM) }
            )
            Spacer(Modifier.height(8.dp))
            SettingRow(
                title = stringResource(R.string.live_tiles),
                checked = liveTiles,
                onChecked = onLiveTiles
            )
        }
    }
}

@Composable
private fun SettingRow(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
