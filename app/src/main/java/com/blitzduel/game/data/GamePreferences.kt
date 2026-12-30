package com.blitzduel.game.data

import android.content.Context
import android.content.SharedPreferences
import com.blitzduel.game.game.AppLanguage
import com.blitzduel.game.game.GameSettings
import com.blitzduel.game.game.Player

/**
 * Persists player preferences and win history using SharedPreferences.
 */
class GamePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): GameSettings {
        val langName = prefs.getString(KEY_LANGUAGE, AppLanguage.ARABIC.name)
        val language = AppLanguage.entries.firstOrNull { it.name == langName }
            ?: AppLanguage.ARABIC
        val targetWins = prefs.getInt(KEY_TARGET_WINS, 5).takeIf { it in listOf(3, 5, 7) } ?: 5
        return GameSettings(
            language = language,
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            targetWins = targetWins,
            playerOneName = prefs.getString(KEY_P1_NAME, "") ?: "",
            playerTwoName = prefs.getString(KEY_P2_NAME, "") ?: "",
            playerOneTotalWins = prefs.getInt(KEY_P1_WINS, 0),
            playerTwoTotalWins = prefs.getInt(KEY_P2_WINS, 0),
            totalMatchesPlayed = prefs.getInt(KEY_TOTAL_MATCHES, 0)
        )
    }

    fun save(settings: GameSettings) {
        prefs.edit()
            .putString(KEY_LANGUAGE, settings.language.name)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putInt(KEY_TARGET_WINS, settings.targetWins)
            .putString(KEY_P1_NAME, settings.playerOneName.take(18))
            .putString(KEY_P2_NAME, settings.playerTwoName.take(18))
            .putInt(KEY_P1_WINS, settings.playerOneTotalWins)
            .putInt(KEY_P2_WINS, settings.playerTwoTotalWins)
            .putInt(KEY_TOTAL_MATCHES, settings.totalMatchesPlayed)
            .apply()
    }

    fun recordMatchWinner(current: GameSettings, winner: Player): GameSettings {
        val updated = current.copy(
            playerOneTotalWins = current.playerOneTotalWins + if (winner == Player.ONE) 1 else 0,
            playerTwoTotalWins = current.playerTwoTotalWins + if (winner == Player.TWO) 1 else 0,
            totalMatchesPlayed = current.totalMatchesPlayed + 1
        )
        save(updated)
        return updated
    }

    fun resetStats(current: GameSettings): GameSettings {
        val updated = current.copy(
            playerOneTotalWins = 0,
            playerTwoTotalWins = 0,
            totalMatchesPlayed = 0
        )
        save(updated)
        return updated
    }

    private companion object {
        const val PREFS_NAME = "blitz_duel_prefs"
        const val KEY_LANGUAGE = "language"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_TARGET_WINS = "target_wins"
        const val KEY_P1_NAME = "p1_name"
        const val KEY_P2_NAME = "p2_name"
        const val KEY_P1_WINS = "p1_wins"
        const val KEY_P2_WINS = "p2_wins"
        const val KEY_TOTAL_MATCHES = "total_matches"
    }
}
