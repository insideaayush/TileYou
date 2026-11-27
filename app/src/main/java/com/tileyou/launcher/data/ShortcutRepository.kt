package com.tileyou.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Process
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.min

/** One action an app publishes for the long-press menu, such as Scan. */
data class AppShortcut(
    val packageName: String,
    val id: String,
    val label: String,
    val icon: ImageBitmap?
)

/**
 * Reads shortcut actions for the home screen. Android only returns these to the
 * default home app, so a denied read stays empty and the tiles keep their icons.
 */
class ShortcutRepository(context: Context) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)

    fun load(packages: Set<String>): Map<String, List<AppShortcut>> {
        if (packages.isEmpty()) return emptyMap()
        val apps = launcherApps ?: return emptyMap()
        if (!apps.hasShortcutHostPermission()) {
            if (!notedPermission) {
                notedPermission = true
                Log.i(TAG, "app shortcuts stay hidden until TileYou is the default home app")
            }
            return emptyMap()
        }
        val query = LauncherApps.ShortcutQuery().apply {
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }
        val found = try {
            apps.getShortcuts(query, Process.myUserHandle()).orEmpty()
        } catch (e: SecurityException) {
            Log.i(TAG, "app shortcuts unavailable", e)
            emptyList()
        } catch (e: IllegalStateException) {
            Log.i(TAG, "app shortcuts unavailable", e)
            emptyList()
        }
        val density = appContext.resources.displayMetrics.densityDpi
        return found
            .asSequence()
            .filter { it.`package` in packages && it.shownInLauncher() }
            .groupBy { it.`package` }
            .mapValues { (_, list) ->
                list.ranked().take(MAX_PER_APP).mapNotNull { info ->
                    val label = info.shortLabel?.toString()?.trim().orEmpty()
                        .ifBlank { info.longLabel?.toString()?.trim().orEmpty() }
                    if (label.isEmpty()) return@mapNotNull null
                    val icon = runCatching {
                        apps.getShortcutIconDrawable(info, density)?.toOwnedBitmap(ICON_PX)?.asImageBitmap()
                    }.getOrNull()
                    AppShortcut(info.`package`, info.id, label, icon)
                }
            }
            .filterValues { it.isNotEmpty() }
    }

    fun launch(shortcut: AppShortcut) {
        val apps = launcherApps ?: return
        runCatching {
            apps.startShortcut(
                shortcut.packageName,
                shortcut.id,
                null,
                null,
                Process.myUserHandle()
            )
        }.onFailure { error ->
            Log.i(TAG, "shortcut ${shortcut.packageName}/${shortcut.id} did not start", error)
        }
    }

    private companion object {
        const val TAG = "TileYou"
        const val MAX_PER_APP = 4
        const val ICON_PX = 96
        var notedPermission = false
    }
}

/** Dynamic actions first, then the ones declared by the app, then anything pinned. */
private fun List<ShortcutInfo>.ranked(): List<ShortcutInfo> {
    val dynamic = filter { it.isDynamic }.sortedBy { it.rank }
    val manifest = filter { it.isDeclaredInManifest && !it.isDynamic }.sortedBy { it.rank }
    val pinned = filter { it.isPinned && !it.isDynamic && !it.isDeclaredInManifest }.sortedBy { it.rank }
    return (dynamic + manifest + pinned).distinctBy { it.id }
}

private fun ShortcutInfo.shownInLauncher(): Boolean = isEnabled

private fun Drawable.toOwnedBitmap(size: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val source = mutate()
    val width = if (source.intrinsicWidth > 0) source.intrinsicWidth else size
    val height = if (source.intrinsicHeight > 0) source.intrinsicHeight else size
    val scale = min(size.toFloat() / width, size.toFloat() / height)
    val drawnW = (width * scale).toInt().coerceAtLeast(1)
    val drawnH = (height * scale).toInt().coerceAtLeast(1)
    val left = (size - drawnW) / 2
    val top = (size - drawnH) / 2
    source.setBounds(left, top, left + drawnW, top + drawnH)
    source.draw(canvas)
    return bitmap
}
