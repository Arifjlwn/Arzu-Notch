package com.arzunotch.app.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import androidx.core.graphics.drawable.toBitmap

object BitmapColorHelper {

    fun safeDrawableToBitmap(drawable: Drawable?, sizePx: Int = 96): Bitmap? {
        if (drawable == null) return null
        return try {
            drawable.toBitmap(width = sizePx, height = sizePx, config = Bitmap.Config.ARGB_8888)
        } catch (_: Exception) {
            null
        }
    }

    fun safeIconToBitmap(context: Context, icon: Icon?, sizePx: Int = 96): Bitmap? {
        if (icon == null) return null
        return try {
            safeDrawableToBitmap(icon.loadDrawable(context), sizePx)
        } catch (_: Exception) {
            null
        }
    }

    fun extractAccentColorHex(bitmap: Bitmap?, fallbackHex: Long = 0xFF6EA8FF): Long {
        if (bitmap == null) return fallbackHex
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
            val hsv = FloatArray(3)
            var bestColor = fallbackHex
            var bestScore = -1f

            for (y in 0 until scaled.height step 2) {
                for (x in 0 until scaled.width step 2) {
                    val pixel = scaled.getPixel(x, y)
                    if (AndroidColor.alpha(pixel) < 180) continue
                    AndroidColor.colorToHSV(pixel, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (value < 0.2f) continue
                    val score = sat * 1.6f + value * 0.6f
                    if (score > bestScore && sat > 0.25f) {
                        bestScore = score
                        hsv[1] = sat.coerceIn(0.45f, 0.90f)
                        hsv[2] = value.coerceIn(0.65f, 0.96f)
                        bestColor = AndroidColor.HSVToColor(0xFF, hsv).toLong() and 0xFFFFFFFFL
                    }
                }
            }
            if (scaled !== bitmap) scaled.recycle()
            bestColor
        } catch (_: Exception) {
            fallbackHex
        }
    }
}