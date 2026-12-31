package com.nzimmer.cricketdartssim.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nzimmer.cricketdartssim.data.MatchStore
import com.nzimmer.cricketdartssim.data.SavedMatch
import com.nzimmer.cricketdartssim.data.SavedSettings
import com.nzimmer.cricketdartssim.data.SettingsStore
import com.nzimmer.cricketdartssim.domain.BotMatchScore
import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.CoachDartRecord
import com.nzimmer.cricketdartssim.domain.CoachReview
import com.nzimmer.cricketdartssim.domain.CoachReviewer
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketSimulator
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.MprLadderEntry
import com.nzimmer.cricketdartssim.domain.MprTest
import com.nzimmer.cricketdartssim.domain.PlayerBoardState
import com.nzimmer.cricketdartssim.domain.PlayerSide
import com.nzimmer.cricketdartssim.domain.QuizQuestion
import com.nzimmer.cricketdartssim.domain.ProStrategyEngine
import com.nzimmer.cricketdartssim.domain.SimulationSummary
import com.nzimmer.cricketdartssim.domain.SkillProfile
import com.nzimmer.cricketdartssim.domain.StrategyAdvice
import com.nzimmer.cricketdartssim.domain.StrategyQuiz
import com.nzimmer.cricketdartssim.domain.StrategyStyle
import com.nzimmer.cricketdartssim.ocr.ScoreboardOcrParser
import com.nzimmer.cricketdartssim.ocr.ScoreboardScan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class AdvisorUiState(
    val gameState: CricketGameState = CricketGameState(),
    val myMpr: Double = 2.50,
    val opponentMpr: Double = 2.50,
    val advice: StrategyAdvice = ProStrategyEngine.analyze(CricketGameState(), 2.50, 2.50),
    val ocrStatus: String? = null,
    val isScanning: Boolean = false,
    /** Whose darts the quick buttons log. */
    val logSide: PlayerSide = PlayerSide.PLAYER,
    /** The number tapped for the next dart; null follows the advice. */
    val pickedTarget: CricketTarget? = null
) {
    /** Where the next logged dart goes: the picked number, else the best throw for [logSide]. */
    val logTarget: CricketTarget
        get() = pickedTarget ?: if (logSide == PlayerSide.PLAYER) {
            advice.primary.target
        } else {
            val theirView = gameState.copy(player = gameState.opponent, opponent = gameState.player, dartsRemaining = 3)
            ProStrategyEngine.chooseTarget(theirView, opponentMpr, myMpr, StrategyStyle.PRO_OPTIMAL)
        }

    /**
     * Logs one dart at [logTarget]: marks and points together, then the next dart follows the advice again.
     * Darts left always means yours, so an opponent dart doesn't change it.
     */
    fun withDart(marks: Int): AdvisorUiState {
        val gs = gameState
        if (gs.isGameOver) return this
        val target = logTarget
        val hit = if (marks <= 0) 0 else gs.bullMode.hitOptions(target).let { marks.coerceIn(it.first(), it.last()) }
        val updated = if (logSide == PlayerSide.PLAYER) {
            gs.copy(
                player = gs.player.applyHit(target, hit, gs.opponent, gs.bullMode),
                dartsRemaining = if (gs.dartsRemaining > 1) gs.dartsRemaining - 1 else 3
            )
        } else {
            gs.copy(opponent = gs.opponent.applyHit(target, hit, gs.player, gs.bullMode))
        }
        return copy(
            gameState = updated,
            advice = ProStrategyEngine.analyze(updated, myMpr, opponentMpr),
            pickedTarget = null
        )
    }

    /** Adds a finished photo scan. A photo with no readable board changes only the status message. */
    fun withScan(scan: ScoreboardScan): AdvisorUiState {
        val updated = scan.applyTo(gameState)
        return copy(
            gameState = updated,
            advice = ProStrategyEngine.analyze(updated, myMpr, opponentMpr),
            ocrStatus = scan.summary(),
            isScanning = false,
            pickedTarget = null
        )
    }
}

/** What one player dart changed, so it can be undone until the bot's turn starts. */
data class PlayerDartSnapshot(
    val gameState: CricketGameState,
    val turnLog: List<String>,
    val playerDartsThrown: Int,
    val playerMarksTotal: Int,
    val coachRecords: List<CoachDartRecord> = emptyList()
)

data class BotMatchUiState(
    val gameState: CricketGameState = CricketGameState(),
    val botMpr: Double = 2.50,
    val coachMpr: Double = 2.50,
    val botStyle: StrategyStyle = StrategyStyle.PRO_OPTIMAL,
    val showLiveCoach: Boolean = true,
    val coachAdvice: StrategyAdvice = ProStrategyEngine.analyze(CricketGameState(), 2.50, 2.50),
    val selectedTarget: CricketTarget = CricketTarget.T20,
    val turnLog: List<String> = listOf("New Soft-Tip Cricket leg started. Your throw!"),
    val playerDartsThrown: Int = 0,
    val playerMarksTotal: Int = 0,
    val coachRecords: List<CoachDartRecord> = emptyList(),
    val mprTestOpen: Boolean = false,
    val mprTestRounds: List<Int> = emptyList(),
    val undoStack: List<PlayerDartSnapshot> = emptyList(),
    val score: BotMatchScore = BotMatchScore()
) {
    /** Legs won so far, with the current leg counted once it is over. */
    val liveScore: BotMatchScore
        get() = score.plusLeg(gameState.winner)

    val coachReview: CoachReview
        get() = CoachReviewer.review(coachRecords)

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    /** A leg or match with something to lose: you have thrown, or a leg already counts, and it isn't decided. */
    val inProgress: Boolean
        get() = liveScore.matchWinner == null && (playerDartsThrown > 0 || score.legNumber > 1)

    /** A single practice leg from the Advisor's board, at its MPRs, darts left and bull mode. You throw first. */
    fun practiceFrom(advisor: AdvisorUiState): BotMatchUiState {
        val gs = advisor.gameState.copy(currentTurn = PlayerSide.PLAYER)
        val advice = ProStrategyEngine.analyze(gs, advisor.myMpr, advisor.opponentMpr)
        return BotMatchUiState(
            gameState = gs,
            botMpr = advisor.opponentMpr,
            coachMpr = advisor.myMpr,
            botStyle = botStyle,
            showLiveCoach = showLiveCoach,
            coachAdvice = advice,
            selectedTarget = advice.primary.target,
            turnLog = listOf("Practice leg from your Advisor board. Your throw!")
        )
    }

    fun toSavedMatch() =
        SavedMatch(gameState, selectedTarget, playerDartsThrown, playerMarksTotal, turnLog, coachRecords, score)

    fun snapshot() = PlayerDartSnapshot(gameState, turnLog, playerDartsThrown, playerMarksTotal, coachRecords)

    /** Puts back the state from before the player's last dart (no-op when there is nothing to undo). */
    fun undoLastDart(): BotMatchUiState {
        val last = undoStack.lastOrNull() ?: return this
        return copy(
            gameState = last.gameState,
            turnLog = last.turnLog,
            playerDartsThrown = last.playerDartsThrown,
            playerMarksTotal = last.playerMarksTotal,
            coachRecords = last.coachRecords,
            undoStack = undoStack.dropLast(1),
            coachAdvice = ProStrategyEngine.analyze(last.gameState, coachMpr, botMpr)
        )
    }

    val playerActualMpr: Double
        get() = if (playerDartsThrown == 0) 0.0 else (playerMarksTotal.toDouble() / playerDartsThrown) * 3.0
}

/** "What's the throw?" drill on the Playbook tab. Session score only, nothing saved. */
data class QuizUiState(
    val question: QuizQuestion,
    val picked: CricketTarget? = null,
    val answered: Int = 0,
    val correct: Int = 0,
    val streak: Int = 0
) {
    val revealed: Boolean get() = picked != null
    val matched: Boolean get() = picked == question.answer
}

data class SimulatorUiState(
    val playerMpr: Double = 2.75,
    val opponentMpr: Double = 2.75,
    val bullMode: BullMode = BullMode.SPLIT_BULL,
    val gamesPerMatchup: Int = 400,
    val isRunning: Boolean = false,
    val strategyComparisons: List<SimulationSummary> = emptyList(),
    val ladderEntries: List<MprLadderEntry> = emptyList(),
    val isRunningLadder: Boolean = false
)

class CricketViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(SettingsStore.PREFS_NAME, Context.MODE_PRIVATE)
    private val settingsStore = SettingsStore(prefs)
    private val matchStore = MatchStore(prefs)
    private val saved = settingsStore.load()

    private val _advisorState = MutableStateFlow(
        (matchStore.loadBoard(saved.advisorBullMode) ?: CricketGameState(bullMode = saved.advisorBullMode)).let { gs ->
            AdvisorUiState(
                gameState = gs,
                myMpr = saved.advisorMyMpr,
                opponentMpr = saved.advisorOpponentMpr,
                advice = ProStrategyEngine.analyze(gs, saved.advisorMyMpr, saved.advisorOpponentMpr)
            )
        }
    )
    val advisorState: StateFlow<AdvisorUiState> = _advisorState.asStateFlow()

    private val _botState = MutableStateFlow(
        run {
            val match = matchStore.loadMatch(saved.botBullMode)
            val gs = match?.gameState ?: CricketGameState(bullMode = saved.botBullMode)
            val fresh = BotMatchUiState(
                gameState = gs,
                botMpr = saved.botMpr,
                coachMpr = saved.coachMpr,
                botStyle = saved.botStyle,
                showLiveCoach = saved.showLiveCoach,
                coachAdvice = ProStrategyEngine.analyze(gs, saved.coachMpr, saved.botMpr)
            )
            if (match == null) fresh else fresh.copy(
                selectedTarget = match.selectedTarget,
                turnLog = match.turnLog,
                playerDartsThrown = match.playerDartsThrown,
                playerMarksTotal = match.playerMarksTotal,
                coachRecords = match.coachRecords,
                score = match.score
            )
        }
    )
    val botState: StateFlow<BotMatchUiState> = _botState.asStateFlow()

    private val _simState = MutableStateFlow(
        SimulatorUiState(
            playerMpr = saved.simPlayerMpr,
            opponentMpr = saved.simOpponentMpr,
            bullMode = saved.simBullMode
        )
    )
    val simState: StateFlow<SimulatorUiState> = _simState.asStateFlow()

    private val rng = Random(System.currentTimeMillis())

    // Quiz spots use your Advisor MPRs and bull mode.
    private fun newQuizQuestion(previous: QuizQuestion?): QuizQuestion {
        val a = _advisorState.value
        return StrategyQuiz.next(a.myMpr, a.opponentMpr, a.gameState.bullMode, rng, previous?.scenario)
    }

    private val _quizState = MutableStateFlow(QuizUiState(newQuizQuestion(null)))
    val quizState: StateFlow<QuizUiState> = _quizState.asStateFlow()

    init {
        viewModelScope.launch {
            _advisorState.map { it.gameState }.distinctUntilChanged().collect { matchStore.saveBoard(it) }
        }
        viewModelScope.launch {
            _botState.map { it.toSavedMatch() }.distinctUntilChanged().collect { matchStore.saveMatch(it) }
        }
        runStrategyComparison()
    }

    fun answerQuiz(target: CricketTarget) {
        _quizState.update { q ->
            if (q.revealed || target !in q.question.choices) return@update q
            val hit = StrategyQuiz.isCorrect(q.question, target)
            q.copy(
                picked = target,
                answered = q.answered + 1,
                correct = q.correct + if (hit) 1 else 0,
                streak = if (hit) q.streak + 1 else 0
            )
        }
    }

    fun nextQuizQuestion() {
        _quizState.update { it.copy(question = newQuizQuestion(it.question), picked = null) }
    }

    fun resetQuizScore() {
        _quizState.update { QuizUiState(newQuizQuestion(it.question)) }
    }

    /** Remembers MPR, bull mode and coach settings for the next launch. */
    private fun saveSettings() {
        val a = _advisorState.value
        val b = _botState.value
        val s = _simState.value
        settingsStore.save(
            SavedSettings(
                advisorMyMpr = a.myMpr,
                advisorOpponentMpr = a.opponentMpr,
                advisorBullMode = a.gameState.bullMode,
                botMpr = b.botMpr,
                coachMpr = b.coachMpr,
                showLiveCoach = b.showLiveCoach,
                botBullMode = b.gameState.bullMode,
                botStyle = b.botStyle,
                simPlayerMpr = s.playerMpr,
                simOpponentMpr = s.opponentMpr,
                simBullMode = s.bullMode
            )
        )
    }

    // --- Advisor & OCR Actions ---

    fun cycleAdvisorMark(side: PlayerSide, target: CricketTarget) {
        _advisorState.update { current ->
            val gs = current.gameState
            val updated = if (side == PlayerSide.PLAYER) {
                val next = (gs.player.marksOn(target) + 1) % 4
                gs.copy(player = gs.player.withMarksSet(target, next))
            } else {
                val next = (gs.opponent.marksOn(target) + 1) % 4
                gs.copy(opponent = gs.opponent.withMarksSet(target, next))
            }
            current.copy(
                gameState = updated,
                advice = ProStrategyEngine.analyze(updated, current.myMpr, current.opponentMpr)
            )
        }
    }

    /** Whose darts the quick buttons log. */
    fun setAdvisorLogSide(side: PlayerSide) {
        _advisorState.update { it.copy(logSide = side, pickedTarget = null) }
    }

    fun pickAdvisorTarget(target: CricketTarget) {
        _advisorState.update { it.copy(pickedTarget = target) }
    }

    fun logAdvisorDart(marks: Int) {
        _advisorState.update { it.withDart(marks) }
    }

    fun setAdvisorScore(side: PlayerSide, score: Int) {
        _advisorState.update { current ->
            val gs = current.gameState
            val points = score.coerceIn(0, 9999)
            val updated = if (side == PlayerSide.PLAYER) {
                gs.copy(player = gs.player.copy(score = points))
            } else {
                gs.copy(opponent = gs.opponent.copy(score = points))
            }
            current.copy(
                gameState = updated,
                advice = ProStrategyEngine.analyze(updated, current.myMpr, current.opponentMpr)
            )
        }
    }

    fun setAdvisorMpr(myMpr: Double? = null, opponentMpr: Double? = null) {
        _advisorState.update { current ->
            val pMpr = myMpr ?: current.myMpr
            val oMpr = opponentMpr ?: current.opponentMpr
            current.copy(
                myMpr = pMpr,
                opponentMpr = oMpr,
                advice = ProStrategyEngine.analyze(current.gameState, pMpr, oMpr)
            )
        }
        saveSettings()
    }

    fun setAdvisorDartsRemaining(darts: Int) {
        _advisorState.update { current ->
            val updated = current.gameState.copy(dartsRemaining = darts.coerceIn(1, 3))
            current.copy(
                gameState = updated,
                advice = ProStrategyEngine.analyze(updated, current.myMpr, current.opponentMpr)
            )
        }
    }

    fun setAdvisorBullMode(bullMode: BullMode) {
        _advisorState.update { current ->
            val updated = current.gameState.copy(bullMode = bullMode)
            current.copy(
                gameState = updated,
                advice = ProStrategyEngine.analyze(updated, current.myMpr, current.opponentMpr)
            )
        }
        saveSettings()
    }

    fun resetAdvisorBoard() {
        _advisorState.update { current ->
            val fresh = CricketGameState(bullMode = current.gameState.bullMode)
            current.copy(
                gameState = fresh,
                advice = ProStrategyEngine.analyze(fresh, current.myMpr, current.opponentMpr),
                ocrStatus = null,
                logSide = PlayerSide.PLAYER,
                pickedTarget = null
            )
        }
    }

    /** Reads a scoreboard photo onto the board. [deleteAfter] removes the app's own camera photo once it is read. */
    fun scanBoardImage(context: Context, uri: Uri, deleteAfter: Boolean = false) {
        _advisorState.update { it.copy(isScanning = true, ocrStatus = "Scanning scoreboard with on-device OCR...") }
        viewModelScope.launch {
            try {
                val scan = withContext(Dispatchers.Default) {
                    ScoreboardOcrParser.analyzeUri(context, uri)
                }
                _advisorState.update { it.withScan(scan) }
            } catch (e: Exception) {
                _advisorState.update {
                    it.copy(
                        isScanning = false,
                        ocrStatus = "Could not read photo (${e.localizedMessage ?: "error"}). Your board was not changed."
                    )
                }
            } finally {
                if (deleteAfter) deleteScanPhoto(context, uri)
            }
        }
    }

    private fun deleteScanPhoto(context: Context, uri: Uri) {
        try {
            context.contentResolver.delete(uri, null, null)
        } catch (_: Exception) {
            // It is only a leftover in the app's cache, which Android clears when space runs low.
        }
    }

    // --- Play AI Bot Actions ---

    fun selectBotTarget(target: CricketTarget) {
        _botState.update { it.copy(selectedTarget = target) }
    }

    fun setBotMpr(mpr: Double) {
        _botState.update { current ->
            current.copy(
                botMpr = mpr,
                coachAdvice = ProStrategyEngine.analyze(current.gameState, current.coachMpr, mpr)
            )
        }
        saveSettings()
    }

    fun setCoachMpr(mpr: Double) {
        _botState.update { current ->
            current.copy(
                coachMpr = mpr,
                coachAdvice = ProStrategyEngine.analyze(current.gameState, mpr, current.botMpr)
            )
        }
        saveSettings()
    }

    fun setBotStyle(style: StrategyStyle) {
        _botState.update { it.copy(botStyle = style) }
        saveSettings()
    }

    // --- Find my MPR test ---

    fun openMprTest() {
        _botState.update { it.copy(mprTestOpen = true, mprTestRounds = emptyList()) }
    }

    fun closeMprTest() {
        _botState.update { it.copy(mprTestOpen = false, mprTestRounds = emptyList()) }
    }

    fun logMprTestRound(marks: Int) {
        _botState.update { current ->
            if (current.mprTestRounds.size >= MprTest.ROUNDS) current
            else current.copy(mprTestRounds = current.mprTestRounds + marks.coerceIn(0, MprTest.MAX_MARKS_PER_ROUND))
        }
    }

    fun undoMprTestRound() {
        _botState.update { it.copy(mprTestRounds = it.mprTestRounds.dropLast(1)) }
    }

    /** Uses the finished test's MPR (rounded to a supported level) for the coach, and for the bot too if [alsoBot]. */
    fun applyMprTest(alsoBot: Boolean) {
        val rounds = _botState.value.mprTestRounds
        if (rounds.size < MprTest.ROUNDS) return
        val level = MprTest.toLevel(MprTest.mpr(rounds))
        _botState.update { current ->
            val bot = if (alsoBot) level else current.botMpr
            current.copy(
                coachMpr = level,
                botMpr = bot,
                coachAdvice = ProStrategyEngine.analyze(current.gameState, level, bot),
                mprTestOpen = false,
                mprTestRounds = emptyList()
            )
        }
        saveSettings()
    }

    fun toggleLiveCoach() {
        _botState.update { it.copy(showLiveCoach = !it.showLiveCoach) }
        saveSettings()
    }

    fun setBotBullMode(bullMode: BullMode) {
        _botState.update { current ->
            val updated = current.gameState.copy(bullMode = bullMode)
            current.copy(
                gameState = updated,
                coachAdvice = ProStrategyEngine.analyze(updated, current.coachMpr, current.botMpr),
                undoStack = emptyList()
            )
        }
        saveSettings()
    }

    /** Takes back the player's last dart of this turn (the stack is cleared once the bot throws). */
    fun undoLastDart() {
        _botState.update { it.undoLastDart() }
    }

    fun throwPlayerDart(marks: Int) {
        _botState.update { current ->
            val gs = current.gameState
            if (gs.isGameOver || gs.currentTurn != PlayerSide.PLAYER) return@update current

            val target = current.selectedTarget
            val undo = current.undoStack + current.snapshot()
            val clampedMarks = if (marks <= 0) 0 else gs.bullMode.hitOptions(target).let { marks.coerceIn(it.first(), it.last()) }
            val nextPlayer = gs.player.applyHit(target, clampedMarks, gs.opponent, gs.bullMode)
            val newDartsLeft = gs.dartsRemaining - 1
            val coachRecords = current.coachRecords +
                CoachReviewer.record(current.coachAdvice, target, gs.round, 4 - gs.dartsRemaining)
            val hitText = when (clampedMarks) {
                0 -> "Miss"
                1 -> if (target.isBull) "SBull" else "S${target.shortLabel}"
                2 -> if (target.isBull) "DBull" else "D${target.shortLabel}"
                else -> "T${target.shortLabel}"
            }

            var updatedGs = gs.copy(
                player = nextPlayer,
                dartsRemaining = if (newDartsLeft > 0) newDartsLeft else 3
            )
            val newLog = (listOf("You: $hitText (Score: ${nextPlayer.score})") + current.turnLog).take(12)

            if (updatedGs.isGameOver) {
                return@update current.copy(
                    gameState = updatedGs,
                    turnLog = listOf("YOU WIN in Round ${gs.round}!") + newLog,
                    playerDartsThrown = current.playerDartsThrown + 1,
                    playerMarksTotal = current.playerMarksTotal + clampedMarks,
                    coachRecords = coachRecords,
                    undoStack = undo,
                    coachAdvice = ProStrategyEngine.analyze(updatedGs, current.coachMpr, current.botMpr)
                )
            }

            // If turn ended (3 darts thrown), run Bot's 3-dart turn immediately
            if (newDartsLeft == 0) {
                val botResult = executeBotTurn(updatedGs, current.botMpr, current.coachMpr, current.botStyle, current.score.botThrowsFirst)
                updatedGs = botResult.first
                val botLogs = botResult.second + newLog
                current.copy(
                    gameState = updatedGs,
                    turnLog = botLogs.take(12),
                    playerDartsThrown = current.playerDartsThrown + 1,
                    playerMarksTotal = current.playerMarksTotal + clampedMarks,
                    coachRecords = coachRecords,
                    undoStack = emptyList(),
                    coachAdvice = ProStrategyEngine.analyze(updatedGs, current.coachMpr, current.botMpr)
                )
            } else {
                current.copy(
                    gameState = updatedGs,
                    turnLog = newLog,
                    playerDartsThrown = current.playerDartsThrown + 1,
                    playerMarksTotal = current.playerMarksTotal + clampedMarks,
                    coachRecords = coachRecords,
                    undoStack = undo,
                    coachAdvice = ProStrategyEngine.analyze(updatedGs, current.coachMpr, current.botMpr)
                )
            }
        }
    }

    private fun executeBotTurn(
        gs: CricketGameState,
        botMpr: Double,
        playerMpr: Double,
        style: StrategyStyle,
        botThrowsFirst: Boolean
    ): Pair<CricketGameState, List<String>> {
        val nextRound = gs.round + 1
        // When the bot throws first, its turn after yours already belongs to the next round.
        val botRound = if (botThrowsFirst) nextRound else gs.round
        val dist = SkillProfile.forMpr(botMpr)
        var botBoard = gs.opponent
        val humanBoard = gs.player
        val hits = mutableListOf<String>()

        for (dart in 3 downTo 1) {
            val botView = CricketGameState(
                player = botBoard,
                opponent = humanBoard,
                currentTurn = PlayerSide.PLAYER,
                dartsRemaining = dart,
                round = botRound,
                bullMode = gs.bullMode
            )
            if (botView.isGameOver) break
            val target = ProStrategyEngine.chooseTarget(botView, botMpr, playerMpr, style)
            val outcome = dist.sampleThrow(target, gs.bullMode, rng)
            botBoard = botBoard.applyHit(target, outcome.marks, humanBoard, gs.bullMode)
            hits.add(outcome.ringLabel)
            if (botBoard.allClosed() && botBoard.score >= humanBoard.score) break
        }

        val finalGs = gs.copy(
            opponent = botBoard,
            currentTurn = PlayerSide.PLAYER,
            dartsRemaining = 3,
            round = if (botBoard.allClosed() && botBoard.score >= humanBoard.score) botRound else nextRound
        )

        val logs = mutableListOf("Bot (${String.format("%.2f", botMpr)}): ${hits.joinToString(", ")} -> ${botBoard.score} pts")
        if (finalGs.isGameOver) {
            logs.add(0, "BOT WINS in Round $botRound!")
        }
        return finalGs to logs
    }

    /** "Play from here" on the Advisor: replaces the current VS Bot match with a practice leg from that board. */
    fun playAdvisorBoard() {
        val advisor = _advisorState.value
        if (advisor.gameState.isGameOver) return
        _botState.update { it.practiceFrom(advisor) }
        saveSettings()
    }

    /** Starts over at 0-0 (same match length). */
    fun resetBotMatch() {
        _botState.update { newLeg(it, BotMatchScore(it.score.bestOf)) }
    }

    /** After a finished leg: the next leg of the match, or a new match once it is decided. */
    fun nextBotLeg() {
        _botState.update { current ->
            if (!current.gameState.isGameOver) return@update current
            val score = current.liveScore
            newLeg(current, if (score.matchWinner == null) score else BotMatchScore(score.bestOf))
        }
    }

    /** Best of 1, 3 or 5 legs. Keeps the first leg going, but starts over once a leg has been counted. */
    fun setBotMatchLength(bestOf: Int) {
        _botState.update { current ->
            val score = BotMatchScore(bestOf)
            when {
                bestOf == current.score.bestOf -> current
                current.score.legNumber == 1 -> current.copy(score = score)
                else -> newLeg(current, score)
            }
        }
    }

    private fun newLeg(current: BotMatchUiState, score: BotMatchScore): BotMatchUiState {
        var fresh = CricketGameState(bullMode = current.gameState.bullMode)
        var log = BotMatchUiState().turnLog
        if (score.botThrowsFirst) {
            val (afterBot, botLogs) =
                executeBotTurn(fresh.copy(round = 0), current.botMpr, current.coachMpr, current.botStyle, botThrowsFirst = true)
            fresh = afterBot
            log = botLogs + "Leg ${score.legNumber} started. The bot throws first."
        } else if (score.legNumber > 1) {
            log = listOf("Leg ${score.legNumber} started. Your throw!")
        }
        return BotMatchUiState(
            gameState = fresh,
            botMpr = current.botMpr,
            coachMpr = current.coachMpr,
            botStyle = current.botStyle,
            showLiveCoach = current.showLiveCoach,
            coachAdvice = ProStrategyEngine.analyze(fresh, current.coachMpr, current.botMpr),
            score = score
        )
    }

    // --- Simulator Actions ---

    fun updateSimSettings(
        playerMpr: Double? = null,
        opponentMpr: Double? = null,
        bullMode: BullMode? = null
    ) {
        _simState.update {
            it.copy(
                playerMpr = playerMpr ?: it.playerMpr,
                opponentMpr = opponentMpr ?: it.opponentMpr,
                bullMode = bullMode ?: it.bullMode
            )
        }
        saveSettings()
    }

    fun runStrategyComparison() {
        val current = _simState.value
        _simState.update { it.copy(isRunning = true) }
        viewModelScope.launch {
            val results = withContext(Dispatchers.Default) {
                StrategyStyle.entries.map { style ->
                    CricketSimulator.simulateMatchup(
                        playerMpr = current.playerMpr,
                        opponentMpr = current.opponentMpr,
                        playerStrategy = style,
                        opponentStrategy = StrategyStyle.CONSERVATIVE,
                        bullMode = current.bullMode,
                        games = current.gamesPerMatchup,
                        seed = 100 + style.ordinal
                    )
                }
            }
            _simState.update { it.copy(strategyComparisons = results, isRunning = false) }
        }
    }

    fun runMprLadder() {
        val current = _simState.value
        _simState.update { it.copy(isRunningLadder = true) }
        viewModelScope.launch {
            val ladder = withContext(Dispatchers.Default) {
                CricketSimulator.buildMprLadder(bullMode = current.bullMode, gamesPerStep = 250)
            }
            _simState.update { it.copy(ladderEntries = ladder, isRunningLadder = false) }
        }
    }
}
