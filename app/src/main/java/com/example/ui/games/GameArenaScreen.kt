package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GameRewardSummary
import com.example.data.model.MiniGameSpec
import com.example.ui.theme.BrightAmber
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberCharcoal
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TournamentGold
import kotlinx.coroutines.launch

@Composable
fun GameArenaScreen(
    game: MiniGameSpec,
    onSubmitScore: suspend (MiniGameSpec, Long) -> Result<GameRewardSummary>,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var score by remember { mutableLongStateOf(0L) }
    var lives by remember { mutableIntStateOf(3) }
    var combo by remember { mutableIntStateOf(1) }
    var isPaused by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var rewardSummary by remember { mutableStateOf<GameRewardSummary?>(null) }
    var resetKey by remember { mutableIntStateOf(0) }

    BackHandler {
        if (!isGameOver && !isPaused) {
            isPaused = true
        } else {
            onExit()
        }
    }

    fun handleGameOver(finalScore: Long) {
        if (isGameOver) return
        score = finalScore
        isGameOver = true
        isSaving = true
        scope.launch {
            onSubmitScore(game, finalScore)
                .onSuccess { summary -> rewardSummary = summary }
            isSaving = false
        }
    }

    fun restartGame() {
        score = 0L
        lives = 3
        combo = 1
        isPaused = false
        isGameOver = false
        isSaving = false
        rewardSummary = null
        resetKey++
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Arena HUD
            Surface(
                color = EmberCharcoal,
                border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onExit,
                            modifier = Modifier.testTag("arena_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Hub",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column {
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "SCORE $score  •  x$combo",
                                style = MaterialTheme.typography.labelSmall,
                                color = TournamentGold,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(lives.coerceAtLeast(0)) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Life",
                                tint = CrimsonPrimary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .padding(horizontal = 1.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { if (!isGameOver) isPaused = !isPaused },
                            modifier = Modifier.testTag("arena_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (isPaused) "Resume" else "Pause",
                                tint = TournamentGold,
                            )
                        }
                    }
                }
            }

            // Native 60fps Game Canvas
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (game.id) {
                    "fire_striker" -> FireStrikerGame(
                        isPaused = isPaused,
                        isGameOver = isGameOver,
                        resetKey = resetKey,
                        onScoreChange = { score = it },
                        onLivesChange = { lives = it },
                        onComboChange = { combo = it },
                        onGameOver = ::handleGameOver,
                    )
                    "crimson_drift" -> CrimsonDriftGame(
                        isPaused = isPaused,
                        isGameOver = isGameOver,
                        resetKey = resetKey,
                        onScoreChange = { score = it },
                        onLivesChange = { lives = it },
                        onComboChange = { combo = it },
                        onGameOver = ::handleGameOver,
                    )
                    "gold_bricks" -> GoldBrickBlitzGame(
                        isPaused = isPaused,
                        isGameOver = isGameOver,
                        resetKey = resetKey,
                        onScoreChange = { score = it },
                        onLivesChange = { lives = it },
                        onComboChange = { combo = it },
                        onGameOver = ::handleGameOver,
                    )
                    else -> EmberMatrixGame(
                        isPaused = isPaused,
                        isGameOver = isGameOver,
                        resetKey = resetKey,
                        onScoreChange = { score = it },
                        onLivesChange = { lives = it },
                        onComboChange = { combo = it },
                        onGameOver = ::handleGameOver,
                    )
                }
            }
        }

        // Pause Overlay
        if (isPaused && !isGameOver) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.82f))
                    .padding(24.dp),
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                    border = BorderStroke(1.dp, TournamentGold),
                    modifier = Modifier.fillMaxWidth(0.88f),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Text("GAME PAUSED", style = MaterialTheme.typography.headlineMedium, color = TournamentGold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Current Score: $score", style = MaterialTheme.typography.bodyLarge)
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { isPaused = false },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Resume Match", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = ::restartGame,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Restart", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Exit to Hub", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Game Over / Cloud Reward Overlay
        if (isGameOver) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.86f))
                    .padding(24.dp),
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                    border = BorderStroke(1.5.dp, TournamentGold),
                    modifier = Modifier.fillMaxWidth(0.92f),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = TournamentGold,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("MATCH COMPLETE", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "FINAL SCORE: $score",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        if (isSaving) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = TournamentGold, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Syncing score & coins to cloud...", style = MaterialTheme.typography.bodyMedium)
                            }
                        } else if (rewardSummary != null) {
                            val summary = rewardSummary!!
                            Surface(
                                color = TournamentGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(14.dp),
                                ) {
                                    if (summary.isNewBest) {
                                        Text(
                                            text = "NEW PERSONAL BEST!",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CrimsonPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.MonetizationOn,
                                            contentDescription = null,
                                            tint = TournamentGold,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "+${summary.coinsEarned} Fire Coins  •  +${summary.xpEarned} XP",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = BrightAmber,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = ::restartGame,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("arena_play_again_button"),
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Play Again", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("arena_exit_button"),
                        ) {
                            Text("Back to 4K Hub", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
