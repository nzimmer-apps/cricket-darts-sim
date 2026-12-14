package com.nzimmer.cricketdartssim.domain

import kotlin.math.roundToInt

/** "Find my MPR" solo test: throw [ROUNDS] rounds at cricket numbers and log the marks hit each round. */
object MprTest {
    const val ROUNDS = 7
    const val MAX_MARKS_PER_ROUND = 9 // three triples

    /** Marks per round averaged over the rounds logged so far (0.0 if none). */
    fun mpr(rounds: List<Int>): Double = if (rounds.isEmpty()) 0.0 else rounds.sum().toDouble() / rounds.size

    /** The nearest MPR level the coach and bot support: 0.25 steps, 1.00–5.00. */
    fun toLevel(mpr: Double): Double = ((mpr * 4).roundToInt() / 4.0).coerceIn(1.0, 5.0)
}
