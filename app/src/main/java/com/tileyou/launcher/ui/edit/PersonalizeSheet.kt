package com.tileyou.launcher.ui.edit

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tileyou.launcher.BuildConfig
import com.tileyou.launcher.data.RecentApps
import com.tileyou.launcher.R
import com.tileyou.launcher.util.isDefaultHome
import com.tileyou.launcher.live.LiveCenter
import com.tileyou.launcher.model.TileShape
import com.tileyou.launcher.ui.theme.BackgroundKind
import com.tileyou.launcher.ui.theme.BackgroundStyle
import com.tileyou.launcher.ui.theme.DarkMode
import com.tileyou.launcher.ui.theme.TileFill
import com.tileyou.launcher.ui.theme.IconScaleDefault
import com.tileyou.launcher.ui.theme.IconScaleMax
import com.tileyou.launcher.ui.theme.IconScaleMin
import com.tileyou.launcher.ui.theme.TileTheme
import com.tileyou.launcher.ui.theme.tileColorScheme
import kotlin.math.abs

@Composable
fun PersonalizeSheet(
    shape: TileShape,
    background: BackgroundStyle,
    accessTick: Int,
    onOpenLook: () -> Unit,
    onTogglePermission: (String, Boolean) -> Unit,
    onChoosePhoto: () -> Unit,
    onUseLatestPhoto: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onManageNotifications: () -> Unit,
    onReplayTutorial: () -> Unit,
    onOpenScreens: () -> Unit,
    autoPinNewApps: Boolean,
    onAutoPinNewApps: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    var homeTick by remember { mutableIntStateOf(0) }
    val homeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        homeTick++
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) homeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val isHome = remember(homeTick) { context.isDefaultHome() }
    BackHandler(onBack = onDismiss)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = scheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.personalize),
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraLight,
                letterSpacing = (-1.2).sp,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
        ) {
            SectionLabel(stringResource(R.string.appearance), major = true)
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(scheme.surfaceContainerLow)
            ) {
                AppearanceRow(
                    summary = shape.name.lowercase() + " · " + stringResource(
                        if (background.kind == BackgroundKind.WALLPAPER) {
                            R.string.background_wallpaper
                        } else {
                            R.string.background_solid
                        }
                    ),
                    onClick = onOpenLook
                )
            }

            Spacer(Modifier.height(32.dp))
            SectionLabel(stringResource(R.string.section_access), major = true)
            Spacer(Modifier.height(8.dp))
            AccessCard(
                tick = accessTick,
                onTogglePermission = onTogglePermission,
                onChoosePhoto = onChoosePhoto,
                onUseLatestPhoto = onUseLatestPhoto,
                onToggleNotifications = onToggleNotifications,
                onManageNotifications = onManageNotifications
            )


            Spacer(Modifier.height(32.dp))
            SectionLabel(stringResource(R.string.section_home), major = true)
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(scheme.surfaceContainerLow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(onClick = onOpenScreens)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.screens),
                        fontSize = 16.sp,
                        color = scheme.onSurface
                    )
                }
                AccessDivider()
                SettingRow(
                    title = stringResource(R.string.auto_pin_new),
                    checked = autoPinNewApps,
                    onChecked = onAutoPinNewApps
                )
                AccessDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable {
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
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(if (isHome) R.string.home_set else R.string.set_home),
                        fontSize = 16.sp,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (isHome) {
                        Text(
                            text = stringResource(R.string.home_on),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.primary
                        )
                    }
                }
                AccessDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(onClick = onReplayTutorial)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.show_tutorial),
                        fontSize = 16.sp,
                        color = scheme.onSurface
                    )
                }
            }
            AboutFooter()
        }
    }
}


@Composable
fun LookPanel(
    shape: TileShape,
    darkMode: DarkMode,
    liveTiles: Boolean,
    background: BackgroundStyle,
    theme: TileTheme,
    tileFill: TileFill,
    tileFrosted: Boolean,
    frostTint: Boolean,
    customTileColors: List<Color>,
    iconScale: Float,
    homeColumns: Int,
    onShape: (TileShape) -> Unit,
    onDarkMode: (DarkMode) -> Unit,
    onLiveTiles: (Boolean) -> Unit,
    onBackgroundKind: (BackgroundKind) -> Unit,
    onWallpaperBlur: (Boolean) -> Unit,
    onSolidColor: (Boolean, Int?) -> Unit,
    onTileFrosted: (Boolean) -> Unit,
    onFrostTint: (Boolean) -> Unit,
    onBeginCustom: (List<Color>) -> Unit,
    onCustomTileColor: (Int, Color) -> Unit,
    onSingleColor: (Color) -> Unit,
    onTheme: (TileTheme) -> Unit,
    onIconScale: (Float) -> Unit,
    onHomeColumns: (Int) -> Unit,
    onChangeWallpaper: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var previewing by remember { mutableStateOf(false) }
    val previewAlpha by animateFloatAsState(
        targetValue = if (previewing) 0f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "lookPreview"
    )
    BackHandler(onBack = onDismiss)
    Column(
        modifier
            .graphicsLayer { alpha = previewAlpha }
            .shadow(24.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(scheme.background)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(scheme.onSurface.copy(alpha = 0.22f))
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = scheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.appearance),
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.preview),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.primary,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            previewing = true
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    change.consume()
                                    if (!change.pressed) break
                                }
                            } finally {
                                previewing = false
                            }
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            LookControls(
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
                onShape = onShape,
                onDarkMode = onDarkMode,
                onLiveTiles = onLiveTiles,
                onBackgroundKind = onBackgroundKind,
                onWallpaperBlur = onWallpaperBlur,
                onSolidColor = onSolidColor,
                onTileFrosted = onTileFrosted,
                onFrostTint = onFrostTint,
                onBeginCustom = onBeginCustom,
                onCustomTileColor = onCustomTileColor,
                onSingleColor = onSingleColor,
                onTheme = onTheme,
                onIconScale = onIconScale,
                onHomeColumns = onHomeColumns,
                onChangeWallpaper = onChangeWallpaper
            )
        }
    }
}

@Composable
private fun LookControls(
    shape: TileShape,
    darkMode: DarkMode,
    liveTiles: Boolean,
    background: BackgroundStyle,
    theme: TileTheme,
    tileFill: TileFill,
    tileFrosted: Boolean,
    frostTint: Boolean,
    customTileColors: List<Color>,
    iconScale: Float,
    homeColumns: Int,
    onShape: (TileShape) -> Unit,
    onDarkMode: (DarkMode) -> Unit,
    onLiveTiles: (Boolean) -> Unit,
    onBackgroundKind: (BackgroundKind) -> Unit,
    onWallpaperBlur: (Boolean) -> Unit,
    onSolidColor: (Boolean, Int?) -> Unit,
    onTileFrosted: (Boolean) -> Unit,
    onFrostTint: (Boolean) -> Unit,
    onBeginCustom: (List<Color>) -> Unit,
    onCustomTileColor: (Int, Color) -> Unit,
    onSingleColor: (Color) -> Unit,
    onTheme: (TileTheme) -> Unit,
    onIconScale: (Float) -> Unit,
    onHomeColumns: (Int) -> Unit,
    onChangeWallpaper: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val dark = darkMode == DarkMode.DARK ||
        (darkMode == DarkMode.SYSTEM && androidx.compose.foundation.isSystemInDarkTheme())
            SectionLabel(stringResource(R.string.section_tiles), major = true)
            Spacer(Modifier.height(14.dp))
            SectionLabel(stringResource(R.string.tile_color))
            Spacer(Modifier.height(8.dp))
            Group {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TileTheme.entries.forEach { option ->
                        val preview = tileColorScheme(context, option, dark)
                        ThemeSwatch(
                            colors = listOf(
                                preview.primaryContainer,
                                preview.secondaryContainer,
                                preview.tertiaryContainer,
                                preview.surfaceContainerHigh
                            ),
                            label = option.label,
                            selected = tileFill == TileFill.THEME && option == theme,
                            onClick = { onTheme(option) }
                        )
                    }
                    ThemeSwatch(
                        colors = customTileColors,
                        label = stringResource(R.string.tile_custom),
                        selected = tileFill == TileFill.CUSTOM,
                        onClick = {
                            val preview = tileColorScheme(context, theme, dark)
                            onBeginCustom(
                                listOf(
                                    preview.primaryContainer,
                                    preview.secondaryContainer,
                                    preview.tertiaryContainer,
                                    preview.surfaceContainerHigh
                                )
                            )
                        }
                    )
                    val one = if (tileFill == TileFill.SINGLE) {
                        customTileColors.firstOrNull() ?: tileColorScheme(context, theme, dark).primaryContainer
                    } else {
                        tileColorScheme(context, theme, dark).primaryContainer
                    }
                    ThemeSwatch(
                        colors = List(4) { one },
                        label = stringResource(R.string.tile_single),
                        selected = tileFill == TileFill.SINGLE,
                        onClick = { onSingleColor(one) }
                    )
                }
            }
            if (tileFill == TileFill.SINGLE) {
                Spacer(Modifier.height(12.dp))
                Group {
                    SingleColorEditor(
                        color = customTileColors.firstOrNull() ?: oneColor(context, theme, dark),
                        onChange = onSingleColor
                    )
                }
            }
            if (tileFill == TileFill.CUSTOM) {
                Spacer(Modifier.height(12.dp))
                Group {
                    CustomColorEditor(colors = customTileColors, onChange = onCustomTileColor)
                }
            }
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(scheme.surfaceContainerLow)
            ) {
                SettingRow(
                    title = stringResource(R.string.tile_frosted),
                    checked = tileFrosted,
                    onChecked = onTileFrosted
                )
                if (tileFrosted) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = scheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    SettingRow(
                        title = stringResource(R.string.tile_tint),
                        checked = frostTint,
                        onChecked = onFrostTint
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = scheme.outlineVariant.copy(alpha = 0.45f)
                )
                SettingRow(
                    title = stringResource(R.string.live_tiles),
                    checked = liveTiles,
                    onChecked = onLiveTiles
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel(stringResource(R.string.tile_shape))
            Spacer(Modifier.height(8.dp))
            Segmented(
                options = TileShape.entries.map { it.name.lowercase() to it },
                selected = shape,
                onSelect = onShape
            )

            Spacer(Modifier.height(20.dp))
            SectionLabel(stringResource(R.string.columns))
            Spacer(Modifier.height(8.dp))
            Segmented(
                options = listOf(2, 3, 4).map { it.toString() to it },
                selected = homeColumns.coerceIn(2, 4),
                onSelect = onHomeColumns
            )

            Spacer(Modifier.height(20.dp))
            SectionLabel(stringResource(R.string.icon_size))
            Spacer(Modifier.height(8.dp))
            Group {
                val atMedium = abs(iconScale - IconScaleDefault) < 0.001f
                val hapticView = LocalView.current
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.size_small),
                        fontSize = 13.sp,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.size_medium),
                        fontSize = 13.sp,
                        fontWeight = if (atMedium) FontWeight.Medium else FontWeight.Normal,
                        color = if (atMedium) scheme.onSurface else scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.size_large),
                        fontSize = 13.sp,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
                val latchedMedium = remember {
                    booleanArrayOf(abs(iconScale - IconScaleDefault) < 0.001f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 2.dp, height = 8.dp)
                            .background(
                                if (atMedium) scheme.primary else scheme.onSurface.copy(alpha = 0.45f),
                                RoundedCornerShape(1.dp)
                            )
                    )
                }
                Slider(
                    value = iconScale.coerceIn(IconScaleMin, IconScaleMax),
                    onValueChange = { raw ->
                        val next = stickToMedium(raw)
                        val nowMedium = next == IconScaleDefault
                        if (nowMedium && !latchedMedium[0]) {
                            hapticView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        latchedMedium[0] = nowMedium
                        onIconScale(next)
                    },
                    valueRange = IconScaleMin..IconScaleMax,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(32.dp))
            SectionLabel(stringResource(R.string.background), major = true)
            Spacer(Modifier.height(8.dp))
            Segmented(
                options = listOf(
                    stringResource(R.string.background_solid) to BackgroundKind.SOLID,
                    stringResource(R.string.background_wallpaper) to BackgroundKind.WALLPAPER
                ),
                selected = background.kind,
                onSelect = onBackgroundKind
            )
            Spacer(Modifier.height(8.dp))
            if (background.kind == BackgroundKind.SOLID) {
                Group {
                    SolidColorPicker(
                        lightDefault = tileColorScheme(context, theme, dark = false).background,
                        darkDefault = tileColorScheme(context, theme, dark = true).background,
                        lightCustom = background.solidLight,
                        darkCustom = background.solidDark,
                        onSelect = onSolidColor
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(scheme.surfaceContainerLow)
                ) {
                    SettingRow(
                        title = stringResource(R.string.background_blur),
                        checked = background.blur,
                        onChecked = onWallpaperBlur
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = scheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable(onClick = onChangeWallpaper)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.change_wallpaper),
                                fontSize = 16.sp,
                                color = scheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.wallpaper_both),
                                fontSize = 13.sp,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

    Spacer(Modifier.height(20.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.surfaceContainerLow)
    ) {
        SettingRow(
            title = stringResource(R.string.dark_theme),
            checked = darkMode == DarkMode.DARK,
            onChecked = { onDarkMode(if (it) DarkMode.DARK else DarkMode.SYSTEM) }
        )
    }
}

@Composable
private fun AppearanceRow(summary: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.appearance),
                fontSize = 16.sp,
                color = scheme.onSurface
            )
            Text(
                text = summary,
                fontSize = 13.sp,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Text(
            text = stringResource(R.string.preview),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = scheme.primary
        )
    }
}

@Composable
private fun AccessCard(
    tick: Int,
    onTogglePermission: (String, Boolean) -> Unit,
    onChoosePhoto: () -> Unit,
    onUseLatestPhoto: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onManageNotifications: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val calls = remember(tick) { LiveCenter.uses(context, Manifest.permission.READ_CALL_LOG) }
    val messages = remember(tick) { LiveCenter.uses(context, Manifest.permission.READ_SMS) }
    val calendar = remember(tick) { LiveCenter.uses(context, Manifest.permission.READ_CALENDAR) }
    val photos = remember(tick) { LiveCenter.uses(context, LiveCenter.photosPermission()) }
    val chosen = remember(tick) { LiveCenter.hasChosenPhoto(context) }
    val notifications = remember(tick) { LiveCenter.usesNotifications(context) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.surfaceContainerLow)
    ) {
        if (!BuildConfig.PLAY_STORE) {
            AccessRow(
                title = stringResource(R.string.perm_calls),
                checked = calls,
                onChecked = { onTogglePermission(Manifest.permission.READ_CALL_LOG, it) }
            )
            AccessDivider()
            AccessRow(
                title = stringResource(R.string.perm_messages),
                checked = messages,
                onChecked = { onTogglePermission(Manifest.permission.READ_SMS, it) }
            )
            AccessDivider()
        }
        AccessRow(
            title = stringResource(R.string.perm_calendar),
            checked = calendar,
            onChecked = { onTogglePermission(Manifest.permission.READ_CALENDAR, it) }
        )
        AccessDivider()
        if (BuildConfig.PLAY_STORE) {
            AccessRow(
                title = stringResource(R.string.perm_photos),
                detail = stringResource(if (chosen) R.string.perm_chosen else R.string.perm_off),
                checked = chosen,
                onChecked = { enable -> if (enable) onChoosePhoto() else onUseLatestPhoto() },
                primary = stringResource(if (chosen) R.string.perm_change else R.string.perm_choose),
                onPrimary = onChoosePhoto
            )
        } else {
            AccessRow(
                title = stringResource(R.string.perm_photos),
                detail = when {
                    chosen -> stringResource(R.string.perm_chosen)
                    photos -> stringResource(R.string.perm_latest)
                    else -> stringResource(R.string.perm_off)
                },
                checked = photos,
                onChecked = { onTogglePermission(LiveCenter.photosPermission(), it) },
                primary = stringResource(if (chosen) R.string.perm_change else R.string.perm_choose),
                onPrimary = onChoosePhoto,
                secondary = if (chosen) stringResource(R.string.perm_latest) else null,
                onSecondary = onUseLatestPhoto
            )
        }
        AccessDivider()
        AccessRow(
            title = stringResource(R.string.perm_notifications),
            detail = if (BuildConfig.PLAY_STORE) stringResource(R.string.perm_notifications_note) else null,
            checked = notifications,
            onChecked = onToggleNotifications,
            primary = stringResource(R.string.perm_manage),
            onPrimary = onManageNotifications
        )
        if (!BuildConfig.PLAY_STORE) {
            AccessDivider()
            val usage = remember(tick) { RecentApps.hasUsageAccess(context) }
            AccessRow(
                title = stringResource(R.string.perm_recent),
                detail = stringResource(R.string.perm_recent_note),
                checked = usage,
                onChecked = {
                    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }.onFailure {
                        context.startActivity(
                            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun AccessDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
}

@Composable
private fun AccessRow(
    title: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    detail: String? = null,
    primary: String? = null,
    onPrimary: (() -> Unit)? = null,
    secondary: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 16.sp, color = scheme.onSurface)
            if (detail != null) {
                Text(
                    text = detail,
                    fontSize = 13.sp,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (secondary != null && onSecondary != null) {
            Text(
                text = secondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.primary,
                modifier = Modifier
                    .clickable(onClick = onSecondary)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
        if (primary != null && onPrimary != null) {
            Text(
                text = primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.primary,
                modifier = Modifier
                    .clickable(onClick = onPrimary)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

/** Pull the thumb onto the medium mark when the finger is close to it. */
private fun stickToMedium(value: Float): Float {
    val reach = (IconScaleMax - IconScaleMin) * 0.06f
    return if (abs(value - IconScaleDefault) <= reach) IconScaleDefault else value
}

@Composable
private fun SectionLabel(text: String, major: Boolean = false) {
    Text(
        text = text,
        fontSize = if (major) 15.sp else 13.sp,
        fontWeight = FontWeight.Medium,
        color = if (major) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun AboutFooter() {
    val context = LocalContext.current
    val info = remember {
        val manager = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            manager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            manager.getPackageInfo(context.packageName, 0)
        }
    }
    val debug = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.app_name),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface
        )
        Text(
            text = info.versionName ?: "",
            fontSize = 13.sp,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
        Text(
            text = stringResource(
                R.string.about_ops,
                if (debug) "debug" else "release",
                info.longVersionCode.toInt()
            ),
            fontSize = 12.sp,
            color = scheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        content = content
    )
}

@Composable
private fun <T> Segmented(options: List<Pair<String, T>>, selected: T, onSelect: (T) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(scheme.surfaceContainerLow)
            .padding(4.dp)
    ) {
        options.forEach { (label, value) ->
            val on = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (on) scheme.secondaryContainer else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (on) scheme.onSecondaryContainer else scheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp),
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

@Composable
private fun ThemeSwatch(colors: List<Color>, label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .then(
                    if (selected) Modifier.border(2.dp, scheme.onSurface, RoundedCornerShape(16.dp))
                    else Modifier
                )
                .padding(if (selected) 4.dp else 0.dp)
                .clip(RoundedCornerShape(if (selected) 12.dp else 16.dp))
        ) {
            ColorGrid(colors)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ColorGrid(colors: List<Color>) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        colors.take(4).chunked(2).forEach { row ->
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                row.forEach { color ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(color)
                    )
                }
            }
        }
    }
}

private fun oneColor(context: android.content.Context, theme: TileTheme, dark: Boolean): Color =
    tileColorScheme(context, theme, dark).primaryContainer

@Composable
private fun SingleColorEditor(color: Color, onChange: (Color) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color)
                .border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                .align(Alignment.CenterHorizontally)
        )
        ColorWheel(color = color, onChange = onChange)
    }
}

@Composable
private fun CustomColorEditor(colors: List<Color>, onChange: (Int, Color) -> Unit) {
    var editing by remember { mutableIntStateOf(0) }
    val safe = editing.coerceIn(0, 3)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            colors.take(4).forEachIndexed { index, color ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (index == safe) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            else Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                        )
                        .clickable { editing = index }
                )
            }
        }
        ColorWheel(color = colors.getOrElse(safe) { Color.White }) { onChange(safe, it) }
    }
}

private data class SolidChoice(val labelRes: Int, val argb: Int)

/** Quiet light backgrounds. Same hues as the app's seed palettes, light enough for dark text. */
private val LightSolidChoices = listOf(
    SolidChoice(R.string.solid_white, 0xFFFFFFFF.toInt()),
    SolidChoice(R.string.solid_sage, 0xFFC5D9BC.toInt()),
    SolidChoice(R.string.solid_ocean, 0xFFC5D4EA.toInt()),
    SolidChoice(R.string.solid_rose, 0xFFF0D0D2.toInt()),
    SolidChoice(R.string.solid_amber, 0xFFF0DDB4.toInt())
)

/** The same hues, deepened so light text stays readable. */
private val DarkSolidChoices = listOf(
    SolidChoice(R.string.solid_black, 0xFF141414.toInt()),
    SolidChoice(R.string.solid_sage, 0xFF3A5644.toInt()),
    SolidChoice(R.string.solid_ocean, 0xFF3A4E68.toInt()),
    SolidChoice(R.string.solid_rose, 0xFF6A4550.toInt()),
    SolidChoice(R.string.solid_amber, 0xFF65523A.toInt())
)

private fun List<SolidChoice>.matches(stored: Int?) = any { it.argb == stored }

@Composable
private fun SolidColorPicker(
    lightDefault: Color,
    darkDefault: Color,
    lightCustom: Int?,
    darkCustom: Int?,
    onSelect: (Boolean, Int?) -> Unit
) {
    var wheelDark by remember {
        mutableStateOf(
            when {
                lightCustom != null && !LightSolidChoices.matches(lightCustom) -> false
                darkCustom != null && !DarkSolidChoices.matches(darkCustom) -> true
                else -> null
            }
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SolidModeRow(
            title = stringResource(R.string.color_light),
            defaultColor = lightDefault,
            choices = LightSolidChoices,
            stored = lightCustom,
            wheelOpen = wheelDark == false,
            onDefault = {
                wheelDark = null
                onSelect(false, null)
            },
            onChoice = { argb ->
                wheelDark = null
                onSelect(false, argb)
            },
            onCustom = {
                wheelDark = false
                if (lightCustom == null || LightSolidChoices.matches(lightCustom)) {
                    onSelect(false, lightCustom ?: lightDefault.toArgb())
                }
            }
        )
        SolidModeRow(
            title = stringResource(R.string.color_dark),
            defaultColor = darkDefault,
            choices = DarkSolidChoices,
            stored = darkCustom,
            wheelOpen = wheelDark == true,
            onDefault = {
                wheelDark = null
                onSelect(true, null)
            },
            onChoice = { argb ->
                wheelDark = null
                onSelect(true, argb)
            },
            onCustom = {
                wheelDark = true
                if (darkCustom == null || DarkSolidChoices.matches(darkCustom)) {
                    onSelect(true, darkCustom ?: darkDefault.toArgb())
                }
            }
        )
        val stored = if (wheelDark == true) darkCustom else lightCustom
        if (wheelDark != null && stored != null) {
            ColorWheel(color = Color(stored)) { onSelect(wheelDark == true, it.toArgb()) }
        }
    }
}

@Composable
private fun SolidModeRow(
    title: String,
    defaultColor: Color,
    choices: List<SolidChoice>,
    stored: Int?,
    wheelOpen: Boolean,
    onDefault: () -> Unit,
    onChoice: (Int) -> Unit,
    onCustom: () -> Unit
) {
    val preset = choices.matches(stored)
    val customColor = when {
        stored != null && !preset -> Color(stored)
        wheelOpen -> Color(stored ?: defaultColor.toArgb())
        else -> null
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ColorChoice(
                color = defaultColor,
                label = stringResource(R.string.color_default),
                selected = stored == null && !wheelOpen,
                onClick = onDefault
            )
            choices.forEach { choice ->
                ColorChoice(
                    color = Color(choice.argb),
                    label = stringResource(choice.labelRes),
                    selected = stored == choice.argb && !wheelOpen,
                    onClick = { onChoice(choice.argb) }
                )
            }
            ColorChoice(
                color = customColor,
                label = stringResource(R.string.color_custom),
                selected = wheelOpen || (stored != null && !preset),
                onClick = onCustom
            )
        }
    }
}

@Composable
private fun ColorChoice(color: Color?, label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .then(
                    if (color != null) Modifier.background(color)
                    else Modifier.background(
                        Brush.sweepGradient(
                            listOf(
                                Color.Red,
                                Color.Yellow,
                                Color.Green,
                                Color.Cyan,
                                Color.Blue,
                                Color.Magenta,
                                Color.Red
                            )
                        )
                    )
                )
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) scheme.onSurface else scheme.outline.copy(alpha = 0.4f),
                    shape = CircleShape
                )
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant
        )
    }
}

