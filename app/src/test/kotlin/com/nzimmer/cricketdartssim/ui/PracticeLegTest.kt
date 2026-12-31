package com.nzimmer.cricketdartssim.ui

import com.nzimmer.cricketdartssim.domain.BotMatchScore
import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.PlayerBoardState
import com.nzimmer.cricketdartssim.domain.PlayerSide
import com.nzimmer.cricketdartssim.domain.StrategyStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeLegTest {

    private val board = CricketGameState(
        player = PlayerBoardState(score = 40).withMarksSet(CricketTarget.T20, 3),
        opponent = PlayerBoardState(score = 57).withMarksSet(CricketTarget.T20, 3).withMarksSet(CricketTarget.T19, 3),
        dartsRemaining = 2,
        bullMode = BullMode.FULL_BULL
    )
    private val closed = CricketTarget.entries.fold(PlayerBoardState()) { b, t -> b.withMarksSet(t, 3) }

    @Test
    fun practiceLegStartsFromTheAdvisorBoard() {
        val old = BotMatchUiState(
            botStyle = StrategyStyle.STRICT_CLOSER,
            showLiveCoach = false,
            playerDartsThrown = 9,
            playerMarksTotal = 7,
            score = BotMatchScore(bestOf = 5, playerLegs = 1, botLegs = 2)
        )
        val leg = old.practiceFrom(AdvisorUiState(gameState = board, myMpr = 2.0, opponentMpr = 3.5))

        assertEquals(board, leg.gameState)
        assertEquals(PlayerSide.PLAYER, leg.gameState.currentTurn)
        assertEquals(2.0, leg.coachMpr, 0.0)
        assertEquals(3.5, leg.botMpr, 0.0)
        assertEquals(BotMatchScore(), leg.score)
        assertEquals(0, leg.playerDartsThrown)
        assertFalse(leg.canUndo)
        assertEquals(leg.coachAdvice.primary.target, leg.selectedTarget)
        assertFalse("a number both sides closed is never preselected", board.isTargetDead(leg.selectedTarget))
        assertEquals(StrategyStyle.STRICT_CLOSER, leg.botStyle)
        assertFalse(leg.showLiveCoach)
    }

    @Test
    fun onlyAnUndecidedMatchWithSomethingToLoseIsInProgress() {
        assertFalse(BotMatchUiState().inProgress)
        assertTrue(BotMatchUiState(playerDartsThrown = 1).inProgress)
        assertTrue(BotMatchUiState(score = BotMatchScore(bestOf = 3, playerLegs = 1)).inProgress)
        val won = CricketGameState(player = closed)
        assertFalse(BotMatchUiState(gameState = won, playerDartsThrown = 20).inProgress)
        assertTrue(BotMatchUiState(gameState = won, playerDartsThrown = 20, score = BotMatchScore(bestOf = 3)).inProgress)
    }
}
