package com.nzimmer.cricketdartssim

import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketSimulator
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.MprLevels
import com.nzimmer.cricketdartssim.domain.PlayerBoardState
import com.nzimmer.cricketdartssim.domain.ProStrategyEngine
import com.nzimmer.cricketdartssim.domain.SkillProfile
import com.nzimmer.cricketdartssim.domain.StrategyStyle
import com.nzimmer.cricketdartssim.domain.TacticalActionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CricketStrategyTest {

    @Test
    fun allMprLevelsCalibratedFrom1To5ByQuarter() {
        assertEquals(17, MprLevels.ALL.size)
        assertEquals(1.00, MprLevels.ALL.first(), 0.001)
        assertEquals(5.00, MprLevels.ALL.last(), 0.001)

        for (mpr in MprLevels.ALL) {
            val dist = SkillProfile.forMpr(mpr)
            val actualMpr = dist.expectedMarksPerDart * 3.0
            assertEquals("MPR calibration mismatch at $mpr", mpr, actualMpr, 0.05)
        }
    }

    @Test
    fun strategyClosesToWinWhenOneTargetLeftAndLeading() {
        val playerMarks = CricketTarget.entries.associateWith {
            if (it == CricketTarget.BULL) 2 else 3
        }
        val oppMarks = CricketTarget.entries.associateWith { 0 }
        val state = CricketGameState(
            player = PlayerBoardState(marks = playerMarks, score = 40),
            opponent = PlayerBoardState(marks = oppMarks, score = 0)
        )

        val advice = ProStrategyEngine.analyze(state, myMpr = 3.0, opponentMpr = 3.0)
        assertEquals(CricketTarget.BULL, advice.primary.target)
        assertEquals(TacticalActionType.CLOSE_TO_WIN, advice.primary.actionType)
    }

    @Test
    fun strategyDefendsWhenTrailingAgainstOpenScorer() {
        val playerMarks = CricketTarget.entries.associateWith { 0 }
        val oppMarks = CricketTarget.entries.associateWith {
            if (it == CricketTarget.T20) 3 else 0
        }
        val state = CricketGameState(
            player = PlayerBoardState(marks = playerMarks, score = 0),
            opponent = PlayerBoardState(marks = oppMarks, score = 60)
        )

        val advice = ProStrategyEngine.analyze(state, myMpr = 3.0, opponentMpr = 3.0)
        assertEquals(CricketTarget.T20, advice.primary.target)
        assertEquals(TacticalActionType.CLOSE_DEFENSE, advice.primary.actionType)
    }

    @Test
    fun proOptimalCompetitiveAtEqualMprAndDominatesWithSkillEdge() {
        val equalMpr = CricketSimulator.simulateMatchup(
            playerMpr = 3.0,
            opponentMpr = 3.0,
            playerStrategy = StrategyStyle.PRO_OPTIMAL,
            opponentStrategy = StrategyStyle.STRICT_CLOSER,
            bullMode = BullMode.SPLIT_BULL,
            games = 300,
            seed = 99
        )
        assertTrue(
            "Expected PRO_OPTIMAL (${equalMpr.winRate}) to be competitive (>= 0.45) at equal MPR",
            equalMpr.winRate >= 0.45
        )

        val higherSkill = CricketSimulator.simulateMatchup(
            playerMpr = 3.5,
            opponentMpr = 2.5,
            playerStrategy = StrategyStyle.PRO_OPTIMAL,
            opponentStrategy = StrategyStyle.CONSERVATIVE,
            bullMode = BullMode.SPLIT_BULL,
            games = 300,
            seed = 99
        )
        assertTrue(
            "Expected 3.50 MPR (${higherSkill.winRate}) to decisively beat 2.50 MPR (> 0.70)",
            higherSkill.winRate > 0.70
        )
    }
}
