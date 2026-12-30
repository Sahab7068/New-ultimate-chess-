package com.example

import android.app.Application
import com.example.chess.ads.AdMobManager
import com.example.chess.audio.SoundManager
import com.example.chess.audio.VoiceGuidanceManager
import com.example.chess.data.AppDatabase
import com.example.chess.data.ChessRepository
import com.example.chess.data.SettingsStore
import com.example.chess.multiplayer.MultiplayerManager

class AppContainer(app: Application) {
    val database: AppDatabase = AppDatabase.getInstance(app)
    val repository: ChessRepository = ChessRepository(database.chessDao())
    val settingsStore: SettingsStore = SettingsStore(app)
    val soundManager: SoundManager = SoundManager(app)
    val voiceManager: VoiceGuidanceManager = VoiceGuidanceManager(app)
    val adMobManager: AdMobManager = AdMobManager(app)
    val multiplayerManager: MultiplayerManager = MultiplayerManager(app)
}

class ChessWorldApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTerminate() {
        container.soundManager.release()
        container.voiceManager.release()
        super.onTerminate()
    }
}
