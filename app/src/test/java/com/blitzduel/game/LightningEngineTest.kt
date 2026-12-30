package com.blitzduel.game

import com.blitzduel.game.game.LightningEngine
import com.blitzduel.game.game.LightningEvent
import com.blitzduel.game.game.LightningPhase
import com.blitzduel.game.game.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LightningEngineTest {

    @Test
    fun readyCheckStartsWaitingOnlyWhenBothPlayersTap() {
        val engine = LightningEngine(Random(1))
        val initial = engine.createRound()
        assertEquals(LightningPhase.READY_CHECK, initial.phase)

        val (afterP1, _) = engine.onTap(initial, Player.ONE)
        assertEquals(LightningPhase.READY_CHECK, afterP1.phase)
        assertTrue(afterP1.playerOneReady)

        val (afterBoth, _) = engine.onTap(afterP1, Player.TWO)
        assertEquals(LightningPhase.WAITING, afterBoth.phase)
    }

    @Test
    fun tappingDuringWaitingTriggersFalseStartForOpponent() {
        val engine = LightningEngine(Random(2))
        var state = engine.createRound()
        state = engine.onTap(state, Player.ONE).first
        state = engine.onTap(state, Player.TWO).first

        val (afterFault, events) = engine.onTap(state, Player.ONE)
        assertEquals(LightningPhase.FINISHED, afterFault.phase)
        assertEquals(Player.ONE, afterFault.faultPlayer)
        assertEquals(Player.TWO, afterFault.winner)
        assertTrue(events.any { it is LightningEvent.FalseStart })
    }

    @Test
    fun tappingOnGoAwardsWinnerAndMeasuresReactionTime() {
        val engine = LightningEngine(Random(3))
        var state = engine.createRound().copy(
            phase = LightningPhase.WAITING,
            playerOneReady = true,
            playerTwoReady = true,
            fakeAtMs = null,
            goAtMs = 1000L
        )

        val (atGo, goEvents) = engine.tick(state, 1000L)
        // Clamped step tick should advance safely; drive loop until GO
        var current = atGo
        val collected = goEvents.toMutableList()
        var steps = 0
        while (current.phase != LightningPhase.GO && steps < 20) {
            val res = engine.tick(current, 100L)
            current = res.first
            collected.addAll(res.second)
            steps++
        }
        assertEquals(LightningPhase.GO, current.phase)
        assertTrue(collected.contains(LightningEvent.GoSignalStarted))

        // Wait 120ms then Player 2 taps
        current = engine.tick(current, 120L).first
        val (finished, winEvents) = engine.onTap(current, Player.TWO)
        assertEquals(LightningPhase.FINISHED, finished.phase)
        assertEquals(Player.TWO, finished.winner)
        assertNull(finished.faultPlayer)
        assertTrue((finished.reactionTimeMs ?: 0L) >= 120L)
        assertTrue(winEvents.any { it is LightningEvent.RoundWon })
    }
}
