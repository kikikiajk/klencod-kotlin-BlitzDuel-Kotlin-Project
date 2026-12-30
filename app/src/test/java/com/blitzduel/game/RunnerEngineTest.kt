package com.blitzduel.game

import com.blitzduel.game.game.ObstacleKind
import com.blitzduel.game.game.Player
import com.blitzduel.game.game.RunnerEngine
import com.blitzduel.game.game.RunnerEvent
import com.blitzduel.game.game.RunnerObstacle
import com.blitzduel.game.game.RunnerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RunnerEngineTest {

    @Test
    fun playerCanJumpAndDoubleJumpButNotTripleJump() {
        val engine = RunnerEngine(Random(7))
        val ready = engine.createRound().copy(countdownSec = 0f)

        val (afterFirst, ev1) = engine.onJump(ready, Player.ONE)
        assertEquals(1, afterFirst.playerOne.jumpsUsed)
        assertTrue(ev1.any { it is RunnerEvent.Jumped && !it.isDoubleJump })

        val (afterSecond, ev2) = engine.onJump(afterFirst, Player.ONE)
        assertEquals(2, afterSecond.playerOne.jumpsUsed)
        assertTrue(ev2.any { it is RunnerEvent.Jumped && it.isDoubleJump })

        val (afterThird, ev3) = engine.onJump(afterSecond, Player.ONE)
        assertEquals(2, afterThird.playerOne.jumpsUsed)
        assertTrue(ev3.isEmpty())
    }

    @Test
    fun jumpClearsGroundSpikeAndLandingResetsJumps() {
        val engine = RunnerEngine(Random(11))
        var state = engine.createRound().copy(countdownSec = 0f)
        state = engine.onJump(state, Player.TWO).first

        repeat(10) {
            state = engine.tick(state, 0.03f).first
        }
        assertTrue(state.playerTwo.y > 0.25f)

        val spikeBelow = RunnerObstacle(
            id = 99,
            x = RunnerState.PLAYER_X - 0.02f,
            width = 0.055f,
            height = 0.21f,
            bottomY = 0f,
            kind = ObstacleKind.SPIKE
        )
        assertFalse(engine.hitsObstacle(state.playerTwo, spikeBelow))

        // Step until landed
        repeat(40) {
            state = engine.tick(state, 0.03f).first
        }
        assertEquals(0f, state.playerTwo.y, 0.001f)
        assertEquals(0, state.playerTwo.jumpsUsed)
    }

    @Test
    fun crashingAwardsWinToOtherPlayer() {
        val engine = RunnerEngine(Random(5))
        val blocking = RunnerObstacle(
            id = 1,
            x = RunnerState.PLAYER_X - 0.01f,
            width = 0.068f,
            height = 0.30f,
            bottomY = 0f,
            kind = ObstacleKind.TALL_BLOCK
        )
        val initial = engine.createRound().copy(
            countdownSec = 0f,
            obstacles = listOf(blocking),
            playerTwo = com.blitzduel.game.game.RunnerAvatar(y = 0.42f, jumpsUsed = 1)
        )
        val (afterCrash, events) = engine.tick(initial, 0.01f)
        assertEquals(Player.TWO, afterCrash.winner)
        assertEquals(Player.ONE, afterCrash.crashedPlayer)
        assertTrue(events.any { it is RunnerEvent.Crashed })
    }
}
