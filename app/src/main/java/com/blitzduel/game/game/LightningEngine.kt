package com.blitzduel.game.game

import kotlin.random.Random

/**
 * Pure Kotlin state machine for the "Lightning Tap" reflex duel.
 *
 * Players wait for the arena to flash GREEN (GO). Tapping during WAITING or FAKE_FLASH
 * triggers a false start and immediately awards the round to the opponent.
 */
enum class LightningPhase {
    READY_CHECK, // Both players tap to start the tension timer
    WAITING,     // Holding tension before green flash
    FAKE_FLASH,  // Orange decoy flash — tapping here is a fault!
    GO,          // Green flash — first tap wins with measured reaction time
    FINISHED     // Round decided
}

data class LightningState(
    val phase: LightningPhase = LightningPhase.READY_CHECK,
    val playerOneReady: Boolean = false,
    val playerTwoReady: Boolean = false,
    val elapsedMs: Long = 0L,
    val fakeAtMs: Long? = null,
    val fakeDurationMs: Long = 520L,
    val goAtMs: Long = 2400L,
    val winner: Player? = null,
    val faultPlayer: Player? = null,
    val reactionTimeMs: Long? = null,
    val fakeTriggered: Boolean = false,
    val goTriggered: Boolean = false
)

sealed interface LightningEvent {
    data object FakeFlashStarted : LightningEvent
    data object GoSignalStarted : LightningEvent
    data class RoundWon(val winner: Player, val reactionMs: Long) : LightningEvent
    data class FalseStart(val faultPlayer: Player, val winner: Player) : LightningEvent
}

class LightningEngine(private val random: Random = Random.Default) {

    fun createRound(): LightningState {
        val includeFake = random.nextFloat() < 0.58f
        val goAt = if (includeFake) {
            random.nextLong(2600L, 4600L)
        } else {
            random.nextLong(1500L, 3800L)
        }
        val fakeAt = if (includeFake) {
            random.nextLong(950L, goAt - 850L)
        } else {
            null
        }
        return LightningState(
            phase = LightningPhase.READY_CHECK,
            goAtMs = goAt,
            fakeAtMs = fakeAt
        )
    }

    fun tick(state: LightningState, deltaMs: Long): Pair<LightningState, List<LightningEvent>> {
        if (state.phase == LightningPhase.READY_CHECK || state.phase == LightningPhase.FINISHED) {
            return state to emptyList()
        }
        val clampedDelta = deltaMs.coerceIn(0L, 120L)
        val newElapsed = state.elapsedMs + clampedDelta
        val events = mutableListOf<LightningEvent>()
        var next = state.copy(elapsedMs = newElapsed)

        val fakeAt = next.fakeAtMs
        if (!next.goTriggered && fakeAt != null && newElapsed >= fakeAt &&
            newElapsed < fakeAt + next.fakeDurationMs
        ) {
            if (!next.fakeTriggered) {
                next = next.copy(phase = LightningPhase.FAKE_FLASH, fakeTriggered = true)
                events += LightningEvent.FakeFlashStarted
            }
        } else if (!next.goTriggered && next.phase == LightningPhase.FAKE_FLASH) {
            next = next.copy(phase = LightningPhase.WAITING)
        }

        if (!next.goTriggered && newElapsed >= next.goAtMs) {
            next = next.copy(phase = LightningPhase.GO, goTriggered = true)
            events += LightningEvent.GoSignalStarted
        }

        return next to events
    }

    fun onTap(state: LightningState, player: Player): Pair<LightningState, List<LightningEvent>> {
        return when (state.phase) {
            LightningPhase.READY_CHECK -> {
                val p1 = state.playerOneReady || player == Player.ONE
                val p2 = state.playerTwoReady || player == Player.TWO
                val updated = if (p1 && p2) {
                    state.copy(
                        playerOneReady = true,
                        playerTwoReady = true,
                        phase = LightningPhase.WAITING,
                        elapsedMs = 0L
                    )
                } else {
                    state.copy(playerOneReady = p1, playerTwoReady = p2)
                }
                updated to emptyList()
            }

            LightningPhase.WAITING, LightningPhase.FAKE_FLASH -> {
                val winner = player.opponent()
                val updated = state.copy(
                    phase = LightningPhase.FINISHED,
                    faultPlayer = player,
                    winner = winner
                )
                updated to listOf(LightningEvent.FalseStart(faultPlayer = player, winner = winner))
            }

            LightningPhase.GO -> {
                val reaction = (state.elapsedMs - state.goAtMs).coerceAtLeast(1L)
                val updated = state.copy(
                    phase = LightningPhase.FINISHED,
                    winner = player,
                    reactionTimeMs = reaction
                )
                updated to listOf(LightningEvent.RoundWon(winner = player, reactionMs = reaction))
            }

            LightningPhase.FINISHED -> state to emptyList()
        }
    }
}
