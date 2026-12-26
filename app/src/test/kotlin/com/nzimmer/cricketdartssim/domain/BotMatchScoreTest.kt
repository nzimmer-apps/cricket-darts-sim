package com.nzimmer.cricketdartssim.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BotMatchScoreTest {

    @Test
    fun singleLegIsTheDefaultAndOneWinDecidesIt() {
        val s = BotMatchScore()
        assertFalse(s.isMatch)
        assertFalse(s.botThrowsFirst)
        assertEquals(PlayerSide.OPPONENT, s.plusLeg(PlayerSide.OPPONENT).matchWinner)
    }

    @Test
    fun firstThrowAlternatesEachLeg() {
        val leg2 = BotMatchScore(bestOf = 5).plusLeg(PlayerSide.PLAYER)
        val leg3 = leg2.plusLeg(PlayerSide.PLAYER)
        assertTrue(leg2.botThrowsFirst)
        assertFalse(leg3.botThrowsFirst)
        assertEquals(3, leg3.legNumber)
    }

    @Test
    fun matchEndsAtTheMajorityOfLegs() {
        val oneAll = BotMatchScore(bestOf = 3, playerLegs = 1, botLegs = 1)
        assertNull(oneAll.matchWinner)
        assertEquals(PlayerSide.PLAYER, oneAll.plusLeg(PlayerSide.PLAYER).matchWinner)
        assertNull(BotMatchScore(bestOf = 5, playerLegs = 2, botLegs = 2).matchWinner)
        assertEquals(PlayerSide.OPPONENT, BotMatchScore(bestOf = 5, botLegs = 3).matchWinner)
    }

    @Test
    fun unusableSavedScoreIsASingleLeg() {
        assertEquals(BotMatchScore(3, 1, 0), BotMatchScore.orDefault(3, 1, 0))
        for ((bestOf, p, b) in listOf(Triple(4, 0, 0), Triple(3, 2, 0), Triple(3, -1, 0), Triple(null, 0, 0), Triple(3, null, 0))) {
            assertEquals(BotMatchScore(), BotMatchScore.orDefault(bestOf, p, b))
        }
    }
}
