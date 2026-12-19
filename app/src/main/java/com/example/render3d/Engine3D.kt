package com.example.render3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.data.GraphicsQuality
import com.example.data.WeatherType
import com.example.engine.WorldConfig
import kotlin.math.*

/**
 * Lightweight, zero-allocation-friendly 3D vector for true perspective world projection and Lambert lighting.
 */
data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z

    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

data class ProjectedPoint(
    val sx: Float,
    val sy: Float,
    val depth: Float,      // Positive distance in front of camera
    val perspScale: Float  // Pixels per world unit at this depth
)

/**
 * True 3D Perspective Orbit Camera with full 360° yaw, adjustable pitch tilt, and FOV focal projection.
 * World coordinates: X = East(+), Y = Up(+), Z = South(+).
 * Existing 2D world (x, y) maps directly to 3D ground coordinates (x, terrainHeight(x, y), y).
 */
class Camera3D(
    val target: Vec3,
    val yawRad: Float,
    val pitchRad: Float,
    val distance: Float,
    val screenW: Float,
    val screenH: Float,
    val nearClip: Float = if (distance < 1f) 6f else 42f
) {
    val isFirstPerson: Boolean = distance < 1f
    private val cosYaw = cos(yawRad)
    private val sinYaw = sin(yawRad)
    private val cosPitch = cos(pitchRad)
    private val sinPitch = sin(pitchRad)

    // Focal length tuned for immersive natural 3D perspective
    val focalLength: Float = if (isFirstPerson) screenH * 1.02f else screenH * 1.18f
    private val centerX: Float = screenW * 0.5f
    private val centerY: Float = if (isFirstPerson) screenH * 0.50f else screenH * 0.54f
    private val horizCamber: Float = ((screenW / (2f * focalLength.coerceAtLeast(1f))) + 0.65f).coerceAtLeast(0.95f)

    // World-space camera eye position (useful for backface culling & specular reflections)
    val eyePos: Vec3 = Vec3(
        x = target.x + sinYaw * cosPitch * distance,
        y = target.y + sinPitch * distance,
        z = target.z + cosYaw * cosPitch * distance
    )

    // Camera forward horizontal vector on XZ plane (used to align joystick movement & aiming with camera yaw!)
    fun forwardXZ(): Pair<Float, Float> = Pair(-sinYaw, -cosYaw)
    fun rightXZ(): Pair<Float, Float> = Pair(cosYaw, -sinYaw)

    /**
     * Zero-allocation squared-distance + horizontal camera frustum pre-cull on XZ plane.
     * Always keeps items within radiusMargin of target to prevent near-camera popping or tile holes.
     */
    fun isVisibleXZ(wx: Float, wz: Float, maxDistFromTarget: Float, radiusMargin: Float = 160f): Boolean {
        val tdx = wx - target.x
        val tdz = wz - target.z
        val tDistSq = tdx * tdx + tdz * tdz
        if (tDistSq <= radiusMargin * radiusMargin) return true
        val lim = maxDistFromTarget + radiusMargin
        if (tDistSq > lim * lim) return false
        val edx = wx - eyePos.x
        val edz = wz - eyePos.z
        val fwdDot = edx * (-sinYaw) + edz * (-cosYaw)
        if (fwdDot < -radiusMargin) return false
        val rightDot = edx * cosYaw - edz * sinYaw
        val maxSide = fwdDot.coerceAtLeast(0f) * horizCamber + radiusMargin
        return abs(rightDot) <= maxSide
    }

    fun toCameraSpace(wx: Float, wy: Float, wz: Float): Vec3 {
        val dx = wx - target.x
        val dy = wy - target.y
        val dz = wz - target.z

        // Rotate around Y axis by -yaw
        val rx = dx * cosYaw - dz * sinYaw
        val rz = dx * sinYaw + dz * cosYaw

        // Rotate around X axis by pitch (positive pitch looks downward)
        val camY = dy * cosPitch - rz * sinPitch
        val camZ = distance - (dy * sinPitch + rz * cosPitch)
        return Vec3(rx, camY, camZ)
    }

    fun camX(dx: Float, dz: Float): Float = dx * cosYaw - dz * sinYaw

    fun camYFromLocal(dx: Float, dy: Float, dz: Float): Float {
        val rz = dx * sinYaw + dz * cosYaw
        return dy * cosPitch - rz * sinPitch
    }

    fun camZFromLocal(dx: Float, dy: Float, dz: Float): Float {
        val rz = dx * sinYaw + dz * cosYaw
        return distance - (dy * sinPitch + rz * cosPitch)
    }

    fun screenX(cx: Float, cz: Float): Float {
        val safeZ = if (cz >= nearClip) cz else nearClip
        return centerX + cx * (focalLength / safeZ)
    }

    fun screenY(cy: Float, cz: Float): Float {
        val safeZ = if (cz >= nearClip) cz else nearClip
        return centerY - cy * (focalLength / safeZ)
    }

    fun projectCameraSpace(camPt: Vec3): ProjectedPoint {
        val safeZ = camPt.z.coerceAtLeast(nearClip)
        val persp = focalLength / safeZ
        return ProjectedPoint(
            sx = centerX + camPt.x * persp,
            sy = centerY - camPt.y * persp,
            depth = safeZ,
            perspScale = persp
        )
    }

    /**
     * Projects a 3D world point (wx, wy, wz) into 2D screen space with perspective divide.
     * Returns null if point is behind the near clip plane.
     */
    fun project(wx: Float, wy: Float, wz: Float): ProjectedPoint? {
        val dx = wx - target.x
        val dy = wy - target.y
        val dz = wz - target.z
        val rx = dx * cosYaw - dz * sinYaw
        val rz = dx * sinYaw + dz * cosYaw
        val camZ = distance - (dy * sinPitch + rz * cosPitch)
        if (camZ < nearClip) return null
        val camY = dy * cosPitch - rz * sinPitch
        val persp = focalLength / camZ
        return ProjectedPoint(
            sx = centerX + rx * persp,
            sy = centerY - camY * persp,
            depth = camZ,
            perspScale = persp
        )
    }

    fun project(v: Vec3): ProjectedPoint? = project(v.x, v.y, v.z)

    /**
     * Screen Y coordinate of the 3D horizon line at infinity (exact optical perspective in FPS!).
     */
    fun horizonScreenY(): Float {
        return if (isFirstPerson) {
            centerY - (sinPitch / cosPitch.coerceAtLeast(0.18f)) * focalLength
        } else {
            centerY + (sinPitch / cosPitch.coerceAtLeast(0.15f)) * focalLength * 0.34f - screenH * 0.38f
        }
    }
}

/**
 * Continuous 3D terrain elevation heightfield across the entire 5200 x 3200 valley!
 */
object ValleyHeightfield {
    fun heightAt(wx: Float, wz: Float, weather: WeatherType, floodLevel: Float = 0f): Float {
        // Base rolling valley terrain + Farm Terrace + Eastern Alpine Mountains + Northern Ridge
        var baseH = sin(wx * 0.0014f + 0.3f) * 4.2f + cos(wz * 0.0016f) * 4.2f

        // 1. Scenic Climbable Northern Alpine Ridge (wz < VALLEY_TOP_Y)
        if (wz < WorldConfig.VALLEY_TOP_Y) {
            val t = ((WorldConfig.VALLEY_TOP_Y - wz) / 420f).coerceIn(0f, 1.5f)
            val smooth = t * t * (3f - 2f * t.coerceAtMost(1f))
            val ridgeWave = sin(wx * 0.0024f) * 28f + cos(wx * 0.0056f + 0.7f) * 16f
            baseH += smooth * 145f + ridgeWave * t.coerceAtMost(1f)
        }

        // 2. Towering Eastern Alpine Mountain Range (wx > 4880f) with high Mountain Lake Plateau & Cliff Peaks!
        if (wx > 4880f) {
            val et = ((wx - 4880f) / 1400f).coerceIn(0f, 1.6f)
            val smoothE = et * et * (3f - 2f * et.coerceAtMost(1f))
            val crags = sin(wx * 0.0031f + wz * 0.0018f) * 34f + cos(wz * 0.0034f - 0.5f) * 28f
            baseH += smoothE * 175f + crags * (et * 0.85f).coerceAtMost(1.1f)

            // Extra towering alpine summits north & east of Waterfall/Summit
            val dSummit = hypot(wx - WorldConfig.mountainSummitPos.first, wz - WorldConfig.mountainSummitPos.second)
            if (dSummit < 640f) {
                val st = 1f - (dSummit / 640f)
                baseH += st * st * 115f
            }
            // High Waterfall Ridge cliff wall behind waterfall
            val dFallBack = hypot(wx - (WorldConfig.mountainWaterfallPos.first + 160f), wz - (WorldConfig.mountainWaterfallPos.second - 140f))
            if (dFallBack < 520f) {
                val ft = 1f - (dFallBack / 520f)
                baseH += ft * ft * 140f
            }
        }

        // 2b. Gentle Western Foothill Rim (wx < 160f) & Southern Valley Exit Ridge (wz > 3360f)
        if (wx < 160f) {
            val wt = ((160f - wx) / 340f).coerceIn(0f, 1.4f)
            val smoothW = wt * wt * (3f - 2f * wt.coerceAtMost(1f))
            val wWave = sin(wz * 0.0029f + 0.5f) * 24f + cos(wz * 0.0061f) * 14f
            baseH += smoothW * 120f + wWave * wt.coerceAtMost(1f)
        }
        if (wz > 3360f) {
            val st = ((wz - 3360f) / 380f).coerceIn(0f, 1.4f)
            val smoothS = st * st * (3f - 2f * st.coerceAtMost(1f))
            val sWave = sin(wx * 0.0024f) * 26f + cos(wx * 0.0053f) * 14f
            baseH += smoothS * 128f + sWave * st.coerceAtMost(1f)
        }

        // Flatten cozy terraced plateau around Mountain Crystal Lake so players can walk right to the shore!
        val mdx = (wx - WorldConfig.mountainLakeCenter.first) / (WorldConfig.MOUNTAIN_LAKE_RX + 145f)
        val mdy = (wz - WorldConfig.mountainLakeCenter.second) / (WorldConfig.MOUNTAIN_LAKE_RY + 145f)
        val md = sqrt(mdx * mdx + mdy * mdy)
        val lakePlateauY = 128f
        if (md < 1f) {
            val edgeBlend = ((md - 0.65f) / 0.35f).coerceIn(0f, 1f)
            val smoothEdge = edgeBlend * edgeBlend * (3f - 2f * edgeBlend)
            val basin = if (md < 0.66f) -22f * (1f - (md / 0.66f).pow(2)) else 0f
            baseH = lerpFloat(lakePlateauY + basin, baseH, smoothEdge)
        }

        // Cozy raised Farm Garden Plateau
        val fx0 = WorldConfig.FARM_ORIGIN_X - 30f
        val fx1 = WorldConfig.FARM_ORIGIN_X + WorldConfig.PLOT_COLS * WorldConfig.PLOT_SIZE + 30f
        val fz0 = WorldConfig.FARM_ORIGIN_Y - 30f
        val fz1 = WorldConfig.FARM_ORIGIN_Y + WorldConfig.PLOT_ROWS * WorldConfig.PLOT_SIZE + 30f
        if (wx in fx0..fx1 && wz in fz0..fz1) {
            baseH = 7f
        }

        // 3. Arched 3D Wooden Bridges physically arch UP over the river canyon!
        val riverCx = WorldConfig.riverCenterX(wz)
        val distFromRiver = abs(wx - riverCx)
        if (WorldConfig.isOnBridge(wx, wz)) {
            val archFrac = (1f - (distFromRiver / 172f)).coerceIn(0f, 1f)
            return 4f + sin(archFrac * PI.toFloat() * 0.5f) * 22f
        }

        // 4. Contained Sunken 3D River Canyon with Sculpted Natural Bank Levees (+4.5f berm) emerging from Northern Spring!
        if (wz >= WorldConfig.VALLEY_TOP_Y - 62f) {
            val springBlend = ((wz - (WorldConfig.VALLEY_TOP_Y - 62f)) / 95f).coerceIn(0f, 1f)
            val riverHw = WorldConfig.riverHalfWidth(wz, weather, floodLevel)
            val canyonRim = riverHw + 46f
            if (distFromRiver < canyonRim) {
                val t = ((distFromRiver - riverHw) / 46f).coerceIn(0f, 1f)
                val smooth = t * t * (3f - 2f * t)
                val carvedY = -28f + smooth * 32.5f // Rises from -28 riverbed up to +4.5 natural levee rim!
                return lerpFloat(baseH, carvedY, springBlend)
            } else if (distFromRiver < canyonRim + 90f) {
                val bt = 1f - ((distFromRiver - canyonRim) / 90f).coerceIn(0f, 1f)
                baseH += bt * bt * 4.5f * springBlend
            }
        }

        // 5. South-West Tranquil Lily-Pad Pond basin
        val pdx = (wx - WorldConfig.pondCenter.first) / (WorldConfig.POND_RX + 46f + floodLevel * 16f)
        val pdy = (wz - WorldConfig.pondCenter.second) / (WorldConfig.POND_RY + 46f + floodLevel * 12f)
        val pd = sqrt(pdx * pdx + pdy * pdy)
        if (pd < 1f) {
            val isDock = WorldConfig.pondDockRect.contains(Offset(wx, wz))
            if (isDock) return 4f
            val t = ((pd - 0.72f) / 0.28f).coerceIn(0f, 1f)
            val smooth = t * t * (3f - 2f * t)
            return -22f + smooth * 25.5f
        }

        return baseH
    }

    private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /**
     * Dynamic 3D Sun direction vector shifting across the sky from golden sunrise to warm sunset!
     */
    fun sunDirection(minuteOfDay: Int): Vec3 {
        val frac = ((minuteOfDay - 360f) / 840f).coerceIn(0f, 1f) // 06:00 -> 20:00
        val angle = frac * PI.toFloat()
        val sx = -cos(angle) * 0.85f
        val sy = (sin(angle) * 0.92f).coerceAtLeast(0.24f)
        val sz = 0.42f
        return Vec3(sx, sy, sz).normalized()
    }
}

/**
 * Depth-sortable 3D scene element (either a shaded 3D polygon or a 3D-projected vertical sprite/billboard).
 */
sealed class Scene3DItem(val depth: Float) {
    class Poly(
        depth: Float,
        val ptCount: Int,
        val x0: Float,
        val y0: Float,
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        val x3: Float = 0f,
        val y3: Float = 0f,
        val extraXY: FloatArray? = null,
        val fillColor: Color,
        val strokeColor: Color? = null,
        val strokeWidth: Float = 0.95f,
        val highlightColor: Color? = null
    ) : Scene3DItem(depth)

    class CustomDraw(
        depth: Float,
        val drawBlock: DrawScope.() -> Unit
    ) : Scene3DItem(depth)
}

/**
 * Collects 3D meshes with automatic backface culling, Lambertian + hemispheric 3D lighting,
 * adaptive LOD & distance atmospheric blending, then flushes back-to-front!
 */
class Scene3DCollector(
    val camera: Camera3D,
    val sunDir: Vec3,
    val ambientSky: Color,
    val fogColor: Color,
    val isEvening: Boolean,
    val sunTint: Color = Color(0xFFFFF2D6),
    val groundBounce: Color = Color(0xFF4F6B38),
    val quality: GraphicsQuality = GraphicsQuality.BALANCED
) {
    val isLowRam: Boolean = quality == GraphicsQuality.LOW_RAM
    val items = ArrayList<Scene3DItem>(if (isLowRam) 1100 else 2000)
    private val pathScratch = Path()
    private val defaultStroke = Stroke(width = 0.95f)
    private val clipBufX = FloatArray(8)
    private val clipBufY = FloatArray(8)
    private val clipBufZ = FloatArray(8)
    private val clipScrX = FloatArray(8)
    private val clipScrY = FloatArray(8)

    fun lodSegs(base: Int): Int = when (quality) {
        GraphicsQuality.LOW_RAM -> (base * 2 / 3).coerceAtLeast(5)
        GraphicsQuality.BALANCED -> (base * 4 / 5).coerceAtLeast(6)
        GraphicsQuality.HIGH -> base
    }

    fun lodRings(base: Int): Int = when (quality) {
        GraphicsQuality.LOW_RAM -> base.coerceAtMost(2)
        GraphicsQuality.BALANCED -> base.coerceAtMost(3)
        GraphicsQuality.HIGH -> base
    }

    fun lodLatBands(base: Int): Int = when (quality) {
        GraphicsQuality.LOW_RAM -> base.coerceAtMost(3)
        GraphicsQuality.BALANCED -> base.coerceAtMost(4)
        GraphicsQuality.HIGH -> base
    }

    private fun shadeColorScalar(
        base: Color,
        nx: Float,
        ny: Float,
        nz: Float,
        fx: Float,
        fy: Float,
        fz: Float,
        depth: Float,
        unlit: Boolean = false,
        specular: Float = 0f
    ): Color {
        var lit = if (unlit) {
            base
        } else {
            val sunDot = nx * sunDir.x + ny * sunDir.y + nz * sunDir.z
            val ndl = sunDot.coerceIn(0f, 1f)
            val halfLambert = (sunDot * 0.5f + 0.5f).coerceIn(0f, 1f)
            val backWrap = ((-sunDot).coerceIn(0f, 1f)) * 0.12f
            val skyHemi = (ny * 0.5f + 0.5f).coerceIn(0f, 1f)
            val earthBounce = (-ny).coerceIn(0f, 1f)

            val vx = camera.eyePos.x - fx
            val vy = camera.eyePos.y - fy
            val vz = camera.eyePos.z - fz
            val vLen = sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(1e-4f)
            val invV = 1f / vLen
            val vdx = vx * invV
            val vdy = vy * invV
            val vdz = vz * invV
            val ndv = abs(nx * vdx + ny * vdy + nz * vdz).coerceIn(0f, 1f)
            val fresnelBase = 1f - ndv
            val fresnel = fresnelBase * fresnelBase * (0.30f + 0.70f * ((ny + 0.35f).coerceIn(0f, 1f)))
            val rimStrength = fresnel * (if (isEvening) 0.22f else 0.17f)

            val specBoost = if (specular > 0.01f) {
                val hx = sunDir.x + vdx
                val hy = sunDir.y + vdy
                val hz = sunDir.z + vdz
                val hLen = sqrt(hx * hx + hy * hy + hz * hz).coerceAtLeast(1e-4f)
                val ndh = ((nx * hx + ny * hy + nz * hz) / hLen).coerceIn(0f, 1f)
                ndh.pow(if (isLowRam) 12f else 20f) * specular
            } else 0f

            val skyReflect = if (specular > 0.32f) fresnel * (specular * 0.42f).coerceAtMost(0.42f) else 0f
            val sunWeight = 0.36f + ndl * 0.54f + halfLambert * 0.12f + backWrap
            val sunBoost = rimStrength + specBoost
            val r = (base.red * (sunWeight * (0.85f + sunTint.red * 0.20f)) +
                ambientSky.red * (skyHemi * 0.16f + skyReflect) +
                groundBounce.red * earthBounce * 0.12f +
                sunTint.red * sunBoost).coerceIn(0f, 1f)
            val g = (base.green * (sunWeight * (0.85f + sunTint.green * 0.20f)) +
                ambientSky.green * (skyHemi * 0.16f + skyReflect) +
                groundBounce.green * earthBounce * 0.12f +
                sunTint.green * sunBoost).coerceIn(0f, 1f)
            val b = (base.blue * (sunWeight * (0.85f + sunTint.blue * 0.20f)) +
                ambientSky.blue * (skyHemi * 0.19f + skyReflect * 1.1f) +
                groundBounce.blue * earthBounce * 0.10f +
                sunTint.blue * sunBoost).coerceIn(0f, 1f)
            Color(r, g, b, base.alpha)
        }
        val distPastNear = (depth - 1100f).coerceAtLeast(0f)
        if (distPastNear > 1f) {
            val fogFactor = (1f - exp(-distPastNear / 2200f)).coerceIn(0f, 0.66f)
            if (fogFactor > 0.01f) {
                lit = lerp(lit, fogColor.copy(alpha = lit.alpha), fogFactor)
            }
        }
        return lit
    }

    private fun clipAndEmitPoly(
        n: Int,
        inCx: FloatArray,
        inCy: FloatArray,
        inCz: FloatArray,
        fillColor: Color,
        strokeColor: Color?,
        highlightColor: Color?,
        depthBias: Float
    ) {
        val near = camera.nearClip
        var outCount = 0
        for (i in 0 until n) {
            val ni = (i + 1) % n
            val cz0 = inCz[i]
            val cz1 = inCz[ni]
            val curIn = cz0 >= near
            val nextIn = cz1 >= near
            if (curIn) {
                clipBufX[outCount] = inCx[i]
                clipBufY[outCount] = inCy[i]
                clipBufZ[outCount] = cz0
                outCount++
            }
            if (curIn != nextIn) {
                val t = ((near - cz0) / (cz1 - cz0)).coerceIn(0f, 1f)
                clipBufX[outCount] = inCx[i] + (inCx[ni] - inCx[i]) * t
                clipBufY[outCount] = inCy[i] + (inCy[ni] - inCy[i]) * t
                clipBufZ[outCount] = near
                outCount++
            }
        }
        if (outCount < 3) return

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var sumDepth = 0f
        val focal = camera.focalLength
        val hw = camera.screenW * 0.5f
        val hh = if (camera.isFirstPerson) camera.screenH * 0.50f else camera.screenH * 0.54f
        for (i in 0 until outCount) {
            val z = clipBufZ[i].coerceAtLeast(near)
            val p = focal / z
            val sx = hw + clipBufX[i] * p
            val sy = hh - clipBufY[i] * p
            clipScrX[i] = sx
            clipScrY[i] = sy
            if (sx < minX) minX = sx
            if (sx > maxX) maxX = sx
            if (sy < minY) minY = sy
            if (sy > maxY) maxY = sy
            sumDepth += z
        }
        if (maxX < -80f || minX > camera.screenW + 80f || maxY < -80f || minY > camera.screenH + 80f) return
        val avgDepth = sumDepth / outCount + depthBias
        val extra = if (outCount > 4) {
            FloatArray(outCount * 2) { idx -> if (idx % 2 == 0) clipScrX[idx / 2] else clipScrY[idx / 2] }
        } else null
        items.add(
            Scene3DItem.Poly(
                depth = avgDepth,
                ptCount = outCount,
                x0 = clipScrX[0], y0 = clipScrY[0],
                x1 = clipScrX[1], y1 = clipScrY[1],
                x2 = clipScrX[2], y2 = clipScrY[2],
                x3 = if (outCount >= 4) clipScrX[3] else 0f,
                y3 = if (outCount >= 4) clipScrY[3] else 0f,
                extraXY = extra,
                fillColor = fillColor,
                strokeColor = if (isLowRam) null else strokeColor,
                highlightColor = highlightColor
            )
        )
    }

    private val tmpCx = FloatArray(4)
    private val tmpCy = FloatArray(4)
    private val tmpCz = FloatArray(4)

    fun addQuad(
        v0: Vec3,
        v1: Vec3,
        v2: Vec3,
        v3: Vec3,
        color: Color,
        strokeColor: Color? = null,
        doubleSided: Boolean = false,
        unlit: Boolean = false,
        depthBias: Float = 0f,
        specular: Float = 0f
    ) {
        val e1x = v1.x - v0.x; val e1y = v1.y - v0.y; val e1z = v1.z - v0.z
        val e2x = v2.x - v0.x; val e2y = v2.y - v0.y; val e2z = v2.z - v0.z
        var nx = e1y * e2z - e1z * e2y
        var ny = e1z * e2x - e1x * e2z
        var nz = e1x * e2y - e1y * e2x
        val nLen = sqrt(nx * nx + ny * ny + nz * nz)
        if (nLen > 1e-5f) {
            val invN = 1f / nLen
            nx *= invN; ny *= invN; nz *= invN
        } else {
            nx = 0f; ny = 1f; nz = 0f
        }

        if (!doubleSided) {
            val dotEye = nx * (camera.eyePos.x - v0.x) + ny * (camera.eyePos.y - v0.y) + nz * (camera.eyePos.z - v0.z)
            if (dotEye <= 0f) return
        }

        val tx = camera.target.x; val ty = camera.target.y; val tz = camera.target.z
        val dx0 = v0.x - tx; val dy0 = v0.y - ty; val dz0 = v0.z - tz
        val dx1 = v1.x - tx; val dy1 = v1.y - ty; val dz1 = v1.z - tz
        val dx2 = v2.x - tx; val dy2 = v2.y - ty; val dz2 = v2.z - tz
        val dx3 = v3.x - tx; val dy3 = v3.y - ty; val dz3 = v3.z - tz

        val cz0 = camera.camZFromLocal(dx0, dy0, dz0)
        val cz1 = camera.camZFromLocal(dx1, dy1, dz1)
        val cz2 = camera.camZFromLocal(dx2, dy2, dz2)
        val cz3 = camera.camZFromLocal(dx3, dy3, dz3)
        val near = camera.nearClip

        if (cz0 < near && cz1 < near && cz2 < near && cz3 < near) return

        val cx0 = camera.camX(dx0, dz0); val cy0 = camera.camYFromLocal(dx0, dy0, dz0)
        val cx1 = camera.camX(dx1, dz1); val cy1 = camera.camYFromLocal(dx1, dy1, dz1)
        val cx2 = camera.camX(dx2, dz2); val cy2 = camera.camYFromLocal(dx2, dy2, dz2)
        val cx3 = camera.camX(dx3, dz3); val cy3 = camera.camYFromLocal(dx3, dy3, dz3)

        if (cz0 >= near && cz1 >= near && cz2 >= near && cz3 >= near) {
            val sx0 = camera.screenX(cx0, cz0); val sy0 = camera.screenY(cy0, cz0)
            val sx1 = camera.screenX(cx1, cz1); val sy1 = camera.screenY(cy1, cz1)
            val sx2 = camera.screenX(cx2, cz2); val sy2 = camera.screenY(cy2, cz2)
            val sx3 = camera.screenX(cx3, cz3); val sy3 = camera.screenY(cy3, cz3)

            val minX = minOf(sx0, sx1, sx2, sx3)
            val maxX = maxOf(sx0, sx1, sx2, sx3)
            val minY = minOf(sy0, sy1, sy2, sy3)
            val maxY = maxOf(sy0, sy1, sy2, sy3)
            if (maxX < -120f || minX > camera.screenW + 120f || maxY < -120f || minY > camera.screenH + 120f) return

            val avgDepth = (cz0 + cz1 + cz2 + cz3) * 0.25f + depthBias
            val shaded = shadeColorScalar(
                color, nx, ny, nz,
                (v0.x + v1.x + v2.x + v3.x) * 0.25f,
                (v0.y + v1.y + v2.y + v3.y) * 0.25f,
                (v0.z + v1.z + v2.z + v3.z) * 0.25f,
                avgDepth, unlit, specular
            )
            val gradHi = if (quality == GraphicsQuality.HIGH && !unlit && specular >= 0.50f && avgDepth < 850f) {
                lerp(shaded, sunTint.copy(alpha = shaded.alpha), (specular * 0.24f).coerceAtMost(0.26f))
            } else null
            items.add(
                Scene3DItem.Poly(
                    depth = avgDepth,
                    ptCount = 4,
                    x0 = sx0, y0 = sy0,
                    x1 = sx1, y1 = sy1,
                    x2 = sx2, y2 = sy2,
                    x3 = sx3, y3 = sy3,
                    fillColor = shaded,
                    strokeColor = if (isLowRam) null else strokeColor,
                    highlightColor = gradHi
                )
            )
        } else {
            val avgDepth = (cz0.coerceAtLeast(near) + cz1.coerceAtLeast(near) + cz2.coerceAtLeast(near) + cz3.coerceAtLeast(near)) * 0.25f + depthBias
            val shaded = shadeColorScalar(
                color, nx, ny, nz,
                (v0.x + v1.x + v2.x + v3.x) * 0.25f,
                (v0.y + v1.y + v2.y + v3.y) * 0.25f,
                (v0.z + v1.z + v2.z + v3.z) * 0.25f,
                avgDepth, unlit, specular
            )
            tmpCx[0] = cx0; tmpCx[1] = cx1; tmpCx[2] = cx2; tmpCx[3] = cx3
            tmpCy[0] = cy0; tmpCy[1] = cy1; tmpCy[2] = cy2; tmpCy[3] = cy3
            tmpCz[0] = cz0; tmpCz[1] = cz1; tmpCz[2] = cz2; tmpCz[3] = cz3
            clipAndEmitPoly(4, tmpCx, tmpCy, tmpCz, shaded, strokeColor, null, depthBias)
        }
    }

    fun addTri(
        v0: Vec3,
        v1: Vec3,
        v2: Vec3,
        color: Color,
        strokeColor: Color? = null,
        doubleSided: Boolean = false,
        unlit: Boolean = false,
        depthBias: Float = 0f,
        specular: Float = 0f
    ) {
        val e1x = v1.x - v0.x; val e1y = v1.y - v0.y; val e1z = v1.z - v0.z
        val e2x = v2.x - v0.x; val e2y = v2.y - v0.y; val e2z = v2.z - v0.z
        var nx = e1y * e2z - e1z * e2y
        var ny = e1z * e2x - e1x * e2z
        var nz = e1x * e2y - e1y * e2x
        val nLen = sqrt(nx * nx + ny * ny + nz * nz)
        if (nLen > 1e-5f) {
            val invN = 1f / nLen
            nx *= invN; ny *= invN; nz *= invN
        } else {
            nx = 0f; ny = 1f; nz = 0f
        }

        if (!doubleSided) {
            val dotEye = nx * (camera.eyePos.x - v0.x) + ny * (camera.eyePos.y - v0.y) + nz * (camera.eyePos.z - v0.z)
            if (dotEye <= 0f) return
        }

        val tx = camera.target.x; val ty = camera.target.y; val tz = camera.target.z
        val dx0 = v0.x - tx; val dy0 = v0.y - ty; val dz0 = v0.z - tz
        val dx1 = v1.x - tx; val dy1 = v1.y - ty; val dz1 = v1.z - tz
        val dx2 = v2.x - tx; val dy2 = v2.y - ty; val dz2 = v2.z - tz

        val cz0 = camera.camZFromLocal(dx0, dy0, dz0)
        val cz1 = camera.camZFromLocal(dx1, dy1, dz1)
        val cz2 = camera.camZFromLocal(dx2, dy2, dz2)
        val near = camera.nearClip

        if (cz0 < near && cz1 < near && cz2 < near) return

        val cx0 = camera.camX(dx0, dz0); val cy0 = camera.camYFromLocal(dx0, dy0, dz0)
        val cx1 = camera.camX(dx1, dz1); val cy1 = camera.camYFromLocal(dx1, dy1, dz1)
        val cx2 = camera.camX(dx2, dz2); val cy2 = camera.camYFromLocal(dx2, dy2, dz2)

        if (cz0 >= near && cz1 >= near && cz2 >= near) {
            val sx0 = camera.screenX(cx0, cz0); val sy0 = camera.screenY(cy0, cz0)
            val sx1 = camera.screenX(cx1, cz1); val sy1 = camera.screenY(cy1, cz1)
            val sx2 = camera.screenX(cx2, cz2); val sy2 = camera.screenY(cy2, cz2)

            val minX = minOf(sx0, sx1, sx2)
            val maxX = maxOf(sx0, sx1, sx2)
            val minY = minOf(sy0, sy1, sy2)
            val maxY = maxOf(sy0, sy1, sy2)
            if (maxX < -120f || minX > camera.screenW + 120f || maxY < -120f || minY > camera.screenH + 120f) return

            val avgDepth = (cz0 + cz1 + cz2) / 3f + depthBias
            val shaded = shadeColorScalar(
                color, nx, ny, nz,
                (v0.x + v1.x + v2.x) / 3f,
                (v0.y + v1.y + v2.y) / 3f,
                (v0.z + v1.z + v2.z) / 3f,
                avgDepth, unlit, specular
            )
            val gradHi = if (quality == GraphicsQuality.HIGH && !unlit && specular >= 0.50f && avgDepth < 850f) {
                lerp(shaded, sunTint.copy(alpha = shaded.alpha), (specular * 0.22f).coerceAtMost(0.24f))
            } else null
            items.add(
                Scene3DItem.Poly(
                    depth = avgDepth,
                    ptCount = 3,
                    x0 = sx0, y0 = sy0,
                    x1 = sx1, y1 = sy1,
                    x2 = sx2, y2 = sy2,
                    fillColor = shaded,
                    strokeColor = if (isLowRam) null else strokeColor,
                    highlightColor = gradHi
                )
            )
        } else {
            val avgDepth = (cz0.coerceAtLeast(near) + cz1.coerceAtLeast(near) + cz2.coerceAtLeast(near)) / 3f + depthBias
            val shaded = shadeColorScalar(
                color, nx, ny, nz,
                (v0.x + v1.x + v2.x) / 3f,
                (v0.y + v1.y + v2.y) / 3f,
                (v0.z + v1.z + v2.z) / 3f,
                avgDepth, unlit, specular
            )
            tmpCx[0] = cx0; tmpCx[1] = cx1; tmpCx[2] = cx2
            tmpCy[0] = cy0; tmpCy[1] = cy1; tmpCy[2] = cy2
            tmpCz[0] = cz0; tmpCz[1] = cz1; tmpCz[2] = cz2
            clipAndEmitPoly(3, tmpCx, tmpCy, tmpCz, shaded, strokeColor, null, depthBias)
        }
    }

    /**
     * Adds a true 6-faced 3D box prism centered horizontally at (cx, cz), standing from baseY to baseY + sy.
     */
    fun addBox(
        cx: Float,
        baseY: Float,
        cz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        color: Color,
        topColor: Color = color,
        stroke: Color? = Color(0x3828180C),
        depthBias: Float = 0f,
        unlit: Boolean = false,
        specular: Float = 0f
    ) {
        val hx = sx * 0.5f
        val hz = sz * 0.5f
        val y0 = baseY
        val y1 = baseY + sy

        val bFL = Vec3(cx - hx, y0, cz + hz)
        val bFR = Vec3(cx + hx, y0, cz + hz)
        val bBR = Vec3(cx + hx, y0, cz - hz)
        val bBL = Vec3(cx - hx, y0, cz - hz)

        val tFL = Vec3(cx - hx, y1, cz + hz)
        val tFR = Vec3(cx + hx, y1, cz + hz)
        val tBR = Vec3(cx + hx, y1, cz - hz)
        val tBL = Vec3(cx - hx, y1, cz - hz)

        addQuad(bFL, bFR, tFR, tFL, color, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
        addQuad(bBR, bBL, tBL, tBR, color, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
        addQuad(bFR, bBR, tBR, tFR, color, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
        addQuad(bBL, bFL, tFL, tBL, color, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
        addQuad(tFL, tFR, tBR, tBL, topColor, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
    }

    /**
     * Adds a handcrafted true-3D pitched gable roof with gently swept curved eaves,
     * layered terracotta/wood shingle courses, fascia trim & capped ridge beam!
     */
    fun addGableRoofX(
        cx: Float,
        baseY: Float,
        cz: Float,
        sx: Float,
        peakH: Float,
        sz: Float,
        overhang: Float,
        roofColor: Color,
        gableColor: Color,
        stroke: Color? = Color(0x3633180C),
        specular: Float = 0.24f
    ) {
        val hx = sx * 0.5f + overhang
        val hz = sz * 0.5f + overhang
        val bands = if (isLowRam) 2 else 3
        val ridgeCol = lerp(roofColor, Color(0xFF3E1F12), 0.30f)

        var prevZ = hz
        var prevY = baseY
        for (b in 1..bands) {
            val t = b.toFloat() / bands
            // Gentle concave pagoda-cottage curve: steeper near ridge, flared softly at eaves!
            val nextZ = hz * (1f - t)
            val nextY = baseY + peakH * (t * 0.72f + t * t * 0.28f)
            val shadeT = (b - 1f) / bands.coerceAtLeast(1)
            val bandCol = lerp(lerp(roofColor, Color.Black, 0.08f), lerp(roofColor, Color.White, 0.14f), shadeT)
            val bandStroke = if (b == 1 || !isLowRam) stroke else null

            // Front slope (+Z)
            addQuad(
                Vec3(cx - hx, prevY, cz + prevZ),
                Vec3(cx + hx, prevY, cz + prevZ),
                Vec3(cx + hx, nextY, cz + nextZ),
                Vec3(cx - hx, nextY, cz + nextZ),
                bandCol, bandStroke, specular = specular + shadeT * 0.08f
            )
            // Back slope (-Z)
            addQuad(
                Vec3(cx + hx, prevY, cz - prevZ),
                Vec3(cx - hx, prevY, cz - prevZ),
                Vec3(cx - hx, nextY, cz - nextZ),
                Vec3(cx + hx, nextY, cz - nextZ),
                bandCol, bandStroke, specular = specular + shadeT * 0.08f
            )
            // Gable end triangles/quads filling flush beneath curved slopes
            addQuad(
                Vec3(cx - hx, prevY, cz - prevZ),
                Vec3(cx - hx, prevY, cz + prevZ),
                Vec3(cx - hx, nextY, cz + nextZ),
                Vec3(cx - hx, nextY, cz - nextZ),
                gableColor, null
            )
            addQuad(
                Vec3(cx + hx, prevY, cz + prevZ),
                Vec3(cx + hx, prevY, cz - prevZ),
                Vec3(cx + hx, nextY, cz - nextZ),
                Vec3(cx + hx, nextY, cz + nextZ),
                gableColor, null
            )
            prevZ = nextZ
            prevY = nextY
        }

        // Crisp wooden fascia eaves trim & top ridge beam cap
        addBox(cx, baseY - 3.5f, cz + hz, hx * 2f + 2f, 4.5f, 3.5f, ridgeCol, ridgeCol, stroke = null)
        addBox(cx, baseY - 3.5f, cz - hz, hx * 2f + 2f, 4.5f, 3.5f, ridgeCol, ridgeCol, stroke = null)
        addBox(cx, baseY + peakH - 2f, cz, hx * 2f + 4f, 6.5f, 7.5f, ridgeCol, lerp(ridgeCol, Color.White, 0.16f), stroke = null, specular = specular)
    }

    /**
     * Iconic curved Dutch Gambrel Barn Roof with knee break, white fascia trim & crisp ridge cap!
     */
    fun addGambrelRoofX(
        cx: Float,
        baseY: Float,
        cz: Float,
        sx: Float,
        peakH: Float,
        sz: Float,
        overhang: Float,
        roofColor: Color,
        gableColor: Color,
        trimColor: Color = Color(0xFFF7F2E8),
        specular: Float = 0.24f
    ) {
        val hx = sx * 0.5f + overhang
        val hz = sz * 0.5f + overhang
        // Profile points from eave (1.0, 0.0) -> lower knee (0.72, 0.56) -> upper knee (0.34, 0.88) -> peak (0.0, 1.0)
        val profile = listOf(
            hz to baseY,
            hz * 0.72f to baseY + peakH * 0.56f,
            hz * 0.34f to baseY + peakH * 0.88f,
            0f to baseY + peakH
        )
        for (i in 0 until profile.size - 1) {
            val (z0, y0) = profile[i]
            val (z1, y1) = profile[i + 1]
            val col = lerp(lerp(roofColor, Color.Black, 0.07f), lerp(roofColor, Color.White, 0.16f), i / 2f)
            // Front & back slopes
            addQuad(Vec3(cx - hx, y0, cz + z0), Vec3(cx + hx, y0, cz + z0), Vec3(cx + hx, y1, cz + z1), Vec3(cx - hx, y1, cz + z1), col, Color(0x302A140A), specular = specular)
            addQuad(Vec3(cx + hx, y0, cz - z0), Vec3(cx - hx, y0, cz - z0), Vec3(cx - hx, y1, cz - z1), Vec3(cx + hx, y1, cz - z1), col, Color(0x302A140A), specular = specular)
            // Left & right barn gable siding
            addQuad(Vec3(cx - hx, y0, cz - z0), Vec3(cx - hx, y0, cz + z0), Vec3(cx - hx, y1, cz + z1), Vec3(cx - hx, y1, cz - z1), gableColor, null)
            addQuad(Vec3(cx + hx, y0, cz + z0), Vec3(cx + hx, y0, cz - z0), Vec3(cx + hx, y1, cz - z1), Vec3(cx + hx, y1, cz + z1), gableColor, null)
        }
        // Crisp barn white fascia trim along eaves & ridge cap
        addBox(cx, baseY - 3.5f, cz + hz, hx * 2f + 3f, 5f, 4f, trimColor, trimColor, stroke = null)
        addBox(cx, baseY - 3.5f, cz - hz, hx * 2f + 3f, 5f, 4f, trimColor, trimColor, stroke = null)
        addBox(cx, baseY + peakH - 2f, cz, hx * 2f + 5f, 6.5f, 8.5f, trimColor, Color.White, stroke = null, specular = 0.35f)
    }

    /**
     * Pointed wooden directional signpost arrow plank (left or right).
     */
    fun addArrowSignX(
        cx: Float,
        y: Float,
        cz: Float,
        length: Float,
        height: Float,
        pointRight: Boolean,
        sideColor: Color,
        faceColor: Color
    ) {
        val dir = if (pointRight) 1f else -1f
        val bodyEnd = length * 0.72f
        val xBase = cx
        val xMid = cx + dir * bodyEnd
        val xTip = cx + dir * length
        val y0 = y
        val y1 = y + height
        val yMid = (y0 + y1) * 0.5f
        val fz = cz + 2.5f
        val bz = cz - 2.5f

        addQuad(
            Vec3(minOf(xBase, xMid), y0, fz), Vec3(maxOf(xBase, xMid), y0, fz),
            Vec3(maxOf(xBase, xMid), y1, fz), Vec3(minOf(xBase, xMid), y1, fz),
            faceColor, Color(0x40331A0A)
        )
        addQuad(
            Vec3(maxOf(xBase, xMid), y0, bz), Vec3(minOf(xBase, xMid), y0, bz),
            Vec3(minOf(xBase, xMid), y1, bz), Vec3(maxOf(xBase, xMid), y1, bz),
            sideColor, Color(0x40331A0A)
        )
        if (pointRight) {
            addTri(Vec3(xMid, y0, fz), Vec3(xTip, yMid, fz), Vec3(xMid, y1, fz), faceColor, Color(0x40331A0A))
            addTri(Vec3(xTip, yMid, bz), Vec3(xMid, y0, bz), Vec3(xMid, y1, bz), sideColor, Color(0x40331A0A))
        } else {
            addTri(Vec3(xTip, yMid, fz), Vec3(xMid, y0, fz), Vec3(xMid, y1, fz), faceColor, Color(0x40331A0A))
            addTri(Vec3(xMid, y0, bz), Vec3(xTip, yMid, bz), Vec3(xMid, y1, bz), sideColor, Color(0x40331A0A))
        }
    }

    /**
     * Adds a true 3D cylinder (or tapered frustum) with adaptive LOD segments!
     */
    fun addCylinder(
        cx: Float,
        baseY: Float,
        cz: Float,
        rBottom: Float,
        rTop: Float,
        height: Float,
        segments: Int,
        color: Color,
        topColor: Color? = color,
        stroke: Color? = Color(0x2A24160B),
        specular: Float = 0f
    ) {
        val segs = lodSegs(segments)
        val y0 = baseY
        val y1 = baseY + height
        val centerTop = if (topColor != null) Vec3(cx, y1, cz) else null
        var prevB = Vec3(cx + rBottom, y0, cz)
        var prevT = Vec3(cx + rTop, y1, cz)
        for (i in 1..segs) {
            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
            val ca = cos(a); val sa = sin(a)
            val nextB = Vec3(cx + ca * rBottom, y0, cz + sa * rBottom)
            val nextT = Vec3(cx + ca * rTop, y1, cz + sa * rTop)
            addQuad(nextB, prevB, prevT, nextT, color, stroke, specular = specular)
            if (centerTop != null && topColor != null) {
                addTri(centerTop, nextT, prevT, topColor, null, specular = specular)
            }
            prevB = nextB
            prevT = nextT
        }
    }

    /**
     * Adds a true 3D cone/pyramid with adaptive LOD segments!
     */
    fun addCone(
        cx: Float,
        baseY: Float,
        cz: Float,
        radius: Float,
        height: Float,
        segments: Int,
        color: Color,
        stroke: Color? = Color(0x2E1D140A),
        specular: Float = 0f
    ) {
        val segs = lodSegs(segments)
        val apex = Vec3(cx, baseY + height, cz)
        var prevP = Vec3(cx + radius, baseY, cz)
        for (i in 1..segs) {
            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
            val nextP = Vec3(cx + cos(a) * radius, baseY, cz + sin(a) * radius)
            addTri(nextP, prevP, apex, color, stroke, specular = specular)
            prevP = nextP
        }
    }

    /**
     * Smooth 8-sided chamfered/beveled 3D bed prism!
     */
    fun addBeveledBed3D(
        cx: Float,
        baseY: Float,
        cz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        bevel: Float,
        sideColor: Color,
        topColor: Color,
        stroke: Color? = Color(0x26241408),
        depthBias: Float = 0f
    ) {
        val hx = sx * 0.5f
        val hz = sz * 0.5f
        val b = bevel.coerceAtMost(minOf(hx, hz) * 0.45f)
        val topInset = (sy * 0.45f).coerceAtMost(4f)
        val y0 = baseY
        val y1 = baseY + sy

        val ringB = arrayOf(
            Vec3(cx - hx + b, y0, cz + hz),
            Vec3(cx + hx - b, y0, cz + hz),
            Vec3(cx + hx, y0, cz + hz - b),
            Vec3(cx + hx, y0, cz - hz + b),
            Vec3(cx + hx - b, y0, cz - hz),
            Vec3(cx - hx + b, y0, cz - hz),
            Vec3(cx - hx, y0, cz - hz + b),
            Vec3(cx - hx, y0, cz + hz - b)
        )
        val hxt = hx - topInset
        val hzt = hz - topInset
        val bt = (b - topInset * 0.5f).coerceAtLeast(2f)
        val ringT = arrayOf(
            Vec3(cx - hxt + bt, y1, cz + hzt),
            Vec3(cx + hxt - bt, y1, cz + hzt),
            Vec3(cx + hxt, y1, cz + hzt - bt),
            Vec3(cx + hxt, y1, cz - hzt + bt),
            Vec3(cx + hxt - bt, y1, cz - hzt),
            Vec3(cx - hxt + bt, y1, cz - hzt),
            Vec3(cx - hxt, y1, cz - hzt + bt),
            Vec3(cx - hxt, y1, cz + hzt - bt)
        )

        val topCenter = Vec3(cx, y1 + 1.2f, cz)
        for (i in 0 until 8) {
            val j = (i + 1) % 8
            addQuad(ringB[i], ringB[j], ringT[j], ringT[i], sideColor, stroke, depthBias = depthBias)
            addTri(ringT[i], ringT[j], topCenter, topColor, null, depthBias = depthBias)
        }
    }

    /**
     * Multi-ring rounded 3D ellipsoid/dome with adaptive LOD rings & segments!
     */
    fun addSmoothDome3D(
        cx: Float,
        baseY: Float,
        cz: Float,
        rx: Float,
        ry: Float,
        rz: Float,
        rings: Int,
        segments: Int,
        baseColor: Color,
        topColor: Color,
        stroke: Color? = null,
        depthBias: Float = 0f,
        specular: Float = 0f
    ) {
        val rCount = lodRings(rings)
        val sCount = lodSegs(segments)
        val ringList = Array(rCount + 1) { r ->
            val lat = (r.toFloat() / rCount) * (PI.toFloat() * 0.5f)
            val radScale = cos(lat)
            val y = baseY + sin(lat) * ry
            Array(sCount) { s ->
                val a = (s.toFloat() / sCount) * (2f * PI.toFloat())
                Vec3(cx + cos(a) * rx * radScale, y, cz + sin(a) * rz * radScale)
            }
        }
        for (r in 0 until rCount) {
            val t = (r + 0.5f) / rCount
            val col = lerp(baseColor, topColor, t)
            val cur = ringList[r]
            val next = ringList[r + 1]
            if (r == rCount - 1) {
                val apex = Vec3(cx, baseY + ry, cz)
                for (s in 0 until sCount) {
                    val sn = (s + 1) % sCount
                    addTri(cur[sn], cur[s], apex, topColor, stroke, depthBias = depthBias, specular = specular)
                }
            } else {
                for (s in 0 until sCount) {
                    val sn = (s + 1) % sCount
                    addQuad(cur[sn], cur[s], next[s], next[sn], col, stroke, depthBias = depthBias, specular = specular)
                }
            }
        }
    }

    /**
     * Smooth multi-segment horizontal 3D elliptical disc with adaptive LOD segments!
     */
    fun addDisk3D(
        cx: Float,
        y: Float,
        cz: Float,
        rx: Float,
        rz: Float,
        segments: Int,
        color: Color,
        stroke: Color? = null,
        unlit: Boolean = false,
        depthBias: Float = 0f,
        specular: Float = 0f
    ) {
        val segs = lodSegs(segments)
        val center = Vec3(cx, y, cz)
        var prevP = Vec3(cx + rx, y, cz)
        for (i in 1..segs) {
            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
            val nextP = Vec3(cx + cos(a) * rx, y, cz + sin(a) * rz)
            addTri(center, nextP, prevP, color, stroke, doubleSided = true, unlit = unlit, depthBias = depthBias, specular = specular)
            prevP = nextP
        }
    }

    /**
     * Smooth horizontal 3D ring with adaptive LOD segments!
     */
    fun addRing3D(
        cx: Float,
        y: Float,
        cz: Float,
        innerR: Float,
        outerR: Float,
        segments: Int,
        color: Color,
        unlit: Boolean = true,
        depthBias: Float = 0f,
        specular: Float = 0f
    ) {
        val segs = lodSegs(segments)
        var prevI = Vec3(cx + innerR, y, cz)
        var prevO = Vec3(cx + outerR, y, cz)
        for (i in 1..segs) {
            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
            val ca = cos(a); val sa = sin(a)
            val nextI = Vec3(cx + ca * innerR, y, cz + sa * innerR)
            val nextO = Vec3(cx + ca * outerR, y, cz + sa * outerR)
            addQuad(prevI, prevO, nextO, nextI, color, null, doubleSided = true, unlit = unlit, depthBias = depthBias, specular = specular)
            prevI = nextI
            prevO = nextO
        }
    }

    /**
     * Full 3D Ellipsoid / Sphere with adaptive LOD bands & segments!
     */
    fun addEllipsoid3D(
        cx: Float,
        cy: Float,
        cz: Float,
        rx: Float,
        ry: Float,
        rz: Float,
        latBands: Int = 5,
        segments: Int = 10,
        bottomColor: Color,
        topColor: Color = bottomColor,
        yawRad: Float = 0f,
        stroke: Color? = null,
        depthBias: Float = 0f,
        specular: Float = 0f
    ) {
        val bands = lodLatBands(latBands)
        val segs = lodSegs(segments)
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)

        val rings = Array(bands + 1) { r ->
            val lat = -PI.toFloat() * 0.5f + (r.toFloat() / bands) * PI.toFloat()
            val cl = cos(lat)
            val ly = sin(lat) * ry
            Array(segs) { s ->
                val lon = (s.toFloat() / segs) * (2f * PI.toFloat())
                val lx = cos(lon) * rx * cl
                val lz = sin(lon) * rz * cl
                Vec3(cx + lx * cosY + lz * sinY, cy + ly, cz - lx * sinY + lz * cosY)
            }
        }
        val southPole = Vec3(cx, cy - ry, cz)
        val northPole = Vec3(cx, cy + ry, cz)
        for (r in 0 until bands) {
            val t = (r + 0.5f) / bands
            val col = lerp(bottomColor, topColor, t)
            val cur = rings[r]
            val next = rings[r + 1]
            when (r) {
                0 -> for (s in 0 until segs) {
                    val sn = (s + 1) % segs
                    addTri(southPole, next[s], next[sn], bottomColor, stroke, depthBias = depthBias, specular = specular)
                }
                bands - 1 -> for (s in 0 until segs) {
                    val sn = (s + 1) % segs
                    addTri(cur[sn], cur[s], northPole, topColor, stroke, depthBias = depthBias, specular = specular)
                }
                else -> for (s in 0 until segs) {
                    val sn = (s + 1) % segs
                    addQuad(cur[sn], cur[s], next[s], next[sn], col, stroke, depthBias = depthBias, specular = specular)
                }
            }
        }
    }

    /**
     * Arbitrary yaw-oriented 3D box prism for character torsos, tools, shoes, hats & furniture!
     */
    fun addOrientedBox(
        cx: Float,
        centerY: Float,
        cz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        yawRad: Float,
        color: Color,
        topColor: Color = color,
        stroke: Color? = Color(0x2820120A),
        depthBias: Float = 0f,
        unlit: Boolean = false,
        specular: Float = 0f
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        fun p(lx: Float, ly: Float, lz: Float) = Vec3(
            cx + lx * cosY + lz * sinY,
            centerY + ly,
            cz - lx * sinY + lz * cosY
        )

        val bFL = p(-hx, -hy, hz); val bFR = p(hx, -hy, hz); val bBR = p(hx, -hy, -hz); val bBL = p(-hx, -hy, -hz)
        val tFL = p(-hx, hy, hz);  val tFR = p(hx, hy, hz);  val tBR = p(hx, hy, -hz);  val tBL = p(-hx, hy, -hz)

        addQuad(bFL, bFR, tFR, tFL, color, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
        addQuad(bBR, bBL, tBL, tBR, color, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
        addQuad(bFR, bBR, tBR, tFR, color, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
        addQuad(bBL, bFL, tFL, tBL, color, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
        addQuad(tFL, tFR, tBR, tBL, topColor, stroke, unlit = unlit, depthBias = depthBias, specular = specular)
        addQuad(bBL, bBR, bFR, bFL, lerp(color, Color.Black, 0.2f), stroke, unlit = unlit, depthBias = depthBias, specular = specular)
    }

    /**
     * Arbitrary 3D tapered cylinder limb connecting two world joint positions p0 -> p1!
     */
    fun addOrientedLimb(
        p0: Vec3,
        p1: Vec3,
        r0: Float,
        r1: Float,
        segments: Int = 8,
        color: Color,
        capColor: Color = color,
        stroke: Color? = null,
        depthBias: Float = 0f
    ) {
        val segs = lodSegs(segments)
        val axis = p1 - p0
        if (axis.length() < 1e-4f) return
        val dir = axis.normalized()
        val ref = if (abs(dir.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
        val u = dir.cross(ref).normalized()
        val v = dir.cross(u).normalized()

        val ring0 = Array(segs) { i ->
            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
            val offset = u * cos(a) + v * sin(a)
            p0 + offset * r0
        }
        val ring1 = Array(segs) { i ->
            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
            val offset = u * cos(a) + v * sin(a)
            p1 + offset * r1
        }
        val bottomCap = lerp(capColor, Color.Black, 0.15f)
        for (i in 0 until segs) {
            val j = (i + 1) % segs
            addQuad(ring0[j], ring0[i], ring1[i], ring1[j], color, stroke, depthBias = depthBias)
            addTri(p1, ring1[j], ring1[i], capColor, null, depthBias = depthBias)
            addTri(p0, ring0[i], ring0[j], bottomCap, null, depthBias = depthBias)
        }
    }

    fun addCustom(depth: Float, drawBlock: DrawScope.() -> Unit) {
        items.add(Scene3DItem.CustomDraw(depth, drawBlock))
    }

    /**
     * Sorts all collected 3D polygons & 3D sprites back-to-front (Painter's Algorithm) and draws onto Canvas!
     */
    fun flushTo(scope: DrawScope) {
        items.sortByDescending { it.depth }
        for (idx in 0 until items.size) {
            when (val item = items[idx]) {
                is Scene3DItem.Poly -> {
                    val count = item.ptCount
                    if (count < 3) continue
                    pathScratch.reset()
                    val extra = item.extraXY
                    if (extra != null) {
                        pathScratch.moveTo(extra[0], extra[1])
                        for (i in 1 until count) {
                            pathScratch.lineTo(extra[i * 2], extra[i * 2 + 1])
                        }
                    } else {
                        pathScratch.moveTo(item.x0, item.y0)
                        pathScratch.lineTo(item.x1, item.y1)
                        pathScratch.lineTo(item.x2, item.y2)
                        if (count == 4) pathScratch.lineTo(item.x3, item.y3)
                    }
                    pathScratch.close()
                    val hi = item.highlightColor
                    if (hi != null) {
                        val endX = if (count >= 4) item.x2 else item.x1
                        val endY = if (count >= 4) item.y2 else item.y1
                        if (abs(item.x0 - endX) + abs(item.y0 - endY) > 3f) {
                            scope.drawPath(
                                pathScratch,
                                brush = Brush.linearGradient(
                                    colors = listOf(hi, item.fillColor),
                                    start = Offset(item.x0, item.y0),
                                    end = Offset(endX, endY)
                                )
                            )
                        } else {
                            scope.drawPath(pathScratch, item.fillColor)
                        }
                    } else {
                        scope.drawPath(pathScratch, item.fillColor)
                    }
                    if (item.strokeColor != null) {
                        val st = if (item.strokeWidth == 0.95f) defaultStroke else Stroke(width = item.strokeWidth)
                        scope.drawPath(pathScratch, item.strokeColor, style = st)
                    }
                }
                is Scene3DItem.CustomDraw -> item.drawBlock.invoke(scope)
            }
        }
    }
}
