package com.nzimmer.cricketdartssim.data

import com.nzimmer.cricketdartssim.domain.BotMatchScore
import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.CoachReviewer
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.PlayerBoardState
import com.nzimmer.cricketdartssim.domain.ProStrategyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchStoreTest {

    private val board = CricketGameState(
        player = PlayerBoardState(score = 85).withMarksSet(CricketTarget.T20, 3).withMarksSet(CricketTarget.BULL, 1),
        opponent = PlayerBoardState(score = 40).withMarksSet(CricketTarget.T19, 2),
        dartsRemaining = 2,
        round = 6,
        bullMode = BullMode.FULL_BULL
    )

    private val match = SavedMatch(
        gameState = board,
        selectedTarget = CricketTarget.T18,
        playerDartsThrown = 16,
        playerMarksTotal = 21,
        turnLog = listOf("You: T20 (Score: 85)", "Bot (2.50): S19, Miss, S19 -> 40 pts"),
        coachRecords = listOf(CricketTarget.T18, CricketTarget.T15).map {
            CoachReviewer.record(ProStrategyEngine.analyze(board, 2.5, 2.5), it, 6, 2)
        },
        score = BotMatchScore(bestOf = 5, playerLegs = 2, botLegs = 1)
    )

    @Test
    fun boardComesBackAsSaved() {
        assertEquals(board, MatchStore.decodeBoard(MatchStore.encodeBoard(board), BullMode.FULL_BULL))
    }

    @Test
    fun matchComesBackAsSaved() {
        assertEquals(match, MatchStore.decodeMatch(MatchStore.encodeMatch(match), BullMode.FULL_BULL))
    }

    @Test
    fun saveFromBeforeMatchPlayIsASingleLeg() {
        val old = MatchStore.encodeMatch(match).replace("T18|16|21|5|2|1", "T18|16|21")
        assertEquals(match.copy(score = BotMatchScore()), MatchStore.decodeMatch(old, BullMode.FULL_BULL))
    }

    @Test
    fun missingOrDamagedSavesAreIgnored() {
        val bad = listOf(null, "", "junk", "3000001|85|0200000|40|0|6", "9000001|85|0200000|40|2|6", "300|85|0200000|40|2|6")
        for (text in bad) {
            assertNull(MatchStore.decodeBoard(text, BullMode.SPLIT_BULL))
            assertNull(MatchStore.decodeMatch(text, BullMode.SPLIT_BULL))
        }
        val saved = MatchStore.encodeMatch(match)
        assertNull(MatchStore.decodeMatch(saved.lines().first(), BullMode.SPLIT_BULL))
        assertNull(MatchStore.decodeMatch(saved.substringBeforeLast("\t"), BullMode.SPLIT_BULL))
        assertNull(MatchStore.decodeMatch(saved.replace("T18|16", "T99|16"), BullMode.SPLIT_BULL))
    }
}
