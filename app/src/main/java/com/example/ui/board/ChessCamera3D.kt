package com.example.ui.board

import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.sin

data class CameraState3D(
    val yawDegrees: Float = 0f,      // Fixed straight board — zero rotation
    val pitchDegrees: Float = 89f,   // Straight top-down classic wooden board view
    val zoom: Float = 1.0f,
    val isTopView: Boolean = true,
    val flipped: Boolean = false
) {
    fun clamped(): CameraState3D = copy(
        yawDegrees = 0f,
        pitchDegrees = 89f,
        zoom = zoom.coerceIn(0.85f, 1.5f),
        isTopView = true
    )
}

data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val depth: Float,
    val scale: Float
)

/**
 * Projects 3D board-space coordinates into 2D canvas coordinates.
 * Board coordinates: wx in [-4..+4], wz in [-4..+4] (z = +4 near White's side, -4 near Black's side), wy >= 0 upward.
 */
class BoardProjector3D(
    private val centerX: Float,
    private val centerY: Float,
    private val baseUnitPx: Float,
    val camera: CameraState3D,
    val verticalUnitPx: Float = baseUnitPx
) {
    private val yawRad = Math.toRadians((camera.yawDegrees + if (camera.flipped) 180f else 0f).toDouble())
    private val pitchRad = Math.toRadians((if (camera.isTopView) 89f else camera.pitchDegrees).toDouble())
    private val cosY = cos(yawRad).toFloat()
    private val sinY = sin(yawRad).toFloat()
    private val cosP = cos(pitchRad).toFloat()
    private val sinP = sin(pitchRad).toFloat()
    private val fovDist = 16.5f
    private val scaleBase = baseUnitPx * camera.zoom
    private val scaleX = baseUnitPx * camera.zoom
    private val scaleY = verticalUnitPx * camera.zoom

    fun project(wx: Float, wy: Float, wz: Float): ProjectedPoint {
        // Rotate around Y axis (yaw)
        val rx = wx * cosY - wz * sinY
        val rz = wx * sinY + wz * cosY

        if (camera.isTopView) {
            // Exact straight projection (supports full-height rectangular filling when verticalUnitPx != baseUnitPx)
            val sx = centerX + rx * scaleX
            val sy = centerY + (rz - wy * 0.45f) * scaleY
            return ProjectedPoint(sx, sy, rz, 1.0f)
        }

        // Tilt around X axis (pitch) for 3D perspective views
        val ry = wy * sinP + rz * cosP * -1f
        val depthZ = rz * sinP - wy * cosP

        val perspDenom = (fovDist - depthZ).coerceAtLeast(3.5f)
        val persp = fovDist / perspDenom
        val sx = centerX + rx * scaleBase * persp
        val sy = centerY - ry * scaleBase * persp - wy * scaleBase * (cosP * 0.42f) * persp
        return ProjectedPoint(sx, sy, depthZ, persp)
    }

    /** Exact mapping for flat board tiles (wy = height) */
    fun boardCorner(col: Int, row: Int, height: Float = 0f): Offset {
        // col 0..8 left to right (A..H), row 0..8 back(8) to front(1)
        val wx = col - 4f
        val wz = 4f - row // rank 1 (row=0) -> wz = +4 (front), rank 8 (row=8) -> wz = -4 (back)
        val p = project(wx, height, wz)
        return Offset(p.x, p.y)
    }

    /** Square center in world coords: file 0..7, rank 0..7 */
    fun squareWorld(file: Int, rank: Int): Pair<Float, Float> = (file - 3.5f) to (3.5f - rank)

    /** Hit-test tap offset against the 64 board polygons using point-in-quad check */
    fun hitTestSquare(tap: Offset): Pair<Int, Int>? {
        var best: Pair<Int, Int>? = null
        var bestDepth = Float.NEGATIVE_INFINITY
        for (rank in 0..7) {
            for (file in 0..7) {
                val p0 = boardCorner(file, rank)
                val p1 = boardCorner(file + 1, rank)
                val p2 = boardCorner(file + 1, rank + 1)
                val p3 = boardCorner(file, rank + 1)
                if (pointInQuad(tap, p0, p1, p2, p3)) {
                    val (wx, wz) = squareWorld(file, rank)
                    val depth = project(wx, 0f, wz).depth
                    if (depth > bestDepth) {
                        bestDepth = depth
                        best = file to rank
                    }
                }
            }
        }
        return best
    }

    private fun pointInQuad(p: Offset, a: Offset, b: Offset, c: Offset, d: Offset): Boolean {
        return sameSign(cross(a, b, p), cross(b, c, p)) &&
            sameSign(cross(b, c, p), cross(c, d, p)) &&
            sameSign(cross(c, d, p), cross(d, a, p))
    }

    private fun cross(a: Offset, b: Offset, p: Offset): Float =
        (b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x)

    private fun sameSign(a: Float, b: Float): Boolean = (a >= 0f && b >= 0f) || (a <= 0f && b <= 0f)
}
