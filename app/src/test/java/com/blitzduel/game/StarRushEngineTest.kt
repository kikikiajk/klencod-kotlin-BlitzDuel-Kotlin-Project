package com.blitzduel.game

import com.blitzduel.game.game.Player
import com.blitzduel.game.game.RushTarget
import com.blitzduel.game.game.StarRushEngine
import com.blitzduel.game.game.StarRushEvent
import com.blitzduel.game.game.TargetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StarRushEngineTest {

    @Test
    fun tappingStarAddsPointAndBombSubtractsFlooredAtZero() {
        val engine = StarRushEngine(Random(1))
        val star = RushTarget(1, Player.ONE, 0.5f, 0.5f, TargetKind.STAR)
        val bomb = RushTarget(2, Player.ONE, 0.2f, 0.2f, TargetKind.BOMB)
        val gem = RushTarget(3, Player.TWO, 0.5f, 0.5f, TargetKind.SUPER_GEM)

        var state = engine.createRound().copy(targets = listOf(star, bomb, gem))

        state = engine.onTap(state, Player.ONE, 0.5f, 0.5f).first
        assertEquals(1, state.playerOneScore)

        state = engine.onTap(state, Player.ONE, 0.2f, 0.2f).first
        assertEquals(0, state.playerOneScore) // clamped at zero

        state = engine.onTap(state, Player.TWO, 0.5f, 0.5f).first
        assertEquals(3, state.playerTwoScore)
    }

    @Test
    fun tieAtEndTriggersSuddenDeathAndFirstTapWins() {
        val engine = StarRushEngine(Random(2))
        val tied = engine.createRound().copy(
            playerOneScore = 4,
            playerTwoScore = 4,
            timeRemainingSec = 0.01f
        )

        val (sdState, sdEvents) = engine.tick(tied, 0.05f)
        assertTrue(sdState.suddenDeath)
        assertTrue(sdEvents.contains(StarRushEvent.SuddenDeathStarted))
        assertEquals(2, sdState.targets.size)

        val p1Star = sdState.targets.first { it.owner == Player.ONE }
        val (wonState, winEvents) = engine.onTap(sdState, Player.ONE, p1Star.x, p1Star.y)
        assertEquals(Player.ONE, wonState.winner)
        assertTrue(wonState.winBySuddenDeath)
        assertTrue(winEvents.any { it is StarRushEvent.RoundWon })
    }
}
