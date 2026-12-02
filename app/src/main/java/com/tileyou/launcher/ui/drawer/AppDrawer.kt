package com.tileyou.launcher.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.AddToHomeScreen
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tileyou.launcher.R
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.data.AppShortcut
import com.tileyou.launcher.model.roleForOrder
import com.tileyou.launcher.model.tileId
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import kotlinx.coroutines.launch
import com.tileyou.launcher.ui.components.AppGlyph
import com.tileyou.launcher.ui.components.SettingsButton
import com.tileyou.launcher.ui.components.warmGlyph
import com.tileyou.launcher.ui.theme.LocalTilePaint
import com.tileyou.launcher.ui.theme.pageInk
import com.tileyou.launcher.ui.theme.pageTextStyle
import com.tileyou.launcher.ui.theme.tileColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawer(
    apps: List<AppInfo>,
    recent: List<AppInfo> = emptyList(),
    pinnedPackages: Set<String>,
    pinnedActionIds: Set<String>,
    shortcuts: Map<String, List<AppShortcut>>,
    focusSearch: Boolean,
    onLaunch: (AppInfo) -> Unit,
    onPin: (AppInfo) -> Unit,
    onUnpin: (String) -> Unit,
    onPinShortcut: (AppShortcut) -> Unit,
    onUnpinShortcut: (AppShortcut) -> Unit,
    onLaunchShortcut: (AppShortcut) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    canUninstall: (String) -> Boolean,
    onBack: () -> Unit,
    onOpenTileYouSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onSubmitSearch: (String, List<AppInfo>) -> Unit,
    onClearWallpaper: Boolean = false,
    wallpaperDarkText: Boolean = false,
    solidDarkText: Boolean? = null,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }
    }
    val showRecent = query.isBlank() && recent.isNotEmpty()
    val uninstallable = remember(apps) {
        apps.map { it.packageName }.filter(canUninstall).toSet()
    }
    val grouped = remember(filtered) { filtered.groupBy { it.label.firstOrNull()?.uppercaseChar() ?: '#' } }
    val letterIndex = remember(grouped, showRecent, recent.size) {
        val index = mutableMapOf<Char, Int>()
        var cursor = if (showRecent) 1 + recent.size else 0
        grouped.forEach { (letter, groupApps) ->
            index[letter] = cursor
            cursor += 1 + groupApps.size
        }
        index
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(apps) {
        apps.forEach { warmGlyph(it) }
    }
    var pickerOpen by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val scheme = MaterialTheme.colorScheme
    val contrast = onClearWallpaper || solidDarkText != null
    val ink = pageInk(contrast, solidDarkText ?: wallpaperDarkText)
    val textStyle = pageTextStyle(onClearWallpaper, wallpaperDarkText)

    if (pickerOpen) {
        BackHandler { pickerOpen = false }
    }

    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 4.dp, end = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ink)
            }
            Text(
                text = stringResource(R.string.all_apps),
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraLight,
                letterSpacing = (-1.2).sp,
                color = ink,
                style = textStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            SettingsButton(
                onTileYou = onOpenTileYouSettings,
                onSystem = onOpenSystemSettings
            )
        }

        Surface(
            color = scheme.surface.copy(alpha = 0.55f),
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
                .height(56.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = TextStyle(color = scheme.onSurface, fontSize = 15.sp),
                    cursorBrush = SolidColor(scheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSubmitSearch(query, filtered) }
                    ),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_apps_web),
                                    fontSize = 15.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                    }
                )
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { query = "" },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.clear_search),
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = filtered.size.toString(),
                    fontSize = 13.sp,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }

        androidx.compose.runtime.LaunchedEffect(focusSearch) {
            if (focusSearch) focusRequester.requestFocus()
        }

        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            if (showRecent) {
                item(key = "recent-label") {
                    Text(
                        text = stringResource(R.string.recent_apps),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 2.dp)
                    )
                }
                items(recent, key = { "recent-${it.packageName}" }) { app ->
                    AppRow(
                        app = app,
                        isPinned = app.packageName in pinnedPackages,
                        actions = shortcuts[app.packageName].orEmpty().take(4),
                        pinnedActionIds = pinnedActionIds,
                        onLaunch = { onLaunch(app) },
                        onPin = { onPin(app) },
                        onUnpin = { onUnpin(app.packageName) },
                        onPinShortcut = onPinShortcut,
                        onUnpinShortcut = onUnpinShortcut,
                        onLaunchShortcut = onLaunchShortcut,
                        onAppInfo = { onAppInfo(app.packageName) },
                        onUninstall = { onUninstall(app.packageName) },
                        canUninstall = app.packageName in uninstallable,
                        labelColor = ink,
                        labelStyle = textStyle
                    )
                }
            }
            grouped.forEach { (letter, groupApps) ->
                item(key = "letter-$letter") {
                    LetterTile(letter = letter, onClick = { pickerOpen = true })
                }
                items(groupApps, key = { it.packageName }) { app ->
                    AppRow(
                        app = app,
                        isPinned = app.packageName in pinnedPackages,
                        actions = shortcuts[app.packageName].orEmpty().take(4),
                        pinnedActionIds = pinnedActionIds,
                        onLaunch = { onLaunch(app) },
                        onPin = { onPin(app) },
                        onUnpin = { onUnpin(app.packageName) },
                        onPinShortcut = onPinShortcut,
                        onUnpinShortcut = onUnpinShortcut,
                        onLaunchShortcut = onLaunchShortcut,
                        onAppInfo = { onAppInfo(app.packageName) },
                        onUninstall = { onUninstall(app.packageName) },
                        canUninstall = app.packageName in uninstallable,
                        labelColor = ink,
                        labelStyle = textStyle
                    )
                }
            }
        }
    }
        if (pickerOpen) {
            CategoryPicker(
                letters = grouped.keys.toList(),
                current = grouped.keys.lastOrNull { (letterIndex[it] ?: 0) <= listState.firstVisibleItemIndex },
                onPick = { letter ->
                    pickerOpen = false
                    val index = letterIndex[letter] ?: return@CategoryPicker
                    scope.launch { listState.smoothScrollToItem(index) }
                },
                onDismiss = { pickerOpen = false }
            )
        }
    }
}

/**
 * One continuous glide. Each frame moves toward where the letter actually is,
 * so the list never restarts an animation or snaps at the end.
 */
private suspend fun LazyListState.smoothScrollToItem(targetIndex: Int) {
    val target = targetIndex.coerceIn(0, (layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
    if (firstVisibleItemIndex == target && firstVisibleItemScrollOffset == 0) return
    scroll {
        var velocity = 0f
        repeat(180) {
            withFrameNanos { }
            val remaining = distanceTo(target)
            if (abs(remaining) <= 1.5f) {
                scrollBy(remaining)
                return@scroll
            }
            val viewport = layoutInfo.viewportSize.height.coerceAtLeast(1).toFloat()
            val maxStep = viewport * 0.085f
            val desired = remaining.coerceIn(-maxStep, maxStep)
            val follow = if (abs(remaining) < viewport * 0.45f) 0.42f else 0.2f
            velocity += (desired - velocity) * follow
            val scrolled = scrollBy(velocity)
            if (scrolled == 0f) return@scroll
        }
    }
}

/** Pixels to scroll so [target] sits on the top edge. Exact once that row is on screen. */
private fun LazyListState.distanceTo(target: Int): Float {
    val visible = layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
    if (visible != null) return visible.offset.toFloat()
    return (target - firstVisibleItemIndex) * averageItemSize() - firstVisibleItemScrollOffset
}

private fun LazyListState.averageItemSize(): Float {
    val visible = layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) return 72f
    return visible.sumOf { it.size } / visible.size.toFloat()
}

@Composable
private fun LetterTile(
    letter: Char,
    onClick: () -> Unit,
    selected: Boolean = false,
    inset: Boolean = true,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val paint = LocalTilePaint.current
    val (background, onColor) = tileColors(scheme, roleForOrder(letter.code), paint)
    Box(
        modifier = modifier
            .then(if (inset) Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp).size(52.dp) else Modifier)
            .border(
                width = if (selected) 2.dp else 0.dp,
                color = if (selected) scheme.onSurface else Color.Transparent,
                shape = CircleShape
            )
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter.toString().lowercase(),
            color = onColor,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CategoryPicker(
    letters: List<Char>,
    current: Char?,
    onPick: (Char) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = scheme.surface,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.jump_to),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light,
                    color = scheme.onSurface,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
                val columns = if (letters.size < 5) letters.size.coerceAtLeast(1) else 5
                letters.chunked(columns).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { letter ->
                            LetterTile(
                                letter = letter,
                                onClick = { onPick(letter) },
                                selected = letter == current,
                                inset = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                        repeat(columns - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(
    app: AppInfo,
    isPinned: Boolean,
    actions: List<AppShortcut>,
    pinnedActionIds: Set<String>,
    onLaunch: () -> Unit,
    onPin: () -> Unit,
    onUnpin: () -> Unit,
    onPinShortcut: (AppShortcut) -> Unit,
    onUnpinShortcut: (AppShortcut) -> Unit,
    onLaunchShortcut: (AppShortcut) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    canUninstall: Boolean,
    labelColor: Color,
    labelStyle: TextStyle
) {
    var menuOpen by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val paint = LocalTilePaint.current
    val (iconBg, iconColor) = tileColors(scheme, roleForOrder(app.packageName.hashCode()), paint)
    val chip = RoundedCornerShape(16.dp)
    val menuWidth = 300.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onLaunch, onLongClick = { menuOpen = true })
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(chip)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            AppGlyph(app = app, tint = iconColor, size = 48.dp, expandThemed = true)
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = app.label,
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = labelColor,
            style = labelStyle,
            modifier = Modifier.weight(1f)
        )

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            modifier = Modifier.width(menuWidth)
        ) {
            Spacer(Modifier.width(menuWidth).height(0.dp))
            DropdownMenuItem(
                text = { Text(if (isPinned) stringResource(R.string.unpin) else stringResource(R.string.pin)) },
                leadingIcon = { HomeActionIcon(onHome = isPinned) },
                onClick = { menuOpen = false; if (isPinned) onUnpin() else onPin() },
                modifier = Modifier.heightIn(min = 56.dp)
            )
            if (actions.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.actions),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 4.dp)
                )
                actions.forEach { action ->
                    val pinned = tileId(app.packageName, action.id) in pinnedActionIds
                    Row(
                        modifier = Modifier.width(menuWidth).heightIn(min = 56.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .clickable {
                                    menuOpen = false
                                    onLaunchShortcut(action)
                                }
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val icon = action.icon
                            if (icon != null) {
                                Image(
                                    bitmap = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = action.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 12.dp, end = 8.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (pinned) onUnpinShortcut(action) else onPinShortcut(action)
                            }
                        ) {
                            HomeActionIcon(
                                onHome = pinned,
                                description = stringResource(if (pinned) R.string.unpin else R.string.pin)
                            )
                        }
                    }
                }
                HorizontalDivider()
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_info)) },
                onClick = { menuOpen = false; onAppInfo() },
                modifier = Modifier.heightIn(min = 56.dp)
            )
            if (canUninstall) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.uninstall)) },
                    onClick = { menuOpen = false; onUninstall() },
                    modifier = Modifier.heightIn(min = 56.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeActionIcon(onHome: Boolean, description: String? = null) {
    Icon(
        imageVector = if (onHome) Icons.Outlined.RemoveCircleOutline else Icons.AutoMirrored.Outlined.AddToHomeScreen,
        contentDescription = description
    )
}
