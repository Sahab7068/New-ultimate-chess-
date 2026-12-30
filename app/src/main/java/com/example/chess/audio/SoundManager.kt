package com.example.chess.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.chess.engine.PieceType
import java.io.IOException

enum class SoundEvent(val assetFileName: String, val isMusic: Boolean = false) {
    // Mapped directly to the 14 user-supplied MP3 files in assets/audio/
    UI_BUTTON_CLICK("sfx_eoe_popup.mp3"),
    PIECE_SELECT("sfx_eoe_popup.mp3"),
    PIECE_MOVE("sfx_conveyor_move.mp3"),
    PAWN_MOVE("sfx_conveyor_move.mp3"),
    ROOK_MOVE("sfx_conveyor_move.mp3"),
    QUEEN_MOVE("sfx_conveyor_move.mp3"),
    KING_MOVE("sfx_conveyor_move.mp3"),
    BISHOP_MOVE("sfx_conveyor_move.mp3"),
    KNIGHT_MOVE("sfx_dragon_happy.mp3"),
    CASTLE_MOVE("sfx_conveyor_move.mp3"),
    PIECE_CAPTURE("sfx_crack.mp3"),
    HEAVY_CAPTURE("sfx_heavy_crush.mp3"),
    // Optional custom override slots — automatically used if added to assets/audio/
    CAPTURE_PAWN("capture_pawn.mp3"),
    CAPTURE_KNIGHT("capture_knight.mp3"),
    CAPTURE_BISHOP("capture_bishop.mp3"),
    CAPTURE_ROOK("capture_rook.mp3"),
    CAPTURE_QUEEN("capture_queen.mp3"),
    CAPTURE_KING_SHOUT("capture_king_shout.mp3"),
    CHECK_ALERT("sfx_colour_bomb.mp3"),
    CHECKMATE("sfx_heavy_crush.mp3"),
    PAWN_PROMOTION("sfx_colour_bomb.mp3"),
    GAME_START("sfx_egg_open.mp3"),
    GAME_WIN("sfx_celebration.mp3"),
    WIN_SCREEN("sfx_arch_win.mp3"),
    GAME_LOSE("sfx_lose_retro.mp3"),
    GAME_OVER_VOICE("sfx_game_over_kid.mp3"),
    GAME_DRAW("sfx_sheep_bleating.mp3"),
    TIMER_WARNING("sfx_colour_bomb.mp3"),
    COUNTDOWN_TICK("sfx_eoe_popup.mp3"),
    LEVEL_COMPLETE("sfx_celebration.mp3"),
    REWARD_UNLOCK("sfx_egg_open.mp3"),
    STAR_REWARD("sfx_dragon_happy.mp3"),
    ACHIEVEMENT_UNLOCK("sfx_arch_win.mp3"),
    PUZZLE_SUCCESS("sfx_children_joy.mp3"),
    PUZZLE_WRONG("sfx_sheep_bleating.mp3"),
    GREAT_MOVE_CHEER("sfx_children_eww.mp3"),
    HINT_SOUND("sfx_egg_open.mp3"),
    ILLEGAL_MOVE("sfx_sheep_bleating.mp3"),

    // Optional future background music slots — skipped gracefully if file is not yet imported
    MENU_BACKGROUND_MUSIC("menu_background_music.mp3", isMusic = true),
    GAMEPLAY_BACKGROUND_MUSIC("gameplay_background_music.mp3", isMusic = true)
}

class SoundManager(private val context: Context) {
    private val tag = "SoundManager"
    private val loadedIds = mutableMapOf<String, Int>()
    private val lastPlayTimeMs = mutableMapOf<String, Long>()
    private val missingFiles = mutableSetOf<String>()

    private var soundPool: SoundPool? = null
    private var musicPlayer: MediaPlayer? = null
    private var captureCryPlayer: MediaPlayer? = null
    private var escapeSoundPlayer: MediaPlayer? = null
    private var activeMusicAsset: String? = null
    private var lastCryPlayTimeMs: Long = 0L
    private var lastEscapePlayTimeMs: Long = 0L
    private val mainHandler = Handler(Looper.getMainLooper())
    private var stopCryRunnable: Runnable? = null
    private var cryCompleteCallback: (() -> Unit)? = null

    companion object {
        const val AMMI_CRY_DURATION_MS = 6500L
    }

    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var musicVolume: Float = 0.4f
    private var isPaused: Boolean = false

    init {
        initSoundPool()
        preloadSfxAssets()
    }

    private fun initSoundPool() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()
    }

    private fun preloadSfxAssets() {
        val pool = soundPool ?: return
        val distinctFiles = SoundEvent.entries.filterNot { it.isMusic }.map { it.assetFileName }.distinct()
        val availableFiles = try {
            context.assets.list("audio")?.toSet() ?: emptySet()
        } catch (_: IOException) {
            emptySet()
        }

        for (fileName in distinctFiles) {
            if (fileName !in availableFiles) {
                missingFiles.add(fileName)
                continue
            }
            try {
                val afd = context.assets.openFd("audio/$fileName")
                val id = pool.load(afd, 1)
                loadedIds[fileName] = id
                afd.close()
            } catch (e: Exception) {
                missingFiles.add(fileName)
                Log.w(tag, "Unable to preload audio asset '$fileName': ${e.message}")
            }
        }
    }

    fun play(event: SoundEvent, volumeScale: Float = 1f, rate: Float = 1.0f) {
        if (event.isMusic) {
            startMusic(event)
            return
        }
        if (!soundEnabled || isPaused) return

        val fileName = event.assetFileName
        if (fileName in missingFiles) return

        // Avoid unwanted rapid overlapping bursts on identical SFX
        val now = System.currentTimeMillis()
        val last = lastPlayTimeMs[fileName] ?: 0L
        val cooldown = if (event == SoundEvent.UI_BUTTON_CLICK) 65L else 110L
        if (now - last < cooldown) return
        lastPlayTimeMs[fileName] = now

        val pool = soundPool ?: return
        val sampleId = loadedIds[fileName] ?: return
        val vol = (sfxVolume * volumeScale).coerceIn(0f, 1f)
        val clampedRate = rate.coerceIn(0.5f, 2.0f)
        pool.play(sampleId, vol, vol, 1, 0, clampedRate)
    }

    /**
     * Plays distinct sword/impact + scream/battle-cry audio depending on WHICH piece was captured
     * ("raja ka alag, rani ka alag, sena ka alag"). Uses user-supplied MP3 assets with layered
     * pitch/rate modulation, and automatically prefers custom capture_*.mp3 files if present.
     */
    fun playCaptureForPiece(capturedType: PieceType?, isCheck: Boolean = false, isCheckmate: Boolean = false) {
        if (!soundEnabled || isPaused) return
        val customEvent = when {
            isCheckmate || isCheck -> SoundEvent.CAPTURE_KING_SHOUT
            capturedType == PieceType.QUEEN -> SoundEvent.CAPTURE_QUEEN
            capturedType == PieceType.ROOK -> SoundEvent.CAPTURE_ROOK
            capturedType == PieceType.BISHOP -> SoundEvent.CAPTURE_BISHOP
            capturedType == PieceType.KNIGHT -> SoundEvent.CAPTURE_KNIGHT
            else -> SoundEvent.CAPTURE_PAWN
        }
        // Play user's custom override clip directly if imported
        if (customEvent.assetFileName !in missingFiles && customEvent.assetFileName in loadedIds) {
            play(customEvent, volumeScale = 1.0f, rate = 1.0f)
            return
        }

        // Layer existing user-supplied MP3 files for distinct strike + shout per piece class
        when {
            isCheckmate -> {
                playDirect("sfx_heavy_crush.mp3", 1.0f, 0.72f)
                playDirect("sfx_game_over_kid.mp3", 1.0f, 0.90f)
            }
            isCheck -> {
                playDirect("sfx_colour_bomb.mp3", 0.92f, 0.88f)
                playDirect("sfx_game_over_kid.mp3", 0.85f, 1.05f)
            }
            capturedType == PieceType.QUEEN -> {
                playDirect("sfx_heavy_crush.mp3", 1.0f, 1.02f)
                playDirect("sfx_children_eww.mp3", 0.98f, 0.86f)
            }
            capturedType == PieceType.ROOK -> {
                playDirect("sfx_heavy_crush.mp3", 0.98f, 0.82f)
                playDirect("sfx_colour_bomb.mp3", 0.80f, 0.76f)
            }
            capturedType == PieceType.BISHOP -> {
                playDirect("sfx_crack.mp3", 0.92f, 0.84f)
                playDirect("sfx_lose_retro.mp3", 0.88f, 1.12f)
            }
            capturedType == PieceType.KNIGHT -> {
                playDirect("sfx_crack.mp3", 0.95f, 0.96f)
                playDirect("sfx_sheep_bleating.mp3", 0.94f, 0.86f)
            }
            else -> {
                // Pawn (Sena / Soldier) sharp strike + higher-pitched soldier shout
                playDirect("sfx_crack.mp3", 0.90f, 1.18f)
                playDirect("sfx_children_eww.mp3", 0.82f, 1.24f)
            }
        }
    }

    /**
     * Plays the user's uploaded 'Ammi bacha le re!' scream clip when a piece is targeted
     * for capture or starts marching forward to cut an enemy piece. Uses MediaPlayer so the
     * full voice scream plays cleanly without SoundPool truncation, stopping at 6.5s right
     * before the unrelated music beat tail.
     *
     * Returns true if playback actually started (so the caller can wait for [onComplete]
     * before cutting the captured piece), or false if muted/paused/missing/cooldown-skipped.
     */
    fun playAmmiBachaLeCry(
        forceRestart: Boolean = false,
        onComplete: (() -> Unit)? = null
    ): Boolean {
        if (!soundEnabled || isPaused) return false
        val fileName = "sfx_ammi_bacha_le.mp3"
        val now = System.currentTimeMillis()
        if (!forceRestart && now - lastCryPlayTimeMs < 2600L) return false
        lastCryPlayTimeMs = now

        val available = try {
            context.assets.list("audio")?.toSet() ?: emptySet()
        } catch (_: IOException) {
            emptySet()
        }
        if (fileName !in available) {
            missingFiles.add(fileName)
            return false
        }

        stopEscapeSound()
        stopCaptureCry()
        cryCompleteCallback = onComplete
        try {
            val afd = context.assets.openFd("audio/$fileName")
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(sfxVolume.coerceIn(0f, 1f), sfxVolume.coerceIn(0f, 1f))
                setOnCompletionListener { player ->
                    val cb = if (captureCryPlayer === player) cryCompleteCallback else null
                    stopCryRunnable?.let { mainHandler.removeCallbacks(it) }
                    stopCryRunnable = null
                    try { player.release() } catch (_: Exception) {}
                    if (captureCryPlayer === player) {
                        captureCryPlayer = null
                        cryCompleteCallback = null
                    }
                    cb?.invoke()
                }
                prepare()
                start()
            }
            captureCryPlayer = mp
            val stopper = Runnable {
                val cb = cryCompleteCallback
                stopCaptureCry()
                cb?.invoke()
            }
            stopCryRunnable = stopper
            mainHandler.postDelayed(stopper, AMMI_CRY_DURATION_MS)
            return true
        } catch (e: Exception) {
            cryCompleteCallback = null
            Log.w(tag, "Could not play '$fileName': ${e.message}")
            return false
        }
    }

    /**
     * Plays 'gan-fat-gaya' reaction sound when a piece is targeted for capture and then
     * moved elsewhere (or backed off) without actually cutting it. Explicitly excluded
     * for King (Raja) and Queen (Rani).
     */
    fun playCaptureTargetEscaped(attackerType: PieceType?, victimType: PieceType?) {
        if (!soundEnabled || isPaused) return
        if (attackerType == PieceType.KING || attackerType == PieceType.QUEEN) return
        if (victimType == PieceType.KING || victimType == PieceType.QUEEN) return
        val fileName = "sfx_gan_fat_gaya.mp3"
        val now = System.currentTimeMillis()
        if (now - lastEscapePlayTimeMs < 750L) return
        lastEscapePlayTimeMs = now

        val available = try {
            context.assets.list("audio")?.toSet() ?: emptySet()
        } catch (_: IOException) {
            emptySet()
        }
        if (fileName !in available) {
            missingFiles.add(fileName)
            return
        }

        // Stop the unfinished capture scream so the escape reaction plays cleanly
        stopCaptureCry()
        stopEscapeSound()
        try {
            val afd = context.assets.openFd("audio/$fileName")
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(sfxVolume.coerceIn(0f, 1f), sfxVolume.coerceIn(0f, 1f))
                setOnCompletionListener { player ->
                    try { player.release() } catch (_: Exception) {}
                    if (escapeSoundPlayer === player) escapeSoundPlayer = null
                }
                prepare()
                start()
            }
            escapeSoundPlayer = mp
        } catch (e: Exception) {
            Log.w(tag, "Could not play '$fileName': ${e.message}")
        }
    }

    private fun stopCaptureCry() {
        stopCryRunnable?.let { mainHandler.removeCallbacks(it) }
        stopCryRunnable = null
        cryCompleteCallback = null
        try { captureCryPlayer?.stop() } catch (_: Exception) {}
        try { captureCryPlayer?.release() } catch (_: Exception) {}
        captureCryPlayer = null
    }

    private fun stopEscapeSound() {
        try { escapeSoundPlayer?.stop() } catch (_: Exception) {}
        try { escapeSoundPlayer?.release() } catch (_: Exception) {}
        escapeSoundPlayer = null
    }

    private fun playDirect(fileName: String, volumeScale: Float, rate: Float) {
        if (fileName in missingFiles) return
        val pool = soundPool ?: return
        val sampleId = loadedIds[fileName] ?: return
        val vol = (sfxVolume * volumeScale).coerceIn(0f, 1f)
        pool.play(sampleId, vol, vol, 2, 0, rate.coerceIn(0.5f, 2.0f))
    }

    fun vibrate(durationMs: Long = 28L, heavy: Boolean = false) {
        if (!vibrationEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(VibratorManager::class.java)
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (heavy) 210 else 110
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Silently ignore if vibrator unavailable
        }
    }

    fun startMusic(event: SoundEvent) {
        if (!event.isMusic) return
        val fileName = event.assetFileName
        if (!musicEnabled || isPaused) return
        if (activeMusicAsset == fileName && musicPlayer?.isPlaying == true) {
            musicPlayer?.setVolume(musicVolume, musicVolume)
            return
        }

        val available = try {
            context.assets.list("audio")?.toSet() ?: emptySet()
        } catch (_: IOException) {
            emptySet()
        }
        if (fileName !in available) {
            // Intentionally do not substitute random audio for missing music files
            missingFiles.add(fileName)
            return
        }

        stopMusic()
        try {
            val afd = context.assets.openFd("audio/$fileName")
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                setVolume(musicVolume, musicVolume)
                prepare()
                start()
            }
            musicPlayer = mp
            activeMusicAsset = fileName
        } catch (e: Exception) {
            Log.w(tag, "Could not start music '$fileName': ${e.message}")
        }
    }

    fun updateMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        musicPlayer?.setVolume(musicVolume, musicVolume)
    }

    fun stopMusic() {
        try {
            musicPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            musicPlayer?.release()
        } catch (_: Exception) {
        }
        musicPlayer = null
        activeMusicAsset = null
    }

    fun onPause() {
        isPaused = true
        try {
            soundPool?.autoPause()
            if (musicPlayer?.isPlaying == true) musicPlayer?.pause()
            stopCaptureCry()
            stopEscapeSound()
        } catch (_: Exception) {
        }
    }

    fun onResume() {
        isPaused = false
        try {
            soundPool?.autoResume()
            if (musicEnabled) musicPlayer?.start()
        } catch (_: Exception) {
        }
    }

    fun missingAssetList(): List<String> = missingFiles.sorted()

    fun loadedAssetCount(): Int = loadedIds.size

    fun release() {
        stopMusic()
        stopCaptureCry()
        stopEscapeSound()
        try {
            soundPool?.release()
        } catch (_: Exception) {
        }
        soundPool = null
        loadedIds.clear()
    }
}
