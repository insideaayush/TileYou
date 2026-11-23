package com.tileyou.launcher.ui.home

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.R
import com.tileyou.launcher.model.HomeTile
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.model.packTiles
import com.tileyou.launcher.ui.home.tiles.ClockTile
import com.tileyou.launcher.ui.live.rememberTicker
import com.tileyou.launcher.ui.theme.LocalLiveTiles
import com.tileyou.launcher.ui.theme.LocalTileShape
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val WeekdayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)

private val ClockPackages = setOf("com.google.android.deskclock", "com.android.deskclock")

@Composable
fun HomeScreen(
    homeTiles: List<HomeTile>,
    isEditMode: Boolean,
    onTileTap: (HomeTile) -> Unit,
    onTileLongPress: (Tile) -> Unit,
    onRemoveTile: (Tile) -> Unit,
    onResizeTile: (Tile) -> Unit,
    onDoneEditing: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAllApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = LocalTileShape.current
    val liveEnabled = LocalLiveTiles.current
    val tick = rememberTicker(enabled = liveEnabled)
    val density = LocalDensity.current
    val currentOnOpenAllApps by rememberUpdatedState(onOpenAllApps)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .pointerInput(Unit) {
                var total = 0f
                var triggered = false
                val threshold = with(density) { 96.dp.toPx() }
                detectHorizontalDragGestures(
                    onDragEnd = { total = 0f; triggered = false },
                    onHorizontalDrag = { _, dragAmount ->
                        total += dragAmount
                        if (!triggered && total < -threshold) {
                            triggered = true
                            currentOnOpenAllApps()
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Header(
                isEditMode = isEditMode,
                onOpenCustomize = onOpenCustomize,
                onDoneEditing = onDoneEditing
            )
            Spacer(Modifier.height(14.dp))
            GlanceChips(onOpenClock = { })
            Spacer(Modifier.height(20.dp))
            TileGrid(
                homeTiles = homeTiles,
                isEditMode = isEditMode,
                shape = shape,
                tick = tick,
                onTileTap = onTileTap,
                onTileLongPress = onTileLongPress,
                onRemoveTile = onRemoveTile,
                onResizeTile = onResizeTile
            )
            Spacer(Modifier.height(24.dp))
        }

        Dock(
            onOpenSearch = onOpenSearch,
            onOpenAllApps = onOpenAllApps,
            modifier = Modifier.navigationBarsPadding().padding(bottom = 20.dp)
        )
    }
}

@Composable
private fun Header(
    isEditMode: Boolean,
    onOpenCustomize: () -> Unit,
    onDoneEditing: () -> Unit
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        now = LocalDateTime.now()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (isEditMode) {
                Text(
                    text = stringResource(R.string.edit_home),
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraLight,
                    lineHeight = 44.sp,
                    letterSpacing = (-1.2).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = now.format(WeekdayFmt).lowercase(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = now.format(DateFmt).lowercase(),
                    fontSize = 60.sp,
                    fontWeight = FontWeight.ExtraLight,
                    lineHeight = 60.sp,
                    letterSpacing = (-1.8).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (isEditMode) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                androidx.compose.material3.Button(
                    onClick = onDoneEditing,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(stringResource(R.string.done))
                }
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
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
        }
    }
}

@Composable
private fun TileGrid(
    homeTiles: List<HomeTile>,
    isEditMode: Boolean,
    shape: TileShape,
    tick: Int,
    onTileTap: (HomeTile) -> Unit,
    onTileLongPress: (Tile) -> Unit,
    onRemoveTile: (Tile) -> Unit,
    onResizeTile: (Tile) -> Unit
) {
    val columns = 4
    val gap = 8.dp
    val rowHeight = 80.dp

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellSize = (maxWidth - gap * (columns - 1)) / columns
        val placed = remember(homeTiles) { packTiles(homeTiles.map { it.tile }, columns) }
        val totalRows = placed.maxOfOrNull { it.row + it.tile.size.rows } ?: 0

        if (homeTiles.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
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
                    .height(rowHeight * totalRows + gap * maxOf(0, totalRows - 1))
            ) {
                placed.forEach { placedTile ->
                    val homeTile = homeTiles.firstOrNull { it.tile.id == placedTile.tile.id } ?: return@forEach
                    val tileModifier = Modifier
                        .offset(
                            x = (cellSize + gap) * placedTile.col,
                            y = (rowHeight + gap) * placedTile.row
                        )
                        .size(
                            width = cellSize * placedTile.tile.size.columns +
                                gap * (placedTile.tile.size.columns - 1),
                            height = rowHeight * placedTile.tile.size.rows +
                                gap * (placedTile.tile.size.rows - 1)
                        )

                    if (placedTile.tile.packageName in ClockPackages) {
                        ClockTile(
                            tile = placedTile.tile,
                            shape = shape,
                            tick = tick,
                            isEditMode = isEditMode,
                            onTap = { onTileTap(homeTile) },
                            onLongPress = { onTileLongPress(homeTile.tile) },
                            onRemove = { onRemoveTile(homeTile.tile) },
                            onResize = { onResizeTile(homeTile.tile) },
                            modifier = tileModifier
                        )
                    } else {
                        AppTile(
                            homeTile = homeTile,
                            shape = shape,
                            isEditMode = isEditMode,
                            onTap = { onTileTap(homeTile) },
                            onLongPress = { onTileLongPress(homeTile.tile) },
                            onRemove = { onRemoveTile(homeTile.tile) },
                            onResize = { onResizeTile(homeTile.tile) },
                            modifier = tileModifier
                        )
                    }
                }
            }
        }
    }
}
