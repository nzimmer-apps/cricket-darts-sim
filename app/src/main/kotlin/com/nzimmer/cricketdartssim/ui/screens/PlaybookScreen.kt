package com.nzimmer.cricketdartssim.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nzimmer.cricketdartssim.ui.theme.CardDark
import com.nzimmer.cricketdartssim.ui.theme.PointGold
import com.nzimmer.cricketdartssim.ui.theme.WinGreen

private data class PlaybookSection(
    val title: String,
    val accent: Color,
    val bullets: List<String>
)

@Composable
fun PlaybookScreen() {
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
