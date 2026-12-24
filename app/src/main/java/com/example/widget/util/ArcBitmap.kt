package com.example.widget.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.LruCache

/**
 * Рисует кольцо прогресса в Bitmap и кэширует результат.
 * Кольцо ориентировано от 12 часов по часовой стрелке.
 */
object ArcBitmap {

    private const val CACHE_SIZE = 32

    private val cache = LruCache<Int, Bitmap>(CACHE_SIZE)

    @Synchronized
    fun createArcBitmap(
        sizePx: Int,
        progress: Float,
        strokeWidthPx: Float,
        trackColor: Int,
        progressColor: Int
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(1)
        val clamped = progress.coerceIn(0f, 1f)
        val percent = (clamped * 100f).toInt().coerceIn(0, 100)
        val key = cacheKey(safeSize, percent, strokeWidthPx, trackColor, progressColor)

        cache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val center = safeSize / 2f
        val radius = ((safeSize - strokeWidthPx) / 2f).coerceAtLeast(0f)
        val oval = RectF(
            center - radius,
            center - radius,
            center + radius,
            center + radius
        )

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            strokeCap = Paint.Cap.ROUND
        }

        paint.color = trackColor
        canvas.drawCircle(center, center, radius, paint)

        if (clamped > 0f) {
            paint.color = progressColor
            canvas.drawArc(oval, -90f, clamped * 360f, false, paint)
        }

        cache.put(key, bitmap)
        return bitmap
    }

    @Synchronized
    fun clearCache() {
        cache.evictAll()
    }

    private fun cacheKey(
        sizePx: Int,
        percent: Int,
        strokeWidthPx: Float,
        trackColor: Int,
        progressColor: Int
    ): Int {
        var result = sizePx
        result = 31 * result + percent
        result = 31 * result + strokeWidthPx.toInt()
        result = 31 * result + trackColor
        result = 31 * result + progressColor
        return result
    }
}
