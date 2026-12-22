package com.nzimmer.cricketdartssim.domain

import kotlin.random.Random

/** The kinds of board spot the "What's the throw?" drill deals. */
enum class QuizScenario(val label: String, val prompt: String) {
    POINT_DEFICIT("Point deficit", "You're behind on points. Stop the bleeding or out-score them?"),
    THIRD_DART_PIVOT("3rd-dart pivot", "Last dart of your turn. Where does it go?"),
    BULL_SHOOTOUT("Bull shootout", "Late in the leg and the bull is still live."),
    CUSHION_CHECK("Cushion check", "You're ahead. Keep pointing or start closing?")
}

data class QuizQuestion(
    val scenario: QuizScenario,
    val state: CricketGameState,
    val myMpr: Double,
    val opponentMpr: Double,
    val advice: StrategyAdvice
) {
    /** The Pro Coach's pick. */
    val answer: CricketTarget get() = advice.primary.target

    /** Targets you can tap: every number that isn't dead. */
    val choices: List<CricketTarget> get() = CricketTarget.entries.filter { !state.isTargetDead(it) }
}

/**
 * Deals realistic mid- and late-game Cricket spots for the Playbook drill and scores the
 * answer against [ProStrategyEngine]. Nothing is saved: the session score lives in the UI.
 */
object StrategyQuiz {

    private const val MAX_TRIES = 40
    private val NUMBERS = listOf(
        CricketTarget.T20, CricketTarget.T19, CricketTarget.T18,
        CricketTarget.T17, CricketTarget.T16, CricketTarget.T15
    )

    fun next(
        myMpr: Double,
        opponentMpr: Double,
        bullMode: BullMode,
        rng: Random,
        previous: QuizScenario? = null
    ): QuizQuestion {
        val pool = QuizScenario.entries.filter { it != previous }
        return generate(pool.random(rng), myMpr, opponentMpr, bullMode, rng)
    }

    fun generate(
        scenario: QuizScenario,
        myMpr: Double,
        opponentMpr: Double,
        bullMode: BullMode,
        rng: Random
    ): QuizQuestion {
        var state = build(scenario, opponentMpr, bullMode, rng)
        var tries = 1
        while (!isUsable(state) && tries < MAX_TRIES) {
            state = build(scenario, opponentMpr, bullMode, rng)
            tries++
        }
        return QuizQuestion(scenario, state, myMpr, opponentMpr, ProStrategyEngine.analyze(state, myMpr, opponentMpr))
    }

    fun isCorrect(question: QuizQuestion, picked: CricketTarget): Boolean = picked == question.answer

    /** A spot worth asking about: the leg is still on and there are at least 2 live targets. */
    fun isUsable(state: CricketGameState): Boolean =
        !state.isGameOver && CricketTarget.entries.count { !state.isTargetDead(it) } >= 2

    private fun build(scenario: QuizScenario, opponentMpr: Double, bullMode: BullMode, rng: Random): CricketGameState =
        when (scenario) {
            QuizScenario.POINT_DEFICIT -> pointDeficit(opponentMpr, bullMode, rng)
            QuizScenario.THIRD_DART_PIVOT -> thirdDartPivot(opponentMpr, bullMode, rng)
            QuizScenario.BULL_SHOOTOUT -> bullShootout(bullMode, rng)
            QuizScenario.CUSHION_CHECK -> cushionCheck(opponentMpr, bullMode, rng)
        }

    // Opponent has 20s (maybe 19s) open on you and leads.
    private fun pointDeficit(opponentMpr: Double, bullMode: BullMode, rng: Random): CricketGameState {
        val opp = marks(
            CricketTarget.T20 to 3,
            CricketTarget.T19 to if (rng.nextBoolean()) 3 else rng.nextInt(0, 3),
            CricketTarget.T18 to rng.nextInt(0, 3)
        )
        val me = marks(
            CricketTarget.T20 to rng.nextInt(0, 3),
            CricketTarget.T19 to rng.nextInt(0, 4),
            CricketTarget.T18 to if (rng.nextBoolean()) 3 else rng.nextInt(0, 3),
            CricketTarget.T17 to rng.nextInt(0, 3)
        )
        val myScore = laneScore(me, opp, rng, 0, 3)
        val deficit = roundTo5(rng.nextInt(15, 30 + (opponentMpr * 25).toInt()))
        return state(me, myScore, opp, myScore + deficit, bullMode, round = rng.nextInt(4, 9))
    }

    // You just closed 19 with darts 1-2; one dart left. Lead is either short of or past the cushion.
    private fun thirdDartPivot(opponentMpr: Double, bullMode: BullMode, rng: Random): CricketGameState {
        val opp = marks(
            CricketTarget.T20 to if (rng.nextBoolean()) 3 else rng.nextInt(0, 3),
            CricketTarget.T19 to rng.nextInt(0, 3),
            CricketTarget.T18 to rng.nextInt(0, 3),
            CricketTarget.T17 to rng.nextInt(0, 2)
        )
        val me = marks(CricketTarget.T20 to 3, CricketTarget.T19 to 3, CricketTarget.T18 to rng.nextInt(0, 2))
        val cushion = ProStrategyEngine.recommendedCushion(opponentMpr, CricketTarget.entries.count { (me[it] ?: 0) < 3 })
        val oppScore = rng.nextInt(0, 3) * 20
        val lead = if (rng.nextBoolean()) cushion + roundTo5(rng.nextInt(0, 26)) else roundTo5(rng.nextInt(5, cushion.coerceAtLeast(10)))
        return state(me, oppScore + lead, opp, oppScore, bullMode, round = rng.nextInt(3, 7), darts = 1)
    }

    // 20-18 dead, one or two low numbers still live, bull open for both.
    private fun bullShootout(bullMode: BullMode, rng: Random): CricketGameState {
        val pairs = mutableListOf<Pair<CricketTarget, Int>>()
        val oppPairs = mutableListOf<Pair<CricketTarget, Int>>()
        val low = listOf(CricketTarget.T17, CricketTarget.T16, CricketTarget.T15).shuffled(rng)
        val liveCount = rng.nextInt(1, 3)
        NUMBERS.forEach { t ->
            if (t in low.take(liveCount)) {
                val mine = rng.nextInt(0, 4)
                pairs += t to mine
                oppPairs += t to if (mine == 3) rng.nextInt(0, 3) else rng.nextInt(0, 4)
            } else {
                pairs += t to 3
                oppPairs += t to 3
            }
        }
        pairs += CricketTarget.BULL to rng.nextInt(0, 3)
        oppPairs += CricketTarget.BULL to rng.nextInt(0, 3)
        val base = roundTo5(rng.nextInt(120, 260))
        val diff = roundTo5(rng.nextInt(-60, 61))
        return state(marks(*pairs.toTypedArray()), base + diff.coerceAtLeast(0), marks(*oppPairs.toTypedArray()),
            base - diff.coerceAtMost(0), bullMode, round = rng.nextInt(10, 15))
    }

    // You own 20s and lead the closing race; is the lead big enough yet?
    private fun cushionCheck(opponentMpr: Double, bullMode: BullMode, rng: Random): CricketGameState {
        val opp18 = if (rng.nextInt(10) < 3) 3 else rng.nextInt(0, 3)
        val opp = marks(
            CricketTarget.T20 to rng.nextInt(0, 2),
            CricketTarget.T19 to rng.nextInt(0, 3),
            CricketTarget.T18 to opp18
        )
        val me = marks(
            CricketTarget.T20 to 3,
            CricketTarget.T19 to rng.nextInt(2, 4),
            CricketTarget.T18 to rng.nextInt(0, 3),
            CricketTarget.T17 to if (rng.nextBoolean()) 3 else 0
        )
        val cushion = ProStrategyEngine.recommendedCushion(opponentMpr, CricketTarget.entries.count { (me[it] ?: 0) < 3 })
        val oppScore = laneScore(opp, me, rng, 0, 3)
        val lead = (cushion + roundTo5(rng.nextInt(-35, 26))).coerceAtLeast(5)
        return state(me, oppScore + lead, opp, oppScore, bullMode, round = rng.nextInt(4, 8))
    }

    private fun marks(vararg pairs: Pair<CricketTarget, Int>): Map<CricketTarget, Int> =
        CricketTarget.entries.associateWith { 0 } + pairs.toMap()

    /** Points [side] could have scored on numbers it closed that [other] hasn't. */
    private fun laneScore(side: Map<CricketTarget, Int>, other: Map<CricketTarget, Int>, rng: Random, min: Int, max: Int): Int =
        CricketTarget.entries
            .filter { (side[it] ?: 0) >= 3 && (other[it] ?: 0) < 3 }
            .sumOf { rng.nextInt(min, max + 1) * it.pointValue }

    private fun state(
        me: Map<CricketTarget, Int>, myScore: Int,
        opp: Map<CricketTarget, Int>, oppScore: Int,
        bullMode: BullMode, round: Int, darts: Int = 3
    ) = CricketGameState(
        player = PlayerBoardState(me, myScore),
        opponent = PlayerBoardState(opp, oppScore),
        dartsRemaining = darts,
        round = round,
        bullMode = bullMode
    )

    private fun roundTo5(x: Int): Int = (x / 5) * 5
}
