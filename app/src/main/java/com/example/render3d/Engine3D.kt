package com.example.render3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
    val screenH: Float
) {
    private val cosYaw = cos(yawRad)
    private val sinYaw = sin(yawRad)
    private val cosPitch = cos(pitchRad)
    private val sinPitch = sin(pitchRad)

    // Focal length tuned for rich Harvest Moon 3D diorama perspective (not fish-eye, unmistakably 3D!)
    val focalLength: Float = screenH * 1.18f
    private val centerX: Float = screenW * 0.5f
    private val centerY: Float = screenH * 0.54f

    // World-space camera eye position (useful for backface culling & specular reflections)
    val eyePos: Vec3 = Vec3(
        x = target.x + sinYaw * cosPitch * distance,
        y = target.y + sinPitch * distance,
        z = target.z + cosYaw * cosPitch * distance
    )

    // Camera forward horizontal vector on XZ plane (used to align joystick movement with camera yaw!)
    fun forwardXZ(): Pair<Float, Float> = Pair(-sinYaw, -cosYaw)
    fun rightXZ(): Pair<Float, Float> = Pair(cosYaw, -sinYaw)

    /**
     * Projects a 3D world point (wx, wy, wz) into 2D screen space with perspective divide.
     * Returns null if point is behind the near clip plane.
     */
    fun project(wx: Float, wy: Float, wz: Float): ProjectedPoint? {
        val dx = wx - target.x
        val dy = wy - target.y
        val dz = wz - target.z

        // Rotate around Y axis by -yaw
        val rx = dx * cosYaw - dz * sinYaw
        val rz = dx * sinYaw + dz * cosYaw

        // Rotate around X axis by pitch (looking downward at target)
        val camY = dy * cosPitch - rz * sinPitch
        val camZ = distance - (dy * sinPitch + rz * cosPitch)

        if (camZ < 45f) return null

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
     * Screen Y coordinate of the 3D horizon line at infinity (varies cleanly with pitch tilt!).
     */
    fun horizonScreenY(): Float {
        // Horizontal ray in view space has camY = -sinPitch, camZ = cosPitch
        return centerY + (sinPitch / cosPitch.coerceAtLeast(0.15f)) * focalLength * 0.34f - screenH * 0.38f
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

        // 4. Contained Sunken 3D River Canyon with Sculpted Natural Bank Levees (+4.5f berm)
        if (wz >= WorldConfig.VALLEY_TOP_Y - 12f) {
            val riverHw = WorldConfig.riverHalfWidth(wz, weather, floodLevel)
            val canyonRim = riverHw + 46f
            if (distFromRiver < canyonRim) {
                val t = ((distFromRiver - riverHw) / 46f).coerceIn(0f, 1f)
                val smooth = t * t * (3f - 2f * t)
                return -28f + smooth * 32.5f // Rises from -28 riverbed up to +4.5 natural levee rim!
            } else if (distFromRiver < canyonRim + 90f) {
                val bt = 1f - ((distFromRiver - canyonRim) / 90f).coerceIn(0f, 1f)
                baseH += bt * bt * 4.5f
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
        val pts: List<Offset>,
        val fillColor: Color,
        val strokeColor: Color? = null,
        val strokeWidth: Float = 1.1f
    ) : Scene3DItem(depth)

    class CustomDraw(
        depth: Float,
        val drawBlock: DrawScope.() -> Unit
    ) : Scene3DItem(depth)
}

/**
 * Collects 3D meshes with automatic backface culling, Lambertian + hemispheric 3D lighting,
 * and distance atmospheric blending, then flushes back-to-front!
 */
class Scene3DCollector(
    val camera: Camera3D,
    val sunDir: Vec3,
    val ambientSky: Color,
    val fogColor: Color,
    val isEvening: Boolean
) {
    val items = ArrayList<Scene3DItem>(2400)
    private val pathScratch = Path()

    private fun shadeColor(base: Color, normal: Vec3, depth: Float, unlit: Boolean = false): Color {
        var lit = if (unlit) {
            base
        } else {
            val ndl = normal.dot(sunDir).coerceIn(-0.4f, 1f)
            // Warm directional sunlight + cool hemispheric sky fill for lush storybook 3D look!
            val diffuse = 0.56f + ndl * 0.44f
            val hemi = (normal.y * 0.5f + 0.5f).coerceIn(0f, 1f)
            val r = (base.red * diffuse + ambientSky.red * hemi * 0.14f).coerceIn(0f, 1f)
            val g = (base.green * diffuse + ambientSky.green * hemi * 0.14f).coerceIn(0f, 1f)
            val b = (base.blue * diffuse + ambientSky.blue * hemi * 0.16f).coerceIn(0f, 1f)
            Color(r, g, b, base.alpha)
        }
        // Subtle 3D atmospheric aerial perspective haze on distant hills & landmarks!
        val fogFactor = ((depth - 1450f) / 2600f).coerceIn(0f, 0.52f)
        if (fogFactor > 0.01f) {
            lit = lerp(lit, fogColor.copy(alpha = lit.alpha), fogFactor)
        }
        return lit
    }

    fun addQuad(
        v0: Vec3,
        v1: Vec3,
        v2: Vec3,
        v3: Vec3,
        color: Color,
        strokeColor: Color? = null,
        doubleSided: Boolean = false,
        unlit: Boolean = false,
        depthBias: Float = 0f
    ) {
        val e1 = v1 - v0
        val e2 = v2 - v0
        val normal = e1.cross(e2).normalized()

        if (!doubleSided) {
            val toEye = camera.eyePos - v0
            if (normal.dot(toEye) <= 0f) return
        }

        val p0 = camera.project(v0) ?: return
        val p1 = camera.project(v1) ?: return
        val p2 = camera.project(v2) ?: return
        val p3 = camera.project(v3) ?: return

        // Quick offscreen viewport reject
        val minX = minOf(p0.sx, p1.sx, p2.sx, p3.sx)
        val maxX = maxOf(p0.sx, p1.sx, p2.sx, p3.sx)
        val minY = minOf(p0.sy, p1.sy, p2.sy, p3.sy)
        val maxY = maxOf(p0.sy, p1.sy, p2.sy, p3.sy)
        if (maxX < -60f || minX > camera.screenW + 60f || maxY < -60f || minY > camera.screenH + 60f) return

        val avgDepth = (p0.depth + p1.depth + p2.depth + p3.depth) * 0.25f + depthBias
        val shaded = shadeColor(color, normal, avgDepth, unlit)
        items.add(
            Scene3DItem.Poly(
                depth = avgDepth,
                pts = listOf(
                    Offset(p0.sx, p0.sy),
                    Offset(p1.sx, p1.sy),
                    Offset(p2.sx, p2.sy),
                    Offset(p3.sx, p3.sy)
                ),
                fillColor = shaded,
                strokeColor = strokeColor
            )
        )
    }

    fun addTri(
        v0: Vec3,
        v1: Vec3,
        v2: Vec3,
        color: Color,
        strokeColor: Color? = null,
        doubleSided: Boolean = false,
        unlit: Boolean = false,
        depthBias: Float = 0f
    ) {
        val normal = (v1 - v0).cross(v2 - v0).normalized()
        if (!doubleSided) {
            val toEye = camera.eyePos - v0
            if (normal.dot(toEye) <= 0f) return
        }
        val p0 = camera.project(v0) ?: return
        val p1 = camera.project(v1) ?: return
        val p2 = camera.project(v2) ?: return

        val minX = minOf(p0.sx, p1.sx, p2.sx)
        val maxX = maxOf(p0.sx, p1.sx, p2.sx)
        val minY = minOf(p0.sy, p1.sy, p2.sy)
        val maxY = maxOf(p0.sy, p1.sy, p2.sy)
        if (maxX < -60f || minX > camera.screenW + 60f || maxY < -60f || minY > camera.screenH + 60f) return

        val avgDepth = (p0.depth + p1.depth + p2.depth) / 3f + depthBias
        val shaded = shadeColor(color, normal, avgDepth, unlit)
        items.add(
            Scene3DItem.Poly(
                depth = avgDepth,
                pts = listOf(Offset(p0.sx, p0.sy), Offset(p1.sx, p1.sy), Offset(p2.sx, p2.sy)),
                fillColor = shaded,
                strokeColor = strokeColor
            )
        )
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
        unlit: Boolean = false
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

        // Winding order CCW outward for accurate backface culling & outward normals:
        // Front (+Z)
        addQuad(bFL, bFR, tFR, tFL, color, stroke, unlit = unlit, depthBias = depthBias)
        // Back (-Z)
        addQuad(bBR, bBL, tBL, tBR, color, stroke, unlit = unlit, depthBias = depthBias)
        // Right (+X)
        addQuad(bFR, bBR, tBR, tFR, color, stroke, unlit = unlit, depthBias = depthBias)
        // Left (-X)
        addQuad(bBL, bFL, tFL, tBL, color, stroke, unlit = unlit, depthBias = depthBias)
        // Top (+Y)
        addQuad(tFL, tFR, tBR, tBL, topColor, stroke, unlit = unlit, depthBias = depthBias)
    }

    /**
     * Adds a true 3D pitched gable roof (ridge running along X axis) with overhang!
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
        stroke: Color? = Color(0x4433180C)
    ) {
        val hx = sx * 0.5f + overhang
        val hz = sz * 0.5f + overhang
        val y0 = baseY
        val yPeak = baseY + peakH

        val fl = Vec3(cx - hx, y0, cz + hz)
        val fr = Vec3(cx + hx, y0, cz + hz)
        val br = Vec3(cx + hx, y0, cz - hz)
        val bl = Vec3(cx - hx, y0, cz - hz)
        val ridgeL = Vec3(cx - hx, yPeak, cz)
        val ridgeR = Vec3(cx + hx, yPeak, cz)

        // Front roof slope (+Z)
        addQuad(fl, fr, ridgeR, ridgeL, roofColor, stroke)
        // Back roof slope (-Z)
        addQuad(br, bl, ridgeL, ridgeR, roofColor, stroke)
        // Left gable triangle (-X)
        addTri(bl, fl, ridgeL, gableColor, stroke)
        // Right gable triangle (+X)
        addTri(fr, br, ridgeR, gableColor, stroke)
    }

    /**
     * Adds a true 3D cylinder (or tapered frustum) for silos, windmills, wells, trunks & fountains!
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
        stroke: Color? = Color(0x2A24160B)
    ) {
        val y0 = baseY
        val y1 = baseY + height
        val topPts = if (topColor != null) mutableListOf<Vec3>() else null
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val b0 = Vec3(cx + cos(a0) * rBottom, y0, cz + sin(a0) * rBottom)
            val b1 = Vec3(cx + cos(a1) * rBottom, y0, cz + sin(a1) * rBottom)
            val t1 = Vec3(cx + cos(a1) * rTop, y1, cz + sin(a1) * rTop)
            val t0 = Vec3(cx + cos(a0) * rTop, y1, cz + sin(a0) * rTop)
            // Note: in right-handed XZ with +Z south, increasing angle from +X toward +Z goes clockwise from top,
            // so outward normal is (b1, b0, t0, t1).
            addQuad(b1, b0, t0, t1, color, stroke)
            topPts?.add(t0)
        }
        if (topColor != null && topPts != null && topPts.size >= 3) {
            val centerTop = Vec3(cx, y1, cz)
            for (i in 0 until segments) {
                val p0 = topPts[i]
                val p1 = topPts[(i + 1) % segments]
                addTri(centerTop, p1, p0, topColor, null)
            }
        }
    }

    /**
     * Adds a true 3D cone/pyramid for pine trees, windmill roofs, pagoda gazebos & silo domes!
     */
    fun addCone(
        cx: Float,
        baseY: Float,
        cz: Float,
        radius: Float,
        height: Float,
        segments: Int,
        color: Color,
        stroke: Color? = Color(0x2E1D140A)
    ) {
        val apex = Vec3(cx, baseY + height, cz)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val p0 = Vec3(cx + cos(a0) * radius, baseY, cz + sin(a0) * radius)
            val p1 = Vec3(cx + cos(a1) * radius, baseY, cz + sin(a1) * radius)
            addTri(p1, p0, apex, color, stroke)
        }
    }

    /**
     * Smooth 8-sided chamfered/beveled 3D bed prism (eliminates sharp 90° box corners on farm beds!).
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

        val ringB = listOf(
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
        val ringT = listOf(
            Vec3(cx - hxt + bt, y1, cz + hzt),
            Vec3(cx + hxt - bt, y1, cz + hzt),
            Vec3(cx + hxt, y1, cz + hzt - bt),
            Vec3(cx + hxt, y1, cz - hzt + bt),
            Vec3(cx + hxt - bt, y1, cz - hzt),
            Vec3(cx - hxt + bt, y1, cz - hzt),
            Vec3(cx - hxt, y1, cz - hzt + bt),
            Vec3(cx - hxt, y1, cz + hzt - bt)
        )

        for (i in 0 until 8) {
            val j = (i + 1) % 8
            addQuad(ringB[i], ringB[j], ringT[j], ringT[i], sideColor, stroke, depthBias = depthBias)
        }
        val topCenter = Vec3(cx, y1 + 1.2f, cz)
        for (i in 0 until 8) {
            val j = (i + 1) % 8
            addTri(ringT[i], ringT[j], topCenter, topColor, null, depthBias = depthBias)
        }
    }

    /**
     * Multi-ring rounded 3D ellipsoid/dome for lush organic tree canopies, rocks, bushes & hilltops!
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
        depthBias: Float = 0f
    ) {
        val ringList = ArrayList<List<Vec3>>(rings)
        for (r in 0..rings) {
            val lat = (r.toFloat() / rings) * (PI.toFloat() * 0.5f)
            val radScale = cos(lat)
            val y = baseY + sin(lat) * ry
            val pts = ArrayList<Vec3>(segments)
            for (s in 0 until segments) {
                val a = (s.toFloat() / segments) * (2f * PI.toFloat())
                pts.add(Vec3(cx + cos(a) * rx * radScale, y, cz + sin(a) * rz * radScale))
            }
            ringList.add(pts)
        }
        for (r in 0 until rings) {
            val t = (r + 0.5f) / rings
            val col = lerp(baseColor, topColor, t)
            val cur = ringList[r]
            val next = ringList[r + 1]
            if (r == rings - 1) {
                val apex = Vec3(cx, baseY + ry, cz)
                for (s in 0 until segments) {
                    val sn = (s + 1) % segments
                    addTri(cur[sn], cur[s], apex, topColor, stroke, depthBias = depthBias)
                }
            } else {
                for (s in 0 until segments) {
                    val sn = (s + 1) % segments
                    addQuad(cur[sn], cur[s], next[s], next[sn], col, stroke, depthBias = depthBias)
                }
            }
        }
    }

    /**
     * Smooth multi-segment horizontal 3D elliptical disc (water lakes, pond, plaza, soft ground shadows).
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
        depthBias: Float = 0f
    ) {
        val center = Vec3(cx, y, cz)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val p0 = Vec3(cx + cos(a0) * rx, y, cz + sin(a0) * rz)
            val p1 = Vec3(cx + cos(a1) * rx, y, cz + sin(a1) * rz)
            addTri(center, p1, p0, color, stroke, doubleSided = true, unlit = unlit, depthBias = depthBias)
        }
    }

    /**
     * Smooth horizontal 3D ring (target highlight ring, plaza border curb, circular flowerbed rim).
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
        depthBias: Float = 0f
    ) {
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val i0 = Vec3(cx + cos(a0) * innerR, y, cz + sin(a0) * innerR)
            val i1 = Vec3(cx + cos(a1) * innerR, y, cz + sin(a1) * innerR)
            val o1 = Vec3(cx + cos(a1) * outerR, y, cz + sin(a1) * outerR)
            val o0 = Vec3(cx + cos(a0) * outerR, y, cz + sin(a0) * outerR)
            addQuad(i0, o0, o1, i1, color, null, doubleSided = true, unlit = unlit, depthBias = depthBias)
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
        for (item in items) {
            when (item) {
                is Scene3DItem.Poly -> {
                    val pts = item.pts
                    if (pts.size < 3) continue
                    pathScratch.reset()
                    pathScratch.moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) {
                        pathScratch.lineTo(pts[i].x, pts[i].y)
                    }
                    pathScratch.close()
                    scope.drawPath(pathScratch, item.fillColor)
                    if (item.strokeColor != null) {
                        scope.drawPath(pathScratch, item.strokeColor, style = Stroke(width = item.strokeWidth))
                    }
                }
                is Scene3DItem.CustomDraw -> item.drawBlock.invoke(scope)
            }
        }
    }
}
