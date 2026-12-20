package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.chess.BoardTheme
import com.example.chess.CameraPreset
import com.example.chess.ChessAiEngine
import com.example.chess.ChessClockOption
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.Difficulty
import com.example.chess.GameEndReason
import com.example.chess.GameMode
import com.example.chess.GameOutcome
import com.example.chess.GameSettings
import com.example.chess.Localization
import com.example.chess.MoveRecord
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceTheme
import com.example.chess.PieceType
import com.example.chess.RenderMode
import com.example.chess.SquareUtils
import com.example.data.ChessRepository
import com.example.data.GameHistoryEntity
import com.example.data.MauryaDatabase
import com.example.data.SavedGameEntity
import com.example.data.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppScreen {
    SPLASH,
    MENU,
    GAME,
    DIFFICULTY,
    HISTORY,
    SETTINGS,
    HOW_TO_PLAY,
    ABOUT
}

data class PendingPromotion(
    val from: Int,
    val to: Int,
    val color: PieceColor
)

data class GameUiState(
    val currentScreen: AppScreen = AppScreen.SPLASH,
    val backStack: List<AppScreen> = emptyList(),
    val showSetupDialog: Boolean = false,
    val pendingSetupMode: GameMode = GameMode.COMPUTER,
    val mode: GameMode = GameMode.COMPUTER,
    val playerColor: PieceColor = PieceColor.WHITE,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val clockOption: ChessClockOption = ChessClockOption.NONE,
    val position: ChessPosition = ChessEngine.initialPosition(),
    val moveRecords: List<MoveRecord> = emptyList(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val selectedSquare: Int? = null,
    val legalMovesForSelected: List<ChessMove> = emptyList(),
    val hintMove: ChessMove? = null,
    val pendingPromotion: PendingPromotion? = null,
    val isAiThinking: Boolean = false,
    val isPaused: Boolean = false,
    val flipped: Boolean = false,
    val whiteTimeMs: Long = 0L,
    val blackTimeMs: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val inCheckKingSq: Int? = null,
    val outcome: GameOutcome? = null,
    val capturedByWhite: List<PieceType> = emptyList(),
    val capturedByBlack: List<PieceType> = emptyList(),
    val materialAdvantageWhite: Int = 0,
    val showMovesSheet: Boolean = false,
    val showResignDialog: Boolean = false,
    val showRestartDialog: Boolean = false,
    val showDrawOfferDialog: Boolean = false,
    val cameraResetSignal: Int = 0,
    val statusMessage: String? = null
)

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MauryaDatabase.getInstance(application)
    private val chessRepo = ChessRepository(database.chessDao())
    private val settingsRepo = SettingsRepository(application)
    private val soundEngine = SoundEngine()

    val settings: StateFlow<GameSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettings())

    val history: StateFlow<List<GameHistoryEntity>> = chessRepo.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedGame: StateFlow<SavedGameEntity?> = chessRepo.savedGameFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    // Authoritative undo/redo stacks preserving full position + repetition keys
    private val positionStack = mutableListOf<ChessPosition>(ChessEngine.initialPosition())
    private val keyHistory = mutableListOf<Long>(ChessEngine.initialPosition().zobristKey)
    private val moveHistory = mutableListOf<MoveRecord>()
    private val redoMoves = mutableListOf<ChessMove>()

    private var aiJob: Job? = null
    private var timerJob: Job? = null
    private var matchSavedToHistory = false

    init {
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { s ->
                soundEngine.soundEnabled = s.soundEnabled
                soundEngine.musicEnabled = s.musicEnabled
            }
        }
        viewModelScope.launch {
            delay(1650L)
            if (_uiState.value.currentScreen == AppScreen.SPLASH) {
                _uiState.update { it.copy(currentScreen = AppScreen.MENU) }
            }
        }
    }

    override fun onCleared() {
        aiJob?.cancel()
        timerJob?.cancel()
        soundEngine.release()
        super.onCleared()
    }

    fun navigateTo(screen: AppScreen) {
        soundEngine.playButtonTap()
        _uiState.update { state ->
            if (state.currentScreen == screen) state
            else state.copy(
                currentScreen = screen,
                backStack = state.backStack + state.currentScreen,
                showSetupDialog = false,
                statusMessage = null
            )
        }
    }

    fun navigateBack() {
        soundEngine.playButtonTap()
        val state = _uiState.value
        when {
            state.pendingPromotion != null -> _uiState.update { it.copy(pendingPromotion = null) }
            state.showSetupDialog -> _uiState.update { it.copy(showSetupDialog = false) }
            state.showMovesSheet -> _uiState.update { it.copy(showMovesSheet = false) }
            state.showResignDialog -> _uiState.update { it.copy(showResignDialog = false) }
            state.showRestartDialog -> _uiState.update { it.copy(showRestartDialog = false) }
            state.showDrawOfferDialog -> _uiState.update { it.copy(showDrawOfferDialog = false) }
            state.isPaused && state.currentScreen == AppScreen.GAME -> _uiState.update { it.copy(isPaused = false) }
            state.currentScreen == AppScreen.GAME -> {
                aiJob?.cancel()
                timerJob?.cancel()
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.MENU,
                        backStack = emptyList(),
                        isAiThinking = false,
                        isPaused = false
                    )
                }
            }
            state.backStack.isNotEmpty() -> {
                val prev = state.backStack.last()
                _uiState.update {
                    it.copy(
                        currentScreen = prev,
                        backStack = state.backStack.dropLast(1),
                        statusMessage = null
                    )
                }
            }
            else -> _uiState.update { it.copy(currentScreen = AppScreen.MENU) }
        }
    }

    fun openSetupDialog(mode: GameMode) {
        soundEngine.playButtonTap()
        _uiState.update {
            it.copy(
                showSetupDialog = true,
                pendingSetupMode = mode,
                difficulty = settings.value.difficulty
            )
        }
    }

    fun dismissSetupDialog() {
        _uiState.update { it.copy(showSetupDialog = false) }
    }

    fun startNewGame(
        mode: GameMode,
        playerColor: PieceColor = PieceColor.WHITE,
        difficulty: Difficulty = settings.value.difficulty,
        clockOption: ChessClockOption = ChessClockOption.NONE
    ) {
        soundEngine.playButtonTap()
        aiJob?.cancel()
        timerJob?.cancel()
        matchSavedToHistory = false

        val initial = ChessEngine.initialPosition()
        positionStack.clear()
        positionStack.add(initial)
        keyHistory.clear()
        keyHistory.add(initial.zobristKey)
        moveHistory.clear()
        redoMoves.clear()

        val initialTimeMs = clockOption.minutes * 60_000L
        val shouldFlip = mode == GameMode.COMPUTER && playerColor == PieceColor.BLACK

        _uiState.update {
            GameUiState(
                currentScreen = AppScreen.GAME,
                backStack = listOf(AppScreen.MENU),
                mode = mode,
                playerColor = playerColor,
                difficulty = difficulty,
                clockOption = clockOption,
                position = initial,
                whiteTimeMs = initialTimeMs,
                blackTimeMs = initialTimeMs,
                flipped = shouldFlip,
                cameraResetSignal = it.cameraResetSignal + 1
            )
        }

        // Persist default difficulty preference
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(difficulty = difficulty) }
            persistActiveGame()
        }

        startClockLoop()

        if (mode == GameMode.COMPUTER && playerColor == PieceColor.BLACK) {
            triggerAiMoveIfNeeded()
        }
    }

    fun resumeSavedGame() {
        val saved = savedGame.value ?: return
        soundEngine.playButtonTap()
        aiJob?.cancel()
        timerJob?.cancel()
        matchSavedToHistory = false

        val mode = runCatching { GameMode.valueOf(saved.modeName) }.getOrDefault(GameMode.COMPUTER)
        val diff = runCatching { Difficulty.valueOf(saved.difficultyName) }.getOrDefault(Difficulty.MEDIUM)
        val playerColor = runCatching { PieceColor.valueOf(saved.playerColorName) }.getOrDefault(PieceColor.WHITE)
        val clock = runCatching { ChessClockOption.valueOf(saved.clockOptionName) }.getOrDefault(ChessClockOption.NONE)

        // Rebuild exact position & repetition stack by replaying UCI moves from initial position
        val initial = ChessEngine.initialPosition()
        positionStack.clear()
        positionStack.add(initial)
        keyHistory.clear()
        keyHistory.add(initial.zobristKey)
        moveHistory.clear()
        redoMoves.clear()

        val uciList = saved.moveHistoryUci.split(" ").filter { it.isNotBlank() }
        var curPos = initial
        for (uci in uciList) {
            val from = SquareUtils.fromAlgebraic(uci.substring(0, 2)) ?: break
            val to = SquareUtils.fromAlgebraic(uci.substring(2, 4)) ?: break
            val promo = when (uci.getOrNull(4)) {
                'q' -> PieceType.QUEEN
                'r' -> PieceType.ROOK
                'b' -> PieceType.BISHOP
                'n' -> PieceType.KNIGHT
                else -> null
            }
            val result = ChessEngine.makeMoveWithSan(curPos, ChessMove(from, to, promotion = promo)) ?: break
            curPos = result.first
            positionStack.add(curPos)
            keyHistory.add(curPos.zobristKey)
            moveHistory.add(result.second)
        }

        val outcome = ChessEngine.evaluateOutcome(curPos, keyHistory)
        val inCheckSq = if (ChessEngine.isInCheck(curPos, curPos.sideToMove)) curPos.kingSquare(curPos.sideToMove) else null
        val (capW, capB, adv) = computeCaptures(curPos)

        _uiState.update {
            GameUiState(
                currentScreen = AppScreen.GAME,
                backStack = listOf(AppScreen.MENU),
                mode = mode,
                playerColor = playerColor,
                difficulty = diff,
                clockOption = clock,
                position = curPos,
                moveRecords = moveHistory.toList(),
                canUndo = moveHistory.isNotEmpty(),
                canRedo = false,
                flipped = saved.flipped,
                whiteTimeMs = saved.whiteTimeMs,
                blackTimeMs = saved.blackTimeMs,
                elapsedSeconds = saved.elapsedSeconds,
                inCheckKingSq = inCheckSq,
                outcome = outcome,
                capturedByWhite = capW,
                capturedByBlack = capB,
                materialAdvantageWhite = adv,
                cameraResetSignal = it.cameraResetSignal + 1
            )
        }

        startClockLoop()
        if (outcome == null) triggerAiMoveIfNeeded()
    }

    fun onSquareTap(sq: Int) {
        val state = _uiState.value
        if (state.outcome != null || state.isPaused || state.isAiThinking || state.pendingPromotion != null) return

        // Block tapping when it's computer's turn
        if (state.mode == GameMode.COMPUTER && state.position.sideToMove != state.playerColor) return

        val tappedPiece = state.position.pieceAt(sq)
        val currentSelected = state.selectedSquare

        // If tapping a highlighted legal target, execute move
        if (currentSelected != null) {
            val matchingMoves = state.legalMovesForSelected.filter { it.to == sq }
            if (matchingMoves.isNotEmpty()) {
                if (matchingMoves.any { it.promotion != null }) {
                    _uiState.update {
                        it.copy(
                            pendingPromotion = PendingPromotion(
                                from = currentSelected,
                                to = sq,
                                color = state.position.sideToMove
                            )
                        )
                    }
                    return
                }
                executeMove(matchingMoves.first())
                return
            }
        }

        // Otherwise select own piece if present
        if (tappedPiece != null && tappedPiece.color == state.position.sideToMove) {
            if (sq == currentSelected) {
                _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
            } else {
                val legal = ChessEngine.legalMovesFrom(state.position, sq)
                _uiState.update {
                    it.copy(
                        selectedSquare = sq,
                        legalMovesForSelected = legal,
                        statusMessage = null
                    )
                }
            }
        } else {
            _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
        }
    }

    fun confirmPromotion(pieceType: PieceType) {
        val promo = _uiState.value.pendingPromotion ?: return
        _uiState.update { it.copy(pendingPromotion = null) }
        executeMove(ChessMove(promo.from, promo.to, promotion = pieceType))
    }

    fun cancelPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    private fun executeMove(move: ChessMove, clearRedo: Boolean = true) {
        val curPos = positionStack.last()
        val result = ChessEngine.makeMoveWithSan(curPos, move) ?: return
        val (nextPos, record) = result

        val stateBefore = _uiState.value
        positionStack.add(nextPos)
        keyHistory.add(nextPos.zobristKey)
        moveHistory.add(record)
        if (clearRedo) redoMoves.clear()

        // Apply clock increment to the side that just moved
        val incMs = stateBefore.clockOption.incrementSeconds * 1000L
        val newWhiteMs = if (stateBefore.clockOption != ChessClockOption.NONE && curPos.sideToMove == PieceColor.WHITE) {
            stateBefore.whiteTimeMs + incMs
        } else stateBefore.whiteTimeMs
        val newBlackMs = if (stateBefore.clockOption != ChessClockOption.NONE && curPos.sideToMove == PieceColor.BLACK) {
            stateBefore.blackTimeMs + incMs
        } else stateBefore.blackTimeMs

        val outcome = ChessEngine.evaluateOutcome(nextPos, keyHistory)
        val inCheckSq = if (record.inCheckAfter) nextPos.kingSquare(nextPos.sideToMove) else null
        val (capW, capB, adv) = computeCaptures(nextPos)

        // Play crisp procedural audio feedback
        when {
            outcome?.reason is GameEndReason.Checkmate -> soundEngine.playCheckmate()
            outcome != null -> soundEngine.playDraw()
            record.inCheckAfter -> soundEngine.playCheck()
            record.move.isCastleKingSide || record.move.isCastleQueenSide -> soundEngine.playCastle()
            record.capturedPiece != null -> soundEngine.playCapture()
            else -> soundEngine.playMove()
        }

        val shouldAutoFlip = stateBefore.mode == GameMode.LOCAL_TWO_PLAYER &&
            settings.value.autoRotateTwoPlayer &&
            outcome == null

        _uiState.update {
            it.copy(
                position = nextPos,
                moveRecords = moveHistory.toList(),
                canUndo = moveHistory.isNotEmpty(),
                canRedo = redoMoves.isNotEmpty(),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                hintMove = null,
                whiteTimeMs = newWhiteMs,
                blackTimeMs = newBlackMs,
                inCheckKingSq = inCheckSq,
                outcome = outcome,
                capturedByWhite = capW,
                capturedByBlack = capB,
                materialAdvantageWhite = adv,
                flipped = if (shouldAutoFlip) nextPos.sideToMove == PieceColor.BLACK else it.flipped,
                statusMessage = null
            )
        }

        if (outcome != null) {
            handleGameEnded(outcome)
        } else {
            viewModelScope.launch { persistActiveGame() }
            triggerAiMoveIfNeeded()
        }
    }

    private fun triggerAiMoveIfNeeded() {
        val state = _uiState.value
        if (state.mode != GameMode.COMPUTER || state.outcome != null || state.isPaused) return
        if (state.position.sideToMove == state.playerColor) return

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiThinking = true) }
            val currentPos = positionStack.last()
            val historyUci = moveHistory.map { it.move.uci() }
            val startMs = System.currentTimeMillis()
            val chosen = ChessAiEngine.chooseBestMove(currentPos, state.difficulty, historyUci)
            val elapsed = System.currentTimeMillis() - startMs
            // Brief natural cadence so move feels thoughtful, never jarring
            if (elapsed < 340L) delay(340L - elapsed)
            _uiState.update { it.copy(isAiThinking = false) }
            if (chosen != null && isActive && _uiState.value.outcome == null && !_uiState.value.isPaused) {
                executeMove(chosen)
            }
        }
    }

    fun undoMove() {
        val state = _uiState.value
        if (moveHistory.isEmpty()) return
        soundEngine.playButtonTap()
        aiJob?.cancel()

        // In Computer mode, undo back to player's turn (2 plies if AI already responded)
        val steps = if (state.mode == GameMode.COMPUTER &&
            state.position.sideToMove == state.playerColor &&
            moveHistory.size >= 2
        ) 2 else 1

        repeat(steps.coerceAtMost(moveHistory.size)) {
            val popped = moveHistory.removeAt(moveHistory.lastIndex)
            redoMoves.add(popped.move)
            if (positionStack.size > 1) positionStack.removeAt(positionStack.lastIndex)
            if (keyHistory.size > 1) keyHistory.removeAt(keyHistory.lastIndex)
        }

        val restoredPos = positionStack.last()
        val inCheckSq = if (ChessEngine.isInCheck(restoredPos, restoredPos.sideToMove)) {
            restoredPos.kingSquare(restoredPos.sideToMove)
        } else null
        val (capW, capB, adv) = computeCaptures(restoredPos)
        matchSavedToHistory = false

        _uiState.update {
            it.copy(
                position = restoredPos,
                moveRecords = moveHistory.toList(),
                canUndo = moveHistory.isNotEmpty(),
                canRedo = redoMoves.isNotEmpty(),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                hintMove = null,
                isAiThinking = false,
                outcome = null,
                inCheckKingSq = inCheckSq,
                capturedByWhite = capW,
                capturedByBlack = capB,
                materialAdvantageWhite = adv,
                statusMessage = null
            )
        }

        viewModelScope.launch { persistActiveGame() }
    }

    fun redoMove() {
        val state = _uiState.value
        if (redoMoves.isEmpty() || state.isAiThinking || state.outcome != null) return
        soundEngine.playButtonTap()
        val moveToRedo = redoMoves.removeAt(redoMoves.lastIndex)
        executeMove(moveToRedo, clearRedo = false)
    }

    fun requestHint() {
        val state = _uiState.value
        if (state.outcome != null || state.isAiThinking || state.isPaused) return
        soundEngine.playButtonTap()
        viewModelScope.launch {
            _uiState.update { it.copy(isAiThinking = true) }
            val hint = ChessAiEngine.findHintMove(positionStack.last(), moveHistory.map { it.move.uci() })
            _uiState.update {
                it.copy(
                    isAiThinking = false,
                    hintMove = hint,
                    selectedSquare = hint?.from,
                    legalMovesForSelected = if (hint != null) ChessEngine.legalMovesFrom(positionStack.last(), hint.from) else emptyList()
                )
            }
        }
    }

    fun flipBoard() {
        soundEngine.playButtonTap()
        _uiState.update { it.copy(flipped = !it.flipped) }
    }

    fun resetCamera() {
        soundEngine.playButtonTap()
        _uiState.update { it.copy(cameraResetSignal = it.cameraResetSignal + 1) }
    }

    fun togglePause() {
        soundEngine.playButtonTap()
        _uiState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun toggleSoundQuick() {
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(soundEnabled = !it.soundEnabled) }
        }
    }

    fun toggleMovesSheet(show: Boolean) {
        _uiState.update { it.copy(showMovesSheet = show) }
    }

    fun showResignConfirm(show: Boolean) {
        _uiState.update { it.copy(showResignDialog = show) }
    }

    fun confirmResign() {
        val state = _uiState.value
        if (state.outcome != null) return
        aiJob?.cancel()
        val winner = if (state.mode == GameMode.COMPUTER) {
            state.playerColor.opposite()
        } else {
            state.position.sideToMove.opposite()
        }
        val outcome = GameOutcome(GameEndReason.Resignation(winner), winner)
        soundEngine.playDraw()
        _uiState.update { it.copy(showResignDialog = false, outcome = outcome, isAiThinking = false) }
        handleGameEnded(outcome)
    }

    fun showRestartConfirm(show: Boolean) {
        _uiState.update { it.copy(showRestartDialog = show) }
    }

    fun restartMatch() {
        val state = _uiState.value
        startNewGame(state.mode, state.playerColor, state.difficulty, state.clockOption)
    }

    fun offerDraw() {
        val state = _uiState.value
        if (state.outcome != null || state.isAiThinking) return
        soundEngine.playButtonTap()
        if (state.mode == GameMode.LOCAL_TWO_PLAYER) {
            _uiState.update { it.copy(showDrawOfferDialog = true) }
        } else {
            val strings = Localization.of(settings.value.language)
            val evalForAi = ChessAiEngine.evaluate(positionStack.last()) *
                if (positionStack.last().sideToMove == state.playerColor) -1 else 1
            if (evalForAi <= -90 || (moveHistory.size >= 40 && kotlin.math.abs(evalForAi) < 35)) {
                val outcome = GameOutcome(GameEndReason.DrawAgreed, null)
                soundEngine.playDraw()
                _uiState.update { it.copy(outcome = outcome, statusMessage = strings.aiAcceptedDraw) }
                handleGameEnded(outcome)
            } else {
                _uiState.update { it.copy(statusMessage = strings.aiDeclinedDraw) }
            }
        }
    }

    fun respondDrawOffer(accept: Boolean) {
        _uiState.update { it.copy(showDrawOfferDialog = false) }
        if (accept) {
            val outcome = GameOutcome(GameEndReason.DrawAgreed, null)
            soundEngine.playDraw()
            _uiState.update { it.copy(outcome = outcome) }
            handleGameEnded(outcome)
        }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun onLowPerformanceDetected() {
        val strings = Localization.of(settings.value.language)
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(renderMode = RenderMode.MODE_2D) }
        }
        _uiState.update { it.copy(statusMessage = strings.lowFpsFallbackNotice) }
    }

    // Settings updaters
    fun setRenderMode(mode: RenderMode) = updateSetting { it.copy(renderMode = mode) }
    fun setBoardTheme(theme: BoardTheme) = updateSetting { it.copy(boardTheme = theme) }
    fun setPieceTheme(theme: PieceTheme) = updateSetting { it.copy(pieceTheme = theme) }
    fun setSoundEnabled(enabled: Boolean) = updateSetting { it.copy(soundEnabled = enabled) }
    fun setMusicEnabled(enabled: Boolean) = updateSetting { it.copy(musicEnabled = enabled) }
    fun setAnimationsEnabled(enabled: Boolean) = updateSetting { it.copy(animationsEnabled = enabled) }
    fun setCameraPreset(preset: CameraPreset) = updateSetting { it.copy(cameraPreset = preset) }
    fun setAutoRotate2P(enabled: Boolean) = updateSetting { it.copy(autoRotateTwoPlayer = enabled) }
    fun setLegalHighlights(enabled: Boolean) = updateSetting { it.copy(showLegalHighlights = enabled) }
    fun setShowCoordinates(enabled: Boolean) = updateSetting { it.copy(showCoordinates = enabled) }
    fun setDifficulty(difficulty: Difficulty) = updateSetting { it.copy(difficulty = difficulty) }
    fun setLanguage(lang: com.example.chess.AppLanguage) = updateSetting { it.copy(language = lang) }

    fun clearHistory() {
        viewModelScope.launch { chessRepo.clearHistory() }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { chessRepo.deleteHistoryItem(id) }
    }

    private fun updateSetting(block: (GameSettings) -> GameSettings) {
        soundEngine.playButtonTap()
        viewModelScope.launch { settingsRepo.updateSettings(block) }
    }

    private fun startClockLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var subTick = 0
            while (isActive) {
                delay(250L)
                val state = _uiState.value
                if (state.currentScreen != AppScreen.GAME || state.isPaused || state.outcome != null) continue

                subTick = (subTick + 1) % 4
                val tickSec = if (subTick == 0) 1L else 0L

                if (state.clockOption == ChessClockOption.NONE) {
                    if (tickSec > 0L) _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
                    continue
                }

                val isWhiteTurn = state.position.sideToMove == PieceColor.WHITE
                val newW = if (isWhiteTurn) (state.whiteTimeMs - 250L).coerceAtLeast(0L) else state.whiteTimeMs
                val newB = if (!isWhiteTurn) (state.blackTimeMs - 250L).coerceAtLeast(0L) else state.blackTimeMs

                if (newW == 0L || newB == 0L) {
                    val winner = if (newW == 0L) PieceColor.BLACK else PieceColor.WHITE
                    val outcome = GameOutcome(GameEndReason.Timeout(winner), winner)
                    soundEngine.playCheckmate()
                    _uiState.update {
                        it.copy(whiteTimeMs = newW, blackTimeMs = newB, outcome = outcome, isAiThinking = false)
                    }
                    handleGameEnded(outcome)
                } else {
                    _uiState.update {
                        it.copy(
                            whiteTimeMs = newW,
                            blackTimeMs = newB,
                            elapsedSeconds = it.elapsedSeconds + tickSec
                        )
                    }
                }
            }
        }
    }

    private fun handleGameEnded(outcome: GameOutcome) {
        aiJob?.cancel()
        if (matchSavedToHistory) return
        matchSavedToHistory = true

        val state = _uiState.value
        val strings = Localization.of(settings.value.language)
        val winnerLabel = when (outcome.winner) {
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
        val pgn = moveHistory.chunked(2).mapIndexed { idx, pair ->
            val w = pair[0].san
            val b = pair.getOrNull(1)?.san ?: ""
            "${idx + 1}. $w $b".trim()
        }.joinToString(" ")

        viewModelScope.launch {
            chessRepo.saveFinishedGame(
                GameHistoryEntity(
                    modeName = state.mode.name,
                    difficultyName = state.difficulty.name,
                    winnerText = winnerLabel,
                    resultReason = reasonText,
                    totalMoves = (moveHistory.size + 1) / 2,
                    durationSeconds = state.elapsedSeconds,
                    finalFen = ChessEngine.toFen(positionStack.last()),
                    pgnMoves = pgn
                )
            )
            chessRepo.clearActiveGame()
        }
    }

    private suspend fun persistActiveGame() {
        val state = _uiState.value
        if (state.outcome != null) {
            chessRepo.clearActiveGame()
            return
        }
        chessRepo.saveActiveGame(
            SavedGameEntity(
                slotId = 1,
                fen = ChessEngine.toFen(positionStack.last()),
                modeName = state.mode.name,
                difficultyName = state.difficulty.name,
                playerColorName = state.playerColor.name,
                clockOptionName = state.clockOption.name,
                whiteTimeMs = state.whiteTimeMs,
                blackTimeMs = state.blackTimeMs,
                elapsedSeconds = state.elapsedSeconds,
                moveHistoryUci = moveHistory.joinToString(" ") { it.move.uci() },
                moveHistorySan = moveHistory.joinToString(" ") { it.san },
                flipped = state.flipped
            )
        )
    }

    private fun computeCaptures(pos: ChessPosition): Triple<List<PieceType>, List<PieceType>, Int> {
        val startWhite = mutableMapOf(
            PieceType.PAWN to 8, PieceType.KNIGHT to 2, PieceType.BISHOP to 2,
            PieceType.ROOK to 2, PieceType.QUEEN to 1
        )
        val startBlack = startWhite.toMutableMap()
        var whiteMat = 0
        var blackMat = 0

        for (sq in 0..63) {
            val p = pos.pieceAt(sq) ?: continue
            if (p.type == PieceType.KING) continue
            val valPts = when (p.type) {
                PieceType.PAWN -> 1; PieceType.KNIGHT -> 3; PieceType.BISHOP -> 3
                PieceType.ROOK -> 5; PieceType.QUEEN -> 9; else -> 0
            }
            if (p.color == PieceColor.WHITE) {
                whiteMat += valPts
                startWhite[p.type] = (startWhite[p.type] ?: 0) - 1
            } else {
                blackMat += valPts
                startBlack[p.type] = (startBlack[p.type] ?: 0) - 1
            }
        }

        val order = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT, PieceType.PAWN)
        val capturedByWhite = mutableListOf<PieceType>()
        val capturedByBlack = mutableListOf<PieceType>()
        for (t in order) {
            repeat((startBlack[t] ?: 0).coerceAtLeast(0)) { capturedByWhite.add(t) }
            repeat((startWhite[t] ?: 0).coerceAtLeast(0)) { capturedByBlack.add(t) }
        }
        return Triple(capturedByWhite, capturedByBlack, whiteMat - blackMat)
    }
}
