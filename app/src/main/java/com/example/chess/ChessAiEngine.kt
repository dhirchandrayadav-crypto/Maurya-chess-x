package com.example.chess

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.random.Random

/**
 * High-performance offline chess AI engine using iterative deepening alpha-beta negamax,
 * quiescence search, transposition table, killer move ordering, piece-square tables,
 * and a curated opening book for instant strong responses.
 */
object ChessAiEngine {

    private const val INF = 1_000_000
    private const val MATE_SCORE = 90_000

    private const val TT_EXACT = 0
    private const val TT_LOWER = 1
    private const val TT_UPPER = 2

    private class TTEntry(
        val key: Long,
        val depth: Int,
        val score: Int,
        val flag: Int,
        val bestMoveUci: String?
    )

    // Piece-Square Tables from White's perspective (index 0 = a1, 56 = a8)
    private val PAWN_PST = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0,
        5, 10, 10, -20, -20, 10, 10, 5,
        5, -5, -10, 0, 0, -10, -5, 5,
        0, 0, 0, 22, 22, 0, 0, 0,
        5, 5, 10, 28, 28, 10, 5, 5,
        12, 12, 22, 32, 32, 22, 12, 12,
        50, 50, 50, 50, 50, 50, 50, 50,
        0, 0, 0, 0, 0, 0, 0, 0
    )

    private val KNIGHT_PST = intArrayOf(
        -50, -40, -30, -30, -30, -30, -40, -50,
        -40, -20, 0, 5, 5, 0, -20, -40,
        -30, 5, 12, 16, 16, 12, 5, -30,
        -30, 2, 16, 22, 22, 16, 2, -30,
        -30, 5, 16, 22, 22, 16, 5, -30,
        -30, 2, 12, 16, 16, 12, 2, -30,
        -40, -20, 0, 0, 0, 0, -20, -40,
        -50, -40, -30, -30, -30, -30, -40, -50
    )

    private val BISHOP_PST = intArrayOf(
        -20, -10, -10, -10, -10, -10, -10, -20,
        -10, 5, 0, 0, 0, 0, 5, -10,
        -10, 10, 10, 10, 10, 10, 10, -10,
        -10, 0, 12, 12, 12, 12, 0, -10,
        -10, 5, 8, 12, 12, 8, 5, -10,
        -10, 0, 6, 10, 10, 6, 0, -10,
        -10, 0, 0, 0, 0, 0, 0, -10,
        -20, -10, -10, -10, -10, -10, -10, -20
    )

    private val ROOK_PST = intArrayOf(
        0, 0, 2, 6, 6, 2, 0, 0,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        -5, 0, 0, 0, 0, 0, 0, -5,
        5, 12, 12, 12, 12, 12, 12, 5,
        0, 0, 0, 0, 0, 0, 0, 0
    )

    private val QUEEN_PST = intArrayOf(
        -20, -10, -10, -5, -5, -10, -10, -20,
        -10, 0, 5, 0, 0, 0, 0, -10,
        -10, 5, 5, 5, 5, 5, 0, -10,
        -5, 0, 5, 5, 5, 5, 0, -5,
        0, 0, 5, 5, 5, 5, 0, -5,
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

    // Compact classical opening book keyed by move sequence (UCI joined by space)
    private val OPENING_BOOK: Map<String, List<String>> = mapOf(
        "" to listOf("e2e4", "d2d4", "c2c4", "g1f3"),
        "e2e4" to listOf("e7e5", "c7c5", "e7e6", "c7c6"),
        "d2d4" to listOf("d7d5", "g8f6", "e7e6"),
        "c2c4" to listOf("e7e5", "g8f6", "c7c5"),
        "g1f3" to listOf("d7d5", "g8f6", "c7c5"),
        "e2e4 e7e5" to listOf("g1f3", "b1c3", "f1c4"),
        "e2e4 e7e5 g1f3" to listOf("b8c6", "g8f6"),
        "e2e4 e7e5 g1f3 b8c6" to listOf("f1b5", "f1c4", "d2d4"),
        "e2e4 c7c5" to listOf("g1f3", "b1c3"),
        "e2e4 c7c5 g1f3" to listOf("d7d6", "b8c6", "e7e6"),
        "d2d4 d7d5" to listOf("c2c4", "g1f3", "c1f4"),
        "d2d4 g8f6" to listOf("c2c4", "g1f3", "c1f4"),
        "d2d4 d7d5 c2c4" to listOf("e7e6", "c7c6", "d5c4")
    )

    private class SearchContext(
        val deadlineMs: Long,
        val tt: HashMap<Long, TTEntry> = HashMap(16384),
        val killers: Array<Array<String?>> = Array(16) { arrayOfNulls(2) },
        var nodes: Long = 0,
        var aborted: Boolean = false
    )

    suspend fun chooseBestMove(
        position: ChessPosition,
        difficulty: Difficulty,
        historyUci: List<String> = emptyList()
    ): ChessMove? = withContext(Dispatchers.Default) {
        findBestMoveSync(position, difficulty, historyUci)
    }

    suspend fun findHintMove(
        position: ChessPosition,
        historyUci: List<String> = emptyList()
    ): ChessMove? = withContext(Dispatchers.Default) {
        findBestMoveSync(position, Difficulty.HARD, historyUci, forceBest = true)
    }

    fun findBestMoveSync(
        position: ChessPosition,
        difficulty: Difficulty,
        historyUci: List<String> = emptyList(),
        forceBest: Boolean = false
    ): ChessMove? {
        val legalMoves = ChessEngine.generateLegalMoves(position)
        if (legalMoves.isEmpty()) return null
        if (legalMoves.size == 1) return legalMoves.first()

        // Use opening book on Medium+ for authentic opening play
        if (difficulty.levelIndex >= Difficulty.MEDIUM.levelIndex && historyUci.size <= 4) {
            val bookKey = historyUci.joinToString(" ")
            val bookOptions = OPENING_BOOK[bookKey]
            if (!bookOptions.isNullOrEmpty()) {
                val matching = bookOptions.mapNotNull { uci ->
                    legalMoves.firstOrNull { it.uci() == uci }
                }
                if (matching.isNotEmpty()) {
                    return matching[Random.nextInt(matching.size)]
                }
            }
        }

        val ctx = SearchContext(deadlineMs = System.currentTimeMillis() + difficulty.maxThinkMs)
        var bestMove: ChessMove = legalMoves.first()
        val scoredRootMoves = mutableListOf<Pair<ChessMove, Int>>()

        val targetDepth = if (forceBest) 4 else difficulty.searchDepth

        for (depth in 1..targetDepth) {
            val currentResults = mutableListOf<Pair<ChessMove, Int>>()
            val orderedMoves = orderMoves(position, legalMoves, bestMove.uci(), 0, ctx)
            var alpha = -INF
            val beta = INF
            var depthBestMove = orderedMoves.first()
            var depthBestScore = -INF

            for (move in orderedMoves) {
                val next = ChessEngine.applyMoveUnchecked(position, move)
                val score = -negamax(next, depth - 1, -beta, -alpha, 1, ctx)
                if (ctx.aborted) break
                currentResults.add(move to score)
                if (score > depthBestScore) {
                    depthBestScore = score
                    depthBestMove = move
                }
                if (score > alpha) alpha = score
            }

            if (ctx.aborted) break
            bestMove = depthBestMove
            scoredRootMoves.clear()
            scoredRootMoves.addAll(currentResults)

            // Stop early if forced mate found
            if (depthBestScore >= MATE_SCORE - 100) break
        }

        // Apply slight randomness for lower difficulties so Beginner/Easy feel natural
        val noise = if (forceBest) 0 else difficulty.randomnessCentipawns
        if (noise > 0 && scoredRootMoves.isNotEmpty()) {
            val sorted = scoredRootMoves.sortedByDescending { it.second }
            val topScore = sorted.first().second
            val candidates = sorted.filter { it.second >= topScore - noise && it.second > -MATE_SCORE + 500 }
            if (candidates.isNotEmpty()) {
                return candidates[Random.nextInt(candidates.size)].first
            }
        }

        // Final safety check ensuring legality
        return legalMoves.firstOrNull {
            it.from == bestMove.from && it.to == bestMove.to && it.promotion == bestMove.promotion
        } ?: legalMoves.first()
    }

    private fun negamax(
        pos: ChessPosition,
        depth: Int,
        alphaInit: Int,
        beta: Int,
        ply: Int,
        ctx: SearchContext
    ): Int {
        ctx.nodes++
        if ((ctx.nodes and 2047L) == 0L && System.currentTimeMillis() >= ctx.deadlineMs) {
            ctx.aborted = true
            return 0
        }

        val alphaOrig = alphaInit
        var alpha = alphaInit

        val ttEntry = ctx.tt[pos.zobristKey]
        if (ttEntry != null && ttEntry.depth >= depth) {
            when (ttEntry.flag) {
                TT_EXACT -> return ttEntry.score
                TT_LOWER -> if (ttEntry.score > alpha) alpha = ttEntry.score
                TT_UPPER -> if (ttEntry.score < beta) {
                    if (alpha >= ttEntry.score) return ttEntry.score
                }
            }
            if (alpha >= beta) return ttEntry.score
        }

        if (depth <= 0) {
            return quiescence(pos, alpha, beta, 3, ctx)
        }

        val legalMoves = ChessEngine.generateLegalMoves(pos)
        if (legalMoves.isEmpty()) {
            return if (ChessEngine.isInCheck(pos, pos.sideToMove)) {
                -MATE_SCORE + ply
            } else {
                0 // stalemate
            }
        }
        if (pos.halfMoveClock >= 100 || ChessEngine.isInsufficientMaterial(pos)) {
            return 0
        }

        val ordered = orderMoves(pos, legalMoves, ttEntry?.bestMoveUci, ply, ctx)
        var bestScore = -INF
        var bestMoveUci: String? = null

        for (move in ordered) {
            val next = ChessEngine.applyMoveUnchecked(pos, move)
            val score = -negamax(next, depth - 1, -beta, -alpha, ply + 1, ctx)
            if (ctx.aborted) return 0

            if (score > bestScore) {
                bestScore = score
                bestMoveUci = move.uci()
            }
            if (score > alpha) alpha = score
            if (alpha >= beta) {
                if (move.capturedCode == 0 && ply < ctx.killers.size) {
                    ctx.killers[ply][1] = ctx.killers[ply][0]
                    ctx.killers[ply][0] = move.uci()
                }
                break
            }
        }

        val flag = when {
            bestScore <= alphaOrig -> TT_UPPER
            bestScore >= beta -> TT_LOWER
            else -> TT_EXACT
        }
        if (ctx.tt.size < 65000) {
            ctx.tt[pos.zobristKey] = TTEntry(pos.zobristKey, depth, bestScore, flag, bestMoveUci)
        }
        return bestScore
    }

    private fun quiescence(
        pos: ChessPosition,
        alphaInit: Int,
        beta: Int,
        depthLeft: Int,
        ctx: SearchContext
    ): Int {
        ctx.nodes++
        if ((ctx.nodes and 2047L) == 0L && System.currentTimeMillis() >= ctx.deadlineMs) {
            ctx.aborted = true
            return 0
        }

        var alpha = alphaInit
        val standPat = evaluate(pos)
        if (standPat >= beta) return beta
        if (standPat > alpha) alpha = standPat
        if (depthLeft <= 0) return alpha

        val captures = ChessEngine.generateLegalMoves(pos, capturesOnly = true)
            .sortedByDescending { moveOrderingScore(pos, it, null, 0, ctx) }

        for (move in captures) {
            val next = ChessEngine.applyMoveUnchecked(pos, move)
            val score = -quiescence(next, -beta, -alpha, depthLeft - 1, ctx)
            if (ctx.aborted) return 0
            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun orderMoves(
        pos: ChessPosition,
        moves: List<ChessMove>,
        ttBestUci: String?,
        ply: Int,
        ctx: SearchContext
    ): List<ChessMove> {
        return moves.sortedByDescending { moveOrderingScore(pos, it, ttBestUci, ply, ctx) }
    }

    private fun moveOrderingScore(
        pos: ChessPosition,
        move: ChessMove,
        ttBestUci: String?,
        ply: Int,
        ctx: SearchContext
    ): Int {
        val uci = move.uci()
        if (ttBestUci != null && uci == ttBestUci) return 100_000

        var score = 0
        if (move.capturedCode != 0) {
            val victimVal = PieceType.fromCode(move.capturedCode)?.materialScore ?: 100
            val attackerVal = PieceType.fromCode(pos.codeAt(move.from))?.materialScore ?: 100
            score += 10_000 + victimVal * 10 - attackerVal
        }
        if (move.promotion != null) {
            score += 9_000 + move.promotion.materialScore
        }
        if (move.isCastleKingSide || move.isCastleQueenSide) {
            score += 650
        }
        if (ply < ctx.killers.size) {
            if (ctx.killers[ply][0] == uci) score += 800
            else if (ctx.killers[ply][1] == uci) score += 700
        }
        return score
    }

    /**
     * Static evaluation from the side-to-move perspective (in centipawns).
     */
    fun evaluate(pos: ChessPosition): Int {
        val b = pos.board
        var whiteScore = 0
        var blackScore = 0
        var whiteBishops = 0
        var blackBishops = 0
        var nonPawnMaterial = 0

        for (sq in 0..63) {
            val code = b[sq].toInt()
            if (code == 0) continue
            val type = abs(code)
            if (type in 2..5) {
                nonPawnMaterial += when (type) {
                    2, 3 -> 325
                    4 -> 500
                    5 -> 900
                    else -> 0
                }
            }
        }
        val isEndgame = nonPawnMaterial <= 2600

        for (sq in 0..63) {
            val code = b[sq].toInt()
            if (code == 0) continue
            val isWhite = code > 0
            val type = abs(code)
            val pstIndex = if (isWhite) sq else (sq xor 56) // mirror rank vertically for black

            val material = when (type) {
                1 -> 100
                2 -> 320
                3 -> {
                    if (isWhite) whiteBishops++ else blackBishops++
                    330
                }
                4 -> 500
                5 -> 900
                6 -> 0
                else -> 0
            }

            val positional = when (type) {
                1 -> PAWN_PST[pstIndex]
                2 -> KNIGHT_PST[pstIndex]
                3 -> BISHOP_PST[pstIndex]
                4 -> ROOK_PST[pstIndex]
                5 -> QUEEN_PST[pstIndex]
                6 -> if (isEndgame) KING_END_PST[pstIndex] else KING_MID_PST[pstIndex]
                else -> 0
            }

            if (isWhite) {
                whiteScore += material + positional
            } else {
                blackScore += material + positional
            }
        }

        // Bishop pair bonus
        if (whiteBishops >= 2) whiteScore += 42
        if (blackBishops >= 2) blackScore += 42

        val diff = whiteScore - blackScore
        return if (pos.sideToMove == PieceColor.WHITE) diff else -diff
    }
}
