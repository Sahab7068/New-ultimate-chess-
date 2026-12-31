package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.ai.AiDifficulty
import com.example.chess.data.BoardThemes
import com.example.chess.data.GameSettings
import com.example.chess.engine.ColorSide
import com.example.chess.engine.GameStatus
import com.example.chess.engine.PieceType
import com.example.chess.engine.Square
import com.example.ui.ActiveMatchUiState
import com.example.ui.board.CameraState3D
import com.example.ui.board.ChessBoard3D
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.RoyalGold

@Composable
fun PlayMatchScreen(
    match: ActiveMatchUiState,
    settings: GameSettings,
    camera: CameraState3D,
    onBack: () -> Unit,
    onSquareTapped: (Square) -> Unit,
    onDragMoveAttempt: (Square, Square) -> Unit,
    onCaptureTargetHovered: () -> Unit,
    onCaptureTargetEscaped: (PieceType, PieceType) -> Unit,
    onCameraDelta: (Float, Float) -> Unit,
    onRotateCamera: (Float) -> Unit,
    onZoomCamera: (Float) -> Unit,
    onToggleTopView: () -> Unit,
    onFlipBoard: () -> Unit,
    onResetCamera: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onRestart: () -> Unit,
    onTogglePause: () -> Unit,
    onResign: () -> Unit,
    onOfferDraw: () -> Unit,
    onRespondDraw: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onChangeDifficulty: (AiDifficulty) -> Unit,
    onConfirmPromotion: (PieceType) -> Unit,
    onCancelPromotion: () -> Unit,
    onAnalyze: () -> Unit,
    onSharePgn: () -> Unit,
    onRematch: (Activity?) -> Unit,
    onDismissResult: () -> Unit
) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    val theme = remember(settings.selectedThemeId) { BoardThemes.byId(settings.selectedThemeId) }
    val activity = LocalContext.current as? Activity
    var showResignConfirm by remember { mutableStateOf(false) }
    var showRestartConfirm by remember { mutableStateOf(false) }
    var showLevelPicker by remember { mutableStateOf(false) }
    var showCameraControls by remember { mutableStateOf(false) }

    val checkedKingSq = remember(match.boardState, match.status) {
        if (match.status == GameStatus.CHECK ||
            match.status == GameStatus.CHECKMATE_WHITE_WINS ||
            match.status == GameStatus.CHECKMATE_BLACK_WINS
        ) match.boardState.findKing(match.boardState.turn) else null
    }

    val victorySide = remember(match.status) {
        when (match.status) {
            GameStatus.CHECKMATE_WHITE_WINS, GameStatus.RESIGNED_BLACK, GameStatus.TIMEOUT_BLACK -> ColorSide.WHITE
            GameStatus.CHECKMATE_BLACK_WINS, GameStatus.RESIGNED_WHITE, GameStatus.TIMEOUT_WHITE -> ColorSide.BLACK
            else -> null
        }
    }

    val lastMove = match.moves.lastOrNull()?.move
    val evalFraction = ((match.evalCentipawns.coerceIn(-800, 800) + 800f) / 1600f).coerceIn(0.05f, 0.95f)

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF161310))) {
        // Compact Top HUD with BOTH player timers so zero bottom height is wasted
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Surface(
                color = Color(0xC20E0C0A),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("match_back_btn")) {
                        Icon(Icons.Rounded.Home, contentDescription = "Home Menu", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(if (match.boardState.turn == ColorSide.BLACK) CrimsonEmber else Color.Gray, CircleShape)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                match.blackName,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (match.mode.usesAi) {
                                Spacer(Modifier.width(4.dp))
                                Surface(
                                    color = RoyalGold.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { showLevelPicker = true }
                                        .testTag("match_level_picker_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            match.difficulty.title(hi).uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalGold,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Icon(
                                            Icons.Rounded.ArrowDropDown,
                                            contentDescription = "Change Level",
                                            tint = RoyalGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (match.isAiThinking && match.boardState.turn == ColorSide.BLACK) {
                                CircularProgressIndicator(modifier = Modifier.size(10.dp), strokeWidth = 1.8.dp, color = RoyalGold)
                                Text(if (hi) "AI..." else "Thinking...", style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                            } else if (match.status == GameStatus.CHECK) {
                                Text(if (hi) "चेक!" else "CHECK!", style = MaterialTheme.typography.labelSmall, color = CrimsonEmber, fontWeight = FontWeight.Bold)
                            } else {
                                Text(
                                    if (match.boardState.turn == ColorSide.WHITE) (if (hi) "आपकी बारी" else "Your Turn")
                                    else (if (hi) "AI बारी" else "AI Turn"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (match.boardState.turn == ColorSide.WHITE) HoloCyan else CrimsonEmber
                                )
                            }
                        }
                    }
                    ClockPill(
                        seconds = match.blackTimeSec,
                        isUnlimited = match.isUnlimitedTime,
                        isActive = match.boardState.turn == ColorSide.BLACK && !match.status.isGameOver,
                        accent = CrimsonEmber
                    )
                    IconButton(onClick = onToggleSound, modifier = Modifier.testTag("match_sound_btn")) {
                        Icon(
                            if (settings.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Sound",
                            tint = if (settings.soundEnabled) RoyalGold else Color.Gray
                        )
                    }
                }
            }

            // Ultra-slim live engine evaluation bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CrimsonEmber.copy(alpha = 0.72f))
            ) {
                Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(evalFraction).background(HoloCyan))
            }
        }

        // Giant Full-Area Chessboard filling 100% of the space from Top HUD to Bottom Toolbar!
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            ChessBoard3D(
                boardState = match.boardState,
                theme = theme,
                camera = camera,
                selectedSquare = match.selectedSquare,
                legalMovesForSelected = match.legalMovesForSelected,
                lastMoveFrom = lastMove?.from,
                lastMoveTo = lastMove?.to,
                hintFrom = match.hintMove?.from,
                hintTo = match.hintMove?.to,
                checkedKingSquare = checkedKingSq,
                activeMoveAnim = match.lastMoveAnim,
                pieceStyle = settings.pieceStyle,
                graphicsQuality = settings.graphicsQuality,
                showLegalMoves = settings.showLegalMoves,
                showCoordinates = settings.showCoordinates,
                batterySaver = settings.batterySavingMode,
                animationSpeed = settings.animationSpeed,
                cameraSensitivity = settings.cameraSensitivity,
                victorySide = victorySide,
                interactiveEnabled = !match.status.isGameOver && !match.isPaused && !match.isAiThinking,
                kidsMode = settings.kidsMode,
                fillFullBoardRect = true,
                onSquareTapped = onSquareTapped,
                onDragMoveAttempt = onDragMoveAttempt,
                onCaptureTargetHovered = onCaptureTargetHovered,
                onCaptureTargetEscaped = onCaptureTargetEscaped,
                onCameraDelta = onCameraDelta,
                modifier = Modifier.fillMaxSize()
            )

            // Expandable floating Camera Controls Row (collapsed by default)
            if (showCameraControls) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LabeledCameraChip(Icons.Rounded.ZoomIn, if (hi) "ज़ूम+" else "In") { onZoomCamera(1.12f) }
                    LabeledCameraChip(Icons.Rounded.ZoomOut, if (hi) "ज़ूम-" else "Out") { onZoomCamera(0.89f) }
                    LabeledCameraChip(Icons.Rounded.Flip, if (hi) "पलटें" else "Flip") { onFlipBoard() }
                    LabeledCameraChip(Icons.Rounded.CenterFocusStrong, if (hi) "रीसेट" else "Reset", tint = RoyalGold) { onResetCamera() }
                }
            }

            if (match.isPaused) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xAA040A12)), contentAlignment = Alignment.Center) {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (hi) "खेल रुका हुआ है" else "Match Paused", style = MaterialTheme.typography.headlineMedium, color = RoyalGold)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = onTogglePause, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = MidnightAbyss)) {
                                Text(if (hi) "खेल जारी रखें" else "Resume Match", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Restored Royal Champion player banner card for balanced board sizing & clean bottom framing
        Surface(
            color = Color(0xC20E0C0A),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (match.boardState.turn == ColorSide.WHITE && !match.status.isGameOver)
                    HoloCyan.copy(alpha = 0.55f)
                else
                    Color.White.copy(alpha = 0.14f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("match_player_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .background(
                            if (match.boardState.turn == ColorSide.WHITE && !match.status.isGameOver) HoloCyan else Color.Gray,
                            CircleShape
                        )
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = match.whiteName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            match.status == GameStatus.CHECK && match.boardState.turn == ColorSide.WHITE ->
                                if (hi) "चेक! राजा बचाएँ" else "CHECK! Protect your King"
                            match.boardState.turn == ColorSide.WHITE ->
                                if (hi) "आपकी बारी" else "Your Turn"
                            else ->
                                if (hi) "प्रतिद्वंद्वी की बारी" else "Waiting for opponent"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (match.boardState.turn == ColorSide.WHITE) HoloCyan else Color.LightGray,
                        maxLines = 1
                    )
                }
                ClockPill(
                    seconds = match.whiteTimeSec,
                    isUnlimited = match.isUnlimitedTime,
                    isActive = match.boardState.turn == ColorSide.WHITE && !match.status.isGameOver,
                    accent = HoloCyan
                )
            }
        }

        // Compact translucent dark Action Toolbar
        Surface(
            color = Color(0xCC0D0B09),
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (match.mode.allowsUndo) {
                    LabeledActionBtn(Icons.AutoMirrored.Rounded.Undo, if (hi) "वापस" else "Undo", if (match.moves.isNotEmpty()) Color.White else Color.Gray, match.moves.isNotEmpty(), "match_undo_btn", onUndo)
                }
                LabeledActionBtn(Icons.Rounded.Lightbulb, if (hi) "संकेत" else "Hint", RoyalGold, true, "match_hint_btn", onHint)
                LabeledActionBtn(Icons.Rounded.ViewInAr, if (hi) "कैमरा" else "Camera", if (showCameraControls) RoyalGold else Color.White, true, "match_camera_toolbar_btn") { showCameraControls = !showCameraControls }
                if (match.mode.usesAi) {
                    LabeledActionBtn(Icons.Rounded.Tune, if (hi) "लेवल" else "Level", RoyalGold, true, "match_level_toolbar_btn") { showLevelPicker = true }
                }
                LabeledActionBtn(if (match.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, if (match.isPaused) (if (hi) "जारी" else "Play") else (if (hi) "रुकें" else "Pause"), Color.White, true, "match_pause_btn", onTogglePause)
                LabeledActionBtn(Icons.Rounded.Refresh, if (hi) "रीस्टार्ट" else "Restart", Color(0xFFE6DDD0), true, "match_restart_btn") { showRestartConfirm = true }
                LabeledActionBtn(Icons.Rounded.Analytics, if (hi) "जाँच" else "Stats", Color(0xFFE6DDD0), true, "match_analyze_btn", onAnalyze)
                LabeledActionBtn(Icons.Rounded.Handshake, if (hi) "ड्रॉ" else "Draw", Color.White, true, "match_draw_btn", onOfferDraw)
                LabeledActionBtn(Icons.Rounded.Share, if (hi) "शेयर" else "PGN", Color.White, true, "match_share_btn", onSharePgn)
                LabeledActionBtn(Icons.Rounded.Flag, if (hi) "हार" else "Resign", CrimsonEmber, true, "match_resign_btn") { showResignConfirm = true }
            }
        }
    }

    // 2×2 Royal Pawn Promotion Grid (never clips on compact phones!)
    if (match.pendingPromotion != null) {
        AlertDialog(
            onDismissRequest = onCancelPromotion,
            title = { Text(if (hi) "प्यादा प्रोमोशन चुनें" else "Promote Your Pawn!", color = RoyalGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PromoCard(PieceType.QUEEN, if (hi) "रानी" else "Queen", "♛", Modifier.weight(1f)) { onConfirmPromotion(PieceType.QUEEN) }
                        PromoCard(PieceType.ROOK, if (hi) "हाथी" else "Rook", "♜", Modifier.weight(1f)) { onConfirmPromotion(PieceType.ROOK) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PromoCard(PieceType.BISHOP, if (hi) "ऊँट" else "Bishop", "♝", Modifier.weight(1f)) { onConfirmPromotion(PieceType.BISHOP) }
                        PromoCard(PieceType.KNIGHT, if (hi) "घोड़ा" else "Knight", "♞", Modifier.weight(1f)) { onConfirmPromotion(PieceType.KNIGHT) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onCancelPromotion) { Text(if (hi) "रद्द करें" else "Cancel") } }
        )
    }

    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            title = { Text(if (hi) "मैच फिर से शुरू करें?" else "Restart Match?") },
            text = { Text(if (hi) "वर्तमान बोर्ड रीसेट होकर नई बाज़ी शुरू होगी।" else "This will reset the current board and start fresh.") },
            confirmButton = {
                Button(onClick = { showRestartConfirm = false; onRestart() }, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = MidnightAbyss)) {
                    Text(if (hi) "रीस्टार्ट" else "Restart")
                }
            },
            dismissButton = { TextButton(onClick = { showRestartConfirm = false }) { Text(if (hi) "नहीं" else "Cancel") } }
        )
    }

    if (showResignConfirm) {
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            title = { Text(if (hi) "क्या आप हार मानना चाहते हैं?" else "Resign Match?") },
            text = { Text(if (hi) "यह मैच समाप्त हो जाएगा।" else "Your opponent will win this match.") },
            confirmButton = {
                Button(onClick = { showResignConfirm = false; onResign() }, colors = ButtonDefaults.buttonColors(containerColor = CrimsonEmber)) {
                    Text(if (hi) "हाँ, हार मानें" else "Resign")
                }
            },
            dismissButton = { TextButton(onClick = { showResignConfirm = false }) { Text(if (hi) "खेलते रहें" else "Cancel") } }
        )
    }

    if (showLevelPicker) {
        AlertDialog(
            onDismissRequest = { showLevelPicker = false },
            title = {
                Text(
                    if (hi) "अपना लेवल चुनें" else "Choose Your Level",
                    color = RoyalGold,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (hi) "गेम शुरू में Easy पर चलता है। आप कभी भी अपना पसंदीदा लेवल बदल सकते हैं:"
                        else "Game starts on Easy by default. Switch to any level anytime:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AiDifficulty.entries.forEach { tier ->
                        val selected = tier == match.difficulty
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) HoloCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) RoyalGold else Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showLevelPicker = false
                                    onChangeDifficulty(tier)
                                }
                                .testTag("level_option_${tier.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Level ${tier.levelNumber} • ${tier.title(hi)} (${tier.approxElo})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) RoyalGold else Color.White
                                    )
                                    Text(
                                        tier.description(hi),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = EmeraldVictory, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLevelPicker = false }) {
                    Text(if (hi) "बंद करें" else "Close")
                }
            }
        )
    }

    if (match.drawOfferVisible) {
        AlertDialog(
            onDismissRequest = { onRespondDraw(false) },
            title = { Text(if (hi) "ड्रॉ का प्रस्ताव" else "Draw Offer") },
            text = { Text(if (hi) "क्या दोनों खिलाड़ी ड्रॉ पर सहमत हैं?" else "Do both players agree to a draw?") },
            confirmButton = { Button(onClick = { onRespondDraw(true) }) { Text(if (hi) "स्वीकार करें" else "Accept Draw") } },
            dismissButton = { TextButton(onClick = { onRespondDraw(false) }) { Text(if (hi) "अस्वीकार" else "Decline") } }
        )
    }

    // Victory / Defeat / Draw Result Screen with Automatic Level-Up Celebration!
    if (match.showResultDialog && match.status.isGameOver) {
        val statusTitle = when (match.status) {
            GameStatus.CHECKMATE_WHITE_WINS -> if (hi) "चेकमेट! नीली/सफेद टीम जीती" else "Checkmate! Blue/White Wins"
            GameStatus.CHECKMATE_BLACK_WINS -> if (hi) "चेकमेट! लाल/काली टीम जीती" else "Checkmate! Red/Black Wins"
            GameStatus.STALEMATE -> if (hi) "स्टेलमेट (ड्रॉ)" else "Stalemate — Draw"
            GameStatus.DRAW_REPETITION -> if (hi) "तीन बार दोहराव (ड्रॉ)" else "Threefold Repetition Draw"
            GameStatus.DRAW_FIFTY_MOVE -> if (hi) "50-चाल नियम (ड्रॉ)" else "Fifty-Move Rule Draw"
            GameStatus.DRAW_SEVENTY_FIVE_MOVE -> if (hi) "75-चाल नियम (ड्रॉ)" else "Seventy-Five Move Draw"
            GameStatus.DRAW_INSUFFICIENT_MATERIAL -> if (hi) "अपर्याप्त मोहरे (ड्रॉ)" else "Insufficient Material Draw"
            GameStatus.DRAW_AGREED -> if (hi) "आपसी सहमति से ड्रॉ" else "Draw by Agreement"
            GameStatus.RESIGNED_WHITE -> if (hi) "सफेद ने हार मानी" else "White Resigned"
            GameStatus.RESIGNED_BLACK -> if (hi) "काले ने हार मानी" else "Black Resigned"
            GameStatus.TIMEOUT_WHITE -> if (hi) "सफेद का समय समाप्त" else "White Out of Time"
            GameStatus.TIMEOUT_BLACK -> if (hi) "काले का समय समाप्त" else "Black Out of Time"
            else -> "Match Over"
        }

        AlertDialog(
            onDismissRequest = onDismissResult,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(statusTitle, style = MaterialTheme.typography.headlineMedium, color = RoyalGold)
                    if (match.leveledUpTo != null) {
                        Surface(
                            color = EmeraldVictory.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmeraldVictory)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = EmeraldVictory, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (hi) "नया स्तर अनलॉक: लेवल ${match.leveledUpTo}!" else "LEVEL UP! Level ${match.leveledUpTo} Unlocked!",
                                    color = EmeraldVictory,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            },
            text = {
                Text(
                    if (hi) "कुल चालें: ${match.moves.size}. मैच इतिहास में सहेजा गया!"
                    else "Total moves: ${match.moves.size}. Saved to your offline match history!"
                )
            },
            confirmButton = {
                Button(
                    onClick = { onRematch(activity) },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = MidnightAbyss)
                ) {
                    Text(
                        if (match.leveledUpTo != null) {
                            if (hi) "लेवल ${match.leveledUpTo} खेलें" else "Play Level ${match.leveledUpTo}"
                        } else {
                            if (hi) "फिर से खेलें" else "Rematch"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                Row {
                    OutlinedButton(onClick = { onDismissResult(); onAnalyze() }) {
                        Text(if (hi) "विश्लेषण" else "Analyze")
                    }
                    Spacer(Modifier.width(6.dp))
                    TextButton(onClick = { onDismissResult(); onBack() }) {
                        Text(if (hi) "होम" else "Home")
                    }
                }
            }
        )
    }
}

@Composable
private fun PromoCard(type: PieceType, label: String, glyph: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(glyph, fontSize = 28.sp, color = RoyalGold)
            Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
    }
}

@Composable
private fun ClockPill(seconds: Int, isUnlimited: Boolean, isActive: Boolean, accent: Color) {
    val label = if (isUnlimited) "∞" else "%02d:%02d".format(seconds / 60, seconds % 60)
    Surface(
        color = if (isActive) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isActive) accent else Color.Transparent)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isActive && !isUnlimited && seconds <= 10) CrimsonEmber else if (isActive) Color.White else Color.LightGray,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun LabeledCameraChip(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0xB80F0D0B),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
        }
    }
}

@Composable
private fun LabeledActionBtn(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 9.sp, color = tint, maxLines = 1)
    }
}
