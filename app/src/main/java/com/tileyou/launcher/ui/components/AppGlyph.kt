package com.tileyou.launcher.ui.components

import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tileyou.launcher.data.AppInfo
import com.tileyou.launcher.util.asBitmap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The app's own icon. On Android 13+ the system ships a monochrome layer inside
 * the adaptive icon for themed icons — use that, tinted to the tile color.
 * Apps without one keep their real full-color icon.
 */
private data class GlyphBitmap(val image: ImageBitmap, val themed: Boolean)

private val glyphBitmaps = ConcurrentHashMap<String, GlyphBitmap>()
private val glyphMutex = Mutex()

/** Decode ahead of time so a fast scroll does not render icons on the frames it needs. */
internal suspend fun warmGlyph(app: AppInfo) {
    if (glyphBitmaps.containsKey(app.packageName)) return
    glyphMutex.withLock {
        if (glyphBitmaps.containsKey(app.packageName)) return
        val themed = app.icon.themedMonochrome()
        val source = themed ?: app.icon
        val image = withContext(Dispatchers.Default) {
            runCatching { source.asBitmap(144).asImageBitmap() }.getOrNull()
        } ?: runCatching { source.asBitmap(144).asImageBitmap() }.getOrNull() ?: return
        glyphBitmaps.putIfAbsent(app.packageName, GlyphBitmap(image, themed != null))
    }
}

@Composable
fun AppGlyph(
    app: AppInfo,
    tint: Color,
    size: Dp = 28.dp,
    /** Themed glyphs sit inside the adaptive-icon safe zone, so they look small unless scaled. */
    expandThemed: Boolean = false,
    modifier: Modifier = Modifier
) {
    var glyph by remember(app.packageName) { mutableStateOf(glyphBitmaps[app.packageName]) }
    if (glyph == null) {
        LaunchedEffect(app.packageName) {
            warmGlyph(app)
            glyph = glyphBitmaps[app.packageName]
        }
    }
    val ready = glyph ?: return
    val scale = if (expandThemed && ready.themed) 1.42f else 1f
    Image(
        painter = remember(ready.image) { BitmapPainter(ready.image) },
        contentDescription = app.label,
        colorFilter = if (ready.themed) ColorFilter.tint(tint) else null,
        modifier = if (scale == 1f) {
            modifier.size(size)
        } else {
            modifier.size(size).graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        }
    )
}

/** Android's own themed-icon glyph, or null when the app didn't provide one. */
private fun Drawable.themedMonochrome(): Drawable? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    val adaptive = this as? AdaptiveIconDrawable ?: return null
    return adaptive.monochrome?.mutate()
}
