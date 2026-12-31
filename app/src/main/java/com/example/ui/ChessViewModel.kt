package com.example.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.chess.ai.AiDifficulty
import com.example.chess.ai.ChessAiEngine
import com.example.chess.audio.SoundEvent
import com.example.chess.audio.SoundManager
import com.example.chess.data.BoardThemeSpec
import com.example.chess.data.BoardThemes
import com.example.chess.data.ChessContentCatalog
import com.example.chess.data.ChessLesson
import com.example.chess.data.ChessPuzzle
import com.example.chess.data.GameSettings
import com.example.chess.data.LessonProgressEntity
import com.example.chess.data.MatchHistoryEntity
import com.example.chess.data.PlayerProfileEntity
import com.example.chess.data.PuzzleProgressEntity
import com.example.chess.engine.BoardState
import com.example.chess.engine.ChessMove
import com.example.chess.engine.ChessRulesEngine
import com.example.chess.engine.ColorSide
import com.example.chess.engine.GameAnalysisResult
import com.example.chess.engine.GameStatus
import com.example.chess.engine.PieceType
import com.example.chess.engine.RecordedMove
import com.example.chess.engine.Square
import com.example.chess.multiplayer.RoomInvite
import com.example.ui.board.CameraState3D
import com.example.ui.board.MoveAnimationEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppRoute {
    LOADING,
    HOME,
    MATCH_SETUP,
    PLAY_MATCH,
    ONLINE_HUB,
    ACADEMY,
    LESSON_PLAY,
    PUZZLES,
    PUZZLE_PLAY,
    ANALYSIS,
    PROFILE,
    REWARDS,
    SETTINGS,
    PRIVACY_ABOUT
}

enum class GameModeType(val titleEn: String, val titleHi: String, val usesAi: Boolean, val allowsUndo: Boolean) {
    VS_COMPUTER("Play vs Computer", "कंप्यूटर से खेलें", true, true),
    TWO_PLAYER_LOCAL("Two Player Offline", "दो खिलाड़ी ऑफ़लाइन", false, true),
    PRACTICE("Practice Mode", "अभ्यास मोड", true, true),
    TRAINING("Training Mode", "ट्रेनिंग मोड", true, true),
    TOURNAMENT("Tournament Mode", "टूर्नामेंट मोड", true, false),
    DAILY_CHALLENGE("Daily Challenge", "दैनिक चुनौती", true, false),
    QUICK_MATCH("Quick Match", "क्विक मैच", true, false),
    CASUAL("Casual Match", "कैज़ुअल मैच", true, true),
    RANKED("Ranked Match", "रैंक्ड मैच", true, false),
    REPLAY("Replay Mode", "रीप्ले मोड", false, true),
    SPECTATOR("Spectator Demo (AI vs AI)", "स्पेक्टेटर (AI vs AI)", false, false);

    fun title(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
}

data class TimeControlPreset(
    val id: String,
    val label: String,
    val initialSeconds: Int, // 0 = unlimited
    val incrementSeconds: Int = 0
)

val TIME_PRESETS = listOf(
    TimeControlPreset("1m", "1 min", 60, 0),
    TimeControlPreset("2m", "2 min", 120, 1),
    TimeControlPreset("3m", "3 min", 180, 2),
    TimeControlPreset("5m", "5 min", 300, 3),
    TimeControlPreset("10m", "10 min", 600, 0),
    TimeControlPreset("15m", "15 min", 900, 10),
    TimeControlPreset("30m", "30 min", 1800, 0),
    TimeControlPreset("unl", "Unlimited", 0, 0)
)

data class ActiveMatchUiState(
    val mode: GameModeType = GameModeType.VS_COMPUTER,
    val difficulty: AiDifficulty = AiDifficulty.EASY,
    val humanSide: ColorSide = ColorSide.WHITE,
    val boardState: BoardState = ChessRulesEngine.initialBoard(),
    val startFen: String = ChessRulesEngine.STARTING_FEN,
    val moves: List<RecordedMove> = emptyList(),
    val status: GameStatus = GameStatus.ACTIVE,
    val selectedSquare: Square? = null,
    val legalMovesForSelected: List<ChessMove> = emptyList(),
    val pendingPromotion: ChessMove? = null,
    val hintMove: ChessMove? = null,
    val lastMoveAnim: MoveAnimationEvent? = null,
    val whiteTimeSec: Int = 300,
    val blackTimeSec: Int = 300,
    val timeIncrementSec: Int = 0,
    val isUnlimitedTime: Boolean = false,
    val isAiThinking: Boolean = false,
    val isPaused: Boolean = false,
    val drawOfferVisible: Boolean = false,
    val evalCentipawns: Int = 0,
    val tournamentRound: Int = 1,
    val whiteName: String = "Player",
    val blackName: String = "AI",
    val showResultDialog: Boolean = false,
    val leveledUpTo: Int? = null,
    val snackbarMessage: String? = null
)

data class LessonPlayState(
    val lesson: ChessLesson? = null,
    val boardState: BoardState = ChessRulesEngine.initialBoard(),
    val selectedSquare: Square? = null,
    val legalMoves: List<ChessMove> = emptyList(),
    val lastAnim: MoveAnimationEvent? = null,
    val solved: Boolean = false,
    val feedbackText: String? = null
)

data class PuzzlePlayState(
    val puzzle: ChessPuzzle? = null,
    val boardState: BoardState = ChessRulesEngine.initialBoard(),
    val selectedSquare: Square? = null,
    val legalMoves: List<ChessMove> = emptyList(),
    val lastAnim: MoveAnimationEvent? = null,
    val hintMove: ChessMove? = null,
    val solved: Boolean = false,
    val attempts: Int = 0,
    val feedbackText: String? = null
)

class ChessViewModel(val container: AppContainer) : ViewModel() {
    val settings: StateFlow<GameSettings> = container.settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GameSettings())

    val profile: StateFlow<PlayerProfileEntity> = container.repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfileEntity())

    val matchHistory: StateFlow<List<MatchHistoryEntity>> = container.repository.matchesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val lessonProgress: StateFlow<List<LessonProgressEntity>> = container.repository.lessonsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val puzzleProgress: StateFlow<List<PuzzleProgressEntity>> = container.repository.puzzlesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _routeStack = MutableStateFlow(listOf(AppRoute.LOADING))
    val currentRoute: StateFlow<AppRoute> = _routeStack.let { stack ->
        MutableStateFlow(AppRoute.LOADING).also { out ->
            viewModelScope.launch { stack.collect { out.value = it.last() } }
        }
    }

    private val _camera = MutableStateFlow(CameraState3D())
    val camera: StateFlow<CameraState3D> = _camera.asStateFlow()

    private val _match = MutableStateFlow(ActiveMatchUiState())
    val match: StateFlow<ActiveMatchUiState> = _match.asStateFlow()

    private val _setupMode = MutableStateFlow(GameModeType.VS_COMPUTER)
    val setupMode: StateFlow<GameModeType> = _setupMode.asStateFlow()

    private val _lessonState = MutableStateFlow(LessonPlayState())
    val lessonState: StateFlow<LessonPlayState> = _lessonState.asStateFlow()

    private val _puzzleState = MutableStateFlow(PuzzlePlayState())
    val puzzleState: StateFlow<PuzzlePlayState> = _puzzleState.asStateFlow()

    private val _analysisResult = MutableStateFlow<GameAnalysisResult?>(null)
    val analysisResult: StateFlow<GameAnalysisResult?> = _analysisResult.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _analysisMoves = MutableStateFlow<List<RecordedMove>>(emptyList())
    val analysisMoves: StateFlow<List<RecordedMove>> = _analysisMoves.asStateFlow()

    private val _analysisStartFen = MutableStateFlow(ChessRulesEngine.STARTING_FEN)
    val analysisStartFen: StateFlow<String> = _analysisStartFen.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private val _lastInvite = MutableStateFlow<RoomInvite?>(null)
    val lastInvite: StateFlow<RoomInvite?> = _lastInvite.asStateFlow()

    private var timerJob: Job? = null
    private var aiJob: Job? = null
    private var spectatorJob: Job? = null
    private var animCounter = 1L
    private var startupLaunched = false

    init {
        viewModelScope.launch {
            container.repository.ensureInitialProfile()
        }
        viewModelScope.launch {
            settings.collect { s ->
                container.soundManager.soundEnabled = s.soundEnabled
                container.soundManager.musicEnabled = s.musicEnabled
                container.soundManager.vibrationEnabled = s.vibrationEnabled
                container.soundManager.kidsMode = s.kidsMode
                container.soundManager.sfxVolume = s.sfxVolume
                container.soundManager.updateMusicVolume(s.musicVolume)
                container.voiceManager.enabled = s.voiceGuidanceEnabled
                container.voiceManager.updateLanguage(s.isHindi)
                container.adMobManager.updateKidsMode(s.kidsMode)
                _camera.update { it.copy(yawDegrees = 0f, pitchDegrees = 89f, isTopView = true) }
            }
        }
        viewModelScope.launch {
            lessonProgress.collect { lp ->
                container.repository.syncBadgesFromCounts(
                    lp.count { it.completed },
                    puzzleProgress.value.count { it.solved }
                )
            }
        }
        viewModelScope.launch {
            puzzleProgress.collect { pp ->
                container.repository.syncBadgesFromCounts(
                    lessonProgress.value.count { it.completed },
                    pp.count { it.solved }
                )
            }
        }
        // Start optional user-provided menu background music (safely no-ops if file missing)
        container.soundManager.startMusic(SoundEvent.MENU_BACKGROUND_MUSIC)
    }

    fun navigateTo(route: AppRoute) {
        container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
        _routeStack.update { stack ->
            if (stack.last() == route) stack else stack + route
        }
    }

    fun navigateBack() {
        container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
        if (_routeStack.value.last() == AppRoute.PLAY_MATCH) {
            stopBackgroundMatchJobs()
        }
        _routeStack.update { stack ->
            if (stack.size > 1) stack.dropLast(1) else listOf(AppRoute.HOME)
        }
    }

    fun completeStartupLoading() {
        if (startupLaunched) return
        startupLaunched = true
        _routeStack.value = listOf(AppRoute.HOME, AppRoute.PLAY_MATCH)
        // By default after app loading completes, start straight into an Easy level match
        startMatch(
            mode = GameModeType.VS_COMPUTER,
            difficulty = AiDifficulty.EASY,
            timePreset = TIME_PRESETS[4],
            humanSide = ColorSide.WHITE,
            navigateAfterStart = false
        )
    }

    fun openMatchSetup(mode: GameModeType) {
        _setupMode.value = mode
        navigateTo(AppRoute.MATCH_SETUP)
    }

    fun clearToast() { _toast.value = null }
    private fun showToast(msg: String) { _toast.value = msg }

    // --- Camera Controls (Rotation locked straight per user request) ---
    fun onCameraDelta(dYaw: Float, dPitch: Float) {
        // Board stays fixed straight; rotation intentionally locked
    }
    fun rotateCamera(deltaYaw: Float) {
        // Board stays fixed straight; rotation intentionally locked
    }
    fun zoomCamera(factor: Float) {
        _camera.update { it.copy(zoom = (it.zoom * factor).coerceIn(0.85f, 1.5f)) }
    }
    fun toggleTopView() {
        container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
        _camera.update { it.copy(yawDegrees = 0f, pitchDegrees = 89f, isTopView = true) }
    }
    fun flipBoard() {
        container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
        _camera.update { it.copy(flipped = !it.flipped) }
    }
    fun resetCamera() {
        container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
        _camera.value = CameraState3D(
            yawDegrees = 0f,
            pitchDegrees = 89f,
            zoom = 1.0f,
            isTopView = true,
            flipped = _match.value.humanSide == ColorSide.BLACK && _match.value.mode.usesAi
        )
    }

    // --- Match Lifecycle ---
    fun startMatch(
        mode: GameModeType,
        difficulty: AiDifficulty,
        timePreset: TimeControlPreset,
        humanSide: ColorSide,
        customFen: String = ChessRulesEngine.STARTING_FEN,
        customMinutes: Int? = null,
        customIncrement: Int? = null,
        tournamentRound: Int = 1,
        navigateAfterStart: Boolean = true
    ) {
        stopBackgroundMatchJobs()
        val startState = runCatching { ChessRulesEngine.fromFen(customFen) }.getOrElse { ChessRulesEngine.initialBoard() }
        val initSec = if (customMinutes != null) (customMinutes * 60).coerceAtLeast(0) else timePreset.initialSeconds
        val incSec = customIncrement ?: timePreset.incrementSeconds
        val isUnl = initSec == 0

        val isHindi = settings.value.isHindi
        val pName = profile.value.displayName
        val wName = when {
            mode == GameModeType.TWO_PLAYER_LOCAL -> if (isHindi) "खिलाड़ी 1 (नीला)" else "Player 1 (Blue)"
            mode == GameModeType.SPECTATOR -> "AI Knight (L${difficulty.levelNumber})"
            humanSide == ColorSide.WHITE -> pName
            else -> "AI (${difficulty.title(isHindi)})"
        }
        val bName = when {
            mode == GameModeType.TWO_PLAYER_LOCAL -> if (isHindi) "खिलाड़ी 2 (लाल)" else "Player 2 (Red)"
            mode == GameModeType.SPECTATOR -> "AI Titan (L${(difficulty.levelNumber).coerceAtLeast(1)})"
            humanSide == ColorSide.BLACK -> pName
            else -> "AI (${difficulty.title(isHindi)})"
        }

        _camera.value = CameraState3D(
            yawDegrees = 0f,
            pitchDegrees = 89f,
            zoom = 1.0f,
            isTopView = true,
            flipped = humanSide == ColorSide.BLACK && mode.usesAi
        )

        _match.value = ActiveMatchUiState(
            mode = mode,
            difficulty = difficulty,
            humanSide = humanSide,
            boardState = startState,
            startFen = customFen,
            whiteTimeSec = initSec,
            blackTimeSec = initSec,
            timeIncrementSec = incSec,
            isUnlimitedTime = isUnl,
            tournamentRound = tournamentRound,
            whiteName = wName,
            blackName = bName,
            status = ChessRulesEngine.evaluateStatus(startState)
        )

        container.soundManager.play(SoundEvent.GAME_START)
        container.soundManager.startMusic(SoundEvent.GAMEPLAY_BACKGROUND_MUSIC)
        container.voiceManager.speakYourTurn()
        if (navigateAfterStart) {
            navigateTo(AppRoute.PLAY_MATCH)
        }

        if (!isUnl && mode != GameModeType.REPLAY) startClockLoop()
        if (mode == GameModeType.SPECTATOR) {
            startSpectatorLoop()
        } else if (mode.usesAi && startState.turn != humanSide) {
            triggerAiTurn()
        }
    }

    private fun startClockLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _match.value
                if (st.isPaused || st.status.isGameOver || st.isUnlimitedTime) continue
                if (st.boardState.turn == ColorSide.WHITE) {
                    val next = (st.whiteTimeSec - 1).coerceAtLeast(0)
                    if (next == 10) container.soundManager.play(SoundEvent.TIMER_WARNING)
                    else if (next in 1..9) container.soundManager.play(SoundEvent.COUNTDOWN_TICK, 0.55f)
                    if (next == 0) {
                        finishMatchWithStatus(GameStatus.TIMEOUT_WHITE)
                        break
                    }
                    _match.update { it.copy(whiteTimeSec = next) }
                } else {
                    val next = (st.blackTimeSec - 1).coerceAtLeast(0)
                    if (next == 10) container.soundManager.play(SoundEvent.TIMER_WARNING)
                    else if (next in 1..9) container.soundManager.play(SoundEvent.COUNTDOWN_TICK, 0.55f)
                    if (next == 0) {
                        finishMatchWithStatus(GameStatus.TIMEOUT_BLACK)
                        break
                    }
                    _match.update { it.copy(blackTimeSec = next) }
                }
            }
        }
    }

    private fun startSpectatorLoop() {
        spectatorJob?.cancel()
        spectatorJob = viewModelScope.launch {
            while (!_match.value.status.isGameOver && _match.value.mode == GameModeType.SPECTATOR) {
                if (_match.value.isPaused) {
                    delay(400L)
                    continue
                }
                delay(650L)
                val st = _match.value
                val ucis = st.moves.map { it.move.uci }
                val best = ChessAiEngine.findBestMove(st.boardState, st.difficulty, ucis) ?: break
                executeMoveOnBoard(best)
            }
        }
    }

    fun onSquareTapped(square: Square) {
        val st = _match.value
        if (st.status.isGameOver || st.isPaused || st.isAiThinking || st.mode == GameModeType.SPECTATOR) return
        if (st.mode.usesAi && st.boardState.turn != st.humanSide) return

        val selected = st.selectedSquare
        if (selected != null) {
            val candidates = st.legalMovesForSelected.filter { it.to == square }
            if (candidates.isNotEmpty()) {
                val promoMove = candidates.firstOrNull { it.promotion != null }
                if (promoMove != null) {
                    _match.update { it.copy(pendingPromotion = candidates.first()) }
                } else {
                    val chosen = candidates.first()
                    val isChosenCapture = chosen.capturedPiece != null || chosen.isEnPassant
                    if (!isChosenCapture) {
                        val movingPiece = st.boardState[selected]
                        val missedCap = st.legalMovesForSelected.firstOrNull { m ->
                            val victimType = m.capturedPiece?.type ?: if (m.isEnPassant) PieceType.PAWN else null
                            victimType != null && victimType != PieceType.KING && victimType != PieceType.QUEEN
                        }
                        if (movingPiece != null && missedCap != null) {
                            val victimType = missedCap.capturedPiece?.type ?: PieceType.PAWN
                            container.soundManager.playCaptureTargetEscaped(movingPiece.type, victimType)
                        }
                    }
                    executeMoveOnBoard(chosen)
                }
                return
            }
        }

        val piece = st.boardState[square]
        if (piece != null && piece.color == st.boardState.turn) {
            val moves = ChessRulesEngine.generateLegalMovesFrom(st.boardState, square)
            container.soundManager.play(SoundEvent.PIECE_SELECT, 0.7f)
            _match.update { it.copy(selectedSquare = square, legalMovesForSelected = moves) }
        } else {
            _match.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
        }
    }

    fun onDragMoveAttempt(from: Square, to: Square) {
        val st = _match.value
        if (st.status.isGameOver || st.isPaused || st.isAiThinking || st.mode == GameModeType.SPECTATOR) return
        if (st.mode.usesAi && st.boardState.turn != st.humanSide) return
        val candidates = ChessRulesEngine.generateLegalMovesFrom(st.boardState, from).filter { it.to == to }
        if (candidates.isEmpty()) return
        val promoMove = candidates.firstOrNull { it.promotion != null }
        if (promoMove != null) {
            _match.update { it.copy(pendingPromotion = candidates.first()) }
        } else {
            executeMoveOnBoard(candidates.first())
        }
    }

    fun restartMatch() {
        val st = _match.value
        val preset = TIME_PRESETS.find { it.initialSeconds == st.whiteTimeSec } ?: TIME_PRESETS[4]
        startMatch(
            mode = st.mode,
            difficulty = st.difficulty,
            timePreset = preset,
            humanSide = st.humanSide,
            customFen = st.startFen,
            tournamentRound = st.tournamentRound
        )
    }

    fun confirmPromotion(type: PieceType) {
        val st = _match.value
        val pending = st.pendingPromotion ?: return
        val match = ChessRulesEngine.generateLegalMoves(st.boardState).find {
            it.from == pending.from && it.to == pending.to && it.promotion == type
        } ?: return
        _match.update { it.copy(pendingPromotion = null) }
        executeMoveOnBoard(match)
    }

    fun cancelPromotion() {
        _match.update { it.copy(pendingPromotion = null) }
    }

    fun onCaptureTargetHovered() {
        container.soundManager.playNextCaptureCry(forceRestart = false, advance = false)
    }

    fun onCaptureTargetEscaped(attacker: PieceType, victim: PieceType) {
        container.soundManager.playCaptureTargetEscaped(attacker, victim)
    }

    private fun executeMoveOnBoard(move: ChessMove) {
        val st = _match.value
        val before = st.boardState
        val movingPiece = before[move.from] ?: return
        val isCapture = move.capturedPiece != null || move.isEnPassant
        val victimPiece = move.capturedPiece ?: if (move.isEnPassant) {
            before[Square(move.to.file, move.from.rank)]
        } else null
        val san = ChessRulesEngine.toSan(before, move)
        val after = ChessRulesEngine.applyMove(before, move)
        val fenAfter = ChessRulesEngine.toFen(after)
        val rec = RecordedMove(move, san, fenAfter, before)
        val nextStatus = ChessRulesEngine.evaluateStatus(after)

        val inc = st.timeIncrementSec
        val newWhiteTime = if (before.turn == ColorSide.WHITE && !st.isUnlimitedTime) st.whiteTimeSec + inc else st.whiteTimeSec
        val newBlackTime = if (before.turn == ColorSide.BLACK && !st.isUnlimitedTime) st.blackTimeSec + inc else st.blackTimeSec

        val animId = animCounter++
        val speed = settings.value.animationSpeed.coerceIn(0.4f, 2.0f)

        // When capturing, rotate through uploaded scream/meme clips and cut ONLY after that clip finishes!
        var cryCompleted = false
        val triggerImpactEffects: () -> Unit = {
            if (!cryCompleted && _match.value.lastMoveAnim?.id == animId) {
                cryCompleted = true
                when {
                    nextStatus == GameStatus.CHECKMATE_WHITE_WINS || nextStatus == GameStatus.CHECKMATE_BLACK_WINS -> {
                        container.soundManager.playCaptureForPiece(victimPiece?.type, isCheck = true, isCheckmate = true)
                        container.soundManager.playCheckmatePunchline()
                        container.soundManager.vibrate(110L, heavy = true)
                    }
                    nextStatus == GameStatus.CHECK -> {
                        container.soundManager.playCaptureForPiece(victimPiece?.type, isCheck = true, isCheckmate = false)
                        container.soundManager.vibrate(65L, heavy = true)
                        container.voiceManager.speakProtectKing()
                    }
                    isCapture -> {
                        val capType = if (move.isEnPassant) PieceType.PAWN else victimPiece?.type
                        val heavy = (capType?.value ?: 0) >= PieceType.ROOK.value
                        container.soundManager.playCaptureForPiece(capType, isCheck = false, isCheckmate = false)
                        container.soundManager.vibrate(if (heavy) 72L else 42L, heavy = heavy)
                        container.voiceManager.speakCapture(capType)
                    }
                }
            }
        }

        val cryResult = if (isCapture) {
            val onCryDone: () -> Unit = {
                viewModelScope.launch {
                    triggerImpactEffects()
                    if (nextStatus.isGameOver && _match.value.lastMoveAnim?.id == animId) {
                        delay(350L)
                        finishMatchWithStatus(nextStatus)
                    }
                }
            }
            val mantriResult = container.soundManager.playMantriCaptureMaybe(
                attackerType = movingPiece.type,
                onComplete = onCryDone
            )
            if (mantriResult.started) {
                mantriResult
            } else {
                container.soundManager.playNextCaptureCry(
                    forceRestart = true,
                    advance = true,
                    attackerType = movingPiece.type,
                    victimType = victimPiece?.type,
                    onComplete = onCryDone
                )
            }
        } else SoundManager.CaptureCryResult(false, 1550L)

        val syncRealTime = isCapture && cryResult.started
        val cryMs = cryResult.durationMs
        val walkDurationMs = when {
            syncRealTime -> cryMs + 250L
            isCapture -> (1900f / speed).toLong()
            else -> (1550f / speed).toLong()
        }
        val animDurationSec = if (syncRealTime) {
            (cryMs / 1000f) + 0.45f
        } else if (isCapture) {
            1.90f
        } else {
            1.55f
        }
        val impactProg = if (syncRealTime) {
            ((cryMs / 1000f) / animDurationSec).coerceIn(0.64f, 0.96f)
        } else 0.64f

        // Play non-capture sounds (rotating meme clips + classic SFX) or fallback delayed capture sounds
        when {
            !isCapture && (nextStatus == GameStatus.CHECKMATE_WHITE_WINS || nextStatus == GameStatus.CHECKMATE_BLACK_WINS) -> {
                container.soundManager.playCaptureForPiece(null, isCheck = true, isCheckmate = true)
                container.soundManager.playCheckmatePunchline()
                container.soundManager.vibrate(110L, heavy = true)
            }
            !isCapture && nextStatus == GameStatus.CHECK -> {
                container.soundManager.playCaptureForPiece(null, isCheck = true, isCheckmate = false)
                container.soundManager.playCheckReaction()
                container.soundManager.vibrate(65L, heavy = true)
                container.voiceManager.speakProtectKing()
            }
            move.promotion != null && !isCapture -> {
                container.soundManager.play(SoundEvent.PAWN_PROMOTION)
                container.soundManager.vibrate(45L)
            }
            isCapture && !cryResult.started -> {
                viewModelScope.launch {
                    delay((walkDurationMs * 0.64f).toLong())
                    triggerImpactEffects()
                }
            }
            move.isCastleKingSide || move.isCastleQueenSide -> {
                if (!container.soundManager.playNextMoveReaction()) {
                    container.soundManager.play(SoundEvent.CASTLE_MOVE)
                }
            }
            movingPiece.type == PieceType.QUEEN && !isCapture -> {
                if (!container.soundManager.playQueenMoveReaction()) {
                    container.soundManager.play(SoundEvent.QUEEN_MOVE)
                }
                container.soundManager.vibrate(20L)
            }
            movingPiece.type == PieceType.KNIGHT && !isCapture -> {
                if (!container.soundManager.playNextMoveReaction()) {
                    container.soundManager.play(SoundEvent.KNIGHT_MOVE, 0.8f)
                }
            }
            !isCapture -> {
                if (!container.soundManager.playNextMoveReaction()) {
                    container.soundManager.play(SoundEvent.PIECE_MOVE)
                }
                container.soundManager.vibrate(16L)
            }
        }

        // Safety fallback in case MediaPlayer callback is interrupted while paused
        if (syncRealTime) {
            viewModelScope.launch {
                delay(cryMs + 600L)
                if (!cryCompleted && _match.value.lastMoveAnim?.id == animId && !_match.value.isPaused) {
                    triggerImpactEffects()
                    if (nextStatus.isGameOver) finishMatchWithStatus(nextStatus)
                }
            }
        }

        val anim = MoveAnimationEvent(
            id = animId,
            piece = movingPiece,
            from = move.from,
            to = move.to,
            isCapture = isCapture,
            isPromotion = move.promotion != null,
            capturedColor = victimPiece?.color,
            capturedPiece = victimPiece,
            durationSec = animDurationSec,
            impactProgress = impactProg,
            syncToRealTime = syncRealTime
        )

        val quickEval = ChessAiEngine.evaluateWhiteStatic(after)
        _match.update {
            it.copy(
                boardState = after,
                moves = it.moves + rec,
                status = nextStatus,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                hintMove = null,
                lastMoveAnim = anim,
                whiteTimeSec = newWhiteTime,
                blackTimeSec = newBlackTime,
                evalCentipawns = quickEval
            )
        }

        if (nextStatus.isGameOver && !syncRealTime) {
            finishMatchWithStatus(nextStatus)
        } else if (!nextStatus.isGameOver && st.mode.usesAi && after.turn != st.humanSide) {
            // Wait for the full slow walk (and full scream on captures) before AI responds
            triggerAiTurn(minWaitMs = walkDurationMs + (if (syncRealTime) 450L else 150L))
        }
    }

    private fun triggerAiTurn(minWaitMs: Long = 280L) {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            _match.update { it.copy(isAiThinking = true) }
            val st = _match.value
            if (st.status.isGameOver || st.isPaused) {
                _match.update { it.copy(isAiThinking = false) }
                return@launch
            }
            val ucis = st.moves.map { it.move.uci }
            val best = ChessAiEngine.findBestMove(st.boardState, st.difficulty, ucis)
            val elapsed = System.currentTimeMillis() - startedAt
            val remaining = (minWaitMs - elapsed).coerceAtLeast(180L)
            delay(remaining)
            _match.update { it.copy(isAiThinking = false) }
            if (best != null && !_match.value.status.isGameOver && !_match.value.isPaused) {
                executeMoveOnBoard(best)
            }
        }
    }

    fun requestHint() {
        val st = _match.value
        if (st.status.isGameOver || st.isAiThinking) return
        viewModelScope.launch {
            container.soundManager.play(SoundEvent.HINT_SOUND)
            val best = ChessAiEngine.findBestMove(st.boardState, AiDifficulty.NORMAL, st.moves.map { it.move.uci })
            _match.update { it.copy(hintMove = best) }
            if (best != null) {
                val san = ChessRulesEngine.toSan(st.boardState, best)
                showToast(if (settings.value.isHindi) "सुझाव: $san" else "Suggested best move: $san")
            }
        }
    }

    fun undoLastMove() {
        val st = _match.value
        if (!st.mode.allowsUndo || st.moves.isEmpty()) return
        aiJob?.cancel()
        val dropCount = if (st.mode.usesAi && st.moves.size >= 2 && st.boardState.turn == st.humanSide) 2 else 1
        val kept = st.moves.dropLast(dropCount.coerceAtMost(st.moves.size))
        val targetState = if (kept.isEmpty()) {
            ChessRulesEngine.fromFen(st.startFen)
        } else {
            ChessRulesEngine.fromFen(kept.last().fenAfter)
        }
        container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
        _match.update {
            it.copy(
                boardState = targetState,
                moves = kept,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                hintMove = null,
                isAiThinking = false,
                status = ChessRulesEngine.evaluateStatus(targetState),
                showResultDialog = false,
                evalCentipawns = ChessAiEngine.evaluateWhiteStatic(targetState)
            )
        }
    }

    fun togglePause() {
        container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
        _match.update { it.copy(isPaused = !it.isPaused) }
    }

    fun resignMatch() {
        val st = _match.value
        if (st.status.isGameOver) return
        val status = if (st.boardState.turn == ColorSide.WHITE) GameStatus.RESIGNED_WHITE else GameStatus.RESIGNED_BLACK
        finishMatchWithStatus(status)
    }

    fun offerOrClaimDraw() {
        val st = _match.value
        if (st.status.isGameOver) return
        if (ChessRulesEngine.isFiftyMoveClaimable(st.boardState)) {
            finishMatchWithStatus(GameStatus.DRAW_FIFTY_MOVE)
            return
        }
        if (st.mode.usesAi) {
            val whiteEval = ChessAiEngine.evaluateWhiteStatic(st.boardState)
            val aiEval = if (st.humanSide == ColorSide.WHITE) -whiteEval else whiteEval
            if (aiEval <= 60) {
                finishMatchWithStatus(GameStatus.DRAW_AGREED)
            } else {
                container.soundManager.play(SoundEvent.PUZZLE_WRONG, 0.7f)
                showToast(if (settings.value.isHindi) "AI ने ड्रॉ ठुकरा दिया" else "AI declined the draw offer")
            }
        } else {
            _match.update { it.copy(drawOfferVisible = true) }
        }
    }

    fun respondDrawOffer(accept: Boolean) {
        _match.update { it.copy(drawOfferVisible = false) }
        if (accept) finishMatchWithStatus(GameStatus.DRAW_AGREED)
    }

    private fun finishMatchWithStatus(status: GameStatus) {
        stopBackgroundMatchJobs()
        val st = _match.value
        val playerWon: Boolean? = when (status) {
            GameStatus.CHECKMATE_WHITE_WINS, GameStatus.RESIGNED_BLACK, GameStatus.TIMEOUT_BLACK ->
                if (!st.mode.usesAi) true else st.humanSide == ColorSide.WHITE
            GameStatus.CHECKMATE_BLACK_WINS, GameStatus.RESIGNED_WHITE, GameStatus.TIMEOUT_WHITE ->
                if (!st.mode.usesAi) false else st.humanSide == ColorSide.BLACK
            else -> null
        }

        when (playerWon) {
            true -> {
                container.soundManager.play(if (settings.value.kidsMode) SoundEvent.PUZZLE_SUCCESS else SoundEvent.WIN_SCREEN)
                container.voiceManager.speakCheckmate(true)
            }
            false -> {
                container.soundManager.play(if (settings.value.kidsMode) SoundEvent.GAME_OVER_VOICE else SoundEvent.GAME_LOSE)
                container.voiceManager.speakCheckmate(false)
            }
            null -> container.soundManager.play(SoundEvent.GAME_DRAW)
        }

        _match.update { it.copy(status = status, showResultDialog = true, isAiThinking = false) }

        if (st.mode != GameModeType.SPECTATOR && st.mode != GameModeType.REPLAY) {
            val resultStr = when (status) {
                GameStatus.CHECKMATE_WHITE_WINS, GameStatus.RESIGNED_BLACK, GameStatus.TIMEOUT_BLACK -> "1-0"
                GameStatus.CHECKMATE_BLACK_WINS, GameStatus.RESIGNED_WHITE, GameStatus.TIMEOUT_WHITE -> "0-1"
                else -> "1/2-1/2"
            }
            val pgn = ChessRulesEngine.toPgn(st.moves, st.whiteName, st.blackName, resultStr, st.mode.titleEn, st.startFen)
            val ratingDelta = if (st.mode.usesAi) {
                when (playerWon) {
                    true -> 12 + st.difficulty.levelNumber * 3
                    false -> -(14 - st.difficulty.levelNumber).coerceAtLeast(4)
                    null -> 1
                }
            } else 0

            viewModelScope.launch {
                val leveledUp = container.repository.recordMatchResult(
                    whiteName = st.whiteName,
                    blackName = st.blackName,
                    modeLabel = st.mode.titleEn,
                    resultLabel = resultStr,
                    statusCode = status.name,
                    totalMoves = st.moves.size,
                    pgn = pgn,
                    finalFen = ChessRulesEngine.toFen(st.boardState),
                    playerWon = playerWon,
                    ratingDelta = ratingDelta,
                    playedLevel = if (st.mode.usesAi) st.difficulty.levelNumber else null,
                    maxLevel = AiDifficulty.entries.size
                )
                if (leveledUp) {
                    val nextLvl = (st.difficulty.levelNumber + 1).coerceAtMost(AiDifficulty.entries.size)
                    container.soundManager.play(SoundEvent.LEVEL_COMPLETE)
                    _match.update { it.copy(leveledUpTo = nextLvl) }
                }
            }
        }
    }

    fun dismissResultDialog() { _match.update { it.copy(showResultDialog = false) } }

    fun changeMatchLevel(newDifficulty: AiDifficulty) {
        val st = _match.value
        val isHindi = settings.value.isHindi
        if (!st.mode.usesAi) return
        if (st.moves.isEmpty() && !st.status.isGameOver) {
            val pName = profile.value.displayName
            val aiLabel = "AI (${newDifficulty.title(isHindi)})"
            _match.update {
                it.copy(
                    difficulty = newDifficulty,
                    whiteName = if (it.humanSide == ColorSide.WHITE) pName else aiLabel,
                    blackName = if (it.humanSide == ColorSide.BLACK) pName else aiLabel
                )
            }
            container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
            showToast(
                if (isHindi) "स्तर बदल गया: लेवल ${newDifficulty.levelNumber} (${newDifficulty.title(true)})"
                else "Level set to Level ${newDifficulty.levelNumber} (${newDifficulty.title(false)})"
            )
        } else {
            val preset = TIME_PRESETS.find { it.initialSeconds == st.whiteTimeSec } ?: TIME_PRESETS[4]
            startMatch(
                mode = st.mode,
                difficulty = newDifficulty,
                timePreset = preset,
                humanSide = st.humanSide,
                customFen = st.startFen,
                tournamentRound = st.tournamentRound,
                navigateAfterStart = false
            )
            showToast(
                if (isHindi) "नया मैच शुरू: लेवल ${newDifficulty.levelNumber} (${newDifficulty.title(true)})"
                else "New match at Level ${newDifficulty.levelNumber} (${newDifficulty.title(false)})"
            )
        }
    }

    fun rematch(activity: Activity? = null) {
        val st = _match.value
        val nextDifficulty = if (st.mode.usesAi && st.leveledUpTo != null) {
            AiDifficulty.entries.firstOrNull { it.levelNumber == st.leveledUpTo } ?: st.difficulty
        } else st.difficulty
        val nextAction = {
            startMatch(
                mode = st.mode,
                difficulty = nextDifficulty,
                timePreset = TIME_PRESETS.find { it.initialSeconds == st.whiteTimeSec } ?: TIME_PRESETS[4],
                humanSide = st.humanSide,
                customFen = st.startFen,
                tournamentRound = if (st.mode == GameModeType.TOURNAMENT) st.tournamentRound + 1 else 1
            )
        }
        if (activity != null && st.status.isGameOver && !settings.value.kidsMode) {
            container.adMobManager.showInterstitialAfterMatch(activity, isMatchFinished = true) {
                nextAction()
            }
        } else {
            nextAction()
        }
    }

    private fun stopBackgroundMatchJobs() {
        timerJob?.cancel()
        aiJob?.cancel()
        spectatorJob?.cancel()
    }

    // --- Academy Lessons ---
    fun openLesson(lesson: ChessLesson) {
        val state = ChessRulesEngine.fromFen(lesson.fen)
        val highlightSq = lesson.highlightFrom?.let { Square.fromAlgebraic(it) }
        val legal = highlightSq?.let { ChessRulesEngine.generateLegalMovesFrom(state, it) } ?: emptyList()
        _lessonState.value = LessonPlayState(
            lesson = lesson,
            boardState = state,
            selectedSquare = highlightSq,
            legalMoves = legal
        )
        container.soundManager.play(SoundEvent.GAME_START, 0.8f)
        container.voiceManager.speak(lesson.explanationEn, lesson.explanationHi)
        navigateTo(AppRoute.LESSON_PLAY)
    }

    fun onLessonSquareTapped(square: Square) {
        val ls = _lessonState.value
        val lesson = ls.lesson ?: return
        if (ls.solved) return

        val sel = ls.selectedSquare
        if (sel != null) {
            val match = ls.legalMoves.find { it.to == square }
            if (match != null) {
                val uci = match.uci
                val ok = lesson.validSolutionUcis.any { it == uci || it.startsWith(uci) || uci.startsWith(it) }
                if (ok) {
                    val after = ChessRulesEngine.applyMove(ls.boardState, match)
                    val anim = MoveAnimationEvent(animCounter++, ls.boardState[match.from]!!, match.from, match.to, match.capturedPiece != null)
                    _lessonState.update {
                        it.copy(
                            boardState = after,
                            selectedSquare = null,
                            legalMoves = emptyList(),
                            lastAnim = anim,
                            solved = true,
                            feedbackText = if (settings.value.isHindi) "शाबाश! पाठ पूरा हुआ!" else "Excellent! Lesson Completed!"
                        )
                    }
                    container.soundManager.play(SoundEvent.LEVEL_COMPLETE)
                    container.voiceManager.speakGreatMove()
                    viewModelScope.launch { container.repository.markLessonCompleted(lesson) }
                } else {
                    container.soundManager.play(SoundEvent.PUZZLE_WRONG, 0.7f)
                    _lessonState.update {
                        it.copy(feedbackText = if (settings.value.isHindi) "फिर से प्रयास करें! पाठ का सुझाव देखें।" else "Try again! Check the lesson prompt.")
                    }
                }
                return
            }
        }
        val piece = ls.boardState[square]
        if (piece != null && piece.color == ls.boardState.turn) {
            container.soundManager.play(SoundEvent.PIECE_SELECT, 0.6f)
            _lessonState.update {
                it.copy(selectedSquare = square, legalMoves = ChessRulesEngine.generateLegalMovesFrom(ls.boardState, square))
            }
        }
    }

    // --- Puzzles ---
    fun openPuzzle(puzzle: ChessPuzzle) {
        _puzzleState.value = PuzzlePlayState(
            puzzle = puzzle,
            boardState = ChessRulesEngine.fromFen(puzzle.fen)
        )
        container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
        navigateTo(AppRoute.PUZZLE_PLAY)
    }

    fun openDailyPuzzle() {
        val dayIdx = (container.repository.currentDayEpoch() % ChessContentCatalog.PUZZLES.size).toInt()
        openPuzzle(ChessContentCatalog.PUZZLES[dayIdx])
    }

    fun onPuzzleSquareTapped(square: Square) {
        val ps = _puzzleState.value
        val puzzle = ps.puzzle ?: return
        if (ps.solved) return

        val sel = ps.selectedSquare
        if (sel != null) {
            val match = ps.legalMoves.find { it.to == square }
            if (match != null) {
                val after = ChessRulesEngine.applyMove(ps.boardState, match)
                val isMate = ChessRulesEngine.evaluateStatus(after).let {
                    it == GameStatus.CHECKMATE_WHITE_WINS || it == GameStatus.CHECKMATE_BLACK_WINS
                }
                val isMatch = puzzle.solutionUcis.any {
                    it == match.uci || (match.promotion != null && it.startsWith(match.from.algebraic + match.to.algebraic))
                }
                if (isMatch || (puzzle.allowAnyMate && isMate)) {
                    val anim = MoveAnimationEvent(animCounter++, ps.boardState[match.from]!!, match.from, match.to, match.capturedPiece != null)
                    _puzzleState.update {
                        it.copy(
                            boardState = after,
                            selectedSquare = null,
                            legalMoves = emptyList(),
                            lastAnim = anim,
                            hintMove = null,
                            solved = true,
                            attempts = it.attempts + 1,
                            feedbackText = puzzle.explanation(settings.value.isHindi)
                        )
                    }
                    container.soundManager.play(SoundEvent.PUZZLE_SUCCESS)
                    container.voiceManager.speakPuzzleSolved()
                    viewModelScope.launch { container.repository.markPuzzleSolved(puzzle, ps.attempts + 1) }
                } else {
                    container.soundManager.play(SoundEvent.PUZZLE_WRONG)
                    _puzzleState.update {
                        it.copy(
                            attempts = it.attempts + 1,
                            selectedSquare = null,
                            legalMoves = emptyList(),
                            feedbackText = if (settings.value.isHindi) "सही चाल नहीं है, दोबारा सोचें!" else "Not the best move — try again!"
                        )
                    }
                }
                return
            }
        }
        val piece = ps.boardState[square]
        if (piece != null && piece.color == ps.boardState.turn) {
            container.soundManager.play(SoundEvent.PIECE_SELECT, 0.6f)
            _puzzleState.update {
                it.copy(selectedSquare = square, legalMoves = ChessRulesEngine.generateLegalMovesFrom(ps.boardState, square))
            }
        }
    }

    fun requestPuzzleHint() {
        val ps = _puzzleState.value
        val puzzle = ps.puzzle ?: return
        val firstUci = puzzle.solutionUcis.firstOrNull() ?: return
        val move = ChessRulesEngine.findMoveByUci(ps.boardState, firstUci)
        container.soundManager.play(SoundEvent.HINT_SOUND)
        _puzzleState.update { it.copy(hintMove = move) }
    }

    // --- Analysis & PGN Replay ---
    fun analyzeCurrentMatch() {
        val st = _match.value
        launchAnalysis(st.startFen, st.moves)
    }

    fun analyzePgn(pgn: String) {
        val (startFen, moves) = ChessRulesEngine.parsePgnMoves(pgn)
        var state = ChessRulesEngine.fromFen(startFen)
        val recorded = moves.map { m ->
            val san = ChessRulesEngine.toSan(state, m)
            val after = ChessRulesEngine.applyMove(state, m)
            val rec = RecordedMove(m, san, ChessRulesEngine.toFen(after), state)
            state = after
            rec
        }
        launchAnalysis(startFen, recorded)
    }

    private fun launchAnalysis(startFen: String, moves: List<RecordedMove>) {
        _analysisStartFen.value = startFen
        _analysisMoves.value = moves
        _analysisResult.value = null
        navigateTo(AppRoute.ANALYSIS)
        if (moves.isEmpty()) return
        _isAnalyzing.value = true
        viewModelScope.launch {
            val result = ChessAiEngine.analyzeGame(moves, settings.value.isHindi)
            _analysisResult.value = result
            _isAnalyzing.value = false
        }
    }

    fun shareCurrentPgn() {
        val st = _match.value
        val pgn = ChessRulesEngine.toPgn(st.moves, st.whiteName, st.blackName, "*", st.mode.titleEn, st.startFen)
        container.multiplayerManager.shareText("Export Chess PGN", pgn)
    }

    fun shareCurrentFen() {
        val fen = ChessRulesEngine.toFen(_match.value.boardState)
        container.multiplayerManager.shareText("Export Chess FEN", fen)
    }

    // --- Multiplayer Helper ---
    fun createPrivateRoomInvite(modeLabel: String): RoomInvite {
        val invite = RoomInvite(
            roomCode = container.multiplayerManager.generateRoomCode(),
            modeLabel = modeLabel,
            fen = ChessRulesEngine.STARTING_FEN,
            hostName = profile.value.displayName
        )
        _lastInvite.value = invite
        container.soundManager.play(SoundEvent.REWARD_UNLOCK)
        return invite
    }

    fun shareRoomInvite(invite: RoomInvite) {
        container.multiplayerManager.shareInvite(invite)
    }

    fun isInternetAvailable(): Boolean = container.multiplayerManager.isInternetAvailable()

    // --- Profile, Rewards & Themes ---
    fun updateProfile(name: String, avatarIdx: Int) {
        viewModelScope.launch {
            container.repository.updateProfileIdentity(name, avatarIdx)
            container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
            showToast(if (settings.value.isHindi) "प्रोफ़ाइल सहेजी गई" else "Profile saved")
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val ok = container.repository.claimDailyReward()
            if (ok) {
                container.soundManager.play(SoundEvent.STAR_REWARD)
                showToast(if (settings.value.isHindi) "+80 XP और +2 सितारे मिले!" else "Claimed +80 XP & +2 Stars!")
            } else {
                showToast(if (settings.value.isHindi) "आज का इनाम पहले ही मिल चुका है" else "Today's reward already claimed!")
            }
        }
    }

    fun watchOptionalRewardAd(activity: Activity) {
        container.adMobManager.showOptionalRewardedAd(
            activity = activity,
            onRewardEarned = { _ ->
                viewModelScope.launch {
                    container.repository.addBonusReward(xp = 75, stars = 2)
                    container.soundManager.play(SoundEvent.REWARD_UNLOCK)
                    showToast(if (settings.value.isHindi) "बोनस मिला: +75 XP और +2 सितारे!" else "Reward earned: +75 XP & +2 Stars!")
                }
            },
            onClosedOrUnavailable = { msg -> showToast(msg) }
        )
    }

    fun selectOrUnlockTheme(theme: BoardThemeSpec) {
        viewModelScope.launch {
            val unlockedSet = profile.value.unlockedThemeIdsCsv.split(',').toSet()
            if (theme.id in unlockedSet) {
                container.settingsStore.update { it.copy(selectedThemeId = theme.id) }
                container.soundManager.play(SoundEvent.UI_BUTTON_CLICK)
                showToast(theme.name(settings.value.isHindi))
            } else {
                val ok = container.repository.unlockTheme(theme)
                if (ok) {
                    container.settingsStore.update { it.copy(selectedThemeId = theme.id) }
                    container.soundManager.play(SoundEvent.ACHIEVEMENT_UNLOCK)
                    showToast(if (settings.value.isHindi) "${theme.nameHi} अनलॉक हुआ!" else "Unlocked ${theme.nameEn}!")
                } else {
                    container.soundManager.play(SoundEvent.PUZZLE_WRONG, 0.6f)
                    showToast(
                        if (settings.value.isHindi) "इसके लिए ${theme.unlockStars} सितारे चाहिए"
                        else "Need ${theme.unlockStars} stars to unlock"
                    )
                }
            }
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch { container.settingsStore.update(transform) }
    }

    fun testSoundEvent(event: SoundEvent) {
        container.soundManager.play(event)
    }

    override fun onCleared() {
        stopBackgroundMatchJobs()
        super.onCleared()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ChessViewModel(container) as T
    }
}
