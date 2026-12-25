package com.nzimmer.cricketdartssim.data

import android.content.SharedPreferences
import com.nzimmer.cricketdartssim.domain.BotMatchScore
import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.CoachDartRecord
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.PlayerBoardState

/** A VS Bot leg in progress, and the match it belongs to. Undo history is not kept. */
data class SavedMatch(
    val gameState: CricketGameState,
    val selectedTarget: CricketTarget,
    val playerDartsThrown: Int,
    val playerMarksTotal: Int,
    val turnLog: List<String>,
    val coachRecords: List<CoachDartRecord>,
    val score: BotMatchScore = BotMatchScore()
)

/** Keeps the Advisor board and the current VS Bot leg, so they survive Android closing the app. */
class MatchStore(private val prefs: SharedPreferences) {

    fun loadBoard(bullMode: BullMode): CricketGameState? = decodeBoard(prefs.getString(BOARD, null), bullMode)
    fun saveBoard(state: CricketGameState) = prefs.edit().putString(BOARD, encodeBoard(state)).apply()

    fun loadMatch(bullMode: BullMode): SavedMatch? = decodeMatch(prefs.getString(MATCH, null), bullMode)
    fun saveMatch(match: SavedMatch) = prefs.edit().putString(MATCH, encodeMatch(match)).apply()

    companion object {
        private const val BOARD = "advisorBoard"
        private const val MATCH = "botMatch"

        /** your marks | your score | opponent marks | opponent score | darts left | round. Marks are 20 down to bull. */
        fun encodeBoard(g: CricketGameState): String {
            fun marks(b: PlayerBoardState) = CricketTarget.entries.joinToString("") { b.marksOn(it).toString() }
            return listOf(marks(g.player), g.player.score, marks(g.opponent), g.opponent.score, g.dartsRemaining, g.round)
                .joinToString("|")
        }

        /** Null when nothing usable was saved, so the app starts with an empty board. */
        fun decodeBoard(text: String?, bullMode: BullMode): CricketGameState? {
            val f = text?.split("|")?.takeIf { it.size == 6 } ?: return null
            fun board(marks: String, score: String): PlayerBoardState? {
                if (marks.length != CricketTarget.entries.size || marks.any { it !in '0'..'3' }) return null
                val points = score.toIntOrNull()?.takeIf { it >= 0 } ?: return null
                return PlayerBoardState(CricketTarget.entries.associateWith { marks[it.ordinal].digitToInt() }, points)
            }
            return CricketGameState(
                player = board(f[0], f[1]) ?: return null,
                opponent = board(f[2], f[3]) ?: return null,
                dartsRemaining = f[4].toIntOrNull()?.takeIf { it in 1..3 } ?: return null,
                round = f[5].toIntOrNull()?.takeIf { it >= 1 } ?: return null,
                bullMode = bullMode
            )
        }

        /** Line 1 is the board, line 2 the counters, then one line per feed entry (L) and coach record (C). */
        fun encodeMatch(m: SavedMatch): String = buildList {
            add(encodeBoard(m.gameState))
            add("${m.selectedTarget.name}|${m.playerDartsThrown}|${m.playerMarksTotal}|${m.score.bestOf}|${m.score.playerLegs}|${m.score.botLegs}")
            m.turnLog.forEach { add("L\t$it") }
            m.coachRecords.forEach {
                add("C\t${it.round}\t${it.dartNumber}\t${it.aimed}\t${it.recommended}\t${it.priorityGap}\t${it.recommendedRing}\t${it.reasoning}")
            }
        }.joinToString("\n")

        fun decodeMatch(text: String?, bullMode: BullMode): SavedMatch? = try {
            val lines = text.orEmpty().split("\n")
            decodeBoard(lines[0], bullMode)?.let { board ->
                val counters = lines[1].split("|")
                val (target, darts, marks) = counters
                val legs = counters.drop(3).map { it.toIntOrNull() }   // missing in saves from before match play
                val rest = lines.drop(2).map { it.split("\t") }
                SavedMatch(
                    gameState = board,
                    selectedTarget = CricketTarget.valueOf(target),
                    playerDartsThrown = darts.toInt(),
                    playerMarksTotal = marks.toInt(),
                    turnLog = rest.filter { it[0] == "L" }.map { it[1] },
                    coachRecords = rest.filter { it[0] == "C" }.map {
                        CoachDartRecord(
                            round = it[1].toInt(),
                            dartNumber = it[2].toInt(),
                            aimed = CricketTarget.valueOf(it[3]),
                            recommended = CricketTarget.valueOf(it[4]),
                            priorityGap = it[5].toDouble(),
                            recommendedRing = it[6],
                            reasoning = it[7]
                        )
                    },
                    score = BotMatchScore.orDefault(legs.getOrNull(0), legs.getOrNull(1), legs.getOrNull(2))
                )
            }
        } catch (_: IllegalArgumentException) { // a number or target name that doesn't parse
            null
        } catch (_: IndexOutOfBoundsException) { // a missing field
            null
        }
    }
}
