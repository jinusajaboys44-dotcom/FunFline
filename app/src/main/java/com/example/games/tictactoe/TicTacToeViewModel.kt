package com.example.games.tictactoe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TttMark { X, O }

enum class TttDifficulty(val label: String) {
    CASUAL("Santai"),
    UNBEATABLE("Tak Terkalahkan")
}

data class TttUiState(
    val board: List<TttMark?> = List(9) { null },
    val hasStarted: Boolean = false,
    val currentTurn: TttMark = TttMark.X,
    val isVsBot: Boolean = true,
    val difficulty: TttDifficulty = TttDifficulty.UNBEATABLE,
    val winner: TttMark? = null,
    val winningLine: List<Int>? = null,
    val isDraw: Boolean = false,
    val surrenderedBy: TttMark? = null,
    val xScore: Int = 0,
    val oScore: Int = 0,
    val draws: Int = 0,
    val isBotThinking: Boolean = false
)

class TicTacToeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(TttUiState())
    val uiState: StateFlow<TttUiState> = _uiState.asStateFlow()

    private var onWinRecorded: (() -> Unit)? = null

    private val winLines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    fun setWinCallback(callback: () -> Unit) {
        onWinRecorded = callback
    }

    fun setMode(vsBot: Boolean) {
        val s = _uiState.value
        if (s.hasStarted || s.isVsBot == vsBot) return
        _uiState.update { it.copy(isVsBot = vsBot) }
    }

    fun setDifficulty(difficulty: TttDifficulty) {
        val s = _uiState.value
        if (s.hasStarted) return
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun startGame() {
        _uiState.update {
            it.copy(
                board = List(9) { null },
                hasStarted = true,
                currentTurn = TttMark.X,
                winner = null,
                winningLine = null,
                isDraw = false,
                surrenderedBy = null,
                isBotThinking = false
            )
        }
    }

    fun returnToSetup() {
        _uiState.update {
            it.copy(
                board = List(9) { null },
                hasStarted = false,
                currentTurn = TttMark.X,
                winner = null,
                winningLine = null,
                isDraw = false,
                surrenderedBy = null,
                isBotThinking = false
            )
        }
    }

    fun surrender() {
        val s = _uiState.value
        if (!s.hasStarted || s.winner != null || s.isDraw || s.isBotThinking) return
        val surrendering = if (s.isVsBot) TttMark.X else s.currentTurn
        val winner = if (surrendering == TttMark.X) TttMark.O else TttMark.X
        if (!s.isVsBot) {
            onWinRecorded?.invoke()
        }
        _uiState.update {
            it.copy(
                winner = winner,
                surrenderedBy = surrendering,
                xScore = if (winner == TttMark.X) it.xScore + 1 else it.xScore,
                oScore = if (winner == TttMark.O) it.oScore + 1 else it.oScore
            )
        }
    }

    fun onCellTap(index: Int) {
        val s = _uiState.value
        if (!s.hasStarted || s.winner != null || s.isDraw || s.isBotThinking) return
        if (s.board[index] != null) return
        if (s.isVsBot && s.currentTurn == TttMark.O) return

        placeMark(index)
    }

    private fun placeMark(index: Int) {
        val s = _uiState.value
        val newBoard = s.board.toMutableList()
        newBoard[index] = s.currentTurn

        val winLine = findWinningLine(newBoard, s.currentTurn)
        if (winLine != null) {
            if (!s.isVsBot || s.currentTurn == TttMark.X) {
                onWinRecorded?.invoke()
            }
            _uiState.update {
                it.copy(
                    board = newBoard,
                    winner = s.currentTurn,
                    winningLine = winLine,
                    xScore = if (s.currentTurn == TttMark.X) it.xScore + 1 else it.xScore,
                    oScore = if (s.currentTurn == TttMark.O) it.oScore + 1 else it.oScore
                )
            }
            return
        }

        if (newBoard.all { it != null }) {
            _uiState.update {
                it.copy(board = newBoard, isDraw = true, draws = it.draws + 1)
            }
            return
        }

        val nextTurn = if (s.currentTurn == TttMark.X) TttMark.O else TttMark.X
        _uiState.update {
            it.copy(board = newBoard, currentTurn = nextTurn)
        }

        if (s.isVsBot && nextTurn == TttMark.O) {
            triggerBotMove()
        }
    }

    private fun triggerBotMove() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBotThinking = true) }
            delay(320)
            val s = _uiState.value
            val emptyCells = s.board.indices.filter { s.board[it] == null }
            if (emptyCells.isEmpty() || !s.hasStarted || s.winner != null) {
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }
            val move = when (s.difficulty) {
                TttDifficulty.CASUAL -> emptyCells.random()
                TttDifficulty.UNBEATABLE -> bestMinimaxMove(s.board)
            }
            _uiState.update { it.copy(isBotThinking = false) }
            placeMark(move)
        }
    }

    private fun findWinningLine(board: List<TttMark?>, mark: TttMark): List<Int>? =
        winLines.firstOrNull { line -> line.all { board[it] == mark } }

    private fun bestMinimaxMove(board: List<TttMark?>): Int {
        var bestScore = Int.MIN_VALUE
        var bestMove = board.indexOfFirst { it == null }
        val mutable = board.toMutableList()
        for (i in 0..8) {
            if (mutable[i] == null) {
                mutable[i] = TttMark.O
                val score = minimax(mutable, 0, false)
                mutable[i] = null
                if (score > bestScore) {
                    bestScore = score
                    bestMove = i
                }
            }
        }
        return bestMove
    }

    private fun minimax(board: MutableList<TttMark?>, depth: Int, isMaximizing: Boolean): Int {
        if (findWinningLine(board, TttMark.O) != null) return 10 - depth
        if (findWinningLine(board, TttMark.X) != null) return depth - 10
        if (board.all { it != null }) return 0

        if (isMaximizing) {
            var best = Int.MIN_VALUE
            for (i in 0..8) {
                if (board[i] == null) {
                    board[i] = TttMark.O
                    best = maxOf(best, minimax(board, depth + 1, false))
                    board[i] = null
                }
            }
            return best
        } else {
            var best = Int.MAX_VALUE
            for (i in 0..8) {
                if (board[i] == null) {
                    board[i] = TttMark.X
                    best = minOf(best, minimax(board, depth + 1, true))
                    board[i] = null
                }
            }
            return best
        }
    }
}
