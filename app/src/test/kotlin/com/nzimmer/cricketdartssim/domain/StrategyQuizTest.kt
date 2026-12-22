package com.nzimmer.cricketdartssim.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StrategyQuizTest {

    private val mprs = listOf(1.0, 2.5, 4.0, 5.0)

    private fun allQuestions() = sequence {
        for (scenario in QuizScenario.entries) for (mpr in mprs) for (bull in BullMode.entries) for (seed in 0 until 25) {
            yield(StrategyQuiz.generate(scenario, mpr, mpr, bull, Random(seed)))
        }
    }

    @Test
    fun everyScenario_dealsALiveSpotWithAtLeastTwoChoices() {
        allQuestions().forEach { q ->
            assertFalse("${q.scenario} game over: ${q.state}", q.state.isGameOver)
            assertTrue("${q.scenario} needs 2+ choices", q.choices.size >= 2)
            assertTrue("answer must be tappable", q.answer in q.choices)
            assertTrue(q.state.player.score >= 0 && q.state.opponent.score >= 0)
        }
    }

    @Test
    fun answer_isTheProCoachPick() {
        allQuestions().take(40).forEach { q ->
            assertEquals(ProStrategyEngine.analyze(q.state, q.myMpr, q.opponentMpr).primary.target, q.answer)
        }
    }

    @Test
    fun scenarios_matchTheirSetup() {
        allQuestions().forEach { q ->
            val s = q.state
            when (q.scenario) {
                QuizScenario.POINT_DEFICIT -> {
                    assertTrue(s.pointDiff < 0)
                    assertTrue(s.opponent.isClosed(CricketTarget.T20))
                }
                QuizScenario.THIRD_DART_PIVOT -> {
                    assertEquals(1, s.dartsRemaining)
                    assertTrue(s.pointDiff > 0)
                }
                QuizScenario.BULL_SHOOTOUT -> {
                    listOf(CricketTarget.T20, CricketTarget.T19, CricketTarget.T18).forEach { assertTrue(s.isTargetDead(it)) }
                    assertFalse(s.isTargetDead(CricketTarget.BULL))
                }
                QuizScenario.CUSHION_CHECK -> {
                    assertTrue(s.isScoringOpenForPlayer(CricketTarget.T20))
                    assertTrue(s.pointDiff > 0)
                }
            }
        }
    }

    @Test
    fun next_neverRepeatsTheSameScenarioTwiceInARow() {
        val rng = Random(7)
        var prev: QuizScenario? = null
        repeat(50) {
            val q = StrategyQuiz.next(2.5, 2.5, BullMode.SPLIT_BULL, rng, prev)
            assertNotEquals(prev, q.scenario)
            prev = q.scenario
        }
    }

    @Test
    fun isCorrect_onlyForTheCoachPick() {
        val q = StrategyQuiz.generate(QuizScenario.CUSHION_CHECK, 2.5, 2.5, BullMode.SPLIT_BULL, Random(1))
        assertTrue(StrategyQuiz.isCorrect(q, q.answer))
        q.choices.filter { it != q.answer }.forEach { assertFalse(StrategyQuiz.isCorrect(q, it)) }
    }
}
