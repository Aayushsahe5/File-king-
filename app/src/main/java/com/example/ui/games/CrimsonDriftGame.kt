package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.ui.theme.BrightAmber
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberCharcoal
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TournamentGold
import kotlin.math.abs
import kotlin.random.Random

private data class RoadItem(var lane: Int, var y: Float, val isCoin: Boolean)

@Composable
fun CrimsonDriftGame(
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
    var targetLane by remember(resetKey) { mutableIntStateOf(1) }
    var currentLanePos by remember(resetKey) { mutableFloatStateOf(1f) }
    var score by remember(resetKey) { mutableIntStateOf(0) }
    var lives by remember(resetKey) { mutableIntStateOf(3) }
    var combo by remember(resetKey) { mutableIntStateOf(1) }
    var roadOffset by remember(resetKey) { mutableFloatStateOf(0f) }
    var frameTick by remember(resetKey) { mutableIntStateOf(0) }

    val items = remember(resetKey) { mutableListOf<RoadItem>() }

    LaunchedEffect(resetKey, isPaused, isGameOver, arenaSize) {
        if (arenaSize.width <= 0 || arenaSize.height <= 0 || isPaused || isGameOver) return@LaunchedEffect
        val h = arenaSize.height.toFloat()
        var lastTime = 0L
        var spawnTimer = 0f
        var distanceAcc = 0f

        while (!isPaused && !isGameOver) {
            withFrameNanos { now ->
                if (lastTime == 0L) {
                    lastTime = now
                    return@withFrameNanos
                }
                val dt = ((now - lastTime) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastTime = now

                val speed = 420f + (score * 0.35f).coerceAtMost(500f)
                roadOffset = (roadOffset + speed * dt) % 120f
                currentLanePos += (targetLane - currentLanePos) * (14f * dt).coerceAtMost(1f)

                distanceAcc += dt
                if (distanceAcc >= 0.35f) {
                    distanceAcc = 0f
                    score += 5
                    onScoreChange(score.toLong())
                }

                spawnTimer += dt
                val spawnEvery = (0.78f - (score / 3000f).coerceAtMost(0.38f))
                if (spawnTimer >= spawnEvery) {
                    spawnTimer = 0f
                    val lane = Random.nextInt(3)
                    val isCoin = Random.nextFloat() < 0.38f
                    items.add(RoadItem(lane = lane, y = -80f, isCoin = isCoin))
                }

                val carY = h - 140f
                val iter = items.iterator()
                while (iter.hasNext()) {
                    val item = iter.next()
                    item.y += speed * dt
                    val hitLane = abs(item.lane - currentLanePos) < 0.42f
                    val hitY = abs(item.y - carY) < 64f
                    if (hitLane && hitY) {
                        iter.remove()
                        if (item.isCoin) {
                            score += 45 * combo
                            combo = (combo + 1).coerceAtMost(6)
                            onScoreChange(score.toLong())
                            onComboChange(combo)
                        } else {
                            lives--
                            combo = 1
                            onLivesChange(lives)
                            onComboChange(combo)
                            if (lives <= 0) {
                                onGameOver(score.toLong())
                                return@withFrameNanos
                            }
                        }
                    } else if (item.y > h + 100f) {
                        iter.remove()
                    }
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
                        if (offset.x < arenaSize.width / 2f) {
                            targetLane = (targetLane - 1).coerceAtLeast(0)
                        } else {
                            targetLane = (targetLane + 1).coerceAtMost(2)
                        }
                    }
                }
            }
            .pointerInput(isPaused, isGameOver) {
                var accum = 0f
                detectHorizontalDragGestures(
                    onDragStart = { accum = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        if (!isPaused && !isGameOver) {
                            accum += dragAmount
                            if (accum > 48f) {
                                targetLane = (targetLane + 1).coerceAtMost(2)
                                accum = 0f
                            } else if (accum < -48f) {
                                targetLane = (targetLane - 1).coerceAtLeast(0)
                                accum = 0f
                            }
                        }
                    }
                )
            }
    ) {
        val unusedTick = frameTick
        val w = size.width
        val h = size.height
        val roadWidth = (w * 0.84f).coerceAtMost(540f)
        val roadLeft = (w - roadWidth) / 2f
        val laneWidth = roadWidth / 3f

        // Track surface
        drawRect(
            color = EmberCharcoal,
            topLeft = Offset(roadLeft, 0f),
            size = Size(roadWidth, h),
        )
        // Crimson shoulder lines
        drawRect(color = CrimsonPrimary, topLeft = Offset(roadLeft, 0f), size = Size(6f, h))
        drawRect(color = CrimsonPrimary, topLeft = Offset(roadLeft + roadWidth - 6f, 0f), size = Size(6f, h))

        // Dashed gold lane dividers
        for (laneIdx in 1..2) {
            val x = roadLeft + laneIdx * laneWidth
            var y = roadOffset - 120f
            while (y < h) {
                drawRect(
                    color = TournamentGold.copy(alpha = 0.45f),
                    topLeft = Offset(x - 3f, y),
                    size = Size(6f, 58f),
                )
                y += 120f
            }
        }

        // Road items (Coins & Rivals)
        items.forEach { item ->
            val cx = roadLeft + (item.lane + 0.5f) * laneWidth
            if (item.isCoin) {
                drawCircle(color = TournamentGold.copy(alpha = 0.25f), radius = 26f, center = Offset(cx, item.y))
                drawCircle(color = BrightAmber, radius = 16f, center = Offset(cx, item.y))
            } else {
                drawRoundRect(
                    color = Color(0xFF49111C),
                    topLeft = Offset(cx - 28f, item.y - 46f),
                    size = Size(56f, 92f),
                    cornerRadius = CornerRadius(14f, 14f),
                )
                drawRoundRect(
                    color = EmberGlow,
                    topLeft = Offset(cx - 20f, item.y + 28f),
                    size = Size(40f, 10f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
            }
        }

        // Player Hypercar
        val playerCx = roadLeft + (currentLanePos + 0.5f) * laneWidth
        val playerY = h - 140f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(TournamentGold, CrimsonPrimary)),
            topLeft = Offset(playerCx - 30f, playerY - 48f),
            size = Size(60f, 96f),
            cornerRadius = CornerRadius(16f, 16f),
        )
        // Windshield
        drawRoundRect(
            color = ObsidianBg,
            topLeft = Offset(playerCx - 20f, playerY - 22f),
            size = Size(40f, 26f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        // Headlights
        drawCircle(color = BrightAmber, radius = 6f, center = Offset(playerCx - 18f, playerY - 42f))
        drawCircle(color = BrightAmber, radius = 6f, center = Offset(playerCx + 18f, playerY - 42f))
    }
}
