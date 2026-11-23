package com.tileyou.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/** Queries the device for all launchable apps. */
class AppsRepository(private val context: Context) {

    fun loadApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
                val label = resolveInfo.loadLabel(pm)?.toString()
                    ?: activityInfo.packageName
                AppInfo(
                    packageName = activityInfo.packageName,
                    label = label,
                    icon = resolveInfo.loadIcon(pm),
                    componentName = ComponentName(activityInfo.packageName, activityInfo.name)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
