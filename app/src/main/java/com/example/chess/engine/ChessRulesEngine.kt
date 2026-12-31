package com.example.chess.engine

import kotlin.math.abs

object ChessRulesEngine {
    const val STARTING_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    private val KNIGHT_OFFSETS = arrayOf(
        -2 to -1, -2 to 1, -1 to -2, -1 to 2,
        1 to -2, 1 to 2, 2 to -1, 2 to 1
    )
    private val BISHOP_DIRS = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
    private val ROOK_DIRS = arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    private val QUEEN_DIRS = BISHOP_DIRS + ROOK_DIRS

    fun initialBoard(): BoardState = fromFen(STARTING_FEN)

    fun fromFen(fen: String): BoardState {
        val parts = fen.trim().split(Regex("\\s+"))
        require(parts.size >= 4) { "Invalid FEN: $fen" }
        val squares = MutableList<ChessPiece?>(64) { null }
        val ranks = parts[0].split('/')
        require(ranks.size == 8) { "Invalid FEN ranks: $fen" }

        for (r in 0..7) {
            val rankStr = ranks[7 - r]
            var file = 0
            for (c in rankStr) {
                if (c.isDigit()) {
                    file += c - '0'
                } else {
                    val type = PieceType.fromFen(c) ?: throw IllegalArgumentException("Bad piece $c")
                    val color = if (c.isUpperCase()) ColorSide.WHITE else ColorSide.BLACK
                    if (file in 0..7) {
                        squares[r * 8 + file] = ChessPiece(type, color)
                    }
                    file++
                }
            }
        }

        val turn = if (parts[1] == "b") ColorSide.BLACK else ColorSide.WHITE
        val castling = CastlingRights.fromFen(parts[2])
        val ep = if (parts[3] == "-") null else Square.fromAlgebraic(parts[3])
        val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1
        val base = BoardState(squares, turn, castling, ep, halfMove, fullMove)
        val key = base.piecePositionKey()
        return base.copy(positionCounts = mapOf(key to 1))
    }

    fun toFen(state: BoardState): String =
        "${state.piecePositionKey()} ${state.halfMoveClock} ${state.fullMoveNumber}"

    fun isSquareAttacked(state: BoardState, target: Square, byColor: ColorSide): Boolean {
        val tf = target.file
        val tr = target.rank

        // Pawn attacks
        val pawnSourceRank = if (byColor == ColorSide.WHITE) tr - 1 else tr + 1
        if (pawnSourceRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = tf + df
                val p = state.get(pf, pawnSourceRank)
                if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
            }
        }

        // Knight attacks
        for ((df, dr) in KNIGHT_OFFSETS) {
            val p = state.get(tf + df, tr + dr)
            if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
        }

        // King attacks
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val p = state.get(tf + df, tr + dr)
                if (p != null && p.color == byColor && p.type == PieceType.KING) return true
            }
        }

        // Bishop / Queen diagonals
        for ((df, dr) in BISHOP_DIRS) {
            var f = tf + df
            var r = tr + dr
            while (f in 0..7 && r in 0..7) {
                val p = state.get(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                f += df
                r += dr
            }
        }

        // Rook / Queen orthogonals
        for ((df, dr) in ROOK_DIRS) {
            var f = tf + df
            var r = tr + dr
            while (f in 0..7 && r in 0..7) {
                val p = state.get(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                f += df
                r += dr
            }
        }

        return false
    }

    fun isInCheck(state: BoardState, color: ColorSide): Boolean {
        val kingSq = state.findKing(color) ?: return false
        return isSquareAttacked(state, kingSq, color.opposite())
    }

    fun generateLegalMoves(state: BoardState): List<ChessMove> {
        val pseudo = generatePseudoLegalMoves(state)
        return pseudo.filter { move ->
            val next = applyMoveUnchecked(state, move, updateCounts = false)
            !isInCheck(next, state.turn)
        }
    }

    fun generateLegalMovesFrom(state: BoardState, square: Square): List<ChessMove> {
        val p = state[square] ?: return emptyList()
        if (p.color != state.turn) return emptyList()
        return generateLegalMoves(state).filter { it.from == square }
    }

    private fun generatePseudoLegalMoves(state: BoardState): List<ChessMove> {
        val moves = ArrayList<ChessMove>(40)
        val color = state.turn
        val opp = color.opposite()

        for (idx in 0..63) {
            val piece = state.squares[idx] ?: continue
            if (piece.color != color) continue
            val from = Square.fromIndex(idx)
            when (piece.type) {
                PieceType.PAWN -> addPawnMoves(state, from, color, opp, moves)
                PieceType.KNIGHT -> addKnightMoves(state, from, color, moves)
                PieceType.BISHOP -> addSlidingMoves(state, from, color, BISHOP_DIRS, moves)
                PieceType.ROOK -> addSlidingMoves(state, from, color, ROOK_DIRS, moves)
                PieceType.QUEEN -> addSlidingMoves(state, from, color, QUEEN_DIRS, moves)
                PieceType.KING -> addKingMoves(state, from, color, opp, moves)
            }
        }
        return moves
    }

    private fun addPawnMoves(
        state: BoardState,
        from: Square,
        color: ColorSide,
        opp: ColorSide,
        out: MutableList<ChessMove>
    ) {
        val dir = if (color == ColorSide.WHITE) 1 else -1
        val startRank = if (color == ColorSide.WHITE) 1 else 6
        val promoRank = if (color == ColorSide.WHITE) 7 else 0
        val nextRank = from.rank + dir

        if (nextRank !in 0..7) return

        // Single push
        if (state.get(from.file, nextRank) == null) {
            val to = Square(from.file, nextRank)
            if (nextRank == promoRank) {
                for (pt in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                    out.add(ChessMove(from, to, promotion = pt))
                }
            } else {
                out.add(ChessMove(from, to))
                // Double first push
                if (from.rank == startRank) {
                    val doubleRank = from.rank + 2 * dir
                    if (state.get(from.file, doubleRank) == null) {
                        out.add(ChessMove(from, Square(from.file, doubleRank)))
                    }
                }
            }
        }

        // Captures & en passant
        for (df in intArrayOf(-1, 1)) {
            val cf = from.file + df
            if (cf !in 0..7) continue
            val targetSq = Square(cf, nextRank)
            val targetPiece = state[targetSq]
            if (targetPiece != null && targetPiece.color == opp) {
                if (nextRank == promoRank) {
                    for (pt in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                        out.add(ChessMove(from, targetSq, promotion = pt, capturedPiece = targetPiece))
                    }
                } else {
                    out.add(ChessMove(from, targetSq, capturedPiece = targetPiece))
                }
            } else if (state.enPassantSquare == targetSq) {
                val epPawn = state.get(cf, from.rank)
                if (epPawn != null && epPawn.color == opp && epPawn.type == PieceType.PAWN) {
                    out.add(ChessMove(from, targetSq, isEnPassant = true, capturedPiece = epPawn))
                }
            }
        }
    }

    private fun addKnightMoves(
        state: BoardState,
        from: Square,
        color: ColorSide,
        out: MutableList<ChessMove>
    ) {
        for ((df, dr) in KNIGHT_OFFSETS) {
            val f = from.file + df
            val r = from.rank + dr
            if (f !in 0..7 || r !in 0..7) continue
            val target = Square(f, r)
            val occ = state[target]
            if (occ == null || occ.color != color) {
                out.add(ChessMove(from, target, capturedPiece = occ))
            }
        }
    }

    private fun addSlidingMoves(
        state: BoardState,
        from: Square,
        color: ColorSide,
        dirs: Array<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((df, dr) in dirs) {
            var f = from.file + df
            var r = from.rank + dr
            while (f in 0..7 && r in 0..7) {
                val target = Square(f, r)
                val occ = state[target]
                if (occ == null) {
                    out.add(ChessMove(from, target))
                } else {
                    if (occ.color != color) {
                        out.add(ChessMove(from, target, capturedPiece = occ))
                    }
                    break
                }
                f += df
                r += dr
            }
        }
    }

    private fun addKingMoves(
        state: BoardState,
        from: Square,
        color: ColorSide,
        opp: ColorSide,
        out: MutableList<ChessMove>
    ) {
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val f = from.file + df
                val r = from.rank + dr
                if (f !in 0..7 || r !in 0..7) continue
                val target = Square(f, r)
                val occ = state[target]
                if (occ == null || occ.color != color) {
                    out.add(ChessMove(from, target, capturedPiece = occ))
                }
            }
        }

        // Castling (only if not currently in check and squares empty & unattacked)
        val backRank = if (color == ColorSide.WHITE) 0 else 7
        if (from.file == 4 && from.rank == backRank && !isSquareAttacked(state, from, opp)) {
            val canKS = if (color == ColorSide.WHITE) state.castling.whiteKingSide else state.castling.blackKingSide
            val canQS = if (color == ColorSide.WHITE) state.castling.whiteQueenSide else state.castling.blackQueenSide

            if (canKS) {
                val rook = state.get(7, backRank)
                if (rook?.type == PieceType.ROOK && rook.color == color &&
                    state.get(5, backRank) == null && state.get(6, backRank) == null &&
                    !isSquareAttacked(state, Square(5, backRank), opp) &&
                    !isSquareAttacked(state, Square(6, backRank), opp)
                ) {
                    out.add(ChessMove(from, Square(6, backRank), isCastleKingSide = true))
                }
            }
            if (canQS) {
                val rook = state.get(0, backRank)
                if (rook?.type == PieceType.ROOK && rook.color == color &&
                    state.get(1, backRank) == null && state.get(2, backRank) == null &&
                    state.get(3, backRank) == null &&
                    !isSquareAttacked(state, Square(3, backRank), opp) &&
                    !isSquareAttacked(state, Square(2, backRank), opp)
                ) {
                    out.add(ChessMove(from, Square(2, backRank), isCastleQueenSide = true))
                }
            }
        }
    }

    fun applyMove(state: BoardState, move: ChessMove): BoardState {
        val legal = generateLegalMoves(state).find {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        } ?: throw IllegalArgumentException("Illegal move: ${move.uci} at ${toFen(state)}")
        return applyMoveUnchecked(state, legal, updateCounts = true)
    }

    fun applyMoveUnchecked(state: BoardState, move: ChessMove, updateCounts: Boolean = true): BoardState {
        val next = state.squares.toMutableList()
        val moving = next[move.from.index] ?: return state
        val captured = next[move.to.index]

        next[move.from.index] = null

        if (move.isEnPassant) {
            val capturedRank = if (moving.color == ColorSide.WHITE) move.to.rank - 1 else move.to.rank + 1
            next[capturedRank * 8 + move.to.file] = null
        }

        if (move.isCastleKingSide) {
            val rank = move.from.rank
            next[rank * 8 + 5] = next[rank * 8 + 7]
            next[rank * 8 + 7] = null
        } else if (move.isCastleQueenSide) {
            val rank = move.from.rank
            next[rank * 8 + 3] = next[rank * 8 + 0]
            next[rank * 8 + 0] = null
        }

        next[move.to.index] = if (move.promotion != null) {
            ChessPiece(move.promotion, moving.color)
        } else {
            moving
        }

        // Castling rights update
        var wk = state.castling.whiteKingSide
        var wq = state.castling.whiteQueenSide
        var bk = state.castling.blackKingSide
        var bq = state.castling.blackQueenSide

        if (moving.type == PieceType.KING) {
            if (moving.color == ColorSide.WHITE) {
                wk = false; wq = false
            } else {
                bk = false; bq = false
            }
        }
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) wq = false
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) wk = false
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) bq = false
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) bk = false

        val epSq = if (moving.type == PieceType.PAWN && abs(move.to.rank - move.from.rank) == 2) {
            Square(move.from.file, (move.from.rank + move.to.rank) / 2)
        } else null

        val isCapture = captured != null || move.isEnPassant
        val halfMove = if (moving.type == PieceType.PAWN || isCapture) 0 else state.halfMoveClock + 1
        val fullMove = if (state.turn == ColorSide.BLACK) state.fullMoveNumber + 1 else state.fullMoveNumber

        val temp = BoardState(
            squares = next,
            turn = state.turn.opposite(),
            castling = CastlingRights(wk, wq, bk, bq),
            enPassantSquare = epSq,
            halfMoveClock = halfMove,
            fullMoveNumber = fullMove,
            positionCounts = state.positionCounts
        )
        return if (updateCounts) {
            val key = temp.piecePositionKey()
            val updated = state.positionCounts.toMutableMap()
            updated[key] = (updated[key] ?: 0) + 1
            temp.copy(positionCounts = updated)
        } else temp
    }

    fun evaluateStatus(state: BoardState, allowClaimFiftyMove: Boolean = false): GameStatus {
        val legal = generateLegalMoves(state)
        val inCheck = isInCheck(state, state.turn)

        if (legal.isEmpty()) {
            return if (inCheck) {
                if (state.turn == ColorSide.WHITE) GameStatus.CHECKMATE_BLACK_WINS
                else GameStatus.CHECKMATE_WHITE_WINS
            } else GameStatus.STALEMATE
        }

        if (isInsufficientMaterial(state)) return GameStatus.DRAW_INSUFFICIENT_MATERIAL
        if (state.halfMoveClock >= 150) return GameStatus.DRAW_SEVENTY_FIVE_MOVE
        if (allowClaimFiftyMove && state.halfMoveClock >= 100) return GameStatus.DRAW_FIFTY_MOVE

        val key = state.piecePositionKey()
        if ((state.positionCounts[key] ?: 0) >= 3) return GameStatus.DRAW_REPETITION

        return if (inCheck) GameStatus.CHECK else GameStatus.ACTIVE
    }

    fun isFiftyMoveClaimable(state: BoardState): Boolean = state.halfMoveClock >= 100

    fun isInsufficientMaterial(state: BoardState): Boolean {
        val nonKings = mutableListOf<Pair<Square, ChessPiece>>()
        for (i in 0..63) {
            val p = state.squares[i] ?: continue
            if (p.type != PieceType.KING) nonKings.add(Square.fromIndex(i) to p)
        }
        if (nonKings.isEmpty()) return true
        if (nonKings.size == 1) {
            val t = nonKings[0].second.type
            return t == PieceType.BISHOP || t == PieceType.KNIGHT
        }
        if (nonKings.size == 2) {
            val (sq1, p1) = nonKings[0]
            val (sq2, p2) = nonKings[1]
            if (p1.type == PieceType.BISHOP && p2.type == PieceType.BISHOP && p1.color != p2.color) {
                return sq1.isLight == sq2.isLight
            }
        }
        return false
    }

    fun toSan(stateBefore: BoardState, move: ChessMove): String {
        if (move.isCastleKingSide) return checkSuffix(stateBefore, move, "O-O")
        if (move.isCastleQueenSide) return checkSuffix(stateBefore, move, "O-O-O")

        val piece = stateBefore[move.from] ?: return move.uci
        val legal = generateLegalMoves(stateBefore)
        val isCapture = move.capturedPiece != null || move.isEnPassant || stateBefore[move.to] != null

        val sb = StringBuilder()
        if (piece.type == PieceType.PAWN) {
            if (isCapture) sb.append('a' + move.from.file).append('x')
        } else {
            sb.append(piece.type.sanChar)
            val ambiguous = legal.filter {
                it.to == move.to && it.from != move.from && stateBefore[it.from]?.type == piece.type
            }
            if (ambiguous.isNotEmpty()) {
                val sameFile = ambiguous.any { it.from.file == move.from.file }
                val sameRank = ambiguous.any { it.from.rank == move.from.rank }
                when {
                    !sameFile -> sb.append('a' + move.from.file)
                    !sameRank -> sb.append(move.from.rank + 1)
                    else -> sb.append(move.from.algebraic)
                }
            }
            if (isCapture) sb.append('x')
        }

        sb.append(move.to.algebraic)
        if (move.promotion != null) {
            sb.append('=').append(move.promotion.fenUpper)
        }
        return checkSuffix(stateBefore, move, sb.toString())
    }

    private fun checkSuffix(stateBefore: BoardState, move: ChessMove, base: String): String {
        val after = applyMoveUnchecked(stateBefore, move, updateCounts = false)
        val inCheck = isInCheck(after, after.turn)
        if (!inCheck) return base
        val hasReply = generateLegalMoves(after).isNotEmpty()
        return if (hasReply) "$base+" else "$base#"
    }

    fun toPgn(
        moves: List<RecordedMove>,
        whiteName: String = "White",
        blackName: String = "Black",
        result: String = "*",
        event: String = "Ultimate Funny 3D Chess World Match",
        startFen: String = STARTING_FEN
    ): String {
        val sb = StringBuilder()
        sb.appendLine("[Event \"$event\"]")
        sb.appendLine("[Site \"Ultimate Funny 3D Chess World\"]")
        sb.appendLine("[White \"$whiteName\"]")
        sb.appendLine("[Black \"$blackName\"]")
        sb.appendLine("[Result \"$result\"]")
        if (startFen != STARTING_FEN) {
            sb.appendLine("[FEN \"$startFen\"]")
            sb.appendLine("[SetUp \"1\"]")
        }
        sb.appendLine()
        val body = StringBuilder()
        moves.forEachIndexed { i, rec ->
            if (i % 2 == 0) body.append("${i / 2 + 1}. ")
            body.append(rec.san).append(' ')
        }
        body.append(result)
        sb.append(body.toString().trim())
        return sb.toString()
    }

    fun findMoveByUci(state: BoardState, uci: String): ChessMove? {
        if (uci.length < 4) return null
        val from = Square.fromAlgebraic(uci.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(uci.substring(2, 4)) ?: return null
        val promo = uci.getOrNull(4)?.let { PieceType.fromFen(it) }
        return generateLegalMoves(state).find {
            it.from == from && it.to == to && it.promotion == promo
        }
    }

    fun parsePgnMoves(pgn: String): Pair<String, List<ChessMove>> {
        var fen = STARTING_FEN
        val fenMatch = Regex("""\[FEN\s+"([^"]+)"]""").find(pgn)
        if (fenMatch != null) fen = fenMatch.groupValues[1]

        val stripped = pgn
            .replace(Regex("""\[[^]]*]"""), " ")
            .replace(Regex("""\{[^}]*}"""), " ")
            .replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""\$\d+"""), " ")
            .trim()
        val tokens = stripped.split(Regex("\\s+")).filter { tok ->
            tok.isNotEmpty() &&
                !tok.matches(Regex("""\d+\.+""")) &&
                tok !in setOf("1-0", "0-1", "1/2-1/2", "*")
        }
        var state = fromFen(fen)
        val parsed = mutableListOf<ChessMove>()
        for (raw in tokens) {
            val clean = raw.replace("+", "").replace("#", "").replace("!", "").replace("?", "")
            val legal = generateLegalMoves(state)
            val match = when (clean) {
                "O-O", "0-0" -> legal.find { it.isCastleKingSide }
                "O-O-O", "0-0-0" -> legal.find { it.isCastleQueenSide }
                else -> legal.find {
                    val s = toSan(state, it).replace("+", "").replace("#", "")
                    s == clean
                } ?: findMoveByUci(state, clean.lowercase())
            } ?: break
            parsed.add(match)
            state = applyMoveUnchecked(state, match, updateCounts = true)
        }
        return fen to parsed
    }
}
