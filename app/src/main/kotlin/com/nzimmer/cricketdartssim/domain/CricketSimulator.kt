package com.nzimmer.cricketdartssim.domain

import kotlin.random.Random

data class SimulationSummary(
    val playerMpr: Double,
    val opponentMpr: Double,
    val playerStrategy: StrategyStyle,
    val opponentStrategy: StrategyStyle,
    val gamesPlayed: Int,
    val playerWins: Int,
    val winRate: Double,
    val avgRounds: Double,
    val avgPlayerScore: Double,
    val avgOpponentScore: Double,
    val avgActualPlayerMpr: Double
)

data class MprLadderEntry(
    val mpr: Double,
    val proWinRateVsSame: Double,
    val proWinRateVsCloser: Double,
    val recommendedCushion: Int,
    val avgRoundsToWin: Double,
    val keyFocus: String
)

object CricketSimulator {

    fun simulateMatchup(
        playerMpr: Double,
        opponentMpr: Double,
        playerStrategy: StrategyStyle = StrategyStyle.PRO_OPTIMAL,
        opponentStrategy: StrategyStyle = StrategyStyle.CONSERVATIVE,
        bullMode: BullMode = BullMode.SPLIT_BULL,
        games: Int = 400,
        seed: Int = 42
    ): SimulationSummary {
        val rng = Random(seed)
        val pDist = SkillProfile.forMpr(playerMpr)
        val oDist = SkillProfile.forMpr(opponentMpr)

        var wins = 0
        var totalRounds = 0L
        var totalPScore = 0L
        var totalOScore = 0L
        var totalPMarks = 0L
        var totalPDarts = 0L

        repeat(games) { gameIndex ->
            var pState = PlayerBoardState()
            var oState = PlayerBoardState()
            var round = 1
            // Alternate who throws first (didger/cork fairness)
            var pTurn = gameIndex % 2 == 0

            while (round <= 60) {
                if (pTurn) {
                    for (dart in 3 downTo 1) {
                        val gameView = CricketGameState(
                            player = pState,
                            opponent = oState,
                            currentTurn = PlayerSide.PLAYER,
                            dartsRemaining = dart,
                            round = round,
                            bullMode = bullMode
                        )
                        if (gameView.isGameOver) break
                        val target = ProStrategyEngine.chooseTarget(gameView, playerMpr, opponentMpr, playerStrategy)
                        val outcome = pDist.sampleThrow(target, bullMode, rng)
                        pState = pState.applyHit(target, outcome.marks, oState, bullMode)
                        totalPMarks += outcome.marks
                        totalPDarts += 1
                        if (pState.allClosed() && pState.score >= oState.score) break
                    }
                    if (pState.allClosed() && pState.score >= oState.score) {
                        wins++
                        break
                    }
                } else {
                    for (dart in 3 downTo 1) {
                        val oppView = CricketGameState(
                            player = oState,
                            opponent = pState,
                            currentTurn = PlayerSide.PLAYER,
                            dartsRemaining = dart,
                            round = round,
                            bullMode = bullMode
                        )
                        if (oppView.isGameOver) break
                        val target = ProStrategyEngine.chooseTarget(oppView, opponentMpr, playerMpr, opponentStrategy)
                        val outcome = oDist.sampleThrow(target, bullMode, rng)
                        oState = oState.applyHit(target, outcome.marks, pState, bullMode)
                        if (oState.allClosed() && oState.score >= pState.score) break
                    }
                    if (oState.allClosed() && oState.score >= pState.score) {
                        break
                    }
                }
                pTurn = !pTurn
                if (pTurn) round++
            }

            totalRounds += round
            totalPScore += pState.score
            totalOScore += oState.score
        }

        val actualMpr = if (totalPDarts > 0) (totalPMarks.toDouble() / totalPDarts) * 3.0 else playerMpr

        return SimulationSummary(
            playerMpr = playerMpr,
            opponentMpr = opponentMpr,
            playerStrategy = playerStrategy,
            opponentStrategy = opponentStrategy,
            gamesPlayed = games,
            playerWins = wins,
            winRate = wins.toDouble() / games,
            avgRounds = totalRounds.toDouble() / games,
            avgPlayerScore = totalPScore.toDouble() / games,
            avgOpponentScore = totalOScore.toDouble() / games,
            avgActualPlayerMpr = actualMpr
        )
    }

    fun buildMprLadder(
        bullMode: BullMode = BullMode.SPLIT_BULL,
        gamesPerStep: Int = 250
    ): List<MprLadderEntry> {
        return MprLevels.ALL.map { mpr ->
            val vsSame = simulateMatchup(
                playerMpr = mpr,
                opponentMpr = mpr,
                playerStrategy = StrategyStyle.PRO_OPTIMAL,
                opponentStrategy = StrategyStyle.CONSERVATIVE,
                bullMode = bullMode,
                games = gamesPerStep,
                seed = (mpr * 100).toInt()
            )
            val vsCloser = simulateMatchup(
                playerMpr = mpr,
                opponentMpr = mpr,
                playerStrategy = StrategyStyle.PRO_OPTIMAL,
                opponentStrategy = StrategyStyle.STRICT_CLOSER,
                bullMode = bullMode,
                games = gamesPerStep,
                seed = (mpr * 100).toInt() + 7
            )
            val focus = when {
                mpr <= 1.50 -> "Fat singles & clean 40-pt lead"
                mpr <= 2.25 -> "3rd-dart initiative & 60-pt cushion"
                mpr <= 3.00 -> "Punish open beds (80-pt cushion)"
                mpr <= 4.00 -> "Aggressive 20/19/Bull tempo (100+ pts)"
                else -> "World-class 140+ cushion & zero wasted darts"
            }
            MprLadderEntry(
                mpr = mpr,
                proWinRateVsSame = vsSame.winRate,
                proWinRateVsCloser = vsCloser.winRate,
                recommendedCushion = ProStrategyEngine.recommendedCushion(mpr, 4),
                avgRoundsToWin = vsSame.avgRounds,
                keyFocus = focus
            )
        }
    }
}
