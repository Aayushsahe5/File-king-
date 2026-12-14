package com.example.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderCrimson
import com.example.ui.theme.BrightAmber
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberCharcoal
import com.example.ui.theme.ForgedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TournamentGold
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun EmberMatrixGame(
    isPaused: Boolean,
    isGameOver: Boolean,
    resetKey: Int,
    onScoreChange: (Long) -> Unit,
    onLivesChange: (Int) -> Unit,
    onComboChange: (Int) -> Unit,
    onGameOver: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var round by remember(resetKey) { mutableIntStateOf(1) }
    var score by remember(resetKey) { mutableIntStateOf(0) }
    var lives by remember(resetKey) { mutableIntStateOf(3) }
    var isShowingSequence by remember(resetKey) { mutableStateOf(true) }
    var highlightedCell by remember(resetKey) { mutableIntStateOf(-1) }
    var feedbackCell by remember(resetKey) { mutableIntStateOf(-1) }
    var feedbackSuccess by remember(resetKey) { mutableStateOf(true) }
    var inputIndex by remember(resetKey) { mutableIntStateOf(0) }

    val gridDimension = if (round >= 5) 4 else 3
    val totalCells = gridDimension * gridDimension
    val sequence = remember(resetKey) { mutableStateListOf<Int>() }

    LaunchedEffect(resetKey, round, isPaused, isGameOver) {
        if (isPaused || isGameOver) return@LaunchedEffect
        isShowingSequence = true
        inputIndex = 0
        val seqLen = (2 + round).coerceAtMost(9)
        if (sequence.size != seqLen || round == 1 && sequence.isEmpty()) {
            sequence.clear()
            repeat(seqLen) {
                sequence.add(Random.nextInt(totalCells))
            }
        }
        delay(450L)
        for (cell in sequence) {
            highlightedCell = cell
            delay((460L - round * 22L).coerceAtLeast(220L))
            highlightedCell = -1
            delay(150L)
        }
        isShowingSequence = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            color = EmberCharcoal,
            border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(50),
        ) {
            Text(
                text = if (isShowingSequence) {
                    "ROUND $round • WATCH THE RUNES"
                } else {
                    "ROUND $round • TAP ${inputIndex + 1} / ${sequence.size}"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (isShowingSequence) BrightAmber else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (r in 0 until gridDimension) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (c in 0 until gridDimension) {
                        val idx = r * gridDimension + c
                        val isLit = highlightedCell == idx
                        val isTappedFeedback = feedbackCell == idx
                        val targetBg = when {
                            isLit -> TournamentGold
                            isTappedFeedback && feedbackSuccess -> SuccessEmerald
                            isTappedFeedback && !feedbackSuccess -> CrimsonPrimary
                            else -> ForgedSlate
                        }
                        val cellColor by animateColorAsState(targetValue = targetBg, label = "cell")

                        Surface(
                            color = cellColor,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isLit) 2.dp else 1.dp,
                                brush = Brush.linearGradient(
                                    if (isLit) listOf(BrightAmber, CrimsonPrimary)
                                    else listOf(BorderCrimson, TournamentGold.copy(alpha = 0.35f))
                                ),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isShowingSequence && !isPaused && !isGameOver) {
                                    if (sequence.isEmpty()) return@clickable
                                    val expected = sequence.getOrNull(inputIndex) ?: return@clickable
                                    if (idx == expected) {
                                        feedbackCell = idx
                                        feedbackSuccess = true
                                        inputIndex++
                                        score += 30 * round
                                        onScoreChange(score.toLong())
                                        onComboChange(round)
                                        if (inputIndex >= sequence.size) {
                                            score += 100
                                            onScoreChange(score.toLong())
                                            sequence.clear()
                                            round++
                                        }
                                    } else {
                                        feedbackCell = idx
                                        feedbackSuccess = false
                                        lives--
                                        onLivesChange(lives)
                                        if (lives <= 0) {
                                            onGameOver(score.toLong())
                                        } else {
                                            inputIndex = 0
                                        }
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (isLit) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
