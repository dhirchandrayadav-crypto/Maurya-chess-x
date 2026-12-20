package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.AppStrings
import com.example.chess.ChessClockOption
import com.example.chess.GameEndReason
import com.example.chess.GameMode
import com.example.chess.GameOutcome
import com.example.chess.GameSettings
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.RenderMode
import com.example.ui.GameUiState
import com.example.ui.components.GoldDivider
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.ObsidianMenuButton
import com.example.ui.components.formatClockMs
import com.example.ui.components.formatDuration
import com.example.ui.board.InteractiveChessBoard
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMuted
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.IvorySubtle
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    state: GameUiState,
    settings: GameSettings,
    strings: AppStrings,
    onSquareTap: (Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHint: () -> Unit,
    onFlip: () -> Unit,
    onResetCamera: () -> Unit,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleMovesSheet: (Boolean) -> Unit,
    onRequestResign: () -> Unit,
    onConfirmResign: () -> Unit,
    onDismissResign: () -> Unit,
    onRequestRestart: () -> Unit,
    onConfirmRestart: () -> Unit,
    onDismissRestart: () -> Unit,
    onOfferDraw: () -> Unit,
    onRespondDraw: (Boolean) -> Unit,
    onPromote: (PieceType) -> Unit,
    onCancelPromote: () -> Unit,
    onLowPerformanceDetected: () -> Unit,
    onPlayAgain: () -> Unit,
    onBackToMenu: () -> Unit,
    onDismissStatus: () -> Unit
) {
    BackHandler(onBack = onBackToMenu)

    val topColor = if (state.flipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1D160B), ObsidianBlack),
                    radius = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight * 1.15f

            if (isLandscape) {
                // Adaptive side-by-side layout for tablets & landscape phones
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1.35f).fillMaxHeight()) {
                        InteractiveChessBoard(
                            position = state.position,
                            selectedSquare = state.selectedSquare,
                            legalMovesForSelected = state.legalMovesForSelected,
                            lastMove = state.moveRecords.lastOrNull(),
                            hintMove = state.hintMove,
                            inCheckKingSq = state.inCheckKingSq,
                            outcome = state.outcome,
                            flipped = state.flipped,
                            settings = settings,
                            cameraResetSignal = state.cameraResetSignal,
                            onSquareTap = onSquareTap,
                            onLowPerformanceDetected = onLowPerformanceDetected
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.75f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        GameTopToolbar(
                            settings = settings,
                            strings = strings,
                            onBack = onBackToMenu,
                            onPause = onPause,
                            onToggleSound = onToggleSound,
                            onResetCamera = onResetCamera,
                            onOpenSettings = onOpenSettings
                        )
                        PlayerHudCard(
                            color = topColor,
                            state = state,
                            strings = strings,
                            isActive = state.position.sideToMove == topColor && state.outcome == null
                        )
                        GameStatusPill(state = state, strings = strings, onDismiss = onDismissStatus)
                        PlayerHudCard(
                            color = bottomColor,
                            state = state,
                            strings = strings,
                            isActive = state.position.sideToMove == bottomColor && state.outcome == null
                        )
                        GameControlBar(
                            state = state,
                            strings = strings,
                            onUndo = onUndo,
                            onRedo = onRedo,
                            onHint = onHint,
                            onFlip = onFlip,
                            onMoves = { onToggleMovesSheet(true) },
                            onResign = onRequestResign,
                            onDraw = onOfferDraw,
                            onRestart = onRequestRestart
                        )
                    }
                }
            } else {
                // Classic luxury portrait layout
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    GameTopToolbar(
                        settings = settings,
                        strings = strings,
                        onBack = onBackToMenu,
                        onPause = onPause,
                        onToggleSound = onToggleSound,
                        onResetCamera = onResetCamera,
                        onOpenSettings = onOpenSettings
                    )

                    PlayerHudCard(
                        color = topColor,
                        state = state,
                        strings = strings,
                        isActive = state.position.sideToMove == topColor && state.outcome == null,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    GameStatusPill(
                        state = state,
                        strings = strings,
                        onDismiss = onDismissStatus,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        InteractiveChessBoard(
                            position = state.position,
                            selectedSquare = state.selectedSquare,
                            legalMovesForSelected = state.legalMovesForSelected,
                            lastMove = state.moveRecords.lastOrNull(),
                            hintMove = state.hintMove,
                            inCheckKingSq = state.inCheckKingSq,
                            outcome = state.outcome,
                            flipped = state.flipped,
                            settings = settings,
                            cameraResetSignal = state.cameraResetSignal,
                            onSquareTap = onSquareTap,
                            onLowPerformanceDetected = onLowPerformanceDetected
                        )
                    }

                    PlayerHudCard(
                        color = bottomColor,
                        state = state,
                        strings = strings,
                        isActive = state.position.sideToMove == bottomColor && state.outcome == null,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(Modifier.height(6.dp))

                    GameControlBar(
                        state = state,
                        strings = strings,
                        onUndo = onUndo,
                        onRedo = onRedo,
                        onHint = onHint,
                        onFlip = onFlip,
                        onMoves = { onToggleMovesSheet(true) },
                        onResign = onRequestResign,
                        onDraw = onOfferDraw,
                        onRestart = onRequestRestart,
                        modifier = Modifier.navigationBarsPadding()
                    )
                }
            }
        }

        // Pause Overlay
        if (state.isPaused && state.outcome == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.84f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianElevated,
                    border = BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.7f)),
                    modifier = Modifier.padding(32.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(strings.gamePaused, style = MaterialTheme.typography.headlineLarge, color = GoldBright)
                        GoldDivider(Modifier.width(120.dp))
                        GoldPrimaryButton(text = strings.resume, icon = Icons.Filled.PlayArrow, onClick = onPause)
                        ObsidianMenuButton(text = strings.restart, icon = Icons.Filled.Refresh, onClick = onConfirmRestart)
                        ObsidianMenuButton(text = strings.mainMenu, icon = Icons.Filled.Home, onClick = onBackToMenu)
                    }
                }
            }
        }

        // Game End Victory / Draw Screen Overlay
        val outcome = state.outcome
        if (outcome != null) {
            GameEndOverlay(
                outcome = outcome,
                state = state,
                strings = strings,
                onPlayAgain = onPlayAgain,
                onMainMenu = onBackToMenu
            )
        }
    }

    // Pawn Promotion Picker
    val promo = state.pendingPromotion
    if (promo != null) {
        AlertDialog(
            onDismissRequest = onCancelPromote,
            containerColor = ObsidianElevated,
            title = { Text(strings.promoteTitle, style = MaterialTheme.typography.headlineMedium, color = GoldBright) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.2.dp, GoldPrimary),
                            onClick = { onPromote(type) },
                            modifier = Modifier.size(62.dp).testTag("promote_${type.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = Piece(promo.color, type).unicode(),
                                    fontSize = 34.sp,
                                    color = if (promo.color == PieceColor.WHITE) GoldBright else IvoryLight
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Resign Confirmation
    if (state.showResignDialog) {
        AlertDialog(
            onDismissRequest = onDismissResign,
            containerColor = ObsidianElevated,
            title = { Text(strings.resign, color = GoldBright) },
            text = { Text(strings.confirmResign, color = IvoryLight) },
            confirmButton = {
                TextButton(onClick = onConfirmResign, modifier = Modifier.testTag("confirm_resign_button")) {
                    Text(strings.confirm, color = CrimsonCheck, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissResign) { Text(strings.cancel, color = IvoryMuted) }
            }
        )
    }

    // Restart Confirmation
    if (state.showRestartDialog) {
        AlertDialog(
            onDismissRequest = onDismissRestart,
            containerColor = ObsidianElevated,
            title = { Text(strings.restart, color = GoldBright) },
            text = { Text(strings.confirmRestart, color = IvoryLight) },
            confirmButton = {
                TextButton(onClick = onConfirmRestart, modifier = Modifier.testTag("confirm_restart_button")) {
                    Text(strings.confirm, color = GoldBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestart) { Text(strings.cancel, color = IvoryMuted) }
            }
        )
    }

    // 2-Player Draw Offer
    if (state.showDrawOfferDialog) {
        AlertDialog(
            onDismissRequest = { onRespondDraw(false) },
            containerColor = ObsidianElevated,
            title = { Text(strings.drawOfferTitle, color = GoldBright) },
            text = { Text(strings.drawOfferDesc, color = IvoryLight) },
            confirmButton = {
                TextButton(onClick = { onRespondDraw(true) }) {
                    Text(strings.accept, color = GoldBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { onRespondDraw(false) }) {
                    Text(strings.decline, color = IvoryMuted)
                }
            }
        )
    }

    // Move History Sheet
    if (state.showMovesSheet) {
        ModalBottomSheet(
            onDismissRequest = { onToggleMovesSheet(false) },
            containerColor = ObsidianElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(strings.moves, style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                Spacer(Modifier.height(10.dp))
                GoldDivider()
                Spacer(Modifier.height(10.dp))
                if (state.moveRecords.isEmpty()) {
                    Text("—", color = IvorySubtle, modifier = Modifier.padding(vertical = 20.dp))
                } else {
                    val pairs = state.moveRecords.chunked(2)
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                        itemsIndexed(pairs) { idx, pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}.", color = GoldMuted, modifier = Modifier.width(38.dp), style = MaterialTheme.typography.bodyMedium)
                                Text(pair[0].san, color = IvoryLight, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                Text(pair.getOrNull(1)?.san ?: "", color = IvoryMuted, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun GameTopToolbar(
    settings: GameSettings,
    strings: AppStrings,
    onBack: () -> Unit,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onResetCamera: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("game_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = GoldBright)
        }
        Text(
            text = strings.appTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
            color = GoldBright,
            modifier = Modifier.weight(1f)
        )
        if (settings.renderMode == RenderMode.MODE_3D) {
            IconButton(onClick = onResetCamera, modifier = Modifier.testTag("game_reset_camera_button")) {
                Icon(Icons.Filled.CameraAlt, contentDescription = strings.resetCamera, tint = IvoryMuted)
            }
        }
        IconButton(onClick = onToggleSound, modifier = Modifier.testTag("game_sound_toggle")) {
            Icon(
                imageVector = if (settings.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                contentDescription = strings.soundEffects,
                tint = if (settings.soundEnabled) GoldBright else IvorySubtle
            )
        }
        IconButton(onClick = onPause, modifier = Modifier.testTag("game_pause_button")) {
            Icon(Icons.Filled.Pause, contentDescription = strings.pause, tint = IvoryMuted)
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("game_settings_button")) {
            Icon(Icons.Filled.Settings, contentDescription = strings.settings, tint = IvoryMuted)
        }
    }
}

@Composable
private fun PlayerHudCard(
    color: PieceColor,
    state: GameUiState,
    strings: AppStrings,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val name = when {
        state.mode == GameMode.LOCAL_TWO_PLAYER ->
            if (color == PieceColor.WHITE) strings.player1White else strings.player2Black
        color == state.playerColor -> "${strings.you} (${if (color == PieceColor.WHITE) strings.white else strings.black})"
        else -> "${strings.computer} • ${strings.difficultyName(state.difficulty)}"
    }
    val captured = if (color == PieceColor.WHITE) state.capturedByWhite else state.capturedByBlack
    val matAdv = if (color == PieceColor.WHITE) state.materialAdvantageWhite else -state.materialAdvantageWhite
    val clockMs = if (color == PieceColor.WHITE) state.whiteTimeMs else state.blackTimeMs
    val isLowTime = state.clockOption != ChessClockOption.NONE && clockMs < 20_000L

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) ObsidianElevated else ObsidianCard.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) GoldBright else ObsidianBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (color == PieceColor.WHITE) GoldBright else Color(0xFF1A191B))
                    .border(1.2.dp, GoldPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (color == PieceColor.WHITE) "♔" else "♚",
                    fontSize = 18.sp,
                    color = if (color == PieceColor.WHITE) ObsidianBlack else GoldBright
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = if (isActive) GoldBright else IvoryLight,
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val capStr = captured.take(10).joinToString("") { Piece(color.opposite(), it).unicode() }
                    if (capStr.isNotEmpty()) {
                        Text(capStr, fontSize = 12.sp, color = IvoryMuted)
                    }
                    if (matAdv > 0) {
                        Spacer(Modifier.width(6.dp))
                        Text("+$matAdv", style = MaterialTheme.typography.labelMedium, color = GoldPrimary)
                    }
                }
            }
            if (state.clockOption != ChessClockOption.NONE) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLowTime) CrimsonCheck.copy(alpha = 0.25f) else ObsidianBlack,
                    border = BorderStroke(1.dp, if (isLowTime) CrimsonCheck else if (isActive) GoldPrimary else ObsidianBorder)
                ) {
                    Text(
                        text = formatClockMs(clockMs),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isLowTime) Color(0xFFFF8A80) else if (isActive) GoldBright else IvoryMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else if (isActive) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(GoldBright)
                )
            }
        }
    }
}

@Composable
private fun GameStatusPill(
    state: GameUiState,
    strings: AppStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label: String
    val accent: Color
    when {
        state.statusMessage != null -> {
            label = state.statusMessage
            accent = GoldBright
        }
        state.isAiThinking -> {
            label = strings.thinking
            accent = GoldBright
        }
        state.inCheckKingSq != null -> {
            label = "${strings.check}! • ${if (state.position.sideToMove == PieceColor.WHITE) strings.whiteTurn else strings.blackTurn}"
            accent = Color(0xFFFF6B6B)
        }
        state.mode == GameMode.COMPUTER && state.position.sideToMove == state.playerColor -> {
            label = strings.yourTurn
            accent = GoldPrimary
        }
        else -> {
            label = if (state.position.sideToMove == PieceColor.WHITE) strings.whiteTurn else strings.blackTurn
            accent = IvoryMuted
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .clickable(enabled = state.statusMessage != null) { onDismiss() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(visible = state.isAiThinking) {
            Row {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = GoldBright,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GameControlBar(
    state: GameUiState,
    strings: AppStrings,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHint: () -> Unit,
    onFlip: () -> Unit,
    onMoves: () -> Unit,
    onResign: () -> Unit,
    onDraw: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianElevated.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ControlActionItem(Icons.AutoMirrored.Filled.Undo, strings.undo, state.canUndo, "btn_undo", onUndo)
            ControlActionItem(Icons.AutoMirrored.Filled.Redo, strings.redo, state.canRedo && !state.isAiThinking, "btn_redo", onRedo)
            ControlActionItem(Icons.Filled.Lightbulb, strings.hint, state.outcome == null && !state.isAiThinking, "btn_hint", onHint)
            ControlActionItem(Icons.Filled.ScreenRotation, strings.flip, true, "btn_flip", onFlip)
            ControlActionItem(Icons.Filled.History, strings.moves, true, "btn_moves", onMoves)
            ControlActionItem(Icons.Filled.Handshake, strings.offerDraw, state.outcome == null && !state.isAiThinking, "btn_draw", onDraw)
            ControlActionItem(Icons.Filled.Flag, strings.resign, state.outcome == null, "btn_resign", onResign)
            ControlActionItem(Icons.Filled.Refresh, strings.restart, true, "btn_restart", onRestart)
        }
    }
}

@Composable
private fun ControlActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val tint = if (enabled) GoldBright else IvorySubtle.copy(alpha = 0.45f)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = if (enabled) IvoryMuted else IvorySubtle.copy(alpha = 0.45f),
            maxLines = 1
        )
    }
}

@Composable
private fun GameEndOverlay(
    outcome: GameOutcome,
    state: GameUiState,
    strings: AppStrings,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    val winnerText = when (outcome.winner) {
        PieceColor.WHITE -> if (state.mode == GameMode.COMPUTER && state.playerColor == PieceColor.WHITE) strings.you else strings.player1White
        PieceColor.BLACK -> if (state.mode == GameMode.COMPUTER && state.playerColor == PieceColor.BLACK) strings.you else strings.player2Black
        null -> strings.draw
    }
    val reasonText = when (outcome.reason) {
        is GameEndReason.Checkmate -> strings.checkmate
        is GameEndReason.Resignation -> strings.resignation
        is GameEndReason.Timeout -> strings.timeout
        GameEndReason.Stalemate -> strings.stalemate
        GameEndReason.ThreefoldRepetition -> strings.drawRepetition
        GameEndReason.FiftyMoveRule -> strings.drawFiftyMove
        GameEndReason.InsufficientMaterial -> strings.drawInsufficient
        GameEndReason.DrawAgreed -> strings.drawAgreed
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack.copy(alpha = 0.80f))
            .testTag("game_end_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ObsidianElevated,
            border = BorderStroke(1.8.dp, GoldBright),
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = reasonText.uppercase(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = GoldBright,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (outcome.winner != null) "$winnerText — ${strings.wins}" else strings.draw,
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryLight,
                    textAlign = TextAlign.Center
                )
                GoldDivider(Modifier.width(160.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.totalMoves, style = MaterialTheme.typography.labelMedium, color = IvorySubtle)
                        Text("${(state.moveRecords.size + 1) / 2}", style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.duration, style = MaterialTheme.typography.labelMedium, color = IvorySubtle)
                        Text(formatDuration(state.elapsedSeconds), style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                    }
                }
                Spacer(Modifier.height(6.dp))
                GoldPrimaryButton(
                    text = strings.playAgain,
                    icon = Icons.Filled.Refresh,
                    testTag = "end_play_again_button",
                    onClick = onPlayAgain
                )
                ObsidianMenuButton(
                    text = strings.mainMenu,
                    icon = Icons.Filled.Home,
                    testTag = "end_main_menu_button",
                    onClick = onMainMenu
                )
            }
        }
    }
}
