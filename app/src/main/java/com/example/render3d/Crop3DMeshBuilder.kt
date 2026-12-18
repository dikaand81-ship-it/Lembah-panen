package com.example.render3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.FarmPlotState
import com.example.data.GameCatalog
import kotlin.math.*

/**
 * True-3D Botanical Crop & Weed Mesh Builder!
 * Replaces flat 2D plot billboards with volumetric 3D stems, swaying foliage crowns,
 * spiral cabbages, staked red tomatoes, tasseled corn stalks, orange carrots, pumpkins & sparkles!
 */
object Crop3DMeshBuilder {

    fun addCropOrWeed3D(
        scene: Scene3DCollector,
        plot: FarmPlotState,
        cx: Float,
        soilTopY: Float,
        cz: Float,
        time: Float
    ) {
        val hash = plot.col * 31 + plot.row * 17
        val sc = plot.bounceScale.coerceIn(0.75f, 1.25f)
        val swayX = (plot.swayAngle * 14f).coerceIn(-9f, 9f)
        val swayZ = (sin(time * 2.4f + hash) * 1.4f)

        if (plot.hasWeed) {
            addWeedTuft3D(scene, cx, soilTopY, cz, swayX, sc, hash)
            return
        }

        if (plot.cropId.isBlank()) return
        val crop = GameCatalog.cropById[plot.cropId] ?: return
        val wilt = (1f - plot.health).coerceIn(0f, 1f)
        val leafBase = lerp(crop.leafColor, Color(0xFF8B8444), wilt * 0.7f)
        val leafLight = lerp(leafBase, Color(0xFFBEEB7A), 0.28f)
        val fruitCol = lerp(crop.accentColor, Color(0xFF7D6B4B), wilt * 0.45f)

        when (plot.stage) {
            0 -> {
                // Planted seed mound + 3 tiny soil seeds
                scene.addSmoothDome3D(cx, soilTopY - 0.5f, cz, 8f * sc, 4f * sc, 8f * sc, 2, 7, Color(0xFF784E28), Color(0xFF9C693B))
                for (i in -1..1) {
                    scene.addEllipsoid3D(cx + i * 5f, soilTopY + 1.8f, cz + (i % 2) * 3f, 2.2f * sc, 1.6f * sc, 2.8f * sc, 2, 5, Color(0xFFEBD18D))
                }
            }
            1 -> {
                // Fresh twin cotyledon sprout leaves on delicate swaying stem
                val top = Vec3(cx + swayX * 0.35f, soilTopY + 12f * sc, cz + swayZ * 0.2f)
                scene.addOrientedLimb(Vec3(cx, soilTopY, cz), top, 2.0f * sc, 1.5f * sc, 5, leafBase)
                scene.addEllipsoid3D(top.x - 5.2f * sc, top.y, top.z, 5.4f * sc, 2.2f * sc, 3.6f * sc, 2, 6, leafBase, leafLight, yawRad = 0.3f)
                scene.addEllipsoid3D(top.x + 5.2f * sc, top.y, top.z, 5.4f * sc, 2.2f * sc, 3.6f * sc, 2, 6, leafBase, leafLight, yawRad = -0.3f)
            }
            2 -> {
                // Young leafy rosette
                val top = Vec3(cx + swayX * 0.5f, soilTopY + 15f * sc, cz + swayZ * 0.3f)
                scene.addOrientedLimb(Vec3(cx, soilTopY, cz), top, 2.6f * sc, 1.8f * sc, 5, leafBase)
                for (k in 0..3) {
                    val a = k * (PI.toFloat() * 0.5f) + 0.4f
                    val lx = top.x + cos(a) * 8f * sc
                    val lz = top.z + sin(a) * 8f * sc
                    scene.addEllipsoid3D(lx, top.y + 1.5f * sc, lz, 6.2f * sc, 3.2f * sc, 4.4f * sc, 2, 6, leafBase, leafLight, yawRad = -a)
                }
            }
            else -> {
                val mature = plot.stage >= 4
                when (plot.cropId) {
                    "turnip" -> {
                        // Plump ivory-violet root bulb peeking above soil + lush leafy crown
                        scene.addEllipsoid3D(cx, soilTopY + 6.5f * sc, cz, 11.5f * sc, 9.5f * sc, 11.5f * sc, 3, 8, Color(0xFFF6F2E9), Color(0xFFBA68C8))
                        addLeafyPlume3D(scene, cx + swayX * 0.6f, soilTopY + 15f * sc, cz + swayZ, 4, 10f * sc, leafBase, leafLight)
                    }
                    "carrot" -> {
                        // Tapered orange carrot crown emerging from earth + feathery plumes
                        scene.addCylinder(cx, soilTopY + 0.5f, cz, 8.2f * sc, 5.2f * sc, 7.5f * sc, 8, Color(0xFFEB6B1E), Color(0xFFF7943B))
                        addLeafyPlume3D(scene, cx + swayX * 0.7f, soilTopY + 8f * sc, cz + swayZ, 5, 13f * sc, leafBase, leafLight)
                    }
                    "potato" -> {
                        // Bushy flowering potato canopy + golden russet tubers on soil
                        scene.addSmoothDome3D(cx + swayX * 0.4f, soilTopY + 2f, cz, 16f * sc, 15f * sc, 15f * sc, 3, 8, leafBase, leafLight)
                        if (mature) {
                            scene.addEllipsoid3D(cx - 10f, soilTopY + 3.5f, cz + 8f, 5.5f * sc, 4.2f * sc, 4.5f * sc, 2, 6, fruitCol)
                            scene.addEllipsoid3D(cx + 11f, soilTopY + 3.2f, cz + 6f, 5.0f * sc, 3.8f * sc, 4.5f * sc, 2, 6, fruitCol)
                        } else {
                            scene.addEllipsoid3D(cx + swayX * 0.4f, soilTopY + 17.5f * sc, cz, 3.2f * sc, 2.2f * sc, 3.2f * sc, 2, 5, Color.White)
                        }
                    }
                    "cabbage" -> {
                        // Layered spiral emerald cabbage head wrapped in outer cup leaves
                        val headR = if (mature) 14.2f * sc else 10.5f * sc
                        scene.addSmoothDome3D(cx + swayX * 0.2f, soilTopY + 1f, cz, headR + 4f, 9f * sc, headR + 4f, 2, 8, leafBase, leafBase)
                        scene.addEllipsoid3D(cx + swayX * 0.25f, soilTopY + 9.5f * sc, cz, headR, headR * 0.85f, headR, 3, 9, leafBase, fruitCol)
                    }
                    "tomato" -> {
                        // Bamboo trellis stake + climbing vine + hanging glossy red tomatoes
                        val top = Vec3(cx + swayX, soilTopY + 40f * sc, cz + swayZ)
                        scene.addOrientedLimb(Vec3(cx - 4f, soilTopY, cz - 2f), Vec3(cx - 4f + swayX * 0.4f, soilTopY + 42f * sc, cz - 2f), 2.0f, 1.5f, 5, Color(0xFFA67B42))
                        scene.addOrientedLimb(Vec3(cx, soilTopY, cz), top, 2.8f, 1.8f, 6, leafBase)
                        scene.addSmoothDome3D(top.x, top.y - 16f * sc, top.z, 13f * sc, 15f * sc, 13f * sc, 3, 8, leafBase, leafLight)
                        if (mature) {
                            scene.addEllipsoid3D(top.x - 8f, top.y - 12f * sc, top.z + 8f, 5.4f * sc, 5.2f * sc, 5.4f * sc, 2, 6, fruitCol, Color(0xFFFF7A6B))
                            scene.addEllipsoid3D(top.x + 8f, top.y - 15f * sc, top.z + 6f, 5.0f * sc, 4.8f * sc, 5.0f * sc, 2, 6, fruitCol, Color(0xFFFF7A6B))
                            scene.addEllipsoid3D(top.x, top.y - 8f * sc, top.z - 8f, 4.8f * sc, 4.6f * sc, 4.8f * sc, 2, 6, fruitCol, Color(0xFFFF7A6B))
                        } else {
                            scene.addEllipsoid3D(top.x + 6f, top.y - 12f * sc, top.z + 6f, 3.6f * sc, 3.6f * sc, 3.6f * sc, 2, 5, Color(0xFFA2D65E))
                        }
                    }
                    "corn" -> {
                        // Tall golden-tasseled 3D maize stalk with long arching leaves & golden cobs
                        val stalkTop = Vec3(cx + swayX * 1.15f, soilTopY + 50f * sc, cz + swayZ)
                        scene.addOrientedLimb(Vec3(cx, soilTopY, cz), stalkTop, 3.4f * sc, 2.2f * sc, 6, leafBase)
                        scene.addOrientedLimb(Vec3(cx + swayX * 0.4f, soilTopY + 18f * sc, cz), Vec3(cx - 15f + swayX * 0.8f, soilTopY + 25f * sc, cz + 6f), 3.0f, 1.0f, 5, leafLight)
                        scene.addOrientedLimb(Vec3(cx + swayX * 0.6f, soilTopY + 26f * sc, cz), Vec3(cx + 16f + swayX * 0.9f, soilTopY + 32f * sc, cz - 5f), 3.0f, 1.0f, 5, leafLight)
                        // Tassel crown
                        scene.addCone(stalkTop.x, stalkTop.y - 2f, stalkTop.z, 4.5f * sc, 10f * sc, 6, Color(0xFFEBD06B))
                        if (mature) {
                            scene.addEllipsoid3D(cx - 6f + swayX * 0.6f, soilTopY + 28f * sc, cz + 5f, 4.2f * sc, 8.2f * sc, 4.2f * sc, 3, 6, fruitCol, Color(0xFFFFE77A), yawRad = 0.25f)
                            scene.addEllipsoid3D(cx + 6f + swayX * 0.7f, soilTopY + 34f * sc, cz + 4f, 4.0f * sc, 7.8f * sc, 4.0f * sc, 3, 6, fruitCol, Color(0xFFFFE77A), yawRad = -0.25f)
                        }
                    }
                    "strawberry" -> {
                        // Low mounded berry bush with white blossoms & bright ruby berries
                        scene.addSmoothDome3D(cx + swayX * 0.4f, soilTopY + 1f, cz, 15f * sc, 12f * sc, 15f * sc, 3, 8, leafBase, leafLight)
                        if (mature) {
                            for ((bx, by, bz) in listOf(Triple(-8f, 7f, 9f), Triple(8f, 8f, 8f), Triple(0f, 10f, -9f))) {
                                scene.addEllipsoid3D(cx + bx * sc, soilTopY + by * sc, cz + bz * sc, 4.2f * sc, 5.2f * sc, 4.2f * sc, 2, 6, fruitCol, Color(0xFFFF7A96))
                            }
                        } else {
                            scene.addEllipsoid3D(cx - 6f, soilTopY + 11f * sc, cz + 6f, 2.8f, 2.0f, 2.8f, 2, 5, Color.White)
                            scene.addEllipsoid3D(cx + 7f, soilTopY + 10f * sc, cz + 4f, 2.8f, 2.0f, 2.8f, 2, 5, Color.White)
                        }
                    }
                    "pumpkin" -> {
                        // Broad trailing vines & large plump orange ribbed 3D harvest pumpkin!
                        scene.addSmoothDome3D(cx - 10f, soilTopY + 1f, cz + 8f, 11f * sc, 7f * sc, 10f * sc, 2, 7, leafBase, leafLight)
                        scene.addSmoothDome3D(cx + 10f, soilTopY + 1f, cz - 7f, 10f * sc, 6f * sc, 10f * sc, 2, 7, leafBase, leafLight)
                        val pCol = if (mature) fruitCol else Color(0xFFA8BA4C)
                        val pr = if (mature) 15.5f * sc else 10.5f * sc
                        val pShadow = lerp(pCol, Color(0xFFA64B0C), 0.28f)
                        val pHighlight = lerp(pCol, Color(0xFFFFB259), 0.26f)
                        scene.addEllipsoid3D(cx, soilTopY + pr * 0.68f, cz, pr, pr * 0.78f, pr, 4, 10, pShadow, pHighlight)
                        // Vertical pumpkin ribbing lobes for authentic 3D silhouette
                        for (lobeIdx in 0..3) {
                            val la = lobeIdx * (PI.toFloat() * 0.25f)
                            scene.addEllipsoid3D(
                                cx, soilTopY + pr * 0.68f, cz,
                                pr * 1.06f, pr * 0.74f, pr * 0.56f, 3, 8,
                                pShadow, pHighlight, yawRad = la
                            )
                        }
                        // Woody curling pumpkin peduncle stem
                        scene.addOrientedLimb(Vec3(cx, soilTopY + pr * 1.38f, cz), Vec3(cx + 4f, soilTopY + pr * 1.85f, cz - 2f), 3.0f, 1.8f, 5, Color(0xFF4D6B2E))
                    }
                    "tea_leaf" -> {
                        // Terraced evergreen tea shrub with glossy emerald spring tips
                        scene.addSmoothDome3D(cx + swayX * 0.4f, soilTopY + 1f, cz, 15.5f * sc, 15f * sc, 15.5f * sc, 3, 8, leafBase, leafLight)
                        if (mature) {
                            scene.addSmoothDome3D(cx - 5f + swayX * 0.5f, soilTopY + 13f * sc, cz + 3f, 8.5f * sc, 7f * sc, 8.5f * sc, 2, 6, leafLight, Color(0xFFA6F27E))
                            scene.addSmoothDome3D(cx + 6f + swayX * 0.5f, soilTopY + 11f * sc, cz - 4f, 7.5f * sc, 6.5f * sc, 7.5f * sc, 2, 6, leafLight, Color(0xFFA6F27E))
                        }
                    }
                    "blueberry" -> {
                        // Rounded orchard berry shrub with indigo-blue blueberry clusters!
                        scene.addSmoothDome3D(cx + swayX * 0.45f, soilTopY + 1f, cz, 15f * sc, 17f * sc, 15f * sc, 3, 8, leafBase, leafLight)
                        if (mature) {
                            for ((bx, by, bz) in listOf(
                                Triple(-8f, 12f, 9f),
                                Triple(8f, 13f, 8f),
                                Triple(0f, 16f, 10f),
                                Triple(-6f, 15f, -7f),
                                Triple(7f, 11f, -8f)
                            )) {
                                scene.addEllipsoid3D(cx + bx * sc, soilTopY + by * sc, cz + bz * sc, 3.6f * sc, 3.6f * sc, 3.6f * sc, 2, 6, fruitCol, Color(0xFF8AA8FF))
                            }
                        } else {
                            scene.addEllipsoid3D(cx - 5f, soilTopY + 14f * sc, cz + 6f, 2.4f, 2.0f, 2.4f, 2, 5, Color(0xFFFFF5E8))
                            scene.addEllipsoid3D(cx + 6f, soilTopY + 13f * sc, cz + 5f, 2.4f, 2.0f, 2.4f, 2, 5, Color(0xFFFFF5E8))
                        }
                    }
                    "watermelon" -> {
                        // Broad trailing melon vines + massive striped emerald 3D watermelon!
                        scene.addSmoothDome3D(cx - 11f, soilTopY + 1f, cz + 8f, 11f * sc, 6f * sc, 10f * sc, 2, 7, leafBase, leafLight)
                        scene.addSmoothDome3D(cx + 11f, soilTopY + 1f, cz - 7f, 10f * sc, 5.5f * sc, 10f * sc, 2, 7, leafBase, leafLight)
                        val mr = if (mature) 16.5f * sc else 10.5f * sc
                        scene.addEllipsoid3D(cx, soilTopY + mr * 0.65f, cz, mr * 1.12f, mr * 0.85f, mr * 0.96f, 4, 10, Color(0xFF1F5E38), Color(0xFF56BA6F), yawRad = 0.35f)
                        scene.addEllipsoid3D(cx, soilTopY + mr * 0.66f, cz, mr * 1.14f, mr * 0.82f, mr * 0.42f, 3, 8, Color(0xFF164729), Color(0xFF287544), yawRad = 0.35f)
                        scene.addOrientedLimb(Vec3(cx, soilTopY + mr * 1.38f, cz), Vec3(cx + 4f, soilTopY + mr * 1.72f, cz - 2f), 2.5f, 1.4f, 4, Color(0xFF4C8036))
                    }
                    else -> {
                        scene.addSmoothDome3D(cx + swayX * 0.5f, soilTopY + 2f, cz, 12f * sc, 14f * sc, 12f * sc, 3, 7, leafBase, leafLight)
                    }
                }

                // Stage 4 harvestable golden star sparkle!
                if (mature && plot.health > 0.35f) {
                    val pulse = 0.65f + 0.35f * sin(time * 4.5f + hash)
                    val sy = if (plot.cropId == "corn" || plot.cropId == "tomato") soilTopY + 56f else soilTopY + 34f
                    val proj = scene.camera.project(cx, sy + sin(time * 3f + hash) * 3f, cz)
                    if (proj != null) {
                        val sp = proj.perspScale
                        scene.addCustom(proj.depth - 8f) {
                            val r = (6.2f * pulse * sp).coerceAtLeast(2.2f)
                            val col = if (plot.fertilized) Color(0xFFFFE45C) else Color(0xFFFFF5A8)
                            drawCircle(col.copy(alpha = 0.24f * pulse), r * 1.9f, Offset(proj.sx, proj.sy))
                            drawLine(col, Offset(proj.sx - r, proj.sy), Offset(proj.sx + r, proj.sy), strokeWidth = 2.1f)
                            drawLine(col, Offset(proj.sx, proj.sy - r), Offset(proj.sx, proj.sy + r), strokeWidth = 2.1f)
                            drawLine(col.copy(alpha = 0.65f), Offset(proj.sx - r * 0.55f, proj.sy - r * 0.55f), Offset(proj.sx + r * 0.55f, proj.sy + r * 0.55f), strokeWidth = 1.4f)
                            drawLine(col.copy(alpha = 0.65f), Offset(proj.sx - r * 0.55f, proj.sy + r * 0.55f), Offset(proj.sx + r * 0.55f, proj.sy - r * 0.55f), strokeWidth = 1.4f)
                            drawCircle(Color.White, r * 0.36f, Offset(proj.sx, proj.sy))
                        }
                    }
                }
            }
        }
    }

    private fun addLeafyPlume3D(
        scene: Scene3DCollector,
        cx: Float,
        baseY: Float,
        cz: Float,
        fronds: Int,
        len: Float,
        c0: Color,
        c1: Color
    ) {
        for (i in 0 until fronds) {
            val a = i * (2f * PI.toFloat() / fronds) + 0.25f
            val tip = Vec3(cx + cos(a) * len * 0.72f, baseY + len * 0.9f, cz + sin(a) * len * 0.72f)
            scene.addOrientedLimb(Vec3(cx, baseY, cz), tip, 2.8f, 1.4f, 5, c0, c1)
        }
    }

    private fun addWeedTuft3D(
        scene: Scene3DCollector,
        cx: Float,
        soilTopY: Float,
        cz: Float,
        swayX: Float,
        sc: Float,
        hash: Int
    ) {
        val base = Color(0xFF477D32)
        val tip = Color(0xFF78B84E)
        for (i in 0..4) {
            val a = i * (2f * PI.toFloat() / 5f) + (hash % 3) * 0.3f
            val lean = 9f * sc
            scene.addOrientedLimb(
                Vec3(cx + cos(a) * 3f, soilTopY, cz + sin(a) * 3f),
                Vec3(cx + cos(a) * lean + swayX * 0.6f, soilTopY + (14f + (i % 2) * 5f) * sc, cz + sin(a) * lean),
                2.6f * sc,
                0.8f * sc,
                4,
                base,
                tip
            )
        }
    }
}
