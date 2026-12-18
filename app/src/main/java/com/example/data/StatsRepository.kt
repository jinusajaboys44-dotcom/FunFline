package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "funfline_stats")

data class ArcadeStats(
    val billiardWins: Int = 0,
    val chessWins: Int = 0,
    val hangflineWins: Int = 0,
    val tictactoeWins: Int = 0,
    val burnwordWins: Int = 0,
    val hapticsEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true
) {
    val totalWins: Int
        get() = billiardWins + chessWins + hangflineWins + tictactoeWins + burnwordWins
}

enum class GameId {
    BILLIARD,
    CHESS,
    HANGFLINE,
    TICTACTOE,
    BURNWORD
}

class StatsRepository(private val context: Context) {
    private object Keys {
        val BILLIARD_WINS = intPreferencesKey("billiard_wins")
        val CHESS_WINS = intPreferencesKey("chess_wins")
        val HANGFLINE_WINS = intPreferencesKey("hangfline_wins")
        val TICTACTOE_WINS = intPreferencesKey("tictactoe_wins")
        val BURNWORD_WINS = intPreferencesKey("burnword_wins")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
    }

    val statsFlow: Flow<ArcadeStats> = context.dataStore.data.map { prefs ->
        ArcadeStats(
            billiardWins = prefs[Keys.BILLIARD_WINS] ?: 0,
            chessWins = prefs[Keys.CHESS_WINS] ?: 0,
            hangflineWins = prefs[Keys.HANGFLINE_WINS] ?: 0,
            tictactoeWins = prefs[Keys.TICTACTOE_WINS] ?: 0,
            burnwordWins = prefs[Keys.BURNWORD_WINS] ?: 0,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true
        )
    }

    suspend fun incrementWin(gameId: GameId) {
        val key = when (gameId) {
            GameId.BILLIARD -> Keys.BILLIARD_WINS
            GameId.CHESS -> Keys.CHESS_WINS
            GameId.HANGFLINE -> Keys.HANGFLINE_WINS
            GameId.TICTACTOE -> Keys.TICTACTOE_WINS
            GameId.BURNWORD -> Keys.BURNWORD_WINS
        }
        context.dataStore.edit { prefs ->
            prefs[key] = (prefs[key] ?: 0) + 1
        }
    }

    suspend fun toggleHaptics() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.HAPTICS_ENABLED] ?: true
            prefs[Keys.HAPTICS_ENABLED] = !current
        }
    }

    suspend fun toggleSfx() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SFX_ENABLED] ?: true
            prefs[Keys.SFX_ENABLED] = !current
        }
    }

    suspend fun toggleMusic() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.MUSIC_ENABLED] ?: true
            prefs[Keys.MUSIC_ENABLED] = !current
        }
    }
}
