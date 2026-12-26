package com.nzimmer.cricketdartssim.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nzimmer.cricketdartssim.domain.BotMatchScore
import com.nzimmer.cricketdartssim.domain.MprLevels
import com.nzimmer.cricketdartssim.domain.MprTest
import com.nzimmer.cricketdartssim.domain.PlayerSide
import com.nzimmer.cricketdartssim.domain.StrategyStyle
import com.nzimmer.cricketdartssim.ui.CricketViewModel
import com.nzimmer.cricketdartssim.ui.components.BullModeToggle
import com.nzimmer.cricketdartssim.ui.components.CricketScoreboardCard
import com.nzimmer.cricketdartssim.ui.components.MprSelector
import com.nzimmer.cricketdartssim.ui.components.ProAdviceCard
import com.nzimmer.cricketdartssim.ui.theme.CardDark
import com.nzimmer.cricketdartssim.ui.theme.CardElevated
import com.nzimmer.cricketdartssim.ui.theme.PointGold
import com.nzimmer.cricketdartssim.ui.theme.ThreatRed
import com.nzimmer.cricketdartssim.ui.theme.WinGreen

@Composable
fun PlayBotScreen(viewModel: CricketViewModel) {
    val state by viewModel.botState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "VS Pro AI Bot",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        "Your Live MPR: ${MprLevels.format(state.playerActualMpr)} • Darts Left: ${state.gameState.dartsRemaining}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WinGreen
                    )
                    if (state.score.isMatch) {
                        val legs = state.liveScore
                        Text(
                            "Best of ${legs.bestOf} • Leg ${state.score.legNumber} • You ${legs.playerLegs} – ${legs.botLegs} Bot",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PointGold
                        )
                    }
                }
                IconButton(onClick = { viewModel.resetBotMatch() }) {
                    Icon(Icons.Default.Refresh, contentDescription = if (state.score.isMatch) "New Match" else "New Leg", tint = Color(0xFF94A3B8))
                }
            }
        }

        // Scoreboard (Tap target column to choose which number you hit)
        item {
            CricketScoreboardCard(
                gameState = state.gameState,
                editable = false,
                highlightedTarget = if (state.showLiveCoach) state.coachAdvice.primary.target else state.selectedTarget,
                onSelectTarget = { viewModel.selectBotTarget(it) }
            )
        }

        // Leg or match result, next to the pad so it is on screen when the last dart is logged
        if (state.score.isMatch && state.gameState.isGameOver) {
            item { LegResultCard(state.liveScore, state.gameState.winner, onNext = { viewModel.nextBotLeg() }) }
        }

        // Fast Dart Input Pad
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Log Dart on ${state.selectedTarget.label}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PointGold
                        )
                        Text(
                            "Tap a number above to switch",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { viewModel.throwPlayerDart(0) },
                            enabled = !state.gameState.isGameOver,
                            colors = ButtonDefaults.buttonColors(containerColor = CardElevated),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) { Text("Miss", color = Color.LightGray) }

                        val isBull = state.selectedTarget.isBull
                        state.gameState.bullMode.hitOptions(state.selectedTarget).forEach { marks ->
                            val (label, color) = when (marks) {
                                1 -> (if (isBull) "25" else "Single") to MaterialTheme.colorScheme.secondary
                                2 -> (if (isBull) "50" else "Double") to WinGreen
                                else -> "Triple" to PointGold
                            }
                            Button(
                                onClick = { viewModel.throwPlayerDart(marks) },
                                enabled = !state.gameState.isGameOver,
                                colors = ButtonDefaults.buttonColors(containerColor = color),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) { Text(label, color = Color.Black, fontWeight = FontWeight.Bold) }
                        }
                    }
                    TextButton(
                        onClick = { viewModel.undoLastDart() },
                        enabled = state.canUndo,
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("Undo last dart") }
                }
            }
        }

        // Live Coach Toggle & Advice
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Live Pro Coach", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text("Shows optimal target on every dart", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    }
                    Switch(checked = state.showLiveCoach, onCheckedChange = { viewModel.toggleLiveCoach() })
                }
            }
        }

        if (state.showLiveCoach && !state.gameState.isGameOver) {
            item {
                ProAdviceCard(advice = state.coachAdvice)
            }
        }

        // Post-match coach review
        val review = state.coachReview
        if (state.gameState.isGameOver && review.dartsRecorded > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardElevated),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Coach Review", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Text(
                            "Followed coach ${review.followedPercent}% (${review.dartsFollowed}/${review.dartsRecorded} darts)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (review.followedPercent >= 70) WinGreen else PointGold
                        )
                        if (review.biggestDeviations.isEmpty()) {
                            Text("You aimed where the coach said on every dart.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                        } else {
                            Text("Biggest deviations", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                            review.biggestDeviations.forEach { d ->
                                Column {
                                    Text(
                                        "R${d.round} dart ${d.dartNumber}: you aimed ${d.aimed.label}, coach said ${d.recommendedRing}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    Text(d.reasoning, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Find my MPR: short solo test that sets the coach (and optionally the bot) level
        item {
            MprTestCard(
                open = state.mprTestOpen,
                rounds = state.mprTestRounds,
                onOpen = { viewModel.openMprTest() },
                onClose = { viewModel.closeMprTest() },
                onLog = { viewModel.logMprTestRound(it) },
                onUndo = { viewModel.undoMprTestRound() },
                onApply = { viewModel.applyMprTest(it) }
            )
        }

        // Bot & Bull Settings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MprSelector(
                        label = "Bot Difficulty",
                        mpr = state.botMpr,
                        onMprChange = { viewModel.setBotMpr(it) },
                        accentColor = ThreatRed
                    )
                    MatchLengthSelector(
                        bestOf = state.score.bestOf,
                        onSelect = { viewModel.setBotMatchLength(it) }
                    )
                    BotStyleSelector(
                        style = state.botStyle,
                        onSelect = { viewModel.setBotStyle(it) }
                    )
                    MprSelector(
                        label = "Coach Assumes Your MPR",
                        mpr = state.coachMpr,
                        onMprChange = { viewModel.setCoachMpr(it) },
                        accentColor = WinGreen
                    )
                    BullModeToggle(
                        bullMode = state.gameState.bullMode,
                        onSelect = { viewModel.setBotBullMode(it) }
                    )
                }
            }
        }

        // Turn Log
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Match Feed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(6.dp))
                    state.turnLog.forEach { entry ->
                        Text(
                            text = "• $entry",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (entry.contains("WIN")) PointGold else Color(0xFFCBD5E1),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Shown when a leg of a match ends. [score] already counts that leg. */
@Composable
private fun LegResultCard(score: BotMatchScore, legWinner: PlayerSide?, onNext: () -> Unit) {
    val youWon = legWinner == PlayerSide.PLAYER
    val decided = score.matchWinner != null
    Card(
        colors = CardDefaults.cardColors(containerColor = CardElevated),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "${if (youWon) "You win" else "Bot wins"} the ${if (decided) "match" else "leg"}: ${score.playerLegs} – ${score.botLegs}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (youWon) WinGreen else ThreatRed
            )
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(containerColor = WinGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    when {
                        decided -> "New match"
                        score.botThrowsFirst -> "Next leg (bot throws first)"
                        else -> "Next leg (you throw first)"
                    },
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Single leg, or best of 3 or 5. */
@Composable
private fun MatchLengthSelector(bestOf: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Match Length", style = MaterialTheme.typography.labelMedium, color = Color(0xFFCBD5E1))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            BotMatchScore.LENGTHS.forEach { n ->
                val selected = n == bestOf
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(n) },
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else CardElevated,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (n == 1) "Single leg" else "Best of $n",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                    )
                }
            }
        }
        if (bestOf > 1) {
            Text(
                "Changing this after the first leg starts a new match",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8)
            )
        }
    }
}

@Composable
private fun MprTestCard(
    open: Boolean,
    rounds: List<Int>,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onLog: (Int) -> Unit,
    onUndo: () -> Unit,
    onApply: (alsoBot: Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Find my MPR", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(
                        "Throw ${MprTest.ROUNDS} rounds at 15–20 and bull, tap the marks you hit",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                if (open) {
                    TextButton(onClick = onClose) { Text("Cancel") }
                } else {
                    OutlinedButton(onClick = onOpen) { Text("Start test") }
                }
            }
            if (!open) return@Column

            if (rounds.isNotEmpty()) {
                Text(
                    "Rounds: ${rounds.joinToString("  ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )
            }
            if (rounds.size < MprTest.ROUNDS) {
                Text(
                    "Round ${rounds.size + 1} of ${MprTest.ROUNDS}: how many marks?",
                    style = MaterialTheme.typography.labelMedium,
                    color = PointGold
                )
                for (row in listOf(0..4, 5..MprTest.MAX_MARKS_PER_ROUND)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (marks in row) {
                            Button(
                                onClick = { onLog(marks) },
                                colors = ButtonDefaults.buttonColors(containerColor = CardElevated),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) { Text("$marks", color = Color.White, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                if (rounds.isNotEmpty()) {
                    TextButton(onClick = onUndo) { Text("Undo last round") }
                }
            } else {
                val mpr = MprTest.mpr(rounds)
                val level = MprTest.toLevel(mpr)
                Text(
                    "Your MPR: ${MprLevels.format(mpr)} • ${MprLevels.tierLabel(level)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = WinGreen
                )
                Text(
                    "Use ${MprLevels.format(level)} for the coach (your level) and as the bot's difficulty?",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onApply(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = WinGreen),
                        modifier = Modifier.weight(1f)
                    ) { Text("Coach & bot", color = Color.Black, fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = { onApply(false) }, modifier = Modifier.weight(1f)) { Text("Coach only") }
                }
                TextButton(onClick = onUndo) { Text("Undo last round") }
            }
        }
    }
}

private val StrategyStyle.shortLabel: String
    get() = when (this) {
        StrategyStyle.PRO_OPTIMAL -> "Pro Optimal"
        StrategyStyle.AGGRESSIVE_POINTER -> "Pointer"
        StrategyStyle.STRICT_CLOSER -> "Closer"
        StrategyStyle.CONSERVATIVE -> "Conservative"
    }

/** Which of the engine's 4 strategies the bot plays (saved with the other VS Bot settings). */
@Composable
private fun BotStyleSelector(style: StrategyStyle, onSelect: (StrategyStyle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Bot Style", style = MaterialTheme.typography.labelMedium, color = Color(0xFFCBD5E1))
        StrategyStyle.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { s ->
                    val selected = s == style
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(s) },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else CardElevated,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = s.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                        )
                    }
                }
            }
        }
        Text("${style.label}: ${style.description}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
    }
}
