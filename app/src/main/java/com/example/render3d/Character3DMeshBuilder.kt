package com.example.render3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.data.*
import kotlin.math.*

/**
 * True-3D Articulated Character & Livestock Mesh Builder!
 * Builds full 360°-orbitable volumetric 3D farmers, villagers, hairstyles, hats, tools, and animals
 * directly inside Scene3DCollector (no flat 2D billboards in the 3D world).
 */
object Character3DMeshBuilder {

    fun resolveYaw(vx: Float, vy: Float, facing: FacingDir): Float {
        if (hypot(vx, vy) > 8f) {
            return atan2(vx, vy)
        }
        return when (facing) {
            FacingDir.DOWN -> 0f
            FacingDir.RIGHT -> (PI * 0.5).toFloat()
            FacingDir.UP -> PI.toFloat()
            FacingDir.LEFT -> (-PI * 0.5).toFloat()
        }
    }

    fun addCharacter3D(
        scene: Scene3DCollector,
        wx: Float,
        gy: Float,
        wz: Float,
        yawRad: Float,
        gender: Gender,
        hairStyle: Int,
        hairColor: Color,
        skinTone: Color,
        outfitColor: Color,
        accentColor: Color,
        hatStyle: Int,
        walkPhase: Float,
        hopZ: Float,
        isBlinking: Boolean,
        equippedTool: ToolType? = null,
        toolSwingProgress: Float = 0f,
        windStrength: Float = 0.3f,
        time: Float = 0f,
        expression: NpcExpression = NpcExpression.NEUTRAL,
        scaleFactor: Float = 1f
    ) {
        val cam = scene.camera
        val sc = scaleFactor
        val yBase = gy + hopZ * sc
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)

        fun pt(lx: Float, ly: Float, lz: Float): Vec3 = Vec3(
            wx + (lx * cosY + lz * sinY) * sc,
            yBase + ly * sc,
            wz + (-lx * sinY + lz * cosY) * sc
        )

        // Adaptive mesh LOD so close characters look ultra-smooth while far villagers stay fast!
        val distApprox = hypot(wx - cam.target.x, wz - cam.target.z)
        val segs = if (distApprox < 680f) 10 else 7
        val latBands = if (distApprox < 680f) 5 else 4

        // Soft 3D contact shadow on ground
        scene.addDisk3D(wx, gy + 0.6f, wz, 15.5f * sc, 13.5f * sc, 10, Color(0x3D000000), unlit = true, depthBias = 92f)

        val walkAmt = if (abs(walkPhase) > 0.001f) 1f else 0f
        val strideZ = sin(walkPhase) * 7.2f * walkAmt
        val strideLiftL = max(0f, sin(walkPhase) * 2.6f) * walkAmt
        val strideLiftR = max(0f, -sin(walkPhase) * 2.6f) * walkAmt
        val bobY = abs(sin(walkPhase)) * 1.4f
        val swayWind = sin(time * 3.4f + wx * 0.02f) * (1.2f + windStrength * 2.4f)

        val bootCol = Color(0xFF6B3F22)
        val bootTop = Color(0xFF8C5630)
        val shirtCol = Color(0xFFFFF8EB)
        val pantCol = lerp(outfitColor, Color(0xFF263547), 0.16f)

        // 1. Articulated 3D Legs & Forward-Pointing Boots
        val hipL = pt(-5.2f, 16f + bobY, 0f)
        val hipR = pt(5.2f, 16f + bobY, 0f)
        val ankleL = pt(-5.2f, 3.8f + strideLiftL, strideZ)
        val ankleR = pt(5.2f, 3.8f + strideLiftR, -strideZ)
        val legCol = if (gender == Gender.BOY) pantCol else lerp(skinTone, Color(0xFFFAF2E4), 0.25f)

        scene.addOrientedLimb(hipL, ankleL, 4.3f * sc, 3.6f * sc, 7, legCol, legCol)
        scene.addOrientedLimb(hipR, ankleR, 4.3f * sc, 3.6f * sc, 7, legCol, legCol)

        // Rounded 3D boots with toes oriented along yawRad
        val bootLPos = pt(-5.2f, 3.3f + strideLiftL, strideZ + 1.8f)
        val bootRPos = pt(5.2f, 3.3f + strideLiftR, -strideZ + 1.8f)
        scene.addOrientedBox(bootLPos.x, bootLPos.y, bootLPos.z, 7.2f * sc, 6.4f * sc, 10.6f * sc, yawRad, bootCol, bootTop)
        scene.addOrientedBox(bootRPos.x, bootRPos.y, bootRPos.z, 7.2f * sc, 6.4f * sc, 10.6f * sc, yawRad, bootCol, bootTop)

        // 2. Volumetric 3D Torso & Outfit (Overalls with pockets/cuffs vs Pleated Apron Dress)
        if (gender == Gender.BOY) {
            val shirtCenter = pt(0f, 27.2f + bobY, 0f)
            scene.addEllipsoid3D(shirtCenter.x, shirtCenter.y, shirtCenter.z, 11.8f * sc, 9.5f * sc, 8.2f * sc, 4, segs, shirtCol, Color.White, yawRad)
            val collar = pt(0f, 35.4f + bobY, 1.5f)
            scene.addCylinder(collar.x, collar.y, collar.z, 6.2f * sc, 5.4f * sc, 2.8f * sc, 8, lerp(shirtCol, accentColor, 0.25f), null, stroke = null)
            val hipBox = pt(0f, 21.0f + bobY, 0f)
            scene.addOrientedBox(hipBox.x, hipBox.y, hipBox.z, 21.5f * sc, 11.5f * sc, 15.2f * sc, yawRad, outfitColor, lerp(outfitColor, Color.White, 0.1f))
            // Overalls front bib + stitched chest pocket + back straps + brass buttons!
            val bib = pt(0f, 28.5f + bobY, 7.2f)
            scene.addOrientedBox(bib.x, bib.y, bib.z, 13.5f * sc, 8.8f * sc, 3.0f * sc, yawRad, outfitColor, outfitColor)
            val pocket = pt(0f, 27.2f + bobY, 8.9f)
            scene.addOrientedBox(pocket.x, pocket.y, pocket.z, 7.2f * sc, 4.4f * sc, 1.0f * sc, yawRad, lerp(outfitColor, Color.Black, 0.16f), outfitColor)
            val strapL = pt(-5.2f, 30.8f + bobY, 0f)
            val strapR = pt(5.2f, 30.8f + bobY, 0f)
            scene.addOrientedBox(strapL.x, strapL.y, strapL.z, 3.4f * sc, 8.2f * sc, 15.8f * sc, yawRad, outfitColor, outfitColor)
            scene.addOrientedBox(strapR.x, strapR.y, strapR.z, 3.4f * sc, 8.2f * sc, 15.8f * sc, yawRad, outfitColor, outfitColor)
            val btnL = pt(-5.2f, 29.8f + bobY, 8.9f)
            val btnR = pt(5.2f, 29.8f + bobY, 8.9f)
            scene.addEllipsoid3D(btnL.x, btnL.y, btnL.z, 1.5f * sc, 1.5f * sc, 1.0f * sc, 2, 6, Color(0xFFF2C94C))
            scene.addEllipsoid3D(btnR.x, btnR.y, btnR.z, 1.5f * sc, 1.5f * sc, 1.0f * sc, 2, 6, Color(0xFFF2C94C))
        } else {
            val blouseCenter = pt(0f, 30.2f + bobY, 0f)
            scene.addEllipsoid3D(blouseCenter.x, blouseCenter.y, blouseCenter.z, 11.2f * sc, 7.8f * sc, 7.8f * sc, 4, segs, shirtCol, Color.White, yawRad)
            val collar = pt(0f, 35.8f + bobY, 1.2f)
            scene.addCylinder(collar.x, collar.y, collar.z, 6.0f * sc, 5.2f * sc, 2.5f * sc, 8, Color(0xFFFFFAF0), null, stroke = null)
            val skirtCenter = pt(0f, 11.5f + bobY, 0f)
            scene.addCylinder(skirtCenter.x, skirtCenter.y, skirtCenter.z, 15.8f * sc, 10.6f * sc, 14.5f * sc, segs, outfitColor, outfitColor, stroke = Color(0x2220120A))
            // Front crisp apron + pocket + waist belt + back ribbon bow!
            val apron = pt(0f, 19.2f + bobY, 9.6f)
            scene.addOrientedBox(apron.x, apron.y, apron.z, 12.8f * sc, 12.5f * sc, 4.2f * sc, yawRad, Color(0xFFFFFAF0), Color.White)
            val apronPocket = pt(0f, 17.0f + bobY, 11.8f)
            scene.addOrientedBox(apronPocket.x, apronPocket.y, apronPocket.z, 7.0f * sc, 4.2f * sc, 1.0f * sc, yawRad, lerp(accentColor, Color.White, 0.55f), Color.White)
            val belt = pt(0f, 25.6f + bobY, 0f)
            scene.addCylinder(belt.x, belt.y, belt.z, 11.2f * sc, 11.2f * sc, 2.8f * sc, segs, accentColor, accentColor, stroke = null)
            val backBow = pt(0f, 26.5f + bobY, -11.4f)
            scene.addOrientedBox(backBow.x, backBow.y, backBow.z, 8.6f * sc, 4.2f * sc, 2.8f * sc, yawRad, accentColor, lerp(accentColor, Color.White, 0.15f))
        }

        // 3. Articulated 3D Swinging Arms, Hands & Equipped 3D Tool
        val shoulderL = pt(-13.2f, 33.4f + bobY, 0f)
        val shoulderR = pt(13.2f, 33.4f + bobY, 0f)
        val handL = pt(-14.6f, 21.8f + bobY, -strideZ * 0.9f)

        val swingSin = if (toolSwingProgress > 0f) sin(toolSwingProgress * PI.toFloat()) else 0f
        val handRY = 21.8f + bobY + swingSin * 11f
        val handRZ = strideZ * 0.9f + swingSin * 11f
        val handR = pt(14.6f, handRY, handRZ)

        scene.addOrientedLimb(shoulderL, handL, 3.8f * sc, 3.2f * sc, 6, shirtCol, shirtCol)
        scene.addOrientedLimb(shoulderR, handR, 3.8f * sc, 3.2f * sc, 6, shirtCol, shirtCol)
        scene.addEllipsoid3D(handL.x, handL.y, handL.z, 3.5f * sc, 3.5f * sc, 3.5f * sc, 3, 6, skinTone)
        scene.addEllipsoid3D(handR.x, handR.y, handR.z, 3.5f * sc, 3.5f * sc, 3.5f * sc, 3, 6, skinTone)

        if (equippedTool != null && equippedTool != ToolType.HAND) {
            addEquippedTool3D(scene, handR, yawRad, equippedTool, swingSin, sc)
        }

        // 4. Rounded True-3D Chibi Head, Side Ears & Cute 3D Button Nose
        val headCy = 48.8f + bobY
        val headPos = pt(0f, headCy, 0f)
        scene.addEllipsoid3D(headPos.x, headPos.y, headPos.z, 16.4f * sc, 15.6f * sc, 15.8f * sc, latBands, segs, skinTone, lerp(skinTone, Color.White, 0.08f), yawRad)

        val earL = pt(-15.8f, headCy - 1.2f, 0f)
        val earR = pt(15.8f, headCy - 1.2f, 0f)
        scene.addEllipsoid3D(earL.x, earL.y, earL.z, 3.0f * sc, 4.0f * sc, 2.8f * sc, 2, 6, skinTone)
        scene.addEllipsoid3D(earR.x, earR.y, earR.z, 3.0f * sc, 4.0f * sc, 2.8f * sc, 2, 6, skinTone)

        val nose = pt(0f, headCy - 2.2f, 16.1f)
        scene.addEllipsoid3D(nose.x, nose.y, nose.z, 2.2f * sc, 1.9f * sc, 2.3f * sc, 2, 6, lerp(skinTone, Color(0xFFE08C76), 0.25f))

        // 5. Layered 3D Hair Crown, Back Hair Shell & All Gender/Style Haircuts!
        val crownPos = pt(0f, headCy + 2.2f, -0.8f)
        scene.addSmoothDome3D(crownPos.x, crownPos.y, crownPos.z, 17.4f * sc, 15.6f * sc, 17.0f * sc, 3, segs, hairColor, lerp(hairColor, Color.White, 0.14f))
        val backHair = pt(0f, headCy - 1.8f, -5.8f)
        scene.addEllipsoid3D(backHair.x, backHair.y, backHair.z, 16.8f * sc, 13.8f * sc, 11.4f * sc, 3, segs, hairColor, hairColor, yawRad)
        // Sideburns / side locks framing cheeks
        scene.addOrientedLimb(pt(-15.2f, headCy + 2f, 4.5f), pt(-15.4f, headCy - 9f, 5.2f), 3.4f * sc, 2.3f * sc, 6, hairColor)
        scene.addOrientedLimb(pt(15.2f, headCy + 2f, 4.5f), pt(15.4f, headCy - 9f, 5.2f), 3.4f * sc, 2.3f * sc, 6, hairColor)

        addHairStyle3D(scene, ::pt, headCy, gender, hairStyle, hairColor, accentColor, swayWind, bobY, yawRad, sc)

        // 6. True-3D Headgear (Straw Hat, Adventurer Bandana, Floral Ribbon)
        addHeadgear3D(scene, ::pt, headCy, hatStyle, accentColor, swayWind, yawRad, segs, sc)

        // 7. Expressive 3D Surface Eyes, Blinks, Blush & Mouth (automatically hidden behind 3D head/hair when facing away!)
        val faceForward = Vec3(sinY, 0f, cosY)
        val toCam = (cam.eyePos - headPos).normalized()
        if (faceForward.dot(toCam) > 0.08f) {
            val eyeLProj = cam.project(pt(-5.8f, headCy + 0.5f, 15.4f))
            val eyeRProj = cam.project(pt(5.8f, headCy + 0.5f, 15.4f))
            val mouthProj = cam.project(pt(0f, headCy - 6.4f, 15.4f))
            val cheekLProj = cam.project(pt(-10.2f, headCy - 3.6f, 13.5f))
            val cheekRProj = cam.project(pt(10.2f, headCy - 3.6f, 13.5f))
            val headProj = cam.project(headPos)
            if (headProj != null) {
                val closestFace = listOfNotNull(eyeLProj?.depth, eyeRProj?.depth, mouthProj?.depth).minOrNull() ?: (headProj.depth - 15f * sc)
                val faceDepth = closestFace - 2.6f * sc
                val outline = Color(0xFF332116)
                scene.addCustom(faceDepth) {
                    val blushAlpha = if (expression == NpcExpression.LOVE || expression == NpcExpression.HAPPY) 0.72f else 0.42f
                    if (cheekLProj != null) {
                        val cs = cheekLProj.perspScale * sc
                        drawOval(Color(0xFFF2798F).copy(alpha = blushAlpha), Offset(cheekLProj.sx - 3.4f * cs, cheekLProj.sy - 2f * cs), Size(6.8f * cs, 4f * cs))
                    }
                    if (cheekRProj != null) {
                        val cs = cheekRProj.perspScale * sc
                        drawOval(Color(0xFFF2798F).copy(alpha = blushAlpha), Offset(cheekRProj.sx - 3.4f * cs, cheekRProj.sy - 2f * cs), Size(6.8f * cs, 4f * cs))
                    }
                    for (ep in listOfNotNull(eyeLProj, eyeRProj)) {
                        val es = ep.perspScale * sc
                        when {
                            isBlinking -> drawLine(outline, Offset(ep.sx - 3f * es, ep.sy), Offset(ep.sx + 3f * es, ep.sy), strokeWidth = (2.1f * es).coerceAtLeast(1f), cap = StrokeCap.Round)
                            expression == NpcExpression.HAPPY || expression == NpcExpression.LOVE -> {
                                drawArc(outline, 190f, 160f, false, Offset(ep.sx - 3.2f * es, ep.sy - 2.4f * es), Size(6.4f * es, 4.8f * es), style = Stroke((2.2f * es).coerceAtLeast(1f), cap = StrokeCap.Round))
                            }
                            else -> {
                                drawOval(Color(0xFF281B14), Offset(ep.sx - 2.8f * es, ep.sy - 3.9f * es), Size(5.6f * es, 7.6f * es))
                                drawCircle(Color.White, (1.6f * es).coerceAtLeast(0.8f), Offset(ep.sx - 0.9f * es, ep.sy - 1.8f * es))
                                if (gender == Gender.GIRL) {
                                    drawLine(outline, Offset(ep.sx - 3.2f * es, ep.sy - 3.3f * es), Offset(ep.sx + 3.2f * es, ep.sy - 3.3f * es), strokeWidth = (1.5f * es).coerceAtLeast(0.8f))
                                }
                            }
                        }
                    }
                    if (mouthProj != null) {
                        val ms = mouthProj.perspScale * sc
                        when (expression) {
                            NpcExpression.SURPRISED -> drawCircle(Color(0xFF9C4A38), (2.3f * ms).coerceAtLeast(1f), Offset(mouthProj.sx, mouthProj.sy))
                            NpcExpression.HAPPY, NpcExpression.LOVE -> drawArc(Color(0xFFC94B5A), 10f, 160f, true, Offset(mouthProj.sx - 3.8f * ms, mouthProj.sy - 1.8f * ms), Size(7.6f * ms, 5.2f * ms))
                            NpcExpression.NEUTRAL -> drawArc(Color(0xFF8C4A38), 20f, 140f, false, Offset(mouthProj.sx - 3.1f * ms, mouthProj.sy - 1.5f * ms), Size(6.2f * ms, 3.8f * ms), style = Stroke((1.6f * ms).coerceAtLeast(0.9f), cap = StrokeCap.Round))
                        }
                    }
                }
            }
        }
    }

    private fun addHairStyle3D(
        scene: Scene3DCollector,
        pt: (Float, Float, Float) -> Vec3,
        headCy: Float,
        gender: Gender,
        hairStyle: Int,
        hairColor: Color,
        accentColor: Color,
        swayWind: Float,
        bobY: Float,
        yawRad: Float,
        sc: Float
    ) {
        if (gender == Gender.BOY) {
            when (hairStyle) {
                0 -> { // Classic sculpted Harvest Moon front bangs
                    for (dx in listOf(-8.5f, -2.5f, 3.5f, 9.5f)) {
                        scene.addOrientedLimb(pt(dx, headCy + 11f, 12.2f), pt(dx * 0.92f, headCy + 3.2f, 15.8f), 3.4f * sc, 1.0f * sc, 5, hairColor)
                    }
                }
                1 -> { // Spiky cheerful crop
                    for (dx in listOf(-10f, -3f, 4f, 11f)) {
                        scene.addOrientedLimb(pt(dx, headCy + 12f, 6f), pt(dx * 1.1f + swayWind * 0.4f, headCy + 22f, 8f), 3.8f * sc, 0.9f * sc, 5, hairColor)
                    }
                }
                2 -> { // Neat side-part sweep
                    val pL = pt(-5f, headCy + 11f, 10.5f)
                    val pR = pt(7f, headCy + 11f, 11.2f)
                    scene.addEllipsoid3D(pL.x, pL.y, pL.z, 9.5f * sc, 4.8f * sc, 5.5f * sc, 2, 6, hairColor, yawRad = yawRad)
                    scene.addEllipsoid3D(pR.x, pR.y, pR.z, 7.2f * sc, 4.4f * sc, 5.0f * sc, 2, 6, hairColor, yawRad = yawRad)
                }
                else -> { // Bouncy 3D ponytail at back
                    val tie = pt(0f, headCy + 1f, -16.8f)
                    scene.addEllipsoid3D(tie.x, tie.y, tie.z, 2.8f * sc, 2.8f * sc, 2.8f * sc, 2, 6, accentColor)
                    scene.addOrientedLimb(tie, pt(swayWind * 0.6f, headCy - 13f + bobY * 0.5f, -20.5f), 4.8f * sc, 2.2f * sc, 6, hairColor)
                }
            }
        } else {
            // Soft curved bangs for Girl
            val bL = pt(-6.2f, headCy + 9.2f, 12.6f)
            val bR = pt(6.2f, headCy + 9.2f, 12.6f)
            scene.addEllipsoid3D(bL.x, bL.y, bL.z, 6.8f * sc, 4.4f * sc, 4.8f * sc, 2, 6, hairColor, yawRad = yawRad)
            scene.addEllipsoid3D(bR.x, bR.y, bR.z, 6.8f * sc, 4.4f * sc, 4.8f * sc, 2, 6, hairColor, yawRad = yawRad)
            when (hairStyle) {
                0 -> { // Twin 3D braids + accent hair ties
                    scene.addOrientedLimb(pt(-15.5f, headCy - 2f, -4f), pt(-17f + swayWind * 0.4f, headCy - 24f, -4.5f), 4.4f * sc, 3.0f * sc, 6, hairColor)
                    scene.addOrientedLimb(pt(15.5f, headCy - 2f, -4f), pt(17f + swayWind * 0.4f, headCy - 24f, -4.5f), 4.4f * sc, 3.0f * sc, 6, hairColor)
                    val tieL = pt(-16.8f + swayWind * 0.4f, headCy - 22f, -4.4f)
                    val tieR = pt(16.8f + swayWind * 0.4f, headCy - 22f, -4.4f)
                    scene.addEllipsoid3D(tieL.x, tieL.y, tieL.z, 3.2f * sc, 3.2f * sc, 3.2f * sc, 2, 6, accentColor)
                    scene.addEllipsoid3D(tieR.x, tieR.y, tieR.z, 3.2f * sc, 3.2f * sc, 3.2f * sc, 2, 6, accentColor)
                }
                1 -> { // Cute rounded bob shells
                    val bobL = pt(-15.8f, headCy - 4f, -1f)
                    val bobR = pt(15.8f, headCy - 4f, -1f)
                    scene.addEllipsoid3D(bobL.x, bobL.y, bobL.z, 4.6f * sc, 9.8f * sc, 8.2f * sc, 2, 6, hairColor, yawRad = yawRad)
                    scene.addEllipsoid3D(bobR.x, bobR.y, bobR.z, 4.6f * sc, 9.8f * sc, 8.2f * sc, 2, 6, hairColor, yawRad = yawRad)
                }
                2 -> { // Long flowing back hair swaying in wind
                    val flowTop = pt(0f, headCy - 6f, -12.5f)
                    val flowBot = pt(swayWind * 0.8f, headCy - 28f, -15.2f)
                    scene.addOrientedLimb(flowTop, flowBot, 14.2f * sc, 11.4f * sc, 7, hairColor)
                }
                else -> { // Cute top hair bun with ribbon
                    val bun = pt(0f, headCy + 19.2f, -2.5f)
                    scene.addEllipsoid3D(bun.x, bun.y, bun.z, 7.6f * sc, 7.2f * sc, 7.6f * sc, 3, 7, hairColor, lerp(hairColor, Color.White, 0.14f))
                    val rib = pt(-4.5f, headCy + 15.5f, 3.2f)
                    scene.addEllipsoid3D(rib.x, rib.y, rib.z, 3.1f * sc, 3.1f * sc, 3.1f * sc, 2, 6, accentColor)
                }
            }
        }
    }

    private fun addHeadgear3D(
        scene: Scene3DCollector,
        pt: (Float, Float, Float) -> Vec3,
        headCy: Float,
        hatStyle: Int,
        accentColor: Color,
        swayWind: Float,
        yawRad: Float,
        segs: Int,
        sc: Float
    ) {
        when (hatStyle) {
            0 -> { // True-3D Harvest Moon Straw Hat (wide brim + dome crown + red ribbon & tail bow!)
                val brim = pt(0f, headCy + 11.2f, -0.5f)
                scene.addCylinder(brim.x, brim.y, brim.z, 25.5f * sc, 24.5f * sc, 2.8f * sc, segs + 2, Color(0xFFD9AE55), Color(0xFFEBC56E), stroke = Color(0x28543A10))
                scene.addCylinder(brim.x, brim.y + 2.6f * sc, brim.z, 16.4f * sc, 16.0f * sc, 4.2f * sc, segs, Color(0xFFC94236), Color(0xFFC94236), stroke = null)
                scene.addSmoothDome3D(brim.x, brim.y + 6.4f * sc, brim.z, 16.0f * sc, 11.5f * sc, 16.0f * sc, 3, segs, Color(0xFFEBC56E), Color(0xFFFFE094))
                val knot = pt(0f, headCy + 13.8f, -16.8f)
                scene.addOrientedLimb(knot, pt(-4.2f + swayWind * 0.4f, headCy + 9.2f, -21.8f), 2.4f * sc, 1.3f * sc, 5, Color(0xFFC94236))
                scene.addOrientedLimb(knot, pt(4.2f + swayWind * 0.4f, headCy + 9.8f, -22.2f), 2.4f * sc, 1.3f * sc, 5, Color(0xFFB3322B))
            }
            1 -> { // 3D Red Adventurer Bandana + fluttering rear tails
                val band = pt(0f, headCy + 7.5f, -0.4f)
                scene.addCylinder(band.x, band.y, band.z, 17.6f * sc, 17.6f * sc, 5.2f * sc, segs, Color(0xFFC93E36), Color(0xFFC93E36), stroke = null)
                val knot = pt(0f, headCy + 9.2f, -17.6f)
                scene.addOrientedLimb(knot, pt(-3.5f + swayWind * 0.6f, headCy + 4.5f, -24.5f), 2.8f * sc, 1.4f * sc, 5, Color(0xFFC93E36))
                scene.addOrientedLimb(knot, pt(3.2f + swayWind * 0.6f, headCy + 6.2f, -25.2f), 2.6f * sc, 1.2f * sc, 5, Color(0xFFB3322B))
            }
            2 -> { // 3D Floral Ribbon Headband + Side Daisy Flower
                val band = pt(0f, headCy + 7.8f, -0.2f)
                scene.addCylinder(band.x, band.y, band.z, 17.4f * sc, 17.4f * sc, 4.0f * sc, segs, accentColor, accentColor, stroke = null)
                val fx = -14.8f; val fy = headCy + 10.2f; val fz = 8.4f
                for (a in 0..4) {
                    val rad = a * (2f * PI.toFloat() / 5f)
                    val pp = pt(fx + cos(rad) * 3.2f, fy + sin(rad) * 3.2f, fz + 1.2f)
                    scene.addEllipsoid3D(pp.x, pp.y, pp.z, 2.1f * sc, 2.1f * sc, 1.5f * sc, 2, 5, Color.White)
                }
                val fc = pt(fx, fy, fz + 2.0f)
                scene.addEllipsoid3D(fc.x, fc.y, fc.z, 2.0f * sc, 2.0f * sc, 1.6f * sc, 2, 5, Color(0xFFF4C842))
            }
        }
    }

    private fun addEquippedTool3D(
        scene: Scene3DCollector,
        handPos: Vec3,
        yawRad: Float,
        tool: ToolType,
        swingSin: Float,
        sc: Float
    ) {
        val cosY = cos(yawRad); val sinY = sin(yawRad)
        fun dirVec(lx: Float, ly: Float, lz: Float) = Vec3(
            (lx * cosY + lz * sinY) * sc,
            ly * sc,
            (-lx * sinY + lz * cosY) * sc
        )
        val forwardTilt = 14f + swingSin * 18f
        val upTilt = 16f - swingSin * 26f
        val tip = handPos + dirVec(2f, upTilt, forwardTilt)

        when (tool) {
            ToolType.HOE -> {
                scene.addOrientedLimb(handPos, tip, 2.2f * sc, 2.0f * sc, 6, Color(0xFF7D4E2B))
                val blade = tip + dirVec(0f, -4f, 3f)
                scene.addOrientedBox(blade.x, blade.y, blade.z, 9.5f * sc, 3.2f * sc, 6.2f * sc, yawRad, Color(0xFF8E9BA6), Color(0xFFC4D0DA))
            }
            ToolType.WATERING_CAN -> {
                val canPos = handPos + dirVec(2f, -1f, 8f)
                scene.addOrientedBox(canPos.x, canPos.y, canPos.z, 11f * sc, 9.5f * sc, 12f * sc, yawRad, Color(0xFF4BA3D6), Color(0xFF80CEF7))
                val spoutTip = canPos + dirVec(0f, 5f, 10f)
                scene.addOrientedLimb(canPos + dirVec(0f, 1f, 4f), spoutTip, 2.4f * sc, 3.6f * sc, 6, Color(0xFF3E8CBA))
            }
            ToolType.SEEDS, ToolType.FERTILIZER -> {
                val isFert = tool == ToolType.FERTILIZER
                val bag = handPos + dirVec(0f, 1f, 5f)
                scene.addEllipsoid3D(
                    bag.x, bag.y, bag.z, 5.2f * sc, 6.5f * sc, 4.6f * sc, 3, 6,
                    if (isFert) Color(0xFF56A84C) else Color(0xFFD9B675),
                    if (isFert) Color(0xFF8BE075) else Color(0xFFF0D497),
                    yawRad
                )
                scene.addEllipsoid3D(
                    bag.x, bag.y + 5f * sc, bag.z, 2.8f * sc, 2.5f * sc, 2.8f * sc, 2, 5,
                    if (isFert) Color(0xFFF5C842) else Color(0xFF56A84C)
                )
            }
            ToolType.SICKLE -> {
                scene.addOrientedLimb(handPos, handPos + dirVec(0f, 9f, 6f), 2.0f * sc, 1.8f * sc, 6, Color(0xFF7D4E2B))
                val bladeTip = handPos + dirVec(-8f, 15f, 14f)
                scene.addOrientedLimb(handPos + dirVec(0f, 9f, 6f), bladeTip, 2.6f * sc, 1.2f * sc, 5, Color(0xFFD8E2EA))
            }
            ToolType.AXE, ToolType.PICKAXE -> {
                scene.addOrientedLimb(handPos, tip, 2.3f * sc, 2.0f * sc, 6, Color(0xFF7D4E2B))
                val headCol = if (tool == ToolType.AXE) Color(0xFFB5C2CC) else Color(0xFF788591)
                scene.addOrientedBox(tip.x, tip.y, tip.z, 12f * sc, 4.2f * sc, 5.2f * sc, yawRad, headCol, Color.White)
            }
            ToolType.FEED -> {
                val scoop = handPos + dirVec(0f, 0f, 6f)
                scene.addOrientedBox(scoop.x, scoop.y, scoop.z, 9.5f * sc, 4.2f * sc, 9.5f * sc, yawRad, Color(0xFF9C6639), Color(0xFFF2C957))
            }
            ToolType.FISHING_ROD -> {
                val rodTip = handPos + dirVec(0f, 22f, 34f)
                scene.addOrientedLimb(handPos, rodTip, 2.2f * sc, 0.9f * sc, 6, Color(0xFFB38442))
            }
            else -> Unit
        }
    }

    /**
     * True-3D Articulated Livestock (Chickens, Cows, Pigs) with full 360° volumetric meshes!
     */
    fun addLivestock3D(
        scene: Scene3DCollector,
        animal: LivestockState,
        gy: Float,
        time: Float
    ) {
        val cam = scene.camera
        val x = animal.x
        val z = animal.y
        val y = gy + animal.hopZ
        val yawRad = if (hypot(animal.vx, animal.vy) > 4f) {
            atan2(animal.vx, animal.vy)
        } else if (animal.facingLeft) {
            (-PI * 0.5).toFloat()
        } else {
            (PI * 0.5).toFloat()
        }
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        fun pt(lx: Float, ly: Float, lz: Float) = Vec3(
            x + lx * cosY + lz * sinY,
            y + ly,
            z - lx * sinY + lz * cosY
        )

        val bob = abs(sin(animal.walkPhase)) * 2.2f
        val step = sin(animal.walkPhase) * 4.5f

        when (animal.type) {
            AnimalType.CHICKEN -> {
                scene.addDisk3D(x, gy + 0.5f, z, 12.5f, 11f, 8, Color(0x36000000), unlit = true, depthBias = 92f)
                val sunDrop = if (animal.behavior == AnimalBehavior.SUNBATHING) -3.5f else 0f
                val peckDip = if (animal.behavior == AnimalBehavior.PECKING) abs(sin(time * 9f + x)) * 6f else 0f
                val featherCol = if (animal.wetness > 0.35f) Color(0xFFEBE4D5) else Color(0xFFFFFBF2)

                if (animal.behavior != AnimalBehavior.SUNBATHING) {
                    scene.addOrientedLimb(pt(-3.5f, 5.5f, 0f), pt(-3.5f, 0.5f, step * 0.6f), 1.4f, 1.2f, 5, Color(0xFFE89028))
                    scene.addOrientedLimb(pt(3.5f, 5.5f, 0f), pt(3.5f, 0.5f, -step * 0.6f), 1.4f, 1.2f, 5, Color(0xFFE89028))
                }
                val body = pt(0f, 11.5f + bob + sunDrop, -1f)
                scene.addEllipsoid3D(body.x, body.y, body.z, 9.5f, 8.8f, 12.5f, 4, 8, Color(0xFFECE2CC), featherCol, yawRad)
                val wingFlap = if (animal.behavior == AnimalBehavior.HUDDLING_SHELTER) sin(time * 12f) * 2.4f else sin(animal.walkPhase * 1.5f) * 1.8f
                val wingL = pt(-9.0f, 11.5f + bob + sunDrop + wingFlap, -1.5f)
                val wingR = pt(9.0f, 11.5f + bob + sunDrop + wingFlap, -1.5f)
                scene.addEllipsoid3D(wingL.x, wingL.y, wingL.z, 2.5f, 5.2f, 7.5f, 2, 6, Color(0xFFF2E6CE), yawRad = yawRad)
                scene.addEllipsoid3D(wingR.x, wingR.y, wingR.z, 2.5f, 5.2f, 7.5f, 2, 6, Color(0xFFF2E6CE), yawRad = yawRad)

                val head = pt(0f, 18.8f + bob + sunDrop - peckDip, 8.5f + peckDip * 0.4f)
                scene.addEllipsoid3D(head.x, head.y, head.z, 6.8f, 6.8f, 6.8f, 3, 8, featherCol, Color.White)
                val comb = pt(0f, 25.5f + bob + sunDrop - peckDip, 8.5f + peckDip * 0.4f)
                scene.addEllipsoid3D(comb.x, comb.y, comb.z, 2.2f, 3.4f, 4.4f, 2, 5, Color(0xFFD93E36))
                // Chicken wattle + tail plume + glossy eyes
                val wattle = pt(0f, 15.0f + bob + sunDrop - peckDip, 13.4f + peckDip * 0.4f)
                scene.addEllipsoid3D(wattle.x, wattle.y, wattle.z, 1.8f, 2.6f, 1.8f, 2, 5, Color(0xFFD93E36))
                scene.addOrientedLimb(pt(0f, 15f + bob + sunDrop, -12.5f), pt(0f, 23f + bob + sunDrop, -18.5f), 3.4f, 1.6f, 5, Color(0xFFEAD9BA))
                for (ex in listOf(-4.5f, 4.5f)) {
                    val eyeP = pt(ex, 20.0f + bob + sunDrop - peckDip, 12.8f + peckDip * 0.4f)
                    scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.3f, 1.5f, 1.2f, 2, 5, Color(0xFF1F1B18))
                }
                scene.addOrientedLimb(pt(0f, 17.8f + bob + sunDrop - peckDip, 14f + peckDip * 0.4f), pt(0f, 16.5f + bob + sunDrop - peckDip, 19.5f + peckDip * 0.4f), 2.5f, 0.6f, 5, Color(0xFFF2A428))
            }

            AnimalType.COW -> {
                scene.addDisk3D(x, gy + 0.5f, z, 22f, 26f, 10, Color(0x38000000), unlit = true, depthBias = 92f)
                val headDip = when (animal.behavior) {
                    AnimalBehavior.GRAZING -> 9f + sin(time * 5f) * 2.2f
                    AnimalBehavior.DRINKING -> 11f + sin(time * 6f) * 2f
                    else -> 0f
                }
                for ((lx, lz, sDir) in listOf(Triple(-8.5f, 12f, 1f), Triple(8.5f, 12f, -1f), Triple(-8.5f, -12f, -1f), Triple(8.5f, -12f, 1f))) {
                    scene.addOrientedLimb(pt(lx, 12f + bob, lz), pt(lx, 0.5f, lz + step * sDir), 3.4f, 2.9f, 6, Color(0xFF3A3432))
                }
                val body = pt(0f, 20f + bob, -1f)
                scene.addEllipsoid3D(body.x, body.y, body.z, 14.5f, 13.5f, 24f, 4, 10, Color(0xFFEBE5DA), Color(0xFFFFFDF8), yawRad)
                // Black cow patches on back & flank
                val patch1 = pt(-7.5f, 27.5f + bob, 2f)
                val patch2 = pt(8.2f, 24.0f + bob, -8f)
                scene.addEllipsoid3D(patch1.x, patch1.y, patch1.z, 6.8f, 4.6f, 8.2f, 2, 6, Color(0xFF2E2A2B), yawRad = yawRad)
                scene.addEllipsoid3D(patch2.x, patch2.y, patch2.z, 6.2f, 5.2f, 6.8f, 2, 6, Color(0xFF2E2A2B), yawRad = yawRad)
                // Red leather collar & brass cowbell at neck
                val collar = pt(0f, 22.5f + bob - headDip * 0.4f, 15.5f)
                scene.addEllipsoid3D(collar.x, collar.y, collar.z, 9.8f, 5.2f, 4.2f, 2, 7, Color(0xFFC93E36))
                val bell = pt(0f, 15.8f + bob - headDip * 0.4f, 18.8f)
                scene.addCylinder(bell.x, bell.y, bell.z, 3.0f, 2.2f, 4.2f, 7, Color(0xFFF2C94C), Color(0xFFFFEA8A))
                // Swinging tail
                val tailSwing = sin(time * 4.5f + x) * 4.5f
                scene.addOrientedLimb(pt(0f, 22f + bob, -23.5f), pt(tailSwing, 10f, -27.5f), 2.0f, 1.4f, 5, Color(0xFF332D2B))

                val head = pt(0f, 24.5f + bob - headDip, 21f)
                scene.addEllipsoid3D(head.x, head.y, head.z, 11.2f, 10.8f, 11.5f, 4, 8, Color(0xFFF5EFE6), Color(0xFFFFFDF8), yawRad)
                val snout = pt(0f, 20.5f + bob - headDip, 29.5f)
                scene.addEllipsoid3D(snout.x, snout.y, snout.z, 8.4f, 5.4f, 5.6f, 3, 7, Color(0xFFF6B4BE), yawRad = yawRad)
                // Glossy eyes & pink snout nostrils
                for (ex in listOf(-6.8f, 6.8f)) {
                    val eyeP = pt(ex, 26.8f + bob - headDip, 29.0f)
                    scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.8f, 2.0f, 1.5f, 2, 5, Color(0xFF1F1B18))
                }
                for (nx in listOf(-3.2f, 3.2f)) {
                    val nosP = pt(nx, 20.8f + bob - headDip, 34.4f)
                    scene.addEllipsoid3D(nosP.x, nosP.y, nosP.z, 1.3f, 1.3f, 1.0f, 2, 5, Color(0xFFC96878))
                }
                // Ears & cute ivory horns
                scene.addOrientedLimb(pt(-9.5f, 28f + bob - headDip, 19f), pt(-15.5f, 25.5f + bob - headDip, 19f), 3.0f, 1.8f, 5, Color(0xFF2E2A2B))
                scene.addOrientedLimb(pt(9.5f, 28f + bob - headDip, 19f), pt(15.5f, 25.5f + bob - headDip, 19f), 3.0f, 1.8f, 5, Color(0xFF2E2A2B))
                scene.addOrientedLimb(pt(-6.5f, 33f + bob - headDip, 20f), pt(-9.5f, 38.5f + bob - headDip, 21f), 2.4f, 0.9f, 5, Color(0xFFEEDAB3))
                scene.addOrientedLimb(pt(6.5f, 33f + bob - headDip, 20f), pt(9.5f, 38.5f + bob - headDip, 21f), 2.4f, 0.9f, 5, Color(0xFFEEDAB3))
            }

            AnimalType.PIG -> {
                scene.addDisk3D(x, gy + 0.5f, z, 18f, 22f, 9, Color(0x36000000), unlit = true, depthBias = 92f)
                val wallowDip = if (animal.behavior == AnimalBehavior.MUD_WALLOWING) -3.5f else 0f
                val sniffDip = if (animal.behavior == AnimalBehavior.FORAGING_TRUFFLE) abs(sin(time * 7f + x)) * 4f else 0f
                val pigCol = lerp(Color(0xFFF7B1BD), Color(0xFFA67856), (animal.wetness * 0.45f).coerceIn(0f, 0.45f))

                for ((lx, lz, sDir) in listOf(Triple(-6.8f, 9f, 1f), Triple(6.8f, 9f, -1f), Triple(-6.8f, -9f, -1f), Triple(6.8f, -9f, 1f))) {
                    scene.addOrientedLimb(pt(lx, 9.5f + bob + wallowDip, lz), pt(lx, 0.5f, lz + step * 0.8f * sDir), 3.0f, 2.5f, 6, Color(0xFFC97282))
                }
                val body = pt(0f, 15.5f + bob + wallowDip, -1f)
                scene.addEllipsoid3D(body.x, body.y, body.z, 12.8f, 11.2f, 19.2f, 4, 9, lerp(pigCol, Color(0xFFD17A8A), 0.25f), pigCol, yawRad)
                scene.addOrientedLimb(pt(0f, 17f + bob + wallowDip, -19.5f), pt(2.2f, 21f + bob + wallowDip, -23.5f), 1.6f, 1.1f, 5, Color(0xFFE28A9B))

                val head = pt(0f, 17.5f + bob + wallowDip - sniffDip, 16.5f)
                scene.addEllipsoid3D(head.x, head.y, head.z, 9.6f, 9.2f, 9.8f, 3, 8, pigCol, lerp(pigCol, Color.White, 0.1f), yawRad)
                val snout = pt(0f, 15.8f + bob + wallowDip - sniffDip, 25.2f)
                scene.addOrientedLimb(head, snout, 4.6f, 4.4f, 7, Color(0xFFE88699))
                // Pig glossy eyes & snout nostrils
                for (ex in listOf(-5.2f, 5.2f)) {
                    val eyeP = pt(ex, 19.8f + bob + wallowDip - sniffDip, 23.8f)
                    scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.4f, 1.6f, 1.2f, 2, 5, Color(0xFF1F1B18))
                }
                for (nx in listOf(-1.6f, 1.6f)) {
                    val nosP = pt(nx, 15.8f + bob + wallowDip - sniffDip, 25.6f)
                    scene.addEllipsoid3D(nosP.x, nosP.y, nosP.z, 0.9f, 1.1f, 0.8f, 2, 5, Color(0xFF9E4455))
                }
                val earL = pt(-7.2f, 24.5f + bob + wallowDip - sniffDip, 15f)
                val earR = pt(7.2f, 24.5f + bob + wallowDip - sniffDip, 15f)
                scene.addEllipsoid3D(earL.x, earL.y, earL.z, 3.2f, 4.2f, 2.8f, 2, 5, Color(0xFFE68FA0))
                scene.addEllipsoid3D(earR.x, earR.y, earR.z, 3.2f, 4.2f, 2.8f, 2, 5, Color(0xFFE68FA0))
            }

            AnimalType.SHEEP -> {
                scene.addDisk3D(x, gy + 0.5f, z, 19f, 22f, 10, Color(0x36000000), unlit = true, depthBias = 92f)
                val grazeDip = if (animal.behavior == AnimalBehavior.GRAZING) 6.5f + sin(time * 5.2f) * 2f else 0f
                val woolLight = if (animal.wetness > 0.35f) Color(0xFFE0DDD5) else Color(0xFFFFFDF7)
                val woolShadow = if (animal.hasProduct) Color(0xFFF2ECE0) else Color(0xFFDAD3C5)

                // Slender dark-cream legs
                for ((lx, lz, sDir) in listOf(Triple(-6.5f, 9f, 1f), Triple(6.5f, 9f, -1f), Triple(-6.5f, -9f, -1f), Triple(6.5f, -9f, 1f))) {
                    scene.addOrientedLimb(pt(lx, 10.5f + bob, lz), pt(lx, 0.5f, lz + step * 0.8f * sDir), 2.5f, 2.0f, 5, Color(0xFF4F4239))
                }
                // Volumetric cloud-wool fleece puffs (thick when hasProduct, trim when sheared!)
                val puffScale = if (animal.hasProduct) 1.15f else 0.84f
                val body = pt(0f, 17f + bob, -1f)
                scene.addEllipsoid3D(body.x, body.y, body.z, 13.5f * puffScale, 12.2f * puffScale, 18.5f * puffScale, 4, 9, woolShadow, woolLight, yawRad)
                for ((px, py, pz, pr) in listOf(
                    listOf(-7f, 21f, 5f, 7.5f),
                    listOf(7f, 21f, 5f, 7.5f),
                    listOf(-6.5f, 19f, -8f, 7.2f),
                    listOf(6.5f, 19f, -8f, 7.2f),
                    listOf(0f, 24f, 0f, 8.2f)
                )) {
                    val c = pt(px, py + bob, pz)
                    scene.addEllipsoid3D(c.x, c.y, c.z, pr * puffScale, pr * 0.9f * puffScale, pr * puffScale, 2, 6, woolShadow, woolLight)
                }
                // Fluffy cotton tail
                val tail = pt(0f, 18f + bob, -20f * puffScale)
                scene.addEllipsoid3D(tail.x, tail.y, tail.z, 4.5f, 4.5f, 4.5f, 2, 5, woolLight)

                // Dark-taupe face + top wool tuft + cheek wool + glossy eyes + drooping ears
                val head = pt(0f, 21f + bob - grazeDip, 17.5f)
                scene.addEllipsoid3D(head.x, head.y, head.z, 7.6f, 7.4f, 9.0f, 3, 8, Color(0xFF54473E), Color(0xFF6B5C52), yawRad)
                val tuft = pt(0f, 27.5f + bob - grazeDip, 15.5f)
                scene.addEllipsoid3D(tuft.x, tuft.y, tuft.z, 5.8f, 4.2f, 5.8f, 2, 6, woolLight)
                for (ex in listOf(-4.5f, 4.5f)) {
                    val eyeP = pt(ex, 22.4f + bob - grazeDip, 24.4f)
                    scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.3f, 1.4f, 1.1f, 2, 5, Color(0xFF1A1614))
                }
                scene.addOrientedLimb(pt(-6.5f, 22.5f + bob - grazeDip, 16f), pt(-12.5f, 18f + bob - grazeDip, 15f), 2.5f, 1.5f, 5, Color(0xFF473B33))
                scene.addOrientedLimb(pt(6.5f, 22.5f + bob - grazeDip, 16f), pt(12.5f, 18f + bob - grazeDip, 15f), 2.5f, 1.5f, 5, Color(0xFF473B33))
            }
        }

        // Ready-to-harvest 3D product indicator bobbing cleanly above animal!
        if (animal.hasProduct) {
            val bubblePos = cam.project(x, y + 40f + sin(time * 5f + x) * 3.5f, z)
            if (bubblePos != null) {
                val bs = bubblePos.perspScale
                scene.addCustom(bubblePos.depth - 10f) {
                    drawCircle(Color(0xEEFFFDF5), 11f * bs, Offset(bubblePos.sx, bubblePos.sy))
                    drawCircle(Color(0xFFE7A92E), 11f * bs, Offset(bubblePos.sx, bubblePos.sy), style = Stroke((2f * bs).coerceAtLeast(1f)))
                    val pCol = when (animal.type) {
                        AnimalType.CHICKEN -> Color(0xFFFFEAB0)
                        AnimalType.COW -> Color(0xFFD6EEFF)
                        AnimalType.PIG -> Color(0xFF7D5A44)
                        AnimalType.SHEEP -> Color(0xFFEDE4D3)
                    }
                    drawCircle(pCol, 5.2f * bs, Offset(bubblePos.sx, bubblePos.sy))
                }
            }
        }
    }

    /**
     * True-3D Loyal Farm Dog Companion with wagging tail, red scarf collar, and bouncy gait!
     */
    fun addPetDog3D(
        scene: Scene3DCollector,
        x: Float,
        gy: Float,
        z: Float,
        vx: Float,
        vy: Float,
        facingLeft: Boolean,
        walkPhase: Float,
        hopZ: Float,
        time: Float
    ) {
        val y = gy + hopZ
        val yawRad = if (hypot(vx, vy) > 4f) {
            atan2(vx, vy)
        } else if (facingLeft) {
            (-PI * 0.5).toFloat()
        } else {
            (PI * 0.5).toFloat()
        }
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        fun pt(lx: Float, ly: Float, lz: Float) = Vec3(
            x + lx * cosY + lz * sinY,
            y + ly,
            z - lx * sinY + lz * cosY
        )

        val bob = abs(sin(walkPhase)) * 2.4f
        val step = sin(walkPhase) * 5.2f
        val coatMain = Color(0xFFD98E3A)
        val coatChest = Color(0xFFFFF0D4)

        scene.addDisk3D(x, gy + 0.5f, z, 13f, 16f, 9, Color(0x36000000), unlit = true, depthBias = 92f)

        for ((lx, lz, sDir) in listOf(Triple(-4.8f, 7.5f, 1f), Triple(4.8f, 7.5f, -1f), Triple(-4.8f, -7.5f, -1f), Triple(4.8f, -7.5f, 1f))) {
            scene.addOrientedLimb(pt(lx, 8.5f + bob, lz), pt(lx, 0.5f, lz + step * sDir), 2.2f, 1.8f, 5, coatMain, coatChest)
        }

        // Body & fluffy cream chest
        val body = pt(0f, 12.8f + bob, -1f)
        scene.addEllipsoid3D(body.x, body.y, body.z, 7.8f, 7.2f, 13.5f, 3, 8, Color(0xFFB87028), coatMain, yawRad)
        val chest = pt(0f, 13f + bob, 7f)
        scene.addEllipsoid3D(chest.x, chest.y, chest.z, 6.2f, 6.0f, 5.8f, 2, 6, coatChest)

        // Cheerful red scarf collar + gold name tag
        val collar = pt(0f, 16.5f + bob, 9.5f)
        scene.addEllipsoid3D(collar.x, collar.y, collar.z, 6.5f, 3.2f, 5.8f, 2, 6, Color(0xFFD93E36))
        val tag = pt(0f, 13.8f + bob, 13.2f)
        scene.addEllipsoid3D(tag.x, tag.y, tag.z, 1.6f, 1.8f, 1.0f, 2, 5, Color(0xFFF2C94C))

        // Wagging curved tail!
        val wag = sin(time * 12f) * 6.5f
        scene.addOrientedLimb(pt(0f, 15.5f + bob, -13f), pt(wag, 23f + bob, -18f), 2.3f, 1.5f, 5, coatMain, coatChest)

        // Head, glossy eyes, snout & perky pointed ears
        val head = pt(0f, 21f + bob, 11.5f)
        scene.addEllipsoid3D(head.x, head.y, head.z, 7.2f, 6.8f, 7.6f, 3, 8, coatMain, coatChest, yawRad)
        for (ex in listOf(-3.8f, 3.8f)) {
            val eyeP = pt(ex, 22.5f + bob, 17.5f)
            scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.3f, 1.5f, 1.1f, 2, 5, Color(0xFF1E1A18))
        }
        val snout = pt(0f, 19.2f + bob, 18.2f)
        scene.addEllipsoid3D(snout.x, snout.y, snout.z, 3.6f, 2.8f, 4.2f, 2, 6, coatChest)
        val nose = pt(0f, 20.4f + bob, 22f)
        scene.addEllipsoid3D(nose.x, nose.y, nose.z, 1.6f, 1.3f, 1.4f, 2, 5, Color(0xFF231F20))
        scene.addOrientedLimb(pt(-4.8f, 25f + bob, 10f), pt(-7.2f, 31.5f + bob, 10.5f), 2.8f, 0.8f, 5, Color(0xFFB87028))
        scene.addOrientedLimb(pt(4.8f, 25f + bob, 10f), pt(7.2f, 31.5f + bob, 10.5f), 2.8f, 0.8f, 5, Color(0xFFB87028))
    }
}
