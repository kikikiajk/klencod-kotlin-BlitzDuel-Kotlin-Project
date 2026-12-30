package com.blitzduel.game.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blitzduel.game.game.GameSettings
import com.blitzduel.game.game.GameStrings
import com.blitzduel.game.game.MatchState
import com.blitzduel.game.game.Player
import com.blitzduel.game.ui.components.playerColor
import com.blitzduel.game.ui.theme.ArenaBackground
import com.blitzduel.game.ui.theme.ArenaStroke
import com.blitzduel.game.ui.theme.ArenaSurface
import com.blitzduel.game.ui.theme.GoldStar
import com.blitzduel.game.ui.theme.PlayerOneCyan
import com.blitzduel.game.ui.theme.PlayerTwoCoral
import com.blitzduel.game.ui.theme.TextSecondary
import kotlin.math.sin

private data class ConfettiPiece(
    val x: Float,
    val speedY: Float,
    val swayPhase: Float,
    val size: Float,
    val color: Color,
    val spinSpeed: Float
)

@Composable
fun RoundWinnerOverlay(
    winner: Player,
    match: MatchState,
    strings: GameStrings,
    settings: GameSettings,
    onNextRound: () -> Unit,
    onHome: () -> Unit
) {
    val accent = playerColor(winner)
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 360f),
        label = "roundCardScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .scale(scale)
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(28.dp))
                .background(ArenaSurface)
                .border(2.dp, accent, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .border(2.dp, accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = GoldStar,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.roundWinner,
                style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.displayName(winner, settings),
                style = MaterialTheme.typography.headlineLarge.copy(color = accent),
                textAlign = TextAlign.Center
            )

            if (match.lastRoundDetail.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = match.lastRoundDetail,
                    style = MaterialTheme.typography.titleMedium.copy(color = GoldStar),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            ScoreComparisonRow(match = match, settings = settings, strings = strings)
            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onNextRound,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = ArenaBackground
                )
            ) {
                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.nextRound,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ArenaBackground,
                        fontWeight = FontWeight.Black
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onHome,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Home, contentDescription = null, tint = TextSecondary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.home, color = TextSecondary)
            }
        }
    }
}

@Composable
fun ChampionOverlay(
    champion: Player,
    match: MatchState,
    strings: GameStrings,
    settings: GameSettings,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit
) {
    val accent = playerColor(champion)
    var confettiTime by remember { mutableFloatStateOf(0f) }
    val confetti = remember {
        List(44) { idx ->
            val colors = listOf(GoldStar, PlayerOneCyan, PlayerTwoCoral, Color.White)
            ConfettiPiece(
                x = (idx * 37 % 100) / 100f,
                speedY = 0.22f + (idx % 7) * 0.055f,
                swayPhase = idx * 0.9f,
                size = 10f + (idx % 4) * 5f,
                color = colors[idx % colors.size],
                spinSpeed = 90f + (idx % 5) * 45f
            )
        }
    }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            confettiTime += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        // Confetti shower
        Canvas(modifier = Modifier.fillMaxSize()) {
            confetti.forEach { piece ->
                val px = piece.x * size.width + sin(confettiTime * 2.5f + piece.swayPhase) * 28f
                val py = ((confettiTime * piece.speedY + piece.swayPhase * 0.12f) % 1.15f) * size.height - 20f
                rotate(degrees = confettiTime * piece.spinSpeed, pivot = Offset(px, py)) {
                    drawRect(
                        color = piece.color.copy(alpha = 0.9f),
                        topLeft = Offset(px - piece.size / 2f, py - piece.size * 0.3f),
                        size = Size(piece.size, piece.size * 0.6f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(30.dp))
                .background(ArenaSurface)
                .border(2.5.dp, GoldStar, RoundedCornerShape(30.dp))
                .padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(GoldStar.copy(alpha = 0.2f))
                    .border(2.5.dp, GoldStar, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = GoldStar,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = strings.championTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = GoldStar,
                    fontWeight = FontWeight.Black
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.displayName(champion, settings),
                style = MaterialTheme.typography.displayLarge.copy(
                    color = accent,
                    fontSize = 36.sp
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))
            ScoreComparisonRow(match = match, settings = settings, strings = strings)
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldStar,
                    contentColor = ArenaBackground
                )
            ) {
                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.playAgain,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ArenaBackground,
                        fontWeight = FontWeight.Black
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onHome,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Home, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.home, color = Color.White)
            }
        }
    }
}

@Composable
fun PauseOverlay(
    strings: GameStrings,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.80f)
                .clip(RoundedCornerShape(26.dp))
                .background(ArenaSurface)
                .border(1.5.dp, ArenaStroke, RoundedCornerShape(26.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.paused,
                style = MaterialTheme.typography.headlineMedium.copy(color = Color.White)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PlayerOneCyan,
                    contentColor = ArenaBackground
                )
            ) {
                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.resume,
                    fontWeight = FontWeight.Black,
                    color = ArenaBackground
                )
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, tint = GoldStar)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.restartMatch, color = Color.White)
            }
            OutlinedButton(
                onClick = onHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Home, contentDescription = null, tint = TextSecondary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.home, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun ScoreComparisonRow(
    match: MatchState,
    settings: GameSettings,
    strings: GameStrings
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ArenaBackground)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = strings.displayName(Player.ONE, settings),
                style = MaterialTheme.typography.bodyMedium.copy(color = PlayerOneCyan)
            )
            Text(
                text = "${match.playerOneScore}",
                style = MaterialTheme.typography.headlineLarge.copy(color = PlayerOneCyan)
            )
        }
        Text(
            text = "—",
            style = MaterialTheme.typography.headlineMedium.copy(color = TextSecondary)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = strings.displayName(Player.TWO, settings),
                style = MaterialTheme.typography.bodyMedium.copy(color = PlayerTwoCoral)
            )
            Text(
                text = "${match.playerTwoScore}",
                style = MaterialTheme.typography.headlineLarge.copy(color = PlayerTwoCoral)
            )
        }
    }
}
