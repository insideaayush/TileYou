package com.tileyou.launcher.data

import android.app.usage.UsageStatsManager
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

    /**
     * Most-used app packages over the last 14 days, in descending foreground time.
     * Requires the PACKAGE_USAGE_STATS grant; without it this returns an empty list
     * (querying is harmless and permission-free — the OS just returns nothing).
     */
    /** Last time each package was used, from the system. Empty without usage access. */
    fun loadRecentUsage(): Map<String, Long> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()
        val now = System.currentTimeMillis()
        val begin = now - (14L * 24 * 60 * 60 * 1000)
        return try {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, begin, now)
                .groupBy { it.packageName }
                .mapValues { (_, stats) -> stats.maxOf { it.lastTimeUsed } }
                .filterValues { it > begin }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun loadMostUsed(limit: Int): List<String> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()
        val now = System.currentTimeMillis()
        val begin = now - (14L * 24 * 60 * 60 * 1000)
        return try {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, begin, now)
                .sortedByDescending { it.totalTimeInForeground }
                .take(limit)
                .map { it.packageName }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
