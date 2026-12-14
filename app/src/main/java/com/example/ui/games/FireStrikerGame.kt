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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.ui.theme.BrightAmber
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TournamentGold
import kotlin.math.hypot
import kotlin.random.Random

private data class PlasmaBolt(var x: Float, var y: Float)
private data class EnemyDrone(var x: Float, var y: Float, val radius: Float, val speed: Float, var hp: Int, val isElite: Boolean)
private data class GoldOrb(var x: Float, var y: Float, val speed: Float)
private data class SparkParticle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Color)

@Composable
fun FireStrikerGame(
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
    var playerX by remember(resetKey) { mutableFloatStateOf(-1f) }
    var score by remember(resetKey) { mutableIntStateOf(0) }
    var lives by remember(resetKey) { mutableIntStateOf(3) }
    var combo by remember(resetKey) { mutableIntStateOf(1) }
    var frameTick by remember(resetKey) { mutableIntStateOf(0) }

    val bolts = remember(resetKey) { mutableListOf<PlasmaBolt>() }
    val enemies = remember(resetKey) { mutableListOf<EnemyDrone>() }
    val goldOrbs = remember(resetKey) { mutableListOf<GoldOrb>() }
    val particles = remember(resetKey) { mutableListOf<SparkParticle>() }
    val stars = remember { List(45) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 2.5f + 1f) } }

    LaunchedEffect(resetKey, isPaused, isGameOver, arenaSize) {
        if (arenaSize.width <= 0 || arenaSize.height <= 0 || isPaused || isGameOver) return@LaunchedEffect
        val w = arenaSize.width.toFloat()
        val h = arenaSize.height.toFloat()
        if (playerX < 0f) playerX = w / 2f

        var lastTime = 0L
        var fireTimer = 0f
        var spawnTimer = 0f
        var orbTimer = 0f
        var rapidFireTimer = 0f

        while (!isPaused && !isGameOver) {
            withFrameNanos { now ->
                if (lastTime == 0L) {
                    lastTime = now
                    return@withFrameNanos
                }
                val dt = ((now - lastTime) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastTime = now

                fireTimer += dt
                spawnTimer += dt
                orbTimer += dt
                if (rapidFireTimer > 0f) rapidFireTimer -= dt

                val fireInterval = if (rapidFireTimer > 0f) 0.11f else 0.19f
                if (fireTimer >= fireInterval) {
                    fireTimer = 0f
                    val shipY = h - 96f
                    bolts.add(PlasmaBolt(playerX - 18f, shipY - 24f))
                    bolts.add(PlasmaBolt(playerX + 18f, shipY - 24f))
                }

                val spawnInterval = (0.68f - (score / 2500f).coerceAtMost(0.36f))
                if (spawnTimer >= spawnInterval) {
                    spawnTimer = 0f
                    val elite = Random.nextFloat() < 0.22f
                    val r = if (elite) 34f else 23f
                    enemies.add(
                        EnemyDrone(
                            x = r + Random.nextFloat() * (w - r * 2f).coerceAtLeast(10f),
                            y = -r,
                            radius = r,
                            speed = (190f + (score * 0.22f).coerceAtMost(280f)) * (if (elite) 0.85f else 1.05f),
                            hp = if (elite) 3 else 1,
                            isElite = elite,
                        )
                    )
                }

                if (orbTimer >= 5.5f) {
                    orbTimer = 0f
                    goldOrbs.add(
                        GoldOrb(
                            x = 36f + Random.nextFloat() * (w - 72f).coerceAtLeast(10f),
                            y = -24f,
                            speed = 180f,
                        )
                    )
                }

                // Move bolts
                val boltIter = bolts.iterator()
                while (boltIter.hasNext()) {
                    val b = boltIter.next()
                    b.y -= 860f * dt
                    if (b.y < -30f) boltIter.remove()
                }

                // Move gold orbs
                val shipY = h - 96f
                val orbIter = goldOrbs.iterator()
                while (orbIter.hasNext()) {
                    val o = orbIter.next()
                    o.y += o.speed * dt
                    if (hypot(o.x - playerX, o.y - shipY) < 48f) {
                        score += 50 * combo
                        rapidFireTimer = 4.5f
                        onScoreChange(score.toLong())
                        repeat(10) {
                            particles.add(
                                SparkParticle(
                                    x = o.x, y = o.y,
                                    vx = (Random.nextFloat() - 0.5f) * 320f,
                                    vy = (Random.nextFloat() - 0.5f) * 320f,
                                    life = 0.45f,
                                    color = BrightAmber,
                                )
                            )
                        }
                        orbIter.remove()
                    } else if (o.y > h + 40f) {
                        orbIter.remove()
                    }
                }

                // Move enemies & collisions
                val enemyIter = enemies.listIterator()
                while (enemyIter.hasNext()) {
                    val en = enemyIter.next()
                    en.y += en.speed * dt

                    var destroyed = false
                    val bIt = bolts.iterator()
                    while (bIt.hasNext()) {
                        val b = bIt.next()
                        if (hypot(en.x - b.x, en.y - b.y) < en.radius + 10f) {
                            bIt.remove()
                            en.hp--
                            if (en.hp <= 0) {
                                destroyed = true
                                val pts = (if (en.isElite) 40 else 15) * combo
                                score += pts
                                combo = (combo + 1).coerceAtMost(8)
                                onScoreChange(score.toLong())
                                onComboChange(combo)
                                repeat(if (en.isElite) 14 else 8) {
                                    particles.add(
                                        SparkParticle(
                                            x = en.x, y = en.y,
                                            vx = (Random.nextFloat() - 0.5f) * 360f,
                                            vy = (Random.nextFloat() - 0.5f) * 360f,
                                            life = 0.42f,
                                            color = if (en.isElite) TournamentGold else EmberGlow,
                                        )
                                    )
                                }
                                break
                            }
                        }
                    }

                    if (destroyed) {
                        enemyIter.remove()
                        continue
                    }

                    if (hypot(en.x - playerX, en.y - shipY) < en.radius + 28f) {
                        enemyIter.remove()
                        lives--
                        combo = 1
                        onLivesChange(lives)
                        onComboChange(combo)
                        repeat(16) {
                            particles.add(
                                SparkParticle(
                                    x = playerX, y = shipY,
                                    vx = (Random.nextFloat() - 0.5f) * 420f,
                                    vy = (Random.nextFloat() - 0.5f) * 420f,
                                    life = 0.55f,
                                    color = CrimsonPrimary,
                                )
                            )
                        }
                        if (lives <= 0) {
                            onGameOver(score.toLong())
                            return@withFrameNanos
                        }
                        continue
                    }

                    if (en.y > h + en.radius + 20f) {
                        enemyIter.remove()
                        combo = 1
                        onComboChange(combo)
                    }
                }

                // Particles
                val pIt = particles.iterator()
                while (pIt.hasNext()) {
                    val p = pIt.next()
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.life -= dt
                    if (p.life <= 0f) pIt.remove()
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
                        playerX = offset.x.coerceIn(42f, arenaSize.width - 42f)
                    }
                }
            }
            .pointerInput(isPaused, isGameOver) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    if (!isPaused && !isGameOver && arenaSize.width > 0) {
                        val current = if (playerX < 0f) arenaSize.width / 2f else playerX
                        playerX = (current + dragAmount.x).coerceIn(42f, arenaSize.width - 42f)
                    }
                }
            }
    ) {
        val tick = frameTick // subscribe to frame redraws
        val w = size.width
        val h = size.height
        val shipX = if (playerX < 0f) w / 2f else playerX
        val shipY = h - 96f

        // Animated cyber starfield
        stars.forEachIndexed { idx, (sx, sy, r) ->
            val yPos = ((sy * h) + tick * (1.2f + (idx % 3))) % h
            drawCircle(
                color = if (idx % 4 == 0) TournamentGold.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.25f),
                radius = r,
                center = Offset(sx * w, yPos),
            )
        }

        // Plasma bolts
        bolts.forEach { b ->
            drawRect(
                brush = Brush.verticalGradient(listOf(BrightAmber, CrimsonPrimary)),
                topLeft = Offset(b.x - 3.5f, b.y - 18f),
                size = Size(7f, 24f),
            )
        }

        // Gold rapid-fire orbs
        goldOrbs.forEach { o ->
            drawCircle(
                color = TournamentGold.copy(alpha = 0.28f),
                radius = 24f,
                center = Offset(o.x, o.y),
            )
            drawCircle(
                color = BrightAmber,
                radius = 14f,
                center = Offset(o.x, o.y),
            )
        }

        // Enemy drones
        enemies.forEach { en ->
            drawCircle(
                color = if (en.isElite) TournamentGold.copy(alpha = 0.25f) else CrimsonPrimary.copy(alpha = 0.25f),
                radius = en.radius + 7f,
                center = Offset(en.x, en.y),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (en.isElite) listOf(BrightAmber, CrimsonPrimary) else listOf(EmberGlow, Color(0xFF7A0D18)),
                    center = Offset(en.x, en.y),
                    radius = en.radius,
                ),
                radius = en.radius,
                center = Offset(en.x, en.y),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.4f),
                radius = en.radius * 0.35f,
                center = Offset(en.x, en.y),
            )
        }

        // Particles
        particles.forEach { p ->
            drawCircle(
                color = p.color.copy(alpha = (p.life * 2f).coerceIn(0f, 1f)),
                radius = 4.5f,
                center = Offset(p.x, p.y),
            )
        }

        // Thruster exhaust glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BrightAmber.copy(alpha = 0.85f), Color.Transparent),
                center = Offset(shipX, shipY + 34f),
                radius = 32f,
            ),
            radius = 32f,
            center = Offset(shipX, shipY + 34f),
        )

        // Fire Striker Delta Jet
        val shipPath = Path().apply {
            moveTo(shipX, shipY - 34f)
            lineTo(shipX - 32f, shipY + 26f)
            lineTo(shipX - 10f, shipY + 16f)
            lineTo(shipX, shipY + 28f)
            lineTo(shipX + 10f, shipY + 16f)
            lineTo(shipX + 32f, shipY + 26f)
            close()
        }
        drawPath(
            path = shipPath,
            brush = Brush.verticalGradient(listOf(TournamentGold, CrimsonPrimary)),
        )
        drawPath(
            path = shipPath,
            color = BrightAmber,
            style = Stroke(width = 2.5f),
        )
    }
}
