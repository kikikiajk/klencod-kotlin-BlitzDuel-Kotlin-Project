package com.blitzduel.game.game

import kotlin.random.Random

/**
 * Pure Kotlin physics & synchronized obstacle engine for "Neon Jump" split-screen runner.
 *
 * Normalized coordinates per player lane:
 * - x in [0f..1.25f], player sits at x = PLAYER_X (0.18f).
 * - y = 0f is ground level, positive y is UP (height above ground, max ~0.88f).
 * Both players receive the exact same obstacle stream so the duel is completely fair!
 */
enum class ObstacleKind {
    SPIKE,        // Ground triangle spike
    TALL_BLOCK,   // Taller neon block — rewards early jump or double jump
    AIR_BARRIER   // Floating drone block — jump low or time a late hop
}

data class RunnerObstacle(
    val id: Int,
    val x: Float,
    val width: Float,
    val height: Float,
    val bottomY: Float,
    val kind: ObstacleKind
)

data class RunnerStar(
    val id: Int,
    val x: Float,
    val y: Float,
    val collectedByP1: Boolean = false,
    val collectedByP2: Boolean = false
)

data class RunnerAvatar(
    val y: Float = 0f,
    val velocityY: Float = 0f,
    val jumpsUsed: Int = 0,
    val starsCollected: Int = 0,
    val alive: Boolean = true,
    val squashTimer: Float = 0f,
    val rotationDeg: Float = 0f
)

data class RunnerState(
    val playerOne: RunnerAvatar = RunnerAvatar(),
    val playerTwo: RunnerAvatar = RunnerAvatar(),
    val obstacles: List<RunnerObstacle> = emptyList(),
    val stars: List<RunnerStar> = emptyList(),
    val speed: Float = BASE_SPEED,
    val distanceMeters: Float = 0f,
    val elapsedSec: Float = 0f,
    val countdownSec: Float = 1.8f,
    val nextSpawnInSec: Float = 0.75f,
    val nextEntityId: Int = 1,
    val winner: Player? = null,
    val crashedPlayer: Player? = null
) {
    val isCountingDown: Boolean get() = countdownSec > 0f
    val isFinished: Boolean get() = winner != null

    companion object {
        const val PLAYER_X = 0.18f
        const val PLAYER_SIZE_W = 0.068f
        const val PLAYER_SIZE_H = 0.165f
        const val BASE_SPEED = 0.56f
        const val MAX_SPEED = 1.18f
    }
}

sealed interface RunnerEvent {
    data class Jumped(val player: Player, val isDoubleJump: Boolean) : RunnerEvent
    data class StarPicked(val player: Player, val starX: Float, val starY: Float) : RunnerEvent
    data class Crashed(val crashedPlayer: Player, val winner: Player) : RunnerEvent
    data object CountdownTick : RunnerEvent
}

class RunnerEngine(private val random: Random = Random.Default) {

    fun createRound(): RunnerState = RunnerState()

    fun onJump(state: RunnerState, player: Player): Pair<RunnerState, List<RunnerEvent>> {
        if (state.isFinished || state.isCountingDown) return state to emptyList()
        val avatar = if (player == Player.ONE) state.playerOne else state.playerTwo
        if (!avatar.alive || avatar.jumpsUsed >= 2) return state to emptyList()

        val isDouble = avatar.jumpsUsed == 1
        val impulse = if (isDouble) DOUBLE_JUMP_VELOCITY else JUMP_VELOCITY
        val updatedAvatar = avatar.copy(
            velocityY = impulse,
            jumpsUsed = avatar.jumpsUsed + 1,
            squashTimer = 0.16f
        )
        val updated = if (player == Player.ONE) {
            state.copy(playerOne = updatedAvatar)
        } else {
            state.copy(playerTwo = updatedAvatar)
        }
        return updated to listOf(RunnerEvent.Jumped(player, isDouble))
    }

    fun tick(state: RunnerState, deltaSec: Float): Pair<RunnerState, List<RunnerEvent>> {
        if (state.isFinished) return state to emptyList()
        val dt = deltaSec.coerceIn(0f, 0.05f)
        val events = mutableListOf<RunnerEvent>()

        if (state.isCountingDown) {
            val prevWhole = kotlin.math.ceil(state.countdownSec.toDouble()).toInt()
            val newCd = (state.countdownSec - dt).coerceAtLeast(0f)
            val nextWhole = kotlin.math.ceil(newCd.toDouble()).toInt()
            if (nextWhole < prevWhole && nextWhole > 0) {
                events += RunnerEvent.CountdownTick
            }
            return state.copy(countdownSec = newCd) to events
        }

        val elapsed = state.elapsedSec + dt
        val speed = (RunnerState.BASE_SPEED + elapsed * 0.022f).coerceAtMost(RunnerState.MAX_SPEED)
        val distance = state.distanceMeters + speed * dt * 14f

        val p1 = stepAvatar(state.playerOne, dt)
        val p2 = stepAvatar(state.playerTwo, dt)

        val movedObstacles = state.obstacles
            .map { it.copy(x = it.x - speed * dt) }
            .filter { it.x + it.width > -0.15f }
            .toMutableList()

        val movedStars = state.stars
            .map { it.copy(x = it.x - speed * dt) }
            .filter { it.x > -0.1f }
            .toMutableList()

        var nextSpawn = state.nextSpawnInSec - dt
        var nextId = state.nextEntityId

        if (nextSpawn <= 0f) {
            val roll = random.nextFloat()
            val difficulty = ((speed - RunnerState.BASE_SPEED) / (RunnerState.MAX_SPEED - RunnerState.BASE_SPEED))
                .coerceIn(0f, 1f)

            val obstacle = when {
                roll < 0.48f -> RunnerObstacle(
                    id = nextId++,
                    x = 1.12f,
                    width = 0.055f,
                    height = 0.21f,
                    bottomY = 0f,
                    kind = ObstacleKind.SPIKE
                )
                roll < 0.80f -> RunnerObstacle(
                    id = nextId++,
                    x = 1.12f,
                    width = 0.068f,
                    height = 0.30f + random.nextFloat() * 0.07f,
                    bottomY = 0f,
                    kind = ObstacleKind.TALL_BLOCK
                )
                else -> RunnerObstacle(
                    id = nextId++,
                    x = 1.12f,
                    width = 0.088f,
                    height = 0.14f,
                    bottomY = 0.28f + random.nextFloat() * 0.10f,
                    kind = ObstacleKind.AIR_BARRIER
                )
            }
            movedObstacles += obstacle

            // Frequently place a rewarding golden star along the jump arc
            if (random.nextFloat() < 0.65f) {
                val starY = if (obstacle.kind == ObstacleKind.AIR_BARRIER) {
                    0.12f
                } else {
                    obstacle.height + 0.20f + random.nextFloat() * 0.14f
                }
                movedStars += RunnerStar(
                    id = nextId++,
                    x = obstacle.x + obstacle.width * 0.5f,
                    y = starY.coerceAtMost(0.76f)
                )
            }

            val minGap = 0.82f - difficulty * 0.28f
            val maxGap = 1.38f - difficulty * 0.36f
            nextSpawn = random.nextFloat() * (maxGap - minGap) + minGap
        }

        // Check star pickups
        var p1Stars = p1.starsCollected
        var p2Stars = p2.starsCollected
        for (i in movedStars.indices) {
            val s = movedStars[i]
            var c1 = s.collectedByP1
            var c2 = s.collectedByP2
            if (!c1 && overlapsCircle(p1, s.x, s.y, 0.055f)) {
                c1 = true
                p1Stars++
                events += RunnerEvent.StarPicked(Player.ONE, s.x, s.y)
            }
            if (!c2 && overlapsCircle(p2, s.x, s.y, 0.055f)) {
                c2 = true
                p2Stars++
                events += RunnerEvent.StarPicked(Player.TWO, s.x, s.y)
            }
            if (c1 != s.collectedByP1 || c2 != s.collectedByP2) {
                movedStars[i] = s.copy(collectedByP1 = c1, collectedByP2 = c2)
            }
        }

        // Forgiving hitbox collision check against obstacles
        val p1Hit = movedObstacles.any { hitsObstacle(p1, it) }
        val p2Hit = movedObstacles.any { hitsObstacle(p2, it) }

        val updatedP1 = p1.copy(starsCollected = p1Stars, alive = !p1Hit)
        val updatedP2 = p2.copy(starsCollected = p2Stars, alive = !p2Hit)

        // Determine winner if someone crashed
        var winner: Player? = null
        var crashed: Player? = null
        when {
            p1Hit && p2Hit -> {
                // Rare simultaneous crash: tie-break by stars collected, else random
                winner = when {
                    p1Stars > p2Stars -> Player.ONE
                    p2Stars > p1Stars -> Player.TWO
                    else -> if (random.nextBoolean()) Player.ONE else Player.TWO
                }
                crashed = winner.opponent()
                events += RunnerEvent.Crashed(crashed, winner)
            }
            p1Hit -> {
                winner = Player.TWO
                crashed = Player.ONE
                events += RunnerEvent.Crashed(Player.ONE, Player.TWO)
            }
            p2Hit -> {
                winner = Player.ONE
                crashed = Player.TWO
                events += RunnerEvent.Crashed(Player.TWO, Player.ONE)
            }
        }

        val nextState = state.copy(
            playerOne = updatedP1,
            playerTwo = updatedP2,
            obstacles = movedObstacles,
            stars = movedStars,
            speed = speed,
            distanceMeters = distance,
            elapsedSec = elapsed,
            nextSpawnInSec = nextSpawn,
            nextEntityId = nextId,
            winner = winner,
            crashedPlayer = crashed
        )
        return nextState to events
    }

    private fun stepAvatar(avatar: RunnerAvatar, dt: Float): RunnerAvatar {
        if (!avatar.alive) return avatar
        var newY = avatar.y + avatar.velocityY * dt
        var newVy = avatar.velocityY - GRAVITY * dt
        var jumps = avatar.jumpsUsed
        var rotation = avatar.rotationDeg
        var squash = (avatar.squashTimer - dt).coerceAtLeast(0f)

        if (newY <= 0f) {
            if (avatar.y > 0f) squash = 0.12f
            newY = 0f
            newVy = 0f
            jumps = 0
            rotation = 0f
        } else {
            // Smooth forward flip while airborne
            rotation = (rotation + dt * 360f) % 360f
        }

        return avatar.copy(
            y = newY,
            velocityY = newVy,
            jumpsUsed = jumps,
            squashTimer = squash,
            rotationDeg = rotation
        )
    }

    internal fun hitsObstacle(avatar: RunnerAvatar, obs: RunnerObstacle): Boolean {
        // Slightly inset hitbox makes close calls feel awesome instead of unfair
        val padX = 0.011f
        val padY = 0.018f
        val pLeft = RunnerState.PLAYER_X - RunnerState.PLAYER_SIZE_W * 0.5f + padX
        val pRight = RunnerState.PLAYER_X + RunnerState.PLAYER_SIZE_W * 0.5f - padX
        val pBottom = avatar.y + padY
        val pTop = avatar.y + RunnerState.PLAYER_SIZE_H - padY

        val obsInsetX = if (obs.kind == ObstacleKind.SPIKE) obs.width * 0.22f else 0.004f
        val oLeft = obs.x + obsInsetX
        val oRight = obs.x + obs.width - obsInsetX
        val oBottom = obs.bottomY
        val oTop = obs.bottomY + obs.height - if (obs.kind == ObstacleKind.SPIKE) obs.height * 0.18f else 0.01f

        return pRight > oLeft && pLeft < oRight && pTop > oBottom && pBottom < oTop
    }

    private fun overlapsCircle(avatar: RunnerAvatar, cx: Float, cy: Float, radius: Float): Boolean {
        val px = RunnerState.PLAYER_X
        val py = avatar.y + RunnerState.PLAYER_SIZE_H * 0.5f
        val dx = px - cx
        val dy = py - cy
        val r = radius + 0.06f
        return dx * dx + dy * dy <= r * r
    }

    private companion object {
        const val GRAVITY = 5.4f
        const val JUMP_VELOCITY = 2.08f
        const val DOUBLE_JUMP_VELOCITY = 1.92f
    }
}
