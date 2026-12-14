package com.nzimmer.cricketdartssim

import com.nzimmer.cricketdartssim.domain.MprTest
import org.junit.Assert.assertEquals
import org.junit.Test

class MprTestTest {

    @Test
    fun mprIsAverageMarksPerRound() {
        assertEquals(17 / 7.0, MprTest.mpr(listOf(2, 3, 1, 4, 2, 3, 2)), 1e-9)
        assertEquals(0.0, MprTest.mpr(emptyList()), 0.0)
    }

    @Test
    fun levelRoundsToQuarterAndStaysInRange() {
        assertEquals(2.5, MprTest.toLevel(17 / 7.0), 0.0) // 2.43
        assertEquals(2.25, MprTest.toLevel(2.3), 0.0)
        assertEquals(1.0, MprTest.toLevel(0.4), 0.0)
        assertEquals(5.0, MprTest.toLevel(6.0), 0.0)
    }
}
