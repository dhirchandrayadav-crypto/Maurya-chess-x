package com.example.chess

import kotlin.math.abs

enum class PieceColor {
    WHITE, BLACK;
    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val value: Int, val symbol: String, val materialScore: Int) {
    PAWN(1, "P", 100),
    KNIGHT(2, "N", 320),
    BISHOP(3, "B", 330),
    ROOK(4, "R", 500),
    QUEEN(5, "Q", 900),
    KING(6, "K", 20000);

    companion object {
        fun fromCode(code: Int): PieceType? = when (abs(code)) {
            1 -> PAWN
            2 -> KNIGHT
            3 -> BISHOP
            4 -> ROOK
            5 -> QUEEN
            6 -> KING
            else -> null
        }
    }
}

data class Piece(val color: PieceColor, val type: PieceType) {
    fun code(): Int = if (color == PieceColor.WHITE) type.value else -type.value

    fun unicode(): String = when (color) {
        PieceColor.WHITE -> when (type) {
            PieceType.KING -> "♔"
            PieceType.QUEEN -> "♕"
            PieceType.ROOK -> "♖"
            PieceType.BISHOP -> "♗"
            PieceType.KNIGHT -> "♘"
            PieceType.PAWN -> "♙"
        }
        PieceColor.BLACK -> when (type) {
            PieceType.KING -> "♚"
            PieceType.QUEEN -> "♛"
            PieceType.ROOK -> "♜"
            PieceType.BISHOP -> "♝"
            PieceType.KNIGHT -> "♞"
            PieceType.PAWN -> "♟"
        }
    }

    companion object {
        fun fromCode(code: Int): Piece? {
            if (code == 0) return null
            val color = if (code > 0) PieceColor.WHITE else PieceColor.BLACK
            val type = PieceType.fromCode(code) ?: return null
            return Piece(color, type)
        }
    }
}

/**
 * Square index 0..63 where row 0 = rank 1 (White back rank), row 7 = rank 8 (Black back rank).
 * col 0 = file 'a', col 7 = file 'h'.
 */
object SquareUtils {
    fun index(file: Int, rank: Int): Int = rank * 8 + file
    fun file(sq: Int): Int = sq and 7
    fun rank(sq: Int): Int = sq ushr 3
    fun isValid(file: Int, rank: Int): Boolean = file in 0..7 && rank in 0..7
    fun isLightSquare(file: Int, rank: Int): Boolean = (file + rank) % 2 == 1

    fun toAlgebraic(sq: Int): String {
        val f = ('a' + file(sq))
        val r = ('1' + rank(sq))
        return "$f$r"
    }

    fun fromAlgebraic(s: String): Int? {
        if (s.length != 2) return null
        val f = s[0] - 'a'
        val r = s[1] - '1'
        return if (isValid(f, r)) index(f, r) else null
    }
}

data class ChessMove(
    val from: Int,
    val to: Int,
    val promotion: PieceType? = null,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val isEnPassant: Boolean = false,
    val capturedCode: Int = 0
) {
    fun uci(): String {
        val promo = when (promotion) {
            PieceType.QUEEN -> "q"
            PieceType.ROOK -> "r"
            PieceType.BISHOP -> "b"
            PieceType.KNIGHT -> "n"
            else -> ""
        }
        return "${SquareUtils.toAlgebraic(from)}${SquareUtils.toAlgebraic(to)}$promo"
    }
}

data class MoveRecord(
    val move: ChessMove,
    val san: String,
    val pieceMoved: Piece,
    val capturedPiece: Piece?,
    val fenAfter: String,
    val positionKeyAfter: Long,
    val inCheckAfter: Boolean,
    val isCheckmateAfter: Boolean
)

sealed class GameEndReason {
    data class Checkmate(val winner: PieceColor) : GameEndReason()
    data class Resignation(val winner: PieceColor) : GameEndReason()
    data class Timeout(val winner: PieceColor) : GameEndReason()
    data object Stalemate : GameEndReason()
    data object ThreefoldRepetition : GameEndReason()
    data object FiftyMoveRule : GameEndReason()
    data object InsufficientMaterial : GameEndReason()
    data object DrawAgreed : GameEndReason()
}

data class GameOutcome(
    val reason: GameEndReason,
    val winner: PieceColor?
)

enum class GameMode {
    COMPUTER,
    LOCAL_TWO_PLAYER
}

enum class Difficulty(
    val levelIndex: Int,
    val searchDepth: Int,
    val maxThinkMs: Long,
    val randomnessCentipawns: Int,
    val eloEstimate: Int
) {
    BEGINNER(0, 1, 280L, 190, 600),
    EASY(1, 2, 420L, 85, 950),
    MEDIUM(2, 3, 700L, 28, 1350),
    HARD(3, 4, 1200L, 6, 1700),
    EXPERT(4, 5, 1900L, 0, 2050)
}

enum class BoardTheme(
    val lightHex: Long,
    val darkHex: Long,
    val frameOuterHex: Long,
    val frameInnerHex: Long,
    val trimGoldHex: Long,
    val hasWoodGrain: Boolean,
    val hasMarbleVein: Boolean
) {
    ROYAL_WALNUT_MARBLE(0xFF8C6239, 0xFF1F1D1B, 0xFF18110B, 0xFF332316, 0xFFD4AF37, true, true),
    CLASSIC_EBONY_GOLD(0xFFBFA06A, 0xFF171512, 0xFF0E0C09, 0xFF282219, 0xFFF3D272, true, false),
    NERO_CARRARA(0xFFDAD5CA, 0xFF212224, 0xFF111214, 0xFF2A2A2D, 0xFFD4AF37, false, true),
    EMERALD_MAHOGANY(0xFFD8C9AE, 0xFF1E4438, 0xFF1C0E0A, 0xFF382018, 0xFFD4AF37, true, true)
}

enum class PieceTheme(
    val whiteBase: Long,
    val whiteHighlight: Long,
    val whiteShadow: Long,
    val whiteTrim: Long,
    val blackBase: Long,
    val blackHighlight: Long,
    val blackShadow: Long,
    val blackTrim: Long
) {
    GOLD_OBSIDIAN(
        whiteBase = 0xFFD8B24C,
        whiteHighlight = 0xFFFFF0B8,
        whiteShadow = 0xFF6B5012,
        whiteTrim = 0xFFFFE184,
        blackBase = 0xFF232225,
        blackHighlight = 0xFF68635A,
        blackShadow = 0xFF09080A,
        blackTrim = 0xFFCBA338
    ),
    IVORY_EBONY(
        whiteBase = 0xFFE9DEC5,
        whiteHighlight = 0xFFFFFBF0,
        whiteShadow = 0xFF8C7B5C,
        whiteTrim = 0xFFD4AF37,
        blackBase = 0xFF1E1A16,
        blackHighlight = 0xFF5A4E42,
        blackShadow = 0xFF090705,
        blackTrim = 0xFFB08D2F
    ),
    ROYAL_PLATINUM_BRONZE(
        whiteBase = 0xFFCFD4DA,
        whiteHighlight = 0xFFFFFFFF,
        whiteShadow = 0xFF616870,
        whiteTrim = 0xFFE3E8EF,
        blackBase = 0xFF4F3424,
        blackHighlight = 0xFFA37657,
        blackShadow = 0xFF1E1109,
        blackTrim = 0xFFD4AF37
    )
}

enum class RenderMode {
    MODE_3D,
    MODE_2D
}

enum class AppLanguage {
    ENGLISH,
    HINDI
}

enum class ChessClockOption(val minutes: Int, val incrementSeconds: Int) {
    NONE(0, 0),
    BLITZ_3_2(3, 2),
    BLITZ_5_0(5, 0),
    RAPID_10_0(10, 0),
    CLASSICAL_15_10(15, 10)
}

enum class CameraPreset(val yawDeg: Float, val pitchDeg: Float, val zoom: Float) {
    ROYAL_ANGLE(0f, 44f, 1.0f),
    HIGH_OVERVIEW(0f, 60f, 1.02f),
    DRAMATIC_LOW(16f, 32f, 1.08f)
}

data class GameSettings(
    val renderMode: RenderMode = RenderMode.MODE_3D,
    val boardTheme: BoardTheme = BoardTheme.ROYAL_WALNUT_MARBLE,
    val pieceTheme: PieceTheme = PieceTheme.GOLD_OBSIDIAN,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val animationsEnabled: Boolean = true,
    val cameraPreset: CameraPreset = CameraPreset.ROYAL_ANGLE,
    val autoRotateTwoPlayer: Boolean = false,
    val showLegalHighlights: Boolean = true,
    val showCoordinates: Boolean = true,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val language: AppLanguage = AppLanguage.ENGLISH
)
