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

    private data class MemeClip(
        val fileName: String,
        val maxDurationMs: Long,
        val kidsSafe: Boolean
    )

    data class CaptureCryResult(
        val started: Boolean,
        val durationMs: Long
    )

    private var soundPool: SoundPool? = null
    private var musicPlayer: MediaPlayer? = null
    private var captureCryPlayer: MediaPlayer? = null
    private var escapeSoundPlayer: MediaPlayer? = null
    private var moveMemePlayer: MediaPlayer? = null
    private var activeMusicAsset: String? = null
    private var lastCryPlayTimeMs: Long = 0L
    private var lastEscapePlayTimeMs: Long = 0L
    private var captureCryIndex: Int = 0
    private var moveReactionIndex: Int = 0
    private var queenMoveIndex: Int = 0
    private var mantriCaptureCount: Int = 0
    private val mainHandler = Handler(Looper.getMainLooper())
    private var stopCryRunnable: Runnable? = null
    private var stopMoveMemeRunnable: Runnable? = null
    private var cryCompleteCallback: (() -> Unit)? = null

    private val captureChargePool = listOf(
        MemeClip("sfx_ammi_bacha_le.mp3", 6500L, kidsSafe = true),
        MemeClip("sfx_koun_hai_re.mp3", 1750L, kidsSafe = true),
        MemeClip("sfx_beta_rok_re.mp3", 6000L, kidsSafe = false),
        MemeClip("sfx_original_fah.mp3", 1970L, kidsSafe = true),
        MemeClip("sfx_baby_laughing.mp3", 4500L, kidsSafe = true),
        MemeClip("sfx_gan_fat_gaya.mp3", 2250L, kidsSafe = false),
        MemeClip("sfx_saluke_gadbad.mp3", 2620L, kidsSafe = true),
        MemeClip("sfx_maa_tari.mp3", 5800L, kidsSafe = false),
        MemeClip("sfx_raja_gujjar.mp3", 6000L, kidsSafe = false),
        MemeClip("sfx_matlab_alag_level.mp3", 1960L, kidsSafe = true),
        MemeClip("sfx_are_baap_re.mp3", 1750L, kidsSafe = true)
    )

    private val moveReactionPool = listOf(
        MemeClip("sfx_are_baap_re.mp3", 1750L, kidsSafe = true),
        MemeClip("sfx_koun_hai_re.mp3", 1750L, kidsSafe = true),
        MemeClip("sfx_original_fah.mp3", 1970L, kidsSafe = true),
        null, // keeps the classic piece move sound in the rotation for variety
        MemeClip("sfx_baby_laughing.mp3", 3200L, kidsSafe = true),
        MemeClip("sfx_saluke_gadbad.mp3", 2620L, kidsSafe = true),
        MemeClip("sfx_matlab_alag_level.mp3", 1960L, kidsSafe = true)
    )

    private val queenMovePool = listOf(
        MemeClip("sfx_accha_ji.mp3", 2850L, kidsSafe = true),
        MemeClip("sfx_ah_short.mp3", 650L, kidsSafe = false),
        MemeClip("sfx_anime_ahh.mp3", 880L, kidsSafe = false)
    )

    private val mantriCaptureClip = MemeClip("sfx_tu_to_gaya_bete.mp3", 5850L, kidsSafe = true)
    private val checkReactionClip = MemeClip("sfx_saluke_gadbad.mp3", 2620L, kidsSafe = true)

    companion object {
        const val AMMI_CRY_DURATION_MS = 6500L
    }

    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true
    @Volatile var kidsMode: Boolean = false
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
     * Rotates one by one through the user's uploaded capture scream / reaction clips
     * ('Ammi bacha le', 'Beta rok re', 'FAAAH', 'Maa tari', 'Raja gujjar',
     * 'Alag hi level', 'Are baap re') so every capture plays a different sound.
     *
     * Respects [kidsMode] by filtering to family-safe clips when enabled.
     * Returns [CaptureCryResult] with the exact clip duration so the board waits until
     * the sound finishes before slashing the captured piece.
     */
    fun playNextCaptureCry(
        forceRestart: Boolean = false,
        advance: Boolean = true,
        attackerType: PieceType? = null,
        victimType: PieceType? = null,
        onComplete: (() -> Unit)? = null
    ): CaptureCryResult {
        if (!soundEnabled || isPaused) return CaptureCryResult(false, 1900L)
        val now = System.currentTimeMillis()
        if (!forceRestart && now - lastCryPlayTimeMs < 2200L) return CaptureCryResult(false, 1900L)

        val involvesRoyals = attackerType == PieceType.KING || attackerType == PieceType.QUEEN ||
            victimType == PieceType.KING || victimType == PieceType.QUEEN
        val eligible = captureChargePool.filter {
            (!kidsMode || it.kidsSafe) &&
                !(involvesRoyals && it.fileName == "sfx_gan_fat_gaya.mp3")
        }
        if (eligible.isEmpty()) return CaptureCryResult(false, 1900L)
        val available = try {
            context.assets.list("audio")?.toSet() ?: emptySet()
        } catch (_: IOException) {
            emptySet()
        }
        val playable = eligible.filter { it.fileName in available }
        if (playable.isEmpty()) {
            eligible.forEach { missingFiles.add(it.fileName) }
            return CaptureCryResult(false, 1900L)
        }

        val clip = playable[captureCryIndex % playable.size]
        if (advance) captureCryIndex = (captureCryIndex + 1) % playable.size
        lastCryPlayTimeMs = now

        return playCaptureCryClip(clip, onComplete)
    }

    /**
     * Plays 'tu to gaya bete' occasionally (every 2nd Mantri = Queen/Bishop capture)
     * before slashing the captured piece. Returns started=false on off-turns so caller
     * falls through to [playNextCaptureCry].
     */
    fun playMantriCaptureMaybe(
        attackerType: PieceType?,
        onComplete: (() -> Unit)? = null
    ): CaptureCryResult {
        if (!soundEnabled || isPaused) return CaptureCryResult(false, 0L)
        if (attackerType != PieceType.QUEEN && attackerType != PieceType.BISHOP) {
            return CaptureCryResult(false, 0L)
        }
        mantriCaptureCount++
        if (mantriCaptureCount % 2 != 0) {
            return CaptureCryResult(false, 0L)
        }
        val available = try {
            context.assets.list("audio")?.toSet() ?: emptySet()
        } catch (_: IOException) {
            emptySet()
        }
        if (mantriCaptureClip.fileName !in available) {
            missingFiles.add(mantriCaptureClip.fileName)
            return CaptureCryResult(false, 0L)
        }
        lastCryPlayTimeMs = System.currentTimeMillis()
        return playCaptureCryClip(mantriCaptureClip, onComplete)
    }

    private fun playCaptureCryClip(
        clip: MemeClip,
        onComplete: (() -> Unit)?
    ): CaptureCryResult {
        stopMoveMeme()
        stopEscapeSound()
        stopCaptureCry()
        cryCompleteCallback = onComplete
        return try {
            val afd = context.assets.openFd("audio/${clip.fileName}")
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
            mainHandler.postDelayed(stopper, clip.maxDurationMs)
            CaptureCryResult(started = true, durationMs = clip.maxDurationMs)
        } catch (e: Exception) {
            cryCompleteCallback = null
            Log.w(tag, "Could not play '${clip.fileName}': ${e.message}")
            CaptureCryResult(false, 1900L)
        }
    }

    /**
     * Rotates through short reaction clips ('Are baap re', 'Koun hai re', 'FAAAH',
     * classic move, 'Baby laughing', 'Saluke gadbad', 'Alag hi level') on normal moves.
     */
    fun playNextMoveReaction(): Boolean {
        if (!soundEnabled || isPaused) return false
        val slot = moveReactionPool[moveReactionIndex % moveReactionPool.size]
        moveReactionIndex = (moveReactionIndex + 1) % moveReactionPool.size
        if (slot == null) return false
        if (kidsMode && !slot.kidsSafe) return false
        return playOnMovePlayer(slot)
    }

    /**
     * Rotates through Queen (Rani) move reaction sounds: 'achha ji', 'ah', 'anime ahh'.
     * Respects [kidsMode] by keeping only family-safe clips when enabled.
     */
    fun playQueenMoveReaction(): Boolean {
        if (!soundEnabled || isPaused) return false
        val eligible = queenMovePool.filter { !kidsMode || it.kidsSafe }
        if (eligible.isEmpty()) return false
        val clip = eligible[queenMoveIndex % eligible.size]
        queenMoveIndex = (queenMoveIndex + 1) % eligible.size
        return playOnMovePlayer(clip)
    }

    /**
     * Plays 'nahi nahi saluke yaha kuchh to gadbad hai' on non-capture check alerts.
     */
    fun playCheckReaction(): Boolean {
        if (!soundEnabled || isPaused) return false
        return playOnMovePlayer(checkReactionClip, allowInterrupt = true)
    }

    private fun playOnMovePlayer(clip: MemeClip, allowInterrupt: Boolean = false): Boolean {
        val available = try {
            context.assets.list("audio")?.toSet() ?: emptySet()
        } catch (_: IOException) {
            emptySet()
        }
        if (clip.fileName !in available) {
            missingFiles.add(clip.fileName)
            return false
        }

        // Don't interrupt an active escape reaction or capture scream; only replace previous move meme
        if (!allowInterrupt && (captureCryPlayer?.isPlaying == true || escapeSoundPlayer?.isPlaying == true)) {
            return true
        }
        stopMoveMeme()
        return try {
            val afd = context.assets.openFd("audio/${clip.fileName}")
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
                    stopMoveMemeRunnable?.let { mainHandler.removeCallbacks(it) }
                    stopMoveMemeRunnable = null
                    try { player.release() } catch (_: Exception) {}
                    if (moveMemePlayer === player) moveMemePlayer = null
                }
                prepare()
                start()
            }
            moveMemePlayer = mp
            val stopper = Runnable { stopMoveMeme() }
            stopMoveMemeRunnable = stopper
            mainHandler.postDelayed(stopper, clip.maxDurationMs)
            true
        } catch (e: Exception) {
            Log.w(tag, "Could not play move meme '${clip.fileName}': ${e.message}")
            false
        }
    }

    /**
     * Plays 'gan-fat-gaya' reaction sound when a piece is targeted for capture and then
     * moved elsewhere (or backed off) without actually cutting it. Explicitly excluded
     * for King (Raja) and Queen (Rani) and skipped in Kids Mode.
     */
    fun playCaptureTargetEscaped(attackerType: PieceType?, victimType: PieceType?): Boolean {
        if (!soundEnabled || isPaused || kidsMode) return false
        if (attackerType == PieceType.KING || attackerType == PieceType.QUEEN) return false
        if (victimType == PieceType.KING || victimType == PieceType.QUEEN) return false
        val fileName = "sfx_gan_fat_gaya.mp3"
        val now = System.currentTimeMillis()
        if (now - lastEscapePlayTimeMs < 750L) return false
        lastEscapePlayTimeMs = now

        val available = try {
            context.assets.list("audio")?.toSet() ?: emptySet()
        } catch (_: IOException) {
            emptySet()
        }
        if (fileName !in available) {
            missingFiles.add(fileName)
            return false
        }

        stopMoveMeme()
        stopCaptureCry()
        stopEscapeSound()
        return try {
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
            true
        } catch (e: Exception) {
            Log.w(tag, "Could not play '$fileName': ${e.message}")
            false
        }
    }

    fun playCheckmatePunchline() {
        if (!soundEnabled || isPaused) return
        val fileName = "sfx_matlab_alag_level.mp3"
        val available = try {
            context.assets.list("audio")?.toSet() ?: emptySet()
        } catch (_: IOException) {
            emptySet()
        }
        if (fileName !in available) return
        stopMoveMeme()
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
                    if (moveMemePlayer === player) moveMemePlayer = null
                }
                prepare()
                start()
            }
            moveMemePlayer = mp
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

    private fun stopMoveMeme() {
        stopMoveMemeRunnable?.let { mainHandler.removeCallbacks(it) }
        stopMoveMemeRunnable = null
        try { moveMemePlayer?.stop() } catch (_: Exception) {}
        try { moveMemePlayer?.release() } catch (_: Exception) {}
        moveMemePlayer = null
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
            stopMoveMeme()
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
        stopMoveMeme()
        try {
            soundPool?.release()
        } catch (_: Exception) {
        }
        soundPool = null
        loadedIds.clear()
    }
}
