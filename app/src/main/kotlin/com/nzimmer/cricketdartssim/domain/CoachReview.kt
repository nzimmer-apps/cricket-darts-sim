package com.nzimmer.cricketdartssim.domain

/** One player dart in a bot match: where you aimed vs. what the Pro Coach recommended. */
data class CoachDartRecord(
    val round: Int,
    val dartNumber: Int,
    val aimed: CricketTarget,
    val recommended: CricketTarget,
    val recommendedRing: String,
    val reasoning: String,
    /** How much higher the coach rated its pick than yours (0 when you followed it). */
    val priorityGap: Double
) {
    val followed: Boolean get() = aimed == recommended
}

data class CoachReview(
    val dartsRecorded: Int,
    val dartsFollowed: Int,
    val biggestDeviations: List<CoachDartRecord>
) {
    val followedPercent: Int
        get() = if (dartsRecorded == 0) 0 else Math.round(dartsFollowed * 100.0 / dartsRecorded).toInt()
}

object CoachReviewer {
    fun record(advice: StrategyAdvice, aimed: CricketTarget, round: Int, dartNumber: Int): CoachDartRecord {
        val primary = advice.primary
        val aimedScore = advice.ranked.firstOrNull { it.target == aimed }?.priorityScore ?: 0.0
        return CoachDartRecord(
            round = round,
            dartNumber = dartNumber,
            aimed = aimed,
            recommended = primary.target,
            recommendedRing = primary.aimRing,
            reasoning = primary.reasoning,
            priorityGap = if (aimed == primary.target) 0.0 else (primary.priorityScore - aimedScore).coerceAtLeast(0.0)
        )
    }

    fun review(records: List<CoachDartRecord>, maxDeviations: Int = 3): CoachReview = CoachReview(
        dartsRecorded = records.size,
        dartsFollowed = records.count { it.followed },
        biggestDeviations = records.filterNot { it.followed }
            .sortedByDescending { it.priorityGap }
            .take(maxDeviations)
    )
}
