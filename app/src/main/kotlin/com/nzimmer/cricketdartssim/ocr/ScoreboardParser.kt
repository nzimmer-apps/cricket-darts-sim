package com.nzimmer.cricketdartssim.ocr

import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.PlayerBoardState
import kotlin.math.abs
import kotlin.math.max

/** One piece of text found in a photo: its center and height in pixels. */
data class OcrToken(val text: String, val cx: Int, val cy: Int, val height: Int)

/** Marks read for one number's row. */
data class ScannedRow(val playerMarks: Int, val opponentMarks: Int)

/** What a photo scan found. Rows and scores that could not be read are left out instead of guessed as 0. */
data class ScoreboardScan(
    val rows: Map<CricketTarget, ScannedRow> = emptyMap(),
    val playerScore: Int? = null,
    val opponentScore: Int? = null,
    val rawText: String = ""
) {
    /** True when the photo looked like a Cricket board (its numbers lined up in a column). */
    val foundBoard: Boolean get() = rows.isNotEmpty()

    /**
     * Puts the scan onto [current]. Only what was read is changed: missed rows and scores, darts left and bull
     * mode stay as they were, so a bad photo never erases a board that was tapped in.
     */
    fun applyTo(current: CricketGameState): CricketGameState {
        if (!foundBoard) return current
        fun PlayerBoardState.scanned(score: Int?, marks: (ScannedRow) -> Int) = copy(
            marks = this.marks + rows.mapValues { marks(it.value) },
            score = score ?: this.score
        )
        return current.copy(
            player = current.player.scanned(playerScore) { it.playerMarks },
            opponent = current.opponent.scanned(opponentScore) { it.opponentMarks }
        )
    }

    fun summary(): String {
        if (rawText.isBlank()) return "No text found in the photo. Your board was not changed."
        if (!foundBoard) return "Couldn't line up the Cricket numbers in that photo. Your board was not changed."
        val kept = buildList {
            val missed = CricketTarget.entries.filter { it !in rows }
            if (missed.isNotEmpty()) add("rows " + missed.joinToString(", ") { it.label })
            if (playerScore == null) add("your score")
            if (opponentScore == null) add("opponent score")
        }
        val read = "Read ${rows.size} of 7 rows."
        return if (kept.isEmpty()) "$read Check the marks and scores below."
        else "$read Not read, so left as they were: ${kept.joinToString("; ")}. Check the board below."
    }
}

/**
 * Turns text positions into a Cricket board. No Android types, so it can be unit tested.
 * Distances come from the spacing between the detected numbers, so photo size doesn't matter.
 */
object ScoreboardParser {

    /** One lone "20" could be a score, so at least two numbers must line up before a photo counts as a board. */
    private const val MIN_LABELS = 2

    fun parse(tokens: List<OcrToken>, rawText: String = tokens.joinToString(" ") { it.text }): ScoreboardScan {
        val labels = findLabelColumn(tokens)
        if (labels.size < MIN_LABELS) return ScoreboardScan(rawText = rawText)

        val columnX = labels.values.map { it.cx }.sorted()[labels.size / 2]
        val rowTolerance = rowSpacing(labels) * 0.45
        val others = tokens.filter { t -> labels.values.none { it === t } }

        val rows = labels.mapValues { (_, label) ->
            val inRow = others.filter { abs(it.cy - label.cy) <= rowTolerance }
            ScannedRow(
                playerMarks = inRow.filter { it.cx < label.cx }.maxOfOrNull { marksIn(it.text) } ?: 0,
                opponentMarks = inRow.filter { it.cx > label.cx }.maxOfOrNull { marksIn(it.text) } ?: 0
            )
        }

        // Scores: the biggest number on each side. A single digit beside a label is a mark, not a score.
        val scores = others.mapNotNull { t ->
            val n = t.text.trim().toIntOrNull()?.takeIf { it in 0..1500 } ?: return@mapNotNull null
            val besideLabel = labels.values.any { abs(it.cy - t.cy) <= rowTolerance }
            if (n < 10 && besideLabel) null else t to n
        }.sortedByDescending { it.first.height }

        return ScoreboardScan(
            rows = rows,
            playerScore = scores.firstOrNull { it.first.cx < columnX }?.second,
            opponentScore = scores.firstOrNull { it.first.cx > columnX }?.second,
            rawText = rawText
        )
    }

    /** The column with the most different Cricket numbers in it. */
    private fun findLabelColumn(tokens: List<OcrToken>): Map<CricketTarget, OcrToken> {
        val candidates = tokens.mapNotNull { t -> targetFor(t.text)?.let { it to t } }
        return candidates.map { (_, seed) ->
            val width = max(seed.height, 1) * 1.5
            candidates.filter { abs(it.second.cx - seed.cx) <= width }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, same) -> same.minBy { abs(it.cx - seed.cx) } }
        }.maxByOrNull { it.size } ?: emptyMap()
    }

    /** Typical distance between neighboring rows, allowing for numbers that were not read. */
    private fun rowSpacing(labels: Map<CricketTarget, OcrToken>): Double {
        val sorted = labels.entries.sortedBy { it.key.orderIndex }
        val gaps = sorted.zipWithNext { a, b ->
            abs(b.value.cy - a.value.cy).toDouble() / (b.key.orderIndex - a.key.orderIndex)
        }.sorted()
        return gaps[gaps.size / 2]
    }

    private fun targetFor(text: String): CricketTarget? = when (text.trim().uppercase()) {
        "20" -> CricketTarget.T20
        "19" -> CricketTarget.T19
        "18" -> CricketTarget.T18
        "17" -> CricketTarget.T17
        "16" -> CricketTarget.T16
        "15" -> CricketTarget.T15
        "B", "BULL", "25", "DB" -> CricketTarget.BULL
        else -> null
    }

    /** Marks shown by one token. Names and scores (such as "BOB" or "120") are not marks. */
    private fun marksIn(text: String): Int {
        val t = text.trim().uppercase()
        return when {
            t.isEmpty() || (t.length > 1 && t.all { it.isDigit() }) -> 0
            t == "CLOSED" -> 3
            !t.all { it in "⊗●O03X2/\\|I1" } -> 0
            t.any { it in "⊗●O03" } -> 3
            t.any { it in "X2" } -> 2
            else -> 1
        }
    }
}
