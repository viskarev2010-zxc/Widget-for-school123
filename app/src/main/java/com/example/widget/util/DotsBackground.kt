package com.example.widget.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.LruCache

/**
 * Рисует фон «чёрный с редкими белыми точками» в Bitmap со скруглёнными углами.
 * XML-фон (layer-list + bitmap tileMode="repeat") не отображается в RemoteViews,
 * поэтому фон рендерится через Canvas и передаётся в Glance как ImageProvider(bitmap).
 * Скругление делается через drawRoundRect + clipPath — работает на всех API (minSdk 24),
 * в отличие от GlanceModifier.cornerRadius (только API 31+).
 */
object DotsBackground {

    private const val CACHE_SIZE = 8
    private const val BASE_COLOR = 0xFF0D0D0D.toInt()
    private const val DOT_COLOR = 0x26FFFFFF
    private const val TILE_DP = 8f
    private const val DOT_DP = 2f
    private const val CORNER_RADIUS_DP = 16f

    private val cache = LruCache<Int, Bitmap>(CACHE_SIZE)

    /**
     * @param density displayMetrics.density — размер плитки/точки/радиуса в dp масштабируется под экран.
     */
    @Synchronized
    fun create(widthPx: Int, heightPx: Int, density: Float): Bitmap {
        val safeWidth = widthPx.coerceAtLeast(1)
        val safeHeight = heightPx.coerceAtLeast(1)
        val key = cacheKey(safeWidth, safeHeight, density)

        cache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val radiusPx = (CORNER_RADIUS_DP * density)
            .coerceAtMost(minOf(safeWidth, safeHeight) / 2f)
        val bounds = RectF(0f, 0f, safeWidth.toFloat(), safeHeight.toFloat())

        // Точки рисуем только внутри скруглённого контура, углы остаются прозрачными.
        val clipPath = Path().apply {
            addRoundRect(bounds, radiusPx, radiusPx, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawColor(BASE_COLOR)

        val tile = TILE_DP * density
        val dotRadius = DOT_DP * density / 2f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DOT_COLOR
            style = Paint.Style.FILL
        }

        var y = tile / 2f
        while (y < safeHeight) {
            var x = tile / 2f
            while (x < safeWidth) {
                canvas.drawCircle(x, y, dotRadius, dotPaint)
                x += tile
            }
            y += tile
        }
        canvas.restore()

        cache.put(key, bitmap)
        return bitmap
    }

    @Synchronized
    fun clearCache() {
        cache.evictAll()
    }

    private fun cacheKey(widthPx: Int, heightPx: Int, density: Float): Int {
        var result = widthPx
        result = 31 * result + heightPx
        result = 31 * result + (density * 1000f).toInt()
        return result
    }
}
