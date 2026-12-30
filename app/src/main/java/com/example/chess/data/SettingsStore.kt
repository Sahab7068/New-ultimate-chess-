package com.example.chess.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.chessSettingsDataStore by preferencesDataStore(name = "chess_settings")

enum class AppLanguage { ENGLISH, HINDI }
enum class GraphicsQuality { LOW, MEDIUM, HIGH }
enum class PieceRenderStyle { HOLOGRAPHIC_HUMANOID, CLASSIC_ROYAL }

data class GameSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val kidsMode: Boolean = false,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val voiceGuidanceEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.4f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val is3DMode: Boolean = true,
    val cameraSensitivity: Float = 1.0f,
    val animationSpeed: Float = 1.0f,
    val selectedThemeId: String = "medieval_courtyard",
    val pieceStyle: PieceRenderStyle = PieceRenderStyle.HOLOGRAPHIC_HUMANOID,
    val showLegalMoves: Boolean = true,
    val showCoordinates: Boolean = true,
    val leftHandedControls: Boolean = false,
    val batterySavingMode: Boolean = false,
    val highContrastMode: Boolean = false,
    val ageGroupIndex: Int = 4, // 0: 3-5, 1: 6-8, 2: 9-12, 3: 13-15, 4: 16+
    val parentalLockEnabled: Boolean = false
) {
    val isHindi: Boolean get() = language == AppLanguage.HINDI
}

class SettingsStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val KIDS_MODE = booleanPreferencesKey("kids_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val MUSIC_VOL = floatPreferencesKey("music_vol")
        val GRAPHICS = stringPreferencesKey("graphics_quality")
        val MODE_3D = booleanPreferencesKey("mode_3d")
        val CAM_SENS = floatPreferencesKey("camera_sensitivity")
        val ANIM_SPEED = floatPreferencesKey("animation_speed")
        val THEME_ID = stringPreferencesKey("theme_id")
        val PIECE_STYLE = stringPreferencesKey("piece_style")
        val LEGAL_MOVES = booleanPreferencesKey("show_legal_moves")
        val COORDINATES = booleanPreferencesKey("show_coordinates")
        val LEFT_HANDED = booleanPreferencesKey("left_handed")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val AGE_GROUP = intPreferencesKey("age_group")
        val PARENTAL_LOCK = booleanPreferencesKey("parental_lock")
    }

    val settingsFlow: Flow<GameSettings> = context.chessSettingsDataStore.data.map { p ->
        GameSettings(
            language = if (p[Keys.LANGUAGE] == "HINDI") AppLanguage.HINDI else AppLanguage.ENGLISH,
            kidsMode = p[Keys.KIDS_MODE] ?: false,
            soundEnabled = p[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = p[Keys.MUSIC_ENABLED] ?: true,
            voiceGuidanceEnabled = p[Keys.VOICE_ENABLED] ?: false,
            vibrationEnabled = p[Keys.VIBRATION_ENABLED] ?: true,
            sfxVolume = p[Keys.SFX_VOL] ?: 0.85f,
            musicVolume = p[Keys.MUSIC_VOL] ?: 0.4f,
            graphicsQuality = runCatching {
                GraphicsQuality.valueOf(p[Keys.GRAPHICS] ?: "HIGH")
            }.getOrDefault(GraphicsQuality.HIGH),
            is3DMode = p[Keys.MODE_3D] ?: true,
            cameraSensitivity = p[Keys.CAM_SENS] ?: 1.0f,
            animationSpeed = p[Keys.ANIM_SPEED] ?: 1.0f,
            selectedThemeId = p[Keys.THEME_ID] ?: "medieval_courtyard",
            pieceStyle = runCatching {
                PieceRenderStyle.valueOf(p[Keys.PIECE_STYLE] ?: "HOLOGRAPHIC_HUMANOID")
            }.getOrDefault(PieceRenderStyle.HOLOGRAPHIC_HUMANOID),
            showLegalMoves = p[Keys.LEGAL_MOVES] ?: true,
            showCoordinates = p[Keys.COORDINATES] ?: true,
            leftHandedControls = p[Keys.LEFT_HANDED] ?: false,
            batterySavingMode = p[Keys.BATTERY_SAVER] ?: false,
            highContrastMode = p[Keys.HIGH_CONTRAST] ?: false,
            ageGroupIndex = p[Keys.AGE_GROUP] ?: 4,
            parentalLockEnabled = p[Keys.PARENTAL_LOCK] ?: false
        )
    }

    suspend fun update(transform: (GameSettings) -> GameSettings) {
        context.chessSettingsDataStore.edit { p ->
            val current = GameSettings(
                language = if (p[Keys.LANGUAGE] == "HINDI") AppLanguage.HINDI else AppLanguage.ENGLISH,
                kidsMode = p[Keys.KIDS_MODE] ?: false,
                soundEnabled = p[Keys.SOUND_ENABLED] ?: true,
                musicEnabled = p[Keys.MUSIC_ENABLED] ?: true,
                voiceGuidanceEnabled = p[Keys.VOICE_ENABLED] ?: false,
                vibrationEnabled = p[Keys.VIBRATION_ENABLED] ?: true,
                sfxVolume = p[Keys.SFX_VOL] ?: 0.85f,
                musicVolume = p[Keys.MUSIC_VOL] ?: 0.4f,
                graphicsQuality = runCatching { GraphicsQuality.valueOf(p[Keys.GRAPHICS] ?: "HIGH") }
                    .getOrDefault(GraphicsQuality.HIGH),
                is3DMode = p[Keys.MODE_3D] ?: true,
                cameraSensitivity = p[Keys.CAM_SENS] ?: 1.0f,
                animationSpeed = p[Keys.ANIM_SPEED] ?: 1.0f,
                selectedThemeId = p[Keys.THEME_ID] ?: "medieval_courtyard",
                pieceStyle = runCatching {
                    PieceRenderStyle.valueOf(p[Keys.PIECE_STYLE] ?: "HOLOGRAPHIC_HUMANOID")
                }.getOrDefault(PieceRenderStyle.HOLOGRAPHIC_HUMANOID),
                showLegalMoves = p[Keys.LEGAL_MOVES] ?: true,
                showCoordinates = p[Keys.COORDINATES] ?: true,
                leftHandedControls = p[Keys.LEFT_HANDED] ?: false,
                batterySavingMode = p[Keys.BATTERY_SAVER] ?: false,
                highContrastMode = p[Keys.HIGH_CONTRAST] ?: false,
                ageGroupIndex = p[Keys.AGE_GROUP] ?: 4,
                parentalLockEnabled = p[Keys.PARENTAL_LOCK] ?: false
            )
            val next = transform(current)
            p[Keys.LANGUAGE] = next.language.name
            p[Keys.KIDS_MODE] = next.kidsMode
            p[Keys.SOUND_ENABLED] = next.soundEnabled
            p[Keys.MUSIC_ENABLED] = next.musicEnabled
            p[Keys.VOICE_ENABLED] = next.voiceGuidanceEnabled
            p[Keys.VIBRATION_ENABLED] = next.vibrationEnabled
            p[Keys.SFX_VOL] = next.sfxVolume
            p[Keys.MUSIC_VOL] = next.musicVolume
            p[Keys.GRAPHICS] = next.graphicsQuality.name
            p[Keys.MODE_3D] = next.is3DMode
            p[Keys.CAM_SENS] = next.cameraSensitivity
            p[Keys.ANIM_SPEED] = next.animationSpeed
            p[Keys.THEME_ID] = next.selectedThemeId
            p[Keys.PIECE_STYLE] = next.pieceStyle.name
            p[Keys.LEGAL_MOVES] = next.showLegalMoves
            p[Keys.COORDINATES] = next.showCoordinates
            p[Keys.LEFT_HANDED] = next.leftHandedControls
            p[Keys.BATTERY_SAVER] = next.batterySavingMode
            p[Keys.HIGH_CONTRAST] = next.highContrastMode
            p[Keys.AGE_GROUP] = next.ageGroupIndex
            p[Keys.PARENTAL_LOCK] = next.parentalLockEnabled
        }
    }
}
