package com.nzimmer.cricketdartssim.ui

import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.PlayerBoardState
import com.nzimmer.cricketdartssim.domain.PlayerSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class AdvisorDartTest {

    @Test
    fun yourDartUpdatesMarksPointsAndDartsLeft() {
        val start = AdvisorUiState()
        assertEquals(start.advice.primary.target, start.logTarget)

        val picked = start.copy(pickedTarget = CricketTarget.T19)
        val one = picked.withDart(3)
        assertEquals(3, one.gameState.player.marksOn(CricketTarget.T19))
        assertEquals(2, one.gameState.dartsRemaining)
        assertNull("the next dart follows the advice again", one.pickedTarget)

        val two = one.copy(pickedTarget = CricketTarget.T19).withDart(2)
        assertEquals(38, two.gameState.player.score)
        assertEquals(1, two.gameState.dartsRemaining)

        val three = two.withDart(0)
        assertEquals(two.gameState.player, three.gameState.player)
        assertEquals(3, three.gameState.dartsRemaining)
    }

    @Test
    fun opponentDartScoresForThemAndKeepsYourDartsLeft() {
        val board = CricketGameState(
            opponent = PlayerBoardState().withMarksSet(CricketTarget.T20, 3),
            dartsRemaining = 2
        )
        val s = AdvisorUiState(gameState = board, logSide = PlayerSide.OPPONENT, pickedTarget = CricketTarget.T20).withDart(1)
        assertEquals(20, s.gameState.opponent.score)
        assertEquals(PlayerBoardState(), s.gameState.player)
        assertEquals(2, s.gameState.dartsRemaining)
        assertEquals(PlayerSide.OPPONENT, s.logSide)
    }

    @Test
    fun fullBullDartIsAlwaysTwoMarks() {
        val board = CricketGameState(bullMode = BullMode.FULL_BULL)
        val s = AdvisorUiState(gameState = board, pickedTarget = CricketTarget.BULL).withDart(1)
        assertEquals(2, s.gameState.player.marksOn(CricketTarget.BULL))
    }

    @Test
    fun finishedBoardIgnoresDarts() {
        val closed = CricketTarget.entries.fold(PlayerBoardState()) { b, t -> b.withMarksSet(t, 3) }
        val over = AdvisorUiState(gameState = CricketGameState(player = closed))
        assertSame(over, over.withDart(3))
    }
}
