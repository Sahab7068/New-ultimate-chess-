package com.example.chess.ai

import com.example.chess.engine.AnalyzedMove
import com.example.chess.engine.BoardState
import com.example.chess.engine.ChessMove
import com.example.chess.engine.ChessRulesEngine
import com.example.chess.engine.ColorSide
import com.example.chess.engine.GameAnalysisResult
import com.example.chess.engine.MoveQuality
import com.example.chess.engine.OpeningBook
import com.example.chess.engine.PieceType
import com.example.chess.engine.RecordedMove
import com.example.chess.engine.Square
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object ChessAiEngine {
    private const val INF = 1_000_000
    private const val MATE_SCORE = 900_000

    // Piece-Square Tables (from White's perspective, index 0 = a1, 56 = a8)
    private val PAWN_PST = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        5, 10, 10, -20, -20, 10, 10, 5,
        5, -5, -10, 0, 0, -10, -5, 5,
        0, 0, 0, 22, 22, 0, 0, 0,
        5, 5, 10, 26, 26, 10, 5, 5,
        10, 10, 20, 30, 30, 20, 10, 10,
        50, 50, 50, 50, 50, 50, 50, 50,
        0, 0, 0, 0, 0, 0, 0, 0
    )

    private val KNIGHT_PST = intArrayOf(
        -50, -40, -30, -30, -30, -30, -40, -50,
        -40, -20, 0, 5, 5, 0, -20, -40,
        -30, 5, 12, 16, 16, 12, 5, -30,
        -30, 0, 16, 22, 22, 16, 0, -30,
        -30, 5, 16, 22, 22, 16, 5, -30,
        -30, 0, 12, 16, 16, 12, 0, -30,
        -40, -20, 0, 0, 0, 0, -20, -40,
        -50, -40, -30, -30, -30, -30, -40, -50
    )

    private val BISHOP_PST = intArrayOf(
        -20, -10, -10, -10, -10, -10, -10, -20,
        -10, 5, 0, 0, 0, 0, 5, -10,
        -10, 10, 10, 10, 10, 10, 10, -10,
        -10, 0, 12, 12, 12, 12, 0, -10,
        -10, 5, 8, 12, 12, 8, 5, -10,
        -10, 0, 8, 10, 10, 8, 0, -10,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -20, -10, -10, -10, -10, -10, -10, -20
    )

    private val ROOK_PST = intArrayOf(
        0, 0, 5, 10, 10, 5, 0, 0,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        5, 10, 10, 10, 10, 10, 10, 5,
        0, 0, 0, 0, 0, 0, 0, 0
    )

    private val QUEEN_PST = intArrayOf(
        -20, -10, -10, -5, -5, -10, -10, -20,
        -10, 0, 5, 0, 0, 0, 0, -10,
        -10, 5, 5, 5, 5, 5, 0, -10,
        0, 0, 5, 5, 5, 5, 0, -5,
        -5, 0, 5, 5, 5, 5, 0, -5,
        -10, 0, 5, 5, 5, 5, 0, -10,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -20, -10, -10, -5, -5, -10, -10, -20
    )

    private val KING_MID_PST = intArrayOf(
        20, 30, 10, 0, 0, 10, 30, 20,
        20, 20, 0, 0, 0, 0, 20, 20,
        -10, -20, -20, -20, -20, -20, -20, -10,
        -20, -30, -30, -40, -40, -30, -30, -20,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30,
        -30, -40, -40, -50, -50, -40, -40, -30
    )

    private val KING_END_PST = intArrayOf(
        -50, -30, -30, -30, -30, -30, -30, -50,
        -30, -30, 0, 0, 0, 0, -30, -30,
        -30, -10, 20, 30, 30, 20, -10, -30,
        -30, -10, 30, 40, 40, 30, -10, -30,
        -30, -10, 30, 40, 40, 30, -10, -30,
        -30, -10, 20, 30, 30, 20, -10, -30,
        -30, -20, -10, 0, 0, -10, -20, -30,
        -50, -40, -30, -20, -20, -30, -40, -50
    )

    suspend fun findBestMove(
        state: BoardState,
        difficulty: AiDifficulty,
        playedUcis: List<String> = emptyList()
    ): ChessMove? = withContext(Dispatchers.Default) {
        val legal = ChessRulesEngine.generateLegalMoves(state)
        if (legal.isEmpty()) return@withContext null
        if (legal.size == 1) return@withContext legal.first()

        if (difficulty.useOpeningBook && playedUcis.size < 8) {
            OpeningBook.suggestBookMove(playedUcis, state)?.let { return@withContext it }
        }

        val deadline = System.currentTimeMillis() + difficulty.timeBudgetMs
        val tt = HashMap<String, Int>(4096)
        var bestMove = legal.first()
        val scoredMoves = ArrayList<Pair<ChessMove, Int>>(legal.size)

        // Iterative deepening up to target depth
        for (depth in 1..difficulty.searchDepth) {
            coroutineContext.ensureActive()
            if (depth > 1 && System.currentTimeMillis() > deadline) break
            scoredMoves.clear()
            val ordered = orderMoves(state, legal)
            var alpha = -INF
            val beta = INF
            var currentBest = ordered.first()
            var currentBestScore = -INF

            for (move in ordered) {
                coroutineContext.ensureActive()
                if (depth > 1 && System.currentTimeMillis() > deadline) break
                val next = ChessRulesEngine.applyMoveUnchecked(state, move, updateCounts = true)
                val score = -negamax(
                    state = next,
                    depth = depth - 1,
                    alpha = -beta,
                    beta = -alpha,
                    ply = 1,
                    useQuiescence = difficulty.useQuiescence,
                    deadline = deadline,
                    tt = tt
                )
                scoredMoves.add(move to score)
                if (score > currentBestScore) {
                    currentBestScore = score
                    currentBest = move
                }
                if (score > alpha) alpha = score
            }

            if (scoredMoves.size == ordered.size) {
                bestMove = currentBest
            }
        }

        // Apply calibrated randomness for lower tiers
        if (difficulty.randomnessCentipawns > 0 && scoredMoves.isNotEmpty()) {
            val topScore = scoredMoves.maxOf { it.second }
            val threshold = topScore - difficulty.randomnessCentipawns
            val pool = scoredMoves.filter { it.second >= threshold }
            if (pool.isNotEmpty()) {
                return@withContext pool[Random.nextInt(pool.size)].first
            }
        }

        bestMove
    }

    suspend fun evaluatePositionWhitePerspective(state: BoardState, depth: Int = 2): Int =
        withContext(Dispatchers.Default) {
            val deadline = System.currentTimeMillis() + 600L
            val scoreFromSide = negamax(
                state = state,
                depth = depth,
                alpha = -INF,
                beta = INF,
                ply = 0,
                useQuiescence = true,
                deadline = deadline,
                tt = HashMap(1024)
            )
            if (state.turn == ColorSide.WHITE) scoreFromSide else -scoreFromSide
        }

    suspend fun analyzeGame(
        moves: List<RecordedMove>,
        isHindi: Boolean
    ): GameAnalysisResult = withContext(Dispatchers.Default) {
        val analyzed = mutableListOf<AnalyzedMove>()
        val evalCurve = mutableListOf<Int>()
        val playedUcis = mutableListOf<String>()
        var whiteLossSum = 0
        var whiteMoves = 0
        var blackLossSum = 0
        var blackMoves = 0
        var wMistakes = 0
        var wBlunders = 0
        var bMistakes = 0
        var bBlunders = 0

        if (moves.isNotEmpty()) {
            evalCurve.add(evaluateWhiteStatic(moves.first().stateBefore))
        }

        moves.forEachIndexed { idx, rec ->
            coroutineContext.ensureActive()
            val before = rec.stateBefore
            val isWhite = before.turn == ColorSide.WHITE
            playedUcis.add(rec.move.uci)

            val bestMove = findBestMove(before, AiDifficulty.NORMAL, playedUcis.dropLast(1))
            val evalBeforeWhite = evaluatePositionWhitePerspective(before, depth = 1)
            val afterState = ChessRulesEngine.applyMoveUnchecked(before, rec.move, updateCounts = true)
            val evalAfterWhite = evaluatePositionWhitePerspective(afterState, depth = 1)
            evalCurve.add(evalAfterWhite.coerceIn(-1200, 1200))

            val cpLossRaw = if (isWhite) {
                evalBeforeWhite - evalAfterWhite
            } else {
                evalAfterWhite - evalBeforeWhite
            }
            val cpLoss = max(0, cpLossRaw)
            val quality = when {
                bestMove?.uci == rec.move.uci || cpLoss <= 20 -> MoveQuality.BEST
                cpLoss <= 60 -> MoveQuality.GOOD
                cpLoss <= 130 -> MoveQuality.INACCURACY
                cpLoss <= 260 -> MoveQuality.MISTAKE
                else -> MoveQuality.BLUNDER
            }

            if (isWhite) {
                whiteLossSum += min(cpLoss, 500)
                whiteMoves++
                if (quality == MoveQuality.MISTAKE) wMistakes++
                if (quality == MoveQuality.BLUNDER) wBlunders++
            } else {
                blackLossSum += min(cpLoss, 500)
                blackMoves++
                if (quality == MoveQuality.MISTAKE) bMistakes++
                if (quality == MoveQuality.BLUNDER) bBlunders++
            }

            analyzed.add(
                AnalyzedMove(
                    plyIndex = idx,
                    san = rec.san,
                    playedUci = rec.move.uci,
                    bestUci = bestMove?.uci ?: rec.move.uci,
                    evalBefore = evalBeforeWhite,
                    evalAfter = evalAfterWhite,
                    quality = quality,
                    centipawnLoss = cpLoss
                )
            )
        }

        val wAcc = if (whiteMoves == 0) 100 else (100 - (whiteLossSum / whiteMoves) / 4).coerceIn(15, 100)
        val bAcc = if (blackMoves == 0) 100 else (100 - (blackLossSum / blackMoves) / 4).coerceIn(15, 100)
        GameAnalysisResult(
            moves = analyzed,
            evalCurve = evalCurve,
            whiteAccuracy = wAcc,
            blackAccuracy = bAcc,
            openingName = OpeningBook.identifyOpening(playedUcis, isHindi),
            whiteMistakes = wMistakes,
            whiteBlunders = wBlunders,
            blackMistakes = bMistakes,
            blackBlunders = bBlunders
        )
    }

    private fun negamax(
        state: BoardState,
        depth: Int,
        alpha: Int,
        beta: Int,
        ply: Int,
        useQuiescence: Boolean,
        deadline: Long,
        tt: MutableMap<String, Int>
    ): Int {
        val status = ChessRulesEngine.evaluateStatus(state)
        if (status.isGameOver) {
            return when {
                status.isDraw -> 0
                else -> -(MATE_SCORE - ply)
            }
        }

        if (depth <= 0 || System.currentTimeMillis() > deadline) {
            return if (useQuiescence && depth <= 0) {
                quiescence(state, alpha, beta, 3)
            } else {
                val whiteEval = evaluateWhiteStatic(state)
                if (state.turn == ColorSide.WHITE) whiteEval else -whiteEval
            }
        }

        val key = "${state.piecePositionKey()}:$depth"
        if (ply > 0) {
            tt[key]?.let { return it }
        }

        val moves = orderMoves(state, ChessRulesEngine.generateLegalMoves(state))
        var localAlpha = alpha
        var best = -INF

        for (move in moves) {
            val next = ChessRulesEngine.applyMoveUnchecked(state, move, updateCounts = true)
            val score = -negamax(next, depth - 1, -beta, -localAlpha, ply + 1, useQuiescence, deadline, tt)
            if (score > best) best = score
            if (score > localAlpha) localAlpha = score
            if (localAlpha >= beta) break
        }

        tt[key] = best
        return best
    }

    private fun quiescence(state: BoardState, alpha: Int, beta: Int, maxDepth: Int): Int {
        val standPatWhite = evaluateWhiteStatic(state)
        val standPat = if (state.turn == ColorSide.WHITE) standPatWhite else -standPatWhite
        if (standPat >= beta) return beta
        var localAlpha = max(alpha, standPat)
        if (maxDepth <= 0) return localAlpha

        val captures = ChessRulesEngine.generateLegalMoves(state)
            .filter { it.capturedPiece != null || it.promotion != null }
        val ordered = orderMoves(state, captures)

        for (move in ordered) {
            val next = ChessRulesEngine.applyMoveUnchecked(state, move, updateCounts = false)
            val score = -quiescence(next, -beta, -localAlpha, maxDepth - 1)
            if (score >= beta) return beta
            if (score > localAlpha) localAlpha = score
        }
        return localAlpha
    }

    private fun orderMoves(state: BoardState, moves: List<ChessMove>): List<ChessMove> =
        moves.sortedByDescending { move ->
            var score = 0
            val attacker = state[move.from]?.type
            val victim = move.capturedPiece?.type ?: state[move.to]?.type
            if (victim != null && attacker != null) {
                score += 10_000 + victim.value * 10 - attacker.value
            }
            if (move.promotion != null) score += 8_000 + move.promotion.value
            if (move.isCastleKingSide || move.isCastleQueenSide) score += 600
            // Center control bonus
            val df = abs(move.to.file - 3.5)
            val dr = abs(move.to.rank - 3.5)
            score += ((5 - df - dr) * 20).toInt()
            score
        }

    fun evaluateWhiteStatic(state: BoardState): Int {
        var score = 0
        var whiteBishops = 0
        var blackBishops = 0
        var materialTotal = 0

        for (i in 0..63) {
            val p = state.squares[i] ?: continue
            if (p.type != PieceType.KING && p.type != PieceType.PAWN) {
                materialTotal += p.type.value
            }
        }
        val isEndgame = materialTotal < 2600

        for (i in 0..63) {
            val p = state.squares[i] ?: continue
            val sq = Square.fromIndex(i)
            val pstIndex = if (p.color == ColorSide.WHITE) i else (7 - sq.rank) * 8 + sq.file
            val pstVal = when (p.type) {
                PieceType.PAWN -> PAWN_PST[pstIndex]
                PieceType.KNIGHT -> KNIGHT_PST[pstIndex]
                PieceType.BISHOP -> BISHOP_PST[pstIndex]
                PieceType.ROOK -> ROOK_PST[pstIndex]
                PieceType.QUEEN -> QUEEN_PST[pstIndex]
                PieceType.KING -> if (isEndgame) KING_END_PST[pstIndex] else KING_MID_PST[pstIndex]
            }
            val pieceScore = p.type.value + pstVal
            if (p.color == ColorSide.WHITE) {
                score += pieceScore
                if (p.type == PieceType.BISHOP) whiteBishops++
            } else {
                score -= pieceScore
                if (p.type == PieceType.BISHOP) blackBishops++
            }
        }

        // Bishop pair bonus
        if (whiteBishops >= 2) score += 35
        if (blackBishops >= 2) score -= 35

        // Small mobility reward for current side to move
        val mobilityBonus = (ChessRulesEngine.generateLegalMoves(state).size - 20).coerceIn(-15, 25)
        score += if (state.turn == ColorSide.WHITE) mobilityBonus else -mobilityBonus

        return score
    }
}
