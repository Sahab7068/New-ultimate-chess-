package com.example.chess.engine

enum class ColorSide {
    WHITE, BLACK;

    fun opposite(): ColorSide = if (this == WHITE) BLACK else WHITE
    val fenChar: Char get() = if (this == WHITE) 'w' else 'b'
}

enum class PieceType(val fenUpper: Char, val sanChar: String, val value: Int) {
    PAWN('P', "", 100),
    KNIGHT('N', "N", 320),
    BISHOP('B', "B", 330),
    ROOK('R', "R", 500),
    QUEEN('Q', "Q", 900),
    KING('K', "K", 20000);

    companion object {
        fun fromFen(c: Char): PieceType? = when (c.uppercaseChar()) {
            'P' -> PAWN
            'N' -> KNIGHT
            'B' -> BISHOP
            'R' -> ROOK
            'Q' -> QUEEN
            'K' -> KING
            else -> null
        }
    }
}

data class ChessPiece(
    val type: PieceType,
    val color: ColorSide
) {
    val fenChar: Char get() = if (color == ColorSide.WHITE) type.fenUpper else type.fenUpper.lowercaseChar()
}

data class Square(val file: Int, val rank: Int) {
    init {
        require(file in 0..7 && rank in 0..7) { "Invalid square ($file, $rank)" }
    }

    val index: Int get() = rank * 8 + file
    val algebraic: String get() = "${('a' + file)}${rank + 1}"
    val isLight: Boolean get() = (file + rank) % 2 == 1

    companion object {
        fun fromAlgebraic(s: String): Square? {
            if (s.length != 2) return null
            val f = s[0].lowercaseChar() - 'a'
            val r = s[1] - '1'
            return if (f in 0..7 && r in 0..7) Square(f, r) else null
        }

        fun fromIndex(idx: Int): Square = Square(idx % 8, idx / 8)
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val isEnPassant: Boolean = false,
    val capturedPiece: ChessPiece? = null
) {
    val uci: String get() = from.algebraic + to.algebraic + (promotion?.fenUpper?.lowercaseChar()?.toString() ?: "")
}

enum class GameStatus {
    ACTIVE,
    CHECK,
    CHECKMATE_WHITE_WINS,
    CHECKMATE_BLACK_WINS,
    STALEMATE,
    DRAW_REPETITION,
    DRAW_FIFTY_MOVE,
    DRAW_SEVENTY_FIVE_MOVE,
    DRAW_INSUFFICIENT_MATERIAL,
    DRAW_AGREED,
    RESIGNED_WHITE,
    RESIGNED_BLACK,
    TIMEOUT_WHITE,
    TIMEOUT_BLACK;

    val isGameOver: Boolean get() = this != ACTIVE && this != CHECK
    val isDraw: Boolean
        get() = this == STALEMATE ||
            this == DRAW_REPETITION ||
            this == DRAW_FIFTY_MOVE ||
            this == DRAW_SEVENTY_FIVE_MOVE ||
            this == DRAW_INSUFFICIENT_MATERIAL ||
            this == DRAW_AGREED
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toFen(): String {
        val sb = StringBuilder()
        if (whiteKingSide) sb.append('K')
        if (whiteQueenSide) sb.append('Q')
        if (blackKingSide) sb.append('k')
        if (blackQueenSide) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        fun fromFen(s: String): CastlingRights = CastlingRights(
            whiteKingSide = 'K' in s,
            whiteQueenSide = 'Q' in s,
            blackKingSide = 'k' in s,
            blackQueenSide = 'q' in s
        )
    }
}

data class BoardState(
    val squares: List<ChessPiece?>,
    val turn: ColorSide = ColorSide.WHITE,
    val castling: CastlingRights = CastlingRights(),
    val enPassantSquare: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1,
    val positionCounts: Map<String, Int> = emptyMap()
) {
    operator fun get(square: Square): ChessPiece? = squares[square.index]
    fun get(file: Int, rank: Int): ChessPiece? =
        if (file in 0..7 && rank in 0..7) squares[rank * 8 + file] else null

    fun findKing(color: ColorSide): Square? {
        for (i in 0..63) {
            val p = squares[i]
            if (p != null && p.type == PieceType.KING && p.color == color) {
                return Square.fromIndex(i)
            }
        }
        return null
    }

    fun piecePositionKey(): String {
        val sb = StringBuilder(80)
        for (r in 7 downTo 0) {
            var empty = 0
            for (f in 0..7) {
                val p = get(f, r)
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.fenChar)
                }
            }
            if (empty > 0) sb.append(empty)
            if (r > 0) sb.append('/')
        }
        sb.append(' ').append(turn.fenChar)
        sb.append(' ').append(castling.toFen())
        sb.append(' ').append(enPassantSquare?.algebraic ?: "-")
        return sb.toString()
    }
}

data class RecordedMove(
    val move: ChessMove,
    val san: String,
    val fenAfter: String,
    val stateBefore: BoardState,
    val evalCentipawns: Int? = null
)

enum class MoveQuality {
    BEST, GOOD, INACCURACY, MISTAKE, BLUNDER
}

data class AnalyzedMove(
    val plyIndex: Int,
    val san: String,
    val playedUci: String,
    val bestUci: String,
    val evalBefore: Int,
    val evalAfter: Int,
    val quality: MoveQuality,
    val centipawnLoss: Int
)

data class GameAnalysisResult(
    val moves: List<AnalyzedMove>,
    val evalCurve: List<Int>,
    val whiteAccuracy: Int,
    val blackAccuracy: Int,
    val openingName: String,
    val whiteMistakes: Int,
    val whiteBlunders: Int,
    val blackMistakes: Int,
    val blackBlunders: Int
)
