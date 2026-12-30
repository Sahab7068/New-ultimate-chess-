package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.data.BoardThemes
import com.example.chess.data.ChessContentCatalog
import com.example.chess.data.ChessPuzzle
import com.example.chess.data.GameSettings
import com.example.chess.data.PuzzleCategory
import com.example.chess.data.PuzzleProgressEntity
import com.example.chess.engine.Square
import com.example.ui.PuzzlePlayState
import com.example.ui.board.CameraState3D
import com.example.ui.board.ChessBoard3D
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.RoyalGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzlesScreen(
    settings: GameSettings,
    progressList: List<PuzzleProgressEntity>,
    onBack: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenPuzzle: (ChessPuzzle) -> Unit
) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    var selectedCat by remember { mutableStateOf<PuzzleCategory?>(null) }
    val solvedSet = remember(progressList) { progressList.filter { it.solved }.map { it.puzzleId }.toSet() }
    val filtered = remember(selectedCat) {
        if (selectedCat == null) ChessContentCatalog.PUZZLES else ChessContentCatalog.PUZZLES.filter { it.category == selectedCat }
    }

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(if (hi) "शतरंज पज़ल (${solvedSet.size}/${ChessContentCatalog.PUZZLES.size})" else "Chess Puzzles (${solvedSet.size}/${ChessContentCatalog.PUZZLES.size})", color = RoyalGold, style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCat == null,
                    onClick = { selectedCat = null },
                    label = { Text(if (hi) "सभी" else "All") }
                )
                PuzzleCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        label = { Text(if (hi) cat.titleHi else cat.titleEn) }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CrimsonEmber.copy(alpha = 0.2f)),
                        border = BorderStroke(1.5.dp, RoyalGold),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenDaily() }
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CalendarToday, null, tint = RoyalGold, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (hi) "आज की विशेष पहेली" else "Daily Featured Puzzle", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                                Text(if (hi) "हल करें और बोनस XP व सितारे जीतें!" else "Solve today's challenge for streak XP!", color = Color.White)
                            }
                        }
                    }
                }

                items(filtered, key = { it.id }) { puz ->
                    val solved = puz.id in solvedSet
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, if (solved) EmeraldVictory.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenPuzzle(puz) }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(38.dp).background(
                                    if (solved) EmeraldVictory.copy(alpha = 0.2f) else HoloCyan.copy(alpha = 0.2f),
                                    CircleShape
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (solved) Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldVictory)
                                else Text("${puz.difficulty}★", color = HoloCyan, style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(puz.title(hi), style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    if (hi) puz.category.titleHi else puz.category.titleEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.Star, null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("+${puz.rewardStars}", color = RoyalGold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzlePlayScreen(
    state: PuzzlePlayState,
    settings: GameSettings,
    camera: CameraState3D,
    onBack: () -> Unit,
    onSquareTapped: (Square) -> Unit,
    onCameraDelta: (Float, Float) -> Unit,
    onHint: () -> Unit,
    onNextPuzzle: () -> Unit
) {
    BackHandler { onBack() }
    val puzzle = state.puzzle ?: return
    val hi = settings.isHindi
    val theme = remember(settings.selectedThemeId) { BoardThemes.byId(settings.selectedThemeId) }

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(puzzle.title(hi), color = RoyalGold, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) } },
                actions = {
                    IconButton(onClick = onHint) { Icon(Icons.Rounded.Lightbulb, "Hint", tint = RoyalGold) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(puzzle.prompt(hi), style = MaterialTheme.typography.titleMedium, color = HoloCyan)
                    state.feedbackText?.let { fb ->
                        Spacer(Modifier.height(4.dp))
                        Text(fb, color = if (state.solved) EmeraldVictory else RoyalGold, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ChessBoard3D(
                    boardState = state.boardState,
                    theme = theme,
                    camera = camera,
                    selectedSquare = state.selectedSquare,
                    legalMovesForSelected = state.legalMoves,
                    lastMoveFrom = state.lastAnim?.from,
                    lastMoveTo = state.lastAnim?.to,
                    hintFrom = state.hintMove?.from,
                    hintTo = state.hintMove?.to,
                    checkedKingSquare = null,
                    activeMoveAnim = state.lastAnim,
                    pieceStyle = settings.pieceStyle,
                    graphicsQuality = settings.graphicsQuality,
                    showLegalMoves = true,
                    showCoordinates = true,
                    batterySaver = settings.batterySavingMode,
                    animationSpeed = settings.animationSpeed,
                    cameraSensitivity = settings.cameraSensitivity,
                    onSquareTapped = onSquareTapped,
                    onCameraDelta = onCameraDelta
                )
            }

            if (state.solved) {
                Button(
                    onClick = onNextPuzzle,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldVictory, contentColor = MidnightAbyss),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(14.dp).height(50.dp)
                ) {
                    Text(if (hi) "अगली पहेली (+${puzzle.rewardStars} सितारे)" else "Next Puzzle (+${puzzle.rewardStars} Stars)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
