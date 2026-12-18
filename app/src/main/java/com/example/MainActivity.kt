package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.audio.LocalSoundManager
import com.example.audio.SfxType
import com.example.audio.SoundManager
import com.example.data.ArcadeStats
import com.example.data.GameId
import com.example.data.StatsRepository
import com.example.games.billiard.BilliardScreen
import com.example.games.burnword.BurnWordScreen
import com.example.games.chess.ChessScreen
import com.example.games.hangfline.HangflineScreen
import com.example.games.tictactoe.TicTacToeScreen
import com.example.ui.lobby.LobbyScreen
import com.example.ui.theme.FunFlineTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

const val ROUTE_LOBBY = "lobby"
const val ROUTE_BILLIARD = "billiard"
const val ROUTE_CHESS = "chess"
const val ROUTE_HANGFLINE = "hangfline"
const val ROUTE_TICTACTOE = "tictactoe"
const val ROUTE_BURNWORD = "burnword"

class MainActivity : ComponentActivity() {
    private val statsRepository by lazy { StatsRepository(applicationContext) }
    private val soundManager by lazy { SoundManager() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            FunFlineTheme {
                val navController = rememberNavController()
                val scope = rememberCoroutineScope()
                val view = LocalView.current

                LaunchedEffect(Unit) {
                    statsRepository.statsFlow.collect { prefs ->
                        soundManager.updatePreferences(
                            sfxOn = prefs.sfxEnabled,
                            musicOn = prefs.musicEnabled
                        )
                    }
                }

                fun triggerWin(gameId: GameId) {
                    scope.launch {
                        val current = statsRepository.statsFlow.first()
                        if (current.hapticsEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        }
                        statsRepository.incrementWin(gameId)
                    }
                }

                CompositionLocalProvider(LocalSoundManager provides soundManager) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_LOBBY
                    ) {
                        composable(ROUTE_LOBBY) {
                            val stats by statsRepository.statsFlow.collectAsStateWithLifecycle(initialValue = ArcadeStats())
                            LobbyScreen(
                                stats = stats,
                                onSelectGame = { gameId ->
                                    soundManager.playSfx(SfxType.TAP)
                                    val route = when (gameId) {
                                        GameId.BILLIARD -> ROUTE_BILLIARD
                                        GameId.CHESS -> ROUTE_CHESS
                                        GameId.HANGFLINE -> ROUTE_HANGFLINE
                                        GameId.TICTACTOE -> ROUTE_TICTACTOE
                                        GameId.BURNWORD -> ROUTE_BURNWORD
                                    }
                                    navController.navigate(route)
                                },
                                onToggleHaptics = {
                                    soundManager.playSfx(SfxType.TAP)
                                    scope.launch { statsRepository.toggleHaptics() }
                                },
                                onToggleSfx = {
                                    val turningOn = !stats.sfxEnabled
                                    scope.launch {
                                        statsRepository.toggleSfx()
                                        if (turningOn) {
                                            soundManager.updatePreferences(sfxOn = true, musicOn = stats.musicEnabled)
                                            soundManager.playSfx(SfxType.TAP)
                                        }
                                    }
                                },
                                onToggleMusic = {
                                    soundManager.playSfx(SfxType.TAP)
                                    scope.launch { statsRepository.toggleMusic() }
                                }
                            )
                        }

                        composable(ROUTE_BILLIARD) {
                            BilliardScreen(
                                onBack = { navController.popBackStack() },
                                onRecordWin = { triggerWin(GameId.BILLIARD) }
                            )
                        }

                        composable(ROUTE_CHESS) {
                            ChessScreen(
                                onBack = { navController.popBackStack() },
                                onRecordWin = { triggerWin(GameId.CHESS) }
                            )
                        }

                        composable(ROUTE_HANGFLINE) {
                            HangflineScreen(
                                onBack = { navController.popBackStack() },
                                onRecordWin = { triggerWin(GameId.HANGFLINE) }
                            )
                        }

                        composable(ROUTE_TICTACTOE) {
                            TicTacToeScreen(
                                onBack = { navController.popBackStack() },
                                onRecordWin = { triggerWin(GameId.TICTACTOE) }
                            )
                        }

                        composable(ROUTE_BURNWORD) {
                            BurnWordScreen(
                                onBack = { navController.popBackStack() },
                                onRecordWin = { triggerWin(GameId.BURNWORD) }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        soundManager.onResume()
    }

    override fun onPause() {
        soundManager.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        soundManager.release()
        super.onDestroy()
    }
}
