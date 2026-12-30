package com.blitzduel.game.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blitzduel.game.game.GameMode
import com.blitzduel.game.game.GameSettings
import com.blitzduel.game.game.GameStrings
import com.blitzduel.game.game.Player
import com.blitzduel.game.ui.components.AmbientParticlesBackground
import com.blitzduel.game.ui.theme.ArenaBackground
import com.blitzduel.game.ui.theme.ArenaStroke
import com.blitzduel.game.ui.theme.ArenaSurface
import com.blitzduel.game.ui.theme.GoGreen
import com.blitzduel.game.ui.theme.GoldStar
import com.blitzduel.game.ui.theme.PlayerOneCyan
import com.blitzduel.game.ui.theme.PlayerTwoCoral
import com.blitzduel.game.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    selectedMode: GameMode,
    settings: GameSettings,
    strings: GameStrings,
    onSelectMode: (GameMode) -> Unit,
    onSelectTargetWins: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onStartGame: () -> Unit
) {
    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            timeSec += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
        }
    }

    val infinite = rememberInfiniteTransition(label = "ctaPulse")
    val ctaScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "ctaScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A1428),
                        ArenaBackground,
                        Color(0xFF1D0D1E)
                    )
                )
            )
    ) {
        AmbientParticlesBackground(timeSec = timeSec, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with same-device badge & settings icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ArenaSurface.copy(alpha = 0.85f))
                        .border(1.dp, GoldStar.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = GoldStar,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.sameDeviceTag,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 11.sp,
                                color = GoldStar
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ArenaSurface)
                        .border(1.dp, ArenaStroke, CircleShape)
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.settings,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero glowing lightning emblem
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            listOf(PlayerOneCyan, GoldStar, PlayerTwoCoral, PlayerOneCyan)
                        )
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(ArenaBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = GoldStar,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.displayLarge.copy(
                    color = Color.White,
                    fontSize = 38.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.appSubtitle,
                style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Lifetime P1 vs P2 Scoreboard Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ArenaSurface.copy(alpha = 0.9f))
                    .border(1.dp, ArenaStroke, RoundedCornerShape(20.dp))
                    .padding(vertical = 12.dp, horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScoreStatColumn(
                    name = strings.displayName(Player.ONE, settings),
                    wins = settings.playerOneTotalWins,
                    winsLabel = strings.winsLabel,
                    color = PlayerOneCyan
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = strings.vsLabel,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = GoldStar,
                            fontWeight = FontWeight.Black
                        )
                    )
                    Text(
                        text = "${settings.totalMatchesPlayed} ${strings.matchesLabel}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    )
                }
                ScoreStatColumn(
                    name = strings.displayName(Player.TWO, settings),
                    wins = settings.playerTwoTotalWins,
                    winsLabel = strings.winsLabel,
                    color = PlayerTwoCoral
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Mode Selection Cards
            val modes = listOf(
                Triple(GameMode.MEDLEY, Icons.Rounded.Casino, GoldStar),
                Triple(GameMode.LIGHTNING, Icons.Rounded.Bolt, GoGreen),
                Triple(GameMode.RUNNER, Icons.Rounded.DirectionsRun, PlayerOneCyan),
                Triple(GameMode.STAR_RUSH, Icons.Rounded.Star, PlayerTwoCoral)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modes.forEach { (mode, icon, accent) ->
                    ModeCard(
                        title = strings.titleFor(mode),
                        description = strings.descFor(mode),
                        icon = icon,
                        accent = accent,
                        selected = selectedMode == mode,
                        onClick = { onSelectMode(mode) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // First-to round target selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.firstTo,
                    style = MaterialTheme.typography.titleMedium.copy(color = TextSecondary)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 7).forEach { target ->
                        val active = settings.targetWins == target
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) GoldStar else ArenaSurface)
                                .border(
                                    width = 1.dp,
                                    color = if (active) GoldStar else ArenaStroke,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectTargetWins(target) }
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "$target",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (active) ArenaBackground else Color.White,
                                    fontWeight = FontWeight.Black
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Big energetic Start Duel CTA
            Button(
                onClick = onStartGame,
                modifier = Modifier
                    .scale(ctaScale)
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldStar,
                    contentColor = ArenaBackground
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.playNow,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = ArenaBackground,
                        fontWeight = FontWeight.Black
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ScoreStatColumn(
    name: String,
    wins: Int,
    winsLabel: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium.copy(
                color = color,
                fontWeight = FontWeight.ExtraBold
            )
        )
        Text(
            text = "$wins $winsLabel",
            style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.85f))
        )
    }
}

@Composable
private fun ModeCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else ArenaStroke,
        label = "modeBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.14f) else ArenaSurface.copy(alpha = 0.88f),
        label = "modeBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = if (selected) accent else Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
            )
        }
    }
}
