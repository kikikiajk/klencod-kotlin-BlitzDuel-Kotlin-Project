package com.blitzduel.game.game

/**
 * Identifies either of the two local players sharing the same device.
 */
enum class Player {
    ONE, // Top half (rotated 180° for face-to-face play)
    TWO  // Bottom half (upright)
}

fun Player.opponent(): Player = if (this == Player.ONE) Player.TWO else Player.ONE

/**
 * Supported arcade mini-games plus a random medley tournament.
 */
enum class GameMode {
    LIGHTNING,  // Fast reaction duel with fake-outs
    RUNNER,     // Mirrored split-screen jump & obstacle race
    STAR_RUSH,  // 15-second symmetrical star vs bomb tapping duel
    MEDLEY;     // Rotates through all 3 mini-games randomly

    companion object {
        val playableGames: List<GameMode> = listOf(LIGHTNING, RUNNER, STAR_RUSH)
    }
}

/**
 * Top-level navigation screen state.
 */
enum class AppScreen {
    HOME,
    ARENA
}

/**
 * Runtime UI language selection.
 */
enum class AppLanguage {
    ARABIC,
    ENGLISH
}

/**
 * Persistent user settings and lifetime statistics.
 */
data class GameSettings(
    val language: AppLanguage = AppLanguage.ARABIC,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val targetWins: Int = 5,
    val playerOneName: String = "",
    val playerTwoName: String = "",
    val playerOneTotalWins: Int = 0,
    val playerTwoTotalWins: Int = 0,
    val totalMatchesPlayed: Int = 0
)

/**
 * Current match state spanning multiple rounds.
 */
data class MatchState(
    val selectedMode: GameMode = GameMode.MEDLEY,
    val activeMiniGame: GameMode = GameMode.LIGHTNING,
    val playerOneScore: Int = 0,
    val playerTwoScore: Int = 0,
    val targetWins: Int = 5,
    val roundNumber: Int = 1,
    val isPaused: Boolean = false,
    val roundWinner: Player? = null,
    val matchWinner: Player? = null,
    val lastRoundDetail: String = ""
) {
    fun scoreOf(player: Player): Int =
        if (player == Player.ONE) playerOneScore else playerTwoScore

    fun withRoundWinner(winner: Player, detail: String = ""): MatchState {
        val newP1 = playerOneScore + if (winner == Player.ONE) 1 else 0
        val newP2 = playerTwoScore + if (winner == Player.TWO) 1 else 0
        val champion = when {
            newP1 >= targetWins -> Player.ONE
            newP2 >= targetWins -> Player.TWO
            else -> null
        }
        return copy(
            playerOneScore = newP1,
            playerTwoScore = newP2,
            roundWinner = winner,
            matchWinner = champion,
            lastRoundDetail = detail
        )
    }

    fun nextRound(nextGame: GameMode): MatchState = copy(
        activeMiniGame = nextGame,
        roundNumber = roundNumber + 1,
        roundWinner = null,
        lastRoundDetail = "",
        isPaused = false
    )
}
