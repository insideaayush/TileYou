package com.tileyou.launcher.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tileyou.launcher.live.LiveCenter
import com.tileyou.launcher.live.TileListenerService
import com.tileyou.launcher.model.DefaultPageId
import com.tileyou.launcher.model.HomePage
import com.tileyou.launcher.model.Tile
import com.tileyou.launcher.model.MaxHomePages
import com.tileyou.launcher.ui.drawer.AppDrawer
import com.tileyou.launcher.ui.edit.LookPanel
import com.tileyou.launcher.ui.edit.PersonalizeSheet
import com.tileyou.launcher.ui.home.Dock
import com.tileyou.launcher.ui.home.TileActionDialog
import com.tileyou.launcher.ui.home.UninstallNoticeDialog
import com.tileyou.launcher.ui.home.DragDrop
import com.tileyou.launcher.ui.home.DraggedTileOverlay
import com.tileyou.launcher.ui.home.HomeDragBridge
import com.tileyou.launcher.ui.home.HomeScreen
import com.tileyou.launcher.ui.home.LocalHomeDrag
import com.tileyou.launcher.ui.home.NewPageEdge
import com.tileyou.launcher.ui.home.PageDots
import com.tileyou.launcher.ui.home.PageOverview
import com.tileyou.launcher.ui.home.driveHomeDrag
import com.tileyou.launcher.ui.home.followHomeDrag
import com.tileyou.launcher.ui.intro.GuideAnchors
import com.tileyou.launcher.ui.intro.WelcomeGuide
import com.tileyou.launcher.ui.theme.BackgroundKind
import com.tileyou.launcher.ui.theme.accentSeed
import com.tileyou.launcher.ui.theme.LauncherBackdrop
import com.tileyou.launcher.ui.theme.LocalIconScale
import com.tileyou.launcher.ui.theme.LocalMidColumns
import com.tileyou.launcher.ui.theme.LocalLiveTiles
import com.tileyou.launcher.ui.theme.LocalTilePaint
import com.tileyou.launcher.ui.theme.LocalTileShape
import com.tileyou.launcher.ui.theme.TilePaint
import com.tileyou.launcher.ui.theme.TileYouTheme
import com.tileyou.launcher.ui.theme.isDark
import com.tileyou.launcher.ui.theme.prefersDarkContent
import com.tileyou.launcher.ui.theme.rememberWallpaperDarkText
import com.tileyou.launcher.util.isDefaultHome
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun LauncherApp(viewModel: LauncherViewModel = viewModel()) {
    val homeTiles by viewModel.homeTiles.collectAsStateWithLifecycle()
    val homePages by viewModel.homePages.collectAsStateWithLifecycle()
    val currentPageId by viewModel.currentPageId.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val shape by viewModel.shape.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val liveTiles by viewModel.liveTiles.collectAsStateWithLifecycle()
    val background by viewModel.background.collectAsStateWithLifecycle()
    val tileFill by viewModel.tileFill.collectAsStateWithLifecycle()
    val tileFrosted by viewModel.tileFrosted.collectAsStateWithLifecycle()
    val frostTint by viewModel.frostTint.collectAsStateWithLifecycle()
    val customTileColors by viewModel.customTileColors.collectAsStateWithLifecycle()
    val wallpaperImage by viewModel.wallpaperImage.collectAsStateWithLifecycle()
    val wallpaperBlurred by viewModel.wallpaperBlurred.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val iconScale by viewModel.iconScale.collectAsStateWithLifecycle()
    val homeColumns by viewModel.homeColumns.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val recentApps by viewModel.recentApps.collectAsStateWithLifecycle()
    val autoPinNewApps by viewModel.autoPinNewApps.collectAsStateWithLifecycle()
    val uninstallNotice by viewModel.uninstallNotice.collectAsStateWithLifecycle()
    val introDone by viewModel.introDone.collectAsStateWithLifecycle()

    var focusSearch by remember { mutableStateOf(false) }
    var showPersonalize by remember { mutableStateOf(false) }
    var showLook by remember { mutableStateOf(false) }
    var lookFromSettings by remember { mutableStateOf(false) }
    var settingsVisible by remember { mutableStateOf(false) }
    var lookVisible by remember { mutableStateOf(false) }
    var accessTick by remember { mutableIntStateOf(0) }
    var pendingPermission by remember { mutableStateOf<String?>(null) }
    var introAllowing by remember { mutableStateOf(false) }
    var introAccessDone by remember { mutableStateOf(false) }
    var introEpoch by remember { mutableIntStateOf(0) }
    var guideAnchors by remember { mutableStateOf(GuideAnchors()) }
    var showPages by remember { mutableStateOf(false) }
    var tileAction by remember { mutableStateOf<Tile?>(null) }
    var pagesVisible by remember { mutableStateOf(false) }
    var returnHomeIndex by remember { mutableIntStateOf(0) }
    val pageJump = remember { booleanArrayOf(false) }
    val progress = remember { Animatable(0f) }
    val visiblePages = homePages.filter { !it.hidden }.ifEmpty { listOf(HomePage(DefaultPageId)) }
    val composedPageIds = remember { mutableStateOf(visiblePages.map { it.id }) }
    SideEffect { composedPageIds.value = visiblePages.map { it.id } }
    val settingsProgress = remember { Animatable(0f) }
    val lookProgress = remember { Animatable(0f) }
    val pagesProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val wallpaperPicker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) viewModel.importWallpaper(uri)
    }
    val tilePhotoPicker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) {
            LiveCenter.setChosenPhoto(context, uri)
            accessTick++
        }
    }
    val askPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val permission = pendingPermission
        pendingPermission = null
        if (!granted && permission != null) {
            val activity = context as? Activity
            if (activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
            ) {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(Uri.fromParts("package", context.packageName, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
        LiveCenter.refresh(context)
        accessTick++
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.noteUninstallPaused()
            }
            if (event == Lifecycle.Event.ON_RESUME) {
                accessTick++
                LiveCenter.refresh(context)
                viewModel.refreshShortcuts()
                viewModel.refreshRecents()
                viewModel.finishUninstallAttempt()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val homeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        accessTick++
    }
    val uninstallLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.finishUninstallAttempt(force = true)
    }
    LaunchedEffect(uninstallLauncher) {
        viewModel.uninstallRequests.collect { intent ->
            runCatching { uninstallLauncher.launch(intent) }.onFailure { error ->
                viewModel.failUninstall(error.message)
            }
        }
    }
    val isHome = remember(accessTick) { context.isDefaultHome() }
    val livePermissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        LiveCenter.refresh(context)
        if (introAllowing) {
            introAllowing = false
            val packages = homeTiles.map { it.tile.packageName }
            if (LiveCenter.wantsListener(packages) && !LiveCenter.listenerEnabled(context)) {
                context.startActivity(LiveCenter.notificationSettingsIntent(context))
            }
            introAccessDone = true
        } else {
            maybeAskNotificationAccess(context, homeTiles.map { it.tile.packageName })
        }
    }
    LaunchedEffect(liveTiles, homeTiles.map { it.tile.packageName }, introDone) {
        if (introDone != true || !liveTiles) return@LaunchedEffect
        val packages = homeTiles.map { it.tile.packageName }
        val needed = LiveCenter.missingPermissions(context, packages)
        val prefs = context.getSharedPreferences("tileyou_live", Context.MODE_PRIVATE)
        if (needed.isNotEmpty() && !prefs.getBoolean("runtime_asked", false)) {
            prefs.edit().putBoolean("runtime_asked", true).apply()
            livePermissions.launch(needed.toTypedArray())
        } else {
            maybeAskNotificationAccess(context, packages)
        }
    }
    val settle = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    TileYouTheme(
        darkMode = darkMode,
        theme = theme,
        accentSeed = accentSeed(tileFill, customTileColors)
    ) {
        val view = LocalView.current
        val dark = darkMode.isDark(isSystemInDarkTheme())
        val onClearWallpaper = background.showsClearWallpaper
        val wallpaperDarkText = rememberWallpaperDarkText(background.kind == BackgroundKind.WALLPAPER)
        val solidArgb = if (background.kind == BackgroundKind.SOLID) background.solidFor(dark) else null
        val solidDarkText = solidArgb?.let { Color(it).prefersDarkContent() }
        val tileDarkContent = when {
            background.kind == BackgroundKind.WALLPAPER && background.blur && wallpaperImage != null -> !dark
            background.kind == BackgroundKind.WALLPAPER -> wallpaperDarkText
            solidDarkText != null -> solidDarkText
            else -> !dark
        }
        val windowBlurPx = with(LocalDensity.current) { 32.dp.roundToPx() }
        val wantWindowBlur = background.kind == BackgroundKind.WALLPAPER &&
            background.blur &&
            wallpaperBlurred == null &&
            wallpaperImage == null
        val appliedWindowBlur = remember { intArrayOf(Int.MIN_VALUE) }
        SideEffect {
            val window = (view.context as Activity).window
            val blurRadius = if (wantWindowBlur) windowBlurPx else 0
            if (appliedWindowBlur[0] != blurRadius) {
                appliedWindowBlur[0] = blurRadius
                if (wantWindowBlur) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
                window.attributes = window.attributes.apply { this.blurBehindRadius = blurRadius }
            }
            val lightBars = when {
                showPersonalize -> !dark
                onClearWallpaper -> wallpaperDarkText
                solidDarkText != null -> solidDarkText
                else -> !dark
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = lightBars
                isAppearanceLightNavigationBars = lightBars
            }
        }
        val tileGestureGate = remember { TileGestureGate() }
        val dragBridge = remember { HomeDragBridge() }
        var dragSettling by remember { mutableStateOf(false) }
        val homeLimit = (visiblePages.size - 1).coerceAtLeast(0).toFloat()
        // Adding or removing a screen moves All Apps into the slot the drag was
        // aimed at. Keep the pager on a home screen until the drop has snapped.
        SideEffect {
            progress.updateBounds(
                0f,
                if (dragBridge.active || dragSettling) homeLimit else visiblePages.size.toFloat()
            )
            if (!dragBridge.active && !dragSettling) tileGestureGate.pagingBlocked = false
        }
        LaunchedEffect(isEditMode) {
        if (!isEditMode) tileAction = null
    }
    val pagingEnabled = rememberUpdatedState(
            introDone == true && !isEditMode && !showPersonalize && !showLook && !showPages && !pagesVisible
        )
        val pageCount = rememberUpdatedState(visiblePages.size + 1)
        var arrangedPageIds by remember { mutableStateOf(visiblePages.map { it.id }) }
        LaunchedEffect(visiblePages.map { it.id }) {
            if (dragBridge.active || dragSettling) return@LaunchedEffect
            val pagesNow = visiblePages
            if (pagesNow.isEmpty()) return@LaunchedEffect
            val idsNow = pagesNow.map { it.id }
            val previous = arrangedPageIds
            arrangedPageIds = idsNow
            val onAllApps = progress.value > pagesNow.lastIndex + 0.5f
            // Reordering keeps the slot you were on. Following the moved screen
            // would open it in its new place when you go back.
            val reordered = previous.size == idsNow.size &&
                previous.toSet() == idsNow.toSet() &&
                previous != idsNow
            if (!onAllApps && reordered) {
                val stay = progress.value.roundToInt().coerceIn(pagesNow.indices)
                returnHomeIndex = stay
                viewModel.setCurrentPage(pagesNow[stay].id)
                return@LaunchedEffect
            }
            val index = pagesNow.indexOfFirst { it.id == viewModel.currentPageId.value }
            if (!onAllApps) {
                val target = if (index >= 0) index else 0
                if (index < 0) viewModel.setCurrentPage(pagesNow.first().id)
                returnHomeIndex = target
                if (abs(progress.value - target) > 0.01f) progress.snapTo(target.toFloat())
            } else if (progress.value > pagesNow.size) {
                progress.snapTo(pagesNow.size.toFloat())
            }
        }
        LaunchedEffect(progress.value) {
            if (pageJump[0] || dragBridge.active || dragSettling) return@LaunchedEffect
            val pagesNow = visiblePages
            if (pagesNow.isEmpty()) return@LaunchedEffect
            val index = progress.value.roundToInt()
            if (abs(progress.value - index) < 0.02f && index in pagesNow.indices) {
                returnHomeIndex = index
                viewModel.setCurrentPage(pagesNow[index].id)
            }
        }
        LaunchedEffect(showPersonalize, showLook) {
            if (showPersonalize) {
                settingsVisible = true
                settingsProgress.animateTo(1f, settle)
            } else if (showLook) {
                settingsProgress.snapTo(0f)
                settingsVisible = false
            } else {
                settingsProgress.animateTo(0f, settle)
                settingsVisible = false
            }
        }
        LaunchedEffect(showLook) {
            if (showLook) lookVisible = true
            lookProgress.animateTo(if (showLook) 1f else 0f, settle)
            if (!showLook) lookVisible = false
        }
        LaunchedEffect(showPages) {
            if (showPages) {
                pagesVisible = true
                pagesProgress.animateTo(1f, settle)
            } else if (pagesVisible) {
                pagesProgress.animateTo(0f, settle)
                pagesVisible = false
            }
        }
        CompositionLocalProvider(
            LocalTileShape provides shape,
            LocalLiveTiles provides liveTiles,
            LocalIconScale provides iconScale,
            LocalMidColumns provides homeColumns,
            LocalTilePaint provides TilePaint(
                fill = tileFill,
                custom = customTileColors,
                frosted = tileFrosted,
                tint = frostTint,
                darkContent = tileDarkContent
            ),
            LocalTileGestureGate provides tileGestureGate,
            LocalHomeDrag provides dragBridge
        ) {
            var rootOrigin by remember { mutableStateOf(Offset.Zero) }
            val dragDrop = remember { DragDrop() }
            Box(
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { rootOrigin = it.positionInWindow() }
                    .followHomeDrag(dragBridge, { rootOrigin }, dragDrop)
            ) {
            suspend fun glideTo(target: Float) {
                pageJump[0] = true
                try {
                    progress.animateTo(target, settle)
                } finally {
                    pageJump[0] = false
                }
                val pagesNow = visiblePages
                val index = target.roundToInt()
                if (index in pagesNow.indices) {
                    returnHomeIndex = index
                    viewModel.setCurrentPage(pagesNow[index].id)
                }
            }
            // The system back gesture would otherwise restart the launcher on the
            // original screen. On a home screen it stays put. All apps returns to
            // the screen you left.
            BackHandler(
                enabled = introDone == true && !showPersonalize && !showLook && !showPages && !pagesVisible
            ) {
                val pagesNow = visiblePages
                if (pagesNow.isEmpty()) return@BackHandler
                if (progress.value <= pagesNow.lastIndex + 0.5f) return@BackHandler
                val target = returnHomeIndex.coerceIn(0, pagesNow.lastIndex.coerceAtLeast(0)).toFloat()
                scope.launch { glideTo(target) }
            }
            LauncherBackdrop(
                style = background,
                solid = solidArgb?.let(::Color) ?: MaterialTheme.colorScheme.background,
                image = wallpaperImage,
                blurred = wallpaperBlurred
            )
            val pagesOpened = pagesProgress.value
            val pagerOrigin = remember { mutableStateOf(Offset.Zero) }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInWindow()
                        if (pagerOrigin.value != pos) pagerOrigin.value = pos
                    }
                    .graphicsLayer {
                        val scale = 1f - 0.07f * pagesOpened
                        scaleX = scale
                        scaleY = scale
                    }
                    .then(if (dragBridge.active) Modifier else Modifier.clipToBounds())
                    .fingerPageSwipe(progress, pageCount, tileGestureGate, pagingEnabled)
            ) {
                val width = constraints.maxWidth.toFloat()
                val height = constraints.maxHeight.toFloat()
                val densityPx = LocalDensity.current.density
                val dragMetrics = remember { floatArrayOf(0f, 0f, 1f) }
                dragMetrics[0] = width
                dragMetrics[1] = height
                dragMetrics[2] = densityPx
                SideEffect {
                    if (dragBridge.active) {
                        if (!dragBridge.anchorReady) {
                            dragBridge.anchorProgress = progress.value
                            dragBridge.anchorStretch = dragBridge.stretchPx
                            dragBridge.anchorReady = true
                        }
                        dragBridge.compensationX =
                            (progress.value - dragBridge.anchorProgress) * width +
                            (dragBridge.stretchPx - dragBridge.anchorStretch)
                    }
                }
                val placeDraggedTile = { tileId: String, pageId: String, index: Int ->
                    if (dragBridge.tileId != null) {
                    dragBridge.closing = true
                    dragSettling = true
                    tileGestureGate.pagingBlocked = true
                    tileGestureGate.dragClaimed = true
                    tileGestureGate.fling?.cancel()
                    val animation = dragBridge.pageJob
                    dragBridge.pageJob = null
                    animation?.cancel()
                    val pages = viewModel.homePages.value
                    val opening = dragBridge.openingPageId
                    val sourcePageId = dragBridge.sourcePageId
                    val fingerLocal = if (dragBridge.fingerX.isNaN()) {
                        width
                    } else {
                        dragBridge.fingerX - pagerOrigin.value.x
                    }
                    val fingerKept = fingerLocal >= width * 0.4f
                    val requested = if (
                        opening != null &&
                        pages.any { it.id == opening && it.provisional } &&
                        (pageId == opening || fingerKept)
                    ) {
                        opening
                    } else {
                        pageId
                    }
                    val target = if (pages.any { it.id == requested }) {
                        requested
                    } else {
                        sourcePageId ?: pageId
                    }
                    if (pages.any { it.id == target }) {
                        viewModel.placeTile(tileId, target, if (target == pageId) index else 0)
                    }
                    viewModel.homePages.value.filter { it.provisional }.map { it.id }.forEach { pid ->
                        if (pid == target) viewModel.commitDragPage(pid) else viewModel.discardDragPage(pid)
                    }
                    viewModel.persistTiles()
                    val visibleNow = viewModel.homePages.value.filter { !it.hidden }
                    val capNow = (visibleNow.size - 1).coerceAtLeast(0).toFloat()
                    progress.updateBounds(0f, capNow)
                    scope.launch {
                        try {
                            animation?.join()
                            tileGestureGate.fling?.let { fling ->
                                fling.cancel()
                                fling.join()
                            }
                            progress.stop()
                            val visible = viewModel.homePages.value.filter { !it.hidden }
                            val landed = visible.indexOfFirst { it.id == target }
                            val dest = if (landed >= 0) {
                                returnHomeIndex = landed
                                viewModel.setCurrentPage(target)
                                landed
                            } else {
                                visible.indexOfFirst { it.id == sourcePageId }.coerceAtLeast(0)
                            }
                            val lastHome = (visible.size - 1).coerceAtLeast(0).toFloat()
                            progress.updateBounds(0f, lastHome)
                            progress.snapTo(dest.toFloat().coerceIn(0f, lastHome))
                        } finally {
                            dragSettling = false
                            tileGestureGate.pagingBlocked = false
                            tileGestureGate.dragClaimed = false
                        }
                    }
                    dragBridge.end()
                    }
                }
                SideEffect { dragDrop.drop = placeDraggedTile }
                LaunchedEffect(dragBridge.active) {
                    if (!dragBridge.active) return@LaunchedEffect
                    driveHomeDrag(
                        bridge = dragBridge,
                        pagerOrigin = { pagerOrigin.value },
                        widthPx = { dragMetrics[0] },
                        heightPx = { dragMetrics[1] },
                        density = dragMetrics[2],
                        pageIds = { composedPageIds.value },
                        progress = progress,
                        settle = settle,
                        pageCount = { viewModel.homePages.value.size },
                        maxPages = MaxHomePages,
                        tilesOn = { id ->
                            viewModel.homeTiles.value
                                .filter { it.tile.pageId == id }
                                .sortedBy { it.tile.order }
                                .map { it.tile }
                        },
                        isProvisional = { id ->
                            viewModel.homePages.value.any { it.id == id && it.provisional }
                        },
                        createPage = { viewModel.beginDragPage() },
                        discardPage = { id ->
                            if (viewModel.homePages.value.none { it.id == id && it.provisional }) return@driveHomeDrag
                            val ids = viewModel.homePages.value.filter { !it.hidden }.map { it.id }
                            val idx = ids.indexOf(id)
                            val showing = progress.value
                            dragBridge.pageJob?.cancel()
                            dragBridge.pageJob = null
                            if (dragBridge.openingPageId == id) dragBridge.openingPageId = null
                            viewModel.discardDragPage(id)
                            if (dragBridge.hoverPageId == id) {
                                val fallback = ids.getOrNull(idx - 1) ?: ids.firstOrNull()
                                dragBridge.hoverPageId = fallback
                            }
                            progress.stop()
                            if (idx >= 0 && showing > idx - 0.65f) {
                                progress.snapTo((idx - 1).coerceAtLeast(0).toFloat())
                            }
                        },
                        haptic = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    )
                }
                val openCustomize = {
                    lookFromSettings = false
                    showLook = true
                }
                val openTileYouSettings = {
                    lookFromSettings = false
                    showLook = false
                    showPersonalize = true
                }
                val openSystemSettings = {
                    showLook = false
                    context.startActivity(
                        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                val leaveHome = { search: Boolean ->
                    focusSearch = false
                    val pagesNow = visiblePages
                    val index = progress.value
                        .roundToInt()
                        .coerceIn(0, pagesNow.lastIndex.coerceAtLeast(0))
                    if (pagesNow.isNotEmpty()) {
                        returnHomeIndex = index
                        viewModel.setCurrentPage(pagesNow[index].id)
                    }
                    scope.launch {
                        glideTo(pagesNow.size.toFloat())
                        if (search) focusSearch = true
                    }
                }
                val dragStretch = dragBridge.stretchPx
                fun shownPage(): Float {
                    val raw = progress.value
                    val limit = (visiblePages.size - 1).coerceAtLeast(0).toFloat()
                    return if (dragBridge.active || dragSettling) raw.coerceIn(0f, limit) else raw
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { IntOffset((-shownPage() * width - dragStretch).roundToInt(), 0) }
                ) {
                    visiblePages.forEachIndexed { index, page ->
                        key(page.id) {
                            HomeScreen(
                                pageId = page.id,
                                homeTiles = homeTiles
                                    .filter { it.tile.pageId == page.id }
                                    .sortedBy { it.tile.order },
                                isEditMode = isEditMode,
                                onTileTap = { homeTile ->
                                    if (isEditMode) viewModel.setEditMode(false)
                                    else homeTile.shortcut?.let(viewModel::launchShortcut)
                                        ?: homeTile.app?.let(viewModel::launch)
                                },
                                onTileLongPress = { viewModel.setEditMode(true) },
                                onRemoveTile = { tileAction = it },
                                onResizeTile = viewModel::resize,
                                onPlaceTile = placeDraggedTile,
                                onDoneEditing = { viewModel.setEditMode(false) },
                                onOpenCustomize = openCustomize,
                                onOpenTileYouSettings = openTileYouSettings,
                                onOpenSystemSettings = openSystemSettings,
                                onClearWallpaper = onClearWallpaper,
                                wallpaperDarkText = wallpaperDarkText,
                                solidDarkText = solidDarkText,
                                midColumns = homeColumns,
                                onTuneBounds = if (index == 0) {
                                    { guideAnchors = guideAnchors.copy(tune = it) }
                                } else {
                                    {}
                                },
                                onSettingsBounds = if (index == 0) {
                                    { guideAnchors = guideAnchors.copy(settings = it) }
                                } else {
                                    {}
                                },
                                onTileBounds = if (index == 0) {
                                    { guideAnchors = guideAnchors.copy(tile = it) }
                                } else {
                                    {}
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .offset { IntOffset((index * width).roundToInt(), 0) }
                            )
                        }
                    }
                }
                if (dragStretch > 1f) {
                    NewPageEdge(
                        widthPx = dragStretch,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(bottom = 148.dp)
                    )
                }

                AppDrawer(
                    apps = allApps,
                    recent = recentApps,
                    pinnedPackages = homeTiles
                        .filter { it.tile.shortcutId == null }
                        .map { it.tile.packageName }
                        .toSet(),
                    pinnedActionIds = homeTiles.mapNotNull { home ->
                        home.tile.shortcutId?.let { home.tile.id }
                    }.toSet(),
                    shortcuts = shortcuts,
                    focusSearch = focusSearch,
                    onLaunch = viewModel::launch,
                    onPin = { viewModel.pin(it.packageName) },
                    onUnpin = { pkg ->
                        homeTiles.firstOrNull { it.tile.packageName == pkg && it.tile.shortcutId == null }
                            ?.let { viewModel.unpin(it.tile) }
                    },
                    onPinShortcut = viewModel::pinShortcut,
                    onUnpinShortcut = viewModel::unpinShortcut,
                    onLaunchShortcut = viewModel::launchShortcut,
                    onAppInfo = viewModel::openAppInfo,
                    onUninstall = viewModel::uninstall,
                    canUninstall = viewModel::canUninstall,
                    onClearWallpaper = onClearWallpaper,
                    wallpaperDarkText = wallpaperDarkText,
                    solidDarkText = solidDarkText,
                    onBack = {
                        focusSearch = false
                        val pagesNow = visiblePages
                        val target = returnHomeIndex.coerceIn(0, pagesNow.lastIndex.coerceAtLeast(0)).toFloat()
                        scope.launch {
                            glideTo(target)
                            pagesNow.getOrNull(target.roundToInt())?.let { viewModel.setCurrentPage(it.id) }
                        }
                    },
                    onSubmitSearch = viewModel::submitSearch,
                    onOpenTileYouSettings = openTileYouSettings,
                    onOpenSystemSettings = openSystemSettings,
                    modifier = Modifier
                        .fillMaxSize()
                        .offset {
                            IntOffset(
                                ((visiblePages.size - shownPage()) * width + dragStretch).roundToInt(),
                                0
                            )
                        }
                )

                val lastHome = (visiblePages.size - 1).coerceAtLeast(0).toFloat()
                val chromeShift = ((shownPage() - lastHome).coerceAtLeast(0f) * width).roundToInt()
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .offset { IntOffset(-chromeShift, 0) }
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PageDots(
                        count = visiblePages.size,
                        selected = progress.value
                            .roundToInt()
                            .coerceIn(0, (visiblePages.size - 1).coerceAtLeast(0)),
                        onSelect = { index -> scope.launch { glideTo(index.toFloat()) } },
                        onHold = {
                            if (introDone != true) return@PageDots
                            viewModel.setEditMode(false)
                            showPages = true
                        },
                        onClearWallpaper = onClearWallpaper,
                        darkText = solidDarkText ?: wallpaperDarkText,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Dock(
                        onOpenSearch = { leaveHome(true) },
                        onOpenAllApps = { leaveHome(false) }
                    )
                }

                if (settingsVisible) {
                    PersonalizeSheet(
                        shape = shape,
                        background = background,
                        accessTick = accessTick,
                        onOpenLook = {
                            lookFromSettings = true
                            showPersonalize = false
                            showLook = true
                        },
                        onTogglePermission = { permission, enable ->
                            if (!enable) {
                                LiveCenter.setRuntimeEnabled(context, permission, false)
                                accessTick++
                            } else {
                                LiveCenter.setRuntimeEnabled(context, permission, true)
                                val grantedNow = ContextCompat.checkSelfPermission(
                                    context,
                                    permission
                                ) == PackageManager.PERMISSION_GRANTED
                                if (grantedNow) {
                                    LiveCenter.refresh(context)
                                    accessTick++
                                } else {
                                    pendingPermission = permission
                                    askPermission.launch(permission)
                                }
                            }
                        },
                        onChoosePhoto = {
                            tilePhotoPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                        },
                        onUseLatestPhoto = {
                            LiveCenter.clearChosenPhoto(context)
                            accessTick++
                        },
                        onToggleNotifications = { enable ->
                            LiveCenter.setNotificationsEnabled(context, enable)
                            if (enable && !LiveCenter.listenerEnabled(context)) {
                                context.startActivity(LiveCenter.notificationSettingsIntent(context))
                            }
                            accessTick++
                        },
                        onManageNotifications = {
                            context.startActivity(LiveCenter.notificationSettingsIntent(context))
                        },
                        onReplayTutorial = {
                            lookFromSettings = false
                            showLook = false
                            showPersonalize = false
                            focusSearch = false
                            introAccessDone = false
                            introEpoch++
                            scope.launch { progress.snapTo(0f) }
                            viewModel.replayIntro()
                        },
                        onOpenScreens = {
                            viewModel.setEditMode(false)
                            showPages = true
                        },
                        autoPinNewApps = autoPinNewApps,
                        onAutoPinNewApps = viewModel::setAutoPinNewApps,
                        onDismiss = { showPersonalize = false },
                        modifier = Modifier
                            .fillMaxSize()
                            .offset { IntOffset(((1f - settingsProgress.value) * width).roundToInt(), 0) }
                    )
                }
                if (lookVisible) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    val returnToSettings = lookFromSettings
                                    lookFromSettings = false
                                    showLook = false
                                    if (returnToSettings) showPersonalize = true
                                }
                            )
                    )
                    LookPanel(
                        shape = shape,
                        darkMode = darkMode,
                        liveTiles = liveTiles,
                        background = background,
                        theme = theme,
                        tileFill = tileFill,
                        tileFrosted = tileFrosted,
                        frostTint = frostTint,
                        customTileColors = customTileColors,
                        iconScale = iconScale,
                        homeColumns = homeColumns,
                        onShape = viewModel::setShape,
                        onDarkMode = viewModel::setDarkMode,
                        onLiveTiles = viewModel::setLiveTiles,
                        onBackgroundKind = viewModel::setBackgroundKind,
                        onWallpaperBlur = viewModel::setWallpaperBlur,
                        onSolidColor = viewModel::setSolidColor,
                        onTileFrosted = viewModel::setTileFrosted,
                        onFrostTint = viewModel::setFrostTint,
                        onBeginCustom = viewModel::beginCustomTiles,
                        onCustomTileColor = viewModel::setCustomTileColor,
                        onSingleColor = viewModel::useSingleTileColor,
                        onTheme = viewModel::setTheme,
                        onIconScale = viewModel::setIconScale,
                        onHomeColumns = viewModel::setHomeColumns,
                        onChangeWallpaper = {
                            wallpaperPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                        },
                        onDismiss = {
                            val returnToSettings = lookFromSettings
                            lookFromSettings = false
                            showLook = false
                            if (returnToSettings) showPersonalize = true
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.5f)
                            .graphicsLayer {
                                translationY = (1f - lookProgress.value) * size.height
                            }
                    )
                }
            }
            val draggedTile = dragBridge.homeTile
            val dragTop = dragBridge.visualTopLeft
            if (dragBridge.active && dragBridge.placed && draggedTile != null) {
                val overlayDensity = LocalDensity.current
                DraggedTileOverlay(
                    homeTile = draggedTile,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (dragTop.x - rootOrigin.x).roundToInt(),
                                (dragTop.y - rootOrigin.y).roundToInt()
                            )
                        }
                        .size(
                            with(overlayDensity) { dragBridge.tileWidth.toDp() },
                            with(overlayDensity) { dragBridge.tileHeight.toDp() }
                        )
                        .zIndex(8f)
                )
            }
            if (pagesVisible) {
                PageOverview(
                    pages = homePages.filter { !it.provisional }.ifEmpty { listOf(HomePage(DefaultPageId)) },
                    tilesFor = { page ->
                        homeTiles
                            .filter { it.tile.pageId == page.id }
                            .sortedBy { it.tile.order }
                    },
                    currentPageId = currentPageId,
                    midColumns = homeColumns,
                    onAdd = viewModel::addPage,
                    onReorder = viewModel::reorderPages,
                    onDelete = viewModel::deletePage,
                    onToggleHidden = { id ->
                        val hidden = homePages.find { it.id == id }?.hidden == true
                        viewModel.setPageHidden(id, !hidden)
                    },
                    onOpen = { id ->
                        val hidden = homePages.find { it.id == id }?.hidden == true
                        if (hidden) viewModel.setPageHidden(id, false)
                        viewModel.setCurrentPage(id)
                        showPages = false
                        scope.launch {
                            val index = viewModel.homePages.value
                                .filter { !it.hidden }
                                .indexOfFirst { it.id == id }
                                .coerceAtLeast(0)
                            glideTo(index.toFloat())
                            returnHomeIndex = index
                        }
                    },
                    onDismiss = { showPages = false },
                    appear = pagesProgress.value,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (introDone == false) {
                val packages = homeTiles.map { it.tile.packageName }
                val needsAccess = LiveCenter.missingPermissions(context, packages).isNotEmpty() ||
                    (LiveCenter.wantsListener(packages) && !LiveCenter.listenerEnabled(context))
                key(introEpoch) {
                WelcomeGuide(
                    anchors = guideAnchors,
                    needsAccess = needsAccess,
                    accessDone = introAccessDone,
                    isHome = isHome,
                    onAllow = {
                        val needed = LiveCenter.missingPermissions(context, packages)
                        if (needed.isNotEmpty()) {
                            introAllowing = true
                            livePermissions.launch(needed.toTypedArray())
                        } else {
                            if (LiveCenter.wantsListener(packages) && !LiveCenter.listenerEnabled(context)) {
                                context.startActivity(LiveCenter.notificationSettingsIntent(context))
                            }
                            introAccessDone = true
                        }
                    },
                    onFinish = {
                        context.getSharedPreferences("tileyou_live", Context.MODE_PRIVATE)
                            .edit()
                            .putBoolean("runtime_asked", true)
                            .putBoolean("listener_asked", true)
                            .apply()
                        viewModel.finishIntro()
                    },
                    onSetHome = {
                        scope.launch {
                            context.getSharedPreferences("tileyou_live", Context.MODE_PRIVATE)
                                .edit()
                                .putBoolean("runtime_asked", true)
                                .putBoolean("listener_asked", true)
                                .commit()
                            viewModel.finishIntroNow()
                            val roleManager = context.getSystemService(RoleManager::class.java)
                            if (roleManager != null &&
                                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                            ) {
                                homeLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                            } else {
                                context.startActivity(
                                    Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    }
                )
                }
            }
            tileAction?.let { tile ->
                TileActionDialog(
                    showUninstall = viewModel.canUninstall(tile.packageName),
                    onRemove = {
                        tileAction = null
                        viewModel.unpin(tile)
                    },
                    onUninstall = {
                        tileAction = null
                        viewModel.uninstall(tile.packageName)
                    },
                    onDismiss = { tileAction = null },
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(12f)
                )
            }
            uninstallNotice?.let { notice ->
                UninstallNoticeDialog(
                    notice = notice,
                    onDismiss = viewModel::dismissUninstallNotice,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(13f)
                )
            }
        }
    }
    }
}

private fun maybeAskNotificationAccess(context: Context, packages: List<String>) {
    if (!LiveCenter.wantsListener(packages) || LiveCenter.listenerEnabled(context)) return
    val prefs = context.getSharedPreferences("tileyou_live", Context.MODE_PRIVATE)
    if (prefs.getBoolean("listener_asked", false)) return
    prefs.edit().putBoolean("listener_asked", true).apply()
    val component = ComponentName(context, TileListenerService::class.java).flattenToString()
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
