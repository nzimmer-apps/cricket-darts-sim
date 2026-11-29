package com.nzimmer.cricketdartssim.domain

import kotlin.random.Random

data class DartOutcome(
    val target: CricketTarget,
    val marks: Int, // 0 = miss, 1 = single/outer bull, 2 = double/inner bull, 3 = triple
    val ringLabel: String
)

data class ThrowDistribution(
    val mpr: Double,
    val pTriple: Double,
    val pDouble: Double,
    val pSingle: Double,
    val pMiss: Double,
    val pInnerBull: Double,
    val pOuterBull: Double
) {
    val expectedMarksPerDart: Double
        get() = 3.0 * pTriple + 2.0 * pDouble + pSingle

    fun expectedMarksOn(target: CricketTarget, bullMode: BullMode): Double {
        return if (target.isBull) {
            when (bullMode) {
                BullMode.SPLIT_BULL -> 2.0 * pInnerBull + 1.0 * pOuterBull
                BullMode.FULL_BULL -> 2.0 * (pInnerBull + pOuterBull)
            }
        } else {
            expectedMarksPerDart
        }
    }

    fun sampleThrow(target: CricketTarget, bullMode: BullMode, rng: Random): DartOutcome {
        val r = rng.nextDouble()
        if (target.isBull) {
            return when (bullMode) {
                BullMode.SPLIT_BULL -> when {
                    r < pInnerBull -> DartOutcome(target, 2, "DBull (50)")
                    r < pInnerBull + pOuterBull -> DartOutcome(target, 1, "SBull (25)")
                    else -> DartOutcome(target, 0, "Miss")
                }
                BullMode.FULL_BULL -> {
                    val pAnyBull = pInnerBull + pOuterBull
                    if (r < pAnyBull) DartOutcome(target, 2, "Full Bull (50)")
                    else DartOutcome(target, 0, "Miss")
                }
            }
        }

        return when {
            r < pTriple -> DartOutcome(target, 3, "T${target.shortLabel}")
            r < pTriple + pDouble -> DartOutcome(target, 2, "D${target.shortLabel}")
            r < pTriple + pDouble + pSingle -> DartOutcome(target, 1, "S${target.shortLabel}")
            else -> DartOutcome(target, 0, "Miss")
        }
    }
}

object SkillProfile {
    fun forMpr(mpr: Double): ThrowDistribution {
        val clamped = mpr.coerceIn(1.0, 5.0)
        val t = (clamped - 1.0) / 4.0 // 0.0 at 1.00 MPR, 1.0 at 5.00 MPR
        val targetMpd = clamped / 3.0

        // Smooth realistic curve for triple & double rates in soft-tip cricket
        val pTriple = 0.015 + 0.345 * (t * t * 0.65 + t * 0.35)
        val pDouble = 0.030 + 0.075 * t
        val pSingle = (targetMpd - 3.0 * pTriple - 2.0 * pDouble).coerceIn(0.05, 0.70)
        val pMiss = (1.0 - pTriple - pDouble - pSingle).coerceAtLeast(0.0)

        // Bullseye probabilities (soft-tip 15.5" board)
        val pInnerBull = (0.04 + 0.26 * (t * t * 0.5 + t * 0.5)).coerceIn(0.02, 0.35)
        val pOuterBull = (0.14 + 0.32 * t).coerceIn(0.10, 0.50)

        return ThrowDistribution(
            mpr = clamped,
            pTriple = pTriple,
            pDouble = pDouble,
            pSingle = pSingle,
            pMiss = pMiss,
            pInnerBull = pInnerBull,
            pOuterBull = pOuterBull
        )
    }
}
