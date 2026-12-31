package com.example.ui.board

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.chess.data.BoardThemeSpec
import com.example.chess.data.GraphicsQuality
import com.example.chess.data.PieceRenderStyle
import com.example.chess.engine.BoardState
import com.example.chess.engine.ChessMove
import com.example.chess.engine.ChessPiece
import com.example.chess.engine.ChessRulesEngine
import com.example.chess.engine.ColorSide
import com.example.chess.engine.PieceType
import com.example.chess.engine.Square
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class MoveAnimationEvent(
    val id: Long,
    val piece: ChessPiece,
    val from: Square,
    val to: Square,
    val isCapture: Boolean,
    val isPromotion: Boolean = false,
    val capturedColor: ColorSide? = null,
    val capturedPiece: ChessPiece? = null,
    val durationSec: Float = 1.55f,
    val impactProgress: Float = 0.64f,
    val syncToRealTime: Boolean = false
)

private data class FxParticle(
    val startWx: Float,
    val startWz: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val color: Color,
    val size: Float
)

@Composable
fun ChessBoard3D(
    boardState: BoardState,
    theme: BoardThemeSpec,
    camera: CameraState3D,
    selectedSquare: Square?,
    legalMovesForSelected: List<ChessMove>,
    lastMoveFrom: Square?,
    lastMoveTo: Square?,
    hintFrom: Square?,
    hintTo: Square?,
    checkedKingSquare: Square?,
    activeMoveAnim: MoveAnimationEvent?,
    pieceStyle: PieceRenderStyle,
    graphicsQuality: GraphicsQuality,
    showLegalMoves: Boolean,
    showCoordinates: Boolean,
    batterySaver: Boolean,
    animationSpeed: Float,
    cameraSensitivity: Float,
    victorySide: ColorSide? = null,
    interactiveEnabled: Boolean = true,
    kidsMode: Boolean = false,
    fillFullBoardRect: Boolean = false,
    onSquareTapped: (Square) -> Unit,
    onDragMoveAttempt: ((Square, Square) -> Unit)? = null,
    onCaptureTargetHovered: (() -> Unit)? = null,
    onCaptureTargetEscaped: ((PieceType, PieceType) -> Unit)? = null,
    onCameraDelta: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var clockPhase by remember { mutableFloatStateOf(0f) }
    var moveProgress by remember { mutableFloatStateOf(1f) }
    var lastAnimId by remember { mutableStateOf(-1L) }
    var particles by remember { mutableStateOf<List<FxParticle>>(emptyList()) }
    var particleTime by remember { mutableFloatStateOf(1f) }
    var promoGlowSquare by remember { mutableStateOf<Square?>(null) }
    var swordSlashSquare by remember { mutableStateOf<Square?>(null) }
    var swordSlashFrom by remember { mutableStateOf<Square?>(null) }
    var swordSlashProgress by remember { mutableFloatStateOf(1f) }
    var captureSplashSquare by remember { mutableStateOf<Square?>(null) }
    var captureSplashAlpha by remember { mutableFloatStateOf(0f) }
    var captureFxTriggeredForAnimId by remember { mutableStateOf(-1L) }
    var lastHoveredCaptureSq by remember { mutableStateOf<Square?>(null) }
    var targetedEscapeAttacker by remember { mutableStateOf<PieceType?>(null) }
    var targetedEscapeVictim by remember { mutableStateOf<PieceType?>(null) }

    // Real 3D drag-and-drop state
    var draggedFrom by remember { mutableStateOf<Square?>(null) }
    var dragPointerOffset by remember { mutableStateOf<Offset?>(null) }
    var dragHoverSquare by remember { mutableStateOf<Square?>(null) }
    var dragLegalTargets by remember { mutableStateOf<Set<Square>>(emptySet()) }

    LaunchedEffect(activeMoveAnim?.id) {
        val anim = activeMoveAnim ?: return@LaunchedEffect
        if (anim.id == lastAnimId) return@LaunchedEffect
        lastAnimId = anim.id
        moveProgress = 0f
        promoGlowSquare = if (anim.isPromotion) anim.to else null
        if (anim.isPromotion && !anim.isCapture) {
            val tx = anim.to.file - 3.5f
            val tz = 3.5f - anim.to.rank
            particles = List(22) { i ->
                val ang = (i / 22f) * 2f * PI.toFloat()
                FxParticle(
                    startWx = tx,
                    startWz = tz,
                    vx = cos(ang) * (0.75f + (i % 4) * 0.34f),
                    vy = 1.45f + (i % 3) * 0.42f,
                    vz = sin(ang) * (0.75f + (i % 4) * 0.34f),
                    color = if (i % 2 == 0) Color(0xFFFFD86B) else Color(0xFFFFF0A6),
                    size = 3.5f + (i % 3) * 2.4f
                )
            }
            particleTime = 0f
        }
    }

    // Trigger celebration confetti on Victory / Checkmate!
    LaunchedEffect(victorySide) {
        if (victorySide != null) {
            val c1 = if (victorySide == ColorSide.WHITE) Color(0xFF42E6FF) else Color(0xFFFF7A29)
            particles = List(36) { i ->
                val ang = (i / 36f) * 2f * PI.toFloat()
                FxParticle(
                    startWx = 0f,
                    startWz = 0f,
                    vx = cos(ang) * (1.5f + (i % 5) * 0.65f),
                    vy = 2.6f + (i % 4) * 0.55f,
                    vz = sin(ang) * (1.5f + (i % 5) * 0.65f),
                    color = when (i % 3) {
                        0 -> c1
                        1 -> Color(0xFFFFD86B)
                        else -> Color(0xFFFFFFFF)
                    },
                    size = 4.5f + (i % 3) * 2.2f
                )
            }
            particleTime = 0f
        }
    }

    LaunchedEffect(batterySaver, animationSpeed) {
        var prevNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (prevNanos != 0L) {
                    val dt = ((nanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    if (!batterySaver) clockPhase += dt
                    if (moveProgress < 1f) {
                        val anim = activeMoveAnim
                        val duration = if (anim != null && anim.syncToRealTime) {
                            anim.durationSec
                        } else {
                            val baseDuration = anim?.durationSec ?: 1.55f
                            baseDuration / animationSpeed.coerceIn(0.4f, 2.0f)
                        }
                        val impactAt = anim?.impactProgress ?: 0.64f
                        moveProgress = (moveProgress + dt / duration).coerceAtMost(1f)
                        // Fire Talwar slash + crimson splatter ONLY once the full scream finishes & blade strikes!
                        if (anim != null && anim.isCapture && moveProgress >= impactAt && captureFxTriggeredForAnimId != anim.id) {
                            captureFxTriggeredForAnimId = anim.id
                            swordSlashSquare = anim.to
                            swordSlashFrom = anim.from
                            swordSlashProgress = 0f
                            captureSplashSquare = anim.to
                            captureSplashAlpha = 1f
                            val tx = anim.to.file - 3.5f
                            val tz = 3.5f - anim.to.rank
                            particles = List(30) { i ->
                                val ang = (i / 30f) * 2f * PI.toFloat() + (i % 3) * 0.14f
                                val pColor = if (kidsMode) {
                                    when (i % 3) {
                                        0 -> Color(0xFFFF6B4A)
                                        1 -> Color(0xFFFFB703)
                                        else -> Color(0xFFFFFFFF)
                                    }
                                } else {
                                    when (i % 4) {
                                        0 -> Color(0xFFB3121E)
                                        1 -> Color(0xFFD91E2A)
                                        2 -> Color(0xFF7D0A12)
                                        else -> Color(0xFFFFD27D)
                                    }
                                }
                                FxParticle(
                                    startWx = tx,
                                    startWz = tz,
                                    vx = cos(ang) * (0.75f + (i % 5) * 0.34f),
                                    vy = 1.45f + (i % 4) * 0.42f,
                                    vz = sin(ang) * (0.75f + (i % 5) * 0.34f),
                                    color = pColor,
                                    size = 3.8f + (i % 4) * 2.2f
                                )
                            }
                            particleTime = 0f
                        }
                    } else if (promoGlowSquare != null && particleTime >= 1f) {
                        promoGlowSquare = null
                    }
                    if (swordSlashProgress < 1f) {
                        swordSlashProgress = (swordSlashProgress + dt / 0.72f).coerceAtMost(1f)
                    }
                    if (captureSplashAlpha > 0f) {
                        captureSplashAlpha = (captureSplashAlpha - dt / 2.2f).coerceAtLeast(0f)
                    }
                    if (particleTime < 1f) {
                        particleTime = (particleTime + dt / 1.15f).coerceAtMost(1f)
                    }
                }
                prevNanos = nanos
            }
        }
    }

    val legalDestSet = remember(legalMovesForSelected, dragLegalTargets) {
        if (draggedFrom != null) dragLegalTargets else legalMovesForSelected.map { it.to }.toSet()
    }
    val captureDestSet = remember(legalMovesForSelected) {
        legalMovesForSelected.filter { it.capturedPiece != null || it.isEnPassant }.map { it.to }.toSet()
    }

    val projectorHolder = remember { mutableStateOf<BoardProjector3D?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        // Natural fantasy stone, aged wood & meadow battlefield environment (no green glass panel!)
        Image(
            painter = painterResource(id = R.drawable.img_battlefield_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(camera, boardState, selectedSquare, interactiveEnabled) {
                detectTapGestures { offset ->
                    val proj = projectorHolder.value ?: return@detectTapGestures
                    val hit = proj.hitTestSquare(offset)
                    if (hit != null) onSquareTapped(Square(hit.first, hit.second))
                }
            }
            .pointerInput(cameraSensitivity, boardState, interactiveEnabled, onDragMoveAttempt) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        targetedEscapeAttacker = null
                        targetedEscapeVictim = null
                        val proj = projectorHolder.value ?: return@detectDragGestures
                        if (interactiveEnabled && onDragMoveAttempt != null) {
                            val hit = proj.hitTestSquare(startOffset)
                            if (hit != null) {
                                val sq = Square(hit.first, hit.second)
                                val piece = boardState[sq]
                                if (piece != null && piece.color == boardState.turn) {
                                    val legal = ChessRulesEngine.generateLegalMovesFrom(boardState, sq)
                                    if (legal.isNotEmpty()) {
                                        draggedFrom = sq
                                        dragPointerOffset = startOffset
                                        dragHoverSquare = sq
                                        dragLegalTargets = legal.map { it.to }.toSet()
                                        onSquareTapped(sq)
                                        return@detectDragGestures
                                    }
                                }
                            }
                        }
                        draggedFrom = null
                        dragPointerOffset = null
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val fromSq = draggedFrom
                        if (fromSq != null) {
                            val proj = projectorHolder.value
                            dragPointerOffset = change.position
                            val hit = proj?.hitTestSquare(change.position)
                            val hoverSq = hit?.let { Square(it.first, it.second) }
                            dragHoverSquare = hoverSq
                            val attackerPiece = boardState[fromSq]
                            val isEnPassantHover = hoverSq != null &&
                                hoverSq == boardState.enPassantSquare &&
                                attackerPiece?.type == PieceType.PAWN &&
                                hoverSq in dragLegalTargets
                            val hoveredVictim = when {
                                hoverSq != null && hoverSq in dragLegalTargets && boardState[hoverSq] != null -> boardState[hoverSq]
                                isEnPassantHover && hoverSq != null -> boardState[Square(hoverSq.file, fromSq.rank)]
                                else -> null
                            }
                            // Play 'Ammi bacha le re!' scream immediately when targeting an enemy capture square
                            if (hoverSq != null && hoverSq != lastHoveredCaptureSq && hoveredVictim != null) {
                                lastHoveredCaptureSq = hoverSq
                                if (attackerPiece != null) {
                                    targetedEscapeAttacker = attackerPiece.type
                                    targetedEscapeVictim = hoveredVictim.type
                                }
                                onCaptureTargetHovered?.invoke()
                            } else if (hoverSq == null || hoveredVictim == null) {
                                lastHoveredCaptureSq = null
                            }
                        }
                        // Board rotation is locked/fixed so the straight wooden board never twists!
                    },
                    onDragEnd = {
                        val from = draggedFrom
                        val to = dragHoverSquare
                        val isLegalMove = from != null && to != null && to in dragLegalTargets && from != to
                        val attackerPiece = from?.let { boardState[it] }
                        val isEnPassantDrop = from != null && to != null && isLegalMove &&
                            to == boardState.enPassantSquare &&
                            attackerPiece?.type == PieceType.PAWN
                        val isCaptureDrop = to != null && isLegalMove && (boardState[to] != null || isEnPassantDrop)

                        val escAttacker = targetedEscapeAttacker
                        val escVictim = targetedEscapeVictim
                        if (!isCaptureDrop && escAttacker != null && escVictim != null) {
                            onCaptureTargetEscaped?.invoke(escAttacker, escVictim)
                        }
                        if (from != null && to != null && isLegalMove) {
                            onDragMoveAttempt?.invoke(from, to)
                        }
                        draggedFrom = null
                        dragPointerOffset = null
                        dragHoverSquare = null
                        dragLegalTargets = emptySet()
                        lastHoveredCaptureSq = null
                        targetedEscapeAttacker = null
                        targetedEscapeVictim = null
                    },
                    onDragCancel = {
                        val escAttacker = targetedEscapeAttacker
                        val escVictim = targetedEscapeVictim
                        if (escAttacker != null && escVictim != null) {
                            onCaptureTargetEscaped?.invoke(escAttacker, escVictim)
                        }
                        draggedFrom = null
                        dragPointerOffset = null
                        dragHoverSquare = null
                        dragLegalTargets = emptySet()
                        lastHoveredCaptureSq = null
                        targetedEscapeAttacker = null
                        targetedEscapeVictim = null
                    }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        val (baseUnit, vUnit, cx, cy) = if (fillFullBoardRect && camera.isTopView) {
            val halfBoard = 4.44f
            val cw = (w * 0.97f) / (halfBoard * 2f)
            val rawCh = (h * 0.96f) / (halfBoard * 2f)
            val ch = min(rawCh, cw * 1.12f)
            QuadFit(cw, ch, w * 0.5f, h * 0.5f)
        } else {
            val (u, px, py) = computeAutoFitProjection(w, h, camera)
            QuadFit(u, u, px, py)
        }
        val projector = BoardProjector3D(cx, cy, baseUnit, camera, verticalUnitPx = vUnit)
        projectorHolder.value = projector

        // 1. Subtle natural atmospheric vignette & theme tint (zero green glass panel!)
        drawFantasyAtmosphereOverlay(theme, clockPhase, graphicsQuality != GraphicsQuality.LOW, camera.isTopView)

        // 2. Grounded soft stone contact shadow & carved wood/stone rim under the plinth
        drawBoardGroundShadowAndRim(projector, theme, camera.isTopView, fillFullBoardRect)

        // 3. Depth-sorted raised carved stone plinth walls (fixes 360° orbit overlap!)
        drawStoneBoardPlinthDepthSorted(projector, theme, camera.isTopView, fillFullBoardRect)

        // 4. All 64 marble/stone textured squares + highlights
        for (rank in 7 downTo 0) {
            for (file in 0..7) {
                val sq = Square(file, rank)
                val p0 = projector.boardCorner(file, rank)
                val p1 = projector.boardCorner(file + 1, rank)
                val p2 = projector.boardCorner(file + 1, rank + 1)
                val p3 = projector.boardCorner(file, rank + 1)
                val path = Path().apply {
                    moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); close()
                }
                val baseColor = if (sq.isLight) theme.lightSquare else theme.darkSquare
                drawPath(path, baseColor)

                // Realistic straight wood grain lines matching the classic wooden reference boards
                if (graphicsQuality != GraphicsQuality.LOW) {
                    val grainCol = if (sq.isLight) Color(0x1D5C3818) else Color(0x1E261408)
                    val grainCount = 5
                    for (g in 1..grainCount) {
                        val t = g / (grainCount + 1f)
                        val gx0 = p0.x + (p1.x - p0.x) * t
                        val gy0 = p0.y + (p1.y - p0.y) * t
                        val gx1 = p3.x + (p2.x - p3.x) * t
                        val gy1 = p3.y + (p2.y - p3.y) * t
                        drawLine(grainCol, Offset(gx0, gy0), Offset(gx1, gy1), strokeWidth = 1.15f)
                    }
                }

                // Crisp square seam border
                drawPath(path, Color.Black.copy(alpha = 0.08f), style = Stroke(width = 0.9f))

                if (sq == lastMoveFrom || sq == lastMoveTo) drawPath(path, Color(0xFFF0C35E).copy(alpha = 0.44f))
                if (sq == selectedSquare) drawPath(path, Color(0xFF42E6FF).copy(alpha = 0.50f))
                if (sq == dragHoverSquare && sq in dragLegalTargets) drawPath(path, Color(0xFF4ADE80).copy(alpha = 0.55f))
                if (sq == hintFrom || sq == hintTo) drawPath(path, Color(0xFF4ADE80).copy(alpha = 0.46f))
                if (sq == checkedKingSquare) drawPath(path, Color(0xFFFF2E2E).copy(alpha = 0.52f))

                if (showLegalMoves && sq in legalDestSet) {
                    val center = Offset((p0.x + p1.x + p2.x + p3.x) * 0.25f, (p0.y + p1.y + p2.y + p3.y) * 0.25f)
                    val dotR = baseUnit * 0.17f * camera.zoom
                    val isCap = sq in captureDestSet || boardState[sq] != null
                    if (isCap) {
                        drawCircle(Color(0xFFFF4D38).copy(alpha = 0.88f), dotR * 1.9f, center, style = Stroke(width = 3.8f))
                        drawCircle(Color(0xFFFFC107).copy(alpha = 0.35f), dotR * 1.45f, center)
                    } else {
                        drawCircle(Color(0xFF42E6FF).copy(alpha = 0.90f), dotR, center)
                        drawCircle(Color.White.copy(alpha = 0.78f), dotR * 0.45f, center)
                    }
                }
            }
        }

        // 5. Crisp carved A-H & 1-8 coordinates on ALL FOUR stone borders!
        if (showCoordinates) {
            drawCarvedCoordinatesAllSides(projector, theme, min(baseUnit, vUnit) * camera.zoom, fillFullBoardRect)
        }

        // 6. Holographic walking footstep rings trail
        if (activeMoveAnim != null && moveProgress < 1f) {
            val (fx, fz) = projector.squareWorld(activeMoveAnim.from.file, activeMoveAnim.from.rank)
            val (tx, tz) = projector.squareWorld(activeMoveAnim.to.file, activeMoveAnim.to.rank)
            val trailColor = if (activeMoveAnim.piece.color == ColorSide.WHITE) Color(0xFF42E6FF) else Color(0xFFFF7A29)
            for (step in 0..4) {
                val t = step / 4.5f
                if (t <= moveProgress) {
                    val p = projector.project(fx + (tx - fx) * t, 0f, fz + (tz - fz) * t)
                    val fade = (1f - (moveProgress - t)).coerceIn(0f, 1f)
                    drawOval(
                        color = trailColor.copy(alpha = 0.56f * fade),
                        topLeft = Offset(p.x - baseUnit * 0.22f * p.scale, p.y - baseUnit * 0.08f * p.scale),
                        size = Size(baseUnit * 0.44f * p.scale, baseUnit * 0.16f * p.scale),
                        style = Stroke(width = 2.2f)
                    )
                }
            }
        }

        // 7. Depth-sorted 3D holographic humanoid warriors
        data class DrawablePiece(
            val piece: ChessPiece,
            val wx: Float,
            val wz: Float,
            val square: Square,
            val isWalking: Boolean,
            val jumpArc: Float,
            val facing: Float
        )

        val renderList = mutableListOf<DrawablePiece>()
        val animToSq = if (activeMoveAnim != null && moveProgress < 1f) activeMoveAnim.to else null

        for (idx in 0..63) {
            val p = boardState.squares[idx] ?: continue
            val sq = Square.fromIndex(idx)
            if (sq == draggedFrom) continue // Draw dragged piece on top under user's finger!
            if (sq == animToSq && activeMoveAnim != null) {
                val (fx, fz) = projector.squareWorld(activeMoveAnim.from.file, activeMoveAnim.from.rank)
                val (tx, tz) = projector.squareWorld(activeMoveAnim.to.file, activeMoveAnim.to.rank)
                // When waiting for the full 'Ammi bacha le re' scream, march face-to-face and hold tension until final cut!
                val pathT = if (activeMoveAnim.isCapture && activeMoveAnim.syncToRealTime) {
                    val impact = activeMoveAnim.impactProgress
                    when {
                        moveProgress < 0.45f -> smoothEase(moveProgress / 0.45f) * 0.72f
                        moveProgress < impact -> 0.72f + sin(clockPhase * 20f) * 0.03f
                        else -> {
                            val lunge = ((moveProgress - impact) / (1f - impact).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                            0.72f + lunge * 0.28f
                        }
                    }
                } else {
                    smoothEase(moveProgress)
                }
                val arc = when (p.type) {
                    PieceType.KNIGHT -> sin(moveProgress * PI.toFloat()) * 0.90f
                    PieceType.QUEEN -> sin(moveProgress * PI.toFloat()) * 0.18f
                    else -> 0f
                }
                renderList.add(DrawablePiece(p, fx + (tx - fx) * pathT, fz + (tz - fz) * pathT, sq, true, arc, if (tx >= fx) 1f else -1f))
            } else {
                val (wx, wz) = projector.squareWorld(sq.file, sq.rank)
                renderList.add(DrawablePiece(p, wx, wz, sq, false, 0f, if (p.color == ColorSide.WHITE) 1f else -1f))
            }
        }

        // Draw targeted enemy piece trembling until the full scream completes & charging attacker cuts it!
        val activeCapVictim = activeMoveAnim?.capturedPiece
        val cutThreshold = activeMoveAnim?.impactProgress ?: 0.68f
        if (activeMoveAnim != null && activeMoveAnim.isCapture && activeCapVictim != null && moveProgress < cutThreshold) {
            val (vx, vz) = projector.squareWorld(activeMoveAnim.to.file, activeMoveAnim.to.rank)
            val vpt = projector.project(vx, 0f, vz)
            val sqScaleX = baseUnit * camera.zoom * vpt.scale
            val sqScaleY = vUnit * camera.zoom * vpt.scale
            val tremorAmp = if (activeMoveAnim.syncToRealTime && moveProgress > 0.45f) 0.068f else 0.045f
            val tremorX = sin(clockPhase * 46f) * sqScaleX * tremorAmp
            val victimUnit = if (camera.isTopView) {
                if (fillFullBoardRect) min(sqScaleX * 1.04f, sqScaleY * 0.58f) else sqScaleX * 0.72f
            } else sqScaleX
            val victimFoot = if (camera.isTopView) {
                Offset(vpt.x + tremorX, vpt.y + sqScaleY * 0.40f)
            } else Offset(vpt.x + tremorX, vpt.y)
            // Urgent pulsing target ring around victim about to be cut
            drawCircle(
                Color(0xFFFF2B2B).copy(alpha = 0.68f),
                min(sqScaleX, sqScaleY) * 0.46f,
                Offset(vpt.x, vpt.y),
                style = Stroke(width = 4.5f)
            )
            PieceRenderer3D.drawPiece(
                scope = this,
                type = activeCapVictim.type,
                color = activeCapVictim.color,
                style = pieceStyle,
                foot = victimFoot,
                unitSize = victimUnit,
                isSelected = false,
                isDragging = false,
                isInCheck = true,
                isWalking = false,
                isVictoryPose = false,
                isDefeatPose = true,
                isPromotedGlow = false,
                walkCycle = 0f,
                idlePhase = clockPhase,
                jumpArcOffset = 0f,
                facingSign = if (activeCapVictim.color == ColorSide.WHITE) 1f else -1f,
                highQuality = graphicsQuality != GraphicsQuality.LOW,
                isTopView = false
            )
        }

        for (item in renderList.sortedBy { projector.project(it.wx, 0f, it.wz).depth }) {
            val pt = projector.project(item.wx, 0f, item.wz)
            val sqScaleX = baseUnit * camera.zoom * pt.scale
            val sqScaleY = vUnit * camera.zoom * pt.scale
            // Enlarge moving pieces smoothly (+28% normal move, +42% when charging to capture!)
            val swell = if (item.isWalking) sin(moveProgress * PI.toFloat()).coerceIn(0f, 1f) else 0f
            val moveScaleBoost = when {
                item.isWalking && activeMoveAnim?.isCapture == true -> 1.0f + 0.42f * swell
                item.isWalking -> 1.0f + 0.28f * swell
                else -> 1.0f
            }
            val basePieceUnit = if (camera.isTopView) {
                if (fillFullBoardRect) min(sqScaleX * 1.04f, sqScaleY * 0.58f) else sqScaleX * 0.72f
            } else sqScaleX
            val pieceUnit = basePieceUnit * moveScaleBoost
            val pieceFoot = if (camera.isTopView) {
                Offset(pt.x, pt.y + sqScaleY * 0.40f)
            } else Offset(pt.x, pt.y)
            PieceRenderer3D.drawPiece(
                scope = this,
                type = item.piece.type,
                color = item.piece.color,
                style = pieceStyle,
                foot = pieceFoot,
                unitSize = pieceUnit,
                isSelected = item.square == selectedSquare && !item.isWalking,
                isDragging = false,
                isInCheck = item.square == checkedKingSquare,
                isWalking = item.isWalking,
                isVictoryPose = victorySide != null && item.piece.color == victorySide,
                isDefeatPose = victorySide != null && item.piece.color != victorySide,
                isPromotedGlow = item.square == promoGlowSquare,
                walkCycle = moveProgress * 2.2f,
                idlePhase = clockPhase,
                jumpArcOffset = item.jumpArc,
                facingSign = item.facing,
                highQuality = graphicsQuality != GraphicsQuality.LOW,
                isTopView = false
            )
        }

        // Draw actively dragged piece noticeably larger under the player's finger!
        val dFrom = draggedFrom
        val dOff = dragPointerOffset
        if (dFrom != null && dOff != null) {
            val dPiece = boardState[dFrom]
            if (dPiece != null) {
                val dragUnit = if (camera.isTopView) {
                    if (fillFullBoardRect) min(baseUnit * 1.24f, vUnit * 0.68f) * camera.zoom else baseUnit * camera.zoom * 0.90f
                } else baseUnit * camera.zoom * 1.24f
                val dragFoot = if (camera.isTopView) Offset(dOff.x, dOff.y + dragUnit * 0.46f) else dOff
                PieceRenderer3D.drawPiece(
                    scope = this,
                    type = dPiece.type,
                    color = dPiece.color,
                    style = pieceStyle,
                    foot = dragFoot,
                    unitSize = dragUnit,
                    isSelected = true,
                    isDragging = true,
                    isInCheck = false,
                    isWalking = true,
                    isVictoryPose = false,
                    isDefeatPose = false,
                    isPromotedGlow = false,
                    walkCycle = clockPhase * 2.4f,
                    idlePhase = clockPhase,
                    jumpArcOffset = 0.08f,
                    facingSign = if (dPiece.color == ColorSide.WHITE) 1f else -1f,
                    highQuality = graphicsQuality != GraphicsQuality.LOW,
                    isTopView = false
                )
            }
        }

        // 7b. Stylized fading crimson splatter droplets ("khoon ke chhete") on captured square
        val splSq = captureSplashSquare
        if (splSq != null && captureSplashAlpha > 0f) {
            val (swx, swz) = projector.squareWorld(splSq.file, splSq.rank)
            val sp = projector.project(swx, 0.01f, swz)
            drawCaptureSplatterDecal(
                center = Offset(sp.x, sp.y),
                unitPx = baseUnit * camera.zoom * sp.scale,
                alpha = captureSplashAlpha,
                kidsMode = kidsMode
            )
        }

        // 8. Capture Crimson Droplets / Promotion / Victory Celebration Particles
        if (particleTime < 1f && particles.isNotEmpty()) {
            val t = particleTime
            val alpha = (1f - t).coerceIn(0f, 1f)
            for (pt in particles) {
                val wx = pt.startWx + pt.vx * t
                val wy = (pt.vy * t - 2.6f * t * t).coerceAtLeast(0f)
                val wz = pt.startWz + pt.vz * t
                val p = projector.project(wx, wy, wz)
                drawCircle(pt.color.copy(alpha = alpha), pt.size * p.scale, Offset(p.x, p.y))
            }
        }

        // 8b. Animated curved Talwar (sword) slash swinging across captured piece!
        val slashSq = swordSlashSquare
        if (slashSq != null && swordSlashProgress < 1f) {
            val (twx, twz) = projector.squareWorld(slashSq.file, slashSq.rank)
            val tp = projector.project(twx, 0.35f, twz)
            val fromDir = if (swordSlashFrom != null) {
                if (swordSlashFrom!!.file <= slashSq.file) 1f else -1f
            } else 1f
            drawTalwarSlashAnimation(
                center = Offset(tp.x, tp.y),
                unitPx = baseUnit * camera.zoom * tp.scale,
                progress = swordSlashProgress,
                swingDir = fromDir,
                kidsMode = kidsMode
            )
        }

        // 9. Hint glowing arrow overlay
        if (hintFrom != null && hintTo != null) {
            val (fx, fz) = projector.squareWorld(hintFrom.file, hintFrom.rank)
            val (tx, tz) = projector.squareWorld(hintTo.file, hintTo.rank)
            val p1 = projector.project(fx, 0.25f, fz)
            val p2 = projector.project(tx, 0.25f, tz)
            drawLine(
                color = Color(0xFF4ADE80).copy(alpha = 0.88f),
                start = Offset(p1.x, p1.y),
                end = Offset(p2.x, p2.y),
                strokeWidth = (baseUnit * 0.14f).coerceAtLeast(4f),
                cap = StrokeCap.Round
            )
            drawCircle(Color.White.copy(alpha = 0.92f), baseUnit * 0.12f, Offset(p2.x, p2.y))
        }
        }
    }
}

private data class QuadFit(
    val unitX: Float,
    val unitY: Float,
    val cx: Float,
    val cy: Float
)

private fun computeAutoFitProjection(
    w: Float,
    h: Float,
    camera: CameraState3D
): Triple<Float, Float, Float> {
    val probe = BoardProjector3D(0f, 0f, 1f, camera.copy(zoom = 1f))
    val halfBoard = 4.76f
    val samplePts = listOf(
        probe.project(-halfBoard, 0f, -halfBoard),
        probe.project(halfBoard, 0f, -halfBoard),
        probe.project(halfBoard, 0f, halfBoard),
        probe.project(-halfBoard, 0f, halfBoard),
        probe.project(-halfBoard, -0.38f, halfBoard),
        probe.project(halfBoard, -0.38f, halfBoard),
        probe.project(halfBoard, -0.38f, -halfBoard),
        probe.project(-halfBoard, -0.38f, -halfBoard),
        // Reserve clean headroom for tallest King crowns so no piece ever clips
        probe.project(-3.5f, 1.72f, -3.5f),
        probe.project(3.5f, 1.72f, -3.5f),
        probe.project(-3.5f, 1.72f, 3.5f),
        probe.project(3.5f, 1.72f, 3.5f)
    )
    var minX = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    for (p in samplePts) {
        minX = min(minX, p.x)
        maxX = max(maxX, p.x)
        minY = min(minY, p.y)
        maxY = max(maxY, p.y)
    }
    val spanX = (maxX - minX).coerceAtLeast(1f)
    val spanY = (maxY - minY).coerceAtLeast(1f)
    val availW = w * (if (camera.isTopView) 0.98f else 0.97f)
    val availH = h * (if (camera.isTopView) 0.78f else 0.74f)
    val fitBase = min(availW / spanX, availH / spanY)
    val midX = (minX + maxX) * 0.5f
    val midY = (minY + maxY) * 0.5f
    val cx = w * 0.5f - midX * fitBase * camera.zoom
    val cy = h * 0.50f - midY * fitBase * camera.zoom
    return Triple(fitBase, cx, cy)
}

private fun DrawScope.drawFantasyAtmosphereOverlay(
    theme: BoardThemeSpec, phase: Float, animated: Boolean, isTopView: Boolean
) {
    // Gentle non-green tint ONLY for alternate unlockable themes so the natural stone/wood battlefield always shines
    val themeVeil = when (theme.id) {
        "medieval_courtyard" -> Color.Transparent
        "classic_wooden" -> Color(0x382A180B)
        "winter_kingdom" -> Color(0x4A1D3D5C)
        "royal_castle" -> Color(0x421A2440)
        "ancient_temple" -> Color(0x382C2318)
        "stone_battlefield" -> Color(0x4F1E1412)
        "desert_kingdom" -> Color(0x44754B1D)
        "space_chess_world" -> Color(0xB3070B1E)
        else -> Color(0x281A1714)
    }
    if (themeVeil != Color.Transparent) {
        drawRect(themeVeil)
    }

    // Soft natural edge vignette (dark warm earth/charcoal, zero green glass)
    drawRect(
        Brush.radialGradient(
            colors = listOf(Color.Transparent, Color(0x38120E0A), Color(0x7A0B0907)),
            center = Offset(size.width * 0.5f, size.height * 0.49f),
            radius = max(size.width, size.height) * 0.74f
        )
    )

    if (isTopView) return

    // Soft warm sunlight ray across upper-left corner of the arena
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFEBC2).copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.18f, size.height * 0.16f),
            radius = size.width * 0.78f
        ),
        radius = size.width * 0.78f,
        center = Offset(size.width * 0.18f, size.height * 0.16f)
    )

    // Subtle floating dust motes / snow / stars
    if (animated) {
        val count = if (theme.id == "space_chess_world") 32 else 12
        for (i in 0 until count) {
            val sx = ((i * 197 + phase * 10f) % size.width + size.width) % size.width
            val sy = ((i * 131 + if (theme.id == "winter_kingdom") phase * 28f else sin(phase + i) * 12f) % size.height + size.height) % size.height
            val tw = 0.30f + 0.40f * sin(phase * 2.0f + i)
            val moteCol = when (theme.id) {
                "winter_kingdom" -> Color.White
                "space_chess_world" -> Color(0xFF91F0FF)
                else -> Color(0xFFFFE2A8)
            }
            drawCircle(moteCol.copy(alpha = tw * 0.42f), radius = 1.4f + (i % 2) * 0.9f, center = Offset(sx, sy))
        }
    }
}

private fun DrawScope.drawBoardGroundShadowAndRim(
    proj: BoardProjector3D, theme: BoardThemeSpec, isTopView: Boolean, tightBorder: Boolean = false
) {
    val hb = if (tightBorder) 4.46f else 5.12f
    val outerShadow = listOf(
        proj.project(-hb, -0.40f, hb), proj.project(hb, -0.40f, hb),
        proj.project(hb, -0.40f, -hb), proj.project(-hb, -0.40f, -hb)
    )
    drawPath(quadPath(outerShadow), Color(0x55000000))

    val innerHb = if (tightBorder) 4.44f else 4.90f
    val innerShadow = listOf(
        proj.project(-innerHb, -0.39f, innerHb), proj.project(innerHb, -0.39f, innerHb),
        proj.project(innerHb, -0.39f, -innerHb), proj.project(-innerHb, -0.39f, -innerHb)
    )
    drawPath(quadPath(innerShadow), Color(0x78000000))

    // Thin carved wooden/bronze base collar tight under the stone plinth (no huge green panel!)
    val collar = listOf(
        proj.project(-4.84f, -0.38f, 4.84f), proj.project(4.84f, -0.38f, 4.84f),
        proj.project(4.84f, -0.38f, -4.84f), proj.project(-4.84f, -0.38f, -4.84f)
    )
    if (!isTopView) {
        drawPath(quadPath(collar), theme.stoneBorderDark.copy(alpha = 0.85f))
        drawPath(quadPath(collar), Color(0x66000000), style = Stroke(width = 3f))
    }
}

private fun DrawScope.drawStoneBoardPlinthDepthSorted(
    proj: BoardProjector3D, theme: BoardThemeSpec, isTopView: Boolean, tightBorder: Boolean = false
) {
    val fb = if (tightBorder) 4.44f else 4.72f
    val top = listOf(
        proj.project(-fb, 0f, fb), proj.project(fb, 0f, fb),
        proj.project(fb, 0f, -fb), proj.project(-fb, 0f, -fb)
    )
    if (!isTopView) {
        val bottom = listOf(
            proj.project(-fb, -0.38f, fb), proj.project(fb, -0.38f, fb),
            proj.project(fb, -0.38f, -fb), proj.project(-fb, -0.38f, -fb)
        )
        // Sort plinth walls back-to-front so 360° orbiting never overlaps incorrectly
        val wallIndices = (0..3).sortedBy { i ->
            val j = (i + 1) % 4
            (top[i].depth + top[j].depth) * 0.5f
        }
        for (i in wallIndices) {
            val j = (i + 1) % 4
            val side = Path().apply {
                moveTo(top[i].x, top[i].y); lineTo(top[j].x, top[j].y)
                lineTo(bottom[j].x, bottom[j].y); lineTo(bottom[i].x, bottom[i].y); close()
            }
            val shade = if (i % 2 == 0) theme.stoneBorderDark else theme.stoneBorderDark.copy(alpha = 0.78f)
            drawPath(side, shade)
            drawPath(side, Color.Black.copy(alpha = 0.16f), style = Stroke(width = 1.5f))
        }
    }
    drawPath(quadPath(top), theme.stoneBorderLight)
    drawPath(quadPath(top), theme.stoneBorderDark, style = Stroke(width = 3.2f))
}

private fun DrawScope.drawCarvedCoordinatesAllSides(
    proj: BoardProjector3D, theme: BoardThemeSpec, unitPx: Float, tightBorder: Boolean = false
) {
    val coordPos = if (tightBorder) 4.22f else 4.38f
    val textSize = (unitPx * 0.28f).coerceIn(14f, 26f)
    val paint = Paint().apply {
        color = theme.coordColor.toArgb()
        this.textSize = textSize
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        for (file in 0..7) {
            val label = ('A' + file).toString()
            val front = proj.project(file - 3.5f, 0f, coordPos)
            val back = proj.project(file - 3.5f, 0f, -coordPos)
            nc.drawText(label, front.x, front.y + textSize * 0.35f, paint)
            nc.drawText(label, back.x, back.y + textSize * 0.35f, paint)
        }
        for (rank in 0..7) {
            val label = (rank + 1).toString()
            val left = proj.project(-coordPos, 0f, 3.5f - rank)
            val right = proj.project(coordPos, 0f, 3.5f - rank)
            nc.drawText(label, left.x, left.y + textSize * 0.35f, paint)
            nc.drawText(label, right.x, right.y + textSize * 0.35f, paint)
        }
    }
}

private fun quadPath(pts: List<ProjectedPoint>): Path = Path().apply {
    moveTo(pts[0].x, pts[0].y); lineTo(pts[1].x, pts[1].y); lineTo(pts[2].x, pts[2].y); lineTo(pts[3].x, pts[3].y); close()
}

private fun smoothEase(t: Float): Float = t * t * (3f - 2f * t)

private fun DrawScope.drawCaptureSplatterDecal(
    center: Offset,
    unitPx: Float,
    alpha: Float,
    kidsMode: Boolean
) {
    val baseColor = if (kidsMode) Color(0xFFFF6B4A) else Color(0xFF9E0F19)
    val brightColor = if (kidsMode) Color(0xFFFFB703) else Color(0xFFC91826)
    // Central fading impact splash pool
    drawCircle(baseColor.copy(alpha = alpha * 0.42f), unitPx * 0.34f, center)
    drawCircle(brightColor.copy(alpha = alpha * 0.30f), unitPx * 0.22f, Offset(center.x + unitPx * 0.08f, center.y - unitPx * 0.06f))
    // Scattered organic battle droplets ("khoon ke chhete")
    val droplets = listOf(
        Triple(-0.34f, -0.22f, 0.075f),
        Triple(0.36f, -0.18f, 0.082f),
        Triple(-0.28f, 0.30f, 0.068f),
        Triple(0.30f, 0.28f, 0.090f),
        Triple(0.05f, -0.39f, 0.055f),
        Triple(-0.42f, 0.05f, 0.052f),
        Triple(0.45f, 0.06f, 0.060f),
        Triple(-0.14f, 0.41f, 0.048f),
        Triple(0.18f, -0.33f, 0.058f)
    )
    for ((dx, dy, r) in droplets) {
        drawCircle(
            color = baseColor.copy(alpha = alpha * 0.66f),
            radius = unitPx * r,
            center = Offset(center.x + dx * unitPx, center.y + dy * unitPx)
        )
    }
}

private fun DrawScope.drawTalwarSlashAnimation(
    center: Offset,
    unitPx: Float,
    progress: Float,
    swingDir: Float,
    kidsMode: Boolean
) {
    val ease = smoothEase(progress)
    val fade = (1f - (progress - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0f, 1f)
    val bladeLen = unitPx * 1.38f
    val arcRadius = unitPx * 0.92f
    val startAngle = if (swingDir >= 0f) -78f else 78f
    val sweepAngle = if (swingDir >= 0f) 142f * ease else -142f * ease
    val currentAngle = startAngle + sweepAngle

    // Glowing curved crescent slash trail
    val trailAccent = if (kidsMode) Color(0xFFFFD166) else Color(0xFFFF4D4D)
    drawArc(
        color = trailAccent.copy(alpha = fade * 0.65f),
        startAngle = startAngle - 90f,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
        size = Size(arcRadius * 2f, arcRadius * 2f),
        style = Stroke(width = unitPx * 0.16f * fade, cap = StrokeCap.Round)
    )
    drawArc(
        color = Color.White.copy(alpha = fade * 0.88f),
        startAngle = startAngle - 90f,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
        size = Size(arcRadius * 2f, arcRadius * 2f),
        style = Stroke(width = unitPx * 0.055f * fade, cap = StrokeCap.Round)
    )

    // Animated curved royal Talwar (forged steel blade + golden crossguard + crimson grip)
    rotate(degrees = currentAngle, pivot = center) {
        val hiltY = center.y + unitPx * 0.18f
        val guardY = center.y
        val tipY = center.y - bladeLen

        // Curved steel blade path
        val bladePath = Path().apply {
            moveTo(center.x - unitPx * 0.045f, guardY)
            quadraticBezierTo(center.x + unitPx * 0.12f * swingDir, (guardY + tipY) * 0.48f, center.x + unitPx * 0.24f * swingDir, tipY)
            quadraticBezierTo(center.x + unitPx * 0.20f * swingDir, (guardY + tipY) * 0.44f, center.x + unitPx * 0.045f, guardY)
            close()
        }
        drawPath(bladePath, Color(0xFFDCE6F2).copy(alpha = fade))
        drawPath(bladePath, Color.White.copy(alpha = fade * 0.92f), style = Stroke(width = 1.8f))

        // Ornate golden crossguard
        drawLine(
            color = Color(0xFFF5C84B).copy(alpha = fade),
            start = Offset(center.x - unitPx * 0.17f, guardY),
            end = Offset(center.x + unitPx * 0.17f, guardY),
            strokeWidth = unitPx * 0.065f,
            cap = StrokeCap.Round
        )
        // Grip handle
        drawLine(
            color = Color(0xFF7D1B22).copy(alpha = fade),
            start = Offset(center.x, guardY),
            end = Offset(center.x, hiltY),
            strokeWidth = unitPx * 0.07f,
            cap = StrokeCap.Round
        )
        // Golden pommel disc
        drawCircle(Color(0xFFF5C84B).copy(alpha = fade), unitPx * 0.055f, Offset(center.x, hiltY))
    }

    // Crisp impact glint starburst at mid-swing!
    if (progress in 0.25f..0.72f) {
        val flash = 1f - kotlin.math.abs((progress - 0.46f) / 0.26f).coerceIn(0f, 1f)
        val r = unitPx * (0.28f + flash * 0.25f)
        drawCircle(Color.White.copy(alpha = flash * 0.82f), r * 0.55f, center)
        drawLine(Color(0xFFFFE599).copy(alpha = flash), Offset(center.x - r, center.y), Offset(center.x + r, center.y), strokeWidth = 3f)
        drawLine(Color(0xFFFFE599).copy(alpha = flash), Offset(center.x, center.y - r), Offset(center.x, center.y + r), strokeWidth = 3f)
    }
}
