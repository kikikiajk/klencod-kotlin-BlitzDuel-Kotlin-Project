package com.blitzduel.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.blitzduel.game.audio.HapticsHelper
import com.blitzduel.game.audio.SoundEffects
import com.blitzduel.game.data.GamePreferences
import com.blitzduel.game.game.AppScreen
import com.blitzduel.game.game.GameMode
import com.blitzduel.game.game.MatchState
import com.blitzduel.game.game.stringsFor
import com.blitzduel.game.ui.screens.GameArenaScreen
import com.blitzduel.game.ui.screens.HomeScreen
import com.blitzduel.game.ui.screens.SettingsDialog
import com.blitzduel.game.ui.theme.BlitzDuelTheme

@Composable
fun BlitzDuelApp() {
    val context = LocalContext.current
    val prefs = remember { GamePreferences(context) }
    val soundEffects = remember { SoundEffects() }
    val haptics = remember { HapticsHelper(context) }

    var settings by remember { mutableStateOf(prefs.load()) }
    var screen by remember { mutableStateOf(AppScreen.HOME) }
    var selectedMode by remember { mutableStateOf(GameMode.MEDLEY) }
    var matchState by remember { mutableStateOf(MatchState(targetWins = settings.targetWins)) }
    var showSettings by remember { mutableStateOf(false) }

    soundEffects.enabled = settings.soundEnabled
    haptics.enabled = settings.hapticsEnabled

    DisposableEffect(Unit) {
        onDispose { soundEffects.release() }
    }

    fun pickGame(mode: GameMode, previous: GameMode? = null): GameMode {
        if (mode != GameMode.MEDLEY) return mode
        val pool = GameMode.playableGames.filter { it != previous }
        return pool.random()
    }

    fun startNewMatch() {
        soundEffects.play(SoundEffects.Effect.TAP)
        haptics.light()
        matchState = MatchState(
            selectedMode = selectedMode,
            activeMiniGame = pickGame(selectedMode),
            targetWins = settings.targetWins,
            roundNumber = 1
        )
        screen = AppScreen.ARENA
    }

    val strings = stringsFor(settings.language)
    val layoutDirection = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    BlitzDuelTheme {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screenTransition"
            ) { currentScreen ->
                when (currentScreen) {
                    AppScreen.HOME -> HomeScreen(
                        selectedMode = selectedMode,
                        settings = settings,
                        strings = strings,
                        onSelectMode = {
                            soundEffects.play(SoundEffects.Effect.TAP)
                            haptics.tap()
                            selectedMode = it
                        },
                        onSelectTargetWins = { target ->
                            soundEffects.play(SoundEffects.Effect.TAP)
                            haptics.tap()
                            settings = settings.copy(targetWins = target)
                            prefs.save(settings)
                        },
                        onOpenSettings = {
                            soundEffects.play(SoundEffects.Effect.TAP)
                            showSettings = true
                        },
                        onStartGame = { startNewMatch() }
                    )

                    AppScreen.ARENA -> GameArenaScreen(
                        match = matchState,
                        strings = strings,
                        settings = settings,
                        soundEffects = soundEffects,
                        haptics = haptics,
                        onTogglePause = {
                            matchState = matchState.copy(isPaused = !matchState.isPaused)
                        },
                        onRoundFinished = { winner, detail ->
                            val updated = matchState.withRoundWinner(winner, detail)
                            matchState = updated
                            if (updated.matchWinner != null) {
                                soundEffects.play(SoundEffects.Effect.MATCH_WIN)
                                haptics.success()
                                settings = prefs.recordMatchWinner(settings, updated.matchWinner)
                            }
                        },
                        onNextRound = {
                            soundEffects.play(SoundEffects.Effect.TAP)
                            matchState = matchState.nextRound(
                                nextGame = pickGame(matchState.selectedMode, matchState.activeMiniGame)
                            )
                        },
                        onRestartMatch = { startNewMatch() },
                        onGoHome = {
                            soundEffects.play(SoundEffects.Effect.TAP)
                            screen = AppScreen.HOME
                        }
                    )
                }
            }

            if (showSettings) {
                SettingsDialog(
                    settings = settings,
                    strings = strings,
                    onUpdateSettings = { updated ->
                        settings = updated
                        prefs.save(updated)
                    },
                    onResetStats = {
                        settings = prefs.resetStats(settings)
                    },
                    onDismiss = { showSettings = false }
                )
            }
        }
    }
}
