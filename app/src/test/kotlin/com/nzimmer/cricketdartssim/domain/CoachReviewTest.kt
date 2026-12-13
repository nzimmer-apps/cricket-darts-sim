package com.nzimmer.cricketdartssim.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachReviewTest {
    private val advice = ProStrategyEngine.analyze(CricketGameState(), 2.5, 2.5)

    @Test
    fun followingCoach_hasNoGap() {
        val rec = CoachReviewer.record(advice, advice.primary.target, round = 1, dartNumber = 1)
        assertTrue(rec.followed)
        assertEquals(0.0, rec.priorityGap, 0.0)
    }

    @Test
    fun review_countsFollowedAndRanksBiggestDeviations() {
        val worst = advice.ranked.last().target
        val records = listOf(
            CoachReviewer.record(advice, advice.primary.target, 1, 1),
            CoachReviewer.record(advice, advice.ranked[1].target, 1, 2),
            CoachReviewer.record(advice, worst, 1, 3),
            CoachReviewer.record(advice, advice.primary.target, 2, 1)
        )
        val review = CoachReviewer.review(records)
        assertEquals(4, review.dartsRecorded)
        assertEquals(2, review.dartsFollowed)
        assertEquals(50, review.followedPercent)
        assertEquals(2, review.biggestDeviations.size)
        assertEquals(worst, review.biggestDeviations.first().aimed)
        assertEquals(advice.primary.reasoning, review.biggestDeviations.first().reasoning)
    }

    @Test
    fun review_keepsAtMostThreeDeviations() {
        val off = advice.ranked[1].target
        val records = (1..5).map { CoachReviewer.record(advice, off, it, 1) }
        assertEquals(3, CoachReviewer.review(records).biggestDeviations.size)
        assertEquals(0, CoachReviewer.review(records).followedPercent)
    }
}
