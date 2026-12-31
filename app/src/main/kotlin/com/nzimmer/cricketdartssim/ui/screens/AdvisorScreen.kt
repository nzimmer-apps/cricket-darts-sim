package com.nzimmer.cricketdartssim.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.nzimmer.cricketdartssim.domain.PlayerSide
import com.nzimmer.cricketdartssim.ui.CricketViewModel
import com.nzimmer.cricketdartssim.ui.components.BullModeToggle
import com.nzimmer.cricketdartssim.ui.components.CricketScoreboardCard
import com.nzimmer.cricketdartssim.ui.components.DartPad
import com.nzimmer.cricketdartssim.ui.components.MprSelector
import com.nzimmer.cricketdartssim.ui.components.ProAdviceCard
import com.nzimmer.cricketdartssim.ui.theme.CardDark
import com.nzimmer.cricketdartssim.ui.theme.ThreatRed
import com.nzimmer.cricketdartssim.ui.theme.WinGreen
import java.io.File

@Composable
fun AdvisorScreen(viewModel: CricketViewModel, onPlayBot: () -> Unit) {
    val state by viewModel.advisorState.collectAsState()
    val botState by viewModel.botState.collectAsState()
    var confirmPlay by rememberSaveable { mutableStateOf(false) }
    val playFromHere = {
        confirmPlay = false
        viewModel.playAdvisorBoard()
        onPlayBot()
    }
    val context = LocalContext.current

    // Saveable: Android may rebuild this screen (rotation, low memory) while the camera app is open.
    var pendingPhotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
        if (success && uri != null) {
            viewModel.scanBoardImage(context, uri, deleteAfter = true)
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.scanBoardImage(context, uri)
        }
    }

    if (confirmPlay) {
        AlertDialog(
            onDismissRequest = { confirmPlay = false },
            title = { Text("Replace your VS Bot match?") },
            text = { Text("The match in progress will be lost.") },
            confirmButton = { TextButton(onClick = playFromHere) { Text("Play from here") } },
            dismissButton = { TextButton(onClick = { confirmPlay = false }) { Text("Cancel") } }
        )
    }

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
                        "Live Throw Advisor",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        "Snap a scoreboard photo or tap marks to analyze",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                IconButton(onClick = { viewModel.resetAdvisorBoard() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset Board", tint = Color(0xFF94A3B8))
                }
            }
        }

        // Camera & Gallery Scan Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val uri = createTempImageUri(context)
                        pendingPhotoUri = uri
                        takePictureLauncher.launch(uri)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Snap Board")
                }

                FilledTonalButton(
                    onClick = {
                        pickMediaLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Photo")
                }
            }
        }

        if (state.isScanning) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        state.ocrStatus?.let { status ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Pro Advice Card (Top-level visibility)
        item {
            ProAdviceCard(advice = state.advice)
        }

        // Interactive Quick-Tap Scoreboard
        item {
            CricketScoreboardCard(
                gameState = state.gameState,
                editable = true,
                highlightedTarget = state.advice.primary.target,
                onCycleMark = { side, target -> viewModel.cycleAdvisorMark(side, target) },
                onSelectTarget = { viewModel.pickAdvisorTarget(it) }
            )
        }

        // One-tap dart logging: marks, points and darts left together
        item {
            val yours = state.logSide == PlayerSide.PLAYER
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Whose dart?", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = yours,
                                onClick = { viewModel.setAdvisorLogSide(PlayerSide.PLAYER) },
                                label = { Text("You") }
                            )
                            FilterChip(
                                selected = !yours,
                                onClick = { viewModel.setAdvisorLogSide(PlayerSide.OPPONENT) },
                                label = { Text("Opponent") }
                            )
                        }
                    }
                    Text(
                        "Log ${if (yours) "your" else "opponent's"} dart on ${state.logTarget.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (yours) WinGreen else ThreatRed
                    )
                    Text(
                        "Tap a number above to switch",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(Modifier.height(8.dp))
                    DartPad(
                        target = state.logTarget,
                        bullMode = state.gameState.bullMode,
                        enabled = !state.gameState.isGameOver,
                        onLog = { viewModel.logAdvisorDart(it) }
                    )
                }
            }
        }

        // Quick Score Adjusters
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Scores (type or adjust)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScoreAdjustRow(
                            label = "You",
                            color = WinGreen,
                            score = state.gameState.player.score,
                            onScore = { viewModel.setAdvisorScore(PlayerSide.PLAYER, it) },
                            modifier = Modifier.weight(1f)
                        )
                        ScoreAdjustRow(
                            label = "Opp",
                            color = ThreatRed,
                            score = state.gameState.opponent.score,
                            onScore = { viewModel.setAdvisorScore(PlayerSide.OPPONENT, it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Finish this board against the bot
        item {
            Column {
                Button(
                    onClick = { if (botState.inProgress) confirmPlay = true else playFromHere() },
                    enabled = !state.gameState.isGameOver,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Play from here")
                }
                Text(
                    "One practice leg against the bot at the MPRs below. You throw first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }

        // Darts Remaining + Bull Mode + MPR Settings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Darts Left in Turn", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 2, 1).forEach { d ->
                                FilterChip(
                                    selected = state.gameState.dartsRemaining == d,
                                    onClick = { viewModel.setAdvisorDartsRemaining(d) },
                                    label = { Text("$d") }
                                )
                            }
                        }
                    }

                    BullModeToggle(
                        bullMode = state.gameState.bullMode,
                        onSelect = { viewModel.setAdvisorBullMode(it) }
                    )

                    MprSelector(
                        label = "Your Skill Level",
                        mpr = state.myMpr,
                        onMprChange = { viewModel.setAdvisorMpr(myMpr = it) },
                        accentColor = WinGreen
                    )

                    MprSelector(
                        label = "Opponent Skill Level",
                        mpr = state.opponentMpr,
                        onMprChange = { viewModel.setAdvisorMpr(opponentMpr = it) },
                        accentColor = ThreatRed
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreAdjustRow(
    label: String,
    color: Color,
    score: Int,
    onScore: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = if (score == 0) "" else "$score",
            onValueChange = { text -> onScore(text.filter { it in '0'..'9' }.take(4).toIntOrNull() ?: 0) },
            label = { Text(label) },
            placeholder = { Text("0") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            colors = OutlinedTextFieldDefaults.colors(
                focusedLabelColor = color,
                unfocusedLabelColor = color,
                focusedBorderColor = color
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(
                onClick = { onScore(score - 20) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.weight(1f).height(34.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
            ) { Text("-20", style = MaterialTheme.typography.labelSmall) }
            OutlinedButton(
                onClick = { onScore(score + 20) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.weight(1f).height(34.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
            ) { Text("+20", style = MaterialTheme.typography.labelSmall) }
            OutlinedButton(
                onClick = { onScore(score + 19) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.weight(1f).height(34.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
            ) { Text("+19", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

private fun createTempImageUri(context: Context): Uri {
    val dir = File(context.cacheDir, "scans").apply { mkdirs() }
    val file = File(dir, "cricket_scan_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
