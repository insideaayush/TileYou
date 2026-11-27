package com.tileyou.launcher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.R

@Composable
fun LookAndSettings(
    onOpenCustomize: () -> Unit,
    onOpenTileYouSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onTuneBounds: (Rect) -> Unit = {},
    onSettingsBounds: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CircleShape,
            modifier = Modifier
                .size(48.dp)
                .onGloballyPositioned { onTuneBounds(it.boundsInRoot()) }
        ) {
            IconButton(onClick = onOpenCustomize) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = stringResource(R.string.customize),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        SettingsButton(
            onTileYou = onOpenTileYouSettings,
            onSystem = onOpenSystemSettings,
            onBounds = onSettingsBounds
        )
    }
}

@Composable
fun SettingsButton(
    onTileYou: () -> Unit,
    onSystem: () -> Unit,
    onBounds: (Rect) -> Unit = {}
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CircleShape,
            modifier = Modifier
                .size(48.dp)
                .onGloballyPositioned { onBounds(it.boundsInRoot()) }
        ) {
            IconButton(onClick = { open = true }) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.settings),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.tileyou_settings)) },
                onClick = {
                    open = false
                    onTileYou()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.system_settings)) },
                onClick = {
                    open = false
                    onSystem()
                }
            )
        }
    }
}
