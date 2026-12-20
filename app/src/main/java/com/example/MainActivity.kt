package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.chess.AppLanguage
import com.example.chess.GameMode
import com.example.chess.Localization
import com.example.ui.AppScreen
import com.example.ui.ChessViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.DifficultyScreen
import com.example.ui.screens.GameHistoryScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MatchSetupDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MauryaChessTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ChessViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MauryaChessTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val history by viewModel.history.collectAsStateWithLifecycle()
                val savedGame by viewModel.savedGame.collectAsStateWithLifecycle()
                val strings = Localization.of(settings.language)

                Crossfade(
                    targetState = state.currentScreen,
                    animationSpec = tween(260),
                    label = "screen_transition"
                ) { screen ->
                    when (screen) {
                        AppScreen.SPLASH -> SplashScreen(strings = strings)

                        AppScreen.MENU -> MainMenuScreen(
                            strings = strings,
                            settings = settings,
                            savedGame = savedGame,
                            onPlayComputer = { viewModel.openSetupDialog(GameMode.COMPUTER) },
                            onPlayLocal2P = { viewModel.openSetupDialog(GameMode.LOCAL_TWO_PLAYER) },
                            onResumeGame = { viewModel.resumeSavedGame() },
                            onNavigate = { viewModel.navigateTo(it) },
                            onToggleLanguage = {
                                val next = if (settings.language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
                                viewModel.setLanguage(next)
                            }
                        )

                        AppScreen.GAME -> GameScreen(
                            state = state,
                            settings = settings,
                            strings = strings,
                            onSquareTap = viewModel::onSquareTap,
                            onUndo = viewModel::undoMove,
                            onRedo = viewModel::redoMove,
                            onHint = viewModel::requestHint,
                            onFlip = viewModel::flipBoard,
                            onResetCamera = viewModel::resetCamera,
                            onPause = viewModel::togglePause,
                            onToggleSound = viewModel::toggleSoundQuick,
                            onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                            onToggleMovesSheet = viewModel::toggleMovesSheet,
                            onRequestResign = { viewModel.showResignConfirm(true) },
                            onConfirmResign = viewModel::confirmResign,
                            onDismissResign = { viewModel.showResignConfirm(false) },
                            onRequestRestart = { viewModel.showRestartConfirm(true) },
                            onConfirmRestart = viewModel::restartMatch,
                            onDismissRestart = { viewModel.showRestartConfirm(false) },
                            onOfferDraw = viewModel::offerDraw,
                            onRespondDraw = viewModel::respondDrawOffer,
                            onPromote = viewModel::confirmPromotion,
                            onCancelPromote = viewModel::cancelPromotion,
                            onLowPerformanceDetected = viewModel::onLowPerformanceDetected,
                            onPlayAgain = viewModel::restartMatch,
                            onBackToMenu = viewModel::navigateBack,
                            onDismissStatus = viewModel::dismissStatusMessage
                        )

                        AppScreen.DIFFICULTY -> DifficultyScreen(
                            strings = strings,
                            selectedDifficulty = settings.difficulty,
                            onSelect = viewModel::setDifficulty,
                            onStartWithSelected = { diff ->
                                viewModel.startNewGame(mode = GameMode.COMPUTER, difficulty = diff)
                            },
                            onBack = viewModel::navigateBack
                        )

                        AppScreen.HISTORY -> GameHistoryScreen(
                            strings = strings,
                            history = history,
                            onDeleteItem = viewModel::deleteHistoryItem,
                            onClearAll = viewModel::clearHistory,
                            onBack = viewModel::navigateBack
                        )

                        AppScreen.SETTINGS -> SettingsScreen(
                            strings = strings,
                            settings = settings,
                            onRenderMode = viewModel::setRenderMode,
                            onBoardTheme = viewModel::setBoardTheme,
                            onPieceTheme = viewModel::setPieceTheme,
                            onSound = viewModel::setSoundEnabled,
                            onMusic = viewModel::setMusicEnabled,
                            onAnimations = viewModel::setAnimationsEnabled,
                            onCameraPreset = viewModel::setCameraPreset,
                            onAutoRotate2P = viewModel::setAutoRotate2P,
                            onLegalHighlights = viewModel::setLegalHighlights,
                            onCoordinates = viewModel::setShowCoordinates,
                            onDifficulty = viewModel::setDifficulty,
                            onLanguage = viewModel::setLanguage,
                            onBack = viewModel::navigateBack
                        )

                        AppScreen.HOW_TO_PLAY -> HowToPlayScreen(
                            strings = strings,
                            onBack = viewModel::navigateBack
                        )

                        AppScreen.ABOUT -> AboutScreen(
                            strings = strings,
                            onBack = viewModel::navigateBack
                        )
                    }
                }

                if (state.showSetupDialog) {
                    MatchSetupDialog(
                        mode = state.pendingSetupMode,
                        strings = strings,
                        defaultDifficulty = settings.difficulty,
                        onDismiss = viewModel::dismissSetupDialog,
                        onStart = { color, diff, clock ->
                            viewModel.startNewGame(
                                mode = state.pendingSetupMode,
                                playerColor = color,
                                difficulty = diff,
                                clockOption = clock
                            )
                        }
                    )
                }
            }
        }
    }
}
