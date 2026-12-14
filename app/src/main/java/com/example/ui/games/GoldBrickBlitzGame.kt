package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.ui.theme.BrightAmber
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TournamentGold
import kotlin.math.abs

private data class BrickBlock(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    var hp: Int,
    val isGold: Boolean,
)

@Composable
fun GoldBrickBlitzGame(
    isPaused: Boolean,
    isGameOver: Boolean,
    resetKey: Int,
    onScoreChange: (Long) -> Unit,
    onLivesChange: (Int) -> Unit,
    onComboChange: (Int) -> Unit,
    onGameOver: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var arenaSize by remember { mutableStateOf(IntSize.Zero) }
    var paddleX by remember(resetKey) { mutableFloatStateOf(-1f) }
    var ballX by remember(resetKey) { mutableFloatStateOf(-1f) }
    var ballY by remember(resetKey) { mutableFloatStateOf(-1f) }
    var ballVx by remember(resetKey) { mutableFloatStateOf(320f) }
    var ballVy by remember(resetKey) { mutableFloatStateOf(-420f) }
    var score by remember(resetKey) { mutableIntStateOf(0) }
    var lives by remember(resetKey) { mutableIntStateOf(3) }
    var combo by remember(resetKey) { mutableIntStateOf(1) }
    var frameTick by remember(resetKey) { mutableIntStateOf(0) }

    val bricks = remember(resetKey) { mutableListOf<BrickBlock>() }

    fun buildBricks(w: Float) {
        bricks.clear()
        val cols = 6
        val rows = 5
        val gap = 10f
        val margin = 20f
        val brickW = (w - margin * 2f - gap * (cols - 1)) / cols
        val brickH = 34f
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val isGold = (r + c) % 3 == 0
                bricks.add(
                    BrickBlock(
                        left = margin + c * (brickW + gap),
                        top = 40f + r * (brickH + gap),
                        width = brickW,
                        height = brickH,
                        hp = if (isGold) 2 else 1,
                        isGold = isGold,
                    )
                )
            }
        }
    }

    LaunchedEffect(resetKey, arenaSize) {
        if (arenaSize.width > 0 && arenaSize.height > 0 && bricks.isEmpty()) {
            val w = arenaSize.width.toFloat()
            val h = arenaSize.height.toFloat()
            paddleX = w / 2f
            ballX = w / 2f
            ballY = h - 160f
            buildBricks(w)
        }
    }

    LaunchedEffect(resetKey, isPaused, isGameOver, arenaSize) {
        if (arenaSize.width <= 0 || arenaSize.height <= 0 || isPaused || isGameOver) return@LaunchedEffect
        val w = arenaSize.width.toFloat()
        val h = arenaSize.height.toFloat()
        val paddleW = (w * 0.28f).coerceIn(130f, 220f)
        val paddleY = h - 105f
        val ballRadius = 13f
        var lastTime = 0L

        while (!isPaused && !isGameOver) {
            withFrameNanos { now ->
                if (lastTime == 0L) {
                    lastTime = now
                    return@withFrameNanos
                }
                val dt = ((now - lastTime) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastTime = now

                ballX += ballVx * dt
                ballY += ballVy * dt

                if (ballX - ballRadius < 0f) {
                    ballX = ballRadius
                    ballVx = abs(ballVx)
                } else if (ballX + ballRadius > w) {
                    ballX = w - ballRadius
                    ballVx = -abs(ballVx)
                }
                if (ballY - ballRadius < 0f) {
                    ballY = ballRadius
                    ballVy = abs(ballVy)
                }

                // Paddle bounce
                if (ballVy > 0f &&
                    ballY + ballRadius >= paddleY &&
                    ballY - ballRadius <= paddleY + 22f &&
                    ballX in (paddleX - paddleW / 2f - 10f)..(paddleX + paddleW / 2f + 10f)
                ) {
                    val hitRatio = ((ballX - paddleX) / (paddleW / 2f)).coerceIn(-1f, 1f)
                    ballVx = hitRatio * 520f
                    ballVy = -abs(ballVy)
                    combo = 1
                    onComboChange(combo)
                }

                // Brick collisions
                val iter = bricks.iterator()
                while (iter.hasNext()) {
                    val br = iter.next()
                    if (ballX + ballRadius >= br.left &&
                        ballX - ballRadius <= br.left + br.width &&
                        ballY + ballRadius >= br.top &&
                        ballY - ballRadius <= br.top + br.height
                    ) {
                        ballVy = -ballVy
                        br.hp--
                        if (br.hp <= 0) {
                            iter.remove()
                            score += (if (br.isGold) 35 else 20) * combo
                            combo = (combo + 1).coerceAtMost(8)
                            onScoreChange(score.toLong())
                            onComboChange(combo)
                        } else {
                            score += 10
                            onScoreChange(score.toLong())
                        }
                        break
                    }
                }

                if (bricks.isEmpty()) {
                    score += 200
                    onScoreChange(score.toLong())
                    buildBricks(w)
                    ballVx *= 1.08f
                    ballVy = -abs(ballVy * 1.08f)
                }

                if (ballY - ballRadius > h) {
                    lives--
                    combo = 1
                    onLivesChange(lives)
                    onComboChange(combo)
                    if (lives <= 0) {
                        onGameOver(score.toLong())
                        return@withFrameNanos
                    }
                    ballX = paddleX
                    ballY = paddleY - 30f
                    ballVy = -abs(ballVy)
                }
                frameTick++
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .onSizeChanged { arenaSize = it }
            .pointerInput(isPaused, isGameOver) {
                detectTapGestures { offset ->
                    if (!isPaused && !isGameOver && arenaSize.width > 0) {
                        val half = (arenaSize.width * 0.28f).coerceIn(130f, 220f) / 2f
                        paddleX = offset.x.coerceIn(half, arenaSize.width - half)
                    }
                }
            }
            .pointerInput(isPaused, isGameOver) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    if (!isPaused && !isGameOver && arenaSize.width > 0) {
                        val half = (arenaSize.width * 0.28f).coerceIn(130f, 220f) / 2f
                        val current = if (paddleX < 0f) arenaSize.width / 2f else paddleX
                        paddleX = (current + dragAmount.x).coerceIn(half, arenaSize.width - half)
                    }
                }
            }
    ) {
        val unusedTick = frameTick
        val w = size.width
        val h = size.height
        val paddleW = (w * 0.28f).coerceIn(130f, 220f)
        val px = if (paddleX < 0f) w / 2f else paddleX
        val py = h - 105f

        // Bricks
        bricks.forEach { br ->
            val brush = if (br.isGold) {
                Brush.horizontalGradient(listOf(TournamentGold, BrightAmber))
            } else {
                Brush.horizontalGradient(listOf(CrimsonPrimary, EmberGlow))
            }
            drawRoundRect(
                brush = brush,
                topLeft = Offset(br.left, br.top),
                size = Size(br.width, br.height),
                cornerRadius = CornerRadius(8f, 8f),
            )
        }

        // Paddle
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(CrimsonPrimary, TournamentGold, CrimsonPrimary)),
            topLeft = Offset(px - paddleW / 2f, py),
            size = Size(paddleW, 20f),
            cornerRadius = CornerRadius(10f, 10f),
        )

        // Molten Gold Energy Ball
        val bx = if (ballX < 0f) w / 2f else ballX
        val by = if (ballY < 0f) h - 160f else ballY
        drawCircle(
            color = TournamentGold.copy(alpha = 0.28f),
            radius = 22f,
            center = Offset(bx, by),
        )
        drawCircle(
            color = BrightAmber,
            radius = 13f,
            center = Offset(bx, by),
        )
    }
}
