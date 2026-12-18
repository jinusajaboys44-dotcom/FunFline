package com.example.games.chess

import kotlin.math.abs

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val value: Int, val symbol: String) {
    PAWN(100, ""),
    KNIGHT(320, "N"),
    BISHOP(330, "B"),
    ROOK(500, "R"),
    QUEEN(900, "Q"),
    KING(20000, "K")
}

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor
)

data class ChessMove(
    val from: Int,
    val to: Int,
    val promotion: PieceType? = null,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val isEnPassant: Boolean = false
)

data class ChessPosition(
    val board: List<ChessPiece?>,
    val turn: PieceColor = PieceColor.WHITE,
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true,
    val enPassantSquare: Int? = null,
    val halfMoveClock: Int = 0
)

enum class ChessStatus {
    ONGOING,
    CHECK,
    CHECKMATE,
    STALEMATE,
    DRAW_INSUFFICIENT,
    DRAW_FIFTY_MOVE,
    DRAW_REPETITION,
    DRAW_AGREED,
    RESIGNED
}

object ChessEngine {

    fun initialPosition(): ChessPosition {
        val board = MutableList<ChessPiece?>(64) { null }
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        for (c in 0..7) {
            board[c] = ChessPiece(backRank[c], PieceColor.BLACK)
            board[8 + c] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
            board[48 + c] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
            board[56 + c] = ChessPiece(backRank[c], PieceColor.WHITE)
        }
        return ChessPosition(board = board)
    }

    fun legalMoves(pos: ChessPosition): List<ChessMove> {
        val pseudo = pseudoLegalMoves(pos, pos.turn)
        return pseudo.filter { move ->
            val next = applyMove(pos, move)
            !isKingInCheck(next, pos.turn)
        }
    }

    fun positionKey(pos: ChessPosition): String = buildString {
        for (p in pos.board) {
            if (p == null) append('.') else {
                val c = when (p.type) {
                    PieceType.PAWN -> 'p'
                    PieceType.KNIGHT -> 'n'
                    PieceType.BISHOP -> 'b'
                    PieceType.ROOK -> 'r'
                    PieceType.QUEEN -> 'q'
                    PieceType.KING -> 'k'
                }
                append(if (p.color == PieceColor.WHITE) c.uppercaseChar() else c)
            }
        }
        append(if (pos.turn == PieceColor.WHITE) 'w' else 'b')
        if (pos.whiteKingSide) append('K')
        if (pos.whiteQueenSide) append('Q')
        if (pos.blackKingSide) append('k')
        if (pos.blackQueenSide) append('q')
        append(pos.enPassantSquare ?: -1)
    }

    fun status(pos: ChessPosition, repetitionCounts: Map<String, Int> = emptyMap()): ChessStatus {
        if (pos.halfMoveClock >= 100) return ChessStatus.DRAW_FIFTY_MOVE
        if (isInsufficientMaterial(pos)) return ChessStatus.DRAW_INSUFFICIENT
        if ((repetitionCounts[positionKey(pos)] ?: 0) >= 3) return ChessStatus.DRAW_REPETITION

        val moves = legalMoves(pos)
        val inCheck = isKingInCheck(pos, pos.turn)
        return when {
            moves.isEmpty() && inCheck -> ChessStatus.CHECKMATE
            moves.isEmpty() -> ChessStatus.STALEMATE
            inCheck -> ChessStatus.CHECK
            else -> ChessStatus.ONGOING
        }
    }

    fun isKingInCheck(pos: ChessPosition, color: PieceColor): Boolean {
        val kingSq = pos.board.indexOfFirst { it?.type == PieceType.KING && it.color == color }
        if (kingSq == -1) return false
        return isSquareAttacked(pos, kingSq, color.opposite())
    }

    fun threatenedQueenSquare(pos: ChessPosition, color: PieceColor): Int? {
        for (sq in 0..63) {
            val p = pos.board[sq]
            if (p?.type == PieceType.QUEEN && p.color == color) {
                if (isSquareAttacked(pos, sq, color.opposite())) return sq
            }
        }
        return null
    }

    fun applyMove(pos: ChessPosition, move: ChessMove): ChessPosition {
        val newBoard = pos.board.toMutableList()
        val moving = newBoard[move.from] ?: return pos
        val captured = newBoard[move.to]

        newBoard[move.from] = null
        newBoard[move.to] = if (move.promotion != null) {
            ChessPiece(move.promotion, moving.color)
        } else {
            moving
        }

        if (move.isEnPassant) {
            val dir = if (moving.color == PieceColor.WHITE) 1 else -1
            val capRow = (move.to / 8) + dir
            val capCol = move.to % 8
            newBoard[capRow * 8 + capCol] = null
        }

        if (move.isCastleKingSide) {
            val row = move.from / 8
            newBoard[row * 8 + 5] = newBoard[row * 8 + 7]
            newBoard[row * 8 + 7] = null
        } else if (move.isCastleQueenSide) {
            val row = move.from / 8
            newBoard[row * 8 + 3] = newBoard[row * 8 + 0]
            newBoard[row * 8 + 0] = null
        }

        var wK = pos.whiteKingSide
        var wQ = pos.whiteQueenSide
        var bK = pos.blackKingSide
        var bQ = pos.blackQueenSide

        if (moving.type == PieceType.KING) {
            if (moving.color == PieceColor.WHITE) { wK = false; wQ = false }
            else { bK = false; bQ = false }
        }
        if (move.from == 63 || move.to == 63) wK = false
        if (move.from == 56 || move.to == 56) wQ = false
        if (move.from == 7 || move.to == 7) bK = false
        if (move.from == 0 || move.to == 0) bQ = false

        var ep: Int? = null
        if (moving.type == PieceType.PAWN && abs((move.to / 8) - (move.from / 8)) == 2) {
            ep = (move.from + move.to) / 2
        }

        val resetClock = moving.type == PieceType.PAWN || captured != null || move.isEnPassant

        return ChessPosition(
            board = newBoard,
            turn = pos.turn.opposite(),
            whiteKingSide = wK,
            whiteQueenSide = wQ,
            blackKingSide = bK,
            blackQueenSide = bQ,
            enPassantSquare = ep,
            halfMoveClock = if (resetClock) 0 else pos.halfMoveClock + 1
        )
    }

    fun formatNotation(pos: ChessPosition, move: ChessMove): String {
        if (move.isCastleKingSide) return "O-O"
        if (move.isCastleQueenSide) return "O-O-O"
        val piece = pos.board[move.from] ?: return ""
        val files = "abcdefgh"
        val toFile = files[move.to % 8]
        val toRank = 8 - (move.to / 8)
        val isCapture = pos.board[move.to] != null || move.isEnPassant
        val prefix = if (piece.type == PieceType.PAWN) {
            if (isCapture) "${files[move.from % 8]}x" else ""
        } else {
            piece.type.symbol + if (isCapture) "x" else ""
        }
        val promo = if (move.promotion != null) "=${move.promotion.symbol}" else ""
        return "$prefix$toFile$toRank$promo"
    }

    private fun pseudoLegalMoves(pos: ChessPosition, color: PieceColor): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        for (sq in 0..63) {
            val piece = pos.board[sq] ?: continue
            if (piece.color != color) continue
            val r = sq / 8
            val c = sq % 8

            when (piece.type) {
                PieceType.PAWN -> {
                    val dir = if (color == PieceColor.WHITE) -1 else 1
                    val startRow = if (color == PieceColor.WHITE) 6 else 1
                    val promoRow = if (color == PieceColor.WHITE) 0 else 7
                    val oneStepR = r + dir
                    if (oneStepR in 0..7) {
                        val oneSq = oneStepR * 8 + c
                        if (pos.board[oneSq] == null) {
                            if (oneStepR == promoRow) {
                                listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach {
                                    moves.add(ChessMove(sq, oneSq, promotion = it))
                                }
                            } else {
                                moves.add(ChessMove(sq, oneSq))
                                if (r == startRow) {
                                    val twoSq = (r + 2 * dir) * 8 + c
                                    if (pos.board[twoSq] == null) {
                                        moves.add(ChessMove(sq, twoSq))
                                    }
                                }
                            }
                        }
                        for (dc in listOf(-1, 1)) {
                            val nc = c + dc
                            if (nc !in 0..7) continue
                            val capSq = oneStepR * 8 + nc
                            val target = pos.board[capSq]
                            if (target != null && target.color != color) {
                                if (oneStepR == promoRow) {
                                    listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach {
                                        moves.add(ChessMove(sq, capSq, promotion = it))
                                    }
                                } else {
                                    moves.add(ChessMove(sq, capSq))
                                }
                            } else if (pos.enPassantSquare == capSq) {
                                moves.add(ChessMove(sq, capSq, isEnPassant = true))
                            }
                        }
                    }
                }

                PieceType.KNIGHT -> {
                    val offsets = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
                    for ((dr, dc) in offsets) {
                        val nr = r + dr
                        val nc = c + dc
                        if (nr in 0..7 && nc in 0..7) {
                            val nsq = nr * 8 + nc
                            val target = pos.board[nsq]
                            if (target == null || target.color != color) {
                                moves.add(ChessMove(sq, nsq))
                            }
                        }
                    }
                }

                PieceType.BISHOP -> addSlidingMoves(pos, sq, color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), moves)
                PieceType.ROOK -> addSlidingMoves(pos, sq, color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), moves)
                PieceType.QUEEN -> addSlidingMoves(
                    pos, sq, color,
                    listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
                    moves
                )

                PieceType.KING -> {
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            if (dr == 0 && dc == 0) continue
                            val nr = r + dr
                            val nc = c + dc
                            if (nr in 0..7 && nc in 0..7) {
                                val nsq = nr * 8 + nc
                                val target = pos.board[nsq]
                                if (target == null || target.color != color) {
                                    moves.add(ChessMove(sq, nsq))
                                }
                            }
                        }
                    }
                    // Castling
                    val opp = color.opposite()
                    if (!isSquareAttacked(pos, sq, opp)) {
                        val row = if (color == PieceColor.WHITE) 7 else 0
                        if (sq == row * 8 + 4) {
                            val canKS = if (color == PieceColor.WHITE) pos.whiteKingSide else pos.blackKingSide
                            if (canKS &&
                                pos.board[row * 8 + 5] == null &&
                                pos.board[row * 8 + 6] == null &&
                                pos.board[row * 8 + 7]?.type == PieceType.ROOK &&
                                pos.board[row * 8 + 7]?.color == color &&
                                !isSquareAttacked(pos, row * 8 + 5, opp) &&
                                !isSquareAttacked(pos, row * 8 + 6, opp)
                            ) {
                                moves.add(ChessMove(sq, row * 8 + 6, isCastleKingSide = true))
                            }
                            val canQS = if (color == PieceColor.WHITE) pos.whiteQueenSide else pos.blackQueenSide
                            if (canQS &&
                                pos.board[row * 8 + 3] == null &&
                                pos.board[row * 8 + 2] == null &&
                                pos.board[row * 8 + 1] == null &&
                                pos.board[row * 8 + 0]?.type == PieceType.ROOK &&
                                pos.board[row * 8 + 0]?.color == color &&
                                !isSquareAttacked(pos, row * 8 + 3, opp) &&
                                !isSquareAttacked(pos, row * 8 + 2, opp)
                            ) {
                                moves.add(ChessMove(sq, row * 8 + 2, isCastleQueenSide = true))
                            }
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun addSlidingMoves(
        pos: ChessPosition,
        sq: Int,
        color: PieceColor,
        dirs: List<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        val r = sq / 8
        val c = sq % 8
        for ((dr, dc) in dirs) {
            var nr = r + dr
            var nc = c + dc
            while (nr in 0..7 && nc in 0..7) {
                val nsq = nr * 8 + nc
                val target = pos.board[nsq]
                if (target == null) {
                    out.add(ChessMove(sq, nsq))
                } else {
                    if (target.color != color) out.add(ChessMove(sq, nsq))
                    break
                }
                nr += dr
                nc += dc
            }
        }
    }

    fun isSquareAttacked(pos: ChessPosition, sq: Int, byColor: PieceColor): Boolean {
        val r = sq / 8
        val c = sq % 8

        // Pawn attacks
        val pawnRow = if (byColor == PieceColor.WHITE) r + 1 else r - 1
        if (pawnRow in 0..7) {
            for (dc in listOf(-1, 1)) {
                val pc = c + dc
                if (pc in 0..7) {
                    val p = pos.board[pawnRow * 8 + pc]
                    if (p?.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        val kOffsets = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
        for ((dr, dc) in kOffsets) {
            val nr = r + dr
            val nc = c + dc
            if (nr in 0..7 && nc in 0..7) {
                val p = pos.board[nr * 8 + nc]
                if (p?.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = r + dr
                val nc = c + dc
                if (nr in 0..7 && nc in 0..7) {
                    val p = pos.board[nr * 8 + nc]
                    if (p?.color == byColor && p.type == PieceType.KING) return true
                }
            }
        }

        // Orthogonal rays (Rook / Queen)
        for ((dr, dc) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
            var nr = r + dr
            var nc = c + dc
            while (nr in 0..7 && nc in 0..7) {
                val p = pos.board[nr * 8 + nc]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                nr += dr
                nc += dc
            }
        }

        // Diagonal rays (Bishop / Queen)
        for ((dr, dc) in listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)) {
            var nr = r + dr
            var nc = c + dc
            while (nr in 0..7 && nc in 0..7) {
                val p = pos.board[nr * 8 + nc]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                nr += dr
                nc += dc
            }
        }

        return false
    }

    private fun isInsufficientMaterial(pos: ChessPosition): Boolean {
        val nonKings = mutableListOf<Pair<Int, ChessPiece>>()
        for (sq in 0..63) {
            val p = pos.board[sq] ?: continue
            if (p.type != PieceType.KING) nonKings.add(sq to p)
        }
        if (nonKings.isEmpty()) return true
        if (nonKings.size == 1) {
            val t = nonKings[0].second.type
            if (t == PieceType.BISHOP || t == PieceType.KNIGHT) return true
        }
        if (nonKings.size == 2 &&
            nonKings[0].second.type == PieceType.BISHOP &&
            nonKings[1].second.type == PieceType.BISHOP &&
            nonKings[0].second.color != nonKings[1].second.color
        ) {
            val sq1 = nonKings[0].first
            val sq2 = nonKings[1].first
            val color1 = ((sq1 / 8) + (sq1 % 8)) % 2
            val color2 = ((sq2 / 8) + (sq2 % 8)) % 2
            if (color1 == color2) return true
        }
        return false
    }

    // --- Bot Minimax with Alpha-Beta Pruning ---

    private val pawnTable = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5, 5, 10, 25, 25, 10, 5, 5,
        0, 0, 0, 20, 20, 0, 0, 0,
        5, -5, -10, 0, 0, -10, -5, 5,
        5, 10, 10, -20, -20, 10, 10, 5,
        0, 0, 0, 0, 0, 0, 0, 0
    )

    private val knightTable = intArrayOf(
        -50, -40, -30, -30, -30, -30, -40, -50,
        -40, -20, 0, 0, 0, 0, -20, -40,
        -30, 0, 10, 15, 15, 10, 0, -30,
        -30, 5, 15, 20, 20, 15, 5, -30,
        -30, 0, 15, 20, 20, 15, 0, -30,
        -30, 5, 10, 15, 15, 10, 5, -30,
        -40, -20, 0, 5, 5, 0, -20, -40,
        -50, -40, -30, -30, -30, -30, -40, -50
    )

    fun chooseBestMove(pos: ChessPosition, depth: Int): ChessMove? {
        val moves = orderedMoves(pos)
        if (moves.isEmpty()) return null

        val maximizing = pos.turn == PieceColor.WHITE
        var bestMove = moves.first()
        var bestScore = if (maximizing) Int.MIN_VALUE else Int.MAX_VALUE
        var alpha = Int.MIN_VALUE / 2
        var beta = Int.MAX_VALUE / 2

        for (move in moves) {
            val next = applyMove(pos, move)
            val score = alphabeta(next, depth - 1, alpha, beta, !maximizing)
            if (maximizing) {
                if (score > bestScore) {
                    bestScore = score
                    bestMove = move
                }
                if (score > alpha) alpha = score
            } else {
                if (score < bestScore) {
                    bestScore = score
                    bestMove = move
                }
                if (score < beta) beta = score
            }
        }
        return bestMove
    }

    private fun orderedMoves(pos: ChessPosition): List<ChessMove> {
        val moves = legalMoves(pos)
        return moves.sortedByDescending { move ->
            val cap = pos.board[move.to]?.type?.value ?: 0
            val promo = move.promotion?.value ?: 0
            cap + promo
        }
    }

    private fun alphabeta(
        pos: ChessPosition,
        depth: Int,
        alphaInit: Int,
        betaInit: Int,
        maximizing: Boolean
    ): Int {
        if (depth <= 0) {
            if (!isKingInCheck(pos, pos.turn)) return evaluate(pos)
        }
        val moves = orderedMoves(pos)
        if (moves.isEmpty()) {
            return if (isKingInCheck(pos, pos.turn)) {
                if (pos.turn == PieceColor.WHITE) -100000 - depth else 100000 + depth
            } else {
                0
            }
        }
        if (depth <= 0) return evaluate(pos)

        var alpha = alphaInit
        var beta = betaInit

        if (maximizing) {
            var value = Int.MIN_VALUE / 2
            for (move in moves) {
                val score = alphabeta(applyMove(pos, move), depth - 1, alpha, beta, false)
                if (score > value) value = score
                if (value > alpha) alpha = value
                if (alpha >= beta) break
            }
            return value
        } else {
            var value = Int.MAX_VALUE / 2
            for (move in moves) {
                val score = alphabeta(applyMove(pos, move), depth - 1, alpha, beta, true)
                if (score < value) value = score
                if (value < beta) beta = value
                if (beta <= alpha) break
            }
            return value
        }
    }

    private fun evaluate(pos: ChessPosition): Int {
        var score = 0
        for (sq in 0..63) {
            val piece = pos.board[sq] ?: continue
            val r = sq / 8
            val c = sq % 8
            val pstSq = if (piece.color == PieceColor.WHITE) sq else (7 - r) * 8 + c
            val positional = when (piece.type) {
                PieceType.PAWN -> pawnTable[pstSq]
                PieceType.KNIGHT -> knightTable[pstSq]
                PieceType.BISHOP -> if (r in 2..5 && c in 2..5) 15 else 0
                PieceType.ROOK -> if (r == 1 || r == 6) 10 else 0
                else -> 0
            }
            val total = piece.type.value + positional
            score += if (piece.color == PieceColor.WHITE) total else -total
        }
        return score
    }
}
