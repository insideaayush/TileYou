package com.tileyou.launcher.live

enum class LiveKind { PHONE, MESSAGES, CALENDAR, PHOTOS, CLOCK, MUSIC }

private val phonePackages = setOf(
    "com.google.android.dialer",
    "com.android.dialer",
    "com.samsung.android.dialer",
    "com.oneplus.dialer"
)

private val messagePackages = setOf(
    "com.google.android.apps.messaging",
    "com.android.mms",
    "com.samsung.android.messaging",
    "com.google.android.apps.messaging.wear"
)

private val calendarPackages = setOf(
    "com.google.android.calendar",
    "com.samsung.android.calendar",
    "com.android.calendar"
)

private val photoPackages = setOf(
    "com.google.android.apps.photos",
    "com.google.android.apps.photosgo",
    "com.sec.android.gallery3d",
    "com.android.gallery3d"
)

private val clockPackages = setOf(
    "com.google.android.deskclock",
    "com.android.deskclock",
    "com.sec.android.app.clockpackage"
)

private val musicPackages = setOf(
    "com.google.android.apps.youtube.music",
    "com.spotify.music",
    "com.google.android.music",
    "com.android.music",
    "com.apple.android.music",
    "com.amazon.mp3",
    "com.sec.android.app.music",
    "deezer.android.app",
    "com.aspiro.tidal",
    "com.soundcloud.android"
)

fun liveKind(packageName: String): LiveKind? = when (packageName) {
    in phonePackages -> LiveKind.PHONE
    in messagePackages -> LiveKind.MESSAGES
    in calendarPackages -> LiveKind.CALENDAR
    in photoPackages -> LiveKind.PHOTOS
    in clockPackages -> LiveKind.CLOCK
    in musicPackages -> LiveKind.MUSIC
    else -> null
}

internal fun isMessagePackage(packageName: String): Boolean = packageName in messagePackages
