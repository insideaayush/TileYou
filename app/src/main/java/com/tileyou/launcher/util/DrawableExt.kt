package com.tileyou.launcher.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable

/** Renders a [Drawable] to a [Bitmap] so it can be shown with Compose's `Image`. */
fun Drawable.asBitmap(fallbackSize: Int = 96): Bitmap {
    if (this is BitmapDrawable && bitmap != null) return bitmap
    val width = if (intrinsicWidth > 0) intrinsicWidth else fallbackSize
    val height = if (intrinsicHeight > 0) intrinsicHeight else fallbackSize
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, width, height)
    draw(canvas)
    return bitmap
}
