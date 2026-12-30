package com.blitzduel.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.blitzduel.game.game.Player
import com.blitzduel.game.ui.theme.PlayerOneCyan
import com.blitzduel.game.ui.theme.PlayerTwoCoral
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun playerColor(player: Player): Color =
    if (player == Player.ONE) PlayerOneCyan else PlayerTwoCoral

/**
 * Lightweight particle used for jump dust, star bursts, crashes, and confetti.
 */
data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float
) {
    val alpha: Float get() = (life / maxLife).coerceIn(0f, 1f)
}

/**
 * Draws a crisp 5-point star centered at [center].
 */
fun DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float = outerRadius * 0.48f,
    color: Color,
    rotationRad: Float = -PI.toFloat() / 2f,
    alpha: Float = 1f
) {
    val path = Path()
    val points = 10
    for (i in 0 until points) {
        val angle = rotationRad + i * (PI.toFloat() / 5f)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val px = center.x + cos(angle) * r
        val py = center.y + sin(angle) * r
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path = path, color = color.copy(alpha = alpha))
}

/**
 * Draws a stylized diamond/gem centered at [center].
 */
fun DrawScope.drawGem(
    center: Offset,
    radius: Float,
    color: Color,
    highlightColor: Color = Color.White,
    alpha: Float = 1f
) {
    val outer = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.85f, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.85f, center.y)
        close()
    }
    drawPath(outer, color = color.copy(alpha = alpha))

    val inner = Path().apply {
        moveTo(center.x, center.y - radius * 0.55f)
        lineTo(center.x + radius * 0.35f, center.y - radius * 0.05f)
        lineTo(center.x, center.y + radius * 0.25f)
        lineTo(center.x - radius * 0.35f, center.y - radius * 0.05f)
        close()
    }
    drawPath(inner, color = highlightColor.copy(alpha = alpha * 0.65f))
}

/**
 * Ambient twinkling starfield background for Home screen polish.
 */
@Composable
fun AmbientParticlesBackground(
    timeSec: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val seeds = 28
        for (i in 0 until seeds) {
            val fx = ((i * 73 % 97) / 97f) * size.width
            val fy = (((i * 41 % 89) / 89f) * size.height + timeSec * (10f + (i % 5) * 6f)) % size.height
            val pulse = 0.25f + 0.55f * (0.5f + 0.5f * sin(timeSec * 2.2f + i * 1.3f))
            val color = when {
                i % 3 == 0 -> PlayerOneCyan
                i % 3 == 1 -> PlayerTwoCoral
                else -> Color.White
            }
            val r = 2f + (i % 4) * 1.3f
            drawCircle(
                color = color.copy(alpha = pulse * 0.45f),
                radius = r,
                center = Offset(fx, fy)
            )
        }
    }
}
