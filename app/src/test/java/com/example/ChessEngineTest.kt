package com.example

import com.example.chess.ChessAiEngine
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.Difficulty
import com.example.chess.GameEndReason
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.SquareUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    @Test
    fun initialPositionHas20LegalMovesAnd400AtDepth2() {
        val pos = ChessEngine.initialPosition()
        val depth1 = ChessEngine.generateLegalMoves(pos)
        assertEquals(20, depth1.size)

        var depth2Count = 0
        for (m in depth1) {
            val next = ChessEngine.applyMoveUnchecked(pos, m)
            depth2Count += ChessEngine.generateLegalMoves(next).size
        }
        assertEquals(400, depth2Count)
    }

    @Test
    fun foolsMateDetectedAsCheckmate() {
        var pos = ChessEngine.initialPosition()
        val history = mutableListOf(pos.zobristKey)
        val moves = listOf("f2f3", "e7e5", "g2g4", "d8h4")
        for (uci in moves) {
            val move = ChessMove(
                from = SquareUtils.fromAlgebraic(uci.substring(0, 2))!!,
                to = SquareUtils.fromAlgebraic(uci.substring(2, 4))!!
            )
            val res = ChessEngine.makeMoveWithSan(pos, move)
            assertNotNull("Expected legal move $uci", res)
            pos = res!!.first
            history.add(pos.zobristKey)
        }
        val outcome = ChessEngine.evaluateOutcome(pos, history)
        assertNotNull(outcome)
        assertTrue(outcome!!.reason is GameEndReason.Checkmate)
        assertEquals(PieceColor.BLACK, outcome.winner)
    }

    @Test
    fun castlingAllowedAndBlockedWhenCrossingCheck() {
        // Clear between king and rooks for white
        val castleFen = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"
        val pos = ChessEngine.parseFen(castleFen)
        val moves = ChessEngine.generateLegalMoves(pos)
        assertTrue(moves.any { it.isCastleKingSide })
        assertTrue(moves.any { it.isCastleQueenSide })

        // Black rook attacks f1, preventing kingside castling
        val blockedFen = "r3kr2/8/8/8/8/8/8/R3K2R w KQq - 0 1"
        val blockedPos = ChessEngine.parseFen(blockedFen)
        val blockedMoves = ChessEngine.generateLegalMoves(blockedPos)
        assertFalse(blockedMoves.any { it.isCastleKingSide })
        assertTrue(blockedMoves.any { it.isCastleQueenSide })
    }

    @Test
    fun enPassantWorksAndRemovesCapturedPawn() {
        val fen = "rnbqkbnr/ppp1pppp/8/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 2"
        val pos = ChessEngine.parseFen(fen)
        val epMove = ChessEngine.generateLegalMoves(pos).firstOrNull { it.isEnPassant }
        assertNotNull("En passant move should be generated", epMove)
        val next = ChessEngine.applyMoveUnchecked(pos, epMove!!)
        // Captured black pawn on d5 must be removed
        assertNull(next.pieceAt(SquareUtils.fromAlgebraic("d5")!!))
        assertEquals(PieceType.PAWN, next.pieceAt(SquareUtils.fromAlgebraic("d6")!!)?.type)
    }

    @Test
    fun pawnPromotionGeneratesAllFourChoices() {
        val fen = "8/P7/8/8/8/8/7k/4K3 w - - 0 1"
        val pos = ChessEngine.parseFen(fen)
        val promos = ChessEngine.generateLegalMoves(pos)
            .filter { it.from == SquareUtils.fromAlgebraic("a7")!! && it.to == SquareUtils.fromAlgebraic("a8")!! }
        assertEquals(4, promos.size)
        assertTrue(promos.mapNotNull { it.promotion }.containsAll(
            listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
        ))
    }

    @Test
    fun stalemateDetectedCorrectly() {
        val fen = "7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"
        val pos = ChessEngine.parseFen(fen)
        val outcome = ChessEngine.evaluateOutcome(pos, listOf(pos.zobristKey))
        assertNotNull(outcome)
        assertEquals(GameEndReason.Stalemate, outcome!!.reason)
        assertNull(outcome.winner)
    }

    @Test
    fun insufficientMaterialAndFiftyMoveAndRepetitionDraws() {
        assertTrue(ChessEngine.isInsufficientMaterial(ChessEngine.parseFen("8/8/4k3/8/8/4K3/8/8 w - - 0 1")))
        assertTrue(ChessEngine.isInsufficientMaterial(ChessEngine.parseFen("8/8/4k3/8/2B5/4K3/8/8 w - - 0 1")))
        assertFalse(ChessEngine.isInsufficientMaterial(ChessEngine.parseFen("8/8/4k3/8/2P5/4K3/8/8 w - - 0 1")))

        val fiftyMovePos = ChessEngine.parseFen("8/8/4k3/8/8/4K3/R7/8 w - - 100 60")
        assertEquals(GameEndReason.FiftyMoveRule, ChessEngine.evaluateOutcome(fiftyMovePos, listOf(fiftyMovePos.zobristKey))?.reason)

        val repPos = ChessEngine.parseFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
        val k = repPos.zobristKey
        assertEquals(GameEndReason.ThreefoldRepetition, ChessEngine.evaluateOutcome(repPos, listOf(k, 1L, k, 2L, k))?.reason)
    }

    @Test
    fun aiReturnsLegalMovesAcrossDifficultiesAndFindsMateInOne() {
        val start = ChessEngine.initialPosition()
        for (diff in Difficulty.entries) {
            val move = ChessAiEngine.findBestMoveSync(start, diff)
            assertNotNull("AI returned null for $diff", move)
            val legal = ChessEngine.generateLegalMoves(start)
            assertTrue("AI returned illegal move for $diff", legal.any { it.from == move!!.from && it.to == move.to })
        }

        // Mate in 1: White Qg7#
        val mateInOne = ChessEngine.parseFen("6k1/5Q2/6K1/8/8/8/8/8 w - - 0 1")
        val best = ChessAiEngine.findBestMoveSync(mateInOne, Difficulty.MEDIUM, forceBest = true)
        assertNotNull(best)
        val after = ChessEngine.applyMoveUnchecked(mateInOne, best!!)
        val outcome = ChessEngine.evaluateOutcome(after, listOf(after.zobristKey))
        assertTrue("Expected mate-in-1 checkmate", outcome?.reason is GameEndReason.Checkmate)
    }
}
