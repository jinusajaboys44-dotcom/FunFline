package com.example.games.chess

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ChessScreen(
    onBack: () -> Unit,
    onRecordWin: () -> Unit,
    viewModel: ChessViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sound = LocalSoundManager.current

    LaunchedEffect(Unit) {
        viewModel.setWinCallback(onRecordWin)
    }

    var prevMoveCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.moveHistory.size, state.phase) {
        val currentSize = state.moveHistory.size
        if (state.phase != ChessPhase.PLAYING) {
            prevMoveCount = currentSize
            return@LaunchedEffect
        }
        if (currentSize > prevMoveCount) {
            val lastNotation = state.moveHistory.lastOrNull()
            when {
                state.status == ChessStatus.CHECK -> sound.playSfx(SfxType.CHECK)
                lastNotation != null && lastNotation.contains("x") -> sound.playSfx(SfxType.CAPTURE)
                lastNotation != null -> sound.playSfx(SfxType.MOVE)
            }
        }
        prevMoveCount = currentSize
    }

    val isTerminal = viewModel.isTerminalStatus(state.status)
    val isMatchActive = state.hasStarted && !isTerminal
    val undoEnabled = viewModel.canUndo(state)

    BackHandler(enabled = isMatchActive) {
        // Locked during active match (board pick & play) until surrender or completion
    }

    val turnLabel = when {
        state.phase == ChessPhase.SETUP -> "Pilih mode lalu tekan BERMAIN"
        state.phase == ChessPhase.PICK_BOARD -> state.pickStatusMessage
        state.isBotThinking -> "Bot sedang berpikir..."
        state.actionHintMessage != null -> state.actionHintMessage!!
        state.status == ChessStatus.CHECK -> "SKAK! Gerakkan bidak yang sah untuk lindungi Raja, atau Undo Bidak"
        state.threatenedQueenSq != null -> "Ratu terancam! Gerakkan bidak yang sah untuk lanjut, atau Undo Bidak"
        state.isVsBot && state.position.turn == state.humanColor -> {
            val c = if (state.humanColor == PieceColor.WHITE) "Putih" else "Hitam"
            "Giliran Kamu ($c)"
        }
        state.isVsBot -> {
            val c = if (state.humanColor == PieceColor.WHITE) "Hitam" else "Putih"
            "Giliran Bot ($c)"
        }
        state.position.turn == PieceColor.WHITE -> "Giliran Putih (Pemain 1)"
        else -> "Giliran Hitam (Pemain 2)"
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
                title = "Chess Offline",
                subtitle = turnLabel,
                accentColor = BrandViolet,
                onBack = onBack,
                canExit = !isMatchActive,
                onRestart = null
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Control Panel (Mode Locked + Threat Alert + 5x Undo Bidak + Surrender; NO Flip Board)
                Surface(
                    color = ArcadeSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ArcadeBorder),
                    modifier = Modifier
                        .width(218.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val playerSideLabel = if (state.isVsBot) {
                                val side = if (state.humanColor == PieceColor.WHITE) "Putih" else "Hitam"
                                "Lawan Bot (${state.difficulty.label}) • $side"
                            } else {
                                "2 Pemain (Sama Orang)"
                            }
                            LockedModeBadge(
                                modeLabel = playerSideLabel,
                                accentColor = BrandViolet
                            )

                            // Threat / Check Warning Card
                            if (state.phase == ChessPhase.PLAYING &&
                                (state.status == ChessStatus.CHECK || state.threatenedQueenSq != null || state.actionHintMessage != null)
                            ) {
                                val isCheck = state.status == ChessStatus.CHECK
                                val alertColor = if (isCheck) BrandCrimson else BrandAmber
                                Surface(
                                    color = alertColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, alertColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isCheck) Icons.Rounded.WarningAmber else Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = alertColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = when {
                                                state.actionHintMessage != null -> state.actionHintMessage!!
                                                isCheck -> "Raja di-Skak! Pilih bidak mana saja yang sah untuk lanjut melindungi, atau Undo Bidak."
                                                else -> "Ratu terancam! Lanjut selamatkan dengan bidak yang sah, atau Undo Bidak."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    color = ArcadeSurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ArcadeBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Tangkapan",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "Putih: ${formatCaptured(state.capturedByWhite)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Hitam: ${formatCaptured(state.capturedByBlack)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BrandViolet,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    sound.playSfx(SfxType.UNDO)
                                    viewModel.undoMove()
                                },
                                enabled = undoEnabled,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandViolet,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("chess_undo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Undo Bidak (${state.undosRemaining})",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (state.phase == ChessPhase.PLAYING && !isTerminal && !state.isVsBot) {
                                OutlinedButton(
                                    onClick = { viewModel.agreeDraw() },
                                    border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("chess_draw_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Handshake,
                                        contentDescription = null,
                                        tint = BrandAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Seri (Remis)", color = BrandAmber)
                                }
                            }

                            if (state.phase == ChessPhase.PLAYING && !isTerminal) {
                                SurrenderButton(
                                    onSurrender = { viewModel.surrender() }
                                )
                            }
                        }
                    }
                }

                // Center Square 8x8 Chessboard (responsive fit via BoxWithConstraints; no manual flip)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    val boardSize = minOf(maxWidth, maxHeight)
                    Surface(
                        color = ArcadeSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(2.dp, BrandViolet.copy(alpha = 0.5f)),
                        modifier = Modifier.size(boardSize)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        ) {
                            val legalTargets = state.legalMovesForSelected.map { it.to }.toSet()

                            for (visualRow in 0..7) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    for (visualCol in 0..7) {
                                        val r = if (state.boardFlipped) 7 - visualRow else visualRow
                                        val c = if (state.boardFlipped) 7 - visualCol else visualCol
                                        val sq = r * 8 + c
                                        val isLight = (r + c) % 2 == 0
                                        val piece = state.position.board[sq]
                                        val isSelected = state.selectedSquare == sq
                                        val isLegalTarget = sq in legalTargets
                                        val isLastMove = state.lastMove?.from == sq || state.lastMove?.to == sq
                                        val isKingInCheckSq = (state.status == ChessStatus.CHECK || state.status == ChessStatus.CHECKMATE) &&
                                            piece?.type == PieceType.KING &&
                                            piece.color == state.position.turn
                                        val isQueenThreatSq = state.threatenedQueenSq == sq

                                        val baseBg = if (isLight) Color(0xFFDDE3F4) else Color(0xFF3E456B)
                                        val cellBg = when {
                                            isSelected -> BrandViolet.copy(alpha = 0.78f)
                                            isKingInCheckSq -> BrandCrimson.copy(alpha = 0.80f)
                                            isQueenThreatSq -> BrandAmber.copy(alpha = 0.72f)
                                            isLastMove -> Color(if (isLight) 0xFFEDE4A8 else 0xFF5D6249)
                                            else -> baseBg
                                        }

                                        val borderMod = if (isSelected) {
                                            Modifier.border(2.5.dp, BrandCyan)
                                        } else {
                                            Modifier
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .background(cellBg)
                                                .then(borderMod)
                                                .clickable(enabled = state.phase == ChessPhase.PLAYING && !isTerminal) {
                                                    viewModel.onSquareTap(sq)
                                                }
                                                .testTag("chess_sq_$sq"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (piece != null) {
                                                Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                                    drawChessPiece(piece)
                                                }
                                            }

                                            if (isLegalTarget) {
                                                if (piece != null) {
                                                    Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                                                        drawCircle(
                                                            color = BrandCyan.copy(alpha = 0.85f),
                                                            radius = size.minDimension * 0.44f,
                                                            style = Stroke(width = 4.dp.toPx())
                                                        )
                                                    }
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(BrandCyan.copy(alpha = 0.78f))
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

                // Right Move History Rail
                Surface(
                    color = ArcadeSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ArcadeBorder),
                    modifier = Modifier
                        .width(154.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Riwayat Langkah",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (state.moveHistory.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Putih jalan duluan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        } else {
                            val pairs = state.moveHistory.chunked(2)
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                itemsIndexed(pairs) { index, pair ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ArcadeSurfaceElevated)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${index + 1}.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = pair[0],
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = pair.getOrNull(1) ?: "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandViolet
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Phase 1: Setup Overlay (Sama Orang / Lawan Bot -> BERMAIN)
        VersusSetupOverlay(
            visible = state.phase == ChessPhase.SETUP && !isTerminal,
            gameTitle = "Chess Offline",
            subtitle = "Pilih lawan main sebelum menentukan papan (Putih / Hitam).",
            isVsBot = state.isVsBot,
            onSelectVsBot = { viewModel.setMode(it) },
            accentColor = BrandViolet,
            onStartGame = { viewModel.startGame() },
            onBackToLobby = onBack,
            extraOptions = {
                if (state.isVsBot) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChessDifficulty.entries.forEach { diff ->
                            val selected = state.difficulty == diff
                            Surface(
                                color = if (selected) BrandViolet.copy(alpha = 0.24f) else ArcadeSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) BrandViolet else ArcadeBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.setDifficulty(diff) }
                                    .testTag("chess_diff_${diff.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Bot ${diff.label}",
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

        // Phase 2: Pilih Papan Overlay (Bot picks first in Bot mode; random Putih/Hitam reveal)
        ChessPickBoardOverlay(
            visible = state.phase == ChessPhase.PICK_BOARD,
            isVsBot = state.isVsBot,
            boardColors = state.boardColors,
            botPickedIndex = state.botPickedBoardIndex,
            humanPickedIndex = state.humanPickedBoardIndex,
            statusMessage = state.pickStatusMessage,
            onSelectBoard = { viewModel.selectBoardChoice(it) },
            onPickRandom = { viewModel.pickRandomBoard() }
        )

        // Pawn Promotion Dialog
        if (state.pendingPromotion != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArcadeBg.copy(alpha = 0.75f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = ArcadeSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, BrandViolet),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Promosi Pion",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(
                                PieceType.QUEEN to "Menteri",
                                PieceType.ROOK to "Benteng",
                                PieceType.BISHOP to "Gajah",
                                PieceType.KNIGHT to "Kuda"
                            ).forEach { (type, label) ->
                                Button(
                                    onClick = { viewModel.selectPromotion(type) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandViolet),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(label)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isTerminal) {
            val winnerColor = when (state.status) {
                ChessStatus.RESIGNED -> (state.resignedColor ?: PieceColor.WHITE).opposite()
                else -> state.position.turn.opposite()
            }
            val winnerName = if (state.isVsBot) {
                if (winnerColor == state.humanColor) "Kamu" else "Bot"
            } else {
                if (winnerColor == PieceColor.WHITE) "Putih (Pemain 1)" else "Hitam (Pemain 2)"
            }
            val isWinOutcome = state.status == ChessStatus.CHECKMATE || state.status == ChessStatus.RESIGNED
            val isHumanVictory = isWinOutcome && (!state.isVsBot || winnerColor == state.humanColor)
            val title = if (isWinOutcome) "$winnerName Menang!" else "Permainan Seri!"
            val msg = when (state.status) {
                ChessStatus.CHECKMATE -> "Skakmat! Skak parah — Raja tidak bisa diselamatkan dan tidak bisa Undo."
                ChessStatus.RESIGNED -> "Lawan menyerah! Kemenangan resmi untuk $winnerName."
                ChessStatus.STALEMATE -> "Pat (Stalemate) — tidak ada langkah sah tersisa."
                ChessStatus.DRAW_INSUFFICIENT -> "Seri: Materi tidak cukup untuk melakukan skakmat."
                ChessStatus.DRAW_REPETITION -> "Seri: Posisi identik terulang 3 kali (Threefold Repetition)."
                ChessStatus.DRAW_AGREED -> "Seri berdasarkan kesepakatan kedua pemain."
                else -> "Seri berdasarkan aturan 50 langkah."
            }
            GameResultOverlay(
                visible = true,
                isVictory = isHumanVictory,
                title = title,
                message = msg,
                accentColor = BrandViolet,
                playAgainLabel = "Pilih Mode",
                onPlayAgain = { viewModel.returnToSetup() },
                onBackToLobby = onBack
            )
        }
    }
}

@Composable
private fun ChessPickBoardOverlay(
    visible: Boolean,
    isVsBot: Boolean,
    boardColors: List<PieceColor>,
    botPickedIndex: Int?,
    humanPickedIndex: Int?,
    statusMessage: String,
    onSelectBoard: (Int) -> Unit,
    onPickRandom: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArcadeBg.copy(alpha = 0.86f))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = ArcadeSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, BrandViolet.copy(alpha = 0.75f)),
                modifier = Modifier
                    .widthIn(min = 380.dp, max = 520.dp)
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Pilih Papan",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (idx in 0..1) {
                            val isTakenByBot = isVsBot && botPickedIndex == idx
                            val isPickedByHuman = humanPickedIndex == idx
                            val revealed = humanPickedIndex != null
                            val cardColor = boardColors[idx]
                            val colorText = if (cardColor == PieceColor.WHITE) "PUTIH" else "HITAM"

                            val canTap = !isTakenByBot && humanPickedIndex == null && (!isVsBot || botPickedIndex != null)

                            Surface(
                                color = when {
                                    isPickedByHuman -> BrandEmerald.copy(alpha = 0.22f)
                                    isTakenByBot -> BrandViolet.copy(alpha = 0.22f)
                                    else -> ArcadeSurfaceElevated
                                },
                                border = BorderStroke(
                                    1.5.dp,
                                    when {
                                        isPickedByHuman -> BrandEmerald
                                        isTakenByBot -> BrandViolet
                                        else -> ArcadeBorder
                                    }
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = canTap) { onSelectBoard(idx) }
                                    .testTag("pick_board_$idx")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (idx == 0) "Papan A" else "Papan B",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = when {
                                            revealed && isPickedByHuman -> "Kamu: $colorText"
                                            revealed && isTakenByBot -> "Bot: $colorText"
                                            revealed -> "Pemain 2: $colorText"
                                            isTakenByBot -> "Dipilih Bot"
                                            isVsBot && botPickedIndex == null -> "Bot sedang memilih..."
                                            else -> "Ketuk untuk pilih"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isPickedByHuman -> BrandEmerald
                                            isTakenByBot -> BrandViolet
                                            else -> TextSecondary
                                        },
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onPickRandom,
                        enabled = humanPickedIndex == null && (!isVsBot || botPickedIndex != null),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandViolet),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_board_random")
                    ) {
                        Icon(Icons.Rounded.Casino, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pilih Secara Acak", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private fun formatCaptured(list: List<PieceType>): String {
    if (list.isEmpty()) return "-"
    return list.joinToString(" ") {
        when (it) {
            PieceType.PAWN -> "P"
            PieceType.KNIGHT -> "N"
            PieceType.BISHOP -> "B"
            PieceType.ROOK -> "R"
            PieceType.QUEEN -> "Q"
            PieceType.KING -> "K"
        }
    }
}

private fun DrawScope.drawChessPiece(piece: ChessPiece) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val fill = if (piece.color == PieceColor.WHITE) Color(0xFFF8FAFC) else Color(0xFF141625)
    val stroke = if (piece.color == PieceColor.WHITE) Color(0xFF1E293B) else Color(0xFFA5B4FC)
    val sw = (w * 0.06f).coerceAtLeast(2f)

    fun drawBase(path: Path) {
        drawPath(path, color = fill, style = Fill)
        drawPath(path, color = stroke, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    when (piece.type) {
        PieceType.PAWN -> {
            val base = Path().apply {
                moveTo(cx - w * 0.28f, h * 0.86f)
                lineTo(cx + w * 0.28f, h * 0.86f)
                lineTo(cx + w * 0.20f, h * 0.72f)
                lineTo(cx + w * 0.12f, h * 0.45f)
                lineTo(cx - w * 0.12f, h * 0.45f)
                lineTo(cx - w * 0.20f, h * 0.72f)
                close()
            }
            drawBase(base)
            drawCircle(fill, radius = w * 0.18f, center = Offset(cx, h * 0.30f))
            drawCircle(stroke, radius = w * 0.18f, center = Offset(cx, h * 0.30f), style = Stroke(width = sw))
        }

        PieceType.ROOK -> {
            val path = Path().apply {
                moveTo(cx - w * 0.30f, h * 0.86f)
                lineTo(cx + w * 0.30f, h * 0.86f)
                lineTo(cx + w * 0.22f, h * 0.72f)
                lineTo(cx + w * 0.22f, h * 0.34f)
                lineTo(cx + w * 0.28f, h * 0.30f)
                lineTo(cx + w * 0.28f, h * 0.16f)
                lineTo(cx + w * 0.14f, h * 0.16f)
                lineTo(cx + w * 0.14f, h * 0.24f)
                lineTo(cx + w * 0.05f, h * 0.24f)
                lineTo(cx + w * 0.05f, h * 0.16f)
                lineTo(cx - w * 0.05f, h * 0.16f)
                lineTo(cx - w * 0.05f, h * 0.24f)
                lineTo(cx - w * 0.14f, h * 0.24f)
                lineTo(cx - w * 0.14f, h * 0.16f)
                lineTo(cx - w * 0.28f, h * 0.16f)
                lineTo(cx - w * 0.28f, h * 0.30f)
                lineTo(cx - w * 0.22f, h * 0.34f)
                lineTo(cx - w * 0.22f, h * 0.72f)
                close()
            }
            drawBase(path)
        }

        PieceType.BISHOP -> {
            val body = Path().apply {
                moveTo(cx - w * 0.28f, h * 0.86f)
                lineTo(cx + w * 0.28f, h * 0.86f)
                lineTo(cx + w * 0.18f, h * 0.70f)
                cubicTo(cx + w * 0.26f, h * 0.48f, cx + w * 0.18f, h * 0.28f, cx, h * 0.18f)
                cubicTo(cx - w * 0.18f, h * 0.28f, cx - w * 0.26f, h * 0.48f, cx - w * 0.18f, h * 0.70f)
                close()
            }
            drawBase(body)
            drawCircle(fill, radius = w * 0.07f, center = Offset(cx, h * 0.14f))
            drawCircle(stroke, radius = w * 0.07f, center = Offset(cx, h * 0.14f), style = Stroke(width = sw))
            drawLine(stroke, Offset(cx - w * 0.06f, h * 0.38f), Offset(cx + w * 0.06f, h * 0.50f), strokeWidth = sw)
        }

        PieceType.KNIGHT -> {
            val path = Path().apply {
                moveTo(cx - w * 0.28f, h * 0.86f)
                lineTo(cx + w * 0.28f, h * 0.86f)
                lineTo(cx + w * 0.22f, h * 0.62f)
                cubicTo(cx + w * 0.26f, h * 0.35f, cx + w * 0.12f, h * 0.16f, cx - w * 0.06f, h * 0.16f)
                lineTo(cx - w * 0.14f, h * 0.22f)
                lineTo(cx - w * 0.30f, h * 0.40f)
                lineTo(cx - w * 0.22f, h * 0.50f)
                lineTo(cx - w * 0.04f, h * 0.45f)
                lineTo(cx - w * 0.16f, h * 0.72f)
                close()
            }
            drawBase(path)
            drawCircle(stroke, radius = w * 0.04f, center = Offset(cx - w * 0.10f, h * 0.30f))
        }

        PieceType.QUEEN -> {
            val path = Path().apply {
                moveTo(cx - w * 0.30f, h * 0.86f)
                lineTo(cx + w * 0.30f, h * 0.86f)
                lineTo(cx + w * 0.22f, h * 0.70f)
                lineTo(cx + w * 0.34f, h * 0.30f)
                lineTo(cx + w * 0.16f, h * 0.48f)
                lineTo(cx + w * 0.12f, h * 0.22f)
                lineTo(cx, h * 0.44f)
                lineTo(cx - w * 0.12f, h * 0.22f)
                lineTo(cx - w * 0.16f, h * 0.48f)
                lineTo(cx - w * 0.34f, h * 0.30f)
                lineTo(cx - w * 0.22f, h * 0.70f)
                close()
            }
            drawBase(path)
            listOf(
                Offset(cx - w * 0.34f, h * 0.28f),
                Offset(cx - w * 0.12f, h * 0.20f),
                Offset(cx + w * 0.12f, h * 0.20f),
                Offset(cx + w * 0.34f, h * 0.28f)
            ).forEach {
                drawCircle(BrandAmber, radius = w * 0.045f, center = it)
            }
        }

        PieceType.KING -> {
            val path = Path().apply {
                moveTo(cx - w * 0.30f, h * 0.86f)
                lineTo(cx + w * 0.30f, h * 0.86f)
                lineTo(cx + w * 0.22f, h * 0.70f)
                cubicTo(cx + w * 0.34f, h * 0.48f, cx + w * 0.24f, h * 0.32f, cx + w * 0.06f, h * 0.36f)
                lineTo(cx - w * 0.06f, h * 0.36f)
                cubicTo(cx - w * 0.24f, h * 0.32f, cx - w * 0.34f, h * 0.48f, cx - w * 0.22f, h * 0.70f)
                close()
            }
            drawBase(path)
            drawLine(stroke, Offset(cx, h * 0.12f), Offset(cx, h * 0.34f), strokeWidth = sw * 1.2f, cap = StrokeCap.Round)
            drawLine(stroke, Offset(cx - w * 0.11f, h * 0.21f), Offset(cx + w * 0.11f, h * 0.21f), strokeWidth = sw * 1.2f, cap = StrokeCap.Round)
        }
    }
}
