package com.tileyou.launcher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.R
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.packTiles
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

private val TimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun HomeScreen(
    homeTiles: List<HomeTile>,
    isEditMode: Boolean,
    onTileTap: (HomeTile) -> Unit,
    onTileLongPress: (Tile) -> Unit,
    onRemoveTile: (Tile) -> Unit,
    onOpenDrawer: () -> Unit,
    onDoneEditing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val columns = 4
    val gap = 10.dp

    BoxWithConstraints(modifier = modifier) {
        val cellSize = (maxWidth - 16.dp - gap * (columns - 1)) / columns
        val placed = remember(homeTiles) { packTiles(homeTiles.map { it.tile }, columns) }
        val totalRows = placed.maxOfOrNull { it.row + it.tile.size.rows } ?: 0

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(8.dp)
        ) {
            Header(
                isEditMode = isEditMode,
                onOpenDrawer = onOpenDrawer,
                onDoneEditing = onDoneEditing
            )

            Spacer(Modifier.height(12.dp))

            if (homeTiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.empty_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cellSize * totalRows + gap * maxOf(0, totalRows - 1))
                ) {
                    placed.forEach { placedTile ->
                        val homeTile = homeTiles.firstOrNull {
                            it.tile.id == placedTile.tile.id
                        } ?: return@forEach

                        TileItem(
                            homeTile = homeTile,
                            isEditMode = isEditMode,
                            onTap = { onTileTap(homeTile) },
                            onLongPress = { onTileLongPress(homeTile.tile) },
                            onRemove = { onRemoveTile(homeTile.tile) },
                            modifier = Modifier
                                .offset(
                                    x = (cellSize + gap) * placedTile.col,
                                    y = (cellSize + gap) * placedTile.row
                                )
                                .size(
                                    width = cellSize * placedTile.tile.size.columns +
                                        gap * (placedTile.tile.size.columns - 1),
                                    height = cellSize * placedTile.tile.size.rows +
                                        gap * (placedTile.tile.size.rows - 1)
                                )
                        )
                    }
                }
            }

            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
private fun Header(
    isEditMode: Boolean,
    onOpenDrawer: () -> Unit,
    onDoneEditing: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Clock(modifier = Modifier.weight(1f))
        if (isEditMode) {
            Button(onClick = onDoneEditing) {
                Text(stringResource(R.string.done))
            }
        } else {
            IconButton(onClick = onOpenDrawer) {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = stringResource(R.string.all_apps)
                )
            }
        }
    }
}

@Composable
private fun Clock(modifier: Modifier = Modifier) {
    var time by remember { mutableStateOf(LocalDateTime.now().format(TimeFormatter)) }
    LaunchedEffect(Unit) {
        while (true) {
            time = LocalDateTime.now().format(TimeFormatter)
            delay(1_000)
        }
    }
    Text(
        text = time,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}
