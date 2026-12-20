package com.example.ui.board

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import com.example.chess.BoardTheme
import com.example.chess.CameraPreset
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.GameEndReason
import com.example.chess.GameOutcome
import com.example.chess.GameSettings
import com.example.chess.MoveRecord
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.RenderMode
import com.example.chess.SquareUtils
import com.example.ui.board.ChessPieceRenderer.drawPiece2D
import com.example.ui.board.ChessPieceRenderer.drawPiece3D
import com.example.ui.board.ChessPieceRenderer.drawSparkBurst
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private data class Vec3(val x: Float, val y: Float, val z: Float)
private data class ProjectedPoint(val x: Float, val y: Float, val depth: Float, val scale: Float)

private class ActiveCaptureBurst(
    val square: Int,
    val isGolden: Boolean,
    var startTimeMs: Long
)

private class PieceDrawCommand(
    val depth: Float,
    val piece: Piece,
    val baseCenter: Offset,
    val unitSize: Float,
    val tiltFactor: Float,
    val isSelected: Boolean,
    val isDefeatedKing: Boolean,
    val facingRight: Boolean,
    val liftPx: Float
)

/**
 * Interactive 3D perspective-projected chess board with smooth orbit/zoom gestures,
 * exact polygon tap hit-testing, cast shadows, sculpted pieces, parabolic move animations,
 * capture particle bursts, checkmate glow, and a crisp 2D Classic fallback.
 */
@Composable
fun InteractiveChessBoard(
    position: ChessPosition,
    selectedSquare: Int?,
    legalMovesForSelected: List<ChessMove>,
    lastMove: MoveRecord?,
    hintMove: ChessMove?,
    inCheckKingSq: Int?,
    outcome: GameOutcome?,
    flipped: Boolean,
    settings: GameSettings,
    cameraResetSignal: Int,
    onSquareTap: (Int) -> Unit,
    onLowPerformanceDetected: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Camera state (yaw/pitch/zoom)
    val baseYaw = if (flipped) 180f else 0f
    var userYawOffset by remember { mutableFloatStateOf(settings.cameraPreset.yawDeg) }
    var userPitch by remember { mutableFloatStateOf(settings.cameraPreset.pitchDeg) }
    var userZoom by remember { mutableFloatStateOf(settings.cameraPreset.zoom) }

    val animatedYawBase = remember { Animatable(baseYaw) }
    LaunchedEffect(baseYaw) {
        animatedYawBase.animateTo(
            targetValue = baseYaw,
            animationSpec = tween(durationMillis = if (settings.animationsEnabled) 520 else 0, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(settings.cameraPreset, cameraResetSignal) {
        userYawOffset = settings.cameraPreset.yawDeg
        userPitch = settings.cameraPreset.pitchDeg
        userZoom = settings.cameraPreset.zoom
    }

    // Move animation state
    val moveAnimProgress = remember { Animatable(1f) }
    var animMoveFrom by remember { mutableStateOf<Int?>(null) }
    var animMoveTo by remember { mutableStateOf<Int?>(null) }
    val captureBursts = remember { mutableStateListOf<ActiveCaptureBurst>() }

    LaunchedEffect(lastMove?.fenAfter) {
        if (lastMove != null && settings.animationsEnabled) {
            animMoveFrom = lastMove.move.from
            animMoveTo = lastMove.move.to
            moveAnimProgress.snapTo(0f)
            if (lastMove.capturedPiece != null) {
                captureBursts.add(
                    ActiveCaptureBurst(
                        square = lastMove.move.to,
                        isGolden = lastMove.pieceMoved.color == PieceColor.WHITE,
                        startTimeMs = System.currentTimeMillis()
                    )
                )
                if (captureBursts.size > 4) captureBursts.removeAt(0)
            }
            moveAnimProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
            animMoveFrom = null
            animMoveTo = null
        } else {
            animMoveFrom = null
            animMoveTo = null
            moveAnimProgress.snapTo(1f)
        }
    }

    // Subtle idle pulse for selected / check / hint / checkmate
    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Store latest projected polygons so tap hit-testing matches the rendered pixels exactly
    val projectedQuads = remember { Array(64) { Array(4) { Offset.Zero } } }

    // Lightweight FPS drop guard (3D -> 2D suggestion/fallback if persistently very slow)
    var slowFrameCount by remember { mutableStateOf(0) }
    var lastFrameEndNs by remember { mutableStateOf(0L) }
    var fpsGuardTriggered by remember { mutableStateOf(false) }

    val legalTargetsMap = remember(legalMovesForSelected) {
        legalMovesForSelected.associateBy { it.to }
    }

    val totalYaw = animatedYawBase.value + userYawOffset

    val coordPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("chess_board_canvas")
            .pointerInput(settings.renderMode, flipped) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalDrag = 0f
                    var wasMultiTouch = false
                    var lastPos = down.position
                    val touchSlop = viewConfiguration.touchSlop * 1.4f

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        if (pressed.size >= 2) {
                            wasMultiTouch = true
                            val zoomChange = event.calculateZoom()
                            if (settings.renderMode == RenderMode.MODE_3D && zoomChange != 1f) {
                                userZoom = (userZoom * zoomChange).coerceIn(0.78f, 1.38f)
                            }
                            event.changes.forEach { it.consume() }
                        } else {
                            val change = pressed.first()
                            val delta = change.positionChange()
                            totalDrag += hypot(delta.x, delta.y)
                            lastPos = change.position
                            if (totalDrag > touchSlop && settings.renderMode == RenderMode.MODE_3D) {
                                userYawOffset = (userYawOffset - delta.x * 0.28f).coerceIn(-48f, 48f)
                                userPitch = (userPitch + delta.y * 0.22f).coerceIn(26f, 70f)
                                change.consume()
                            }
                        }
                    }

                    if (!wasMultiTouch && totalDrag <= touchSlop) {
                        val hitSq = hitTestSquare(lastPos, projectedQuads)
                        if (hitSq != null) {
                            onSquareTap(hitSq)
                        }
                    }
                }
            }
    ) {
        val frameStartNs = System.nanoTime()
        if (settings.renderMode == RenderMode.MODE_3D) {
            drawBoard3D(
                position = position,
                selectedSquare = selectedSquare,
                legalTargetsMap = legalTargetsMap,
                lastMove = lastMove,
                hintMove = hintMove,
                inCheckKingSq = inCheckKingSq,
                outcome = outcome,
                settings = settings,
                yawDeg = totalYaw,
                pitchDeg = userPitch,
                zoom = userZoom,
                pulse = pulse,
                animMoveFrom = animMoveFrom,
                animMoveTo = animMoveTo,
                animProgress = moveAnimProgress.value,
                captureBursts = captureBursts,
                projectedQuads = projectedQuads,
                coordPaint = coordPaint
            )
        } else {
            drawBoard2D(
                position = position,
                selectedSquare = selectedSquare,
                legalTargetsMap = legalTargetsMap,
                lastMove = lastMove,
                hintMove = hintMove,
                inCheckKingSq = inCheckKingSq,
                outcome = outcome,
                flipped = flipped,
                settings = settings,
                pulse = pulse,
                animMoveFrom = animMoveFrom,
                animMoveTo = animMoveTo,
                animProgress = moveAnimProgress.value,
                captureBursts = captureBursts,
                projectedQuads = projectedQuads,
                coordPaint = coordPaint
            )
        }

        val frameDurationMs = (System.nanoTime() - frameStartNs) / 1_000_000L
        if (settings.renderMode == RenderMode.MODE_3D && !fpsGuardTriggered) {
            if (frameDurationMs > 68L && lastFrameEndNs > 0L) {
                slowFrameCount++
                if (slowFrameCount > 24) {
                    fpsGuardTriggered = true
                    onLowPerformanceDetected()
                }
            } else {
                slowFrameCount = (slowFrameCount - 1).coerceAtLeast(0)
            }
        }
        lastFrameEndNs = frameStartNs
    }
}

private fun DrawScope.drawBoard3D(
    position: ChessPosition,
    selectedSquare: Int?,
    legalTargetsMap: Map<Int, ChessMove>,
    lastMove: MoveRecord?,
    hintMove: ChessMove?,
    inCheckKingSq: Int?,
    outcome: GameOutcome?,
    settings: GameSettings,
    yawDeg: Float,
    pitchDeg: Float,
    zoom: Float,
    pulse: Float,
    animMoveFrom: Int?,
    animMoveTo: Int?,
    animProgress: Float,
    captureBursts: MutableList<ActiveCaptureBurst>,
    projectedQuads: Array<Array<Offset>>,
    coordPaint: Paint
) {
    val theme = settings.boardTheme
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.535f
    val boardWorldRadius = 4.0f
    val boardOuterRadius = 4.48f
    val plinthThickness = 0.52f

    // Responsive scale so the full 8x8 board + tall kings fit comfortably in portrait & landscape
    val baseScale = min(w * 0.90f, h * 0.86f) * 0.94f * zoom
    val cameraDist = 14.5f
    val yawRad = (yawDeg * PI / 180.0).toFloat()
    val pitchRad = (pitchDeg * PI / 180.0).toFloat()
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    val cosP = cos(pitchRad)
    val sinP = sin(pitchRad)

    fun project(v: Vec3): ProjectedPoint {
        // Rotate around vertical Z axis (yaw), then tilt forward (pitch)
        val rx = v.x * cosY - v.y * sinY
        val ry = v.x * sinY + v.y * cosY
        val rz = v.z

        // Camera looks down at board center from -Y side tilted by pitch
        val camY = ry * cosP - rz * sinP
        val camZ = ry * sinP + rz * cosP
        val depth = cameraDist + camY
        val perspective = cameraDist / depth.coerceAtLeast(3.5f)
        val screenX = cx + rx * perspective * (baseScale / 8.8f)
        val screenY = cy - camZ * perspective * (baseScale / 8.8f)
        return ProjectedPoint(screenX, screenY, depth, perspective * (baseScale / 8.8f))
    }

    // Soft ambient studio glow beneath the floating chess board
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(theme.trimGoldHex).copy(alpha = 0.16f),
                Color(0xFF281B08).copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(cx, cy + baseScale * 0.05f),
            radius = baseScale * 0.68f
        ),
        radius = baseScale * 0.68f,
        center = Offset(cx, cy + baseScale * 0.05f)
    )

    // Draw outer plinth 3D walls (sorted by depth: back walls hidden behind top, front walls visible)
    val outerTopCorners = listOf(
        Vec3(-boardOuterRadius, -boardOuterRadius, 0f),
        Vec3(boardOuterRadius, -boardOuterRadius, 0f),
        Vec3(boardOuterRadius, boardOuterRadius, 0f),
        Vec3(-boardOuterRadius, boardOuterRadius, 0f)
    )
    val outerBotCorners = outerTopCorners.map { Vec3(it.x, it.y, -plinthThickness) }

    // Plinth drop shadow
    val shadowPts = outerBotCorners.map { project(Vec3(it.x * 1.06f, it.y * 1.06f, -plinthThickness - 0.18f)) }
    val shadowPath = Path().apply {
        moveTo(shadowPts[0].x, shadowPts[0].y + 18f)
        for (i in 1..3) lineTo(shadowPts[i].x, shadowPts[i].y + 18f)
        close()
    }
    drawPath(shadowPath, color = Color.Black.copy(alpha = 0.58f))

    // Draw 4 side walls of the board plinth, furthest first
    data class WallFace(val indices: Pair<Int, Int>, val avgDepth: Float, val lightBias: Float)
    val walls = (0..3).map { i ->
        val j = (i + 1) % 4
        val d = (project(outerTopCorners[i]).depth + project(outerTopCorners[j]).depth) * 0.5f
        val lightBias = when (i) {
            0 -> 0.92f
            1 -> 0.68f
            2 -> 0.52f
            else -> 0.80f
        }
        WallFace(i to j, d, lightBias)
    }.sortedByDescending { it.avgDepth }

    for (wall in walls) {
        val (i, j) = wall.indices
        val t0 = project(outerTopCorners[i])
        val t1 = project(outerTopCorners[j])
        val b1 = project(outerBotCorners[j])
        val b0 = project(outerBotCorners[i])
        val wallPath = Path().apply {
            moveTo(t0.x, t0.y)
            lineTo(t1.x, t1.y)
            lineTo(b1.x, b1.y)
            lineTo(b0.x, b0.y)
            close()
        }
        val baseC = Color(theme.frameOuterHex)
        val innerC = Color(theme.frameInnerHex)
        drawPath(
            path = wallPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lerpColor(baseC, innerC, wall.lightBias * 0.7f),
                    baseC
                ),
                startY = minOf(t0.y, t1.y),
                endY = maxOf(b0.y, b1.y)
            )
        )
        // Golden inlay groove strip along side wall
        val m0x = t0.x + (b0.x - t0.x) * 0.30f
        val m0y = t0.y + (b0.y - t0.y) * 0.30f
        val m1x = t1.x + (b1.x - t1.x) * 0.30f
        val m1y = t1.y + (b1.y - t1.y) * 0.30f
        drawLine(
            color = Color(theme.trimGoldHex).copy(alpha = 0.72f),
            start = Offset(m0x, m0y),
            end = Offset(m1x, m1y),
            strokeWidth = 2.1f
        )
    }

    // Outer top wood/marble frame surface
    val topFramePts = outerTopCorners.map { project(it) }
    val framePath = Path().apply {
        moveTo(topFramePts[0].x, topFramePts[0].y)
        for (i in 1..3) lineTo(topFramePts[i].x, topFramePts[i].y)
        close()
    }
    drawPath(
        path = framePath,
        brush = Brush.linearGradient(
            colors = listOf(Color(theme.frameInnerHex), Color(theme.frameOuterHex)),
            start = Offset(topFramePts[3].x, topFramePts[3].y),
            end = Offset(topFramePts[1].x, topFramePts[1].y)
        )
    )
    drawPath(
        path = framePath,
        color = Color(theme.trimGoldHex).copy(alpha = 0.85f),
        style = Stroke(width = 2.4f)
    )

    // Draw inner golden rim framing the 8x8 playing grid
    val playPts = listOf(
        project(Vec3(-boardWorldRadius, -boardWorldRadius, 0.01f)),
        project(Vec3(boardWorldRadius, -boardWorldRadius, 0.01f)),
        project(Vec3(boardWorldRadius, boardWorldRadius, 0.01f)),
        project(Vec3(-boardWorldRadius, boardWorldRadius, 0.01f))
    )
    val playBorder = Path().apply {
        moveTo(playPts[0].x, playPts[0].y)
        for (i in 1..3) lineTo(playPts[i].x, playPts[i].y)
        close()
    }
    drawPath(playBorder, color = Color(theme.trimGoldHex).copy(alpha = 0.9f), style = Stroke(width = 2.2f))

    // Draw all 64 tiles with procedural wood grain / marble veining & highlights
    val lightBase = Color(theme.lightHex)
    val darkBase = Color(theme.darkHex)
    val goldColor = Color(theme.trimGoldHex)

    for (rank in 0..7) {
        for (file in 0..7) {
            val sq = SquareUtils.index(file, rank)
            val x0 = -4f + file.toFloat()
            val y0 = -4f + rank.toFloat()
            val p0 = project(Vec3(x0, y0, 0.012f))
            val p1 = project(Vec3(x0 + 1f, y0, 0.012f))
            val p2 = project(Vec3(x0 + 1f, y0 + 1f, 0.012f))
            val p3 = project(Vec3(x0, y0 + 1f, 0.012f))

            projectedQuads[sq][0] = Offset(p0.x, p0.y)
            projectedQuads[sq][1] = Offset(p1.x, p1.y)
            projectedQuads[sq][2] = Offset(p2.x, p2.y)
            projectedQuads[sq][3] = Offset(p3.x, p3.y)

            val quad = Path().apply {
                moveTo(p0.x, p0.y)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                close()
            }

            val isLight = SquareUtils.isLightSquare(file, rank)
            val tileColor = if (isLight) lightBase else darkBase
            // Subtle directional light variation across the board
            val toneMod = ((file - 3.5f) * 0.012f + (rank - 3.5f) * 0.018f)
            val shadedTile = shadeColor(tileColor, 1f + toneMod)
            drawPath(path = quad, color = shadedTile)

            // Procedural wood grain / marble sheen
            if (isLight && theme.hasWoodGrain) {
                val g1x = p0.x + (p3.x - p0.x) * 0.35f
                val g1y = p0.y + (p3.y - p0.y) * 0.35f
                val g2x = p1.x + (p2.x - p1.x) * 0.42f
                val g2y = p1.y + (p2.y - p1.y) * 0.42f
                drawLine(
                    color = Color.Black.copy(alpha = 0.09f),
                    start = Offset(g1x, g1y),
                    end = Offset(g2x, g2y),
                    strokeWidth = 1.4f
                )
            } else if (!isLight && theme.hasMarbleVein && ((file * 3 + rank * 5) % 4 == 0)) {
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset((p0.x + p3.x) * 0.5f, (p0.y + p3.y) * 0.5f),
                    end = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f),
                    strokeWidth = 1.0f
                )
            }

            // Tile bevel highlight line
            drawPath(path = quad, color = Color.White.copy(alpha = if (isLight) 0.09f else 0.05f), style = Stroke(width = 0.7f))

            // Last move amber highlight
            if (lastMove != null && (sq == lastMove.move.from || sq == lastMove.move.to)) {
                drawPath(path = quad, color = Color(0xFFD4AF37).copy(alpha = 0.28f))
            }

            // Hint move highlight
            if (hintMove != null && (sq == hintMove.from || sq == hintMove.to)) {
                drawPath(path = quad, color = Color(0xFF4FC3F7).copy(alpha = 0.25f + 0.16f * pulse))
                drawPath(path = quad, color = Color(0xFF81D4FA).copy(alpha = 0.78f), style = Stroke(width = 2.0f))
            }

            // Selected square radiant golden glow
            if (selectedSquare == sq) {
                drawPath(path = quad, color = goldColor.copy(alpha = 0.42f + 0.14f * pulse))
                drawPath(path = quad, color = Color(0xFFFFEEAA), style = Stroke(width = 2.8f))
            }

            // King in check pulsing crimson glow
            if (inCheckKingSq == sq) {
                val c = project(Vec3(x0 + 0.5f, y0 + 0.5f, 0.015f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE53935).copy(alpha = 0.85f),
                            Color(0xFFD32F2F).copy(alpha = 0.40f + 0.20f * pulse),
                            Color.Transparent
                        ),
                        center = Offset(c.x, c.y),
                        radius = c.scale * 0.68f
                    ),
                    radius = c.scale * 0.68f,
                    center = Offset(c.x, c.y)
                )
            }

            // Legal move indicators
            if (settings.showLegalHighlights) {
                val move = legalTargetsMap[sq]
                if (move != null) {
                    val centerPt = project(Vec3(x0 + 0.5f, y0 + 0.5f, 0.02f))
                    val isCapture = move.capturedCode != 0 || move.isEnPassant
                    if (isCapture) {
                        drawOval(
                            color = Color(0xFFFF5252).copy(alpha = 0.78f),
                            topLeft = Offset(centerPt.x - centerPt.scale * 0.40f, centerPt.y - centerPt.scale * 0.40f * sinP),
                            size = androidx.compose.ui.geometry.Size(centerPt.scale * 0.80f, centerPt.scale * 0.80f * sinP),
                            style = Stroke(width = (centerPt.scale * 0.09f).coerceAtLeast(2.4f))
                        )
                    } else {
                        drawOval(
                            color = goldColor.copy(alpha = 0.88f),
                            topLeft = Offset(centerPt.x - centerPt.scale * 0.16f, centerPt.y - centerPt.scale * 0.16f * sinP),
                            size = androidx.compose.ui.geometry.Size(centerPt.scale * 0.32f, centerPt.scale * 0.32f * sinP)
                        )
                    }
                }
            }
        }
    }

    // Coordinates engraved on outer frame
    if (settings.showCoordinates) {
        coordPaint.color = android.graphics.Color.argb(205, 212, 175, 55)
        val normalizedYaw = ((yawDeg % 360f) + 360f) % 360f
        val showFlippedLabels = normalizedYaw in 90f..270f
        val fileRankY = if (showFlippedLabels) 4.24f else -4.24f
        val rankFileX = if (showFlippedLabels) 4.24f else -4.24f

        for (i in 0..7) {
            val fPt = project(Vec3(-3.5f + i, fileRankY, 0.02f))
            coordPaint.textSize = (fPt.scale * 0.24f).coerceIn(14f, 28f)
            drawContext.canvas.nativeCanvas.drawText(
                ('a' + i).toString(),
                fPt.x,
                fPt.y + coordPaint.textSize * 0.34f,
                coordPaint
            )
            val rPt = project(Vec3(rankFileX, -3.5f + i, 0.02f))
            coordPaint.textSize = (rPt.scale * 0.24f).coerceIn(14f, 28f)
            drawContext.canvas.nativeCanvas.drawText(
                ('1' + i).toString(),
                rPt.x,
                rPt.y + coordPaint.textSize * 0.34f,
                coordPaint
            )
        }
    }

    // Hint glowing arrow
    if (hintMove != null) {
        val fPt = project(Vec3(-3.5f + SquareUtils.file(hintMove.from), -3.5f + SquareUtils.rank(hintMove.from), 0.14f))
        val tPt = project(Vec3(-3.5f + SquareUtils.file(hintMove.to), -3.5f + SquareUtils.rank(hintMove.to), 0.14f))
        drawHintArrow(Offset(fPt.x, fPt.y), Offset(tPt.x, tPt.y), pulse)
    }

    // Build depth-sorted draw commands for all pieces on the board
    val defeatedKingColor = (outcome?.reason as? GameEndReason.Checkmate)?.winner?.opposite()
    val commands = ArrayList<PieceDrawCommand>(32)
    val tiltFactor = (sinP * 0.72f).coerceIn(0.28f, 0.65f)

    for (sq in 0..63) {
        val piece = position.pieceAt(sq) ?: continue
        val f = SquareUtils.file(sq).toFloat()
        val r = SquareUtils.rank(sq).toFloat()

        var worldX = -3.5f + f
        var worldY = -3.5f + r
        var liftZ = 0f

        if (sq == animMoveTo && animMoveFrom != null && animProgress < 1f) {
            val fromF = SquareUtils.file(animMoveFrom).toFloat()
            val fromR = SquareUtils.rank(animMoveFrom).toFloat()
            val fx = -3.5f + fromF
            val fy = -3.5f + fromR
            worldX = fx + (worldX - fx) * animProgress
            worldY = fy + (worldY - fy) * animProgress
            // Graceful parabolic 3D lift arc
            liftZ = sin(animProgress * PI.toFloat()) * 1.15f
        }

        val groundPt = project(Vec3(worldX, worldY, 0.015f))
        val isSelected = selectedSquare == sq
        val selectedLift = if (isSelected) (0.20f + 0.06f * pulse) * groundPt.scale else 0f
        val isDefeatedKing = defeatedKingColor != null && piece.type == com.example.chess.PieceType.KING && piece.color == defeatedKingColor

        commands.add(
            PieceDrawCommand(
                depth = groundPt.depth,
                piece = piece,
                baseCenter = Offset(groundPt.x, groundPt.y),
                unitSize = groundPt.scale * 0.96f,
                tiltFactor = tiltFactor,
                isSelected = isSelected,
                isDefeatedKing = isDefeatedKing,
                facingRight = piece.color == PieceColor.WHITE,
                liftPx = liftZ * groundPt.scale + selectedLift
            )
        )
    }

    // Painter's algorithm: draw farthest pieces first so closer pieces occlude them naturally
    commands.sortByDescending { it.depth }
    for (cmd in commands) {
        drawPiece3D(
            piece = cmd.piece,
            theme = settings.pieceTheme,
            baseCenter = cmd.baseCenter,
            unitSize = cmd.unitSize,
            tiltFactor = cmd.tiltFactor,
            isSelected = cmd.isSelected,
            isDefeatedKing = cmd.isDefeatedKing,
            facingRight = cmd.facingRight,
            liftPx = cmd.liftPx
        )
    }

    // Capture spark bursts
    val now = System.currentTimeMillis()
    val iter = captureBursts.iterator()
    while (iter.hasNext()) {
        val burst = iter.next()
        val elapsed = (now - burst.startTimeMs) / 480f
        if (elapsed >= 1f) {
            iter.remove()
        } else {
            val pt = project(
                Vec3(
                    -3.5f + SquareUtils.file(burst.square),
                    -3.5f + SquareUtils.rank(burst.square),
                    0.35f
                )
            )
            drawSparkBurst(
                center = Offset(pt.x, pt.y),
                progress = elapsed,
                maxRadius = pt.scale * 1.15f,
                color = if (burst.isGolden) Color(0xFFF3D272) else Color(0xFFFF6B6B)
            )
        }
    }

    // Celebratory checkmate golden aura burst on winning side
    if (outcome?.reason is GameEndReason.Checkmate) {
        val winKingSq = position.kingSquare(outcome.winner ?: PieceColor.WHITE)
        if (winKingSq in 0..63) {
            val pt = project(
                Vec3(
                    -3.5f + SquareUtils.file(winKingSq),
                    -3.5f + SquareUtils.rank(winKingSq),
                    0.65f
                )
            )
            drawSparkBurst(
                center = Offset(pt.x, pt.y),
                progress = pulse,
                maxRadius = pt.scale * 1.55f,
                color = Color(0xFFF3D272),
                rayCount = 18
            )
        }
    }
}

private fun DrawScope.drawBoard2D(
    position: ChessPosition,
    selectedSquare: Int?,
    legalTargetsMap: Map<Int, ChessMove>,
    lastMove: MoveRecord?,
    hintMove: ChessMove?,
    inCheckKingSq: Int?,
    outcome: GameOutcome?,
    flipped: Boolean,
    settings: GameSettings,
    pulse: Float,
    animMoveFrom: Int?,
    animMoveTo: Int?,
    animProgress: Float,
    captureBursts: MutableList<ActiveCaptureBurst>,
    projectedQuads: Array<Array<Offset>>,
    coordPaint: Paint
) {
    val theme = settings.boardTheme
    val boardSize = min(size.width, size.height) * 0.94f
    val border = boardSize * 0.045f
    val gridSize = boardSize - border * 2f
    val sqSize = gridSize / 8f
    val originX = (size.width - boardSize) * 0.5f
    val originY = (size.height - boardSize) * 0.5f
    val gridX = originX + border
    val gridY = originY + border

    // Luxury outer frame
    drawRoundRect(
        color = Color(theme.frameOuterHex),
        topLeft = Offset(originX, originY),
        size = androidx.compose.ui.geometry.Size(boardSize, boardSize),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f)
    )
    drawRoundRect(
        color = Color(theme.trimGoldHex).copy(alpha = 0.85f),
        topLeft = Offset(originX + 2f, originY + 2f),
        size = androidx.compose.ui.geometry.Size(boardSize - 4f, boardSize - 4f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f),
        style = Stroke(width = 2.5f)
    )

    val lightBase = Color(theme.lightHex)
    val darkBase = Color(theme.darkHex)
    val goldColor = Color(theme.trimGoldHex)

    for (rank in 0..7) {
        for (file in 0..7) {
            val sq = SquareUtils.index(file, rank)
            val drawCol = if (flipped) 7 - file else file
            val drawRow = if (flipped) rank else 7 - rank
            val tx = gridX + drawCol * sqSize
            val ty = gridY + drawRow * sqSize

            projectedQuads[sq][0] = Offset(tx, ty)
            projectedQuads[sq][1] = Offset(tx + sqSize, ty)
            projectedQuads[sq][2] = Offset(tx + sqSize, ty + sqSize)
            projectedQuads[sq][3] = Offset(tx, ty + sqSize)

            drawRect(
                color = if (SquareUtils.isLightSquare(file, rank)) lightBase else darkBase,
                topLeft = Offset(tx, ty),
                size = androidx.compose.ui.geometry.Size(sqSize, sqSize)
            )
            if (lastMove != null && (sq == lastMove.move.from || sq == lastMove.move.to)) {
                drawRect(
                    color = goldColor.copy(alpha = 0.28f),
                    topLeft = Offset(tx, ty),
                    size = androidx.compose.ui.geometry.Size(sqSize, sqSize)
                )
            }
            if (hintMove != null && (sq == hintMove.from || sq == hintMove.to)) {
                drawRect(
                    color = Color(0xFF4FC3F7).copy(alpha = 0.30f + 0.14f * pulse),
                    topLeft = Offset(tx, ty),
                    size = androidx.compose.ui.geometry.Size(sqSize, sqSize)
                )
            }
            if (selectedSquare == sq) {
                drawRect(
                    color = goldColor.copy(alpha = 0.44f),
                    topLeft = Offset(tx, ty),
                    size = androidx.compose.ui.geometry.Size(sqSize, sqSize)
                )
            }
            if (inCheckKingSq == sq) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFE53935).copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(tx + sqSize * 0.5f, ty + sqSize * 0.5f),
                        radius = sqSize * 0.6f
                    ),
                    radius = sqSize * 0.6f,
                    center = Offset(tx + sqSize * 0.5f, ty + sqSize * 0.5f)
                )
            }
            if (settings.showLegalHighlights) {
                val move = legalTargetsMap[sq]
                if (move != null) {
                    val center = Offset(tx + sqSize * 0.5f, ty + sqSize * 0.5f)
                    if (move.capturedCode != 0 || move.isEnPassant) {
                        drawCircle(
                            color = Color(0xFFFF5252).copy(alpha = 0.82f),
                            radius = sqSize * 0.41f,
                            center = center,
                            style = Stroke(width = sqSize * 0.08f)
                        )
                    } else {
                        drawCircle(
                            color = goldColor.copy(alpha = 0.88f),
                            radius = sqSize * 0.16f,
                            center = center
                        )
                    }
                }
            }
        }
    }

    if (settings.showCoordinates) {
        coordPaint.color = android.graphics.Color.argb(210, 212, 175, 55)
        coordPaint.textSize = (border * 0.62f).coerceIn(12f, 22f)
        for (i in 0..7) {
            val fileLabel = if (flipped) ('h' - i) else ('a' + i)
            val rankLabel = if (flipped) ('1' + i) else ('8' - i)
            drawContext.canvas.nativeCanvas.drawText(
                fileLabel.toString(),
                gridX + (i + 0.5f) * sqSize,
                gridY + gridSize + border * 0.72f,
                coordPaint
            )
            drawContext.canvas.nativeCanvas.drawText(
                rankLabel.toString(),
                originX + border * 0.5f,
                gridY + (i + 0.5f) * sqSize + coordPaint.textSize * 0.34f,
                coordPaint
            )
        }
    }

    // Helper for 2D square center
    fun sqCenter(sq: Int): Offset {
        val f = SquareUtils.file(sq)
        val r = SquareUtils.rank(sq)
        val col = if (flipped) 7 - f else f
        val row = if (flipped) r else 7 - r
        return Offset(gridX + (col + 0.5f) * sqSize, gridY + (row + 0.5f) * sqSize)
    }

    if (hintMove != null) {
        drawHintArrow(sqCenter(hintMove.from), sqCenter(hintMove.to), pulse)
    }

    for (sq in 0..63) {
        val piece = position.pieceAt(sq) ?: continue
        var center = sqCenter(sq)
        var lift = 0f
        if (sq == animMoveTo && animMoveFrom != null && animProgress < 1f) {
            val fc = sqCenter(animMoveFrom)
            center = Offset(fc.x + (center.x - fc.x) * animProgress, fc.y + (center.y - fc.y) * animProgress)
            lift = sin(animProgress * PI.toFloat()) * sqSize * 0.25f
        }
        drawPiece2D(
            piece = piece,
            theme = settings.pieceTheme,
            center = center,
            squareSize = sqSize,
            liftPx = lift,
            isSelected = selectedSquare == sq
        )
    }

    val now = System.currentTimeMillis()
    captureBursts.removeAll { (now - it.startTimeMs) >= 480L }
    for (burst in captureBursts) {
        val elapsed = (now - burst.startTimeMs) / 480f
        drawSparkBurst(
            center = sqCenter(burst.square),
            progress = elapsed,
            maxRadius = sqSize * 0.9f,
            color = if (burst.isGolden) Color(0xFFF3D272) else Color(0xFFFF6B6B)
        )
    }
}

private fun DrawScope.drawHintArrow(from: Offset, to: Offset, pulse: Float) {
    val color = Color(0xFF64B5F6).copy(alpha = 0.72f + 0.22f * pulse)
    drawLine(
        color = color,
        start = from,
        end = to,
        strokeWidth = 8f,
        cap = StrokeCap.Round
    )
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux
    val headLen = 22f
    val headW = 14f
    val arrow = Path().apply {
        moveTo(to.x + ux * 6f, to.y + uy * 6f)
        lineTo(to.x - ux * headLen + px * headW, to.y - uy * headLen + py * headW)
        lineTo(to.x - ux * headLen - px * headW, to.y - uy * headLen - py * headW)
        close()
    }
    drawPath(arrow, color = color)
}

/**
 * Ray-casting point-in-polygon hit-test against the 64 projected tile quads.
 */
private fun hitTestSquare(point: Offset, quads: Array<Array<Offset>>): Int? {
    for (sq in 0..63) {
        if (pointInQuad(point, quads[sq])) return sq
    }
    return null
}

private fun pointInQuad(p: Offset, quad: Array<Offset>): Boolean {
    var inside = false
    var j = quad.size - 1
    for (i in quad.indices) {
        val xi = quad[i].x
        val yi = quad[i].y
        val xj = quad[j].x
        val yj = quad[j].y
        val intersect = ((yi > p.y) != (yj > p.y)) &&
            (p.x < (xj - xi) * (p.y - yi) / ((yj - yi).let { if (abs(it) < 0.0001f) 0.0001f else it }) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

private fun shadeColor(c: Color, factor: Float): Color = Color(
    red = (c.red * factor).coerceIn(0f, 1f),
    green = (c.green * factor).coerceIn(0f, 1f),
    blue = (c.blue * factor).coerceIn(0f, 1f),
    alpha = c.alpha
)

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = a.alpha + (b.alpha - a.alpha) * k
    )
}
