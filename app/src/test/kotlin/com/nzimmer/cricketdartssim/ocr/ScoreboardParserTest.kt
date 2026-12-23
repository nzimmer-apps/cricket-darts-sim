package com.nzimmer.cricketdartssim.ocr

import com.google.android.gms.tasks.Tasks
import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.PlayerBoardState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ScoreboardParserTest {

    private val labels = listOf("20", "19", "18", "17", "16", "15", "BULL")

    /** A board with rows 100 px apart and the numbers at x = 500, scaled by [scale]. */
    private fun board(vararg extra: OcrToken, scale: Double = 1.0, rows: List<String> = labels): List<OcrToken> {
        val column = rows.map { OcrToken(it, 500, 300 + 100 * labels.indexOf(it), 40) }
        return (extra.toList() + column).map {
            OcrToken(it.text, (it.cx * scale).toInt(), (it.cy * scale).toInt(), (it.height * scale).toInt())
        }
    }

    private val myBoard = CricketGameState(
        player = PlayerBoardState(score = 85).withMarksSet(CricketTarget.T20, 3).withMarksSet(CricketTarget.T17, 2),
        opponent = PlayerBoardState(score = 40).withMarksSet(CricketTarget.T19, 1),
        dartsRemaining = 1,
        bullMode = BullMode.FULL_BULL
    )

    @Test
    fun readsMarksAndScoresAtAnyPhotoSize() {
        for (scale in listOf(0.2, 1.0, 4.0)) {
            val scan = ScoreboardParser.parse(
                board(
                    OcrToken("120", 200, 100, 80), OcrToken("57", 800, 100, 80),
                    OcrToken("O", 200, 305, 40), OcrToken("X", 800, 395, 40), OcrToken("/", 200, 510, 40),
                    scale = scale
                )
            )
            assertEquals("scale $scale", 7, scan.rows.size)
            assertEquals(ScannedRow(3, 0), scan.rows[CricketTarget.T20])
            assertEquals(ScannedRow(0, 2), scan.rows[CricketTarget.T19])
            assertEquals(ScannedRow(1, 0), scan.rows[CricketTarget.T18])
            assertEquals(120, scan.playerScore)
            assertEquals(57, scan.opponentScore)
        }
    }

    @Test
    fun scoreOrNameOnARowIsNotAMark() {
        val scan = ScoreboardParser.parse(board(OcrToken("120", 200, 300, 40), OcrToken("BOB", 800, 400, 40)))
        assertEquals(ScannedRow(0, 0), scan.rows[CricketTarget.T20])
        assertEquals(ScannedRow(0, 0), scan.rows[CricketTarget.T19])
    }

    @Test
    fun scoreOfTwentyIsNotTakenAsTheRowLabel() {
        // The "20" score comes first in the text, above and left of the real number column.
        val scan = ScoreboardParser.parse(board(OcrToken("20", 200, 100, 80), OcrToken("X", 200, 300, 40)))
        assertEquals(20, scan.playerScore)
        assertEquals(ScannedRow(2, 0), scan.rows[CricketTarget.T20])
    }

    @Test
    fun missedNumbersDontStretchTheRows() {
        // Only 20 and 16 were read: rows are still about 100 px tall, so the X beside 19 belongs to neither.
        val scan = ScoreboardParser.parse(board(OcrToken("X", 200, 400, 40), rows = listOf("20", "16")))
        assertEquals(ScannedRow(0, 0), scan.rows[CricketTarget.T20])
        assertEquals(setOf(CricketTarget.T20, CricketTarget.T16), scan.rows.keys)
    }

    @Test
    fun scanThatFindsNothingKeepsTheBoard() {
        val blank = ScoreboardParser.parse(emptyList())
        val unrelated = ScoreboardParser.parse(listOf(OcrToken("MENU", 100, 100, 40), OcrToken("20", 300, 100, 40)))
        for (scan in listOf(blank, unrelated)) {
            assertFalse(scan.foundBoard)
            assertSame(myBoard, scan.applyTo(myBoard))
            assertTrue(scan.summary().contains("not changed"))
        }
    }

    @Test
    fun partialScanKeepsWhatItCouldNotRead() {
        val scan = ScoreboardParser.parse(board(OcrToken("X", 200, 300, 40), rows = listOf("20", "19")))
        val updated = scan.applyTo(myBoard)
        assertEquals(2, updated.player.marksOn(CricketTarget.T20))
        assertEquals(2, updated.player.marksOn(CricketTarget.T17)) // row not read
        assertNull(scan.playerScore)
        assertEquals(85, updated.player.score)
        assertEquals(1, updated.dartsRemaining)
        assertEquals(BullMode.FULL_BULL, updated.bullMode)
        assertTrue(scan.summary().contains("17"))
    }

    @Test
    fun largePhotosAreShrunk() {
        assertEquals(1, sampleSizeFor(1080, 1920))
        assertEquals(2, sampleSizeFor(4000, 3000))
        assertEquals(4, sampleSizeFor(6120, 8160)) // 50 megapixels
        for (side in 1..20_000 step 37) assertTrue(side / sampleSizeFor(side, side / 2 + 1) < 4000)
    }

    @Test
    fun failedRecognitionIsThrownToTheCaller() = runTest {
        val failed = Tasks.forException<String>(IOException("model unavailable"))
        val caught = runCatching { failed.awaitResult() }.exceptionOrNull()
        assertTrue("$caught", caught is IOException && caught.message == "model unavailable")
        assertEquals("ok", Tasks.forResult("ok").awaitResult())
    }
}
