package com.example.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceTheme
import com.example.chess.PieceType
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders luxury sculpted 3D-shaded Staunton chess pieces (and crisp 2D Classic variants)
 * using layered metallic/obsidian gradients, pedestal ellipses, rim lights, and cast shadows.
 */
object ChessPieceRenderer {

    data class Palette(
        val base: Color,
        val highlight: Color,
        val shadow: Color,
        val trim: Color,
        val outline: Color
    )

    fun paletteFor(color: PieceColor, theme: PieceTheme): Palette {
        return if (color == PieceColor.WHITE) {
            Palette(
                base = Color(theme.whiteBase),
                highlight = Color(theme.whiteHighlight),
                shadow = Color(theme.whiteShadow),
                trim = Color(theme.whiteTrim),
                outline = Color(0xFF3B2B0A).copy(alpha = 0.72f)
            )
        } else {
            Palette(
                base = Color(theme.blackBase),
                highlight = Color(theme.blackHighlight),
                shadow = Color(theme.blackShadow),
                trim = Color(theme.blackTrim),
                outline = Color(0xFF050404).copy(alpha = 0.9f)
            )
        }
    }

    /**
     * Draws a sculpted 3D piece standing upright with its base centered at [baseCenter].
     * [unitSize] is the projected square width at that depth.
     * [tiltFactor] flattens circular bases according to camera pitch (0.28..0.65).
     */
    fun DrawScope.drawPiece3D(
        piece: Piece,
        theme: PieceTheme,
        baseCenter: Offset,
        unitSize: Float,
        tiltFactor: Float,
        isSelected: Boolean,
        isDefeatedKing: Boolean = false,
        facingRight: Boolean = true,
        liftPx: Float = 0f,
        alpha: Float = 1f
    ) {
        val p = paletteFor(piece.color, theme)
        val heightScale = when (piece.type) {
            PieceType.KING -> 1.56f
            PieceType.QUEEN -> 1.42f
            PieceType.BISHOP -> 1.24f
            PieceType.KNIGHT -> 1.18f
            PieceType.ROOK -> 1.06f
            PieceType.PAWN -> 0.88f
        }
        val baseRadiusX = unitSize * when (piece.type) {
            PieceType.KING -> 0.34f
            PieceType.QUEEN -> 0.33f
            PieceType.ROOK -> 0.31f
            PieceType.BISHOP -> 0.30f
            PieceType.KNIGHT -> 0.31f
            PieceType.PAWN -> 0.27f
        }
        val baseRadiusY = baseRadiusX * tiltFactor.coerceIn(0.28f, 0.70f)
        val pieceH = unitSize * heightScale

        // Cast ground shadow (remains on the board even when lifted!)
        val shadowScale = (1f - (liftPx / (unitSize * 2.8f))).coerceIn(0.55f, 1.0f)
        val shadowCenter = Offset(
            baseCenter.x + unitSize * 0.14f + liftPx * 0.18f,
            baseCenter.y + baseRadiusY * 0.18f
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.56f * shadowScale * alpha),
                    Color.Black.copy(alpha = 0.22f * shadowScale * alpha),
                    Color.Transparent
                ),
                center = shadowCenter,
                radius = baseRadiusX * 1.45f * shadowScale
            ),
            topLeft = Offset(shadowCenter.x - baseRadiusX * 1.35f, shadowCenter.y - baseRadiusY * 1.15f),
            size = Size(baseRadiusX * 2.7f, baseRadiusY * 2.3f)
        )

        // Elevated center for selected / animated arc lift
        val drawBase = Offset(baseCenter.x, baseCenter.y - liftPx)

        // Selected golden base halo
        if (isSelected) {
            drawOval(
                color = Color(0xFFF3D272).copy(alpha = 0.55f * alpha),
                topLeft = Offset(drawBase.x - baseRadiusX * 1.28f, drawBase.y - baseRadiusY * 1.28f),
                size = Size(baseRadiusX * 2.56f, baseRadiusY * 2.56f),
                style = Stroke(width = (unitSize * 0.055f).coerceAtLeast(2f))
            )
        }

        val drawBody: DrawScope.() -> Unit = {
            // Stepped 3D circular pedestal disc
            val pedGrad = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to p.shadow.copy(alpha = alpha),
                    0.28f to p.base.copy(alpha = alpha),
                    0.46f to p.highlight.copy(alpha = alpha),
                    0.70f to p.base.copy(alpha = alpha),
                    1.0f to p.shadow.copy(alpha = alpha)
                ),
                startX = drawBase.x - baseRadiusX,
                endX = drawBase.x + baseRadiusX
            )

            // Bottom rim thickness
            val discH = unitSize * 0.085f
            drawOval(
                color = p.shadow.copy(alpha = alpha),
                topLeft = Offset(drawBase.x - baseRadiusX, drawBase.y - baseRadiusY + discH * 0.45f),
                size = Size(baseRadiusX * 2f, baseRadiusY * 2f)
            )
            // Main pedestal top face
            drawOval(
                brush = pedGrad,
                topLeft = Offset(drawBase.x - baseRadiusX, drawBase.y - baseRadiusY - discH * 0.1f),
                size = Size(baseRadiusX * 2f, baseRadiusY * 2f)
            )
            // Golden inlay ring on pedestal
            drawOval(
                color = p.trim.copy(alpha = 0.65f * alpha),
                topLeft = Offset(drawBase.x - baseRadiusX * 0.90f, drawBase.y - baseRadiusY * 0.90f - discH * 0.1f),
                size = Size(baseRadiusX * 1.80f, baseRadiusY * 1.80f),
                style = Stroke(width = (unitSize * 0.025f).coerceAtLeast(1f))
            )

            val cx = drawBase.x
            val by = drawBase.y - discH * 0.15f
            val bodyGrad = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to p.shadow.copy(alpha = alpha),
                    0.24f to p.base.copy(alpha = alpha),
                    0.42f to p.highlight.copy(alpha = alpha),
                    0.56f to p.base.copy(alpha = alpha),
                    0.85f to p.shadow.copy(alpha = alpha),
                    1.0f to p.base.copy(alpha = 0.9f * alpha)
                ),
                startX = cx - baseRadiusX * 0.92f,
                endX = cx + baseRadiusX * 0.92f
            )

            when (piece.type) {
                PieceType.PAWN -> drawPawnSculpt(cx, by, baseRadiusX, pieceH, tiltFactor, bodyGrad, p, alpha)
                PieceType.ROOK -> drawRookSculpt(cx, by, baseRadiusX, pieceH, tiltFactor, bodyGrad, p, alpha)
                PieceType.BISHOP -> drawBishopSculpt(cx, by, baseRadiusX, pieceH, tiltFactor, bodyGrad, p, alpha)
                PieceType.KNIGHT -> drawKnightSculpt(cx, by, baseRadiusX, pieceH, tiltFactor, bodyGrad, p, facingRight, alpha)
                PieceType.QUEEN -> drawQueenSculpt(cx, by, baseRadiusX, pieceH, tiltFactor, bodyGrad, p, alpha)
                PieceType.KING -> drawKingSculpt(cx, by, baseRadiusX, pieceH, tiltFactor, bodyGrad, p, alpha)
            }
        }

        if (isDefeatedKing) {
            withTransform({
                rotate(degrees = 74f, pivot = drawBase)
            }) {
                drawBody()
            }
        } else {
            drawBody()
        }
    }

    private fun DrawScope.drawRing(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        palette: Palette,
        alpha: Float
    ) {
        val grad = Brush.horizontalGradient(
            colorStops = arrayOf(
                0f to palette.shadow.copy(alpha = alpha),
                0.35f to palette.highlight.copy(alpha = alpha),
                0.65f to palette.base.copy(alpha = alpha),
                1f to palette.shadow.copy(alpha = alpha)
            ),
            startX = cx - rx,
            endX = cx + rx
        )
        drawOval(
            brush = grad,
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        drawOval(
            color = palette.trim.copy(alpha = 0.55f * alpha),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 1.1f)
        )
    }

    private fun DrawScope.drawLathedStem(
        cx: Float,
        by: Float,
        rx: Float,
        h: Float,
        neckTopRatio: Float,
        neckW: Float,
        grad: Brush,
        p: Palette,
        alpha: Float
    ) {
        val path = Path().apply {
            moveTo(cx - rx * 0.80f, by)
            cubicTo(
                cx - rx * 0.72f, by - h * 0.16f,
                cx - rx * neckW * 1.15f, by - h * 0.36f,
                cx - rx * neckW, by - h * neckTopRatio
            )
            lineTo(cx + rx * neckW, by - h * neckTopRatio)
            cubicTo(
                cx + rx * neckW * 1.15f, by - h * 0.36f,
                cx + rx * 0.72f, by - h * 0.16f,
                cx + rx * 0.80f, by
            )
            close()
        }
        drawPath(path = path, brush = grad)
        drawPath(path = path, color = p.outline.copy(alpha = 0.65f * alpha), style = Stroke(width = 1.2f))

        // Specular vertical glint
        val glint = Path().apply {
            moveTo(cx - rx * 0.24f, by - h * 0.08f)
            quadraticTo(cx - rx * 0.14f, by - h * (neckTopRatio * 0.55f), cx - rx * (neckW * 0.32f), by - h * (neckTopRatio * 0.92f))
        }
        drawPath(
            path = glint,
            color = p.highlight.copy(alpha = 0.42f * alpha),
            style = Stroke(width = (rx * 0.14f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        )
    }

    private fun DrawScope.drawPawnSculpt(
        cx: Float, by: Float, rx: Float, h: Float, tilt: Float, grad: Brush, p: Palette, alpha: Float
    ) {
        drawLathedStem(cx, by, rx, h, 0.58f, 0.36f, grad, p, alpha)
        drawRing(cx, by - h * 0.58f, rx * 0.54f, rx * 0.54f * tilt * 0.6f, p, alpha)
        val headR = rx * 0.52f
        val headCenter = Offset(cx, by - h * 0.76f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(p.highlight.copy(alpha = alpha), p.base.copy(alpha = alpha), p.shadow.copy(alpha = alpha)),
                center = Offset(headCenter.x - headR * 0.32f, headCenter.y - headR * 0.32f),
                radius = headR * 1.45f
            ),
            radius = headR,
            center = headCenter
        )
        drawCircle(
            color = p.outline.copy(alpha = 0.65f * alpha),
            radius = headR,
            center = headCenter,
            style = Stroke(width = 1.2f)
        )
    }

    private fun DrawScope.drawRookSculpt(
        cx: Float, by: Float, rx: Float, h: Float, tilt: Float, grad: Brush, p: Palette, alpha: Float
    ) {
        drawLathedStem(cx, by, rx, h, 0.64f, 0.52f, grad, p, alpha)
        drawRing(cx, by - h * 0.64f, rx * 0.64f, rx * 0.64f * tilt * 0.55f, p, alpha)

        // Turret head
        val topY = by - h * 0.88f
        val botY = by - h * 0.65f
        val tw = rx * 0.74f
        val turret = Path().apply {
            moveTo(cx - rx * 0.58f, botY)
            lineTo(cx - tw, topY + h * 0.04f)
            lineTo(cx - tw, topY)
            // Left crenel
            lineTo(cx - tw * 0.58f, topY)
            lineTo(cx - tw * 0.58f, topY + h * 0.08f)
            lineTo(cx - tw * 0.22f, topY + h * 0.08f)
            lineTo(cx - tw * 0.22f, topY)
            // Center crenel
            lineTo(cx + tw * 0.22f, topY)
            lineTo(cx + tw * 0.22f, topY + h * 0.08f)
            lineTo(cx + tw * 0.58f, topY + h * 0.08f)
            lineTo(cx + tw * 0.58f, topY)
            // Right crenel
            lineTo(cx + tw, topY)
            lineTo(cx + tw, topY + h * 0.04f)
            lineTo(cx + rx * 0.58f, botY)
            close()
        }
        drawPath(path = turret, brush = grad)
        drawPath(path = turret, color = p.outline.copy(alpha = 0.7f * alpha), style = Stroke(width = 1.2f, join = StrokeJoin.Round))
        drawLine(
            color = p.trim.copy(alpha = 0.7f * alpha),
            start = Offset(cx - tw * 0.82f, botY - h * 0.05f),
            end = Offset(cx + tw * 0.82f, botY - h * 0.05f),
            strokeWidth = 1.6f
        )
    }

    private fun DrawScope.drawBishopSculpt(
        cx: Float, by: Float, rx: Float, h: Float, tilt: Float, grad: Brush, p: Palette, alpha: Float
    ) {
        drawLathedStem(cx, by, rx, h, 0.54f, 0.36f, grad, p, alpha)
        drawRing(cx, by - h * 0.54f, rx * 0.56f, rx * 0.56f * tilt * 0.55f, p, alpha)

        // Sculpted mitre dome
        val mitre = Path().apply {
            moveTo(cx - rx * 0.48f, by - h * 0.56f)
            cubicTo(
                cx - rx * 0.64f, by - h * 0.74f,
                cx - rx * 0.36f, by - h * 0.90f,
                cx, by - h * 0.93f
            )
            cubicTo(
                cx + rx * 0.36f, by - h * 0.90f,
                cx + rx * 0.64f, by - h * 0.74f,
                cx + rx * 0.48f, by - h * 0.56f
            )
            close()
        }
        drawPath(path = mitre, brush = grad)
        drawPath(path = mitre, color = p.outline.copy(alpha = 0.68f * alpha), style = Stroke(width = 1.2f))

        // Mitre diagonal cleft
        drawLine(
            color = p.shadow.copy(alpha = 0.9f * alpha),
            start = Offset(cx - rx * 0.05f, by - h * 0.76f),
            end = Offset(cx + rx * 0.34f, by - h * 0.86f),
            strokeWidth = (rx * 0.14f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )

        // Golden finial orb
        val orbC = Offset(cx, by - h * 0.97f)
        val orbR = rx * 0.17f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(p.highlight.copy(alpha = alpha), p.trim.copy(alpha = alpha), p.shadow.copy(alpha = alpha)),
                center = Offset(orbC.x - orbR * 0.3f, orbC.y - orbR * 0.3f),
                radius = orbR * 1.4f
            ),
            radius = orbR,
            center = orbC
        )
    }

    private fun DrawScope.drawKnightSculpt(
        cx: Float, by: Float, rx: Float, h: Float, tilt: Float, grad: Brush, p: Palette, facingRight: Boolean, alpha: Float
    ) {
        // Short turned base
        drawLathedStem(cx, by, rx, h, 0.24f, 0.68f, grad, p, alpha)
        drawRing(cx, by - h * 0.24f, rx * 0.72f, rx * 0.72f * tilt * 0.52f, p, alpha)

        val dir = if (facingRight) 1f else -1f
        val horse = Path().apply {
            moveTo(cx - dir * rx * 0.58f, by - h * 0.24f)
            // Back arched neck
            cubicTo(
                cx - dir * rx * 0.72f, by - h * 0.54f,
                cx - dir * rx * 0.44f, by - h * 0.86f,
                cx - dir * rx * 0.08f, by - h * 0.95f
            )
            // Ear tip
            lineTo(cx + dir * rx * 0.06f, by - h * 1.02f)
            lineTo(cx + dir * rx * 0.14f, by - h * 0.90f)
            // Forehead & proud snout
            cubicTo(
                cx + dir * rx * 0.38f, by - h * 0.82f,
                cx + dir * rx * 0.70f, by - h * 0.68f,
                cx + dir * rx * 0.76f, by - h * 0.58f
            )
            // Muzzle tip & jaw
            lineTo(cx + dir * rx * 0.62f, by - h * 0.49f)
            cubicTo(
                cx + dir * rx * 0.42f, by - h * 0.56f,
                cx + dir * rx * 0.24f, by - h * 0.52f,
                cx + dir * rx * 0.12f, by - h * 0.44f
            )
            // Chest down to pedestal
            cubicTo(
                cx + dir * rx * 0.44f, by - h * 0.38f,
                cx + dir * rx * 0.58f, by - h * 0.31f,
                cx + dir * rx * 0.56f, by - h * 0.24f
            )
            close()
        }
        drawPath(path = horse, brush = grad)
        drawPath(path = horse, color = p.outline.copy(alpha = 0.78f * alpha), style = Stroke(width = 1.3f, join = StrokeJoin.Round))

        // Carved mane ridge highlight
        val mane = Path().apply {
            moveTo(cx - dir * rx * 0.48f, by - h * 0.32f)
            cubicTo(
                cx - dir * rx * 0.58f, by - h * 0.54f,
                cx - dir * rx * 0.34f, by - h * 0.82f,
                cx - dir * rx * 0.05f, by - h * 0.90f
            )
        }
        drawPath(
            path = mane,
            color = p.trim.copy(alpha = 0.72f * alpha),
            style = Stroke(width = (rx * 0.11f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
        )

        // Subtle sculpted eye glint
        drawCircle(
            color = p.trim.copy(alpha = 0.88f * alpha),
            radius = (rx * 0.075f).coerceAtLeast(1.4f),
            center = Offset(cx + dir * rx * 0.20f, by - h * 0.74f)
        )
    }

    private fun DrawScope.drawQueenSculpt(
        cx: Float, by: Float, rx: Float, h: Float, tilt: Float, grad: Brush, p: Palette, alpha: Float
    ) {
        drawLathedStem(cx, by, rx, h, 0.62f, 0.36f, grad, p, alpha)
        drawRing(cx, by - h * 0.62f, rx * 0.62f, rx * 0.62f * tilt * 0.52f, p, alpha)

        // Flared royal crown
        val crown = Path().apply {
            moveTo(cx - rx * 0.50f, by - h * 0.63f)
            lineTo(cx - rx * 0.78f, by - h * 0.88f)
            lineTo(cx - rx * 0.36f, by - h * 0.77f)
            lineTo(cx - rx * 0.28f, by - h * 0.93f)
            lineTo(cx, by - h * 0.78f)
            lineTo(cx + rx * 0.28f, by - h * 0.93f)
            lineTo(cx + rx * 0.36f, by - h * 0.77f)
            lineTo(cx + rx * 0.78f, by - h * 0.88f)
            lineTo(cx + rx * 0.50f, by - h * 0.63f)
            close()
        }
        drawPath(path = crown, brush = grad)
        drawPath(path = crown, color = p.outline.copy(alpha = 0.72f * alpha), style = Stroke(width = 1.2f, join = StrokeJoin.Round))

        // Inner dome cushion
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(p.highlight.copy(alpha = alpha), p.base.copy(alpha = alpha), p.shadow.copy(alpha = alpha)),
                center = Offset(cx - rx * 0.1f, by - h * 0.82f),
                radius = rx * 0.45f
            ),
            topLeft = Offset(cx - rx * 0.36f, by - h * 0.90f),
            size = Size(rx * 0.72f, h * 0.18f)
        )

        // Pearl spheres atop crown points
        val pearls = listOf(
            Offset(cx - rx * 0.78f, by - h * 0.90f),
            Offset(cx - rx * 0.28f, by - h * 0.95f),
            Offset(cx + rx * 0.28f, by - h * 0.95f),
            Offset(cx + rx * 0.78f, by - h * 0.90f)
        )
        val pearlR = (rx * 0.105f).coerceAtLeast(1.8f)
        for (pt in pearls) {
            drawCircle(color = p.trim.copy(alpha = alpha), radius = pearlR, center = pt)
            drawCircle(color = p.highlight.copy(alpha = 0.85f * alpha), radius = pearlR * 0.45f, center = Offset(pt.x - pearlR * 0.25f, pt.y - pearlR * 0.25f))
        }
        // Center finial orb
        val finR = (rx * 0.13f).coerceAtLeast(2.2f)
        drawCircle(color = p.trim.copy(alpha = alpha), radius = finR, center = Offset(cx, by - h * 0.97f))
    }

    private fun DrawScope.drawKingSculpt(
        cx: Float, by: Float, rx: Float, h: Float, tilt: Float, grad: Brush, p: Palette, alpha: Float
    ) {
        drawLathedStem(cx, by, rx, h, 0.60f, 0.39f, grad, p, alpha)
        drawRing(cx, by - h * 0.60f, rx * 0.66f, rx * 0.66f * tilt * 0.52f, p, alpha)

        // Flared imperial crown cup
        val crown = Path().apply {
            moveTo(cx - rx * 0.50f, by - h * 0.62f)
            cubicTo(
                cx - rx * 0.78f, by - h * 0.74f,
                cx - rx * 0.78f, by - h * 0.86f,
                cx - rx * 0.56f, by - h * 0.87f
            )
            quadraticTo(cx, by - h * 0.95f, cx + rx * 0.56f, by - h * 0.87f)
            cubicTo(
                cx + rx * 0.78f, by - h * 0.86f,
                cx + rx * 0.78f, by - h * 0.74f,
                cx + rx * 0.50f, by - h * 0.62f
            )
            close()
        }
        drawPath(path = crown, brush = grad)
        drawPath(path = crown, color = p.outline.copy(alpha = 0.72f * alpha), style = Stroke(width = 1.25f))

        // Imperial dome band
        drawLine(
            color = p.trim.copy(alpha = 0.82f * alpha),
            start = Offset(cx - rx * 0.54f, by - h * 0.66f),
            end = Offset(cx + rx * 0.54f, by - h * 0.66f),
            strokeWidth = (rx * 0.09f).coerceAtLeast(1.6f),
            cap = StrokeCap.Round
        )

        // Faceted royal gold cross finial
        val crossBottom = by - h * 0.90f
        val crossTop = by - h * 1.12f
        val crossMid = (crossBottom + crossTop) * 0.46f + crossTop * 0.54f
        val arm = rx * 0.28f
        val stemW = (rx * 0.14f).coerceAtLeast(2.4f)
        drawLine(
            color = p.shadow.copy(alpha = 0.9f * alpha),
            start = Offset(cx + 1.5f, crossBottom),
            end = Offset(cx + 1.5f, crossTop),
            strokeWidth = stemW + 1.4f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = p.trim.copy(alpha = alpha),
            start = Offset(cx, crossBottom),
            end = Offset(cx, crossTop),
            strokeWidth = stemW,
            cap = StrokeCap.Square
        )
        drawLine(
            color = p.trim.copy(alpha = alpha),
            start = Offset(cx - arm, crossMid),
            end = Offset(cx + arm, crossMid),
            strokeWidth = stemW * 0.92f,
            cap = StrokeCap.Square
        )
        drawCircle(
            color = p.highlight.copy(alpha = alpha),
            radius = stemW * 0.48f,
            center = Offset(cx, crossMid)
        )
    }

    /**
     * Crisp top-down classic 2D Staunton icon renderer for 2D Classic mode & low-end fallback.
     */
    fun DrawScope.drawPiece2D(
        piece: Piece,
        theme: PieceTheme,
        center: Offset,
        squareSize: Float,
        liftPx: Float = 0f,
        isSelected: Boolean = false
    ) {
        val p = paletteFor(piece.color, theme)
        val r = squareSize * 0.36f
        val c = Offset(center.x, center.y - liftPx)

        // Soft drop shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.4f),
            radius = r * 1.02f,
            center = Offset(c.x + squareSize * 0.03f, c.y + squareSize * 0.06f)
        )

        if (isSelected) {
            drawCircle(
                color = Color(0xFFF3D272).copy(alpha = 0.45f),
                radius = r * 1.15f,
                center = c,
                style = Stroke(width = squareSize * 0.07f)
            )
        }

        // Reuse sculpted piece scaled cleanly for bold recognition in 2D mode
        drawPiece3D(
            piece = piece,
            theme = theme,
            baseCenter = Offset(c.x, c.y + squareSize * 0.34f),
            unitSize = squareSize * 0.62f,
            tiltFactor = 0.56f,
            isSelected = false,
            facingRight = piece.color == PieceColor.WHITE,
            liftPx = 0f
        )
    }

    /**
     * Helper to draw a simple radiating golden burst for capture/checkmate effects.
     */
    fun DrawScope.drawSparkBurst(
        center: Offset,
        progress: Float,
        maxRadius: Float,
        color: Color,
        rayCount: Int = 14
    ) {
        val alpha = (1f - progress).coerceIn(0f, 1f)
        for (i in 0 until rayCount) {
            val angle = (i.toFloat() / rayCount) * (2f * Math.PI.toFloat()) + progress * 0.4f
            val rInner = maxRadius * progress * 0.32f
            val rOuter = maxRadius * (0.38f + progress * 0.72f)
            val start = Offset(center.x + cos(angle) * rInner, center.y + sin(angle) * rInner)
            val end = Offset(center.x + cos(angle) * rOuter, center.y + sin(angle) * rOuter)
            drawLine(
                color = color.copy(alpha = alpha * 0.85f),
                start = start,
                end = end,
                strokeWidth = (3.5f * (1f - progress)).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFFFFF4C4).copy(alpha = alpha),
                radius = (4f * (1f - progress * 0.7f)).coerceAtLeast(1f),
                center = end
            )
        }
    }
}
