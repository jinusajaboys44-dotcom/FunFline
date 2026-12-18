package com.example.games.chess

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class ChessDifficulty(val label: String, val depth: Int) {
    EASY("Santai", 2),
    SMART("Pintar", 3)
}

enum class ChessPhase {
    SETUP,
    PICK_BOARD,
    PLAYING
}

data class ChessSnapshot(
    val position: ChessPosition,
    val lastMove: ChessMove?,
    val moveHistory: List<String>,
    val capturedByWhite: List<PieceType>,
    val capturedByBlack: List<PieceType>,
    val repetitionCounts: Map<String, Int>
)

data class ChessUiState(
    val position: ChessPosition = ChessEngine.initialPosition(),
    val status: ChessStatus = ChessStatus.ONGOING,
    val phase: ChessPhase = ChessPhase.SETUP,
    val isVsBot: Boolean = true,
    val difficulty: ChessDifficulty = ChessDifficulty.EASY,
    val humanColor: PieceColor = PieceColor.WHITE,
    val boardColors: List<PieceColor> = listOf(PieceColor.WHITE, PieceColor.BLACK),
    val botPickedBoardIndex: Int? = null,
    val humanPickedBoardIndex: Int? = null,
    val pickStatusMessage: String = "",
    val selectedSquare: Int? = null,
    val legalMovesForSelected: List<ChessMove> = emptyList(),
    val pendingPromotion: Pair<Int, Int>? = null,
    val lastMove: ChessMove? = null,
    val moveHistory: List<String> = emptyList(),
    val capturedByWhite: List<PieceType> = emptyList(),
    val capturedByBlack: List<PieceType> = emptyList(),
    val repetitionCounts: Map<String, Int> = mapOf(ChessEngine.positionKey(ChessEngine.initialPosition()) to 1),
    val historyStack: List<ChessSnapshot> = emptyList(),
    val undosRemaining: Int = 5,
    val threatenedQueenSq: Int? = null,
    val actionHintMessage: String? = null,
    val resignedColor: PieceColor? = null,
    val isBotThinking: Boolean = false
) {
    val hasStarted: Boolean get() = phase != ChessPhase.SETUP
    val boardFlipped: Boolean get() = isVsBot && humanColor == PieceColor.BLACK
}

class ChessViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private var onWinRecorded: (() -> Unit)? = null
    private var pickJob: Job? = null
    private var botJob: Job? = null

    fun setWinCallback(callback: () -> Unit) {
        onWinRecorded = callback
    }

    fun setMode(vsBot: Boolean) {
        val s = _uiState.value
        if (s.phase != ChessPhase.SETUP || s.isVsBot == vsBot) return
        _uiState.update { it.copy(isVsBot = vsBot) }
    }

    fun setDifficulty(difficulty: ChessDifficulty) {
        val s = _uiState.value
        if (s.phase != ChessPhase.SETUP) return
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun startGame() {
        pickJob?.cancel()
        botJob?.cancel()
        val s = _uiState.value
        val shuffledColors = if (Random.nextBoolean()) {
            listOf(PieceColor.WHITE, PieceColor.BLACK)
        } else {
            listOf(PieceColor.BLACK, PieceColor.WHITE)
        }
        val initPos = ChessEngine.initialPosition()
        _uiState.value = ChessUiState(
            position = initPos,
            phase = ChessPhase.PICK_BOARD,
            isVsBot = s.isVsBot,
            difficulty = s.difficulty,
            boardColors = shuffledColors,
            botPickedBoardIndex = null,
            humanPickedBoardIndex = null,
            pickStatusMessage = if (s.isVsBot) {
                "Bot memilih papan terlebih dahulu secara acak..."
            } else {
                "Pemain 1: pilih salah satu papan secara acak!"
            },
            repetitionCounts = mapOf(ChessEngine.positionKey(initPos) to 1)
        )

        if (s.isVsBot) {
            pickJob = viewModelScope.launch {
                delay(550)
                val botIdx = Random.nextInt(2)
                _uiState.update {
                    it.copy(
                        botPickedBoardIndex = botIdx,
                        pickStatusMessage = "Bot sudah memilih Papan ${if (botIdx == 0) "A" else "B"}! Sekarang giliran kamu memilih."
                    )
                }
            }
        }
    }

    fun selectBoardChoice(index: Int, autoConfirmImmediately: Boolean = false) {
        val s = _uiState.value
        if (s.phase != ChessPhase.PICK_BOARD || index !in 0..1) return
        if (s.humanPickedBoardIndex != null) return
        if (s.isVsBot && s.botPickedBoardIndex == null) {
            // Bot chooses first if user taps early
            pickJob?.cancel()
            val botIdx = 1 - index
            val chosenColor = s.boardColors[index]
            finalizeBoardPick(index, botIdx, chosenColor, autoConfirmImmediately)
            return
        }
        if (s.isVsBot && s.botPickedBoardIndex == index) return

        val botIdx = if (s.isVsBot) s.botPickedBoardIndex else (1 - index)
        val chosenColor = s.boardColors[index]
        finalizeBoardPick(index, botIdx, chosenColor, autoConfirmImmediately)
    }

    fun pickRandomBoard(autoConfirmImmediately: Boolean = false) {
        val s = _uiState.value
        if (s.phase != ChessPhase.PICK_BOARD || s.humanPickedBoardIndex != null) return
        val available = if (s.isVsBot && s.botPickedBoardIndex != null) {
            1 - s.botPickedBoardIndex
        } else {
            Random.nextInt(2)
        }
        selectBoardChoice(available, autoConfirmImmediately)
    }

    private fun finalizeBoardPick(
        humanIndex: Int,
        otherIndex: Int?,
        humanColor: PieceColor,
        immediate: Boolean
    ) {
        val colorLabel = if (humanColor == PieceColor.WHITE) "PUTIH (Jalan Duluan)" else "HITAM (Jalan Kedua)"
        _uiState.update {
            it.copy(
                humanPickedBoardIndex = humanIndex,
                botPickedBoardIndex = otherIndex,
                humanColor = humanColor,
                pickStatusMessage = if (it.isVsBot) {
                    "Kamu mendapat $colorLabel!"
                } else {
                    "Pemain 1 mendapat $colorLabel!"
                }
            )
        }

        if (immediate) {
            beginPlayingAfterPick()
        } else {
            pickJob = viewModelScope.launch {
                delay(750)
                beginPlayingAfterPick()
            }
        }
    }

    private fun beginPlayingAfterPick() {
        val s = _uiState.value
        if (s.phase != ChessPhase.PICK_BOARD) return
        _uiState.update {
            it.copy(
                phase = ChessPhase.PLAYING,
                undosRemaining = 5,
                threatenedQueenSq = ChessEngine.threatenedQueenSquare(it.position, it.position.turn),
                actionHintMessage = null
            )
        }
        if (s.isVsBot && s.humanColor == PieceColor.BLACK) {
            triggerBotMove()
        }
    }

    fun returnToSetup() {
        pickJob?.cancel()
        botJob?.cancel()
        val s = _uiState.value
        val init = ChessEngine.initialPosition()
        _uiState.value = ChessUiState(
            position = init,
            phase = ChessPhase.SETUP,
            isVsBot = s.isVsBot,
            difficulty = s.difficulty,
            repetitionCounts = mapOf(ChessEngine.positionKey(init) to 1)
        )
    }

    fun canUndo(state: ChessUiState = _uiState.value): Boolean {
        if (state.phase != ChessPhase.PLAYING) return false
        if (isTerminalStatus(state.status)) return false
        if (state.isBotThinking || state.pendingPromotion != null) return false
        if (state.undosRemaining <= 0 || state.historyStack.isEmpty()) return false
        return if (state.isVsBot) {
            state.historyStack.any { it.position.turn == state.humanColor }
        } else {
            true
        }
    }

    fun undoMove() {
        val s = _uiState.value
        if (!canUndo(s)) return

        val targetIdx = if (s.isVsBot) {
            s.historyStack.indexOfLast { it.position.turn == s.humanColor }
        } else {
            s.historyStack.lastIndex
        }
        if (targetIdx < 0) return

        val snap = s.historyStack[targetIdx]
        val newStack = s.historyStack.take(targetIdx)
        val newStatus = ChessEngine.status(snap.position, snap.repetitionCounts)
        val newQueenThreat = ChessEngine.threatenedQueenSquare(snap.position, snap.position.turn)

        _uiState.update {
            it.copy(
                position = snap.position,
                status = newStatus,
                lastMove = snap.lastMove,
                moveHistory = snap.moveHistory,
                capturedByWhite = snap.capturedByWhite,
                capturedByBlack = snap.capturedByBlack,
                repetitionCounts = snap.repetitionCounts,
                historyStack = newStack,
                undosRemaining = (it.undosRemaining - 1).coerceAtLeast(0),
                threatenedQueenSq = newQueenThreat,
                actionHintMessage = null,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null
            )
        }
    }

    fun surrender() {
        val s = _uiState.value
        if (s.phase != ChessPhase.PLAYING || isTerminalStatus(s.status) || s.isBotThinking) return
        val resigning = if (s.isVsBot) s.humanColor else s.position.turn
        if (!s.isVsBot) {
            onWinRecorded?.invoke()
        }
        _uiState.update {
            it.copy(
                status = ChessStatus.RESIGNED,
                resignedColor = resigning,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null
            )
        }
    }

    fun agreeDraw() {
        val s = _uiState.value
        if (s.phase != ChessPhase.PLAYING || s.isVsBot || isTerminalStatus(s.status)) return
        _uiState.update {
            it.copy(
                status = ChessStatus.DRAW_AGREED,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null
            )
        }
    }

    fun onSquareTap(sq: Int) {
        val s = _uiState.value
        if (s.phase != ChessPhase.PLAYING || s.isBotThinking || s.pendingPromotion != null) return
        if (isTerminalStatus(s.status)) return
        if (s.isVsBot && s.position.turn != s.humanColor) return

        val selected = s.selectedSquare
        if (selected != null) {
            if (selected == sq) {
                _uiState.update {
                    it.copy(
                        selectedSquare = null,
                        legalMovesForSelected = emptyList(),
                        actionHintMessage = null
                    )
                }
                return
            }
            val matching = s.legalMovesForSelected.filter { it.to == sq }
            if (matching.isNotEmpty()) {
                if (matching.size > 1 && matching.any { it.promotion != null }) {
                    _uiState.update { it.copy(pendingPromotion = selected to sq, actionHintMessage = null) }
                } else {
                    executeMove(matching.first())
                }
                return
            }
        }

        val piece = s.position.board[sq]
        if (piece != null && piece.color == s.position.turn) {
            val allLegal = ChessEngine.legalMoves(s.position).filter { it.from == sq }
            val hint = if (allLegal.isEmpty()) {
                if (s.status == ChessStatus.CHECK) {
                    "Bidak ini tidak bisa melindungi Raja — pilih bidak lain yang sah atau tekan Undo Bidak."
                } else {
                    "Bidak ini tidak memiliki langkah sah."
                }
            } else null
            _uiState.update {
                it.copy(
                    selectedSquare = sq,
                    legalMovesForSelected = allLegal,
                    actionHintMessage = hint
                )
            }
        } else {
            _uiState.update {
                it.copy(selectedSquare = null, legalMovesForSelected = emptyList(), actionHintMessage = null)
            }
        }
    }

    fun selectPromotion(type: PieceType) {
        val s = _uiState.value
        val pair = s.pendingPromotion ?: return
        val move = ChessEngine.legalMoves(s.position).firstOrNull {
            it.from == pair.first && it.to == pair.second && it.promotion == type
        } ?: return
        _uiState.update { it.copy(pendingPromotion = null) }
        executeMove(move)
    }

    private fun executeMove(move: ChessMove) {
        val s = _uiState.value
        val pos = s.position
        val notation = ChessEngine.formatNotation(pos, move)
        val capturedPiece = if (move.isEnPassant) {
            PieceType.PAWN
        } else {
            pos.board[move.to]?.type
        }

        val snapshot = ChessSnapshot(
            position = pos,
            lastMove = s.lastMove,
            moveHistory = s.moveHistory,
            capturedByWhite = s.capturedByWhite,
            capturedByBlack = s.capturedByBlack,
            repetitionCounts = s.repetitionCounts
        )

        val newCapWhite = s.capturedByWhite.toMutableList()
        val newCapBlack = s.capturedByBlack.toMutableList()
        if (capturedPiece != null) {
            if (pos.turn == PieceColor.WHITE) newCapWhite.add(capturedPiece)
            else newCapBlack.add(capturedPiece)
        }

        val nextPos = ChessEngine.applyMove(pos, move)
        val nextKey = ChessEngine.positionKey(nextPos)
        val nextRepMap = s.repetitionCounts.toMutableMap()
        nextRepMap[nextKey] = (nextRepMap[nextKey] ?: 0) + 1

        val nextStatus = ChessEngine.status(nextPos, nextRepMap)
        val suffix = when (nextStatus) {
            ChessStatus.CHECKMATE -> "#"
            ChessStatus.CHECK -> "+"
            else -> ""
        }
        val queenThreat = if (!isTerminalStatus(nextStatus)) {
            ChessEngine.threatenedQueenSquare(nextPos, nextPos.turn)
        } else null

        if (nextStatus == ChessStatus.CHECKMATE) {
            val winnerIsHuman = !s.isVsBot || pos.turn == s.humanColor
            if (winnerIsHuman) onWinRecorded?.invoke()
        }

        _uiState.update {
            it.copy(
                position = nextPos,
                status = nextStatus,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                lastMove = move,
                moveHistory = it.moveHistory + (notation + suffix),
                capturedByWhite = newCapWhite,
                capturedByBlack = newCapBlack,
                repetitionCounts = nextRepMap,
                historyStack = it.historyStack + snapshot,
                threatenedQueenSq = queenThreat,
                actionHintMessage = null
            )
        }

        if (s.isVsBot && nextPos.turn != s.humanColor &&
            (nextStatus == ChessStatus.ONGOING || nextStatus == ChessStatus.CHECK)
        ) {
            triggerBotMove()
        }
    }

    private fun triggerBotMove() {
        botJob?.cancel()
        botJob = viewModelScope.launch {
            _uiState.update { it.copy(isBotThinking = true) }
            try {
                delay(280)
                val s = _uiState.value
                val best = withContext(Dispatchers.Default) {
                    ChessEngine.chooseBestMove(s.position, s.difficulty.depth)
                }
                _uiState.update { it.copy(isBotThinking = false) }
                if (best != null && _uiState.value.phase == ChessPhase.PLAYING && !isTerminalStatus(_uiState.value.status)) {
                    executeMove(best)
                }
            } finally {
                _uiState.update { it.copy(isBotThinking = false) }
            }
        }
    }

    fun isTerminalStatus(status: ChessStatus): Boolean = when (status) {
        ChessStatus.CHECKMATE,
        ChessStatus.STALEMATE,
        ChessStatus.DRAW_INSUFFICIENT,
        ChessStatus.DRAW_FIFTY_MOVE,
        ChessStatus.DRAW_REPETITION,
        ChessStatus.DRAW_AGREED,
        ChessStatus.RESIGNED -> true
        ChessStatus.ONGOING,
        ChessStatus.CHECK -> false
    }
}
