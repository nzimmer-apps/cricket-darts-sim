package com.nzimmer.cricketdartssim.ui

import com.nzimmer.cricketdartssim.domain.BotMatchScore
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.PlayerBoardState
import com.nzimmer.cricketdartssim.domain.PlayerSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BotMatchUndoTest {

    private fun afterDart(before: BotMatchUiState, marks: Int): BotMatchUiState {
        val gs = before.gameState
        val board = gs.player.applyHit(CricketTarget.T20, marks, gs.opponent, gs.bullMode)
        return before.copy(
            gameState = gs.copy(player = board, dartsRemaining = gs.dartsRemaining - 1),
            turnLog = listOf("You: T20") + before.turnLog,
            playerDartsThrown = before.playerDartsThrown + 1,
            playerMarksTotal = before.playerMarksTotal + marks,
            undoStack = before.undoStack + before.snapshot()
        )
    }

    @Test
    fun undoRestoresStateBeforeLastDart() {
        val start = BotMatchUiState()
        val one = afterDart(start, 3)
        val two = afterDart(one, 1)
        assertTrue(two.canUndo)

        val undone = two.undoLastDart()
        assertEquals(one.gameState, undone.gameState)
        assertEquals(one.turnLog, undone.turnLog)
        assertEquals(1, undone.playerDartsThrown)
        assertEquals(3, undone.playerMarksTotal)

        val back = undone.undoLastDart()
        assertEquals(start.gameState, back.gameState)
        assertEquals(0, back.playerDartsThrown)
        assertFalse(back.canUndo)
    }

    @Test
    fun undoingTheWinningDartTakesTheLegBack() {
        val almost = CricketTarget.entries.fold(PlayerBoardState()) { b, t -> b.withMarksSet(t, 3) }.withMarksSet(CricketTarget.T20, 2)
        val before = BotMatchUiState(gameState = CricketGameState(player = almost), score = BotMatchScore(bestOf = 3, playerLegs = 1, botLegs = 1))
        val won = afterDart(before, 1)
        assertEquals(PlayerSide.PLAYER, won.liveScore.matchWinner)
        assertEquals(before.score, won.undoLastDart().liveScore)
    }

    @Test
    fun undoWithEmptyStackDoesNothing() {
        val start = BotMatchUiState()
        assertFalse(start.canUndo)
        assertSame(start, start.undoLastDart())
    }
}
