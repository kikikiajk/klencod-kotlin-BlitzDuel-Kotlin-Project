package com.blitzduel.game.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blitzduel.game.audio.HapticsHelper
import com.blitzduel.game.audio.SoundEffects
import com.blitzduel.game.game.GameSettings
import com.blitzduel.game.game.GameStrings
import com.blitzduel.game.game.Player
import com.blitzduel.game.game.RushTarget
import com.blitzduel.game.game.StarRushEngine
import com.blitzduel.game.game.StarRushEvent
import com.blitzduel.game.game.StarRushState
import com.blitzduel.game.game.TargetKind
import com.blitzduel.game.ui.components.Particle
import com.blitzduel.game.ui.components.drawGem
import com.blitzduel.game.ui.components.drawStar
import com.blitzduel.game.ui.components.playerColor
import com.blitzduel.game.ui.theme.ArenaBackground
import com.blitzduel.game.ui.theme.DangerRed
import com.blitzduel.game.ui.theme.DangerRedDark
import com.blitzduel.game.ui.theme.GoGreen
import com.blitzduel.game.ui.theme.GoldStar
import com.blitzduel.game.ui.theme.PlayerOneCyan
import com.blitzduel.game.ui.theme.PlayerOneTint
import com.blitzduel.game.ui.theme.PlayerTwoTint
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun StarRushScreen(
    roundKey: Int,
    paused: Boolean,
    strings: GameStrings,
    settings: GameSettings,
    soundEffects: SoundEffects,
    haptics: HapticsHelper,
    centerBar: @Composable () -> Unit,
    onRoundFinished: (winner: Player, detail: String) -> Unit
) {
    val engine = remember { StarRushEngine() }
    var state by remember(roundKey) { mutableStateOf(engine.createRound()) }
    var reported by remember(roundKey) { mutableStateOf(false) }
    var animTime by remember(roundKey) { mutableFloatStateOf(0f) }

    val particlesP1 = remember(roundKey) { mutableStateListOf<Particle>() }
    val particlesP2 = remember(roundKey) { mutableStateListOf<Particle>() }

    fun spawnPop(list: MutableList<Particle>, nx: Float, ny: Float, color: Color, count: Int) {
        repeat(count) {
            val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
            val speed = 0.25f + Random.nextFloat() * 0.55f
            list += Particle(
                x = nx,
                y = ny,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 5f + Random.nextFloat() * 7f,
                color = color,
                life = 0.35f + Random.nextFloat() * 0.2f,
                maxLife = 0.55f
            )
        }
    }

    fun stepParticles(list: MutableList<Particle>, dt: Float) {
        val it = list.listIterator()
        while (it.hasNext()) {
            val p = it.next()
            val life = p.life - dt
            if (life <= 0f) it.remove()
            else it.set(p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = life))
        }
    }

    LaunchedEffect(roundKey, paused) {
        if (paused) return@LaunchedEffect
        var lastNs = withFrameNanos { it }
        while (!state.isFinished && !paused) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNs = nowNs
            animTime += dt

            val (next, events) = engine.tick(state, dt)
            state = next
            stepParticles(particlesP1, dt)
            stepParticles(particlesP2, dt)

            events.forEach { ev ->
                when (ev) {
                    StarRushEvent.SuddenDeathStarted -> {
                        soundEffects.play(SoundEffects.Effect.LIGHTNING_GO)
                        haptics.warning()
                    }
                    is StarRushEvent.RoundWon -> {
                        soundEffects.play(SoundEffects.Effect.ROUND_WIN)
                        haptics.success()
                    }
                    else -> Unit
                }
            }
        }
    }

    LaunchedEffect(state.winner, roundKey) {
        val winner = state.winner
        if (winner != null && !reported) {
            reported = true
            delay(750L)
            val detail = if (state.winBySuddenDeath) {
                strings.starRushTieBreak
            } else {
                "${state.playerOneScore} - ${state.playerTwoScore}"
            }
            onRoundFinished(winner, detail)
        }
    }

    fun handleTap(player: Player, nx: Float, ny: Float) {
        if (paused || state.isFinished) return
        val (next, events) = engine.onTap(state, player, nx, ny)
        state = next
        events.forEach { ev ->
            when (ev) {
                is StarRushEvent.HitTarget -> {
                    val list = if (ev.player == Player.ONE) particlesP1 else particlesP2
                    when (ev.kind) {
                        TargetKind.STAR -> {
                            soundEffects.play(SoundEffects.Effect.STAR)
                            haptics.tap()
                            spawnPop(list, ev.x, ev.y, GoldStar, 10)
                        }
                        TargetKind.SUPER_GEM -> {
                            soundEffects.play(SoundEffects.Effect.SUPER_GEM)
                            haptics.light()
                            spawnPop(list, ev.x, ev.y, PlayerOneCyan, 16)
                        }
                        TargetKind.BOMB -> {
                            soundEffects.play(SoundEffects.Effect.BOMB)
                            haptics.crash()
                            spawnPop(list, ev.x, ev.y, DangerRed, 18)
                        }
                    }
                }
                is StarRushEvent.RoundWon -> {
                    soundEffects.play(SoundEffects.Effect.ROUND_WIN)
                    haptics.success()
                }
                else -> Unit
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground)
    ) {
        // Player 1 half (rotated 180°)
        StarRushHalf(
            player = Player.ONE,
            playerName = strings.displayName(Player.ONE, settings),
            score = state.playerOneScore,
            targets = state.targets.filter { it.owner == Player.ONE },
            particles = particlesP1,
            errorFlash = state.p1FlashError,
            timeRemaining = state.timeRemainingSec,
            suddenDeath = state.suddenDeath,
            animTime = animTime,
            strings = strings,
            rotated = true,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            onTap = { nx, ny -> handleTap(Player.ONE, nx, ny) }
        )

        centerBar()

        // Player 2 half (upright)
        StarRushHalf(
            player = Player.TWO,
            playerName = strings.displayName(Player.TWO, settings),
            score = state.playerTwoScore,
            targets = state.targets.filter { it.owner == Player.TWO },
            particles = particlesP2,
            errorFlash = state.p2FlashError,
            timeRemaining = state.timeRemainingSec,
            suddenDeath = state.suddenDeath,
            animTime = animTime,
            strings = strings,
            rotated = false,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            onTap = { nx, ny -> handleTap(Player.TWO, nx, ny) }
        )
    }
}

@Composable
private fun StarRushHalf(
    player: Player,
    playerName: String,
    score: Int,
    targets: List<RushTarget>,
    particles: List<Particle>,
    errorFlash: Float,
    timeRemaining: Float,
    suddenDeath: Boolean,
    animTime: Float,
    strings: GameStrings,
    rotated: Boolean,
    modifier: Modifier = Modifier,
    onTap: (Float, Float) -> Unit
) {
    val accent = playerColor(player)
    val baseTint = if (player == Player.ONE) PlayerOneTint else PlayerTwoTint
    val shakeX = if (errorFlash > 0f) sin(animTime * 80f) * errorFlash * 16f else 0f

    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (errorFlash > 0.1f) DangerRedDark else ArenaBackground,
                        if (errorFlash > 0.1f) DangerRedDark else baseTint
                    )
                )
            )
            .graphicsLayer {
                if (rotated) rotationZ = 180f
                translationX = shakeX
            }
            .pointerInput(player) {
                detectTapGestures { offset ->
                    val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                    onTap(nx, ny)
                }
            }
    ) {
        // Countdown bar along top of player's area
        val progress = if (suddenDeath) 1f else (timeRemaining / StarRushState.ROUND_DURATION_SEC).coerceIn(0f, 1f)
        val barColor = when {
            suddenDeath -> GoldStar
            timeRemaining <= 4f -> DangerRed
            else -> GoGreen
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .background(barColor)
            )
        }

        // HUD row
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
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$playerName  •  $score",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = accent,
                        fontWeight = FontWeight.Black
                    )
                )
            }

            Text(
                text = if (suddenDeath) {
                    strings.starRushSuddenDeath
                } else {
                    "${ceil(timeRemaining.toDouble()).toInt()}${strings.starRushTime}"
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    color = if (suddenDeath) GoldStar else if (timeRemaining <= 4f) DangerRed else Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = if (suddenDeath) 15.sp else 20.sp
                )
            )
        }

        // Playable Canvas for targets & pop particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val baseDim = size.minDimension

            targets.forEach { t ->
                val cx = t.x * w
                val cy = t.y * h
                val r = t.radius * baseDim
                val scale = (0.45f + 0.55f * t.lifeFraction).coerceIn(0.45f, 1.05f)
                val pulse = if (t.kind == TargetKind.SUPER_GEM) 1f + 0.08f * sin(animTime * 14f) else 1f
                val drawR = r * scale * pulse

                // Lifetime ring around target
                val ringColor = when (t.kind) {
                    TargetKind.STAR -> GoldStar
                    TargetKind.SUPER_GEM -> PlayerOneCyan
                    TargetKind.BOMB -> DangerRed
                }
                drawArc(
                    color = ringColor.copy(alpha = 0.55f),
                    startAngle = -90f,
                    sweepAngle = 360f * t.lifeFraction,
                    useCenter = false,
                    topLeft = Offset(cx - drawR * 1.28f, cy - drawR * 1.28f),
                    size = androidx.compose.ui.geometry.Size(drawR * 2.56f, drawR * 2.56f),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )

                when (t.kind) {
                    TargetKind.STAR -> {
                        drawCircle(
                            color = GoldStar.copy(alpha = 0.22f),
                            radius = drawR * 1.15f,
                            center = Offset(cx, cy)
                        )
                        drawStar(
                            center = Offset(cx, cy),
                            outerRadius = drawR,
                            color = GoldStar,
                            rotationRad = animTime * 1.8f + t.id
                        )
                    }
                    TargetKind.SUPER_GEM -> {
                        drawCircle(
                            color = PlayerOneCyan.copy(alpha = 0.28f),
                            radius = drawR * 1.25f,
                            center = Offset(cx, cy)
                        )
                        drawGem(
                            center = Offset(cx, cy),
                            radius = drawR * 1.08f,
                            color = PlayerOneCyan,
                            highlightColor = GoldStar
                        )
                    }
                    TargetKind.BOMB -> {
                        drawCircle(
                            color = Color(0xFF212432),
                            radius = drawR * 0.92f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = DangerRed,
                            radius = drawR * 0.92f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 5f)
                        )
                        // X warning icon inside bomb
                        val d = drawR * 0.42f
                        drawLine(
                            color = DangerRed,
                            start = Offset(cx - d, cy - d),
                            end = Offset(cx + d, cy + d),
                            strokeWidth = 7f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = DangerRed,
                            start = Offset(cx + d, cy - d),
                            end = Offset(cx - d, cy + d),
                            strokeWidth = 7f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            particles.forEach { p ->
                drawCircle(
                    color = p.color.copy(alpha = p.alpha),
                    radius = p.radius * p.alpha,
                    center = Offset(p.x * w, p.y * h)
                )
            }
        }

        // Subtle hint at the bottom of the player's half
        Text(
            text = strings.starRushHint,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = Color.White.copy(alpha = 0.38f)
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }
}
