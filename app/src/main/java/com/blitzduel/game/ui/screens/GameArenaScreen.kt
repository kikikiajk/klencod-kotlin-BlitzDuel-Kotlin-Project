package com.blitzduel.game.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.blitzduel.game.audio.HapticsHelper
import com.blitzduel.game.audio.SoundEffects
import com.blitzduel.game.game.GameMode
import com.blitzduel.game.game.GameSettings
import com.blitzduel.game.game.GameStrings
import com.blitzduel.game.game.MatchState
import com.blitzduel.game.game.Player
import com.blitzduel.game.ui.components.CenterDivider

@Composable
fun GameArenaScreen(
    match: MatchState,
    strings: GameStrings,
    settings: GameSettings,
    soundEffects: SoundEffects,
    haptics: HapticsHelper,
    onTogglePause: () -> Unit,
    onRoundFinished: (winner: Player, detail: String) -> Unit,
    onNextRound: () -> Unit,
    onRestartMatch: () -> Unit,
    onGoHome: () -> Unit
) {
    val overlayVisible = match.isPaused || match.roundWinner != null || match.matchWinner != null

    val divider: @Composable () -> Unit = {
        CenterDivider(
            match = match,
            strings = strings,
            onPauseClick = onTogglePause
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (match.activeMiniGame) {
            GameMode.LIGHTNING -> LightningScreen(
                roundKey = match.roundNumber,
                paused = overlayVisible,
                strings = strings,
                settings = settings,
                soundEffects = soundEffects,
                haptics = haptics,
                centerBar = divider,
                onRoundFinished = onRoundFinished
            )
            GameMode.RUNNER -> RunnerScreen(
                roundKey = match.roundNumber,
                paused = overlayVisible,
                strings = strings,
                settings = settings,
                soundEffects = soundEffects,
                haptics = haptics,
                centerBar = divider,
                onRoundFinished = onRoundFinished
            )
            GameMode.STAR_RUSH, GameMode.MEDLEY -> StarRushScreen(
                roundKey = match.roundNumber,
                paused = overlayVisible,
                strings = strings,
                settings = settings,
                soundEffects = soundEffects,
                haptics = haptics,
                centerBar = divider,
                onRoundFinished = onRoundFinished
            )
        }

        when {
            match.matchWinner != null -> ChampionOverlay(
                champion = match.matchWinner,
                match = match,
                strings = strings,
                settings = settings,
                onPlayAgain = onRestartMatch,
                onHome = onGoHome
            )
            match.roundWinner != null -> RoundWinnerOverlay(
                winner = match.roundWinner,
                match = match,
                strings = strings,
                settings = settings,
                onNextRound = onNextRound,
                onHome = onGoHome
            )
            match.isPaused -> PauseOverlay(
                strings = strings,
                onResume = onTogglePause,
                onRestart = onRestartMatch,
                onHome = onGoHome
            )
        }
    }
}
