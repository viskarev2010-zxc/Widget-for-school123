package com.example.widget.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ArcBitmapTest {

    private val trackColor = 0xFF333333.toInt()
    private val progressColor = 0xFF4CAF50.toInt()

    @After
    fun tearDown() {
        ArcBitmap.clearCache()
    }

    @Test
    fun `returns bitmap of requested size`() {
        val bitmap = ArcBitmap.createArcBitmap(200, 0.5f, 12f, trackColor, progressColor)
        assertNotNull(bitmap)
        assertEquals(200, bitmap.width)
        assertEquals(200, bitmap.height)
        assertEquals(200, bitmap.rowBytes / 4)
    }

    @Test
    fun `zero and one progress do not crash`() {
        val zero = ArcBitmap.createArcBitmap(120, 0f, 10f, trackColor, progressColor)
        val full = ArcBitmap.createArcBitmap(120, 1f, 10f, trackColor, progressColor)

        assertNotNull(zero)
        assertNotNull(full)
        assertEquals(120, zero.width)
        assertEquals(120, full.width)

        // progress вне диапазона обрезается в 0..1
        val below = ArcBitmap.createArcBitmap(120, -1f, 10f, trackColor, progressColor)
        val above = ArcBitmap.createArcBitmap(120, 2f, 10f, trackColor, progressColor)
        assertSame(zero, below)
        assertSame(full, above)
    }

    @Test
    fun `same progress returns cached bitmap`() {
        val first = ArcBitmap.createArcBitmap(160, 0.25f, 8f, trackColor, progressColor)
        val second = ArcBitmap.createArcBitmap(160, 0.25f, 8f, trackColor, progressColor)
        assertSame(first, second)
        assertTrue(!first.isRecycled)
    }
}
