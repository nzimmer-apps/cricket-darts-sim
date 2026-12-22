package com.nzimmer.cricketdartssim.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nzimmer.cricketdartssim.domain.MprLevels
import com.nzimmer.cricketdartssim.ui.CricketViewModel
import com.nzimmer.cricketdartssim.ui.QuizUiState
import com.nzimmer.cricketdartssim.ui.components.CricketScoreboardCard
import com.nzimmer.cricketdartssim.ui.components.ProAdviceCard
import com.nzimmer.cricketdartssim.ui.theme.CardDark
import com.nzimmer.cricketdartssim.ui.theme.PointGold
import com.nzimmer.cricketdartssim.ui.theme.WinGreen

private data class PlaybookSection(
    val title: String,
    val accent: Color,
    val bullets: List<String>
)

@Composable
fun PlaybookScreen(viewModel: CricketViewModel) {
    val quiz by viewModel.quizState.collectAsStateWithLifecycle()
    val sections = listOf(
        PlaybookSection(
            title = "1. The World-Champion Blueprint (Taylor & Krcmar)",
            accent = PointGold,
            bullets = listOf(
                "Aggressive Pointing Early, Clinical Closing Late: Never rush to close all numbers with a 0-point lead. Seize 20s or 19s early and build a commanding point cushion before locking down.",
                "The Point Deficit Rule: The instant you fall behind on points, STOP pointing on low numbers and shut down your opponent's highest open scoring lane (20 > 19 > 18 > Bull).",
                "The 3rd-Dart Efficiency Rule: If Dart 1 or 2 closes a number and you already hold your point cushion, immediately shift Dart 3 to the next live target (e.g., 19 or 18) to steal initiative."
            )
        ),
        PlaybookSection(
            title = "2. Soft-Tip Bullseye Dynamics",
            accent = WinGreen,
            bullets = listOf(
                "Split Bull (25/50): Outer bull is 1 mark (25 pts) and inner bull is 2 marks (50 pts). Treat Bull as a mid-to-late closer unless you're trailing and 20–18 are dead.",
                "Full Bull (50/50): Every bull hit is 2 marks (50 pts) on a huge 15.5\" soft-tip target. Above 2.25 MPR, Full Bull becomes a premier tempo weapon — never leave it open for a 4.00+ MPR opponent."
            )
        ),
        PlaybookSection(
            title = "3. Dynamic Point Cushion by Opponent MPR",
            accent = Color(0xFF38BDF8),
            bullets = listOf(
                "1.00 – 1.75 MPR Opponent: Aim for a 35–50 pt cushion. Opponents rarely drop 3+ marks in a turn, so closing cleanly beats over-pointing.",
                "2.00 – 2.75 MPR Opponent: Build a 60–80 pt cushion. Guard against 2-mark swings on 20s/19s.",
                "3.00 – 3.75 MPR Opponent: Build an 85–110 pt cushion. Leaving an open 20 costs 60–120 pts in one visit.",
                "4.00 – 5.00 MPR Opponent: Build a 115–140+ pt cushion. World-class soft-tip pros average 1.3–1.7 marks per dart and erase small leads in a single turn."
            )
        ),
        PlaybookSection(
            title = "4. Climbing the 1.00 to 5.00 MPR Ladder",
            accent = Color(0xFFF87171),
            bullets = listOf(
                "1.00 – 1.50 MPR: Aim at the fat single bed, not the thin triple wire. Avoid stray misses into 5/1.",
                "1.75 – 2.50 MPR: Master the 3rd-dart pivot and start tracking your opponent's open scoring threats.",
                "2.75 – 3.75 MPR: Punish every unclosed bed immediately; use 19s/18s as cover shots when 20s are blocked.",
                "4.00 – 5.00 MPR: Zero wasted darts. Maintain relentless scoreboard pressure and control the Bullseye."
            )
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    "Pro Cricket Playbook",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "Soft-tip & championship Cricket strategy distilled",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }

        item {
            QuizCard(
                quiz = quiz,
                onPick = viewModel::answerQuiz,
                onNext = viewModel::nextQuizQuestion,
                onReset = viewModel::resetQuizScore
            )
        }

        items(sections) { section ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = section.accent
                    )
                    Spacer(Modifier.height(8.dp))
                    section.bullets.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

private val Muted = Color(0xFF94A3B8)
private val LossRed = Color(0xFFF87171)

@Composable
private fun QuizCard(
    quiz: QuizUiState,
    onPick: (com.nzimmer.cricketdartssim.domain.CricketTarget) -> Unit,
    onNext: () -> Unit,
    onReset: () -> Unit
) {
    val q = quiz.question
    val s = q.state
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("What's the throw?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PointGold)
                    Text(
                        "${quiz.correct}/${quiz.answered}" + if (quiz.streak >= 2) "  ·  ${quiz.streak} in a row" else "",
                        style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = WinGreen
                    )
                }
                Text(
                    "${q.scenario.label.uppercase()}  ·  ${MprLevels.format(q.myMpr)} vs ${MprLevels.format(q.opponentMpr)} MPR  ·  ${s.bullMode.label}",
                    style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8),
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    "${q.scenario.prompt} Dart ${4 - s.dartsRemaining} of 3. Tap the number you'd throw at.",
                    style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0),
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    "Uses your Advisor MPRs and bull mode.",
                    style = MaterialTheme.typography.labelSmall, color = Muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        CricketScoreboardCard(
            gameState = s,
            highlightedTarget = if (quiz.revealed) q.answer else null,
            onSelectTarget = if (quiz.revealed) null else onPick
        )

        if (quiz.revealed) {
            val picked = quiz.picked!!
            Text(
                if (quiz.matched) "You matched the Pro Coach on ${picked.label}."
                else "You picked ${picked.label}. The Pro Coach throws at ${q.answer.label}.",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (quiz.matched) WinGreen else LossRed
            )
            ProAdviceCard(advice = q.advice)
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("COACH'S RANKING", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Muted)
                    q.advice.ranked.forEachIndexed { i, rec ->
                        Text(
                            "${i + 1}. ${rec.target.label}: ${rec.headline}" + if (rec.target == picked) "  (your pick)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (rec.target == picked || i == 0) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                i == 0 -> WinGreen
                                rec.target == picked -> LossRed
                                else -> Color(0xFFE2E8F0)
                            },
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(containerColor = WinGreen, contentColor = Color(0xFF0F172A)),
                    modifier = Modifier.weight(1f)
                ) { Text("Next spot", fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("Reset score") }
            }
        }
    }
}
