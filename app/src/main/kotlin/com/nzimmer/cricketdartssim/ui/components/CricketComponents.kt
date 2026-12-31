package com.nzimmer.cricketdartssim.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nzimmer.cricketdartssim.domain.BullMode
import com.nzimmer.cricketdartssim.domain.CricketGameState
import com.nzimmer.cricketdartssim.domain.CricketTarget
import com.nzimmer.cricketdartssim.domain.MprLevels
import com.nzimmer.cricketdartssim.domain.PlayerSide
import com.nzimmer.cricketdartssim.domain.StrategyAdvice
import com.nzimmer.cricketdartssim.domain.TacticalActionType
import com.nzimmer.cricketdartssim.ui.theme.CardDark
import com.nzimmer.cricketdartssim.ui.theme.CardElevated
import com.nzimmer.cricketdartssim.ui.theme.PointGold
import com.nzimmer.cricketdartssim.ui.theme.ThreatRed
import com.nzimmer.cricketdartssim.ui.theme.WinGreen
import kotlin.math.roundToInt

@Composable
fun MprSelector(
    label: String,
    mpr: Double,
    onMprChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(MprLevels.tierLabel(mpr), style = MaterialTheme.typography.labelSmall, color = accentColor)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onMprChange((mpr - 0.25).coerceAtLeast(1.0)) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease MPR", tint = accentColor)
                }
                Text(
                    text = "${MprLevels.format(mpr)} MPR",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                IconButton(
                    onClick = { onMprChange((mpr + 0.25).coerceAtMost(5.0)) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase MPR", tint = accentColor)
                }
            }
        }
        val position = ((mpr - 1.0) / 0.25).toFloat()
        val sliderState = remember { SliderState(position, 15, 0f..16f) } // 1.0..5.0 MPR in 0.25 steps
        // The +/- buttons change mpr from outside, so keep the slider in step with it.
        SideEffect { sliderState.value = position }
        Slider(
            state = sliderState,
            onValueChange = { idx ->
                sliderState.value = idx
                onMprChange((1.0 + idx.roundToInt() * 0.25).coerceIn(1.0, 5.0))
            },
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor
            )
        )
    }
}

@Composable
fun BullModeToggle(
    bullMode: BullMode,
    onSelect: (BullMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BullMode.entries.forEach { mode ->
            val selected = mode == bullMode
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(mode) },
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else CardElevated,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = mode.label,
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

@Composable
fun MarkCell(
    marks: Int,
    isClosed: Boolean,
    isDead: Boolean,
    color: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glyph = when (marks.coerceIn(0, 3)) {
        0 -> "·"
        1 -> "/"
        2 -> "X"
        else -> "⊗"
    }
    val bgColor = when {
        isDead -> Color(0xFF1E293B).copy(alpha = 0.5f)
        isClosed -> color.copy(alpha = 0.18f)
        else -> CardElevated
    }
    val textColor = when {
        isDead -> Color.Gray
        marks == 0 -> Color.Gray.copy(alpha = 0.6f)
        else -> color
    }
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = textColor
        )
    }
}

@Composable
fun CricketScoreboardCard(
    gameState: CricketGameState,
    editable: Boolean = false,
    highlightedTarget: CricketTarget? = null,
    onCycleMark: ((PlayerSide, CricketTarget) -> Unit)? = null,
    onSelectTarget: ((CricketTarget) -> Unit)? = null
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header Scores
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("YOU", style = MaterialTheme.typography.labelSmall, color = WinGreen)
                    Text(
                        "${gameState.player.score}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = WinGreen
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        "RD ${gameState.round}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    val diff = gameState.pointDiff
                    Text(
                        text = when {
                            diff > 0 -> "+$diff"
                            diff < 0 -> "$diff"
                            else -> "EVEN"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            diff > 0 -> WinGreen
                            diff < 0 -> ThreatRed
                            else -> Color.LightGray
                        }
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("OPPONENT", style = MaterialTheme.typography.labelSmall, color = ThreatRed)
                    Text(
                        "${gameState.opponent.score}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = ThreatRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 7 Cricket Target Rows
            CricketTarget.entries.forEach { target ->
                val isDead = gameState.isTargetDead(target)
                val isRecommended = highlightedTarget == target
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MarkCell(
                        marks = gameState.player.marksOn(target),
                        isClosed = gameState.player.isClosed(target),
                        isDead = isDead,
                        color = WinGreen,
                        onClick = if (editable && onCycleMark != null) {
                            { onCycleMark(PlayerSide.PLAYER, target) }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isRecommended -> PointGold.copy(alpha = 0.22f)
                                    isDead -> Color(0xFF0F172A)
                                    else -> CardElevated
                                }
                            )
                            .then(
                                if (isRecommended) Modifier.border(1.5.dp, PointGold, RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .then(
                                if (onSelectTarget != null) Modifier.clickable { onSelectTarget(target) }
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = target.label,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isRecommended -> PointGold
                                isDead -> Color.Gray
                                else -> Color.White
                            }
                        )
                    }

                    MarkCell(
                        marks = gameState.opponent.marksOn(target),
                        isClosed = gameState.opponent.isClosed(target),
                        isDead = isDead,
                        color = ThreatRed,
                        onClick = if (editable && onCycleMark != null) {
                            { onCycleMark(PlayerSide.OPPONENT, target) }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Miss / Single / Double / Triple (or 25 / 50 on the bull) buttons that log one dart at [target]. */
@Composable
fun DartPad(target: CricketTarget, bullMode: BullMode, enabled: Boolean, onLog: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Button(
            onClick = { onLog(0) },
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(containerColor = CardElevated),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) { Text("Miss", color = Color.LightGray) }

        bullMode.hitOptions(target).forEach { marks ->
            val (label, color) = when (marks) {
                1 -> (if (target.isBull) "25" else "Single") to MaterialTheme.colorScheme.secondary
                2 -> (if (target.isBull) "50" else "Double") to WinGreen
                else -> "Triple" to PointGold
            }
            Button(
                onClick = { onLog(marks) },
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = color),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) { Text(label, color = Color.Black, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun ProAdviceCard(
    advice: StrategyAdvice,
    modifier: Modifier = Modifier
) {
    val primary = advice.primary
    val badgeColor = when (primary.actionType) {
        TacticalActionType.CLOSE_TO_WIN -> WinGreen
        TacticalActionType.CLOSE_DEFENSE -> ThreatRed
        TacticalActionType.POINT_PRESSURE, TacticalActionType.CATCH_UP_POINT -> PointGold
        TacticalActionType.OPEN_TARGET -> MaterialTheme.colorScheme.secondary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.2f))
                        .border(2.dp, badgeColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = primary.target.shortLabel,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = badgeColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = primary.actionType.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = primary.headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Aim: ${primary.aimRing}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = primary.reasoning,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE2E8F0)
            )

            if (advice.turnPlan.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = CardElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "TURN PLAN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PointGold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        advice.turnPlan.forEach { step ->
                            Text(
                                text = "• $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (advice.alternatives.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Alternatives: " + advice.alternatives.joinToString("  |  ") {
                        "${it.target.label} (${it.actionType.label})"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = advice.mprCoachingNote,
                style = MaterialTheme.typography.labelSmall,
                color = WinGreen.copy(alpha = 0.9f)
            )
        }
    }
}
