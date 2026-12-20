package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.chess.AppLanguage
import com.example.chess.BoardTheme
import com.example.chess.CameraPreset
import com.example.chess.Difficulty
import com.example.chess.GameSettings
import com.example.chess.PieceTheme
import com.example.chess.RenderMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "maurya_chess_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val RENDER_MODE = stringPreferencesKey("render_mode")
        val BOARD_THEME = stringPreferencesKey("board_theme")
        val PIECE_THEME = stringPreferencesKey("piece_theme")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val CAMERA_PRESET = stringPreferencesKey("camera_preset")
        val AUTO_ROTATE_2P = booleanPreferencesKey("auto_rotate_2p")
        val LEGAL_HIGHLIGHTS = booleanPreferencesKey("legal_highlights")
        val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val LANGUAGE = stringPreferencesKey("language")
    }

    val settingsFlow: Flow<GameSettings> = context.dataStore.data.map { prefs ->
        GameSettings(
            renderMode = safeEnum(prefs[Keys.RENDER_MODE], RenderMode.MODE_3D),
            boardTheme = safeEnum(prefs[Keys.BOARD_THEME], BoardTheme.ROYAL_WALNUT_MARBLE),
            pieceTheme = safeEnum(prefs[Keys.PIECE_THEME], PieceTheme.GOLD_OBSIDIAN),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: false,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            cameraPreset = safeEnum(prefs[Keys.CAMERA_PRESET], CameraPreset.ROYAL_ANGLE),
            autoRotateTwoPlayer = prefs[Keys.AUTO_ROTATE_2P] ?: false,
            showLegalHighlights = prefs[Keys.LEGAL_HIGHLIGHTS] ?: true,
            showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
            difficulty = safeEnum(prefs[Keys.DIFFICULTY], Difficulty.MEDIUM),
            language = safeEnum(prefs[Keys.LANGUAGE], AppLanguage.ENGLISH)
        )
    }

    suspend fun updateSettings(transform: (GameSettings) -> GameSettings) {
        context.dataStore.edit { prefs ->
            val current = GameSettings(
                renderMode = safeEnum(prefs[Keys.RENDER_MODE], RenderMode.MODE_3D),
                boardTheme = safeEnum(prefs[Keys.BOARD_THEME], BoardTheme.ROYAL_WALNUT_MARBLE),
                pieceTheme = safeEnum(prefs[Keys.PIECE_THEME], PieceTheme.GOLD_OBSIDIAN),
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: false,
                animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
                cameraPreset = safeEnum(prefs[Keys.CAMERA_PRESET], CameraPreset.ROYAL_ANGLE),
                autoRotateTwoPlayer = prefs[Keys.AUTO_ROTATE_2P] ?: false,
                showLegalHighlights = prefs[Keys.LEGAL_HIGHLIGHTS] ?: true,
                showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
                difficulty = safeEnum(prefs[Keys.DIFFICULTY], Difficulty.MEDIUM),
                language = safeEnum(prefs[Keys.LANGUAGE], AppLanguage.ENGLISH)
            )
            val updated = transform(current)
            prefs[Keys.RENDER_MODE] = updated.renderMode.name
            prefs[Keys.BOARD_THEME] = updated.boardTheme.name
            prefs[Keys.PIECE_THEME] = updated.pieceTheme.name
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.MUSIC_ENABLED] = updated.musicEnabled
            prefs[Keys.ANIMATIONS_ENABLED] = updated.animationsEnabled
            prefs[Keys.CAMERA_PRESET] = updated.cameraPreset.name
            prefs[Keys.AUTO_ROTATE_2P] = updated.autoRotateTwoPlayer
            prefs[Keys.LEGAL_HIGHLIGHTS] = updated.showLegalHighlights
            prefs[Keys.SHOW_COORDINATES] = updated.showCoordinates
            prefs[Keys.DIFFICULTY] = updated.difficulty.name
            prefs[Keys.LANGUAGE] = updated.language.name
        }
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String?, default: T): T {
        if (name == null) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}
