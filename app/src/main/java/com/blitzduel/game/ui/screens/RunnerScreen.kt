package com.blitzduel.game.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blitzduel.game.audio.HapticsHelper
import com.blitzduel.game.audio.SoundEffects
import com.blitzduel.game.game.GameSettings
import com.blitzduel.game.game.GameStrings
import com.blitzduel.game.game.ObstacleKind
import com.blitzduel.game.game.Player
import com.blitzduel.game.game.RunnerAvatar
import com.blitzduel.game.game.RunnerEngine
import com.blitzduel.game.game.RunnerEvent
import com.blitzduel.game.game.RunnerState
import com.blitzduel.game.ui.components.Particle
import com.blitzduel.game.ui.components.drawStar
import com.blitzduel.game.ui.components.playerColor
import com.blitzduel.game.ui.theme.ArenaBackground
import com.blitzduel.game.ui.theme.DangerRed
import com.blitzduel.game.ui.theme.FakeOrange
import com.blitzduel.game.ui.theme.GoldStar
import com.blitzduel.game.ui.theme.PlayerOneCyan
import com.blitzduel.game.ui.theme.PlayerOneTint
import com.blitzduel.game.ui.theme.PlayerTwoCoral
import com.blitzduel.game.ui.theme.PlayerTwoTint
import com.blitzduel.game.ui.theme.TextSecondary
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun RunnerScreen(
    roundKey: Int,
    paused: Boolean,
    strings: GameStrings,
    settings: GameSettings,
    soundEffects: SoundEffects,
    haptics: HapticsHelper,
    centerBar: @Composable () -> Unit,
    onRoundFinished: (winner: Player, detail: String) -> Unit
) {
    val engine = remember { RunnerEngine() }
    var state by remember(roundKey) { mutableStateOf(engine.createRound()) }
    var reported by remember(roundKey) { mutableStateOf(false) }
    var shakeP1 by remember(roundKey) { mutableFloatStateOf(0f) }
    var shakeP2 by remember(roundKey) { mutableFloatStateOf(0f) }

    val particlesP1 = remember(roundKey) { mutableStateListOf<Particle>() }
    val particlesP2 = remember(roundKey) { mutableStateListOf<Particle>() }

    fun spawnBurst(
        targetList: MutableList<Particle>,
        nx: Float,
        ny: Float,
        color: Color,
        count: Int,
        speed: Float = 0.5f
    ) {
        repeat(count) {
            val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
            val mag = (0.35f + Random.nextFloat() * 0.65f) * speed
            targetList += Particle(
                x = nx,
                y = ny,
                vx = cos(angle) * mag,
                vy = sin(angle) * mag,
                radius = 4f + Random.nextFloat() * 6f,
                color = color,
                life = 0.45f + Random.nextFloat() * 0.25f,
                maxLife = 0.70f
            )
        }
    }

    fun stepParticles(list: MutableList<Particle>, dt: Float) {
        val it = list.listIterator()
        while (it.hasNext()) {
            val p = it.next()
            val newLife = p.life - dt
            if (newLife <= 0f) {
                it.remove()
            } else {
                it.set(
                    p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        vy = p.vy - 0.9f * dt,
                        life = newLife
                    )
                )
            }
        }
    }

    // 60fps simulation loop
    LaunchedEffect(roundKey, paused) {
        if (paused) return@LaunchedEffect
        var lastNs = withFrameNanos { it }
        while (!state.isFinished && !paused) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
            lastNs = nowNs

            val (next, events) = engine.tick(state, dt)
            state = next
            stepParticles(particlesP1, dt)
            stepParticles(particlesP2, dt)
            shakeP1 = (shakeP1 - dt * 55f).coerceAtLeast(0f)
            shakeP2 = (shakeP2 - dt * 55f).coerceAtLeast(0f)

            events.forEach { ev ->
                when (ev) {
                    RunnerEvent.CountdownTick -> {
                        soundEffects.play(SoundEffects.Effect.COUNTDOWN_BEEP)
                        haptics.tap()
                    }
                    is RunnerEvent.StarPicked -> {
                        soundEffects.play(SoundEffects.Effect.STAR)
                        haptics.tap()
                        val list = if (ev.player == Player.ONE) particlesP1 else particlesP2
                        spawnBurst(list, ev.starX, ev.starY, GoldStar, 10, 0.55f)
                    }
                    is RunnerEvent.Crashed -> {
                        soundEffects.play(SoundEffects.Effect.CRASH)
                        haptics.crash()
                        if (ev.crashedPlayer == Player.ONE) {
                            shakeP1 = 22f
                            spawnBurst(particlesP1, RunnerState.PLAYER_X, state.playerOne.y + 0.08f, DangerRed, 22, 0.85f)
                        } else {
                            shakeP2 = 22f
                            spawnBurst(particlesP2, RunnerState.PLAYER_X, state.playerTwo.y + 0.08f, DangerRed, 22, 0.85f)
                        }
                    }
                    else -> Unit
                }
            }
        }
        // Keep animating explosion particles briefly after crash
        while (state.isFinished && (particlesP1.isNotEmpty() || particlesP2.isNotEmpty())) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
            lastNs = nowNs
            stepParticles(particlesP1, dt)
            stepParticles(particlesP2, dt)
            shakeP1 = (shakeP1 - dt * 55f).coerceAtLeast(0f)
            shakeP2 = (shakeP2 - dt * 55f).coerceAtLeast(0f)
        }
    }

    LaunchedEffect(state.winner, roundKey) {
        val winner = state.winner
        if (winner != null && !reported) {
            reported = true
            delay(780L)
            val dist = state.distanceMeters.toInt()
            onRoundFinished(winner, "${strings.runnerSurvived}  ${dist}${strings.runnerDistance}")
        }
    }

    fun handleJump(player: Player) {
        if (paused) return
        val (next, events) = engine.onJump(state, player)
        state = next
        events.forEach { ev ->
            if (ev is RunnerEvent.Jumped) {
                soundEffects.play(
                    if (ev.isDoubleJump) SoundEffects.Effect.DOUBLE_JUMP else SoundEffects.Effect.JUMP
                )
                haptics.tap()
                val avatar = if (ev.player == Player.ONE) next.playerOne else next.playerTwo
                val list = if (ev.player == Player.ONE) particlesP1 else particlesP2
                val color = if (ev.isDoubleJump) GoldStar else playerColor(ev.player)
                spawnBurst(list, RunnerState.PLAYER_X, avatar.y + 0.02f, color, 7, 0.35f)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground)
    ) {
        // Player 1 Lane (top half, rotated 180° to face top player)
        RunnerLane(
            player = Player.ONE,
            playerName = strings.displayName(Player.ONE, settings),
            avatar = state.playerOne,
            state = state,
            particles = particlesP1,
            shake = shakeP1,
            strings = strings,
            rotated = true,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            onJump = { handleJump(Player.ONE) }
        )

        centerBar()

        // Player 2 Lane (bottom half, upright)
        RunnerLane(
            player = Player.TWO,
            playerName = strings.displayName(Player.TWO, settings),
            avatar = state.playerTwo,
            state = state,
            particles = particlesP2,
            shake = shakeP2,
            strings = strings,
            rotated = false,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            onJump = { handleJump(Player.TWO) }
        )
    }
}

@Composable
private fun RunnerLane(
    player: Player,
    playerName: String,
    avatar: RunnerAvatar,
    state: RunnerState,
    particles: List<Particle>,
    shake: Float,
    strings: GameStrings,
    rotated: Boolean,
    modifier: Modifier = Modifier,
    onJump: () -> Unit
) {
    val accent = playerColor(player)
    val bgTop = if (player == Player.ONE) PlayerOneTint else PlayerTwoTint
    val shakeX = if (shake > 0f) sin(state.elapsedSec * 90f) * shake else 0f

    Box(
        modifier = modifier
            .background(Brush.verticalGradient(listOf(ArenaBackground, bgTop)))
            .pointerInput(player) {
                detectTapGestures(onPress = { onJump() })
            }
            .graphicsLayer {
                if (rotated) rotationZ = 180f
                translationX = shakeX
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val groundY = h * 0.80f
            val playableH = h * 0.62f

            // Subtle parallax grid lines scrolling backward
            val gridStep = w / 7f
            val scrollOffset = (state.distanceMeters * 28f) % gridStep
            var gx = -scrollOffset
            while (gx < w + gridStep) {
                drawLine(
                    color = accent.copy(alpha = 0.08f),
                    start = Offset(gx, groundY),
                    end = Offset(gx - 38f, h),
                    strokeWidth = 2f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.03f),
                    start = Offset(gx, groundY * 0.15f),
                    end = Offset(gx, groundY),
                    strokeWidth = 1.5f
                )
                gx += gridStep
            }

            // Neon ground glow & crisp track line
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                    startY = groundY,
                    endY = h
                ),
                topLeft = Offset(0f, groundY),
                size = Size(w, h - groundY)
            )
            drawLine(
                color = accent,
                start = Offset(0f, groundY),
                end = Offset(w, groundY),
                strokeWidth = 5f
            )

            // Draw stars
            state.stars.forEach { star ->
                val collected = if (player == Player.ONE) star.collectedByP1 else star.collectedByP2
                if (!collected) {
                    val sx = star.x * w
                    val sy = groundY - star.y * playableH
                    val bob = sin(state.elapsedSec * 6f + star.id) * 5f
                    drawCircle(
                        color = GoldStar.copy(alpha = 0.24f),
                        radius = 24f,
                        center = Offset(sx, sy + bob)
                    )
                    drawStar(
                        center = Offset(sx, sy + bob),
                        outerRadius = 17f,
                        color = GoldStar,
                        rotationRad = state.elapsedSec * 1.5f
                    )
                }
            }

            // Draw obstacles
            state.obstacles.forEach { obs ->
                val ox = obs.x * w
                val ow = obs.width * w
                val oh = obs.height * playableH
                val oTop = groundY - (obs.bottomY + obs.height) * playableH
                when (obs.kind) {
                    ObstacleKind.SPIKE -> {
                        val path = Path().apply {
                            moveTo(ox, groundY)
                            lineTo(ox + ow * 0.5f, oTop)
                            lineTo(ox + ow, groundY)
                            close()
                        }
                        drawPath(path, color = DangerRed)
                        drawPath(path, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = 3f))
                    }
                    ObstacleKind.TALL_BLOCK -> {
                        drawRoundRect(
                            color = FakeOrange,
                            topLeft = Offset(ox, oTop),
                            size = Size(ow, oh),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.5f),
                            topLeft = Offset(ox, oTop),
                            size = Size(ow, oh),
                            cornerRadius = CornerRadius(10f, 10f),
                            style = Stroke(width = 3f)
                        )
                    }
                    ObstacleKind.AIR_BARRIER -> {
                        drawRoundRect(
                            color = Color(0xFFB388FF),
                            topLeft = Offset(ox, oTop),
                            size = Size(ow, oh),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawCircle(
                            color = DangerRed,
                            radius = 7f,
                            center = Offset(ox + ow * 0.5f, oTop + oh * 0.5f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.55f),
                            topLeft = Offset(ox, oTop),
                            size = Size(ow, oh),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(width = 3f)
                        )
                    }
                }
            }

            // Draw neon runner avatar
            if (avatar.alive) {
                val aw = RunnerState.PLAYER_SIZE_W * w
                val ah = RunnerState.PLAYER_SIZE_H * playableH
                val squashFactor = if (avatar.squashTimer > 0f) 1.15f else 1f
                val drawW = aw * (if (avatar.y <= 0.001f) squashFactor else 0.96f)
                val drawH = ah / (if (avatar.y <= 0.001f) squashFactor else 0.96f)
                val cx = RunnerState.PLAYER_X * w
                val cy = groundY - avatar.y * playableH - drawH * 0.5f

                // Ground shadow
                val shadowScale = (1f - avatar.y * 0.85f).coerceIn(0.25f, 1f)
                drawOval(
                    color = accent.copy(alpha = 0.30f * shadowScale),
                    topLeft = Offset(cx - aw * 0.55f * shadowScale, groundY - 4f),
                    size = Size(aw * 1.1f * shadowScale, 12f)
                )

                // Speed trail while jumping
                if (avatar.y > 0.02f) {
                    drawCircle(
                        color = accent.copy(alpha = 0.25f),
                        radius = drawW * 0.72f,
                        center = Offset(cx - 10f, cy + 4f)
                    )
                }

                rotate(degrees = avatar.rotationDeg, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White, accent),
                            start = Offset(cx - drawW / 2f, cy - drawH / 2f),
                            end = Offset(cx + drawW / 2f, cy + drawH / 2f)
                        ),
                        topLeft = Offset(cx - drawW / 2f, cy - drawH / 2f),
                        size = Size(drawW, drawH),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    // Expressive visor eyes looking forward
                    val eyeY = cy - drawH * 0.10f
                    drawCircle(
                        color = ArenaBackground,
                        radius = drawW * 0.11f,
                        center = Offset(cx + drawW * 0.18f, eyeY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = drawW * 0.045f,
                        center = Offset(cx + drawW * 0.21f, eyeY - 2f)
                    )
                    // Cute headband stripe
                    drawLine(
                        color = GoldStar,
                        start = Offset(cx - drawW * 0.42f, cy - drawH * 0.30f),
                        end = Offset(cx + drawW * 0.42f, cy - drawH * 0.30f),
                        strokeWidth = 5f
                    )
                }
            }

            // Draw particles
            particles.forEach { p ->
                val px = p.x * w
                val py = groundY - p.y * playableH
                drawCircle(
                    color = p.color.copy(alpha = p.alpha),
                    radius = p.radius * p.alpha,
                    center = Offset(px, py)
                )
            }
        }

        // Top HUD row inside each player's lane
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = playerName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = accent,
                        fontWeight = FontWeight.Black
                    )
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = GoldStar,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${avatar.starsCollected}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = GoldStar,
                        fontWeight = FontWeight.Black
                    )
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${state.distanceMeters.toInt()}${strings.runnerDistance}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        // Center countdown or hint overlay
        if (state.isCountingDown) {
            val number = ceil(state.countdownSec.toDouble()).toInt().coerceAtLeast(1)
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$number",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 62.sp,
                        color = GoldStar
                    )
                )
                Text(
                    text = strings.runnerHint,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        } else if (!avatar.alive) {
            Text(
                text = strings.runnerCrashed,
                style = MaterialTheme.typography.headlineLarge.copy(color = DangerRed),
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
