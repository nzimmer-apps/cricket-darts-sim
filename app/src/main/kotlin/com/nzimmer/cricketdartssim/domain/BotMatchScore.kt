package com.nzimmer.cricketdartssim.domain

/**
 * Length of a VS Bot match and the legs won before the current one.
 * The current leg isn't counted here until the next leg starts, so undoing a winning dart needs no extra work.
 */
data class BotMatchScore(
    val bestOf: Int = 1,
    val playerLegs: Int = 0,
    val botLegs: Int = 0
) {
    val isMatch: Boolean get() = bestOf > 1
    val legsToWin: Int get() = bestOf / 2 + 1
    val legNumber: Int get() = playerLegs + botLegs + 1

    /** You throw first in odd legs, the bot in even ones. */
    val botThrowsFirst: Boolean get() = legNumber % 2 == 0
    val matchWinner: PlayerSide?
        get() = when {
            playerLegs >= legsToWin -> PlayerSide.PLAYER
            botLegs >= legsToWin -> PlayerSide.OPPONENT
            else -> null
        }

    fun plusLeg(winner: PlayerSide?): BotMatchScore = when (winner) {
        PlayerSide.PLAYER -> copy(playerLegs = playerLegs + 1)
        PlayerSide.OPPONENT -> copy(botLegs = botLegs + 1)
        null -> this
    }

    companion object {
        val LENGTHS = listOf(1, 3, 5)

        /** A single leg when the saved numbers can't be a match in progress. */
        fun orDefault(bestOf: Int?, playerLegs: Int?, botLegs: Int?): BotMatchScore {
            if (bestOf !in LENGTHS || playerLegs == null || botLegs == null || playerLegs < 0 || botLegs < 0) return BotMatchScore()
            return BotMatchScore(bestOf!!, playerLegs, botLegs).takeIf { it.matchWinner == null } ?: BotMatchScore()
        }
    }
}
