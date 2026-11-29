package com.nzimmer.cricketdartssim.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nzimmer.cricketdartssim.domain.MprLevels
import com.nzimmer.cricketdartssim.domain.StrategyStyle
import com.nzimmer.cricketdartssim.ui.CricketViewModel
import com.nzimmer.cricketdartssim.ui.components.BullModeToggle
import com.nzimmer.cricketdartssim.ui.components.MprSelector
import com.nzimmer.cricketdartssim.ui.theme.CardDark
import com.nzimmer.cricketdartssim.ui.theme.CardElevated
import com.nzimmer.cricketdartssim.ui.theme.PointGold
import com.nzimmer.cricketdartssim.ui.theme.ThreatRed
import com.nzimmer.cricketdartssim.ui.theme.WinGreen

@Composable
fun SimulatorScreen(viewModel: CricketViewModel) {
    val state by viewModel.simState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    "MPR Strategy Simulator",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "Test strategies from 1.00 to 5.00 MPR in 0.25 increments",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }

        // Controls
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MprSelector(
                        label = "Your MPR",
                        mpr = state.playerMpr,
                        onMprChange = { viewModel.updateSimSettings(playerMpr = it) },
                        accentColor = WinGreen
                    )
                    MprSelector(
                        label = "Opponent MPR (Conservative Baseline)",
                        mpr = state.opponentMpr,
                        onMprChange = { viewModel.updateSimSettings(opponentMpr = it) },
                        accentColor = ThreatRed
                    )
                    BullModeToggle(
                        bullMode = state.bullMode,
                        onSelect = { viewModel.updateSimSettings(bullMode = it) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.runStrategyComparison() },
                            enabled = !state.isRunning,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Run ${state.gamesPerMatchup} Games")
                        }
                        FilledTonalButton(
                            onClick = { viewModel.runMprLadder() },
                            enabled = !state.isRunningLadder,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("1.00–5.00 Ladder")
                        }
                    }
                }
            }
        }

        if (state.isRunning || state.isRunningLadder) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        // 4-Strategy Showdown Results
        if (state.strategyComparisons.isNotEmpty()) {
            item {
                Text(
                    "Strategy Showdown (${MprLevels.format(state.playerMpr)} vs ${MprLevels.format(state.opponentMpr)} MPR)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            items(state.strategyComparisons) { sim ->
                val isPro = sim.playerStrategy == StrategyStyle.PRO_OPTIMAL
                val winPct = (sim.winRate * 100)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPro) Color(0xFF064E3B).copy(alpha = 0.55f) else CardDark
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sim.playerStrategy.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isPro) WinGreen else Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${"%.1f".format(winPct)}% WIN",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = if (winPct >= 50.0) WinGreen else ThreatRed
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = sim.playerStrategy.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Avg Rounds: ${"%.1f".format(sim.avgRounds)}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                            Text("Avg Score: ${"%.0f".format(sim.avgPlayerScore)} - ${"%.0f".format(sim.avgOpponentScore)}", style = MaterialTheme.typography.labelSmall, color = PointGold)
                        }
                    }
                }
            }
        }

        // Full 1.00 - 5.00 MPR Ladder
        if (state.ladderEntries.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    "1.00 to 5.00 MPR Pro Ladder (0.25 Steps)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PointGold
                )
                Text(
                    "Pro Optimal win rate vs same-MPR Closer & recommended point cushion",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
            }

            items(state.ladderEntries) { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardElevated),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${MprLevels.format(entry.mpr)} MPR • ${MprLevels.tierLabel(entry.mpr)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Cushion: +${entry.recommendedCushion}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PointGold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Win vs Closer: ${"%.1f".format(entry.proWinRateVsCloser * 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = WinGreen
                            )
                            Text(
                                text = "Avg ${"%.1f".format(entry.avgRoundsToWin)} rds",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Focus: ${entry.keyFocus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }
    }
}
