package com.blitzduel.game.game

import kotlin.math.hypot
import kotlin.random.Random

/**
 * Pure Kotlin engine for "Star Rush" — a frantic 15-second tapping duel.
 *
 * Targets spawn symmetrically in both players' halves:
 * - STAR (+1 point)
 * - SUPER_GEM (+3 points, disappears faster)
 * - BOMB (-2 points & shake)
 * Ties trigger a Sudden Death golden star round!
 */
enum class TargetKind {
    STAR,
    SUPER_GEM,
    BOMB
}

data class RushTarget(
    val id: Int,
    val owner: Player,
    val x: Float,          // Normalized [0.12..0.88] within player's own half
    val y: Float,          // Normalized [0.16..0.84] within player's own half
    val kind: TargetKind,
    val ageSec: Float = 0f,
    val lifetimeSec: Float = 1.65f,
    val radius: Float = 0.088f
) {
    val lifeFraction: Float get() = (1f - ageSec / lifetimeSec).coerceIn(0f, 1f)
}

data class StarRushState(
    val targets: List<RushTarget> = emptyList(),
    val playerOneScore: Int = 0,
    val playerTwoScore: Int = 0,
    val timeRemainingSec: Float = ROUND_DURATION_SEC,
    val spawnTimerSec: Float = 0.25f,
    val nextId: Int = 1,
    val suddenDeath: Boolean = false,
    val winner: Player? = null,
    val winBySuddenDeath: Boolean = false,
    val p1FlashError: Float = 0f,
    val p2FlashError: Float = 0f
) {
    val isFinished: Boolean get() = winner != null

    fun scoreOf(player: Player): Int =
        if (player == Player.ONE) playerOneScore else playerTwoScore

    companion object {
        const val ROUND_DURATION_SEC = 15.0f
    }
}

sealed interface StarRushEvent {
    data class HitTarget(val player: Player, val kind: TargetKind, val x: Float, val y: Float, val delta: Int) : StarRushEvent
    data object SuddenDeathStarted : StarRushEvent
    data class RoundWon(val winner: Player, val suddenDeath: Boolean) : StarRushEvent
}

class StarRushEngine(private val random: Random = Random.Default) {

    fun createRound(): StarRushState = StarRushState()

    fun tick(state: StarRushState, deltaSec: Float): Pair<StarRushState, List<StarRushEvent>> {
        if (state.isFinished) return state to emptyList()
        val dt = deltaSec.coerceIn(0f, 0.06f)
        val events = mutableListOf<StarRushEvent>()

        val p1Err = (state.p1FlashError - dt * 2.8f).coerceAtLeast(0f)
        val p2Err = (state.p2FlashError - dt * 2.8f).coerceAtLeast(0f)

        val agedTargets = state.targets
            .map { it.copy(ageSec = it.ageSec + dt) }
            .filter { it.ageSec < it.lifetimeSec }
            .toMutableList()

        if (state.suddenDeath) {
            // Keep one golden star alive for each player until someone taps first
            if (agedTargets.isEmpty()) {
                val pair = spawnSymmetricPair(state.nextId, TargetKind.SUPER_GEM, lifetimeSec = 99f)
                agedTargets.addAll(pair)
                return state.copy(
                    targets = agedTargets,
                    nextId = state.nextId + 2,
                    p1FlashError = p1Err,
                    p2FlashError = p2Err
                ) to events
            }
            return state.copy(
                targets = agedTargets,
                p1FlashError = p1Err,
                p2FlashError = p2Err
            ) to events
        }

        val newTime = (state.timeRemainingSec - dt).coerceAtLeast(0f)
        if (newTime <= 0f) {
            return when {
                state.playerOneScore > state.playerTwoScore -> {
                    events += StarRushEvent.RoundWon(Player.ONE, suddenDeath = false)
                    state.copy(
                        timeRemainingSec = 0f,
                        targets = emptyList(),
                        winner = Player.ONE,
                        p1FlashError = p1Err,
                        p2FlashError = p2Err
                    ) to events
                }
                state.playerTwoScore > state.playerOneScore -> {
                    events += StarRushEvent.RoundWon(Player.TWO, suddenDeath = false)
                    state.copy(
                        timeRemainingSec = 0f,
                        targets = emptyList(),
                        winner = Player.TWO,
                        p1FlashError = p1Err,
                        p2FlashError = p2Err
                    ) to events
                }
                else -> {
                    events += StarRushEvent.SuddenDeathStarted
                    val suddenStars = spawnSymmetricPair(state.nextId, TargetKind.SUPER_GEM, lifetimeSec = 99f)
                    state.copy(
                        timeRemainingSec = 0f,
                        suddenDeath = true,
                        targets = suddenStars,
                        nextId = state.nextId + 2,
                        p1FlashError = p1Err,
                        p2FlashError = p2Err
                    ) to events
                }
            }
        }

        var nextSpawn = state.spawnTimerSec - dt
        var nextId = state.nextId
        if (nextSpawn <= 0f && agedTargets.size < 12) {
            val roll = random.nextFloat()
            val (kind, lifetime) = when {
                roll < 0.56f -> TargetKind.STAR to (1.45f + random.nextFloat() * 0.45f)
                roll < 0.78f -> TargetKind.BOMB to (1.65f + random.nextFloat() * 0.35f)
                else -> TargetKind.SUPER_GEM to (0.95f + random.nextFloat() * 0.25f)
            }
            agedTargets.addAll(spawnSymmetricPair(nextId, kind, lifetime))
            nextId += 2

            // Slightly faster spawns in the final 6 seconds for hype finish!
            val urgency = (1f - newTime / StarRushState.ROUND_DURATION_SEC).coerceIn(0f, 1f)
            val baseInterval = 0.78f - urgency * 0.28f
            nextSpawn = baseInterval + random.nextFloat() * 0.16f
        }

        return state.copy(
            targets = agedTargets,
            timeRemainingSec = newTime,
            spawnTimerSec = nextSpawn,
            nextId = nextId,
            p1FlashError = p1Err,
            p2FlashError = p2Err
        ) to events
    }

    fun onTap(
        state: StarRushState,
        player: Player,
        normalizedX: Float,
        normalizedY: Float
    ): Pair<StarRushState, List<StarRushEvent>> {
        if (state.isFinished) return state to emptyList()

        // Find closest hit target owned by this player (prioritize non-bombs if overlapping slightly)
        val hit = state.targets
            .filter { it.owner == player }
            .filter { hypot((it.x - normalizedX).toDouble(), (it.y - normalizedY).toDouble()) <= it.radius * 1.42 }
            .minByOrNull { hypot((it.x - normalizedX).toDouble(), (it.y - normalizedY).toDouble()) }
            ?: return state to emptyList()

        val remaining = state.targets.filterNot { it.id == hit.id }
        val delta = when (hit.kind) {
            TargetKind.STAR -> 1
            TargetKind.SUPER_GEM -> 3
            TargetKind.BOMB -> -2
        }

        val events = mutableListOf<StarRushEvent>(
            StarRushEvent.HitTarget(player, hit.kind, hit.x, hit.y, delta)
        )

        if (state.suddenDeath) {
            events += StarRushEvent.RoundWon(player, suddenDeath = true)
            val p1 = state.playerOneScore + if (player == Player.ONE) 1 else 0
            val p2 = state.playerTwoScore + if (player == Player.TWO) 1 else 0
            return state.copy(
                targets = emptyList(),
                playerOneScore = p1,
                playerTwoScore = p2,
                winner = player,
                winBySuddenDeath = true
            ) to events
        }

        val newP1 = (state.playerOneScore + if (player == Player.ONE) delta else 0).coerceAtLeast(0)
        val newP2 = (state.playerTwoScore + if (player == Player.TWO) delta else 0).coerceAtLeast(0)
        val p1Err = if (player == Player.ONE && hit.kind == TargetKind.BOMB) 1f else state.p1FlashError
        val p2Err = if (player == Player.TWO && hit.kind == TargetKind.BOMB) 1f else state.p2FlashError

        return state.copy(
            targets = remaining,
            playerOneScore = newP1,
            playerTwoScore = newP2,
            p1FlashError = p1Err,
            p2FlashError = p2Err
        ) to events
    }

    private fun spawnSymmetricPair(startId: Int, kind: TargetKind, lifetimeSec: Float): List<RushTarget> {
        val x = 0.14f + random.nextFloat() * 0.72f
        val y = 0.22f + random.nextFloat() * 0.58f
        val radius = if (kind == TargetKind.SUPER_GEM) 0.082f else 0.092f
        return listOf(
            RushTarget(
                id = startId,
                owner = Player.ONE,
                x = x,
                y = y,
                kind = kind,
                lifetimeSec = lifetimeSec,
                radius = radius
            ),
            RushTarget(
                id = startId + 1,
                owner = Player.TWO,
                x = x,
                y = y,
                kind = kind,
                lifetimeSec = lifetimeSec,
                radius = radius
            )
        )
    }
}
