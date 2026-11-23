package com.tileyou.launcher.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Maps well-known packages to Material Symbols (outlined) so common apps render as
 * the monochrome outline glyphs the design wants, rather than their brand icon.
 */
private val outlinedByPackage: Map<String, ImageVector> = mapOf(
    "com.google.android.dialer" to Icons.Outlined.Call,
    "com.android.dialer" to Icons.Outlined.Call,
    "com.google.android.apps.messaging" to Icons.Outlined.Message,
    "com.android.mms" to Icons.Outlined.Message,
    "com.android.camera2" to Icons.Outlined.PhotoCamera,
    "com.google.android.GoogleCamera" to Icons.Outlined.PhotoCamera,
    "com.google.android.gm" to Icons.Outlined.MailOutline,
    "com.google.android.apps.photos" to Icons.Outlined.Image,
    "com.google.android.calendar" to Icons.Outlined.Event,
    "com.google.android.apps.maps" to Icons.Outlined.Place,
    "com.google.android.deskclock" to Icons.Outlined.Schedule,
    "com.android.deskclock" to Icons.Outlined.Schedule,
    "com.android.settings" to Icons.Outlined.Settings,
    "com.google.android.keep" to Icons.Outlined.StickyNote2,
    "com.google.android.apps.keep" to Icons.Outlined.StickyNote2,
    "com.android.chrome" to Icons.Outlined.Public,
    "com.google.android.apps.youtube.music" to Icons.Outlined.MusicNote,
    "com.spotify.music" to Icons.Outlined.MusicNote,
    "com.google.android.youtube" to Icons.Outlined.PlayCircleOutline,
    "com.android.vending" to Icons.Outlined.Storefront
)

fun outlinedIconFor(packageName: String): ImageVector? = outlinedByPackage[packageName]
