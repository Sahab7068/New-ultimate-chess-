package com.example.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.chess.data.PieceRenderStyle
import com.example.chess.engine.ColorSide
import com.example.chess.engine.PieceType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

private data class TeamPalette(
    val armorLight: Color,
    val armorMid: Color,
    val armorDark: Color,
    val clothPrimary: Color,
    val clothShade: Color,
    val holoGlow: Color,
    val holoCore: Color,
    val trimGold: Color,
    val trimGoldDark: Color,
    val skin: Color
)

private val WHITE_TEAM = TeamPalette(
    armorLight = Color(0xFFF7FBFF),
    armorMid = Color(0xFFBFD4EE),
    armorDark = Color(0xFF53759E),
    clothPrimary = Color(0xFF1D7EF2),
    clothShade = Color(0xFF0E3D7A),
    holoGlow = Color(0xFF42E6FF),
    holoCore = Color(0xFFE9FCFF),
    trimGold = Color(0xFFFFD86B),
    trimGoldDark = Color(0xFFAD7D1A),
    skin = Color(0xFFF2CBB0)
)

private val BLACK_TEAM = TeamPalette(
    armorLight = Color(0xFF5C4B4E),
    armorMid = Color(0xFF3A2D30),
    armorDark = Color(0xFF171113),
    clothPrimary = Color(0xFFE53827),
    clothShade = Color(0xFF6B120C),
    holoGlow = Color(0xFFFF7A29),
    holoCore = Color(0xFFFFE2B3),
    trimGold = Color(0xFFFFB44C),
    trimGoldDark = Color(0xFF9C5910),
    skin = Color(0xFFDDA785)
)

object PieceRenderer3D {
    fun drawPiece(
        scope: DrawScope,
        type: PieceType,
        color: ColorSide,
        style: PieceRenderStyle,
        foot: Offset,
        unitSize: Float,
        isSelected: Boolean,
        isDragging: Boolean,
        isInCheck: Boolean,
        isWalking: Boolean,
        isVictoryPose: Boolean,
        isDefeatPose: Boolean,
        isPromotedGlow: Boolean,
        walkCycle: Float,
        idlePhase: Float,
        jumpArcOffset: Float,
        facingSign: Float,
        highQuality: Boolean,
        isTopView: Boolean
    ) {
        val pal = if (color == ColorSide.WHITE) WHITE_TEAM else BLACK_TEAM

        // Stronger size hierarchy: Pawns distinctly compact (~58% of King height!)
        val hScale = unitSize * when (type) {
            PieceType.KING -> 1.66f
            PieceType.QUEEN -> 1.50f
            PieceType.BISHOP -> 1.36f
            PieceType.KNIGHT -> 1.32f
            PieceType.ROOK -> 1.28f
            PieceType.PAWN -> 0.94f
        }

        if (isTopView) {
            drawTopViewHologramToken(scope, type, pal, foot, unitSize, isSelected || isDragging, isInCheck, idlePhase)
            return
        }

        val breath = sin(idlePhase * 2.2f + if (color == ColorSide.WHITE) 0f else 1.5f) * hScale * 0.014f
        val walkBob = if (isWalking) abs(sin(walkCycle * 2f * PI.toFloat())) * hScale * 0.09f else 0f
        val victoryBounce = if (isVictoryPose) abs(sin(idlePhase * 5.2f)) * unitSize * 0.18f else 0f
        val lift = jumpArcOffset * unitSize * 1.15f +
            (if (isDragging) unitSize * 0.42f else if (isSelected) unitSize * 0.15f else 0f) +
            victoryBounce
        val stride = if (isWalking) sin(walkCycle * 2f * PI.toFloat()) else 0f
        val bodyLean = when {
            isDefeatPose -> facingSign * -11f
            isWalking -> facingSign * 8f
            else -> 0f
        }
        val isHolo = style == PieceRenderStyle.HOLOGRAPHIC_HUMANOID
        val dimFactor = if (isDefeatPose) 0.70f else 1f

        // 1. Directional golden-hour ground shadow + tight contact AO ellipse
        val shadowAlpha = (0.42f - (lift / (unitSize * 2.6f)).coerceIn(0f, 0.28f))
        scope.drawOval(
            color = Color.Black.copy(alpha = shadowAlpha * 0.7f),
            topLeft = Offset(foot.x - unitSize * 0.24f + unitSize * 0.18f, foot.y - unitSize * 0.10f),
            size = Size(unitSize * 0.78f, unitSize * 0.22f)
        )
        scope.drawOval(
            color = Color.Black.copy(alpha = shadowAlpha),
            topLeft = Offset(foot.x - unitSize * 0.30f, foot.y - unitSize * 0.09f),
            size = Size(unitSize * 0.60f, unitSize * 0.18f)
        )

        // 2. Check / Checkmate pulsing crimson threat shockwave ring under King
        if (isInCheck) {
            val pulse = 0.55f + 0.45f * sin(idlePhase * 9f)
            scope.drawOval(
                color = Color(0xFFFF2424).copy(alpha = 0.65f * pulse),
                topLeft = Offset(foot.x - unitSize * (0.50f + pulse * 0.10f), foot.y - unitSize * (0.20f + pulse * 0.04f)),
                size = Size(unitSize * (1.0f + pulse * 0.20f), unitSize * (0.40f + pulse * 0.08f)),
                style = Stroke(width = (unitSize * 0.07f).coerceAtLeast(2f))
            )
        }

        // 3. Holographic sculpted rune base pedestal
        val ringAlpha = (if (isSelected || isDragging) 0.98f else if (isHolo) 0.62f else 0.30f) * dimFactor
        val ringW = unitSize * if (isSelected || isDragging) 0.90f else 0.74f
        val ringH = unitSize * if (isSelected || isDragging) 0.32f else 0.25f
        scope.drawOval(
            brush = Brush.radialGradient(
                colors = listOf(pal.holoGlow.copy(alpha = ringAlpha * 0.55f), Color.Transparent),
                center = foot,
                radius = ringW * 0.68f
            ),
            topLeft = Offset(foot.x - ringW * 0.5f, foot.y - ringH * 0.5f),
            size = Size(ringW, ringH)
        )
        scope.drawOval(
            color = pal.holoGlow.copy(alpha = ringAlpha),
            topLeft = Offset(foot.x - ringW * 0.44f, foot.y - ringH * 0.44f),
            size = Size(ringW * 0.88f, ringH * 0.88f),
            style = Stroke(width = (unitSize * if (isSelected || isDragging) 0.055f else 0.032f).coerceAtLeast(1.2f))
        )

        // 4. Promotion ascending golden beam
        if (isPromotedGlow) {
            scope.drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xFFFFE066).copy(alpha = 0.55f), Color(0xFFFFFFFF).copy(alpha = 0.35f)),
                    startY = foot.y - hScale * 1.6f,
                    endY = foot.y
                ),
                topLeft = Offset(foot.x - unitSize * 0.34f, foot.y - hScale * 1.6f),
                size = Size(unitSize * 0.68f, hScale * 1.6f)
            )
        }

        // 5. Subtle vertical holographic projection aura
        if (isHolo && highQuality) {
            scope.drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, pal.holoGlow.copy(alpha = if (isSelected || isDragging) 0.30f else 0.13f)),
                    startY = foot.y - lift - hScale * 1.08f,
                    endY = foot.y - lift
                ),
                topLeft = Offset(foot.x - unitSize * 0.28f, foot.y - lift - hScale * 1.08f),
                size = Size(unitSize * 0.56f, hScale * 1.08f)
            )
        }

        val anchor = Offset(foot.x, foot.y - lift - walkBob)
        scope.withTransform({
            rotate(degrees = bodyLean, pivot = anchor)
        }) {
            val baseAlpha = (if (isHolo) 0.94f else 1.0f) * dimFactor
            when (type) {
                PieceType.PAWN -> drawPawnSoldier(this, pal, anchor, hScale, unitSize, stride, breath, facingSign, baseAlpha)
                PieceType.ROOK -> drawRookCastleTitan(this, pal, anchor, hScale, unitSize, stride, breath, facingSign, baseAlpha)
                PieceType.KNIGHT -> drawKnightWarhorse(this, pal, anchor, hScale, unitSize, stride, isWalking, facingSign, baseAlpha)
                PieceType.BISHOP -> drawBishopMiter(this, pal, anchor, hScale, unitSize, stride, breath, facingSign, baseAlpha)
                PieceType.QUEEN -> drawQueenTiara(this, pal, anchor, hScale, unitSize, stride, breath, facingSign, baseAlpha)
                PieceType.KING -> drawKingImperial(this, pal, anchor, hScale, unitSize, stride, breath, facingSign, baseAlpha)
            }

            // Sweeping holographic scanline highlight
            if (isHolo) {
                val scanPos = ((idlePhase * 0.42f) % 1f)
                val scanY = anchor.y - scanPos * hScale * 0.96f
                drawLine(
                    color = pal.holoCore.copy(alpha = 0.55f * dimFactor),
                    start = Offset(anchor.x - unitSize * 0.27f, scanY),
                    end = Offset(anchor.x + unitSize * 0.27f, scanY),
                    strokeWidth = (unitSize * 0.025f).coerceAtLeast(1f),
                    cap = StrokeCap.Round
                )
            }
        }
    }

    private fun drawLegs(
        s: DrawScope, pal: TeamPalette, anchor: Offset, h: Float, w: Float, stride: Float, alpha: Float
    ) {
        val hipY = anchor.y - h * 0.30f
        val legSpread = w * 0.14f
        val swing = stride * h * 0.14f

        val lFootX = anchor.x - legSpread - swing * 0.42f
        val lFootY = anchor.y - max(0f, -stride) * h * 0.07f
        val rFootX = anchor.x + legSpread + swing * 0.42f
        val rFootY = anchor.y - max(0f, stride) * h * 0.07f

        s.drawLine(pal.armorDark.copy(alpha = alpha), Offset(anchor.x - legSpread * 0.7f, hipY), Offset(lFootX, lFootY), w * 0.125f, StrokeCap.Round)
        s.drawLine(pal.armorMid.copy(alpha = alpha), Offset(anchor.x + legSpread * 0.7f, hipY), Offset(rFootX, rFootY), w * 0.125f, StrokeCap.Round)
        s.drawCircle(pal.holoGlow.copy(alpha = alpha * 0.78f), radius = w * 0.06f, center = Offset(lFootX, lFootY))
        s.drawCircle(pal.holoGlow.copy(alpha = alpha * 0.78f), radius = w * 0.06f, center = Offset(rFootX, rFootY))
    }

    private fun drawFlowingCape(
        s: DrawScope, pal: TeamPalette, shoulderY: Float, anchorX: Float, anchorY: Float,
        w: Float, flutter: Float, alpha: Float, facing: Float
    ) {
        val sway = flutter * w * 0.28f - facing * w * 0.12f
        val cape = Path().apply {
            moveTo(anchorX - w * 0.20f, shoulderY)
            lineTo(anchorX + w * 0.20f, shoulderY)
            lineTo(anchorX + w * 0.34f + sway, anchorY - w * 0.08f)
            lineTo(anchorX - w * 0.34f + sway, anchorY - w * 0.11f)
            close()
        }
        s.drawPath(cape, Brush.verticalGradient(listOf(pal.clothPrimary.copy(alpha = alpha * 0.92f), pal.clothShade.copy(alpha = alpha * 0.78f))))
        s.drawPath(cape, pal.trimGold.copy(alpha = 0.55f * alpha), style = Stroke(width = (w * 0.024f).coerceAtLeast(1f)))
    }

    private fun drawPawnSoldier(
        s: DrawScope, pal: TeamPalette, anchor: Offset, h: Float, u: Float,
        stride: Float, breath: Float, facing: Float, alpha: Float
    ) {
        val w = u * 0.56f
        val shoulderY = anchor.y - h * 0.62f + breath
        drawLegs(s, pal, anchor, h, w, stride, alpha)
        s.drawRoundRect(
            brush = Brush.linearGradient(listOf(pal.armorLight.copy(alpha = alpha), pal.clothPrimary.copy(alpha = alpha), pal.clothShade.copy(alpha = alpha))),
            topLeft = Offset(anchor.x - w * 0.25f, shoulderY),
            size = Size(w * 0.50f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.10f)
        )
        // Diagonal belt
        s.drawLine(pal.trimGoldDark, Offset(anchor.x - w * 0.22f, shoulderY + h * 0.04f), Offset(anchor.x + w * 0.22f, shoulderY + h * 0.28f), u * 0.032f)
        // Sword arm
        val armSwing = stride * u * 0.09f
        val handR = Offset(anchor.x + facing * (w * 0.38f + armSwing * 0.3f), shoulderY + h * 0.18f - armSwing * 0.3f)
        s.drawLine(pal.armorMid.copy(alpha = alpha), Offset(anchor.x + facing * w * 0.22f, shoulderY + h * 0.05f), handR, u * 0.068f, StrokeCap.Round)
        s.drawLine(pal.holoCore.copy(alpha = alpha), handR, Offset(handR.x + facing * u * 0.11f, handR.y - h * 0.27f), (u * 0.042f).coerceAtLeast(1.4f), StrokeCap.Round)
        // Round embossed shield
        val shC = Offset(anchor.x - facing * w * 0.30f, shoulderY + h * 0.18f + armSwing * 0.2f)
        s.drawCircle(pal.clothShade.copy(alpha = alpha), w * 0.21f, shC)
        s.drawCircle(pal.trimGold.copy(alpha = alpha), w * 0.21f, shC, style = Stroke(width = (u * 0.03f).coerceAtLeast(1.1f)))
        s.drawCircle(pal.holoGlow.copy(alpha = 0.85f), w * 0.07f, shC)
        // Domed infantry helm
        val headC = Offset(anchor.x, shoulderY - h * 0.13f)
        s.drawCircle(pal.skin.copy(alpha = alpha), h * 0.11f, headC)
        s.drawArc(pal.armorLight.copy(alpha = alpha), 180f, 180f, true, Offset(headC.x - h * 0.135f, headC.y - h * 0.15f), Size(h * 0.27f, h * 0.23f))
        s.drawLine(pal.holoGlow, Offset(headC.x - h * 0.06f, headC.y - h * 0.01f), Offset(headC.x + h * 0.06f, headC.y - h * 0.01f), (u * 0.026f).coerceAtLeast(1f))
    }

    /** Clearly recognizable medieval stone castle turret titan! */
    private fun drawRookCastleTitan(
        s: DrawScope, pal: TeamPalette, anchor: Offset, h: Float, u: Float,
        stride: Float, breath: Float, facing: Float, alpha: Float
    ) {
        val w = u * 0.82f
        val baseY = anchor.y - h * 0.04f
        val towerTopY = anchor.y - h * 0.72f + breath
        // Armored legs at bottom
        drawLegs(s, pal, anchor, h * 0.90f, w * 0.82f, stride * 0.8f, alpha)
        // Cylindrical tapered castle tower body with stone seam lighting
        val tower = Path().apply {
            moveTo(anchor.x - w * 0.30f, towerTopY)
            lineTo(anchor.x + w * 0.30f, towerTopY)
            lineTo(anchor.x + w * 0.36f, baseY - h * 0.18f)
            lineTo(anchor.x - w * 0.36f, baseY - h * 0.18f)
            close()
        }
        s.drawPath(tower, Brush.horizontalGradient(listOf(pal.armorDark.copy(alpha = alpha), pal.armorLight.copy(alpha = alpha), pal.armorMid.copy(alpha = alpha))))
        s.drawPath(tower, pal.trimGold.copy(alpha = 0.65f * alpha), style = Stroke(width = (u * 0.028f).coerceAtLeast(1.2f)))
        // Stone masonry horizontal bands
        s.drawLine(pal.armorDark.copy(alpha = 0.5f), Offset(anchor.x - w * 0.32f, towerTopY + h * 0.18f), Offset(anchor.x + w * 0.32f, towerTopY + h * 0.18f), (u * 0.022f).coerceAtLeast(1f))
        s.drawLine(pal.armorDark.copy(alpha = 0.5f), Offset(anchor.x - w * 0.34f, towerTopY + h * 0.35f), Offset(anchor.x + w * 0.34f, towerTopY + h * 0.35f), (u * 0.022f).coerceAtLeast(1f))
        // Glowing arched castle gate / arrow slits
        s.drawRoundRect(pal.holoGlow.copy(alpha = 0.85f), Offset(anchor.x - u * 0.06f, towerTopY + h * 0.22f), Size(u * 0.12f, h * 0.18f), CornerRadius(u * 0.06f))
        // Wide crenellated castle battlements on top!
        val battY = towerTopY - h * 0.16f
        s.drawRoundRect(pal.armorLight.copy(alpha = alpha), Offset(anchor.x - w * 0.38f, battY + h * 0.06f), Size(w * 0.76f, h * 0.12f), CornerRadius(u * 0.03f))
        for (i in -2..2 step 1) {
            if (i == -1 || i == 1) continue
            val mx = anchor.x + i * (w * 0.17f) - w * 0.08f
            s.drawRoundRect(pal.armorLight.copy(alpha = alpha), Offset(mx, battY - h * 0.04f), Size(w * 0.16f, h * 0.13f), CornerRadius(u * 0.02f))
            s.drawRect(pal.trimGold.copy(alpha = alpha), Offset(mx, battY - h * 0.04f), Size(w * 0.16f, h * 0.032f))
        }
        // Heavy battle hammer on side
        val hx = anchor.x + facing * w * 0.43f
        val hy = towerTopY + h * 0.24f + stride * u * 0.06f
        s.drawLine(pal.trimGoldDark, Offset(hx, hy + h * 0.18f), Offset(hx, hy - h * 0.18f), (u * 0.055f).coerceAtLeast(2f))
        s.drawRoundRect(pal.armorLight, Offset(hx - u * 0.12f, hy - h * 0.23f), Size(u * 0.24f, u * 0.13f), CornerRadius(u * 0.025f))
    }

    /** Crisp, sculpted warhorse silhouette + mounted knight rider! */
    private fun drawKnightWarhorse(
        s: DrawScope, pal: TeamPalette, anchor: Offset, h: Float, u: Float,
        stride: Float, isWalking: Boolean, facing: Float, alpha: Float
    ) {
        val dir = if (facing >= 0f) 1f else -1f
        val gallop = if (isWalking) stride * u * 0.14f else 0f
        val horseY = anchor.y - h * 0.34f

        // 4 Horse legs (animated gallop stride!)
        s.drawLine(pal.armorDark.copy(alpha = alpha), Offset(anchor.x - dir * u * 0.20f, horseY), Offset(anchor.x - dir * (u * 0.28f + gallop), anchor.y), u * 0.07f, StrokeCap.Round)
        s.drawLine(pal.armorDark.copy(alpha = alpha), Offset(anchor.x - dir * u * 0.08f, horseY), Offset(anchor.x - dir * (u * 0.10f - gallop), anchor.y), u * 0.07f, StrokeCap.Round)
        s.drawLine(pal.armorMid.copy(alpha = alpha), Offset(anchor.x + dir * u * 0.12f, horseY), Offset(anchor.x + dir * (u * 0.26f + gallop), anchor.y - max(0f, gallop) * 0.5f), u * 0.07f, StrokeCap.Round)
        s.drawLine(pal.armorLight.copy(alpha = alpha), Offset(anchor.x + dir * u * 0.20f, horseY), Offset(anchor.x + dir * (u * 0.32f - gallop), anchor.y - max(0f, -gallop) * 0.5f), u * 0.07f, StrokeCap.Round)

        // Tail flowing behind
        val tail = Path().apply {
            moveTo(anchor.x - dir * u * 0.28f, horseY - u * 0.04f)
            quadraticTo(anchor.x - dir * u * 0.48f, horseY + u * 0.08f, anchor.x - dir * u * 0.40f, horseY + u * 0.28f)
        }
        s.drawPath(tail, pal.clothPrimary.copy(alpha = alpha), style = Stroke(width = (u * 0.075f).coerceAtLeast(2f), cap = StrokeCap.Round))

        // Sculpted muscular horse torso
        s.drawOval(
            brush = Brush.verticalGradient(listOf(pal.armorLight.copy(alpha = alpha), pal.armorMid.copy(alpha = alpha), pal.armorDark.copy(alpha = alpha))),
            topLeft = Offset(anchor.x - u * 0.32f, horseY - u * 0.17f),
            size = Size(u * 0.64f, u * 0.30f)
        )
        // Royal saddle blanket
        s.drawRoundRect(pal.clothPrimary.copy(alpha = alpha), Offset(anchor.x - u * 0.15f, horseY - u * 0.16f), Size(u * 0.30f, u * 0.23f), CornerRadius(u * 0.04f))
        s.drawRoundRect(pal.trimGold.copy(alpha = alpha), Offset(anchor.x - u * 0.15f, horseY - u * 0.16f), Size(u * 0.30f, u * 0.23f), CornerRadius(u * 0.04f), style = Stroke(width = (u * 0.028f).coerceAtLeast(1f)))

        // Distinct arched horse neck, snout, mane & pointed ear!
        val neckAndHead = Path().apply {
            moveTo(anchor.x + dir * u * 0.10f, horseY - u * 0.08f)
            lineTo(anchor.x + dir * u * 0.20f, horseY - u * 0.46f)
            lineTo(anchor.x + dir * u * 0.29f, horseY - u * 0.56f) // Ear tip!
            lineTo(anchor.x + dir * u * 0.33f, horseY - u * 0.45f)
            lineTo(anchor.x + dir * u * 0.48f, horseY - u * 0.35f) // Snout tip
            lineTo(anchor.x + dir * u * 0.43f, horseY - u * 0.26f) // Jaw
            lineTo(anchor.x + dir * u * 0.31f, horseY - u * 0.24f)
            lineTo(anchor.x + dir * u * 0.29f, horseY + u * 0.04f)
            close()
        }
        s.drawPath(neckAndHead, Brush.verticalGradient(listOf(pal.armorLight.copy(alpha = alpha), pal.armorMid.copy(alpha = alpha))))
        s.drawPath(neckAndHead, pal.holoGlow.copy(alpha = 0.78f), style = Stroke(width = (u * 0.025f).coerceAtLeast(1.1f)))
        // Glowing horse eye
        s.drawCircle(pal.holoCore, (u * 0.028f).coerceAtLeast(1.2f), Offset(anchor.x + dir * u * 0.32f, horseY - u * 0.37f))

        // Mounted armored knight rider
        val riderY = horseY - u * 0.46f
        s.drawRoundRect(pal.clothPrimary.copy(alpha = alpha), Offset(anchor.x - u * 0.14f, riderY + u * 0.06f), Size(u * 0.26f, u * 0.26f), CornerRadius(u * 0.05f))
        s.drawCircle(pal.armorLight.copy(alpha = alpha), u * 0.105f, Offset(anchor.x - dir * u * 0.02f, riderY - u * 0.02f))
        s.drawOval(pal.holoGlow.copy(alpha = 0.92f), Offset(anchor.x - dir * u * 0.18f, riderY - u * 0.16f), Size(u * 0.18f, u * 0.09f))
        // Raised knight lance
        s.drawLine(pal.holoCore.copy(alpha = alpha), Offset(anchor.x + dir * u * 0.08f, riderY + u * 0.16f), Offset(anchor.x + dir * u * 0.22f, riderY - u * 0.36f), (u * 0.046f).coerceAtLeast(1.6f), StrokeCap.Round)
    }

    /** Tall unmistakable Bishop with split pointed miter & golden crozier! */
    private fun drawBishopMiter(
        s: DrawScope, pal: TeamPalette, anchor: Offset, h: Float, u: Float,
        stride: Float, breath: Float, facing: Float, alpha: Float
    ) {
        val w = u * 0.66f
        val shoulderY = anchor.y - h * 0.66f + breath
        drawFlowingCape(s, pal, shoulderY, anchor.x, anchor.y, w * 0.98f, stride, alpha, facing)
        drawLegs(s, pal, anchor, h, w * 0.72f, stride * 0.7f, alpha)
        val robe = Path().apply {
            moveTo(anchor.x - w * 0.19f, shoulderY)
            lineTo(anchor.x + w * 0.19f, shoulderY)
            lineTo(anchor.x + w * 0.32f, anchor.y - h * 0.04f)
            lineTo(anchor.x - w * 0.32f, anchor.y - h * 0.04f)
            close()
        }
        s.drawPath(robe, Brush.verticalGradient(listOf(pal.armorLight.copy(alpha = alpha), pal.clothPrimary.copy(alpha = alpha), pal.clothShade.copy(alpha = alpha))))
        s.drawPath(robe, pal.trimGold.copy(alpha = 0.85f * alpha), style = Stroke(width = (u * 0.025f).coerceAtLeast(1f)))
        // Vertical golden stole
        s.drawLine(pal.trimGold.copy(alpha = alpha), Offset(anchor.x, shoulderY), Offset(anchor.x, anchor.y - h * 0.06f), u * 0.065f)
        // Head + tall split miter with golden diagonal stripe
        val headC = Offset(anchor.x, shoulderY - h * 0.085f)
        s.drawCircle(pal.skin.copy(alpha = alpha), h * 0.082f, headC)
        val miter = Path().apply {
            moveTo(headC.x - u * 0.135f, headC.y - h * 0.03f)
            quadraticTo(headC.x - u * 0.10f, headC.y - h * 0.22f, headC.x, headC.y - h * 0.29f)
            quadraticTo(headC.x + u * 0.10f, headC.y - h * 0.22f, headC.x + u * 0.135f, headC.y - h * 0.03f)
            close()
        }
        s.drawPath(miter, pal.armorLight.copy(alpha = alpha))
        s.drawPath(miter, pal.trimGold.copy(alpha = alpha), style = Stroke(width = (u * 0.032f).coerceAtLeast(1.2f)))
        // Iconic diagonal slit line on Bishop miter
        s.drawLine(pal.clothPrimary, Offset(headC.x - u * 0.04f, headC.y - h * 0.19f), Offset(headC.x + u * 0.05f, headC.y - h * 0.11f), (u * 0.036f).coerceAtLeast(1.4f), StrokeCap.Round)
        s.drawCircle(pal.holoGlow, u * 0.045f, Offset(headC.x, headC.y - h * 0.30f))
        // Curved golden crozier staff
        val sx = anchor.x + facing * w * 0.36f
        s.drawLine(pal.trimGold.copy(alpha = alpha), Offset(sx, anchor.y - h * 0.03f), Offset(sx, shoulderY - h * 0.20f), (u * 0.042f).coerceAtLeast(1.5f), StrokeCap.Round)
        s.drawCircle(pal.holoGlow.copy(alpha = 0.85f), u * 0.075f, Offset(sx, shoulderY - h * 0.22f))
        s.drawCircle(pal.holoCore, u * 0.035f, Offset(sx, shoulderY - h * 0.22f))
    }

    /** Graceful Queen with flared gown, 5-spike jewel tiara (no cross!), and floating crystal orb! */
    private fun drawQueenTiara(
        s: DrawScope, pal: TeamPalette, anchor: Offset, h: Float, u: Float,
        stride: Float, breath: Float, facing: Float, alpha: Float
    ) {
        val w = u * 0.78f
        val shoulderY = anchor.y - h * 0.69f + breath
        drawFlowingCape(s, pal, shoulderY, anchor.x, anchor.y, w * 1.18f, stride, alpha, facing)
        // Flared royal gown with golden hem
        val gown = Path().apply {
            moveTo(anchor.x - w * 0.17f, shoulderY)
            lineTo(anchor.x + w * 0.17f, shoulderY)
            lineTo(anchor.x + w * 0.39f + stride * u * 0.04f, anchor.y - h * 0.02f)
            lineTo(anchor.x - w * 0.39f + stride * u * 0.04f, anchor.y - h * 0.02f)
            close()
        }
        s.drawPath(gown, Brush.verticalGradient(listOf(pal.armorLight.copy(alpha = alpha), pal.clothPrimary.copy(alpha = alpha), pal.clothShade.copy(alpha = alpha))))
        s.drawLine(pal.trimGold, Offset(anchor.x - w * 0.37f, anchor.y - h * 0.04f), Offset(anchor.x + w * 0.37f, anchor.y - h * 0.04f), (u * 0.055f).coerceAtLeast(2f))
        s.drawPath(gown, pal.holoGlow.copy(alpha = 0.78f), style = Stroke(width = (u * 0.026f).coerceAtLeast(1f)))
        // Waist sash & chest jewel
        s.drawLine(pal.trimGold, Offset(anchor.x - w * 0.17f, shoulderY + h * 0.21f), Offset(anchor.x + w * 0.17f, shoulderY + h * 0.21f), u * 0.05f)
        s.drawCircle(pal.holoCore, u * 0.045f, Offset(anchor.x, shoulderY + h * 0.11f))
        // Head + distinct 5-spike jewel tiara
        val headC = Offset(anchor.x, shoulderY - h * 0.09f)
        s.drawCircle(pal.skin.copy(alpha = alpha), h * 0.085f, headC)
        val cb = headC.y - h * 0.065f
        val tiara = Path().apply {
            moveTo(headC.x - u * 0.15f, cb)
            lineTo(headC.x - u * 0.19f, cb - h * 0.11f)
            lineTo(headC.x - u * 0.09f, cb - h * 0.05f)
            lineTo(headC.x - u * 0.05f, cb - h * 0.14f)
            lineTo(headC.x, cb - h * 0.06f)
            lineTo(headC.x + u * 0.05f, cb - h * 0.14f)
            lineTo(headC.x + u * 0.09f, cb - h * 0.05f)
            lineTo(headC.x + u * 0.19f, cb - h * 0.11f)
            lineTo(headC.x + u * 0.15f, cb)
            close()
        }
        s.drawPath(tiara, pal.trimGold.copy(alpha = alpha))
        s.drawCircle(pal.holoCore, u * 0.032f, Offset(headC.x - u * 0.19f, cb - h * 0.115f))
        s.drawCircle(pal.holoCore, u * 0.036f, Offset(headC.x - u * 0.05f, cb - h * 0.145f))
        s.drawCircle(pal.holoCore, u * 0.036f, Offset(headC.x + u * 0.05f, cb - h * 0.145f))
        s.drawCircle(pal.holoCore, u * 0.032f, Offset(headC.x + u * 0.19f, cb - h * 0.115f))
        // Floating luminous orb wand
        val wx = anchor.x + facing * w * 0.36f
        s.drawLine(pal.trimGold, Offset(wx, anchor.y - h * 0.25f), Offset(wx, shoulderY - h * 0.14f), (u * 0.042f).coerceAtLeast(1.4f))
        s.drawCircle(pal.holoGlow.copy(alpha = 0.85f), u * 0.09f, Offset(wx, shoulderY - h * 0.16f))
        s.drawCircle(pal.holoCore, u * 0.05f, Offset(wx, shoulderY - h * 0.16f))
    }

    /** Tallest King with imperial arched dome crown, glowing tall cross, broad mantle, and royal scepter! */
    private fun drawKingImperial(
        s: DrawScope, pal: TeamPalette, anchor: Offset, h: Float, u: Float,
        stride: Float, breath: Float, facing: Float, alpha: Float
    ) {
        val w = u * 0.84f
        val shoulderY = anchor.y - h * 0.69f + breath
        drawFlowingCape(s, pal, shoulderY, anchor.x, anchor.y, w * 1.25f, stride, alpha, facing)
        drawLegs(s, pal, anchor, h, w * 0.90f, stride, alpha)
        // Broad imperial breastplate
        s.drawRoundRect(
            brush = Brush.verticalGradient(listOf(pal.armorLight.copy(alpha = alpha), pal.clothPrimary.copy(alpha = alpha), pal.clothShade.copy(alpha = alpha))),
            topLeft = Offset(anchor.x - w * 0.28f, shoulderY),
            size = Size(w * 0.56f, h * 0.39f),
            cornerRadius = CornerRadius(w * 0.10f)
        )
        s.drawRoundRect(
            color = pal.trimGold.copy(alpha = alpha),
            topLeft = Offset(anchor.x - w * 0.28f, shoulderY),
            size = Size(w * 0.56f, h * 0.39f),
            cornerRadius = CornerRadius(w * 0.10f),
            style = Stroke(width = (u * 0.036f).coerceAtLeast(1.3f))
        )
        // Wide golden royal mantle across shoulders
        s.drawLine(pal.trimGold.copy(alpha = alpha), Offset(anchor.x - w * 0.34f, shoulderY + h * 0.02f), Offset(anchor.x + w * 0.34f, shoulderY + h * 0.02f), u * 0.09f, StrokeCap.Round)
        // Royal chest cross emblem
        s.drawLine(pal.holoCore, Offset(anchor.x, shoulderY + h * 0.09f), Offset(anchor.x, shoulderY + h * 0.24f), u * 0.042f)
        s.drawLine(pal.holoCore, Offset(anchor.x - u * 0.08f, shoulderY + h * 0.15f), Offset(anchor.x + u * 0.08f, shoulderY + h * 0.15f), u * 0.042f)
        // Tall golden imperial scepter
        val sx = anchor.x + facing * w * 0.40f
        s.drawLine(pal.trimGold.copy(alpha = alpha), Offset(sx, anchor.y - h * 0.02f), Offset(sx, shoulderY - h * 0.24f), (u * 0.052f).coerceAtLeast(1.8f), StrokeCap.Round)
        s.drawCircle(pal.holoGlow, u * 0.095f, Offset(sx, shoulderY - h * 0.26f))
        s.drawCircle(pal.holoCore, u * 0.05f, Offset(sx, shoulderY - h * 0.26f))
        // Head + distinct imperial closed-dome crown + tall radiant cross!
        val headC = Offset(anchor.x, shoulderY - h * 0.09f)
        s.drawCircle(pal.skin.copy(alpha = alpha), h * 0.086f, headC)
        val cb = headC.y - h * 0.06f
        // Golden headband
        s.drawRoundRect(pal.trimGold.copy(alpha = alpha), Offset(headC.x - u * 0.155f, cb - h * 0.045f), Size(u * 0.31f, h * 0.055f), CornerRadius(u * 0.02f))
        // Imperial arched crown dome
        s.drawArc(pal.clothPrimary.copy(alpha = alpha), 180f, 180f, true, Offset(headC.x - u * 0.145f, cb - h * 0.135f), Size(u * 0.29f, h * 0.18f))
        s.drawArc(pal.trimGold.copy(alpha = alpha), 180f, 180f, false, Offset(headC.x - u * 0.145f, cb - h * 0.135f), Size(u * 0.29f, h * 0.18f), style = Stroke(width = (u * 0.036f).coerceAtLeast(1.2f)))
        // Iconic glowing royal cross towering above King's crown!
        s.drawLine(pal.trimGold, Offset(headC.x, cb - h * 0.12f), Offset(headC.x, cb - h * 0.27f), (u * 0.055f).coerceAtLeast(1.8f), StrokeCap.Round)
        s.drawLine(pal.trimGold, Offset(headC.x - u * 0.085f, cb - h * 0.20f), Offset(headC.x + u * 0.085f, cb - h * 0.20f), (u * 0.055f).coerceAtLeast(1.8f), StrokeCap.Round)
        s.drawCircle(pal.holoCore, (u * 0.038f).coerceAtLeast(1.4f), Offset(headC.x, cb - h * 0.20f))
    }

    private fun drawTopViewHologramToken(
        s: DrawScope, type: PieceType, pal: TeamPalette, center: Offset,
        unitSize: Float, isSelected: Boolean, isInCheck: Boolean, idlePhase: Float
    ) {
        val r = unitSize * if (isSelected) 0.43f else if (type == PieceType.PAWN) 0.31f else 0.38f
        if (isInCheck) {
            val pulse = 0.6f + 0.4f * sin(idlePhase * 8f)
            s.drawCircle(Color(0xFFFF2424).copy(alpha = 0.68f * pulse), r * 1.28f, center)
        }
        s.drawCircle(pal.holoGlow.copy(alpha = 0.35f), r * 1.15f, center)
        s.drawCircle(Brush.radialGradient(listOf(pal.armorLight, pal.clothShade), center, r), r, center)
        s.drawCircle(pal.trimGold, r, center, style = Stroke(width = (unitSize * 0.055f).coerceAtLeast(1.5f)))
        val sr = r * 0.56f
        when (type) {
            PieceType.KING -> {
                s.drawLine(pal.holoCore, Offset(center.x, center.y - sr), Offset(center.x, center.y + sr), unitSize * 0.09f, StrokeCap.Round)
                s.drawLine(pal.holoCore, Offset(center.x - sr * 0.72f, center.y - sr * 0.25f), Offset(center.x + sr * 0.72f, center.y - sr * 0.25f), unitSize * 0.09f, StrokeCap.Round)
            }
            PieceType.QUEEN -> {
                val p = Path().apply {
                    moveTo(center.x - sr, center.y + sr * 0.6f)
                    lineTo(center.x - sr * 0.75f, center.y - sr * 0.7f)
                    lineTo(center.x - sr * 0.2f, center.y)
                    lineTo(center.x, center.y - sr * 0.9f)
                    lineTo(center.x + sr * 0.2f, center.y)
                    lineTo(center.x + sr * 0.75f, center.y - sr * 0.7f)
                    lineTo(center.x + sr, center.y + sr * 0.6f)
                    close()
                }
                s.drawPath(p, pal.holoCore)
            }
            PieceType.ROOK -> {
                s.drawRect(pal.holoCore, Offset(center.x - sr * 0.65f, center.y - sr * 0.6f), Size(sr * 1.3f, sr * 1.2f))
                s.drawRect(pal.clothShade, Offset(center.x - sr * 0.25f, center.y - sr * 0.6f), Size(sr * 0.5f, sr * 0.35f))
            }
            PieceType.BISHOP -> {
                val p = Path().apply {
                    moveTo(center.x, center.y - sr * 0.9f)
                    lineTo(center.x + sr * 0.62f, center.y + sr * 0.2f)
                    lineTo(center.x, center.y + sr * 0.75f)
                    lineTo(center.x - sr * 0.62f, center.y + sr * 0.2f)
                    close()
                }
                s.drawPath(p, pal.holoCore)
            }
            PieceType.KNIGHT -> {
                val p = Path().apply {
                    moveTo(center.x - sr * 0.6f, center.y + sr * 0.7f)
                    lineTo(center.x - sr * 0.2f, center.y - sr * 0.8f)
                    lineTo(center.x + sr * 0.75f, center.y - sr * 0.35f)
                    lineTo(center.x + sr * 0.2f, center.y + sr * 0.1f)
                    lineTo(center.x + sr * 0.55f, center.y + sr * 0.7f)
                    close()
                }
                s.drawPath(p, pal.holoCore)
            }
            PieceType.PAWN -> {
                s.drawCircle(pal.holoCore, sr * 0.45f, Offset(center.x, center.y - sr * 0.25f))
                s.drawRoundRect(pal.holoCore, Offset(center.x - sr * 0.5f, center.y + sr * 0.15f), Size(sr, sr * 0.55f), CornerRadius(sr * 0.2f))
            }
        }
    }
}
