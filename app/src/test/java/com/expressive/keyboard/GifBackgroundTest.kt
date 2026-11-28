package com.expressive.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Живой фон: подборка и ограничение кадров. Логика чистая — можно проверить без телефона,
 * не открывая GIF и не включая энергосбережение.
 */
class GifBackgroundTest {

    @Test
    fun pausedAnimationAsksForNoFrames() {
        assertEquals(0, GifTiming.fps(fpsSetting = 20, thermalFps = 60, powerSaver = false, paused = true))
    }

    @Test
    fun powerSaverAndHeatOnlySlowTheAnimationDown() {
        val fast = GifTiming.fps(fpsSetting = 30, thermalFps = 60, powerSaver = false)
        val saver = GifTiming.fps(fpsSetting = 30, thermalFps = 60, powerSaver = true)
        val hot = GifTiming.fps(fpsSetting = 30, thermalFps = 12, powerSaver = false)
        assertEquals(30, fast)
        assertEquals(10, saver)
        assertEquals(12, hot)
        // нагрев ниже настройки не поднимает частоту выше заказанной
        assertEquals(8, GifTiming.fps(fpsSetting = 8, thermalFps = 60, powerSaver = false))
    }

    @Test
    fun oneBackgroundNeverSlides() {
        assertEquals(0, GifTiming.slideSeconds(seconds = 15, count = 1))
        assertEquals(0L, GifTiming.crossFadeMs(seconds = 15, smooth = true, count = 1))
        assertEquals(0, GifTiming.slotAt(elapsedMs = 999_999, seconds = 15, count = 1))
    }

    @Test
    fun slotsAdvanceOnTheTimerAndWrapAround() {
        val s = 10
        assertEquals(0, GifTiming.slotAt(elapsedMs = 0, seconds = s, count = 3))
        assertEquals(0, GifTiming.slotAt(elapsedMs = 9_999, seconds = s, count = 3))
        assertEquals(1, GifTiming.slotAt(elapsedMs = 10_000, seconds = s, count = 3))
        assertEquals(2, GifTiming.slotAt(elapsedMs = 25_000, seconds = s, count = 3))
        assertEquals(0, GifTiming.slotAt(elapsedMs = 30_000, seconds = s, count = 3))
    }

    @Test
    fun crossFadeNeverSwallowsTheWholeSlide() {
        // переход в 450 мс меньше периода — фон успевает показаться
        assertEquals(450L, GifTiming.crossFadeMs(seconds = 10, smooth = true, count = 2))
        // очень быстрая смена: переход укорачивается до трети периода (3 с / 3 = 1000 мс)
        assertEquals(1000L, GifTiming.crossFadeMs(seconds = 3, smooth = true, count = 2, fadeMs = 2000))
        // без плавности перехода нет
        assertEquals(0L, GifTiming.crossFadeMs(seconds = 10, smooth = false, count = 2))
    }

    @Test
    fun slideIntervalIsClampedToSaneValues() {
        assertEquals(3, GifTiming.slideSeconds(seconds = 0, count = 2))
        assertEquals(3600, GifTiming.slideSeconds(seconds = 99_999, count = 2))
    }

    @Test
    fun negativeElapsedTimeShowsTheFirstBackground() {
        assertEquals(0, GifTiming.slotAt(elapsedMs = -5_000, seconds = 10, count = 4))
        assertTrue(GifTiming.slotAt(elapsedMs = 1_000, seconds = 10, count = 4) in 0..3)
    }
}
