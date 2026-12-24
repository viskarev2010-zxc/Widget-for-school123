package com.example.widget.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DotsBackgroundTest {

    @After
    fun tearDown() {
        DotsBackground.clearCache()
    }

    @Test
    fun `draws black background with white dots`() {
        val bitmap = DotsBackground.create(widthPx = 80, heightPx = 48, density = 1f)

        assertNotNull(bitmap)
        assertEquals(80, bitmap.width)
        assertEquals(48, bitmap.height)

        // Угол — чистый чёрный фон #0D0D0D.
        assertEquals(0xFF0D0D0D.toInt(), bitmap.getPixel(0, 0))
        // Центр плитки 8dp — точка (светлее фона).
        assertNotEquals(0xFF0D0D0D.toInt(), bitmap.getPixel(4, 4))
    }

    @Test
    fun `same size returns cached bitmap`() {
        val first = DotsBackground.create(80, 48, 1f)
        val second = DotsBackground.create(80, 48, 1f)
        assertSame(first, second)

        DotsBackground.clearCache()
        val afterClear = DotsBackground.create(80, 48, 1f)
        assertNotSame(first, afterClear)
    }
}
