package com.tileyou.launcher.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.R

/** The bottom dock (§6 / §7): search bar + all-apps arrow button. */
@Composable
fun Dock(
    onOpenSearch: () -> Unit,
    onOpenAllApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = scheme.surface.copy(alpha = 0.55f),
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.weight(1f).height(56.dp)
        ) {
            Row(
                modifier = Modifier
                    .clickable(onClick = onOpenSearch)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.search_apps_web),
                    fontSize = 15.sp,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        Surface(
            color = scheme.primary.copy(alpha = 0.9f),
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.size(56.dp)
        ) {
            Box(
                modifier = Modifier.clickable(onClick = onOpenAllApps),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.all_apps),
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
