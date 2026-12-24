package com.example.widget.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.LruCache

/**
 * Рисует фон «чёрный с редкими белыми точками» в Bitmap.
 * XML-фон (layer-list + bitmap tileMode="repeat") не отображается в RemoteViews,
 * поэтому фон рендерится через Canvas и передаётся в Glance как ImageProvider(bitmap).
 */
object DotsBackground {

    private const val CACHE_SIZE = 8
    private const val BASE_COLOR = 0xFF0D0D0D.toInt()
    private const val DOT_COLOR = 0x26FFFFFF
    private const val TILE_DP = 8f
    private const val DOT_DP = 2f

    private val cache = LruCache<Int, Bitmap>(CACHE_SIZE)

    /**
     * @param density displayMetrics.density — размер плитки/точки в dp масштабируется под экран.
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
        canvas.drawColor(BASE_COLOR)

        val tile = TILE_DP * density
        val dotRadius = DOT_DP * density / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DOT_COLOR
            style = Paint.Style.FILL
        }

        var y = tile / 2f
        while (y < safeHeight) {
            var x = tile / 2f
            while (x < safeWidth) {
                canvas.drawCircle(x, y, dotRadius, paint)
                x += tile
            }
            y += tile
        }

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
