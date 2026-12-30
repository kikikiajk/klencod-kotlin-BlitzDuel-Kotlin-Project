package com.blitzduel.game.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blitzduel.game.audio.HapticsHelper
import com.blitzduel.game.audio.SoundEffects
import com.blitzduel.game.game.GameSettings
import com.blitzduel.game.game.GameStrings
import com.blitzduel.game.game.LightningEngine
import com.blitzduel.game.game.LightningEvent
import com.blitzduel.game.game.LightningPhase
import com.blitzduel.game.game.Player
import com.blitzduel.game.ui.components.playerColor
import com.blitzduel.game.ui.theme.ArenaBackground
import com.blitzduel.game.ui.theme.DangerRed
import com.blitzduel.game.ui.theme.DangerRedDark
import com.blitzduel.game.ui.theme.FakeOrange
import com.blitzduel.game.ui.theme.FakeOrangeDark
import com.blitzduel.game.ui.theme.GoGreen
import com.blitzduel.game.ui.theme.GoGreenDark
import com.blitzduel.game.ui.theme.GoldStar
import com.blitzduel.game.ui.theme.PlayerOneTint
import com.blitzduel.game.ui.theme.PlayerTwoTint
import com.blitzduel.game.ui.theme.TextSecondary
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun LightningScreen(
    roundKey: Int,
    paused: Boolean,
    strings: GameStrings,
    settings: GameSettings,
    soundEffects: SoundEffects,
    haptics: HapticsHelper,
    centerBar: @Composable () -> Unit,
    onRoundFinished: (winner: Player, detail: String) -> Unit
) {
    val engine = remember { LightningEngine() }
    var state by remember(roundKey) { mutableStateOf(engine.createRound()) }
    var reported by remember(roundKey) { mutableStateOf(false) }
    var shakeAmount by remember(roundKey) { mutableFloatStateOf(0f) }

    val isRoundRunning = !paused &&
        state.phase != LightningPhase.READY_CHECK &&
        state.phase != LightningPhase.FINISHED

    // Frame-accurate timer for reaction precision
    LaunchedEffect(roundKey, isRoundRunning) {
        if (!isRoundRunning) {
            return@LaunchedEffect
        }
        var lastNs = withFrameNanos { it }
        while (state.phase != LightningPhase.FINISHED && !paused) {
            val nowNs = withFrameNanos { it }
            val deltaMs = ((nowNs - lastNs) / 1_000_000L).coerceAtLeast(1L)
            lastNs = nowNs

            val (next, events) = engine.tick(state, deltaMs)
            state = next
            events.forEach { event ->
                when (event) {
                    LightningEvent.FakeFlashStarted -> {
                        soundEffects.play(SoundEffects.Effect.FAKE_FLASH)
                        haptics.tap()
                    }
                    LightningEvent.GoSignalStarted -> {
                        soundEffects.play(SoundEffects.Effect.LIGHTNING_GO)
                        haptics.light()
                    }
                    else -> Unit
                }
            }
            if (shakeAmount > 0f) {
                shakeAmount = (shakeAmount - deltaMs * 0.045f).coerceAtLeast(0f)
            }
        }
    }

    // Keep decaying shake smoothly even after state transitions to FINISHED on a false start
    LaunchedEffect(state.faultPlayer, roundKey) {
        if (state.faultPlayer != null) {
            var lastNs = withFrameNanos { it }
            while (shakeAmount > 0f) {
                val nowNs = withFrameNanos { it }
                val deltaMs = ((nowNs - lastNs) / 1_000_000L).coerceAtLeast(1L)
                lastNs = nowNs
                shakeAmount = (shakeAmount - deltaMs * 0.05f).coerceAtLeast(0f)
            }
        }
    }

    // Brief celebration pause before showing round result card
    LaunchedEffect(state.winner, roundKey) {
        val winner = state.winner
        if (winner != null && !reported) {
            reported = true
            delay(750L)
            val detail = if (state.faultPlayer != null) {
                strings.lightningOpponentFault
            } else {
                val ms = state.reactionTimeMs ?: 0L
                "${strings.lightningFastest}  $ms ms"
            }
            onRoundFinished(winner, detail)
        }
    }

    fun handleTap(player: Player) {
        if (paused || state.phase == LightningPhase.FINISHED) return
        val wasReadyCheck = state.phase == LightningPhase.READY_CHECK
        val (next, events) = engine.onTap(state, player)
        state = next
        if (wasReadyCheck) {
            soundEffects.play(SoundEffects.Effect.TAP)
            haptics.tap()
            return
        }
        events.forEach { event ->
            when (event) {
                is LightningEvent.RoundWon -> {
                    soundEffects.play(SoundEffects.Effect.ROUND_WIN)
                    haptics.success()
                }
                is LightningEvent.FalseStart -> {
                    soundEffects.play(SoundEffects.Effect.FALSE_START)
                    haptics.crash()
                    shakeAmount = 18f
                }
                else -> Unit
            }
        }
    }

    val shakeOffset = sin(state.elapsedMs * 0.25).toFloat() * shakeAmount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground)
            .graphicsLayer { translationX = shakeOffset }
    ) {
        // Player 1 half (rotated 180° to face top player)
        LightningPlayerHalf(
            player = Player.ONE,
            playerName = strings.displayName(Player.ONE, settings),
            isReady = state.playerOneReady,
            phase = state.phase,
            winner = state.winner,
            faultPlayer = state.faultPlayer,
            reactionTimeMs = state.reactionTimeMs,
            strings = strings,
            rotated = true,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            onTap = { handleTap(Player.ONE) }
        )

        centerBar()

        // Player 2 half (upright)
        LightningPlayerHalf(
            player = Player.TWO,
            playerName = strings.displayName(Player.TWO, settings),
            isReady = state.playerTwoReady,
            phase = state.phase,
            winner = state.winner,
            faultPlayer = state.faultPlayer,
            reactionTimeMs = state.reactionTimeMs,
            strings = strings,
            rotated = false,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            onTap = { handleTap(Player.TWO) }
        )
    }
}

@Composable
private fun LightningPlayerHalf(
    player: Player,
    playerName: String,
    isReady: Boolean,
    phase: LightningPhase,
    winner: Player?,
    faultPlayer: Player?,
    reactionTimeMs: Long?,
    strings: GameStrings,
    rotated: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val accent = playerColor(player)
    val baseTint = if (player == Player.ONE) PlayerOneTint else PlayerTwoTint

    val targetBg = when (phase) {
        LightningPhase.READY_CHECK -> if (isReady) accent.copy(alpha = 0.22f) else baseTint
        LightningPhase.WAITING -> ArenaBackground
        LightningPhase.FAKE_FLASH -> FakeOrangeDark
        LightningPhase.GO -> GoGreenDark
        LightningPhase.FINISHED -> when {
            faultPlayer == player -> DangerRedDark
            winner == player -> GoGreenDark
            else -> baseTint.copy(alpha = 0.5f)
        }
    }
    val bgColor by animateColorAsState(targetValue = targetBg, animationSpec = tween(90), label = "bg")

    val infinite = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(680), RepeatMode.Reverse),
        label = "pulseScale"
    )

    val ringColor = when (phase) {
        LightningPhase.READY_CHECK -> accent
        LightningPhase.WAITING -> accent.copy(alpha = 0.55f)
        LightningPhase.FAKE_FLASH -> FakeOrange
        LightningPhase.GO -> GoGreen
        LightningPhase.FINISHED -> when {
            faultPlayer == player -> DangerRed
            winner == player -> GoldStar
            else -> TextSecondary.copy(alpha = 0.35f)
        }
    }

    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    if (rotated) listOf(bgColor, ArenaBackground) else listOf(ArenaBackground, bgColor)
                )
            )
            .pointerInput(phase, player) {
                detectTapGestures(onPress = { onTap() })
            }
            .graphicsLayer { if (rotated) rotationZ = 180f },
        contentAlignment = Alignment.Center
    ) {
        // Subtle animated concentric radar rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val baseR = size.minDimension * 0.27f
            drawCircle(
                color = ringColor.copy(alpha = if (phase == LightningPhase.GO) 0.45f else 0.16f),
                radius = baseR * pulseScale,
                center = c,
                style = Stroke(width = if (phase == LightningPhase.GO) 8f else 4f)
            )
            drawCircle(
                color = ringColor.copy(alpha = if (phase == LightningPhase.GO) 0.28f else 0.08f),
                radius = baseR * 1.45f * (2f - pulseScale),
                center = c,
                style = Stroke(width = 3f)
            )
        }

        // Player badge in top corner of their side
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.15f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 5.dp)
        ) {
            Text(
                text = playerName,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            val icon = when (phase) {
                LightningPhase.READY_CHECK -> if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.TouchApp
                LightningPhase.WAITING -> Icons.Rounded.Bolt
                LightningPhase.FAKE_FLASH -> Icons.Rounded.Warning
                LightningPhase.GO -> Icons.Rounded.Bolt
                LightningPhase.FINISHED -> if (faultPlayer == player) Icons.Rounded.Warning else Icons.Rounded.Bolt
            }

            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(ringColor.copy(alpha = 0.20f))
                    .border(
                        width = 3.dp,
                        color = ringColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (phase == LightningPhase.GO) GoldStar else ringColor,
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val headline = when (phase) {
                LightningPhase.READY_CHECK -> if (isReady) strings.readyBadge else strings.tapReady
                LightningPhase.WAITING -> strings.lightningWait
                LightningPhase.FAKE_FLASH -> strings.lightningFake
                LightningPhase.GO -> strings.lightningGo
                LightningPhase.FINISHED -> when {
                    faultPlayer == player -> strings.lightningTooEarly
                    winner == player && reactionTimeMs != null -> "$reactionTimeMs ms"
                    winner == player -> strings.lightningOpponentFault
                    else -> strings.lightningFastest
                }
            }

            val textColor = when (phase) {
                LightningPhase.GO -> GoGreen
                LightningPhase.FAKE_FLASH -> FakeOrange
                LightningPhase.FINISHED -> if (faultPlayer == player) DangerRed else if (winner == player) GoldStar else TextSecondary
                else -> Color.White
            }

            Text(
                text = headline,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = textColor,
                    fontWeight = FontWeight.Black,
                    fontSize = if (phase == LightningPhase.GO) 34.sp else 26.sp
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
