package com.nzimmer.cricketdartssim.ui

import com.nzimmer.cricketdartssim.domain.CricketTarget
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
    fun undoWithEmptyStackDoesNothing() {
        val start = BotMatchUiState()
        assertFalse(start.canUndo)
        assertSame(start, start.undoLastDart())
    }
}
