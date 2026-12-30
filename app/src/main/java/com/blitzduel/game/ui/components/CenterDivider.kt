package com.blitzduel.game.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blitzduel.game.game.GameStrings
import com.blitzduel.game.game.MatchState
import com.blitzduel.game.ui.theme.ArenaBackground
import com.blitzduel.game.ui.theme.ArenaStroke
import com.blitzduel.game.ui.theme.ArenaSurface
import com.blitzduel.game.ui.theme.GoldStar
import com.blitzduel.game.ui.theme.PlayerOneCyan
import com.blitzduel.game.ui.theme.PlayerTwoCoral
import com.blitzduel.game.ui.theme.TextSecondary

/**
 * Center horizontal divider bar between Player 1 (top, rotated) and Player 2 (bottom).
 * Displays both players' match score pips, current mini-game title, and pause button.
 */
@Composable
fun CenterDivider(
    match: MatchState,
    strings: GameStrings,
    onPauseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        ArenaBackground,
                        ArenaSurface,
                        ArenaBackground
                    )
                )
            )
            .border(
                width = 1.dp,
                color = ArenaStroke
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Player 1 score pips (cyan)
            ScorePipGroup(
                score = match.playerOneScore,
                target = match.targetWins,
                activeColor = PlayerOneCyan,
                label = "P1",
                rotated = true
            )

            // Center round chip + pause control
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ArenaBackground)
                        .border(1.dp, GoldStar.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${strings.roundWord} ${match.roundNumber}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = GoldStar,
                            fontWeight = FontWeight.Black
                        )
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ArenaBackground)
                        .border(1.dp, ArenaStroke, CircleShape)
                        .clickable { onPauseClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = strings.paused,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Player 2 score pips (coral)
            ScorePipGroup(
                score = match.playerTwoScore,
                target = match.targetWins,
                activeColor = PlayerTwoCoral,
                label = "P2",
                rotated = false
            )
        }
    }
}

@Composable
private fun ScorePipGroup(
    score: Int,
    target: Int,
    activeColor: Color,
    label: String,
    rotated: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = if (rotated) Modifier.graphicsLayer { rotationZ = 180f } else Modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = activeColor,
                fontWeight = FontWeight.Black
            )
        )
        Spacer(modifier = Modifier.width(2.dp))
        for (i in 0 until target) {
            val filled = i < score
            val pipColor by animateColorAsState(
                targetValue = if (filled) activeColor else Color.White.copy(alpha = 0.14f),
                label = "pip_$i"
            )
            Box(
                modifier = Modifier
                    .size(if (target <= 5) 11.dp else 9.dp)
                    .clip(CircleShape)
                    .background(pipColor)
                    .border(
                        width = 1.dp,
                        color = if (filled) Color.White.copy(alpha = 0.6f) else TextSecondary.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
            )
        }
    }
}
