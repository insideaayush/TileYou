package com.tileyou.launcher.data

import android.app.AppOpsManager
import android.content.Context
import android.os.Process

/** Apps opened from TileYou. Usage access, when granted, is merged with this. */
class RecentApps(context: Context) {
    private val prefs = context.getSharedPreferences("tileyou_recent", Context.MODE_PRIVATE)

    fun load(): Map<String, Long> = prefs.all.mapNotNull { (key, value) ->
        (value as? Long)?.let { key to it }
    }.toMap()

    fun record(packageName: String) {
        val now = System.currentTimeMillis()
        val editor = prefs.edit().putLong(packageName, now)
        prefs.all.forEach { (key, value) ->
            val time = value as? Long ?: return@forEach
            if (now - time > RETAIN_MS) editor.remove(key)
        }
        editor.commit()
    }

    companion object {
        const val LIMIT = 5
        private const val RETAIN_MS = 14L * 24 * 60 * 60 * 1000

        fun hasUsageAccess(context: Context): Boolean {
            val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
            @Suppress("DEPRECATION")
            val mode = appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
            return mode == AppOpsManager.MODE_ALLOWED
        }
    }
}
