package com.d4viddf.hyperbridge.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap

fun emojiBitmap(emoji: String): Bitmap {
    val size = 128
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size * 0.8f
        textAlign = Paint.Align.CENTER
    }
    return createBitmap(size, size).also {
        Canvas(it).drawText(emoji, size / 2f, (size - paint.ascent() - paint.descent()) / 2f, paint)
    }
}
