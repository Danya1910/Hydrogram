package com.example.hydrogram.presentation.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.hydrogram.ui.theme.Blue

fun createCircularAvatarMarker(
    context: Context,
    avatarBitmap: Bitmap,
    sizePx: Int = 150,
    borderColor: Color = Color.White,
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

    if (borderWidthPx > 0f) {
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor.toArgb()
            strokeWidth = borderWidthPx
        }
        canvas.drawCircle(radius, radius, radius - borderWidthPx / 2f, borderPaint)
    }

    return BitmapDrawable(context.resources, output)
}

fun createMineMarker(
    context: Context,
    sizePx: Int = 64,
    fillColor: Color = Blue,
    borderColor: Color = Color.White,
    borderWidthPx: Float = 8f
): Drawable {
    val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val radius = sizePx / 2f

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillColor.toArgb()
    }
    canvas.drawCircle(radius, radius, radius - borderWidthPx / 2f, fillPaint)

    if (borderWidthPx > 0f) {
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor.toArgb()
            strokeWidth = borderWidthPx
        }
        canvas.drawCircle(radius, radius, radius - borderWidthPx / 2f, borderPaint)
    }

    return BitmapDrawable(context.resources, output)
}
