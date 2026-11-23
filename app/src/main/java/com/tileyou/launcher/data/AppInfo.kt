package com.tileyou.launcher.data

import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Drawable

/** A launchable app as discovered on the device. */
data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    val componentName: ComponentName
) {
    val launchIntent: Intent
        get() = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = componentName
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
}
