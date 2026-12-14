package com.nzimmer.cricketdartssim.domain

import kotlin.math.roundToInt

enum class TacticalActionType(val label: String) {
    CLOSE_TO_WIN("Close to Win"),
    CLOSE_DEFENSE("Shut Down Scorer"),
    POINT_PRESSURE("Point Pressure"),
    CATCH_UP_POINT("Out-Point Deficit"),
    OPEN_TARGET("Open / Advance")
}

data class TargetRecommendation(
    val target: CricketTarget,
    val aimRing: String,
    val actionType: TacticalActionType,
    val priorityScore: Double,
    val expectedMarksPerDart: Double,
    val expectedPointsPerDart: Double,
    val headline: String,
    val reasoning: String
)

data class StrategyAdvice(
    val primary: TargetRecommendation,
    val alternatives: List<TargetRecommendation>,
    val turnPlan: List<String>,
    val dynamicCushionTarget: Int,
    val mprCoachingNote: String,
    /** Every live target, best first (primary included). */
    val ranked: List<TargetRecommendation> = emptyList()
)

object ProStrategyEngine {

    fun recommendedCushion(
        opponentMpr: Double,
        myRemainingToClose: Int
    ): Int {
        if (myRemainingToClose <= 1) return 0
        val base = (16.0 + opponentMpr * 8.0).roundToInt()
        val multiplier = when {
            myRemainingToClose >= 5 -> 1.10
            myRemainingToClose >= 3 -> 1.0
            else -> 0.65
        }
        return ((base * multiplier) / 5.0).roundToInt() * 5
    }

    fun chooseTarget(
        state: CricketGameState,
        myMpr: Double,
        opponentMpr: Double,
        style: StrategyStyle = StrategyStyle.PRO_OPTIMAL
    ): CricketTarget {
        if (style == StrategyStyle.PRO_OPTIMAL) {
            return analyze(state, myMpr, opponentMpr).primary.target
        }

        val me = state.player
        val opp = state.opponent
        val liveTargets = CricketTarget.entries.filter { !state.isTargetDead(it) }
        if (liveTargets.isEmpty()) return CricketTarget.T20

        // Win-now check for all strategies
        val myUnclosed = CricketTarget.entries.filter { !me.isClosed(it) }
        if (myUnclosed.size == 1 && me.score >= opp.score) {
            return myUnclosed.first()
        }

        return when (style) {
            StrategyStyle.STRICT_CLOSER -> {
                myUnclosed.firstOrNull()
                    ?: liveTargets.firstOrNull { state.isScoringOpenForPlayer(it) }
                    ?: liveTargets.first()
            }
            StrategyStyle.AGGRESSIVE_POINTER -> {
                val openForMe = liveTargets.filter { state.isScoringOpenForPlayer(it) }
                if (openForMe.isNotEmpty() && me.score < opp.score + 200) {
                    openForMe.maxByOrNull { it.pointValue }!!
                } else {
                    myUnclosed.firstOrNull() ?: liveTargets.first()
                }
            }
            StrategyStyle.CONSERVATIVE -> {
                val openForMe = liveTargets.filter { state.isScoringOpenForPlayer(it) }
                if (me.score < opp.score) {
                    val oppOpen = liveTargets.filter { state.isScoringOpenForOpponent(it) }
                    oppOpen.maxByOrNull { it.pointValue }
                        ?: openForMe.maxByOrNull { it.pointValue }
                        ?: myUnclosed.first()
                } else if (openForMe.isNotEmpty() && me.score < opp.score + 40) {
                    openForMe.maxByOrNull { it.pointValue }!!
                } else {
                    myUnclosed.firstOrNull() ?: openForMe.maxByOrNull { it.pointValue } ?: liveTargets.first()
                }
            }
            StrategyStyle.PRO_OPTIMAL -> liveTargets.first()
        }
    }

    fun analyze(
        state: CricketGameState,
        myMpr: Double,
        opponentMpr: Double
    ): StrategyAdvice {
        val me = state.player
        val opp = state.opponent
        val dist = SkillProfile.forMpr(myMpr)
        val oppDist = SkillProfile.forMpr(opponentMpr)
        val bullMode = state.bullMode

        val myUnclosed = CricketTarget.entries.filter { !me.isClosed(it) }
        val cushion = recommendedCushion(opponentMpr, myUnclosed.size)
        val pointDiff = me.score - opp.score

        val liveTargets = CricketTarget.entries.filter { !state.isTargetDead(it) }
        val candidates = liveTargets.map { target ->
            scoreTarget(
                target = target,
                state = state,
                dist = dist,
                oppDist = oppDist,
                myMpr = myMpr,
                opponentMpr = opponentMpr,
                cushion = cushion,
                pointDiff = pointDiff,
                myUnclosedCount = myUnclosed.size,
                bullMode = bullMode
            )
        }.sortedByDescending { it.priorityScore }

        val primary = candidates.firstOrNull() ?: TargetRecommendation(
            target = CricketTarget.T20,
            aimRing = "Triple 20",
            actionType = TacticalActionType.OPEN_TARGET,
            priorityScore = 100.0,
            expectedMarksPerDart = dist.expectedMarksPerDart,
            expectedPointsPerDart = 0.0,
            headline = "Game Complete",
            reasoning = "All targets are closed."
        )

        val alternatives = candidates.drop(1).take(3)
        val turnPlan = buildTurnPlan(state, primary, alternatives, myMpr, cushion)
        val coachingNote = mprCoachingNote(myMpr, opponentMpr, state)

        return StrategyAdvice(
            primary = primary,
            alternatives = alternatives,
            turnPlan = turnPlan,
            dynamicCushionTarget = cushion,
            mprCoachingNote = coachingNote,
            ranked = candidates
        )
    }

    private fun scoreTarget(
        target: CricketTarget,
        state: CricketGameState,
        dist: ThrowDistribution,
        oppDist: ThrowDistribution,
        myMpr: Double,
        opponentMpr: Double,
        cushion: Int,
        pointDiff: Int,
        myUnclosedCount: Int,
        bullMode: BullMode
    ): TargetRecommendation {
        val me = state.player
        val opp = state.opponent
        val myMarks = me.marksOn(target)
        val oppMarks = opp.marksOn(target)
        val marksNeeded = (3 - myMarks).coerceAtLeast(0)
        val expMarks = dist.expectedMarksOn(target, bullMode)

        // Expected points per dart if pointing on this target
        val expPoints = if (me.isClosed(target) && !opp.isClosed(target)) {
            expMarks * target.pointValue
        } else if (!me.isClosed(target) && !opp.isClosed(target)) {
            // Overflow potential on 3-dart turn
            val overflowFactor = ((expMarks * state.dartsRemaining - marksNeeded) / state.dartsRemaining)
                .coerceAtLeast(0.0)
            overflowFactor * target.pointValue
        } else {
            0.0
        }

        val aimRing = when {
            target.isBull && bullMode == BullMode.FULL_BULL -> "Center Bull (50)"
            target.isBull -> "Double Bull (50)"
            myMpr < 1.60 -> "Fat Single ${target.shortLabel} (Safe)"
            else -> "Triple ${target.shortLabel}"
        }

        // 1. Immediate Win Condition
        if (myUnclosedCount == 1 && !me.isClosed(target) && pointDiff >= 0) {
            return TargetRecommendation(
                target = target,
                aimRing = aimRing,
                actionType = TacticalActionType.CLOSE_TO_WIN,
                priorityScore = 1000.0 + (4 - marksNeeded) * 10.0,
                expectedMarksPerDart = expMarks,
                expectedPointsPerDart = 0.0,
                headline = "Close ${target.label} to WIN",
                reasoning = "You lead by $pointDiff pts and only need $marksNeeded mark(s) on ${target.label} to end the leg."
            )
        }

        // 2. Trailing in Points (Deficit Mode)
        if (pointDiff < 0) {
            val deficit = -pointDiff
            // Opponent is scoring on this target
            if (opp.isClosed(target) && !me.isClosed(target)) {
                val oppThreat = oppDist.expectedMarksOn(target, bullMode) * target.pointValue
                val closeEaseBonus = (3 - marksNeeded) * 18.0
                val priority = 400.0 + oppThreat * 3.0 + closeEaseBonus + target.pointValue * 2.0
                return TargetRecommendation(
                    target = target,
                    aimRing = aimRing,
                    actionType = TacticalActionType.CLOSE_DEFENSE,
                    priorityScore = priority,
                    expectedMarksPerDart = expMarks,
                    expectedPointsPerDart = 0.0,
                    headline = "Shut Down ${target.label}s",
                    reasoning = "Down $deficit pts. Opponent has ${target.label}s open (~${"%.1f".format(oppThreat)} pts/dart threat). Close it ($marksNeeded left) to stop the bleeding."
                )
            }

            // We have an open scoring lane while behind
            if (me.isClosed(target) && !opp.isClosed(target)) {
                val canCatchInTurn = expPoints * state.dartsRemaining >= deficit * 0.7
                val highValueBoost = if (target.pointValue >= 18) 65.0 else 0.0
                val priority = 365.0 + expPoints * 4.8 + highValueBoost + if (canCatchInTurn) 60.0 else 0.0
                return TargetRecommendation(
                    target = target,
                    aimRing = aimRing,
                    actionType = TacticalActionType.CATCH_UP_POINT,
                    priorityScore = priority,
                    expectedMarksPerDart = expMarks,
                    expectedPointsPerDart = expPoints,
                    headline = "Score on ${target.label}s",
                    reasoning = "Down $deficit pts, but ${target.label} is your open lane (~${"%.1f".format(expPoints)} pts/dart). Erase the deficit before they close it."
                )
            }
        }

        // 3. Ahead or Tied & We Have an Open Scoring Target (Taylor / Krcmar Pointing Window)
        // Only spend darts pointing proactively on high-value lanes (20, 19, 18) when ahead in closed numbers and opp is far from closing
        if (me.isClosed(target) && !opp.isClosed(target)) {
            val closedRaceOk = me.closedCount() > opp.closedCount() && target.pointValue >= 18 && oppMarks <= 1
            val needMorePoints = pointDiff < cushion && closedRaceOk
            val oppCloseProximityPenalty = oppMarks * 15.0
            val priority = if (needMorePoints) {
                330.0 + expPoints * 4.5 + target.pointValue * 2.0 - oppCloseProximityPenalty
            } else {
                // Cushion reached or not a high-EV pointing window: prioritize closing remaining numbers
                140.0 + expPoints * 1.2
            }
            val reason = if (needMorePoints) {
                "Lead is $pointDiff pts (target cushion: $cushion vs ${MprLevels.format(opponentMpr)} MPR). Hammer ${target.label}s to build a commanding lead."
            } else {
                "You already hold a $pointDiff-pt cushion (goal: $cushion). Only point here if you want extra insurance."
            }
            return TargetRecommendation(
                target = target,
                aimRing = aimRing,
                actionType = TacticalActionType.POINT_PRESSURE,
                priorityScore = priority,
                expectedMarksPerDart = expMarks,
                expectedPointsPerDart = expPoints,
                headline = if (needMorePoints) "Point on ${target.label}s" else "Insurance on ${target.label}s",
                reasoning = reason
            )
        }

        // 4. Open / Advance Unclosed Target
        val effectiveOpenValue = when {
            !target.isBull -> target.pointValue
            bullMode == BullMode.FULL_BULL && myMpr >= 2.25 -> 18
            else -> 14 // Split Bull has lower expected marks/dart than 20..15
        }
        val valueScore = effectiveOpenValue * 3.0
        val progressBonus = myMarks * 35.0
        val oppThreatBonus = if (opp.isClosed(target)) 20.0 else oppMarks * 6.0
        val priority = 200.0 + valueScore + progressBonus + oppThreatBonus + expMarks * 20.0

        val statusDesc = when {
            opp.isClosed(target) -> "Opponent already closed ${target.label} — close it ($marksNeeded left) to neutralize."
            myMarks > 0 -> "You have $myMarks/3 on ${target.label} ($marksNeeded to close). Finish it and gain initiative."
            else -> "Highest-value live target (${target.pointValue} pts). Open it to dictate the pace."
        }

        return TargetRecommendation(
            target = target,
            aimRing = aimRing,
            actionType = TacticalActionType.OPEN_TARGET,
            priorityScore = priority,
            expectedMarksPerDart = expMarks,
            expectedPointsPerDart = expPoints,
            headline = if (myMarks == 0) "Open ${target.label}s" else "Close ${target.label}s ($marksNeeded left)",
            reasoning = statusDesc
        )
    }

    private fun buildTurnPlan(
        state: CricketGameState,
        primary: TargetRecommendation,
        alternatives: List<TargetRecommendation>,
        myMpr: Double,
        cushion: Int
    ): List<String> {
        val plan = mutableListOf<String>()
        val darts = state.dartsRemaining
        val target = primary.target
        val needed = state.player.marksNeeded(target)

        if (primary.actionType == TacticalActionType.POINT_PRESSURE ||
            primary.actionType == TacticalActionType.CATCH_UP_POINT
        ) {
            plan.add("All $darts dart(s): Stay on ${primary.aimRing} until you reach ~$cushion+ pt lead.")
            alternatives.firstOrNull()?.let { next ->
                plan.add("Pivot trigger: If opponent is nearly closed or lead exceeds $cushion, switch to ${next.target.label}.")
            }
            return plan
        }

        if (needed in 1..darts) {
            plan.add("Dart 1${if (needed > 1) "-$needed" else ""}: Aim ${primary.aimRing} to close ${target.label} ($needed mark${if (needed > 1) "s" else ""} needed).")
            val leftover = darts - needed
            if (leftover > 0) {
                if (!state.opponent.isClosed(target) && state.pointDiff < cushion) {
                    plan.add("Remaining $leftover dart(s): Stay on ${target.label} to bank points while opponent is open.")
                } else {
                    val next = alternatives.firstOrNull()
                    if (next != null) {
                        plan.add("3rd-Dart Rule: Once ${target.label} closes, immediately shift to ${next.target.label} (${next.headline}).")
                    }
                }
            }
        } else {
            plan.add("All $darts dart(s): Focus on ${primary.aimRing} to chip away at ${target.label} ($needed marks needed).")
        }

        if (myMpr <= 1.50 && target == CricketTarget.T20) {
            plan.add("Low-MPR Tip: Aim center of the fat single 20 wedge — avoiding stray 5s/1s beats forcing triples.")
        }

        return plan
    }

    private fun mprCoachingNote(
        myMpr: Double,
        opponentMpr: Double,
        state: CricketGameState
    ): String {
        val gap = myMpr - opponentMpr
        return when {
            myMpr < 1.75 ->
                "At ${MprLevels.format(myMpr)} MPR, consistency on single beds wins. Don't chase points past a 45-pt lead; close out cleanly."
            myMpr < 2.75 ->
                "At ${MprLevels.format(myMpr)} MPR, use your 3rd dart to start the next number whenever a bed closes, and guard against 2-mark swings."
            myMpr < 3.75 ->
                "At ${MprLevels.format(myMpr)} MPR, you can reliably punish unclosed numbers. Build a ${recommendedCushion(opponentMpr, 4)}-pt cushion early before locking down."
            else ->
                if (gap >= 0.5) {
                    "World-class tempo (${MprLevels.format(myMpr)} vs ${MprLevels.format(opponentMpr)} MPR): seize 20/19 initiative immediately and suffocate their scoring lanes."
                } else {
                    "Elite shootout (${MprLevels.format(myMpr)} MPR): every missed triple is punished. Keep a ${recommendedCushion(opponentMpr, 4)}+ pt buffer and leverage ${state.bullMode.label}."
                }
        }
    }
}
