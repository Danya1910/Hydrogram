package com.example.hydrogram.presentation.util

import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable

fun createCircularAvatarMarker(
    context: Context,
    avatarBitmap: Bitmap,
    sizePx: Int = 150,
    borderColor: Int = Color.WHITE,
    borderWidthPx: Float = 8f
): Drawable {
    val scaledBitmap = Bitmap.createScaledBitmap(avatarBitmap, sizePx, sizePx, true)
    val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    val radius = sizePx / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    canvas.drawCircle(radius, radius, radius - borderWidthPx, paint)
    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    canvas.drawBitmap(scaledBitmap, 0f, 0f, paint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = borderColor
        strokeWidth = borderWidthPx
    }
    canvas.drawCircle(radius, radius, radius - borderWidthPx / 2f, borderPaint)

    return BitmapDrawable(context.resources, output)
}
