package com.tileyou.launcher.ui

import android.app.Activity
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tileyou.launcher.live.LiveCenter
import com.tileyou.launcher.live.TileListenerService
import com.tileyou.launcher.ui.drawer.AppDrawer
import com.tileyou.launcher.ui.edit.LookPanel
import com.tileyou.launcher.ui.edit.PersonalizeSheet
import com.tileyou.launcher.ui.home.HomeScreen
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
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun LauncherApp(viewModel: LauncherViewModel = viewModel()) {
    val homeTiles by viewModel.homeTiles.collectAsStateWithLifecycle()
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
    val progress = remember { Animatable(0f) }
    val settingsProgress = remember { Animatable(0f) }
    val lookProgress = remember { Animatable(0f) }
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
            if (event == Lifecycle.Event.ON_RESUME) {
                accessTick++
                LiveCenter.refresh(context)
                viewModel.refreshShortcuts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val homeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        accessTick++
    }
    val isHome = remember(accessTick) {
        context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true
    }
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
        val pagingEnabled = rememberUpdatedState(
            introDone == true && !isEditMode && !showPersonalize && !showLook
        )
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
            LocalTileGestureGate provides tileGestureGate
        ) {
            Box(Modifier.fillMaxSize()) {
            LauncherBackdrop(
                style = background,
                solid = solidArgb?.let(::Color) ?: MaterialTheme.colorScheme.background,
                image = wallpaperImage,
                blurred = wallpaperBlurred
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .fingerPageSwipe(progress, tileGestureGate, pagingEnabled)
            ) {
                val width = constraints.maxWidth.toFloat()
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
                HomeScreen(
                    homeTiles = homeTiles,
                    isEditMode = isEditMode,
                    onTileTap = { homeTile ->
                        if (isEditMode) viewModel.setEditMode(false)
                        else homeTile.shortcut?.let(viewModel::launchShortcut)
                            ?: homeTile.app?.let(viewModel::launch)
                    },
                    onTileLongPress = { viewModel.setEditMode(true) },
                    onRemoveTile = viewModel::unpin,
                    onResizeTile = viewModel::resize,
                    onMoveTile = viewModel::moveTile,
                    onDragFinished = viewModel::persistTiles,
                    onDoneEditing = { viewModel.setEditMode(false) },
                    onOpenCustomize = openCustomize,
                    onOpenTileYouSettings = openTileYouSettings,
                    onOpenSystemSettings = openSystemSettings,
                    onOpenSearch = {
                        focusSearch = false
                        scope.launch {
                            progress.animateTo(1f, settle)
                            focusSearch = true
                        }
                    },
                    onClearWallpaper = onClearWallpaper,
                    wallpaperDarkText = wallpaperDarkText,
                    solidDarkText = solidDarkText,
                    midColumns = homeColumns,
                    onOpenAllApps = {
                        focusSearch = false
                        scope.launch { progress.animateTo(1f, settle) }
                    },
                    onTuneBounds = { guideAnchors = guideAnchors.copy(tune = it) },
                    onSettingsBounds = { guideAnchors = guideAnchors.copy(settings = it) },
                    onTileBounds = { guideAnchors = guideAnchors.copy(tile = it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { IntOffset(-(progress.value * width).roundToInt(), 0) }
                )

                AppDrawer(
                    apps = viewModel.allApps,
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
                    onClearWallpaper = onClearWallpaper,
                    wallpaperDarkText = wallpaperDarkText,
                    solidDarkText = solidDarkText,
                    onBack = {
                        focusSearch = false
                        scope.launch { progress.animateTo(0f, settle) }
                    },
                    onOpenTileYouSettings = openTileYouSettings,
                    onOpenSystemSettings = openSystemSettings,
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { IntOffset(((1f - progress.value) * width).roundToInt(), 0) }
                )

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
