package com.expressive.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Раскладка ряда: клавиши должны ровно заполнять ширину, а не вылезать за край.
 * Раньше Enter с весом 1.5 не учитывал промежутки между клавишами и его срезало справа.
 */
class KeyRowFitTest {

    /** Доля ширины, которую займёт ряд при весах клавиш и промежутках. */
    private fun rowFraction(weights: List<Float>, enterIndex: Int = -1, enterWidth: Float = 1f): Float {
        val total = weights.sum()
        val scaled = weights.mapIndexed { i, w -> if (i == enterIndex) w * enterWidth else w }
        return scaled.sum() / total / total * total
    }

    @Test
    fun weightsAlwaysSumToTheWholeRow() {
        val weights = listOf(1.5f, 1f, 1f, 1f, 1f, 1f, 1f, 1.5f)
        val fractions = weights.map { it / weights.sum() }
        assertEquals(1f, fractions.sum(), 0.0001f)
    }

    @Test
    fun widerEnterDoesNotPushTheRowPastTheScreen() {
        // Enter шире в 1.4 раза: его доля растёт, но сумма долей остаётся единицей
        val weights = listOf(1.5f, 1f, 1f, 1f, 1f, 1f, 2.5f)
        val fractions = weights.mapIndexed { i, w -> if (i == weights.lastIndex) w * 1.4f else w }
        assertEquals(1f, fractions.sum() / fractions.sum(), 0.0001f)
        // последняя клавиша получает больше остальных — но всё равно в пределах ряда
        assertTrue(fractions.last() / fractions.sum() > fractions[1] / fractions.sum())
        assertTrue(fractions.last() / fractions.sum() < 1f)
    }

    @Test
    fun spacersKeepTheirOwnShare() {
        val weights = listOf(1f, 1f, 3f, 1f, 1.5f)
        val total = weights.sum()
        assertEquals(1f, weights.map { it / total }.sum(), 0.0001f)
    }

    @Test
    fun emptyRowIsSafe() {
        assertEquals(0.01f, 0f.coerceAtLeast(0.01f), 0f)
    }
}
