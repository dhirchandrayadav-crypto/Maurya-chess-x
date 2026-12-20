package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.AppLanguage
import com.example.chess.AppStrings
import com.example.chess.BoardTheme
import com.example.chess.CameraPreset
import com.example.chess.ChessClockOption
import com.example.chess.Difficulty
import com.example.chess.GameMode
import com.example.chess.GameSettings
import com.example.chess.PieceColor
import com.example.chess.PieceTheme
import com.example.chess.RenderMode
import com.example.data.GameHistoryEntity
import com.example.data.SavedGameEntity
import com.example.ui.AppScreen
import com.example.ui.components.GoldDivider
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxurySubTopBar
import com.example.ui.components.ObsidianMenuButton
import com.example.ui.components.ObsidianSectionCard
import com.example.ui.components.formatDuration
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SplashScreen(strings: AppStrings) {
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        scale.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF241B0B), ObsidianBlack),
                    radius = 900f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .alpha(alpha.value)
                .scale(scale.value)
                .padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .clip(CircleShape)
                    .border(2.dp, GoldPrimary.copy(alpha = 0.65f), CircleShape)
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_maurya_king_fg_1797746520129),
                    contentDescription = strings.appTitle,
                    modifier = Modifier.size(120.dp),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.displayMedium,
                color = GoldBright,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            GoldDivider(modifier = Modifier.width(180.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.tagline,
                style = MaterialTheme.typography.labelLarge,
                color = GoldMuted,
                letterSpacing = 3.sp
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    strings: AppStrings,
    settings: GameSettings,
    savedGame: SavedGameEntity?,
    onPlayComputer: () -> Unit,
    onPlayLocal2P: () -> Unit,
    onResumeGame: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onToggleLanguage: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Dramatic luxury chess art backdrop
        Image(
            painter = painterResource(id = R.drawable.img_menu_backdrop_1797746519692),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        // Rich vignette gradient so menu text stays razor-sharp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ObsidianBlack.copy(alpha = 0.92f),
                            0.36f to ObsidianBlack.copy(alpha = 0.72f),
                            0.72f to ObsidianBlack.copy(alpha = 0.88f),
                            1.0f to ObsidianBlack.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with subtle language pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                    onClick = onToggleLanguage,
                    modifier = Modifier.testTag("language_quick_toggle")
                ) {
                    Text(
                        text = if (settings.language == AppLanguage.ENGLISH) "EN / हिं" else "हिं / EN",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldBright,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Royal King Emblem + Title
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, GoldPrimary.copy(alpha = 0.75f), CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_maurya_king_fg_1797746520129),
                    contentDescription = strings.appTitle,
                    modifier = Modifier.size(70.dp),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                color = GoldBright,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.tagline,
                style = MaterialTheme.typography.labelLarge,
                color = IvoryMuted,
                letterSpacing = 2.8.sp
            )
            Spacer(Modifier.height(14.dp))
            GoldDivider(modifier = Modifier.width(220.dp))
            Spacer(Modifier.height(22.dp))

            // Optional Resume Match Banner when a saved offline game exists
            if (savedGame != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GoldPrimary.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, GoldBright.copy(alpha = 0.75f)),
                    onClick = onResumeGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_game_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = GoldBright)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.resumeGame,
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatDuration(savedGame.elapsedSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryMuted
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // All 7 requested main menu buttons
            GoldPrimaryButton(
                text = strings.playVsComputer,
                icon = Icons.Filled.Computer,
                testTag = "menu_play_computer",
                onClick = onPlayComputer
            )
            Spacer(Modifier.height(10.dp))
            ObsidianMenuButton(
                text = strings.localTwoPlayer,
                icon = Icons.Filled.Group,
                testTag = "menu_local_two_player",
                onClick = onPlayLocal2P
            )
            Spacer(Modifier.height(10.dp))
            ObsidianMenuButton(
                text = strings.difficulty,
                icon = Icons.Filled.Tune,
                trailingBadge = strings.difficultyName(settings.difficulty),
                testTag = "menu_difficulty",
                onClick = { onNavigate(AppScreen.DIFFICULTY) }
            )
            Spacer(Modifier.height(10.dp))
            ObsidianMenuButton(
                text = strings.gameHistory,
                icon = Icons.Filled.History,
                testTag = "menu_history",
                onClick = { onNavigate(AppScreen.HISTORY) }
            )
            Spacer(Modifier.height(10.dp))
            ObsidianMenuButton(
                text = strings.settings,
                icon = Icons.Filled.Settings,
                trailingBadge = if (settings.renderMode == RenderMode.MODE_3D) "3D" else "2D",
                testTag = "menu_settings",
                onClick = { onNavigate(AppScreen.SETTINGS) }
            )
            Spacer(Modifier.height(10.dp))
            ObsidianMenuButton(
                text = strings.howToPlay,
                icon = Icons.Filled.MenuBook,
                testTag = "menu_how_to_play",
                onClick = { onNavigate(AppScreen.HOW_TO_PLAY) }
            )
            Spacer(Modifier.height(10.dp))
            ObsidianMenuButton(
                text = strings.aboutTitle,
                icon = Icons.Filled.Info,
                testTag = "menu_about",
                onClick = { onNavigate(AppScreen.ABOUT) }
            )

            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchSetupDialog(
    mode: GameMode,
    strings: AppStrings,
    defaultDifficulty: Difficulty,
    onDismiss: () -> Unit,
    onStart: (PieceColor, Difficulty, ChessClockOption) -> Unit
) {
    var chosenColor by remember { mutableStateOf(PieceColor.WHITE) }
    var chosenDifficulty by remember { mutableStateOf(defaultDifficulty) }
    var chosenClock by remember { mutableStateOf(ChessClockOption.NONE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        titleContentColor = GoldBright,
        title = {
            Text(
                text = if (mode == GameMode.COMPUTER) strings.playVsComputer else strings.localTwoPlayer,
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (mode == GameMode.COMPUTER) {
                    Text(strings.chooseSide, style = MaterialTheme.typography.labelLarge, color = IvoryMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = chosenColor == PieceColor.WHITE,
                            onClick = { chosenColor = PieceColor.WHITE },
                            label = { Text("♔ ${strings.white}") },
                            modifier = Modifier.weight(1f).testTag("setup_color_white"),
                            colors = mauryaChipColors()
                        )
                        FilterChip(
                            selected = chosenColor == PieceColor.BLACK,
                            onClick = { chosenColor = PieceColor.BLACK },
                            label = { Text("♚ ${strings.black}") },
                            modifier = Modifier.weight(1f).testTag("setup_color_black"),
                            colors = mauryaChipColors()
                        )
                    }

                    Text(strings.difficulty, style = MaterialTheme.typography.labelLarge, color = IvoryMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Difficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = chosenDifficulty == diff,
                                onClick = { chosenDifficulty = diff },
                                label = { Text(strings.difficultyName(diff)) },
                                colors = mauryaChipColors()
                            )
                        }
                    }
                }

                Text(strings.chessClock, style = MaterialTheme.typography.labelLarge, color = IvoryMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChessClockOption.entries.forEach { opt ->
                        val label = if (opt == ChessClockOption.NONE) strings.noClock else "${opt.minutes}+${opt.incrementSeconds}"
                        FilterChip(
                            selected = chosenClock == opt,
                            onClick = { chosenClock = opt },
                            label = { Text(label) },
                            colors = mauryaChipColors()
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onStart(chosenColor, chosenDifficulty, chosenClock) },
                modifier = Modifier.testTag("setup_start_button")
            ) {
                Text(strings.startGame, color = GoldBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = IvoryMuted)
            }
        }
    )
}

@Composable
fun DifficultyScreen(
    strings: AppStrings,
    selectedDifficulty: Difficulty,
    onSelect: (Difficulty) -> Unit,
    onStartWithSelected: (Difficulty) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LuxurySubTopBar(title = strings.difficulty, backContentDescription = strings.back, onBack = onBack)
        GoldDivider()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(Difficulty.entries) { diff ->
                val isSelected = diff == selectedDifficulty
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) GoldPrimary.copy(alpha = 0.14f) else ObsidianElevated,
                    border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, if (isSelected) GoldBright else ObsidianBorder),
                    onClick = { onSelect(diff) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("difficulty_card_${diff.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = strings.difficultyName(diff),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (isSelected) GoldBright else IvoryLight
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "~${diff.eloEstimate} Elo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldMuted
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.difficultyDesc(diff),
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryMuted
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = GoldBright)
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(10.dp))
                GoldPrimaryButton(
                    text = strings.startGame,
                    icon = Icons.Filled.PlayArrow,
                    testTag = "difficulty_play_button",
                    onClick = { onStartWithSelected(selectedDifficulty) }
                )
            }
        }
    }
}

@Composable
fun GameHistoryScreen(
    strings: AppStrings,
    history: List<GameHistoryEntity>,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LuxurySubTopBar(
            title = strings.gameHistory,
            backContentDescription = strings.back,
            onBack = onBack,
            trailing = {
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearAll, modifier = Modifier.testTag("clear_history_button")) {
                        Text(strings.clearHistory, color = GoldMuted)
                    }
                }
            }
        )
        GoldDivider()

        if (history.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = GoldPrimary.copy(alpha = 0.45f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(strings.noHistoryYet, style = MaterialTheme.typography.titleLarge, color = IvoryLight)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        strings.noHistoryTip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvorySubtle,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(history, key = { it.id }) { item ->
                    ObsidianSectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.winnerText} • ${item.resultReason}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GoldBright
                                    )
                                    Text(
                                        text = "${if (item.modeName == GameMode.COMPUTER.name) "${strings.computer} (${item.difficultyName})" else strings.localTwoPlayer} • ${dateFormat.format(Date(item.playedAtMs))}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IvorySubtle
                                    )
                                }
                                IconButton(onClick = { onDeleteItem(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = strings.clearHistory,
                                        tint = IvorySubtle
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text("${strings.totalMoves}: ${item.totalMoves}", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                                Text("${strings.duration}: ${formatDuration(item.durationSeconds)}", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                            }
                            if (item.pgnMoves.isNotBlank()) {
                                Text(
                                    text = item.pgnMoves,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IvorySubtle,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    strings: AppStrings,
    settings: GameSettings,
    onRenderMode: (RenderMode) -> Unit,
    onBoardTheme: (BoardTheme) -> Unit,
    onPieceTheme: (PieceTheme) -> Unit,
    onSound: (Boolean) -> Unit,
    onMusic: (Boolean) -> Unit,
    onAnimations: (Boolean) -> Unit,
    onCameraPreset: (CameraPreset) -> Unit,
    onAutoRotate2P: (Boolean) -> Unit,
    onLegalHighlights: (Boolean) -> Unit,
    onCoordinates: (Boolean) -> Unit,
    onDifficulty: (Difficulty) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LuxurySubTopBar(title = strings.settings, backContentDescription = strings.back, onBack = onBack)
        GoldDivider()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Graphics Mode (3D / 2D)
            ObsidianSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.graphicsMode, style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = settings.renderMode == RenderMode.MODE_3D,
                            onClick = { onRenderMode(RenderMode.MODE_3D) },
                            label = { Text(strings.mode3D) },
                            modifier = Modifier.weight(1f).testTag("settings_mode_3d"),
                            colors = mauryaChipColors()
                        )
                        FilterChip(
                            selected = settings.renderMode == RenderMode.MODE_2D,
                            onClick = { onRenderMode(RenderMode.MODE_2D) },
                            label = { Text(strings.mode2D) },
                            modifier = Modifier.weight(1f).testTag("settings_mode_2d"),
                            colors = mauryaChipColors()
                        )
                    }
                }
            }

            // Board Theme
            ObsidianSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.boardTheme, style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BoardTheme.entries.forEach { bt ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (settings.boardTheme == bt) GoldPrimary.copy(alpha = 0.2f) else ObsidianCard,
                                border = BorderStroke(if (settings.boardTheme == bt) 1.5.dp else 1.dp, if (settings.boardTheme == bt) GoldBright else ObsidianBorder),
                                onClick = { onBoardTheme(bt) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Color(bt.lightHex)))
                                    Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Color(bt.darkHex)))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.boardThemeName(bt), style = MaterialTheme.typography.bodyMedium, color = IvoryLight)
                                }
                            }
                        }
                    }
                }
            }

            // Piece Theme
            ObsidianSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.pieceTheme, style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PieceTheme.entries.forEach { pt ->
                            FilterChip(
                                selected = settings.pieceTheme == pt,
                                onClick = { onPieceTheme(pt) },
                                label = { Text(strings.pieceThemeName(pt)) },
                                colors = mauryaChipColors()
                            )
                        }
                    }
                }
            }

            // Camera Angle
            ObsidianSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.cameraPreset, style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CameraPreset.entries.forEach { cp ->
                            FilterChip(
                                selected = settings.cameraPreset == cp,
                                onClick = { onCameraPreset(cp) },
                                label = { Text(strings.cameraPresetName(cp)) },
                                colors = mauryaChipColors()
                            )
                        }
                    }
                }
            }

            // Difficulty & Language
            ObsidianSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.difficulty, style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Difficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = settings.difficulty == diff,
                                onClick = { onDifficulty(diff) },
                                label = { Text(strings.difficultyName(diff)) },
                                colors = mauryaChipColors()
                            )
                        }
                    }
                    GoldDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(strings.language, style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = settings.language == AppLanguage.ENGLISH,
                            onClick = { onLanguage(AppLanguage.ENGLISH) },
                            label = { Text("English") },
                            colors = mauryaChipColors()
                        )
                        FilterChip(
                            selected = settings.language == AppLanguage.HINDI,
                            onClick = { onLanguage(AppLanguage.HINDI) },
                            label = { Text("हिन्दी") },
                            colors = mauryaChipColors()
                        )
                    }
                }
            }

            // Toggles
            ObsidianSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsSwitchRow(strings.soundEffects, settings.soundEnabled, onSound)
                    SettingsSwitchRow(strings.backgroundMusic, settings.musicEnabled, onMusic)
                    SettingsSwitchRow(strings.animations, settings.animationsEnabled, onAnimations)
                    SettingsSwitchRow(strings.legalHighlights, settings.showLegalHighlights, onLegalHighlights)
                    SettingsSwitchRow(strings.coordinates, settings.showCoordinates, onCoordinates)
                    SettingsSwitchRow(strings.autoRotate2P, settings.autoRotateTwoPlayer, onAutoRotate2P)
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = IvoryLight, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = GoldBright,
                uncheckedThumbColor = IvoryMuted,
                uncheckedTrackColor = ObsidianCard
            )
        )
    }
}

@Composable
fun HowToPlayScreen(strings: AppStrings, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LuxurySubTopBar(title = strings.howToPlay, backContentDescription = strings.back, onBack = onBack)
        GoldDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(strings.rulesSections) { (heading, body) ->
                ObsidianSectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleLarge, color = GoldBright)
                        Text(body, style = MaterialTheme.typography.bodyLarge, color = IvoryMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(strings: AppStrings, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LuxurySubTopBar(title = strings.aboutTitle, backContentDescription = strings.back, onBack = onBack)
        GoldDivider()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .border(2.dp, GoldPrimary, CircleShape)
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_maurya_king_fg_1797746520129),
                    contentDescription = strings.appTitle,
                    modifier = Modifier.size(106.dp),
                    contentScale = ContentScale.Crop
                )
            }
            Text(strings.appTitle, style = MaterialTheme.typography.displayMedium, color = GoldBright)
            Text(strings.tagline, style = MaterialTheme.typography.labelLarge, color = GoldMuted, letterSpacing = 2.4.sp)
            Text("Version 1.0 • Native Android Edition", style = MaterialTheme.typography.labelMedium, color = IvorySubtle)
            ObsidianSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.aboutDesc, style = MaterialTheme.typography.bodyLarge, color = IvoryLight)
                    GoldDivider()
                    Text(strings.engineNote, style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                }
            }
        }
    }
}

@Composable
private fun mauryaChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ObsidianCard,
    labelColor = IvoryMuted,
    selectedContainerColor = GoldPrimary.copy(alpha = 0.25f),
    selectedLabelColor = GoldBright
)
