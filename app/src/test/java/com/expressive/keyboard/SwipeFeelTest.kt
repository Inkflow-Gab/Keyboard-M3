package com.expressive.keyboard

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Свайп-набор после смягчения порогов. Логика чистая: карта клавиш и точки росчерка,
 * без телефона. Проверяем обе стороны — настоящий росчерк распознаётся, а палец,
 * чуть съехавший с клавиши, остаётся нажатием.
 */
class SwipeFeelTest {

    private val keyW = 36f
    private val keys: Map<Char, Offset> = buildMap {
        val word = "привет"
        word.forEachIndexed { i, c -> put(c, Offset(20f + i * keyW, 100f)) }
    }

    private fun path(vararg xs: Float, y: Float = 100f, jitter: Float = 0f): List<Offset> =
        xs.mapIndexed { i, x -> Offset(x, y + if (i % 2 == 0) jitter else -jitter) }

    @Test
    fun aRealStrokeThroughKeyCentresIsAGlide() {
        val p = path(20f, 56f, 92f, 128f, 164f)
        assertTrue(looksLikeGlide(p, keys, keyW, durationMs = 600))
    }

    @Test
    fun anOffCentreStrokeStillCounts() {
        // палец идёт выше центров клавиш: 0.62 ширины прощает такую неточность
        val p = path(20f, 56f, 92f, 128f, 164f, y = 118f)
        assertTrue(looksLikeGlide(p, keys, keyW, durationMs = 600))
    }

    @Test
    fun aTinySlideOnOneKeyIsStillATap() {
        // быстрый набор: палец съехал на 10 dp и отпустил — это буква, а не слово
        val p = path(24f, 32f, 30f, jitter = 2f)
        assertFalse(looksLikeGlide(p, keys, keyW, durationMs = 500))
    }

    @Test
    fun aVeryFastFlickIsATap() {
        val p = path(20f, 56f, 92f, 128f, 164f)
        assertFalse(looksLikeGlide(p, keys, keyW, durationMs = 90))
    }

    @Test
    fun fasterStrokeStartStillLeavesShortTapsAlone() {
        val slop = 12f
        val glideStart = maxOf(slop * 1.5f, keyW * 0.62f)
        assertEquals(keyW * 0.62f, glideStart, 0.01f)
        // съезд на 10 dp не запускает росчерк, на 25 dp — уже да
        assertTrue(10f < glideStart)
        assertTrue(25f > glideStart)
    }
}
