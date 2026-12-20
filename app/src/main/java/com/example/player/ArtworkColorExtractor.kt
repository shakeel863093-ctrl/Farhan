package com.example.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ArtworkColorExtractor {

    fun extractVibrantHex(bitmap: Bitmap): Long {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var bestHex = 0xFF3BE4FFL
        var bestScore = -1f
        val hsv = FloatArray(3)

        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val pixel = scaled.getPixel(x, y)
                val alpha = AndroidColor.alpha(pixel)
                if (alpha < 180) continue
                AndroidColor.colorToHSV(pixel, hsv)
                val sat = hsv[1]
                val value = hsv[2]
                // Prefer vivid, mid-bright colors that glow nicely on obsidian glass
                if (value < 0.25f || value > 0.98f) continue
                val score = (sat * 1.6f) + (if (value in 0.45f..0.92f) 0.5f else 0.1f)
                if (score > bestScore) {
                    bestScore = score
                    // Lift brightness gently so dark album covers stay luminous on dark glass
                    val tunedHsv = floatArrayOf(hsv[0], sat.coerceIn(0.45f, 0.88f), value.coerceIn(0.68f, 0.95f))
                    bestHex = AndroidColor.HSVToColor(tunedHsv).toLong() and 0xFFFFFFFFL
                }
            }
        }
        return bestHex
    }

    suspend fun extractFromUrl(context: Context, url: String): Long? =
        withContext(Dispatchers.IO) {
            if (url.isBlank()) return@withContext null
            try {
                val loader = ImageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .allowHardware(false)
                    .size(64)
                    .build()
                val result = loader.execute(request)
                if (result is SuccessResult) {
                    val bmp = (result.drawable as? BitmapDrawable)?.bitmap
                    if (bmp != null) return@withContext extractVibrantHex(bmp)
                }
                null
            } catch (_: Exception) {
                null
            }
        }

    fun secondaryCompanion(primary: Color): Color {
        val hsv = FloatArray(3)
        AndroidColor.RGBToHSV(
            (primary.red * 255).toInt(),
            (primary.green * 255).toInt(),
            (primary.blue * 255).toInt(),
            hsv
        )
        hsv[0] = (hsv[0] + 52f) % 360f
        hsv[1] = hsv[1].coerceIn(0.45f, 0.82f)
        hsv[2] = hsv[2].coerceIn(0.55f, 0.88f)
        return Color(AndroidColor.HSVToColor(hsv))
    }
}
