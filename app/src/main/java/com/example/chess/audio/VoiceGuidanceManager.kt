package com.example.chess.audio

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceGuidanceManager(private val context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var clipPlayer: MediaPlayer? = null

    @Volatile var enabled: Boolean = true
    @Volatile var isHindi: Boolean = false

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                isReady = status == TextToSpeech.SUCCESS
                if (isReady) updateLanguage(isHindi)
            }
        } catch (_: Exception) {
            isReady = false
        }
    }

    fun updateLanguage(hindi: Boolean) {
        isHindi = hindi
        val engine = tts ?: return
        if (!isReady) return
        val locale = if (hindi) Locale("hi", "IN") else Locale.US
        try {
            val res = engine.setLanguage(locale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }
        } catch (_: Exception) {
        }
    }

    fun speak(textEn: String, textHi: String, clipFileName: String? = null) {
        if (!enabled) return

        // Prefer supplied custom voice file if present in assets/audio/voice/
        if (clipFileName != null && tryPlayVoiceClip(clipFileName)) {
            return
        }

        val engine = tts ?: return
        if (!isReady) return
        val phrase = if (isHindi) textHi else textEn
        try {
            engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "chess_voice_${System.currentTimeMillis()}")
        } catch (_: Exception) {
        }
    }

    private fun tryPlayVoiceClip(fileName: String): Boolean {
        val dirFiles = try {
            context.assets.list("audio/voice")?.toSet() ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
        if (fileName !in dirFiles) return false
        return try {
            clipPlayer?.release()
            val afd = context.assets.openFd("audio/voice/$fileName")
            clipPlayer = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener { it.release() }
                prepare()
                start()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun speakYourTurn() = speak("Your turn!", "अब आपकी बारी है।")
    fun speakProtectKing() = speak("Check! Protect your King!", "चेक! अपने राजा को बचाइए।")
    fun speakCheckmate(playerWon: Boolean) = if (playerWon) {
        speak("Checkmate! Magnificent victory!", "चेकमेट! शानदार जीत!")
    } else {
        speak("Checkmate! Game over.", "चेकमेट! खेल समाप्त।")
    }
    fun speakKnightRule() = speak(
        "The Knight moves in an L-shape and can jump over other pieces.",
        "घोड़ा L आकार में चलता है और दूसरी गोटियों के ऊपर कूद सकता है।"
    )
    fun speakGreatMove() = speak("Great move!", "बहुत बढ़िया चाल!")
    fun speakPuzzleSolved() = speak("Well done! You solved the puzzle!", "शाबाश! आपने पज़ल हल कर लिया।")
    fun speakCapture(capturedType: com.example.chess.engine.PieceType?) {
        when (capturedType) {
            com.example.chess.engine.PieceType.QUEEN -> speak("The Queen falls!", "रानी मारी गई!")
            com.example.chess.engine.PieceType.ROOK -> speak("The Tower crumbles!", "हाथी ढह गया!")
            com.example.chess.engine.PieceType.BISHOP -> speak("Bishop defeated!", "ऊँट पराजित हुआ!")
            com.example.chess.engine.PieceType.KNIGHT -> speak("Knight struck down!", "घोड़ा गिर गया!")
            else -> speak("Soldier captured!", "सैनिक मारा गया!")
        }
    }

    fun stop() {
        try {
            tts?.stop()
            clipPlayer?.release()
            clipPlayer = null
        } catch (_: Exception) {
        }
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }
}
