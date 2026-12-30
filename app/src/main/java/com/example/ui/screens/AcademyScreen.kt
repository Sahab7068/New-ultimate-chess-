package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.chess.data.BoardThemes
import com.example.chess.data.ChessContentCatalog
import com.example.chess.data.ChessLesson
import com.example.chess.data.GameSettings
import com.example.chess.data.LessonProgressEntity
import com.example.chess.engine.Square
import com.example.ui.LessonPlayState
import com.example.ui.board.CameraState3D
import com.example.ui.board.ChessBoard3D
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.HoloCyan
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.RoyalGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademyScreen(
    settings: GameSettings,
    progressList: List<LessonProgressEntity>,
    onBack: () -> Unit,
    onOpenLesson: (ChessLesson) -> Unit
) {
    BackHandler { onBack() }
    val hi = settings.isHindi
    val completedSet = remember(progressList) { progressList.filter { it.completed }.map { it.lessonId }.toSet() }
    val ratio = completedSet.size.toFloat() / ChessContentCatalog.LESSONS.size.coerceAtLeast(1)

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text(if (hi) "शतरंज अकादमी" else "Chess Academy", style = MaterialTheme.typography.headlineMedium, color = RoyalGold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_academy_banner) else null
                Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                        AsyncImage(
                            model = R.drawable.img_academy_banner,
                            contentDescription = "Chess Academy",
                            placeholder = preview,
                            error = preview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = Color(0xCC09131F),
                            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    if (hi) "प्रगति: ${completedSet.size} / ${ChessContentCatalog.LESSONS.size} पाठ पूर्ण"
                                    else "Progress: ${completedSet.size} / ${ChessContentCatalog.LESSONS.size} lessons mastered",
                                    color = RoyalGold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = EmeraldVictory,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.fillMaxWidth().height(8.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(ChessContentCatalog.LESSONS, key = { it.id }) { lesson ->
                val done = lesson.id in completedSet
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, if (done) EmeraldVictory.copy(alpha = 0.6f) else HoloCyan.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenLesson(lesson) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(if (done) EmeraldVictory.copy(alpha = 0.2f) else RoyalGold.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldVictory)
                            } else {
                                Text("${lesson.number}", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.title(hi), style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(lesson.categoryEn, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("+${lesson.rewardStars}", color = RoyalGold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonPlayScreen(
    state: LessonPlayState,
    settings: GameSettings,
    camera: CameraState3D,
    onBack: () -> Unit,
    onSquareTapped: (Square) -> Unit,
    onCameraDelta: (Float, Float) -> Unit,
    onSpeakLesson: (String, String) -> Unit,
    onNextLesson: () -> Unit
) {
    BackHandler { onBack() }
    val lesson = state.lesson ?: return
    val hi = settings.isHindi
    val theme = remember(settings.selectedThemeId) { BoardThemes.byId(settings.selectedThemeId) }

    Scaffold(
        containerColor = MidnightAbyss,
        topBar = {
            TopAppBar(
                title = { Text("${lesson.number}. ${lesson.title(hi)}", color = RoyalGold, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) } },
                actions = {
                    IconButton(onClick = { onSpeakLesson(lesson.explanationEn, lesson.explanationHi) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Speak", tint = HoloCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(lesson.explanation(hi), style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        lesson.taskPrompt(hi),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.solved) EmeraldVictory else HoloCyan
                    )
                    state.feedbackText?.let { fb ->
                        Spacer(Modifier.height(4.dp))
                        Text(fb, style = MaterialTheme.typography.bodyMedium, color = if (state.solved) EmeraldVictory else RoyalGold)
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
                    hintFrom = null,
                    hintTo = null,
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
                    onClick = onNextLesson,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldVictory, contentColor = MidnightAbyss),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(14.dp).height(50.dp)
                ) {
                    Text(if (hi) "अगला पाठ (+${lesson.rewardStars} सितारे)" else "Next Lesson (+${lesson.rewardStars} Stars)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
