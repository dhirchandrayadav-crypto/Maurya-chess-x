package com.example.chess

import kotlin.math.abs
import kotlin.random.Random

/**
 * Immutable chess position supporting full FIDE rules and fast copying for AI search.
 */
class ChessPosition(
    val board: ByteArray,
    val sideToMove: PieceColor,
    val castlingRights: Int,
    val enPassantSquare: Int,
    val halfMoveClock: Int,
    val fullMoveNumber: Int,
    val whiteKingSq: Int,
    val blackKingSq: Int,
    val zobristKey: Long
) {
    fun pieceAt(sq: Int): Piece? = Piece.fromCode(board[sq].toInt())
    fun codeAt(sq: Int): Int = board[sq].toInt()
    fun kingSquare(color: PieceColor): Int = if (color == PieceColor.WHITE) whiteKingSq else blackKingSq

    fun copyBoard(): ByteArray = board.copyOf()

    companion object {
        const val CASTLE_WK = 1
        const val CASTLE_WQ = 2
        const val CASTLE_BK = 4
        const val CASTLE_BQ = 8
        const val INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    }
}

object Zobrist {
    // 12 piece types (0..5 white P..K, 6..11 black P..K) x 64 squares
    private val pieceKeys = Array(12) { LongArray(64) }
    private val castleKeys = LongArray(16)
    private val epFileKeys = LongArray(9) // 0..7 files, 8 = none
    val sideToMoveKey: Long

    init {
        val rng = Random(0x4D415552594158L)
        for (p in 0..11) {
            for (s in 0..63) {
                pieceKeys[p][s] = rng.nextLong()
            }
        }
        for (c in 0..15) castleKeys[c] = rng.nextLong()
        for (f in 0..8) epFileKeys[f] = rng.nextLong()
        sideToMoveKey = rng.nextLong()
    }

    private fun pieceIndex(code: Int): Int {
        return if (code > 0) code - 1 else 6 + (-code - 1)
    }

    fun computeKey(
        board: ByteArray,
        sideToMove: PieceColor,
        castlingRights: Int,
        enPassantSquare: Int
    ): Long {
        var key = 0L
        for (sq in 0..63) {
            val code = board[sq].toInt()
            if (code != 0) {
                key = key xor pieceKeys[pieceIndex(code)][sq]
            }
        }
        if (sideToMove == PieceColor.BLACK) key = key xor sideToMoveKey
        key = key xor castleKeys[castlingRights and 15]
        val epIdx = if (enPassantSquare in 0..63) SquareUtils.file(enPassantSquare) else 8
        key = key xor epFileKeys[epIdx]
        return key
    }
}

object ChessEngine {

    private val KNIGHT_OFFSETS = intArrayOf(
        -17, -15, -10, -6, 6, 10, 15, 17
    )
    private val KING_OFFSETS = intArrayOf(
        -9, -8, -7, -1, 1, 7, 8, 9
    )
    private val BISHOP_DIRS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(-1, 1), intArrayOf(1, -1), intArrayOf(1, 1)
    )
    private val ROOK_DIRS = arrayOf(
        intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1)
    )
    private val PROMOTION_TYPES = arrayOf(
        PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT
    )

    fun initialPosition(): ChessPosition = parseFen(ChessPosition.INITIAL_FEN)

    fun parseFen(fen: String): ChessPosition {
        val parts = fen.trim().split(Regex("\\s+"))
        require(parts.size >= 4) { "Invalid FEN: $fen" }

        val board = ByteArray(64)
        var whiteKingSq = -1
        var blackKingSq = -1

        val ranks = parts[0].split("/")
        require(ranks.size == 8) { "Invalid FEN board ranks: $fen" }

        for (i in 0..7) {
            val rank = 7 - i
            var file = 0
            for (ch in ranks[i]) {
                if (ch.isDigit()) {
                    file += ch - '0'
                } else {
                    val code = when (ch) {
                        'P' -> 1; 'N' -> 2; 'B' -> 3; 'R' -> 4; 'Q' -> 5; 'K' -> 6
                        'p' -> -1; 'n' -> -2; 'b' -> -3; 'r' -> -4; 'q' -> -5; 'k' -> -6
                        else -> throw IllegalArgumentException("Unknown FEN char: $ch")
                    }
                    val sq = SquareUtils.index(file, rank)
                    board[sq] = code.toByte()
                    if (code == 6) whiteKingSq = sq
                    if (code == -6) blackKingSq = sq
                    file++
                }
            }
            require(file == 8) { "Invalid rank width in FEN: ${ranks[i]}" }
        }

        val sideToMove = if (parts[1] == "b") PieceColor.BLACK else PieceColor.WHITE

        var castling = 0
        val castleStr = parts[2]
        if ('K' in castleStr) castling = castling or ChessPosition.CASTLE_WK
        if ('Q' in castleStr) castling = castling or ChessPosition.CASTLE_WQ
        if ('k' in castleStr) castling = castling or ChessPosition.CASTLE_BK
        if ('q' in castleStr) castling = castling or ChessPosition.CASTLE_BQ

        val epSq = if (parts[3] == "-") -1 else (SquareUtils.fromAlgebraic(parts[3]) ?: -1)
        val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1

        val key = Zobrist.computeKey(board, sideToMove, castling, epSq)
        return ChessPosition(
            board = board,
            sideToMove = sideToMove,
            castlingRights = castling,
            enPassantSquare = epSq,
            halfMoveClock = halfMove,
            fullMoveNumber = fullMove,
            whiteKingSq = whiteKingSq,
            blackKingSq = blackKingSq,
            zobristKey = key
        )
    }

    fun toFen(pos: ChessPosition): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val code = pos.board[SquareUtils.index(file, rank)].toInt()
                if (code == 0) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    val ch = when (abs(code)) {
                        1 -> 'P'; 2 -> 'N'; 3 -> 'B'; 4 -> 'R'; 5 -> 'Q'; 6 -> 'K'
                        else -> ' '
                    }
                    sb.append(if (code > 0) ch else ch.lowercaseChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(if (pos.sideToMove == PieceColor.WHITE) " w " else " b ")
        if (pos.castlingRights == 0) {
            sb.append('-')
        } else {
            if ((pos.castlingRights and ChessPosition.CASTLE_WK) != 0) sb.append('K')
            if ((pos.castlingRights and ChessPosition.CASTLE_WQ) != 0) sb.append('Q')
            if ((pos.castlingRights and ChessPosition.CASTLE_BK) != 0) sb.append('k')
            if ((pos.castlingRights and ChessPosition.CASTLE_BQ) != 0) sb.append('q')
        }
        sb.append(' ')
        if (pos.enPassantSquare in 0..63) {
            sb.append(SquareUtils.toAlgebraic(pos.enPassantSquare))
        } else {
            sb.append('-')
        }
        sb.append(' ').append(pos.halfMoveClock).append(' ').append(pos.fullMoveNumber)
        return sb.toString()
    }

    fun isSquareAttacked(pos: ChessPosition, targetSq: Int, byColor: PieceColor): Boolean {
        val b = pos.board
        val targetFile = SquareUtils.file(targetSq)
        val targetRank = SquareUtils.rank(targetSq)
        val sign = if (byColor == PieceColor.WHITE) 1 else -1

        // Pawn attacks
        val pawnSourceRank = if (byColor == PieceColor.WHITE) targetRank - 1 else targetRank + 1
        if (pawnSourceRank in 0..7) {
            if (targetFile - 1 >= 0 && b[SquareUtils.index(targetFile - 1, pawnSourceRank)].toInt() == sign * 1) return true
            if (targetFile + 1 <= 7 && b[SquareUtils.index(targetFile + 1, pawnSourceRank)].toInt() == sign * 1) return true
        }

        // Knight attacks
        val knightCode = sign * 2
        for (offset in KNIGHT_OFFSETS) {
            val fromSq = targetSq + offset
            if (fromSq !in 0..63) continue
            val df = abs(SquareUtils.file(fromSq) - targetFile)
            val dr = abs(SquareUtils.rank(fromSq) - targetRank)
            if ((df == 1 && dr == 2) || (df == 2 && dr == 1)) {
                if (b[fromSq].toInt() == knightCode) return true
            }
        }

        // King attacks
        val kingCode = sign * 6
        for (offset in KING_OFFSETS) {
            val fromSq = targetSq + offset
            if (fromSq !in 0..63) continue
            val df = abs(SquareUtils.file(fromSq) - targetFile)
            val dr = abs(SquareUtils.rank(fromSq) - targetRank)
            if (df <= 1 && dr <= 1 && b[fromSq].toInt() == kingCode) return true
        }

        // Diagonal sliders (bishop/queen)
        val bishopCode = sign * 3
        val queenCode = sign * 5
        for (dir in BISHOP_DIRS) {
            var f = targetFile + dir[0]
            var r = targetRank + dir[1]
            while (f in 0..7 && r in 0..7) {
                val c = b[SquareUtils.index(f, r)].toInt()
                if (c != 0) {
                    if (c == bishopCode || c == queenCode) return true
                    break
                }
                f += dir[0]
                r += dir[1]
            }
        }

        // Orthogonal sliders (rook/queen)
        val rookCode = sign * 4
        for (dir in ROOK_DIRS) {
            var f = targetFile + dir[0]
            var r = targetRank + dir[1]
            while (f in 0..7 && r in 0..7) {
                val c = b[SquareUtils.index(f, r)].toInt()
                if (c != 0) {
                    if (c == rookCode || c == queenCode) return true
                    break
                }
                f += dir[0]
                r += dir[1]
            }
        }

        return false
    }

    fun isInCheck(pos: ChessPosition, color: PieceColor = pos.sideToMove): Boolean {
        val kSq = pos.kingSquare(color)
        if (kSq !in 0..63) return false
        return isSquareAttacked(pos, kSq, color.opposite())
    }

    fun generateLegalMoves(pos: ChessPosition, capturesOnly: Boolean = false): List<ChessMove> {
        val pseudo = ArrayList<ChessMove>(48)
        generatePseudoLegalMoves(pos, pseudo, capturesOnly)
        val legal = ArrayList<ChessMove>(pseudo.size)
        for (move in pseudo) {
            val next = applyMoveUnchecked(pos, move)
            if (!isInCheck(next, pos.sideToMove)) {
                legal.add(move)
            }
        }
        return legal
    }

    fun legalMovesFrom(pos: ChessPosition, fromSq: Int): List<ChessMove> {
        return generateLegalMoves(pos).filter { it.from == fromSq }
    }

    private fun generatePseudoLegalMoves(
        pos: ChessPosition,
        out: MutableList<ChessMove>,
        capturesOnly: Boolean
    ) {
        val side = pos.sideToMove
        val sign = if (side == PieceColor.WHITE) 1 else -1
        val b = pos.board

        for (sq in 0..63) {
            val code = b[sq].toInt()
            if (code == 0 || (code > 0) != (sign > 0)) continue
            val f = SquareUtils.file(sq)
            val r = SquareUtils.rank(sq)
            when (abs(code)) {
                1 -> generatePawnMoves(pos, sq, f, r, side, out, capturesOnly)
                2 -> {
                    for (offset in KNIGHT_OFFSETS) {
                        val to = sq + offset
                        if (to !in 0..63) continue
                        val df = abs(SquareUtils.file(to) - f)
                        val dr = abs(SquareUtils.rank(to) - r)
                        if (!((df == 1 && dr == 2) || (df == 2 && dr == 1))) continue
                        val target = b[to].toInt()
                        if (target == 0) {
                            if (!capturesOnly) out.add(ChessMove(sq, to))
                        } else if ((target > 0) != (sign > 0)) {
                            out.add(ChessMove(sq, to, capturedCode = target))
                        }
                    }
                }
                3 -> generateSlidingMoves(b, sq, f, r, sign, BISHOP_DIRS, out, capturesOnly)
                4 -> generateSlidingMoves(b, sq, f, r, sign, ROOK_DIRS, out, capturesOnly)
                5 -> {
                    generateSlidingMoves(b, sq, f, r, sign, BISHOP_DIRS, out, capturesOnly)
                    generateSlidingMoves(b, sq, f, r, sign, ROOK_DIRS, out, capturesOnly)
                }
                6 -> {
                    for (offset in KING_OFFSETS) {
                        val to = sq + offset
                        if (to !in 0..63) continue
                        val df = abs(SquareUtils.file(to) - f)
                        val dr = abs(SquareUtils.rank(to) - r)
                        if (df > 1 || dr > 1) continue
                        val target = b[to].toInt()
                        if (target == 0) {
                            if (!capturesOnly) out.add(ChessMove(sq, to))
                        } else if ((target > 0) != (sign > 0)) {
                            out.add(ChessMove(sq, to, capturedCode = target))
                        }
                    }
                    if (!capturesOnly) {
                        generateCastlingMoves(pos, side, out)
                    }
                }
            }
        }
    }

    private fun generatePawnMoves(
        pos: ChessPosition,
        sq: Int,
        f: Int,
        r: Int,
        side: PieceColor,
        out: MutableList<ChessMove>,
        capturesOnly: Boolean
    ) {
        val dir = if (side == PieceColor.WHITE) 1 else -1
        val startRank = if (side == PieceColor.WHITE) 1 else 6
        val promoRank = if (side == PieceColor.WHITE) 7 else 0
        val sign = if (side == PieceColor.WHITE) 1 else -1
        val b = pos.board

        val nextRank = r + dir
        if (nextRank !in 0..7) return

        // Forward pushes
        if (!capturesOnly) {
            val oneStep = SquareUtils.index(f, nextRank)
            if (b[oneStep].toInt() == 0) {
                if (nextRank == promoRank) {
                    for (promo in PROMOTION_TYPES) {
                        out.add(ChessMove(sq, oneStep, promotion = promo))
                    }
                } else {
                    out.add(ChessMove(sq, oneStep))
                    if (r == startRank) {
                        val twoStep = SquareUtils.index(f, r + dir * 2)
                        if (b[twoStep].toInt() == 0) {
                            out.add(ChessMove(sq, twoStep))
                        }
                    }
                }
            }
        }

        // Captures & En Passant
        for (df in intArrayOf(-1, 1)) {
            val nf = f + df
            if (nf !in 0..7) continue
            val to = SquareUtils.index(nf, nextRank)
            val target = b[to].toInt()
            if (target != 0 && (target > 0) != (sign > 0)) {
                if (nextRank == promoRank) {
                    for (promo in PROMOTION_TYPES) {
                        out.add(ChessMove(sq, to, promotion = promo, capturedCode = target))
                    }
                } else {
                    out.add(ChessMove(sq, to, capturedCode = target))
                }
            } else if (to == pos.enPassantSquare) {
                out.add(
                    ChessMove(
                        from = sq,
                        to = to,
                        isEnPassant = true,
                        capturedCode = -sign
                    )
                )
            }
        }
    }

    private fun generateSlidingMoves(
        b: ByteArray,
        sq: Int,
        f: Int,
        r: Int,
        sign: Int,
        dirs: Array<IntArray>,
        out: MutableList<ChessMove>,
        capturesOnly: Boolean
    ) {
        for (dir in dirs) {
            var nf = f + dir[0]
            var nr = r + dir[1]
            while (nf in 0..7 && nr in 0..7) {
                val to = SquareUtils.index(nf, nr)
                val target = b[to].toInt()
                if (target == 0) {
                    if (!capturesOnly) out.add(ChessMove(sq, to))
                } else {
                    if ((target > 0) != (sign > 0)) {
                        out.add(ChessMove(sq, to, capturedCode = target))
                    }
                    break
                }
                nf += dir[0]
                nr += dir[1]
            }
        }
    }

    private fun generateCastlingMoves(
        pos: ChessPosition,
        side: PieceColor,
        out: MutableList<ChessMove>
    ) {
        val b = pos.board
        val opp = side.opposite()
        if (side == PieceColor.WHITE) {
            if (pos.whiteKingSq != 4 || isSquareAttacked(pos, 4, opp)) return
            if ((pos.castlingRights and ChessPosition.CASTLE_WK) != 0 &&
                b[5].toInt() == 0 && b[6].toInt() == 0 && b[7].toInt() == 4 &&
                !isSquareAttacked(pos, 5, opp) && !isSquareAttacked(pos, 6, opp)
            ) {
                out.add(ChessMove(4, 6, isCastleKingSide = true))
            }
            if ((pos.castlingRights and ChessPosition.CASTLE_WQ) != 0 &&
                b[3].toInt() == 0 && b[2].toInt() == 0 && b[1].toInt() == 0 && b[0].toInt() == 4 &&
                !isSquareAttacked(pos, 3, opp) && !isSquareAttacked(pos, 2, opp)
            ) {
                out.add(ChessMove(4, 2, isCastleQueenSide = true))
            }
        } else {
            if (pos.blackKingSq != 60 || isSquareAttacked(pos, 60, opp)) return
            if ((pos.castlingRights and ChessPosition.CASTLE_BK) != 0 &&
                b[61].toInt() == 0 && b[62].toInt() == 0 && b[63].toInt() == -4 &&
                !isSquareAttacked(pos, 61, opp) && !isSquareAttacked(pos, 62, opp)
            ) {
                out.add(ChessMove(60, 62, isCastleKingSide = true))
            }
            if ((pos.castlingRights and ChessPosition.CASTLE_BQ) != 0 &&
                b[59].toInt() == 0 && b[58].toInt() == 0 && b[57].toInt() == 0 && b[56].toInt() == -4 &&
                !isSquareAttacked(pos, 59, opp) && !isSquareAttacked(pos, 58, opp)
            ) {
                out.add(ChessMove(60, 58, isCastleQueenSide = true))
            }
        }
    }

    fun applyMoveUnchecked(pos: ChessPosition, move: ChessMove): ChessPosition {
        val newBoard = pos.copyBoard()
        val movingCode = newBoard[move.from].toInt()
        val movingType = abs(movingCode)
        val sign = if (movingCode > 0) 1 else -1

        var newWhiteKingSq = pos.whiteKingSq
        var newBlackKingSq = pos.blackKingSq
        var newCastling = pos.castlingRights
        var newEpSq = -1
        val isCapture = move.capturedCode != 0 || move.isEnPassant || newBoard[move.to].toInt() != 0

        // Move piece
        newBoard[move.from] = 0
        if (move.isEnPassant) {
            val capturedPawnSq = if (sign > 0) move.to - 8 else move.to + 8
            newBoard[capturedPawnSq] = 0
        }

        val placedCode = if (move.promotion != null) sign * move.promotion.value else movingCode
        newBoard[move.to] = placedCode.toByte()

        // Castling rook movement
        if (move.isCastleKingSide) {
            if (sign > 0) {
                newBoard[7] = 0
                newBoard[5] = 4
            } else {
                newBoard[63] = 0
                newBoard[61] = -4
            }
        } else if (move.isCastleQueenSide) {
            if (sign > 0) {
                newBoard[0] = 0
                newBoard[3] = 4
            } else {
                newBoard[56] = 0
                newBoard[59] = -4
            }
        }

        // Update king square & castling rights
        if (movingType == 6) {
            if (sign > 0) {
                newWhiteKingSq = move.to
                newCastling = newCastling and (ChessPosition.CASTLE_WK or ChessPosition.CASTLE_WQ).inv()
            } else {
                newBlackKingSq = move.to
                newCastling = newCastling and (ChessPosition.CASTLE_BK or ChessPosition.CASTLE_BQ).inv()
            }
        }

        // Rook moved or captured
        if (move.from == 0 || move.to == 0) newCastling = newCastling and ChessPosition.CASTLE_WQ.inv()
        if (move.from == 7 || move.to == 7) newCastling = newCastling and ChessPosition.CASTLE_WK.inv()
        if (move.from == 56 || move.to == 56) newCastling = newCastling and ChessPosition.CASTLE_BQ.inv()
        if (move.from == 63 || move.to == 63) newCastling = newCastling and ChessPosition.CASTLE_BK.inv()

        // En passant square set on double pawn push
        if (movingType == 1 && abs(move.to - move.from) == 16) {
            newEpSq = (move.from + move.to) / 2
        }

        val nextSide = pos.sideToMove.opposite()
        val newHalfMove = if (movingType == 1 || isCapture) 0 else pos.halfMoveClock + 1
        val newFullMove = if (pos.sideToMove == PieceColor.BLACK) pos.fullMoveNumber + 1 else pos.fullMoveNumber
        val newKey = Zobrist.computeKey(newBoard, nextSide, newCastling, newEpSq)

        return ChessPosition(
            board = newBoard,
            sideToMove = nextSide,
            castlingRights = newCastling,
            enPassantSquare = newEpSq,
            halfMoveClock = newHalfMove,
            fullMoveNumber = newFullMove,
            whiteKingSq = newWhiteKingSq,
            blackKingSq = newBlackKingSq,
            zobristKey = newKey
        )
    }

    /**
     * Validates move against full legal move list and returns a MoveRecord with SAN.
     */
    fun makeMoveWithSan(pos: ChessPosition, move: ChessMove): Pair<ChessPosition, MoveRecord>? {
        val allLegal = generateLegalMoves(pos)
        val matched = allLegal.firstOrNull {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        } ?: return null

        val movingPiece = pos.pieceAt(matched.from) ?: return null
        val capturedPiece = if (matched.isEnPassant) {
            Piece(pos.sideToMove.opposite(), PieceType.PAWN)
        } else {
            pos.pieceAt(matched.to)
        }

        val nextPos = applyMoveUnchecked(pos, matched)
        val inCheckAfter = isInCheck(nextPos, nextPos.sideToMove)
        val nextLegalCount = generateLegalMoves(nextPos).size
        val isMateAfter = inCheckAfter && nextLegalCount == 0

        val san = buildSan(
            pos = pos,
            move = matched,
            movingPiece = movingPiece,
            isCapture = capturedPiece != null,
            allLegal = allLegal,
            inCheckAfter = inCheckAfter,
            isMateAfter = isMateAfter
        )

        val record = MoveRecord(
            move = matched,
            san = san,
            pieceMoved = movingPiece,
            capturedPiece = capturedPiece,
            fenAfter = toFen(nextPos),
            positionKeyAfter = nextPos.zobristKey,
            inCheckAfter = inCheckAfter,
            isCheckmateAfter = isMateAfter
        )
        return nextPos to record
    }

    private fun buildSan(
        pos: ChessPosition,
        move: ChessMove,
        movingPiece: Piece,
        isCapture: Boolean,
        allLegal: List<ChessMove>,
        inCheckAfter: Boolean,
        isMateAfter: Boolean
    ): String {
        val sb = StringBuilder()
        if (move.isCastleKingSide) {
            sb.append("O-O")
        } else if (move.isCastleQueenSide) {
            sb.append("O-O-O")
        } else {
            if (movingPiece.type == PieceType.PAWN) {
                if (isCapture) sb.append(('a' + SquareUtils.file(move.from)))
            } else {
                sb.append(movingPiece.type.symbol)
                val ambiguous = allLegal.filter {
                    it.from != move.from &&
                        it.to == move.to &&
                        pos.codeAt(it.from) == movingPiece.code()
                }
                if (ambiguous.isNotEmpty()) {
                    val sameFile = ambiguous.any { SquareUtils.file(it.from) == SquareUtils.file(move.from) }
                    val sameRank = ambiguous.any { SquareUtils.rank(it.from) == SquareUtils.rank(move.from) }
                    if (!sameFile) {
                        sb.append('a' + SquareUtils.file(move.from))
                    } else if (!sameRank) {
                        sb.append('1' + SquareUtils.rank(move.from))
                    } else {
                        sb.append(SquareUtils.toAlgebraic(move.from))
                    }
                }
            }
            if (isCapture) sb.append('x')
            sb.append(SquareUtils.toAlgebraic(move.to))
            if (move.promotion != null) {
                sb.append('=').append(move.promotion.symbol)
            }
        }
        if (isMateAfter) sb.append('#') else if (inCheckAfter) sb.append('+')
        return sb.toString()
    }

    fun isInsufficientMaterial(pos: ChessPosition): Boolean {
        var whiteMinor = 0
        var blackMinor = 0
        var whiteBishopColor = -1
        var blackBishopColor = -1
        var whiteBishopCount = 0
        var blackBishopCount = 0

        for (sq in 0..63) {
            val code = pos.board[sq].toInt()
            if (code == 0 || abs(code) == 6) continue
            when (abs(code)) {
                1, 4, 5 -> return false // pawn, rook, or queen remains
                2 -> { // knight
                    if (code > 0) whiteMinor++ else blackMinor++
                }
                3 -> { // bishop
                    val sqColor = (SquareUtils.file(sq) + SquareUtils.rank(sq)) and 1
                    if (code > 0) {
                        whiteMinor++
                        whiteBishopCount++
                        whiteBishopColor = sqColor
                    } else {
                        blackMinor++
                        blackBishopCount++
                        blackBishopColor = sqColor
                    }
                }
            }
        }
        if (whiteMinor == 0 && blackMinor == 0) return true // K vs K
        if (whiteMinor == 1 && blackMinor == 0) return true // K+minor vs K
        if (blackMinor == 1 && whiteMinor == 0) return true // K vs K+minor
        if (whiteMinor == 1 && blackMinor == 1 && whiteBishopCount == 1 && blackBishopCount == 1 &&
            whiteBishopColor == blackBishopColor
        ) {
            return true // K+B vs K+B same color
        }
        return false
    }

    fun evaluateOutcome(pos: ChessPosition, positionKeyHistory: List<Long>): GameOutcome? {
        val legalMoves = generateLegalMoves(pos)
        if (legalMoves.isEmpty()) {
            return if (isInCheck(pos, pos.sideToMove)) {
                val winner = pos.sideToMove.opposite()
                GameOutcome(GameEndReason.Checkmate(winner), winner)
            } else {
                GameOutcome(GameEndReason.Stalemate, null)
            }
        }
        if (pos.halfMoveClock >= 100) {
            return GameOutcome(GameEndReason.FiftyMoveRule, null)
        }
        val currentKey = pos.zobristKey
        val occurrences = positionKeyHistory.count { it == currentKey }
        if (occurrences >= 3) {
            return GameOutcome(GameEndReason.ThreefoldRepetition, null)
        }
        if (isInsufficientMaterial(pos)) {
            return GameOutcome(GameEndReason.InsufficientMaterial, null)
        }
        return null
    }
}
