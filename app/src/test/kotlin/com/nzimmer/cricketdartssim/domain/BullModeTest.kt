package com.nzimmer.cricketdartssim.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BullModeTest {

    @Test
    fun fullBullHasNoOneMarkBull() {
        assertEquals(listOf(2), BullMode.FULL_BULL.hitOptions(CricketTarget.BULL))
        assertEquals(listOf(1, 2), BullMode.SPLIT_BULL.hitOptions(CricketTarget.BULL))
        for (mode in BullMode.entries) assertEquals(listOf(1, 2, 3), mode.hitOptions(CricketTarget.T20))
    }
}
