package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.data.BoardThemes
import com.example.chess.data.ChessContentCatalog
import com.example.chess.data.GameSettings
import com.example.chess.engine.ChessRulesEngine
import com.example.chess.engine.GameAnalysisResult
import com.example.chess.engine.MoveQuality
import com.example.chess.engine.RecordedMove
import com.example.ui.board.CameraState3D
import com.example.ui.board.ChessBoard3D
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.RoyalGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    settings: GameSettings,
    startFen: String,
    moves: List<RecordedMove>,
    analysis: GameAnalysisResult?,
    isAnalyzing: Boolean,
    camera: CameraState3D,
    onBack: () -> Unit,
    onCameraDelta: (Float, Float) -> Unit,
    onImportPgn: (String) -> Unit,
    onShareText: (String, String) -> Unit
) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    val theme = remember(settings.selectedThemeId) { BoardThemes.byId(settings.selectedThemeId) }
    var currentPly by remember(moves) { mutableIntStateOf(moves.size) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pgnInput by remember { mutableStateOf("") }

    val displayedBoard = remember(startFen, moves, currentPly) {
        if (currentPly <= 0 || moves.isEmpty()) {
            runCatching { ChessRulesEngine.fromFen(startFen) }.getOrElse { ChessRulesEngine.initialBoard() }
        } else {
            val rec = moves[(currentPly - 1).coerceIn(0, moves.lastIndex)]
            runCatching { ChessRulesEngine.fromFen(rec.fenAfter) }.getOrElse { ChessRulesEngine.initialBoard() }
        }
    }

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(if (hi) "गेम विश्लेषण व रीप्ले" else "Analysis & Replay", color = RoyalGold, style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) } },
                actions = {
                    IconButton(onClick = { showImportDialog = true }) { Icon(Icons.Rounded.UploadFile, "Import PGN", tint = HoloCyan) }
                    IconButton(onClick = {
                        val pgn = ChessRulesEngine.toPgn(moves, startFen = startFen)
                        onShareText("Export PGN", pgn)
                    }) { Icon(Icons.Rounded.Share, "Export PGN", tint = RoyalGold) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (moves.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (hi) "अभी कोई मैच लोड नहीं है" else "No match loaded yet", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                        Text(if (hi) "प्रसिद्ध मैच रीप्ले करें या PGN पेस्ट करें:" else "Load a classic grandmaster game or import a PGN:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ChessContentCatalog.CLASSIC_REPLAYS.forEach { game ->
                            OutlinedButton(onClick = { onImportPgn(game.pgn) }, modifier = Modifier.fillMaxWidth()) {
                                Text("${game.title} (${game.year})")
                            }
                        }
                    }
                }
            } else {
                // Interactive 3D replay board
                Box(modifier = Modifier.fillMaxWidth().height(290.dp)) {
                    ChessBoard3D(
                        boardState = displayedBoard,
                        theme = theme,
                        camera = camera,
                        selectedSquare = null,
                        legalMovesForSelected = emptyList(),
                        lastMoveFrom = if (currentPly > 0) moves[currentPly - 1].move.from else null,
                        lastMoveTo = if (currentPly > 0) moves[currentPly - 1].move.to else null,
                        hintFrom = null,
                        hintTo = null,
                        checkedKingSquare = null,
                        activeMoveAnim = null,
                        pieceStyle = settings.pieceStyle,
                        graphicsQuality = settings.graphicsQuality,
                        showLegalMoves = false,
                        showCoordinates = true,
                        batterySaver = settings.batterySavingMode,
                        animationSpeed = settings.animationSpeed,
                        cameraSensitivity = settings.cameraSensitivity,
                        onSquareTapped = {},
                        onCameraDelta = onCameraDelta
                    )
                }

                // Replay stepper bar
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { currentPly = 0 }) { Icon(Icons.Rounded.FirstPage, "Start") }
                        IconButton(onClick = { currentPly = (currentPly - 1).coerceAtLeast(0) }) { Icon(Icons.AutoMirrored.Rounded.NavigateBefore, "Prev") }
                        Text("Ply $currentPly / ${moves.size}", style = MaterialTheme.typography.labelLarge, color = RoyalGold)
                        IconButton(onClick = { currentPly = (currentPly + 1).coerceAtMost(moves.size) }) { Icon(Icons.AutoMirrored.Rounded.NavigateNext, "Next") }
                        IconButton(onClick = { currentPly = moves.size }) { Icon(Icons.Rounded.LastPage, "End") }
                    }
                }

                // FEN export button
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onShareText("Export FEN", ChessRulesEngine.toFen(displayedBoard)) }, modifier = Modifier.weight(1f)) {
                        Text(if (hi) "FEN कॉपी/शेयर" else "Export FEN")
                    }
                    OutlinedButton(onClick = { showImportDialog = true }, modifier = Modifier.weight(1f)) {
                        Text(if (hi) "PGN इम्पोर्ट" else "Import PGN")
                    }
                }

                if (isAnalyzing) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = HoloCyan)
                        Spacer(Modifier.width(12.dp))
                        Text(if (hi) "शतरंज इंजन चालों का विश्लेषण कर रहा है..." else "Analyzing moves with local chess engine...", color = HoloCyan)
                    }
                }

                if (analysis != null) {
                    // Accuracy & Opening Card
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(analysis.openingName, style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(if (hi) "नीला/सफेद सटीकता" else "White Accuracy", style = MaterialTheme.typography.labelSmall, color = HoloCyan)
                                    Text("${analysis.whiteAccuracy}%", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                    Text("? ${analysis.whiteMistakes}  ?? ${analysis.whiteBlunders}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(if (hi) "लाल/काला सटीकता" else "Black Accuracy", style = MaterialTheme.typography.labelSmall, color = CrimsonEmber)
                                    Text("${analysis.blackAccuracy}%", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                    Text("? ${analysis.blackMistakes}  ?? ${analysis.blackBlunders}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    // Evaluation Graph Canvas
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(if (hi) "मूल्यांकन ग्राफ़" else "Position Evaluation Graph", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Spacer(Modifier.height(8.dp))
                            Canvas(modifier = Modifier.fillMaxWidth().height(110.dp).background(Color(0xFF0A1422), RoundedCornerShape(10.dp))) {
                                val midY = size.height / 2f
                                drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, midY), Offset(size.width, midY), 1.5f)
                                val pts = analysis.evalCurve
                                if (pts.size >= 2) {
                                    val path = Path()
                                    pts.forEachIndexed { idx, cp ->
                                        val x = idx.toFloat() / (pts.size - 1) * size.width
                                        val norm = (cp.coerceIn(-1000, 1000) / 1000f)
                                        val y = midY - norm * (size.height * 0.44f)
                                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(path, HoloCyan, style = Stroke(width = 3.5f))
                                }
                            }
                        }
                    }

                    // Move-by-Move Quality Strip
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        analysis.moves.forEach { am ->
                            val badgeColor = when (am.quality) {
                                MoveQuality.BEST -> EmeraldVictory
                                MoveQuality.GOOD -> HoloCyan
                                MoveQuality.INACCURACY -> RoyalGold
                                MoveQuality.MISTAKE -> AmberWarning
                                MoveQuality.BLUNDER -> CrimsonEmber
                            }
                            Surface(
                                color = badgeColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (currentPly - 1 == am.plyIndex) Color.White else badgeColor)
                            ) {
                                TextButton(onClick = { currentPly = am.plyIndex + 1 }) {
                                    Text("${am.san} (${am.quality.name.first()})", color = badgeColor, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(if (hi) "PGN इम्पोर्ट करें" else "Import PGN") },
            text = {
                OutlinedTextField(
                    value = pgnInput,
                    onValueChange = { pgnInput = it },
                    label = { Text("Paste PGN moves (e.g. 1. e4 e5 2. Nf3 Nc6)") },
                    minLines = 3,
                    maxLines = 6
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pgnInput.isNotBlank()) onImportPgn(pgnInput)
                    showImportDialog = false
                }) { Text(if (hi) "लोड करें" else "Analyze") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } }
        )
    }
}
