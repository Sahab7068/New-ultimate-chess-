package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.example.chess.data.AppLanguage
import com.example.chess.data.ChessContentCatalog
import com.example.ui.AppRoute
import com.example.ui.ChessViewModel
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.AnalysisScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonPlayScreen
import com.example.ui.screens.MatchSetupScreen
import com.example.ui.screens.OnlineHubScreen
import com.example.ui.screens.PlayMatchScreen
import com.example.ui.screens.PrivacyAboutScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PuzzlePlayScreen
import com.example.ui.screens.PuzzlesScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appContainer = (application as ChessWorldApp).container

        // Defer Google Mobile Ads init slightly so splash & 3D board open smoothly without WebView startup stalls
        lifecycleScope.launch {
            delay(2200L)
            val savedKidsMode = try {
                appContainer.settingsStore.settingsFlow.first().kidsMode
            } catch (_: Exception) {
                true
            }
            appContainer.adMobManager.initialize(kidsMode = savedKidsMode)
        }

        setContent {
            MyApplicationTheme {
                val vm: ChessViewModel = viewModel(factory = ChessViewModel.Factory(appContainer))
                ChessWorldRoot(vm = vm)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        appContainer.soundManager.onPause()
        appContainer.voiceManager.stop()
    }

    override fun onResume() {
        super.onResume()
        appContainer.soundManager.onResume()
    }
}

@Composable
private fun ChessWorldRoot(vm: ChessViewModel) {
    val route by vm.currentRoute.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val matches by vm.matchHistory.collectAsStateWithLifecycle()
    val lessonProgress by vm.lessonProgress.collectAsStateWithLifecycle()
    val puzzleProgress by vm.puzzleProgress.collectAsStateWithLifecycle()
    val camera by vm.camera.collectAsStateWithLifecycle()
    val match by vm.match.collectAsStateWithLifecycle()
    val setupMode by vm.setupMode.collectAsStateWithLifecycle()
    val lessonState by vm.lessonState.collectAsStateWithLifecycle()
    val puzzleState by vm.puzzleState.collectAsStateWithLifecycle()
    val analysis by vm.analysisResult.collectAsStateWithLifecycle()
    val isAnalyzing by vm.isAnalyzing.collectAsStateWithLifecycle()
    val analysisMoves by vm.analysisMoves.collectAsStateWithLifecycle()
    val analysisStartFen by vm.analysisStartFen.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    val lastInvite by vm.lastInvite.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toast) {
        val msg = toast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    val unlockedThemes = remember(profile.unlockedThemeIdsCsv) {
        profile.unlockedThemeIdsCsv.split(',').filter { it.isNotBlank() }.toSet()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(targetState = route, label = "route_fade") { r ->
            when (r) {
                AppRoute.LOADING -> SplashScreen(
                    settings = settings,
                    onLoadingFinished = { vm.completeStartupLoading() }
                )

                AppRoute.HOME -> HomeScreen(
                    settings = settings,
                    profile = profile,
                    onOpenMode = { vm.openMatchSetup(it) },
                    onNavigate = { vm.navigateTo(it) },
                    onOpenDailyPuzzle = { vm.openDailyPuzzle() },
                    onToggleLanguage = {
                        vm.updateSettings {
                            it.copy(language = if (it.language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH)
                        }
                    },
                    onToggleKidsMode = {
                        vm.updateSettings { it.copy(kidsMode = !it.kidsMode) }
                    }
                )

                AppRoute.MATCH_SETUP -> MatchSetupScreen(
                    mode = setupMode,
                    settings = settings,
                    unlockedThemeIds = unlockedThemes,
                    currentCampaignLevel = profile.currentCampaignLevel,
                    onBack = { vm.navigateBack() },
                    onSelectTheme = { id -> vm.updateSettings { it.copy(selectedThemeId = id) } },
                    onStartMatch = { mode, diff, time, side, cMin, cInc ->
                        vm.startMatch(mode, diff, time, side, customMinutes = cMin, customIncrement = cInc)
                    }
                )

                AppRoute.PLAY_MATCH -> PlayMatchScreen(
                    match = match,
                    settings = settings,
                    camera = camera,
                    onBack = { vm.navigateBack() },
                    onSquareTapped = { vm.onSquareTapped(it) },
                    onDragMoveAttempt = { from, to -> vm.onDragMoveAttempt(from, to) },
                    onCaptureTargetHovered = { vm.onCaptureTargetHovered() },
                    onCaptureTargetEscaped = { attacker, victim -> vm.onCaptureTargetEscaped(attacker, victim) },
                    onCameraDelta = { dx, dy -> vm.onCameraDelta(dx, dy) },
                    onRotateCamera = { vm.rotateCamera(it) },
                    onZoomCamera = { vm.zoomCamera(it) },
                    onToggleTopView = { vm.toggleTopView() },
                    onFlipBoard = { vm.flipBoard() },
                    onResetCamera = { vm.resetCamera() },
                    onUndo = { vm.undoLastMove() },
                    onHint = { vm.requestHint() },
                    onRestart = { vm.restartMatch() },
                    onTogglePause = { vm.togglePause() },
                    onResign = { vm.resignMatch() },
                    onOfferDraw = { vm.offerOrClaimDraw() },
                    onRespondDraw = { vm.respondDrawOffer(it) },
                    onToggleSound = { vm.updateSettings { it.copy(soundEnabled = !it.soundEnabled) } },
                    onChangeDifficulty = { vm.changeMatchLevel(it) },
                    onConfirmPromotion = { vm.confirmPromotion(it) },
                    onCancelPromotion = { vm.cancelPromotion() },
                    onAnalyze = { vm.analyzeCurrentMatch() },
                    onSharePgn = { vm.shareCurrentPgn() },
                    onRematch = { act -> vm.rematch(act) },
                    onDismissResult = { vm.dismissResultDialog() }
                )

                AppRoute.ONLINE_HUB -> OnlineHubScreen(
                    settings = settings,
                    profile = profile,
                    isOnline = vm.isInternetAvailable(),
                    lastInvite = lastInvite,
                    onBack = { vm.navigateBack() },
                    onCreateInvite = { vm.createPrivateRoomInvite(it) },
                    onShareInvite = { vm.shareRoomInvite(it) },
                    onOpenMode = { vm.openMatchSetup(it) },
                    onLoadReplayPgn = { vm.analyzePgn(it) }
                )

                AppRoute.ACADEMY -> AcademyScreen(
                    settings = settings,
                    progressList = lessonProgress,
                    onBack = { vm.navigateBack() },
                    onOpenLesson = { vm.openLesson(it) }
                )

                AppRoute.LESSON_PLAY -> LessonPlayScreen(
                    state = lessonState,
                    settings = settings,
                    camera = camera,
                    onBack = { vm.navigateBack() },
                    onSquareTapped = { vm.onLessonSquareTapped(it) },
                    onCameraDelta = { dx, dy -> vm.onCameraDelta(dx, dy) },
                    onSpeakLesson = { en, hi -> vm.container.voiceManager.speak(en, hi) },
                    onNextLesson = {
                        val cur = lessonState.lesson?.number ?: 0
                        val next = ChessContentCatalog.LESSONS.getOrNull(cur) ?: ChessContentCatalog.LESSONS.first()
                        vm.openLesson(next)
                    }
                )

                AppRoute.PUZZLES -> PuzzlesScreen(
                    settings = settings,
                    progressList = puzzleProgress,
                    onBack = { vm.navigateBack() },
                    onOpenDaily = { vm.openDailyPuzzle() },
                    onOpenPuzzle = { vm.openPuzzle(it) }
                )

                AppRoute.PUZZLE_PLAY -> PuzzlePlayScreen(
                    state = puzzleState,
                    settings = settings,
                    camera = camera,
                    onBack = { vm.navigateBack() },
                    onSquareTapped = { vm.onPuzzleSquareTapped(it) },
                    onCameraDelta = { dx, dy -> vm.onCameraDelta(dx, dy) },
                    onHint = { vm.requestPuzzleHint() },
                    onNextPuzzle = {
                        val idx = ChessContentCatalog.PUZZLES.indexOfFirst { it.id == puzzleState.puzzle?.id }
                        val next = ChessContentCatalog.PUZZLES[(idx + 1) % ChessContentCatalog.PUZZLES.size]
                        vm.openPuzzle(next)
                    }
                )

                AppRoute.ANALYSIS -> AnalysisScreen(
                    settings = settings,
                    startFen = analysisStartFen,
                    moves = analysisMoves,
                    analysis = analysis,
                    isAnalyzing = isAnalyzing,
                    camera = camera,
                    onBack = { vm.navigateBack() },
                    onCameraDelta = { dx, dy -> vm.onCameraDelta(dx, dy) },
                    onImportPgn = { vm.analyzePgn(it) },
                    onShareText = { t, b -> vm.container.multiplayerManager.shareText(t, b) }
                )

                AppRoute.PROFILE -> ProfileScreen(
                    settings = settings,
                    profile = profile,
                    matches = matches,
                    completedLessons = lessonProgress.count { it.completed },
                    solvedPuzzles = puzzleProgress.count { it.solved },
                    onBack = { vm.navigateBack() },
                    onSaveProfile = { name, av -> vm.updateProfile(name, av) },
                    onReplayMatchPgn = { vm.analyzePgn(it) }
                )

                AppRoute.REWARDS -> RewardsScreen(
                    settings = settings,
                    profile = profile,
                    onBack = { vm.navigateBack() },
                    onClaimDaily = { vm.claimDailyReward() },
                    onWatchRewardedAd = { vm.watchOptionalRewardAd(it) },
                    onSelectOrUnlockTheme = { vm.selectOrUnlockTheme(it) }
                )

                AppRoute.SETTINGS -> SettingsScreen(
                    settings = settings,
                    loadedSfxCount = vm.container.soundManager.loadedAssetCount(),
                    missingAssets = vm.container.soundManager.missingAssetList(),
                    onBack = { vm.navigateBack() },
                    onUpdate = { vm.updateSettings(it) },
                    onTestSound = { vm.testSoundEvent(it) },
                    onOpenPrivacyAbout = { vm.navigateTo(AppRoute.PRIVACY_ABOUT) }
                )

                AppRoute.PRIVACY_ABOUT -> PrivacyAboutScreen(
                    settings = settings,
                    onBack = { vm.navigateBack() }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp)
        ) { data -> Snackbar(snackbarData = data) }
    }
}
