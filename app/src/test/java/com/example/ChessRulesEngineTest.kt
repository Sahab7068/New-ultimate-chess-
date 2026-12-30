package com.example

import com.example.chess.ai.ChessAiEngine
import com.example.chess.data.ChessContentCatalog
import com.example.chess.engine.ChessRulesEngine
import com.example.chess.engine.GameStatus
import com.example.chess.engine.PieceType
import com.example.chess.engine.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessRulesEngineTest {

    @Test
    fun initialPositionHas20LegalMoves() {
        val board = ChessRulesEngine.initialBoard()
        val moves = ChessRulesEngine.generateLegalMoves(board)
        assertEquals(20, moves.size)
        assertEquals(ChessRulesEngine.STARTING_FEN, ChessRulesEngine.toFen(board))
    }

    @Test
    fun foolsMateIsCheckmate() {
        val (_, moves) = ChessRulesEngine.parsePgnMoves("1. f3 e5 2. g4 Qh4#")
        var state = ChessRulesEngine.initialBoard()
        moves.forEach { state = ChessRulesEngine.applyMove(state, it) }
        assertEquals(GameStatus.CHECKMATE_BLACK_WINS, ChessRulesEngine.evaluateStatus(state))
    }

    @Test
    fun scholarsMateIsCheckmate() {
        val (_, moves) = ChessRulesEngine.parsePgnMoves("1. e4 e5 2. Bc4 Nc6 3. Qh5 Nf6 4. Qxf7#")
        var state = ChessRulesEngine.initialBoard()
        moves.forEach { state = ChessRulesEngine.applyMove(state, it) }
        assertEquals(GameStatus.CHECKMATE_WHITE_WINS, ChessRulesEngine.evaluateStatus(state))
    }

    @Test
    fun stalemateDetectedCorrectly() {
        val state = ChessRulesEngine.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(GameStatus.STALEMATE, ChessRulesEngine.evaluateStatus(state))
    }

    @Test
    fun castlingKingAndQueenSideAllowedWhenClear() {
        val state = ChessRulesEngine.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val moves = ChessRulesEngine.generateLegalMovesFrom(state, Square.fromAlgebraic("e1")!!)
        assertTrue(moves.any { it.isCastleKingSide && it.to == Square.fromAlgebraic("g1") })
        assertTrue(moves.any { it.isCastleQueenSide && it.to == Square.fromAlgebraic("c1") })
    }

    @Test
    fun castlingBlockedWhenPassingThroughCheck() {
        val state = ChessRulesEngine.fromFen("4k3/8/8/8/8/8/5r2/R3K2R w KQ - 0 1")
        val moves = ChessRulesEngine.generateLegalMovesFrom(state, Square.fromAlgebraic("e1")!!)
        assertFalse(moves.any { it.isCastleKingSide })
    }

    @Test
    fun enPassantCaptureWorks() {
        val state = ChessRulesEngine.fromFen("7k/8/8/3pP3/8/8/8/4K3 w - d6 0 1")
        val ep = ChessRulesEngine.findMoveByUci(state, "e5d6")
        assertNotNull(ep)
        assertTrue(ep!!.isEnPassant)
        val after = ChessRulesEngine.applyMove(state, ep)
        assertEquals(null, after[Square.fromAlgebraic("d5")!!])
        assertEquals(PieceType.PAWN, after[Square.fromAlgebraic("d6")!!]?.type)
    }

    @Test
    fun pawnPromotionGeneratesAllFourChoices() {
        val state = ChessRulesEngine.fromFen("7k/4P3/8/8/8/8/8/4K3 w - - 0 1")
        val moves = ChessRulesEngine.generateLegalMovesFrom(state, Square.fromAlgebraic("e7")!!)
        val promos = moves.mapNotNull { it.promotion }.toSet()
        assertEquals(setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT), promos)
    }

    @Test
    fun pinnedPieceCannotExposeKing() {
        val state = ChessRulesEngine.fromFen("4r2k/8/8/8/8/8/4R3/4K3 w - - 0 1")
        val rookMoves = ChessRulesEngine.generateLegalMovesFrom(state, Square.fromAlgebraic("e2")!!)
        assertTrue(rookMoves.all { it.to.file == 4 })
    }

    @Test
    fun insufficientMaterialAndSeventyFiveMoveDraw() {
        assertTrue(ChessRulesEngine.isInsufficientMaterial(ChessRulesEngine.fromFen("8/8/8/4k3/8/8/8/4K3 w - - 0 1")))
        assertTrue(ChessRulesEngine.isInsufficientMaterial(ChessRulesEngine.fromFen("8/8/8/4k3/8/2B5/8/4K3 w - - 0 1")))
        val draw75 = ChessRulesEngine.fromFen("8/8/8/4k3/8/8/8/R3K3 w - - 150 90")
        assertEquals(GameStatus.DRAW_SEVENTY_FIVE_MOVE, ChessRulesEngine.evaluateStatus(draw75))
    }

    @Test
    fun allCatalogPuzzlesHaveValidLegalSolutions() {
        for (p in ChessContentCatalog.PUZZLES) {
            val state = ChessRulesEngine.fromFen(p.fen)
            for (uci in p.solutionUcis) {
                val move = ChessRulesEngine.findMoveByUci(state, uci)
                assertNotNull("Puzzle ${p.id} move $uci must be legal in ${p.fen}", move)
            }
        }
    }

    @Test
    fun allCatalogLessonsHaveValidLegalSolutions() {
        for (l in ChessContentCatalog.LESSONS) {
            val state = ChessRulesEngine.fromFen(l.fen)
            for (uci in l.validSolutionUcis) {
                val move = ChessRulesEngine.findMoveByUci(state, uci)
                assertNotNull("Lesson ${l.id} move $uci must be legal in ${l.fen}", move)
            }
        }
    }

    @Test
    fun staticEvalFavorsExtraQueen() {
        val state = ChessRulesEngine.fromFen("4k3/8/8/8/8/8/4Q3/4K3 w - - 0 1")
        assertTrue(ChessAiEngine.evaluateWhiteStatic(state) > 700)
    }

    @Test
    fun threefoldRepetitionDrawDetected() {
        var state = ChessRulesEngine.initialBoard()
        val cycle = listOf("g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1", "f6g8")
        for (uci in cycle) {
            val move = ChessRulesEngine.findMoveByUci(state, uci)
            assertNotNull("Expected legal move $uci", move)
            state = ChessRulesEngine.applyMove(state, move!!)
        }
        assertEquals(GameStatus.DRAW_REPETITION, ChessRulesEngine.evaluateStatus(state))
    }

    @Test
    fun fiftyMoveRuleIsClaimable() {
        val state = ChessRulesEngine.fromFen("8/8/8/4k3/8/8/8/R3K3 w - - 100 60")
        assertTrue(ChessRulesEngine.isFiftyMoveClaimable(state))
        assertEquals(GameStatus.ACTIVE, ChessRulesEngine.evaluateStatus(state, allowClaimFiftyMove = false))
        assertEquals(GameStatus.DRAW_FIFTY_MOVE, ChessRulesEngine.evaluateStatus(state, allowClaimFiftyMove = true))
    }
}
