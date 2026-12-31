package com.extracal.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NoFapTest {
    private val start = LocalDate.of(2027, 1, 1)
    private fun state(vararg yes: Pair<Int, Int>): AppState {
        val days = (0 until 30).associate { i ->
            val d = start.plusDays(i.toLong()).toString()
            d to DayLog(d, fap = yes.firstOrNull { it.first == i }?.second ?: 0)
        }
        return AppState(profile = Profile(startDate = start.toString()), days = days)
    }

    @Test fun gapsAreJudgedAgainstSevenDays() {
        val s = state(2 to 1, 10 to 2, 13 to 1)   // gaps of 8 and 3 days
        val today = start.plusDays(20)
        val g = NoFap.gaps(s, today)
        assertEquals(listOf(8, 3), g.map { it.days })
        assertTrue(g[0].kept)
        assertFalse(g[1].kept)
        assertEquals(7, NoFap.daysSince(s, today))
        assertEquals(start.plusDays(20), NoFap.nextOk(s, today))
        assertEquals(3, NoFap.gapBefore(s, start.plusDays(13)))
    }

    @Test fun cleanSinceStart() {
        val s = state()
        assertEquals(5, NoFap.daysSince(s, start.plusDays(5)))
        assertEquals(null, NoFap.last(s, start.plusDays(5)))
    }
}
