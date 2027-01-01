package com.savemate2027

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    @Test
    fun `formats small amounts without grouping`() {
        assertEquals("0", inrRupees(0))
        assertEquals("1", inrRupees(1))
        assertEquals("100", inrRupees(100))
        assertEquals("111", inrRupees(111))
    }

    @Test
    fun `formats thousands with one separator`() {
        assertEquals("1,000", inrRupees(1000))
        assertEquals("7,800", inrRupees(7800))
        assertEquals("13,780", inrRupees(13780))
        assertEquals("66,795", inrRupees(66795))
    }

    @Test
    fun `formats lakhs with Indian grouping`() {
        assertEquals("1,00,000", inrRupees(100000))
        assertEquals("1,00,375", inrRupees(100375))
        assertEquals("1,00,264", inrRuTestRemaining())
        assertEquals("12,34,567", inrRupees(1234567))
        assertEquals("1,23,45,678", inrRupees(12345678))
    }

    @Test
    fun `formats negative amounts with leading minus`() {
        assertEquals("-1,234", inrRupees(-1234))
        assertEquals("-1,00,375", inrRupees(-100375))
    }

    @Test
    fun `challenge goals sum to the full target`() {
        assertEquals(66795, DAILY_GOAL)
        assertEquals(13780, WEEKLY_GOAL)
        assertEquals(7800, MONTHLY_GOAL)
        assertEquals(12000, BONUS_GOAL)
        assertEquals(100375, DAILY_GOAL + WEEKLY_GOAL + MONTHLY_GOAL + BONUS_GOAL)
    }

    // 100375 - 111 = 100264 (the dashboard "Remaining" after the first three saves)
    private fun inrRuTestRemaining(): String = inrRupees(100375 - 111)
}
