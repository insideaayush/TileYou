package com.tileyou.launcher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.R
import com.tileyou.launcher.ui.UninstallNotice
import com.tileyou.launcher.ui.UninstallPhase

@Composable
fun TileActionDialog(
    showUninstall: Boolean,
    onRemove: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val scheme = MaterialTheme.colorScheme
    BoxScrim(onDismiss = onDismiss, modifier = modifier) {
        Surface(
            color = scheme.surface,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                ActionRow(stringResource(R.string.remove_from_home), onRemove)
                if (showUninstall) {
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.45f))
                    ActionRow(stringResource(R.string.uninstall), onUninstall)
                }
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.45f))
                ActionRow(stringResource(R.string.cancel), onDismiss)
            }
        }
    }
}

@Composable
private fun BoxScrim(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun UninstallNoticeDialog(
    notice: UninstallNotice,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val working = notice.phase == UninstallPhase.Working
    val title = stringResource(
        when (notice.phase) {
            UninstallPhase.Working -> R.string.uninstall_working
            UninstallPhase.Done -> R.string.uninstall_done
            UninstallPhase.Cancelled -> R.string.uninstall_cancelled
            UninstallPhase.Failed -> R.string.uninstall_failed
        }
    )
    val detail = when (notice.phase) {
        UninstallPhase.Working -> stringResource(R.string.uninstall_confirm)
        UninstallPhase.Failed -> notice.failure?.takeIf { it.isNotBlank() } ?: notice.label
        else -> notice.label
    }
    BackHandler(enabled = !working, onBack = onDismiss)
    BoxScrim(onDismiss = { if (!working) onDismiss() }, modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (working) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(16.dp))
                    }
                    Column {
                        Text(text = title, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = detail,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                if (!working) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    ActionRow(stringResource(R.string.done), onDismiss)
                }
            }
        }
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 16.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    )
}
