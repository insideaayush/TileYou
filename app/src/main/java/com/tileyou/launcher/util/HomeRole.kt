package com.tileyou.launcher.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/** True when Home opens this app. RoleManager can stay true after the default is changed. */
fun Context.isDefaultHome(): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolved = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) ?: return false
    return resolved.activityInfo?.packageName == packageName
}
