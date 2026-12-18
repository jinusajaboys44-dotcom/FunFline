package com.example.games.tictactoe

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.LocalSoundManager
import com.example.audio.SfxType
import com.example.ui.components.GameResultOverlay
import com.example.ui.components.GameTopBar
import com.example.ui.components.LockedModeBadge
import com.example.ui.components.SurrenderButton
import com.example.ui.components.VersusSetupOverlay
import com.example.ui.theme.ArcadeBg
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandPink
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TicTacToeScreen(
    onBack: () -> Unit,
    onRecordWin: () -> Unit,
    viewModel: TicTacToeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sound = LocalSoundManager.current

    LaunchedEffect(Unit) {
        viewModel.setWinCallback(onRecordWin)
    }

    val filledCount = state.board.count { it != null }
    LaunchedEffect(filledCount) {
        if (state.hasStarted && filledCount > 0 && state.winner == null && !state.isDraw) {
            sound.playSfx(SfxType.MOVE)
        }
    }

    val isTerminal = state.winner != null || state.isDraw
    val isMatchActive = state.hasStarted && !isTerminal

    BackHandler(enabled = isMatchActive) {
        // Locked during active match until surrender or completion
    }

    val turnText = when {
        !state.hasStarted -> "Pilih mode lalu tekan BERMAIN"
        state.isBotThinking -> "Bot sedang memilih..."
        state.currentTurn == TttMark.X -> "Giliran X (Pemain 1)"
        state.isVsBot -> "Giliran O (Bot)"
        else -> "Giliran O (Pemain 2)"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameTopBar(
                title = "Tic Tac Toe Offline",
                subtitle = turnText,
                accentColor = BrandCyan,
                onBack = onBack,
                canExit = !isMatchActive,
                onRestart = null
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Control & Score Panel (Mode locked during match)
                Surface(
                    color = ArcadeSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ArcadeBorder),
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            LockedModeBadge(
                                modeLabel = if (state.isVsBot) {
                                    "Lawan Bot (${state.difficulty.label})"
                                } else {
                                    "2 Pemain (Sama Orang)"
                                },
                                accentColor = BrandCyan
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ScoreChip("X (P1)", state.xScore, BrandCyan, Modifier.weight(1f))
                                ScoreChip("Seri", state.draws, TextSecondary, Modifier.weight(1f))
                                ScoreChip(
                                    if (state.isVsBot) "O (Bot)" else "O (P2)",
                                    state.oScore,
                                    BrandPink,
                                    Modifier.weight(1f)
                                )
                            }

                            Surface(
                                color = ArcadeSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ArcadeBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Aturan resmi 3x3: X jalan pertama, 3 tanda sejajar menang.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (isMatchActive) {
                            SurrenderButton(onSurrender = { viewModel.surrender() })
                        }
                    }
                }

                // Right Centered 3x3 Neon Board
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = ArcadeSurface,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.5.dp, BrandCyan.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                for (row in 0..2) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        for (col in 0..2) {
                                            val idx = row * 3 + col
                                            val mark = state.board[idx]
                                            val isWinCell = state.winningLine?.contains(idx) == true

                                            Surface(
                                                color = if (isWinCell) {
                                                    BrandEmerald.copy(alpha = 0.22f)
                                                } else {
                                                    ArcadeSurfaceElevated
                                                },
                                                border = BorderStroke(
                                                    1.5.dp,
                                                    when {
                                                        isWinCell -> BrandEmerald
                                                        mark == TttMark.X -> BrandCyan.copy(alpha = 0.55f)
                                                        mark == TttMark.O -> BrandPink.copy(alpha = 0.55f)
                                                        else -> ArcadeBorder
                                                    }
                                                ),
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable(
                                                        enabled = isMatchActive &&
                                                            mark == null &&
                                                            !state.isBotThinking
                                                    ) { viewModel.onCellTap(idx) }
                                                    .testTag("ttt_cell_$idx")
                                            ) {
                                                val progress by animateFloatAsState(
                                                    targetValue = if (mark != null) 1f else 0f,
                                                    animationSpec = tween(220),
                                                    label = "mark_anim_$idx"
                                                )
                                                if (mark != null) {
                                                    Canvas(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(16.dp)
                                                    ) {
                                                        if (mark == TttMark.X) {
                                                            val p1 = (progress * 2f).coerceIn(0f, 1f)
                                                            val p2 = ((progress - 0.5f) * 2f).coerceIn(0f, 1f)
                                                            drawLine(
                                                                color = BrandCyan,
                                                                start = Offset(0f, 0f),
                                                                end = Offset(size.width * p1, size.height * p1),
                                                                strokeWidth = 14f,
                                                                cap = StrokeCap.Round
                                                            )
                                                            if (p2 > 0f) {
                                                                drawLine(
                                                                    color = BrandCyan,
                                                                    start = Offset(size.width, 0f),
                                                                    end = Offset(size.width * (1f - p2), size.height * p2),
                                                                    strokeWidth = 14f,
                                                                    cap = StrokeCap.Round
                                                                )
                                                            }
                                                        } else {
                                                            drawArc(
                                                                color = BrandPink,
                                                                startAngle = -90f,
                                                                sweepAngle = 360f * progress,
                                                                useCenter = false,
                                                                style = Stroke(width = 14f, cap = StrokeCap.Round)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        VersusSetupOverlay(
            visible = !state.hasStarted && !isTerminal,
            gameTitle = "Tic Tac Toe Offline",
            subtitle = "Pilih lawan main sebelum memulai duel 3x3.",
            isVsBot = state.isVsBot,
            onSelectVsBot = { viewModel.setMode(it) },
            accentColor = BrandCyan,
            onStartGame = { viewModel.startGame() },
            onBackToLobby = onBack,
            extraOptions = {
                if (state.isVsBot) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TttDifficulty.entries.forEach { diff ->
                            val selected = state.difficulty == diff
                            Surface(
                                color = if (selected) BrandCyan.copy(alpha = 0.24f) else ArcadeSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) BrandCyan else ArcadeBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.setDifficulty(diff) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = diff.label,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) TextPrimary else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        )

        if (isTerminal) {
            val isVictory = state.winner == TttMark.X || (!state.isVsBot && state.winner != null)
            val title = when {
                state.isDraw -> "Hasil Seri!"
                state.winner == TttMark.X -> "Pemain X Menang!"
                state.isVsBot -> "Bot Menang!"
                else -> "Pemain O Menang!"
            }
            val msg = when {
                state.surrenderedBy != null -> {
                    val loser = if (state.surrenderedBy == TttMark.X) "Pemain X" else "Pemain O"
                    "$loser menyerah! Kemenangan resmi untuk lawan."
                }
                state.isDraw -> "Pertarungan sengit! Papan penuh tanpa pemenang."
                state.winner == TttMark.X -> "Garis kemenangan X berhasil terbentuk."
                state.isVsBot -> "Bot O berhasil membentuk garis kemenangan. Coba lagi!"
                else -> "Garis kemenangan O berhasil terbentuk."
            }
            GameResultOverlay(
                visible = true,
                isVictory = isVictory,
                title = title,
                message = msg,
                accentColor = BrandCyan,
                playAgainLabel = "Pilih Mode",
                onPlayAgain = { viewModel.returnToSetup() },
                onBackToLobby = onBack
            )
        }
    }
}

@Composable
private fun ScoreChip(
    label: String,
    score: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ArcadeSurfaceElevated,
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = color)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = "$score", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }
    }
}
