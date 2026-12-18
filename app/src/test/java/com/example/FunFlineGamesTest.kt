package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.ArcadeStats
import com.example.data.GameId
import com.example.games.billiard.BilliardViewModel
import com.example.games.burnword.BurnWordStatus
import com.example.games.burnword.BurnWordViewModel
import com.example.games.chess.ChessEngine
import com.example.ui.lobby.GameCatalogItem
import com.example.ui.lobby.LobbyFilter
import com.example.ui.lobby.filterLobbyGames
import com.example.ui.lobby.shouldShowComingSoonCard
import com.example.games.chess.ChessMove
import com.example.games.chess.ChessPhase
import com.example.games.chess.ChessPiece
import com.example.games.chess.ChessPosition
import com.example.games.chess.ChessStatus
import com.example.games.chess.ChessViewModel
import com.example.games.chess.PieceColor
import com.example.games.chess.PieceType
import com.example.games.hangfline.HangflineStatus
import com.example.games.hangfline.HangflineViewModel
import com.example.games.tictactoe.TicTacToeViewModel
import com.example.games.tictactoe.TttMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FunFlineGamesTest {

    @Test
    fun `chess initial position has 20 legal moves and detects fools mate`() {
        var pos = ChessEngine.initialPosition()
        assertEquals(20, ChessEngine.legalMoves(pos).size)

        // Fool's mate: 1. f3 e5 2. g4 Qh4#
        pos = ChessEngine.applyMove(pos, ChessMove(from = 53, to = 45))
        pos = ChessEngine.applyMove(pos, ChessMove(from = 12, to = 28))
        pos = ChessEngine.applyMove(pos, ChessMove(from = 54, to = 38))
        pos = ChessEngine.applyMove(pos, ChessMove(from = 3, to = 39))

        assertEquals(ChessStatus.CHECKMATE, ChessEngine.status(pos))
        val botMove = ChessEngine.chooseBestMove(ChessEngine.initialPosition(), depth = 2)
        assertNotNull(botMove)
    }

    @Test
    fun `chess pick board assigns opposite colors and locks mode until surrender`() {
        val vm = ChessViewModel()
        vm.setMode(vsBot = false)
        assertFalse(vm.uiState.value.isVsBot)
        vm.startGame()
        assertEquals(ChessPhase.PICK_BOARD, vm.uiState.value.phase)
        assertTrue(vm.uiState.value.hasStarted)
        assertEquals(setOf(PieceColor.WHITE, PieceColor.BLACK), vm.uiState.value.boardColors.toSet())

        // Attempt to change mode mid-game should be ignored
        vm.setMode(vsBot = true)
        assertFalse(vm.uiState.value.isVsBot)

        vm.selectBoardChoice(0, autoConfirmImmediately = true)
        assertEquals(ChessPhase.PLAYING, vm.uiState.value.phase)
        assertEquals(vm.uiState.value.boardColors[0], vm.uiState.value.humanColor)
        assertEquals(5, vm.uiState.value.undosRemaining)

        vm.surrender()
        assertEquals(ChessStatus.RESIGNED, vm.uiState.value.status)

        vm.returnToSetup()
        assertEquals(ChessPhase.SETUP, vm.uiState.value.phase)
        assertFalse(vm.uiState.value.hasStarted)
        vm.setMode(vsBot = true)
        assertTrue(vm.uiState.value.isVsBot)
    }

    @Test
    fun `chess allows max 5 undos, allows undo or defend on check, and blocks undo on checkmate`() {
        val vm = ChessViewModel()
        vm.setMode(vsBot = false)
        vm.startGame()
        vm.selectBoardChoice(0, autoConfirmImmediately = true)

        // Make 6 legal back-and-forth knight/pawn moves (a3, a6, b3, b6, c3, c6)
        val moves = listOf(48 to 40, 8 to 16, 49 to 41, 9 to 17, 50 to 42, 10 to 18)
        for ((from, to) in moves) {
            vm.onSquareTap(from)
            vm.onSquareTap(to)
        }
        assertEquals(6, vm.uiState.value.moveHistory.size)
        assertTrue(vm.canUndo())

        // Undo 5 times -> hits limit of 5
        repeat(5) { expectedLeft ->
            assertTrue(vm.canUndo())
            vm.undoMove()
            assertEquals(4 - expectedLeft, vm.uiState.value.undosRemaining)
        }
        assertEquals(0, vm.uiState.value.undosRemaining)
        assertEquals(1, vm.uiState.value.moveHistory.size)
        assertFalse(vm.canUndo())

        // Start a fresh match to verify Checkmate locks Undo completely
        vm.surrender()
        vm.returnToSetup()
        vm.startGame()
        vm.selectBoardChoice(0, autoConfirmImmediately = true)

        // Fool's mate: 1. f3 e5 2. g4 Qh4#
        val foolsMate = listOf(53 to 45, 12 to 28, 54 to 38, 3 to 39)
        for ((from, to) in foolsMate) {
            vm.onSquareTap(from)
            vm.onSquareTap(to)
        }
        assertEquals(ChessStatus.CHECKMATE, vm.uiState.value.status)
        assertFalse(vm.canUndo())
    }

    @Test
    fun `chess detects remote queen threat and non-fatal check allows continuing or undo`() {
        // White Queen on d4 (sq = 35), Black Rook on d8 (sq = 3) attacking along file d
        val board = MutableList<ChessPiece?>(64) { null }
        board[60] = ChessPiece(PieceType.KING, PieceColor.WHITE)
        board[4] = ChessPiece(PieceType.KING, PieceColor.BLACK)
        board[35] = ChessPiece(PieceType.QUEEN, PieceColor.WHITE)
        board[3] = ChessPiece(PieceType.ROOK, PieceColor.BLACK)
        val pos = ChessPosition(board = board, turn = PieceColor.WHITE)

        assertEquals(35, ChessEngine.threatenedQueenSquare(pos, PieceColor.WHITE))
        assertNull(ChessEngine.threatenedQueenSquare(pos, PieceColor.BLACK))

        // In ViewModel: 1. e4 d5 2. Qh5? Nf6 -> Queen on h5 (31) is threatened by Knight on f6 (21)
        val vm = ChessViewModel()
        vm.setMode(vsBot = false)
        vm.startGame()
        vm.selectBoardChoice(0, autoConfirmImmediately = true)

        val seq = listOf(
            52 to 36, // e4
            11 to 27, // d5
            59 to 31, // Qh5
            6 to 21   // Nf6 (attacks h5 Queen from distance)
        )
        for ((from, to) in seq) {
            vm.onSquareTap(from)
            vm.onSquareTap(to)
        }
        assertEquals(31, vm.uiState.value.threatenedQueenSq)
        assertTrue(vm.canUndo())
        // Player can also choose NOT to undo and move Queen to safety (Qh5 -> e2 = 52)
        vm.onSquareTap(31)
        vm.onSquareTap(52)
        assertEquals(ChessStatus.ONGOING, vm.uiState.value.status)
        assertNull(vm.uiState.value.threatenedQueenSq)

        // Now verify CHECK allows continuing via a legal defending move (1. e4 e5 2. Qh5 Nc6 3. Qxf7+ Kxf7? Wait: Scholar's check 1. e4 f6 2. Qh5+ -> g6 blocks!)
        val checkVm = ChessViewModel()
        checkVm.setMode(vsBot = false)
        checkVm.startGame()
        checkVm.selectBoardChoice(0, autoConfirmImmediately = true)
        listOf(
            52 to 36, // 1. e4
            13 to 21, // 1... f6
            59 to 31  // 2. Qh5+ (Check!)
        ).forEach { (from, to) ->
            checkVm.onSquareTap(from)
            checkVm.onSquareTap(to)
        }
        assertEquals(ChessStatus.CHECK, checkVm.uiState.value.status)
        assertTrue(checkVm.canUndo())
        // Tapping an unrelated Black pawn (a7 = 8) gives hint and doesn't break board
        checkVm.onSquareTap(8)
        assertNotNull(checkVm.uiState.value.actionHintMessage)
        // Moving g7 -> g6 blocks check and continues game
        checkVm.onSquareTap(14)
        checkVm.onSquareTap(22)
        assertEquals(ChessStatus.ONGOING, checkVm.uiState.value.status)
        assertNull(checkVm.uiState.value.actionHintMessage)
    }

    @Test
    fun `billiard initial rack has 16 balls, locks mode, and detects no-ball-hit foul`() {
        val vm = BilliardViewModel()
        vm.setMode(vsBot = false)
        vm.startGame()
        assertTrue(vm.uiState.value.hasStarted)

        // Attempt to switch mode during active game is blocked
        vm.setMode(vsBot = true)
        assertFalse(vm.uiState.value.isVsBot)

        val initial = vm.uiState.value
        assertEquals(16, initial.balls.size)
        assertEquals(1, initial.balls.count { it.isCue })
        assertEquals(1, initial.balls.count { it.isEight })
        assertEquals(7, initial.balls.count { it.isSolid })
        assertEquals(7, initial.balls.count { it.isStripe })

        // Shoot away from the rack so cue ball stops without hitting any ball -> Foul!
        vm.shoot(angle = Math.PI.toFloat(), power = 0.25f)
        assertTrue(vm.uiState.value.isMoving)
        repeat(200) {
            if (vm.uiState.value.isMoving) vm.stepPhysics(0.03f)
        }
        assertFalse(vm.uiState.value.isMoving)
        assertTrue(vm.uiState.value.isBallInHand)
        assertEquals(2, vm.uiState.value.currentPlayer)
    }

    @Test
    fun `burnword requires start, shrinks on right, grows on wrong, explodes on 6 mistakes, extinguishes on win`() {
        val vm = BurnWordViewModel()
        val initialWord = vm.uiState.value.entry.word
        // Guesses before starting are ignored
        vm.guessLetter(initialWord.first())
        assertTrue(vm.uiState.value.guessedLetters.isEmpty())

        vm.startGame()
        val word = vm.uiState.value.entry.word
        val initialFire = vm.uiState.value.fireLevel

        val wrongChar = ('A'..'Z').first { it !in word }
        vm.guessLetter(wrongChar)
        assertTrue(vm.uiState.value.fireLevel > initialFire)

        val rightChar = word.first()
        val beforeRight = vm.uiState.value.fireLevel
        vm.guessLetter(rightChar)
        assertTrue(vm.uiState.value.fireLevel < beforeRight)

        word.forEach { vm.guessLetter(it) }
        assertEquals(BurnWordStatus.EXTINGUISHED, vm.uiState.value.status)
        assertEquals(0f, vm.uiState.value.fireLevel)

        vm.returnToSetup()
        vm.startGame()
        val word2 = vm.uiState.value.entry.word
        ('A'..'Z').filter { it !in word2 }.take(6).forEach { vm.guessLetter(it) }
        assertEquals(BurnWordStatus.EXPLODED, vm.uiState.value.status)
    }

    @Test
    fun `hangfline requires start, wins on full word, and loses after 6 mistakes`() {
        val vm = HangflineViewModel()
        vm.startGame()
        val word = vm.uiState.value.entry.word
        word.forEach { vm.guessLetter(it) }
        assertEquals(HangflineStatus.WON, vm.uiState.value.status)

        vm.returnToSetup()
        vm.startGame()
        val word2 = vm.uiState.value.entry.word
        ('A'..'Z').filter { it !in word2 }.take(6).forEach { vm.guessLetter(it) }
        assertEquals(HangflineStatus.LOST, vm.uiState.value.status)
        assertEquals(6, vm.uiState.value.mistakes)
    }

    @Test
    fun `tictactoe 2-player locks mode and detects row win`() {
        val vm = TicTacToeViewModel()
        vm.setMode(vsBot = false)
        vm.startGame()
        vm.setMode(vsBot = true)
        assertFalse(vm.uiState.value.isVsBot)

        vm.onCellTap(0) // X
        vm.onCellTap(3) // O
        vm.onCellTap(1) // X
        vm.onCellTap(4) // O
        vm.onCellTap(2) // X wins top row
        assertEquals(TttMark.X, vm.uiState.value.winner)
        assertEquals(listOf(0, 1, 2), vm.uiState.value.winningLine)
    }

    @Test
    fun `lobby search filters games by title, respects category filter, and matches coming soon`() {
        val defaults = ArcadeStats()
        assertTrue(defaults.sfxEnabled)
        assertTrue(defaults.musicEnabled)
        assertTrue(defaults.hapticsEnabled)

        val catalog = listOf(
            GameCatalogItem(GameId.BILLIARD, "8-Ball Offline", "Billiard 2D", "2 Pemain • Bot", false, Color.Green, Color.DarkGray, 0, "billiard"),
            GameCatalogItem(GameId.CHESS, "Chess Offline", "Catur lengkap", "2 Pemain • Bot", false, Color.Blue, Color.DarkGray, 0, "chess"),
            GameCatalogItem(GameId.HANGFLINE, "Hangfline", "Tebak kata lidi", "1 Pemain", true, Color.Magenta, Color.DarkGray, 0, "hangfline"),
            GameCatalogItem(GameId.TICTACTOE, "Tic Tac Toe Offline", "Duel 3x3", "2 Pemain • Bot", false, Color.Cyan, Color.DarkGray, 0, "tictactoe"),
            GameCatalogItem(GameId.BURNWORD, "BurnWord Offline", "Tebak kata api", "1 Pemain", true, Color.Red, Color.DarkGray, 0, "burnword")
        )

        val chessMatch = filterLobbyGames(catalog, LobbyFilter.ALL, "chess")
        assertEquals(listOf(GameId.CHESS), chessMatch.map { it.id })

        val soloWordMatch = filterLobbyGames(catalog, LobbyFilter.SOLO, "kata")
        assertEquals(listOf(GameId.HANGFLINE, GameId.BURNWORD), soloWordMatch.map { it.id })

        val mismatched = filterLobbyGames(catalog, LobbyFilter.SOLO, "chess")
        assertTrue(mismatched.isEmpty())

        assertTrue(shouldShowComingSoonCard(""))
        assertTrue(shouldShowComingSoonCard("coming"))
        assertTrue(shouldShowComingSoonCard("segera"))
        assertFalse(shouldShowComingSoonCard("chess"))
    }
}
