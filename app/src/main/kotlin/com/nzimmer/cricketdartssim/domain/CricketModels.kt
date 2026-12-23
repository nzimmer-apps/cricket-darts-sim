package com.nzimmer.cricketdartssim.domain

enum class CricketTarget(
    val label: String,
    val shortLabel: String,
    val pointValue: Int,
    val orderIndex: Int
) {
    T20("20", "20", 20, 0),
    T19("19", "19", 19, 1),
    T18("18", "18", 18, 2),
    T17("17", "17", 17, 3),
    T16("16", "16", 16, 4),
    T15("15", "15", 15, 5),
    BULL("Bull", "B", 25, 6);

    val isBull: Boolean get() = this == BULL
}

enum class BullMode(val label: String, val description: String) {
    SPLIT_BULL("Split Bull (25/50)", "Outer bull = 1 mark (25 pts), Inner bull = 2 marks (50 pts)"),
    FULL_BULL("Full Bull (50/50)", "Entire bull = 2 marks (50 pts), common in soft-tip leagues");

    /** The marks one dart at [target] can score, smallest first. Full Bull has no 1-mark (25) bull. */
    fun hitOptions(target: CricketTarget): List<Int> = when {
        !target.isBull -> listOf(1, 2, 3)
        this == FULL_BULL -> listOf(2)
        else -> listOf(1, 2)
    }
}

enum class PlayerSide {
    PLAYER, OPPONENT
}

enum class StrategyStyle(val label: String, val description: String) {
    PRO_OPTIMAL("Pro Optimal (Taylor / Krcmar)", "Dynamic point cushion scaled to opponent MPR, ruthless deficit defense, and 3rd-dart efficiency"),
    AGGRESSIVE_POINTER("Aggressive Pointer", "Piles on heavy points whenever a number is open before closing down"),
    STRICT_CLOSER("Strict Closer", "Closes 20 down to Bull in order before pointing"),
    CONSERVATIVE("Conservative (40-pt Cap)", "Builds a modest 40-point lead then locks down all numbers")
}

data class PlayerBoardState(
    val marks: Map<CricketTarget, Int> = CricketTarget.entries.associateWith { 0 },
    val score: Int = 0
) {
    fun marksOn(target: CricketTarget): Int = marks[target] ?: 0
    fun isClosed(target: CricketTarget): Boolean = marksOn(target) >= 3
    fun marksNeeded(target: CricketTarget): Int = (3 - marksOn(target)).coerceAtLeast(0)
    fun allClosed(): Boolean = CricketTarget.entries.all { isClosed(it) }
    fun closedCount(): Int = CricketTarget.entries.count { isClosed(it) }

    fun applyHit(
        target: CricketTarget,
        addedMarks: Int,
        opponent: PlayerBoardState,
        bullMode: BullMode
    ): PlayerBoardState {
        if (addedMarks <= 0) return this
        val current = marksOn(target)
        val newMarks = (current + addedMarks).coerceAtMost(3)
        val overflowMarks = (current + addedMarks - 3).coerceAtLeast(0)

        val pointsPerMark = when {
            !target.isBull -> target.pointValue
            bullMode == BullMode.FULL_BULL -> 25 // 2 marks = 50 pts total
            else -> 25
        }

        val addedPoints = if (!opponent.isClosed(target) && overflowMarks > 0) {
            overflowMarks * pointsPerMark
        } else {
            0
        }

        return copy(
            marks = marks + (target to newMarks),
            score = score + addedPoints
        )
    }

    fun withMarksSet(target: CricketTarget, count: Int): PlayerBoardState {
        return copy(marks = marks + (target to count.coerceIn(0, 3)))
    }
}

data class CricketGameState(
    val player: PlayerBoardState = PlayerBoardState(),
    val opponent: PlayerBoardState = PlayerBoardState(),
    val currentTurn: PlayerSide = PlayerSide.PLAYER,
    val dartsRemaining: Int = 3,
    val round: Int = 1,
    val bullMode: BullMode = BullMode.SPLIT_BULL
) {
    val pointDiff: Int get() = player.score - opponent.score

    val isGameOver: Boolean
        get() = (player.allClosed() && player.score >= opponent.score) ||
            (opponent.allClosed() && opponent.score >= player.score)

    val winner: PlayerSide?
        get() = when {
            player.allClosed() && player.score >= opponent.score -> PlayerSide.PLAYER
            opponent.allClosed() && opponent.score >= player.score -> PlayerSide.OPPONENT
            else -> null
        }

    fun isTargetDead(target: CricketTarget): Boolean =
        player.isClosed(target) && opponent.isClosed(target)

    fun isScoringOpenForPlayer(target: CricketTarget): Boolean =
        player.isClosed(target) && !opponent.isClosed(target)

    fun isScoringOpenForOpponent(target: CricketTarget): Boolean =
        opponent.isClosed(target) && !player.isClosed(target)
}

object MprLevels {
    val ALL: List<Double> = (4..20).map { it * 0.25 } // 1.00 to 5.00 in 0.25 increments

    fun format(mpr: Double): String = String.format("%.2f", mpr)

    fun tierLabel(mpr: Double): String = when {
        mpr < 1.50 -> "Developing League"
        mpr < 2.25 -> "Intermediate Soft-Tip"
        mpr < 3.00 -> "Advanced / Top Local"
        mpr < 3.75 -> "Regional Master"
        mpr < 4.50 -> "National Pro"
        else -> "World Champion Tier"
    }
}
