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

        // Adaptive high-detail mesh LOD so close characters look ultra-smooth while far villagers stay fast!
        val distApprox = hypot(wx - cam.target.x, wz - cam.target.z)
        val isClose = distApprox < 720f && !scene.isLowRam
        val segs = if (isClose) 13 else if (distApprox < 680f) 11 else 7
        val latBands = if (isClose) 7 else if (distApprox < 680f) 5 else 4

        // Soft 3D contact shadow on ground
        scene.addDisk3D(wx, gy + 0.6f, wz, 16.0f * sc, 13.8f * sc, 10, Color(0x3B000000), unlit = true, depthBias = 92f)

        val walkAmt = if (abs(walkPhase) > 0.001f) 1f else 0f
        val strideZ = sin(walkPhase) * 7.2f * walkAmt
        val strideLiftL = max(0f, sin(walkPhase) * 2.8f) * walkAmt
        val strideLiftR = max(0f, -sin(walkPhase) * 2.8f) * walkAmt
        val bobY = abs(sin(walkPhase)) * 1.5f
        val swayWind = sin(time * 3.4f + wx * 0.02f) * (1.2f + windStrength * 2.4f)
        val breath = sin(time * 2.2f + wx * 0.04f) * 0.35f

        val bootCol = Color(0xFF6B3F22)
        val bootTop = Color(0xFF945D36)
        val soleCol = Color(0xFF3E2414)
        val shirtCol = Color(0xFFFFFBF2)
        val pantCol = lerp(outfitColor, Color(0xFF263547), 0.14f)

        // 1. Articulated 3D Legs & Two-Tone Boots / Cute Mary-Jane Shoes with White Socks
        val hipL = pt(-5.0f, 16.5f + bobY, 0f)
        val hipR = pt(5.0f, 16.5f + bobY, 0f)
        val ankleL = pt(-5.0f, 4.0f + strideLiftL, strideZ)
        val ankleR = pt(5.0f, 4.0f + strideLiftR, -strideZ)
        val legCol = if (gender == Gender.BOY) pantCol else lerp(skinTone, Color(0xFFFAF2E4), 0.18f)

        scene.addOrientedLimb(hipL, ankleL, 4.2f * sc, 3.4f * sc, 7, legCol, legCol)
        scene.addOrientedLimb(hipR, ankleR, 4.2f * sc, 3.4f * sc, 7, legCol, legCol)

        val shoeCol = if (gender == Gender.BOY) bootCol else lerp(bootCol, Color(0xFF7D3428), 0.35f)
        val sockCol = Color(0xFFFFFCF5)
        for ((lx, lift, sz) in listOf(Triple(-5.0f, strideLiftL, strideZ), Triple(5.0f, strideLiftR, -strideZ))) {
            if (gender == Gender.GIRL) {
                // Crisp folded white ankle sock cuff
                val sockP = pt(lx, 5.8f + lift, sz + 0.3f)
                scene.addCylinder(sockP.x, sockP.y, sockP.z, 3.8f * sc, 4.2f * sc, 3.8f * sc, 8, sockCol, sockCol, stroke = null)
            } else {
                // Rolled leather boot cuff
                val cuffP = pt(lx, 6.2f + lift, sz + 0.4f)
                scene.addCylinder(cuffP.x, cuffP.y, cuffP.z, 4.1f * sc, 4.4f * sc, 3.2f * sc, 8, bootTop, bootTop, stroke = null)
            }
            // Dark sole rim + smooth rounded shoe dome toe cap
            val soleP = pt(lx, 1.4f + lift, sz + 1.8f)
            scene.addEllipsoid3D(soleP.x, soleP.y, soleP.z, 4.1f * sc, 1.6f * sc, 5.8f * sc, 2, 7, soleCol, soleCol, yawRad)
            val toeP = pt(lx, 3.3f + lift, sz + 2.1f)
            scene.addEllipsoid3D(toeP.x, toeP.y, toeP.z, 3.9f * sc, 3.2f * sc, 5.5f * sc, 3, 8, shoeCol, lerp(shoeCol, Color.White, 0.16f), yawRad, specular = 0.25f)
        }

        // 2. Volumetric 3D Torso & Outfit (Tailored Overalls + Rear Satchel vs Flared Ruffle Apron Dress!)
        if (gender == Gender.BOY) {
            val shirtCenter = pt(0f, 27.6f + bobY + breath, 0f)
            scene.addEllipsoid3D(shirtCenter.x, shirtCenter.y, shirtCenter.z, 11.6f * sc, 9.6f * sc, 8.4f * sc, 4, segs, shirtCol, Color.White, yawRad)
            // Soft scarf/kerchief collar accent
            val collar = pt(0f, 35.4f + bobY + breath, 1.2f)
            scene.addCylinder(collar.x, collar.y, collar.z, 6.6f * sc, 5.4f * sc, 2.8f * sc, 9, lerp(accentColor, Color.White, 0.18f), null, stroke = null)
            val hipBox = pt(0f, 21.0f + bobY, 0f)
            scene.addOrientedBox(hipBox.x, hipBox.y, hipBox.z, 21.0f * sc, 11.2f * sc, 14.8f * sc, yawRad, outfitColor, lerp(outfitColor, Color.White, 0.12f))
            // Overalls front bib + stitched chest pocket + back straps + brass buttons!
            val bib = pt(0f, 28.6f + bobY + breath, 7.2f)
            scene.addOrientedBox(bib.x, bib.y, bib.z, 13.2f * sc, 8.8f * sc, 3.0f * sc, yawRad, outfitColor, outfitColor)
            val pocket = pt(0f, 27.2f + bobY + breath, 8.9f)
            scene.addOrientedBox(pocket.x, pocket.y, pocket.z, 7.0f * sc, 4.4f * sc, 1.1f * sc, yawRad, lerp(outfitColor, Color.Black, 0.15f), outfitColor)
            val strapL = pt(-5.0f, 30.8f + bobY + breath, 0f)
            val strapR = pt(5.0f, 30.8f + bobY + breath, 0f)
            scene.addOrientedBox(strapL.x, strapL.y, strapL.z, 3.2f * sc, 8.2f * sc, 15.6f * sc, yawRad, outfitColor, outfitColor)
            scene.addOrientedBox(strapR.x, strapR.y, strapR.z, 3.2f * sc, 8.2f * sc, 15.6f * sc, yawRad, outfitColor, outfitColor)
            val btnL = pt(-5.0f, 29.8f + bobY + breath, 8.9f)
            val btnR = pt(5.0f, 29.8f + bobY + breath, 8.9f)
            scene.addEllipsoid3D(btnL.x, btnL.y, btnL.z, 1.6f * sc, 1.6f * sc, 1.1f * sc, 2, 6, Color(0xFFF2C94C), specular = 0.85f)
            scene.addEllipsoid3D(btnR.x, btnR.y, btnR.z, 1.6f * sc, 1.6f * sc, 1.1f * sc, 2, 6, Color(0xFFF2C94C), specular = 0.85f)
            // Charming cozy leather explorer backpack on the back!
            val pack = pt(0f, 26.8f + bobY + breath, -9.8f)
            scene.addEllipsoid3D(pack.x, pack.y, pack.z, 8.4f * sc, 7.6f * sc, 4.6f * sc, 3, 8, Color(0xFF8C532A), Color(0xFFB37444), yawRad, specular = 0.18f)
            val packFlap = pt(0f, 30.2f + bobY + breath, -11.6f)
            scene.addEllipsoid3D(packFlap.x, packFlap.y, packFlap.z, 6.2f * sc, 3.4f * sc, 2.8f * sc, 2, 6, Color(0xFF6B3D1C), Color(0xFF8C532A), yawRad)
            val buckle = pt(0f, 27.6f + bobY + breath, -14.1f)
            scene.addEllipsoid3D(buckle.x, buckle.y, buckle.z, 1.6f * sc, 1.6f * sc, 1.0f * sc, 2, 5, Color(0xFFF5C842), specular = 0.85f)
        } else {
            val blouseCenter = pt(0f, 30.2f + bobY + breath, 0f)
            scene.addEllipsoid3D(blouseCenter.x, blouseCenter.y, blouseCenter.z, 10.8f * sc, 7.8f * sc, 7.8f * sc, 4, segs, shirtCol, Color.White, yawRad)
            // Sweetheart collar + charming tiny chest bow brooch!
            val collar = pt(0f, 35.6f + bobY + breath, 1.2f)
            scene.addCylinder(collar.x, collar.y, collar.z, 6.6f * sc, 5.2f * sc, 2.4f * sc, 9, Color(0xFFFFFAF0), null, stroke = null)
            val brooch = pt(0f, 33.4f + bobY + breath, 7.6f)
            scene.addEllipsoid3D(brooch.x, brooch.y, brooch.z, 2.4f * sc, 1.5f * sc, 1.4f * sc, 2, 5, accentColor, lerp(accentColor, Color.White, 0.25f))
            // Layered flared skirt + delicate cream scalloped hem ruffle!
            val skirtRuffle = pt(0f, 10.0f + bobY, 0f)
            scene.addCylinder(skirtRuffle.x, skirtRuffle.y, skirtRuffle.z, 17.6f * sc, 14.8f * sc, 3.8f * sc, segs + 1, Color(0xFFFFFAF0), Color(0xFFFFFAF0), stroke = null)
            val skirtCenter = pt(0f, 12.6f + bobY, 0f)
            scene.addCylinder(skirtCenter.x, skirtCenter.y, skirtCenter.z, 16.4f * sc, 10.4f * sc, 13.8f * sc, segs + 1, outfitColor, lerp(outfitColor, Color.White, 0.12f), stroke = Color(0x2020120A))
            // Front crisp apron + pocket + waist sash belt + fuller swaying back ribbon bow!
            val apron = pt(0f, 19.4f + bobY, 9.6f)
            scene.addOrientedBox(apron.x, apron.y, apron.z, 12.8f * sc, 12.4f * sc, 4.0f * sc, yawRad, Color(0xFFFFFAF0), Color.White)
            val apronPocket = pt(0f, 17.2f + bobY, 11.7f)
            scene.addOrientedBox(apronPocket.x, apronPocket.y, apronPocket.z, 7.0f * sc, 4.2f * sc, 1.0f * sc, yawRad, lerp(accentColor, Color.White, 0.52f), Color.White)
            val belt = pt(0f, 25.8f + bobY, 0f)
            scene.addCylinder(belt.x, belt.y, belt.z, 11.2f * sc, 11.2f * sc, 3.0f * sc, segs, accentColor, accentColor, stroke = null)
            val backBow = pt(0f, 26.8f + bobY, -11.4f)
            scene.addEllipsoid3D(backBow.x, backBow.y, backBow.z, 2.8f * sc, 2.4f * sc, 2.4f * sc, 2, 5, accentColor)
            scene.addOrientedLimb(backBow, pt(-5.8f + swayWind * 0.35f, 20.4f + bobY, -15.4f), 2.8f * sc, 1.4f * sc, 5, accentColor)
            scene.addOrientedLimb(backBow, pt(5.8f + swayWind * 0.35f, 20.6f + bobY, -15.4f), 2.8f * sc, 1.4f * sc, 5, accentColor)
            scene.addOrientedBox(backBow.x, backBow.y + 0.4f * sc, backBow.z, 9.2f * sc, 4.6f * sc, 2.8f * sc, yawRad, accentColor, lerp(accentColor, Color.White, 0.18f))
        }

        // Delicate 3D Neck bridging torso & head seamlessly!
        val neckBot = pt(0f, 34.4f + bobY + breath, 0f)
        val neckTop = pt(0f, 40.2f + bobY + breath, 0f)
        scene.addOrientedLimb(neckBot, neckTop, 4.8f * sc, 4.4f * sc, 8, lerp(skinTone, Color(0xFFB87F66), 0.12f), skinTone)

        // 3. Soft Puff Shoulders, Articulated 3D Swinging Arms, Hands & Equipped 3D Tool
        val shoulderL = pt(-12.4f, 32.8f + bobY + breath, 0f)
        val shoulderR = pt(12.4f, 32.8f + bobY + breath, 0f)
        val puffR = if (gender == Gender.GIRL) 4.8f else 4.2f
        scene.addEllipsoid3D(shoulderL.x, shoulderL.y, shoulderL.z, puffR * sc, puffR * 0.92f * sc, puffR * sc, 3, 7, shirtCol, Color.White)
        scene.addEllipsoid3D(shoulderR.x, shoulderR.y, shoulderR.z, puffR * sc, puffR * 0.92f * sc, puffR * sc, 3, 7, shirtCol, Color.White)

        val handL = pt(-14.2f, 21.8f + bobY + breath, -strideZ * 0.9f)
        val swingSin = if (toolSwingProgress > 0f) sin(toolSwingProgress * PI.toFloat()) else 0f
        val handRY = 21.8f + bobY + breath + swingSin * 11f
        val handRZ = strideZ * 0.9f + swingSin * 11f
        val handR = pt(14.2f, handRY, handRZ)

        val armSleeveCol = if (gender == Gender.GIRL) lerp(shirtCol, skinTone, 0.08f) else shirtCol
        scene.addOrientedLimb(shoulderL, handL, 3.6f * sc, 2.9f * sc, 7, armSleeveCol, armSleeveCol)
        scene.addOrientedLimb(shoulderR, handR, 3.6f * sc, 2.9f * sc, 7, armSleeveCol, armSleeveCol)
        scene.addEllipsoid3D(handL.x, handL.y, handL.z, 3.4f * sc, 3.4f * sc, 3.4f * sc, 3, 7, skinTone, lerp(skinTone, Color.White, 0.1f))
        scene.addEllipsoid3D(handR.x, handR.y, handR.z, 3.4f * sc, 3.4f * sc, 3.4f * sc, 3, 7, skinTone, lerp(skinTone, Color.White, 0.1f))

        if (equippedTool != null && equippedTool != ToolType.HAND) {
            addEquippedTool3D(scene, handR, yawRad, equippedTool, swingSin, sc)
        }

        // 4. Sculpted True-3D Chibi-Anime Head, Soft Cheeks, Ears & Button Nose
        val headCy = 49.4f + bobY + breath * 0.8f
        val headPos = pt(0f, headCy, 0f)
        scene.addEllipsoid3D(headPos.x, headPos.y, headPos.z, 16.8f * sc, 15.8f * sc, 16.0f * sc, latBands, segs, lerp(skinTone, Color(0xFFD69A80), 0.08f), lerp(skinTone, Color.White, 0.10f), yawRad)

        val earL = pt(-16.0f, headCy - 1.2f, 0f)
        val earR = pt(16.0f, headCy - 1.2f, 0f)
        scene.addEllipsoid3D(earL.x, earL.y, earL.z, 3.0f * sc, 4.1f * sc, 2.8f * sc, 2, 6, skinTone)
        scene.addEllipsoid3D(earR.x, earR.y, earR.z, 3.0f * sc, 4.1f * sc, 2.8f * sc, 2, 6, skinTone)

        val nose = pt(0f, headCy - 2.3f, 16.2f)
        scene.addEllipsoid3D(nose.x, nose.y, nose.z, 2.0f * sc, 1.7f * sc, 2.1f * sc, 2, 6, lerp(skinTone, Color(0xFFE08C76), 0.28f))

        // 5. Lush Layered 3D Hair Crown with Glossy Highlight Arc, Back Shell & Side Locks
        val crownPos = pt(0f, headCy + 2.4f, -0.8f)
        val hairHi = lerp(hairColor, Color.White, 0.24f)
        scene.addSmoothDome3D(crownPos.x, crownPos.y, crownPos.z, 17.8f * sc, 16.0f * sc, 17.4f * sc, 3, segs, hairColor, hairHi, specular = 0.28f)
        val backHair = pt(0f, headCy - 1.8f, -5.8f)
        scene.addEllipsoid3D(backHair.x, backHair.y, backHair.z, 17.0f * sc, 14.2f * sc, 11.6f * sc, 3, segs, lerp(hairColor, Color.Black, 0.08f), hairColor, yawRad, specular = 0.16f)
        // Curved cheek-framing side locks
        scene.addOrientedLimb(pt(-15.0f, headCy + 2.5f, 4.8f), pt(-14.6f, headCy - 9.8f, 6.2f), 3.6f * sc, 1.9f * sc, 6, hairColor)
        scene.addOrientedLimb(pt(15.0f, headCy + 2.5f, 4.8f), pt(14.6f, headCy - 9.8f, 6.2f), 3.6f * sc, 1.9f * sc, 6, hairColor)

        // Subtle anime hair angel-ring gloss band on front-top crown!
        if (isClose) {
            val hlL = pt(-7.0f, headCy + 11.6f, 11.4f)
            val hlR = pt(7.0f, headCy + 11.6f, 11.4f)
            scene.addEllipsoid3D(hlL.x, hlL.y, hlL.z, 4.2f * sc, 1.3f * sc, 1.8f * sc, 2, 5, hairHi, Color.White.copy(alpha = 0.65f), yawRad = yawRad + 0.2f)
            scene.addEllipsoid3D(hlR.x, hlR.y, hlR.z, 4.2f * sc, 1.3f * sc, 1.8f * sc, 2, 5, hairHi, Color.White.copy(alpha = 0.65f), yawRad = yawRad - 0.2f)
        }

        addHairStyle3D(scene, ::pt, headCy, gender, hairStyle, hairColor, accentColor, swayWind, bobY, yawRad, sc)

        // 6. True-3D Headgear (Straw Hat, Adventurer Bandana, Floral Ribbon)
        addHeadgear3D(scene, ::pt, headCy, hatStyle, accentColor, swayWind, yawRad, segs, sc)

        // 7. Expressive Layered Anime Eyes, Eyebrows, Blinks, Rosy Blush, Heart Pupils & Cute Mouth!
        val faceForward = Vec3(sinY, 0f, cosY)
        val toCam = (cam.eyePos - headPos).normalized()
        if (faceForward.dot(toCam) > 0.06f) {
            val eyeLProj = cam.project(pt(-5.9f, headCy + 0.3f, 15.6f))
            val eyeRProj = cam.project(pt(5.9f, headCy + 0.3f, 15.6f))
            val browLProj = cam.project(pt(-5.9f, headCy + 6.4f, 14.8f))
            val browRProj = cam.project(pt(5.9f, headCy + 6.4f, 14.8f))
            val mouthProj = cam.project(pt(0f, headCy - 6.6f, 15.6f))
            val cheekLProj = cam.project(pt(-10.4f, headCy - 3.6f, 13.7f))
            val cheekRProj = cam.project(pt(10.4f, headCy - 3.6f, 13.7f))
            val headProj = cam.project(headPos)
            if (headProj != null) {
                val closestFace = listOfNotNull(eyeLProj?.depth, eyeRProj?.depth, mouthProj?.depth).minOrNull() ?: (headProj.depth - 15f * sc)
                val faceDepth = closestFace - 2.6f * sc
                val outline = Color(0xFF301C12)
                val irisTint = lerp(outfitColor, Color(0xFF6B4226), 0.45f)
                val browCol = lerp(hairColor, Color(0xFF2B1B12), 0.35f)
                scene.addCustom(faceDepth) {
                    val blushAlpha = if (expression == NpcExpression.LOVE || expression == NpcExpression.HAPPY) 0.78f else 0.48f
                    for (cp in listOfNotNull(cheekLProj, cheekRProj)) {
                        val cs = cp.perspScale * sc
                        drawOval(Color(0xFFF57E97).copy(alpha = blushAlpha), Offset(cp.sx - 3.9f * cs, cp.sy - 2.1f * cs), Size(7.8f * cs, 4.2f * cs))
                        drawCircle(Color.White.copy(alpha = blushAlpha * 0.55f), (0.9f * cs).coerceAtLeast(0.5f), Offset(cp.sx - 1.2f * cs, cp.sy - 0.6f * cs))
                    }
                    // Expressive delicate eyebrow arcs
                    val browYOff = if (expression == NpcExpression.SURPRISED) -2.2f else 0f
                    for (bp in listOfNotNull(browLProj, browRProj)) {
                        val bs = bp.perspScale * sc
                        drawArc(
                            browCol, 195f, 150f, false,
                            Offset(bp.sx - 3.2f * bs, bp.sy + browYOff * bs - 1.6f * bs),
                            Size(6.4f * bs, 3.2f * bs),
                            style = Stroke((1.4f * bs).coerceAtLeast(0.8f), cap = StrokeCap.Round)
                        )
                    }
                    for ((idx, ep) in listOfNotNull(eyeLProj, eyeRProj).withIndex()) {
                        val es = ep.perspScale * sc
                        when {
                            isBlinking -> drawLine(outline, Offset(ep.sx - 3.4f * es, ep.sy), Offset(ep.sx + 3.4f * es, ep.sy), strokeWidth = (2.1f * es).coerceAtLeast(1f), cap = StrokeCap.Round)
                            expression == NpcExpression.HAPPY -> {
                                drawArc(outline, 190f, 160f, false, Offset(ep.sx - 3.5f * es, ep.sy - 2.6f * es), Size(7.0f * es, 5.2f * es), style = Stroke((2.3f * es).coerceAtLeast(1f), cap = StrokeCap.Round))
                            }
                            expression == NpcExpression.LOVE -> {
                                // Adorable sparkling ruby-pink heart eyes!
                                val heartCol = Color(0xFFEC407A)
                                drawCircle(heartCol, (2.2f * es).coerceAtLeast(1f), Offset(ep.sx - 1.5f * es, ep.sy - 1.2f * es))
                                drawCircle(heartCol, (2.2f * es).coerceAtLeast(1f), Offset(ep.sx + 1.5f * es, ep.sy - 1.2f * es))
                                drawOval(heartCol, Offset(ep.sx - 2.5f * es, ep.sy - 0.8f * es), Size(5.0f * es, 4.0f * es))
                                drawCircle(Color.White, (1.1f * es).coerceAtLeast(0.6f), Offset(ep.sx - 1.0f * es, ep.sy - 1.6f * es))
                            }
                            else -> {
                                // Crisp anime sclera + rich dark upper pupil + colorful lower iris crescent + dual pearly catchlights + winged lashes!
                                drawOval(Color(0xFFFFFDF9), Offset(ep.sx - 3.6f * es, ep.sy - 4.4f * es), Size(7.2f * es, 8.6f * es))
                                drawOval(Color(0xFF231610), Offset(ep.sx - 2.8f * es, ep.sy - 4.0f * es), Size(5.6f * es, 7.8f * es))
                                // Glowing lower iris tint crescent
                                drawArc(irisTint, 15f, 150f, false, Offset(ep.sx - 2.2f * es, ep.sy - 1.0f * es), Size(4.4f * es, 4.0f * es), style = Stroke((1.8f * es).coerceAtLeast(0.8f), cap = StrokeCap.Round))
                                // Pearly dual specular catchlights
                                drawCircle(Color.White, (1.75f * es).coerceAtLeast(0.9f), Offset(ep.sx - 1.0f * es, ep.sy - 1.8f * es))
                                drawCircle(Color(0xE6FFFFFF), (0.95f * es).coerceAtLeast(0.55f), Offset(ep.sx + 1.1f * es, ep.sy + 1.4f * es))
                                // Crisp upper eyelid contour (+ winged outer lashes for girls!)
                                drawArc(
                                    outline, 190f, 160f, false,
                                    Offset(ep.sx - 3.8f * es, ep.sy - 4.6f * es),
                                    Size(7.6f * es, 4.6f * es),
                                    style = Stroke((1.8f * es).coerceAtLeast(0.9f), cap = StrokeCap.Round)
                                )
                                if (gender == Gender.GIRL) {
                                    val dir = if (idx == 0) -1f else 1f
                                    drawLine(
                                        outline,
                                        Offset(ep.sx + dir * 3.1f * es, ep.sy - 2.4f * es),
                                        Offset(ep.sx + dir * 4.9f * es, ep.sy - 3.8f * es),
                                        strokeWidth = (1.5f * es).coerceAtLeast(0.8f),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                    if (mouthProj != null) {
                        val ms = mouthProj.perspScale * sc
                        when (expression) {
                            NpcExpression.SURPRISED -> drawOval(Color(0xFFB54854), Offset(mouthProj.sx - 2.1f * ms, mouthProj.sy - 2.4f * ms), Size(4.2f * ms, 4.8f * ms))
                            NpcExpression.HAPPY, NpcExpression.LOVE -> {
                                drawArc(Color(0xFFD64B5E), 8f, 164f, true, Offset(mouthProj.sx - 4.0f * ms, mouthProj.sy - 1.9f * ms), Size(8.0f * ms, 5.4f * ms))
                                drawArc(Color(0xFFFFB2C2), 25f, 130f, true, Offset(mouthProj.sx - 2.4f * ms, mouthProj.sy + 0.4f * ms), Size(4.8f * ms, 2.8f * ms))
                            }
                            NpcExpression.NEUTRAL -> drawArc(Color(0xFF9C4D42), 18f, 144f, false, Offset(mouthProj.sx - 3.0f * ms, mouthProj.sy - 1.4f * ms), Size(6.0f * ms, 3.6f * ms), style = Stroke((1.65f * ms).coerceAtLeast(0.9f), cap = StrokeCap.Round))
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
        val hairLight = lerp(hairColor, Color.White, 0.20f)
        if (gender == Gender.BOY) {
            when (hairStyle) {
                0 -> { // Classic sculpted Harvest Moon front bangs + playful ahoge curl
                    for (dx in listOf(-8.5f, -2.5f, 3.5f, 9.5f)) {
                        scene.addOrientedLimb(pt(dx, headCy + 11.4f, 12.2f), pt(dx * 0.90f, headCy + 3.0f, 16.0f), 3.6f * sc, 1.1f * sc, 5, hairColor, hairLight)
                    }
                    scene.addOrientedLimb(pt(0.5f, headCy + 16.5f, 2.5f), pt(3.2f + swayWind * 0.5f, headCy + 23.0f, 4.5f), 2.2f * sc, 0.7f * sc, 5, hairLight)
                }
                1 -> { // Spiky cheerful layered crop
                    for (dx in listOf(-10f, -3f, 4f, 11f)) {
                        scene.addOrientedLimb(pt(dx, headCy + 12f, 6f), pt(dx * 1.12f + swayWind * 0.4f, headCy + 22.5f, 8.2f), 4.0f * sc, 0.95f * sc, 5, hairColor, hairLight)
                    }
                    for (dx in listOf(-6.5f, 0.5f, 7.2f)) {
                        scene.addOrientedLimb(pt(dx, headCy + 10.5f, 11.8f), pt(dx * 0.92f, headCy + 4.4f, 15.6f), 2.8f * sc, 0.9f * sc, 5, hairColor)
                    }
                }
                2 -> { // Neat side-part sweep with silky volume
                    val pL = pt(-5.2f, headCy + 11.2f, 10.6f)
                    val pR = pt(7.2f, headCy + 11.0f, 11.4f)
                    scene.addEllipsoid3D(pL.x, pL.y, pL.z, 9.8f * sc, 5.0f * sc, 5.6f * sc, 2, 6, hairColor, hairLight, yawRad = yawRad)
                    scene.addEllipsoid3D(pR.x, pR.y, pR.z, 7.6f * sc, 4.6f * sc, 5.2f * sc, 2, 6, hairColor, hairLight, yawRad = yawRad)
                    scene.addOrientedLimb(pt(-2.5f, headCy + 12.2f, 12.8f), pt(5.8f, headCy + 5.6f, 15.4f), 2.8f * sc, 1.0f * sc, 5, hairLight)
                }
                else -> { // Bouncy 3D ponytail at back with swaying ribbon
                    val tie = pt(0f, headCy + 1.2f, -16.8f)
                    scene.addEllipsoid3D(tie.x, tie.y, tie.z, 3.2f * sc, 3.2f * sc, 3.2f * sc, 2, 6, accentColor, lerp(accentColor, Color.White, 0.25f))
                    val tailEnd = pt(swayWind * 0.65f, headCy - 13.5f + bobY * 0.5f, -21.2f)
                    scene.addOrientedLimb(tie, tailEnd, 5.2f * sc, 2.6f * sc, 6, hairColor, hairLight)
                    scene.addEllipsoid3D(tailEnd.x, tailEnd.y, tailEnd.z, 3.4f * sc, 4.2f * sc, 3.4f * sc, 2, 5, hairColor)
                }
            }
        } else {
            // Soft three-lock curved bangs framing Girl's eyes & cheeks
            val bL = pt(-6.6f, headCy + 9.2f, 12.8f)
            val bM = pt(0f, headCy + 10.0f, 13.6f)
            val bR = pt(6.6f, headCy + 9.2f, 12.8f)
            scene.addEllipsoid3D(bL.x, bL.y, bL.z, 6.8f * sc, 4.4f * sc, 4.8f * sc, 2, 6, hairColor, hairLight, yawRad = yawRad)
            scene.addEllipsoid3D(bM.x, bM.y, bM.z, 4.2f * sc, 3.8f * sc, 3.8f * sc, 2, 5, hairLight, yawRad = yawRad)
            scene.addEllipsoid3D(bR.x, bR.y, bR.z, 6.8f * sc, 4.4f * sc, 4.8f * sc, 2, 6, hairColor, hairLight, yawRad = yawRad)
            when (hairStyle) {
                0 -> { // Twin plump 3D braids + ribbon bow hair ties
                    scene.addOrientedLimb(pt(-15.5f, headCy - 1.5f, -3.8f), pt(-17.2f + swayWind * 0.4f, headCy - 24f, -4.6f), 4.7f * sc, 3.2f * sc, 6, hairColor, hairLight)
                    scene.addOrientedLimb(pt(15.5f, headCy - 1.5f, -3.8f), pt(17.2f + swayWind * 0.4f, headCy - 24f, -4.6f), 4.7f * sc, 3.2f * sc, 6, hairColor, hairLight)
                    for ((bx, dir) in listOf(-16.9f to -1f, 16.9f to 1f)) {
                        val tie = pt(bx + swayWind * 0.4f, headCy - 21.5f, -4.4f)
                        scene.addEllipsoid3D(tie.x, tie.y, tie.z, 3.4f * sc, 3.0f * sc, 3.2f * sc, 2, 6, accentColor, lerp(accentColor, Color.White, 0.25f))
                        val tip = pt(bx + dir * 0.8f + swayWind * 0.5f, headCy - 26.2f, -4.6f)
                        scene.addEllipsoid3D(tip.x, tip.y, tip.z, 3.0f * sc, 3.2f * sc, 2.8f * sc, 2, 5, hairColor)
                    }
                    // Tiny top ribbon bow accent
                    val bow = pt(-12.8f, headCy + 11.4f, 6.2f)
                    scene.addOrientedBox(bow.x, bow.y, bow.z, 6.8f * sc, 3.2f * sc, 2.4f * sc, yawRad + 0.35f, accentColor, lerp(accentColor, Color.White, 0.3f))
                }
                1 -> { // Cute rounded bob shells + side blossom clip
                    val bobL = pt(-15.8f, headCy - 4.2f, -0.8f)
                    val bobR = pt(15.8f, headCy - 4.2f, -0.8f)
                    scene.addEllipsoid3D(bobL.x, bobL.y, bobL.z, 5.0f * sc, 10.2f * sc, 8.6f * sc, 2, 6, hairColor, hairLight, yawRad = yawRad)
                    scene.addEllipsoid3D(bobR.x, bobR.y, bobR.z, 5.0f * sc, 10.2f * sc, 8.6f * sc, 2, 6, hairColor, hairLight, yawRad = yawRad)
                    val clip = pt(13.8f, headCy + 6.4f, 10.2f)
                    scene.addEllipsoid3D(clip.x, clip.y, clip.z, 2.8f * sc, 2.8f * sc, 2.0f * sc, 2, 5, Color.White)
                    scene.addEllipsoid3D(clip.x, clip.y, clip.z, 1.4f * sc, 1.4f * sc, 2.3f * sc, 2, 5, Color(0xFFF4C842))
                }
                2 -> { // Long silky layered back hair swaying gently in breeze
                    val flowTop = pt(0f, headCy - 5.5f, -12.4f)
                    val flowBot = pt(swayWind * 0.85f, headCy - 29.5f, -15.4f)
                    scene.addOrientedLimb(flowTop, flowBot, 14.8f * sc, 12.2f * sc, 7, hairColor, hairLight)
                    scene.addOrientedLimb(pt(-7.5f, headCy - 8f, -11.8f), pt(-8.5f + swayWind * 0.7f, headCy - 26f, -14.2f), 6.2f * sc, 4.2f * sc, 5, hairColor)
                    scene.addOrientedLimb(pt(7.5f, headCy - 8f, -11.8f), pt(8.5f + swayWind * 0.7f, headCy - 26f, -14.2f), 6.2f * sc, 4.2f * sc, 5, hairColor)
                }
                else -> { // Cute plump top hair bun wrapped with sweet ribbon bow
                    val bun = pt(0f, headCy + 19.6f, -2.2f)
                    scene.addEllipsoid3D(bun.x, bun.y, bun.z, 8.2f * sc, 7.6f * sc, 8.2f * sc, 3, 7, hairColor, hairLight)
                    val band = pt(0f, headCy + 14.6f, -2.0f)
                    scene.addCylinder(band.x, band.y, band.z, 7.2f * sc, 7.8f * sc, 2.6f * sc, 8, accentColor, accentColor, stroke = null)
                    val rib = pt(-5.2f, headCy + 15.8f, 3.6f)
                    scene.addOrientedBox(rib.x, rib.y, rib.z, 7.6f * sc, 3.4f * sc, 2.6f * sc, yawRad - 0.25f, accentColor, lerp(accentColor, Color.White, 0.25f))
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
            0 -> { // True-3D Harvest Moon Straw Hat (piped brim + dome crown + crimson ribbon + tucked daisy!)
                val brim = pt(0f, headCy + 11.2f, -0.5f)
                scene.addCylinder(brim.x, brim.y, brim.z, 26.2f * sc, 25.0f * sc, 2.2f * sc, segs + 2, Color(0xFFB88836), Color(0xFFEBC56E), stroke = Color(0x28543A10))
                scene.addCylinder(brim.x, brim.y + 1.8f * sc, brim.z, 24.8f * sc, 23.6f * sc, 1.8f * sc, segs + 2, Color(0xFFD9AE55), Color(0xFFF3D27E), stroke = null)
                scene.addCylinder(brim.x, brim.y + 3.0f * sc, brim.z, 16.6f * sc, 16.2f * sc, 4.4f * sc, segs, Color(0xFFC94236), Color(0xFFE05A4E), stroke = null)
                scene.addSmoothDome3D(brim.x, brim.y + 7.0f * sc, brim.z, 16.2f * sc, 11.8f * sc, 16.2f * sc, 3, segs, Color(0xFFEBC56E), Color(0xFFFFE6A3))
                // Charming tucked straw-hat daisy blossom on right side
                val dfx = 15.2f; val dfy = headCy + 16.0f; val dfz = 9.0f
                for (a in 0..4) {
                    val rad = a * (2f * PI.toFloat() / 5f)
                    val pp = pt(dfx + cos(rad) * 2.8f, dfy + sin(rad) * 2.8f, dfz + 0.8f)
                    scene.addEllipsoid3D(pp.x, pp.y, pp.z, 1.8f * sc, 1.8f * sc, 1.3f * sc, 2, 5, Color.White)
                }
                val dfc = pt(dfx, dfy, dfz + 1.4f)
                scene.addEllipsoid3D(dfc.x, dfc.y, dfc.z, 1.7f * sc, 1.7f * sc, 1.4f * sc, 2, 5, Color(0xFFF4C842))
                // Back crimson bow tails
                val knot = pt(0f, headCy + 14.2f, -16.8f)
                scene.addEllipsoid3D(knot.x, knot.y, knot.z, 2.8f * sc, 2.2f * sc, 2.2f * sc, 2, 5, Color(0xFFC94236))
                scene.addOrientedLimb(knot, pt(-4.8f + swayWind * 0.4f, headCy + 9.0f, -22.2f), 2.5f * sc, 1.3f * sc, 5, Color(0xFFC94236))
                scene.addOrientedLimb(knot, pt(4.8f + swayWind * 0.4f, headCy + 9.6f, -22.6f), 2.5f * sc, 1.3f * sc, 5, Color(0xFFB3322B))
            }
            1 -> { // 3D Red Adventurer Bandana with crisp white trim stripe & fluttering tails
                val band = pt(0f, headCy + 7.5f, -0.4f)
                scene.addCylinder(band.x, band.y, band.z, 17.8f * sc, 17.8f * sc, 5.4f * sc, segs, Color(0xFFC93E36), Color(0xFFE05248), stroke = null)
                scene.addCylinder(band.x, band.y + 4.2f * sc, band.z, 18.0f * sc, 18.0f * sc, 1.1f * sc, segs, Color(0xFFFFF8EC), Color(0xFFFFF8EC), stroke = null)
                val knot = pt(0f, headCy + 9.4f, -17.6f)
                scene.addEllipsoid3D(knot.x, knot.y, knot.z, 3.0f * sc, 2.5f * sc, 2.5f * sc, 2, 5, Color(0xFFC93E36))
                scene.addOrientedLimb(knot, pt(-4.0f + swayWind * 0.6f, headCy + 4.2f, -25.0f), 2.9f * sc, 1.4f * sc, 5, Color(0xFFC93E36))
                scene.addOrientedLimb(knot, pt(3.6f + swayWind * 0.6f, headCy + 6.0f, -25.8f), 2.7f * sc, 1.2f * sc, 5, Color(0xFFB3322B))
            }
            2 -> { // 3D Floral Ribbon Headband + Twin Blossoms & Emerald Leaf Sprigs
                val band = pt(0f, headCy + 7.8f, -0.2f)
                scene.addCylinder(band.x, band.y, band.z, 17.6f * sc, 17.6f * sc, 4.2f * sc, segs, accentColor, lerp(accentColor, Color.White, 0.25f), stroke = null)
                // Emerald leaf sprigs flanking blossom
                scene.addEllipsoid3D(pt(-16.2f, headCy + 8.0f, 6.2f).x, pt(-16.2f, headCy + 8.0f, 6.2f).y, pt(-16.2f, headCy + 8.0f, 6.2f).z, 3.4f * sc, 1.8f * sc, 1.6f * sc, 2, 5, Color(0xFF4CA84A), yawRad = yawRad + 0.4f)
                val fx = -14.8f; val fy = headCy + 10.6f; val fz = 8.4f
                for (a in 0..4) {
                    val rad = a * (2f * PI.toFloat() / 5f)
                    val pp = pt(fx + cos(rad) * 3.4f, fy + sin(rad) * 3.4f, fz + 1.2f)
                    scene.addEllipsoid3D(pp.x, pp.y, pp.z, 2.2f * sc, 2.2f * sc, 1.6f * sc, 2, 5, Color.White)
                }
                val fc = pt(fx, fy, fz + 2.1f)
                scene.addEllipsoid3D(fc.x, fc.y, fc.z, 2.1f * sc, 2.1f * sc, 1.6f * sc, 2, 5, Color(0xFFF4C842))
                // Companion blush rosebud blossom
                val rbp = pt(-11.2f, headCy + 13.0f, 11.4f)
                scene.addEllipsoid3D(rbp.x, rbp.y, rbp.z, 2.6f * sc, 2.4f * sc, 2.2f * sc, 2, 5, Color(0xFFFF8FAB), Color(0xFFFFD1DF))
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
                scene.addOrientedBox(blade.x, blade.y, blade.z, 9.5f * sc, 3.2f * sc, 6.2f * sc, yawRad, Color(0xFF8E9BA6), Color(0xFFC4D0DA), specular = 0.72f)
            }
            ToolType.WATERING_CAN -> {
                val canPos = handPos + dirVec(2f, -1f, 8f)
                scene.addOrientedBox(canPos.x, canPos.y, canPos.z, 11f * sc, 9.5f * sc, 12f * sc, yawRad, Color(0xFF4BA3D6), Color(0xFF80CEF7), specular = 0.65f)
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
                scene.addOrientedBox(tip.x, tip.y, tip.z, 12f * sc, 4.2f * sc, 5.2f * sc, yawRad, headCol, Color.White, specular = 0.78f)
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
        val isClose = hypot(cam.eyePos.x - x, cam.eyePos.z - z) < 620f && !scene.isLowRam

        when (animal.type) {
            AnimalType.CHICKEN -> {
                scene.addDisk3D(x, gy + 0.5f, z, 12.5f, 11f, 8, Color(0x36000000), unlit = true, depthBias = 92f)
                val sunDrop = if (animal.behavior == AnimalBehavior.SUNBATHING) -3.5f else 0f
                val peckDip = if (animal.behavior == AnimalBehavior.PECKING) abs(sin(time * 9f + x)) * 6f else 0f
                val featherCol = if (animal.wetness > 0.35f) Color(0xFFEBE4D5) else Color(0xFFFFFBF2)

                if (animal.behavior != AnimalBehavior.SUNBATHING) {
                    scene.addOrientedLimb(pt(-3.5f, 5.5f, 0f), pt(-3.5f, 0.5f, step * 0.6f), 1.4f, 1.2f, 5, Color(0xFFE89028))
                    scene.addOrientedLimb(pt(3.5f, 5.5f, 0f), pt(3.5f, 0.5f, -step * 0.6f), 1.4f, 1.2f, 5, Color(0xFFE89028))
                    scene.addEllipsoid3D(pt(-3.5f, 0.8f, step * 0.6f + 1.4f).x, gy + 0.8f, pt(-3.5f, 0.8f, step * 0.6f + 1.4f).z, 2.2f, 0.9f, 2.8f, 2, 5, Color(0xFFF2A428))
                    scene.addEllipsoid3D(pt(3.5f, 0.8f, -step * 0.6f + 1.4f).x, gy + 0.8f, pt(3.5f, 0.8f, -step * 0.6f + 1.4f).z, 2.2f, 0.9f, 2.8f, 2, 5, Color(0xFFF2A428))
                }
                val body = pt(0f, 11.5f + bob + sunDrop, -1f)
                scene.addEllipsoid3D(body.x, body.y, body.z, 9.8f, 9.0f, 12.8f, 4, 9, Color(0xFFECE2CC), featherCol, yawRad)
                val wingFlap = if (animal.behavior == AnimalBehavior.HUDDLING_SHELTER) sin(time * 12f) * 2.4f else sin(animal.walkPhase * 1.5f) * 1.8f
                val wingL = pt(-9.2f, 11.5f + bob + sunDrop + wingFlap, -1.5f)
                val wingR = pt(9.2f, 11.5f + bob + sunDrop + wingFlap, -1.5f)
                scene.addEllipsoid3D(wingL.x, wingL.y, wingL.z, 2.7f, 5.4f, 7.8f, 2, 6, Color(0xFFF2E6CE), featherCol, yawRad = yawRad)
                scene.addEllipsoid3D(wingR.x, wingR.y, wingR.z, 2.7f, 5.4f, 7.8f, 2, 6, Color(0xFFF2E6CE), featherCol, yawRad = yawRad)

                val head = pt(0f, 18.8f + bob + sunDrop - peckDip, 8.5f + peckDip * 0.4f)
                scene.addEllipsoid3D(head.x, head.y, head.z, 7.0f, 7.0f, 7.0f, 3, 8, featherCol, Color.White)
                // Scalloped multi-lobe crimson comb
                for ((czOff, ch) in listOf(-2.0f to 3.2f, 0.2f to 4.0f, 2.4f to 2.8f)) {
                    val comb = pt(0f, 25.4f + bob + sunDrop - peckDip + (ch - 3f) * 0.4f, 8.5f + czOff + peckDip * 0.4f)
                    scene.addEllipsoid3D(comb.x, comb.y, comb.z, 1.8f, ch, 2.0f, 2, 5, Color(0xFFE03F36))
                }
                // Chicken wattle + layered tail fan plumes + glossy eyes + rosy cheeks
                val wattle = pt(0f, 15.0f + bob + sunDrop - peckDip, 13.5f + peckDip * 0.4f)
                scene.addEllipsoid3D(wattle.x, wattle.y, wattle.z, 1.8f, 2.6f, 1.8f, 2, 5, Color(0xFFD93E36))
                for (tx in listOf(-2.2f, 0f, 2.2f)) {
                    scene.addOrientedLimb(pt(tx, 15f + bob + sunDrop, -12.2f), pt(tx * 1.4f, 23.5f + bob + sunDrop - abs(tx), -19.0f), 3.0f, 1.4f, 5, featherCol)
                }
                for (ex in listOf(-4.5f, 4.5f)) {
                    val eyeP = pt(ex, 20.0f + bob + sunDrop - peckDip, 12.8f + peckDip * 0.4f)
                    scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.3f, 1.5f, 1.2f, 2, 5, Color(0xFF1F1B18), specular = 0.85f)
                    if (isClose) {
                        val cp = cam.project(eyeP)
                        if (cp != null) {
                            val cs = cp.perspScale
                            scene.addCustom(cp.depth - 2.2f) {
                                drawCircle(Color.White, (0.9f * cs).coerceAtLeast(0.6f), Offset(cp.sx - 0.5f * cs, cp.sy - 0.6f * cs))
                                drawCircle(Color(0xAAF58CA2), (2.2f * cs).coerceAtLeast(1.0f), Offset(cp.sx + (if (ex < 0) -1.2f else 1.2f) * cs, cp.sy + 2.5f * cs))
                            }
                        }
                    }
                }
                scene.addOrientedLimb(pt(0f, 17.8f + bob + sunDrop - peckDip, 14f + peckDip * 0.4f), pt(0f, 16.6f + bob + sunDrop - peckDip, 19.8f + peckDip * 0.4f), 2.6f, 0.7f, 5, Color(0xFFF5AA2E))
            }

            AnimalType.COW -> {
                scene.addDisk3D(x, gy + 0.5f, z, 22f, 26f, 10, Color(0x38000000), unlit = true, depthBias = 92f)
                val headDip = when (animal.behavior) {
                    AnimalBehavior.GRAZING -> 9f + sin(time * 5f) * 2.2f
                    AnimalBehavior.DRINKING -> 11f + sin(time * 6f) * 2f
                    else -> 0f
                }
                for ((lx, lz, sDir) in listOf(Triple(-8.5f, 12f, 1f), Triple(8.5f, 12f, -1f), Triple(-8.5f, -12f, -1f), Triple(8.5f, -12f, 1f))) {
                    scene.addOrientedLimb(pt(lx, 12f + bob, lz), pt(lx, 2.2f, lz + step * sDir), 3.4f, 3.0f, 6, Color(0xFFF2ECE2))
                    scene.addCylinder(pt(lx, 0.4f, lz + step * sDir).x, gy + 0.4f, pt(lx, 0.4f, lz + step * sDir).z, 3.4f, 3.2f, 2.6f, 6, Color(0xFF3A3432), null, stroke = null)
                }
                val body = pt(0f, 20f + bob, -1f)
                scene.addEllipsoid3D(body.x, body.y, body.z, 14.8f, 13.8f, 24.4f, 4, 10, Color(0xFFEBE5DA), Color(0xFFFFFDF8), yawRad)
                val patch1 = pt(-7.5f, 27.5f + bob, 2f)
                val patch2 = pt(8.2f, 24.0f + bob, -8f)
                scene.addEllipsoid3D(patch1.x, patch1.y, patch1.z, 7.0f, 4.8f, 8.4f, 2, 6, Color(0xFF2E2A2B), yawRad = yawRad)
                scene.addEllipsoid3D(patch2.x, patch2.y, patch2.z, 6.4f, 5.4f, 7.0f, 2, 6, Color(0xFF2E2A2B), yawRad = yawRad)
                // Red leather collar & shining brass cowbell at neck
                val collar = pt(0f, 22.5f + bob - headDip * 0.4f, 15.5f)
                scene.addEllipsoid3D(collar.x, collar.y, collar.z, 9.8f, 5.2f, 4.2f, 2, 7, Color(0xFFC93E36))
                val bell = pt(0f, 15.8f + bob - headDip * 0.4f, 18.8f)
                scene.addCylinder(bell.x, bell.y, bell.z, 3.3f, 2.3f, 4.4f, 7, Color(0xFFF2C94C), Color(0xFFFFEE9C), specular = 0.9f)
                scene.addEllipsoid3D(bell.x, bell.y - 0.5f, bell.z, 1.4f, 1.4f, 1.4f, 2, 5, Color(0xFFC29224))
                // Swinging tail with fluffy dark tuft tip
                val tailSwing = sin(time * 4.5f + x) * 4.5f
                val tailTip = pt(tailSwing, 10f, -27.5f)
                scene.addOrientedLimb(pt(0f, 22f + bob, -23.5f), tailTip, 2.0f, 1.4f, 5, Color(0xFF473F3B))
                scene.addEllipsoid3D(tailTip.x, tailTip.y, tailTip.z, 2.6f, 3.4f, 2.6f, 2, 5, Color(0xFF2E2A2B))

                val head = pt(0f, 24.5f + bob - headDip, 21f)
                scene.addEllipsoid3D(head.x, head.y, head.z, 11.4f, 11.0f, 11.8f, 4, 8, Color(0xFFF5EFE6), Color(0xFFFFFDF8), yawRad)
                val snout = pt(0f, 20.5f + bob - headDip, 29.8f)
                scene.addEllipsoid3D(snout.x, snout.y, snout.z, 8.8f, 5.6f, 5.8f, 3, 7, Color(0xFFF8B8C4), Color(0xFFFFD8E0), yawRad = yawRad, specular = 0.25f)
                for (ex in listOf(-6.8f, 6.8f)) {
                    val eyeP = pt(ex, 26.8f + bob - headDip, 29.0f)
                    scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.9f, 2.1f, 1.5f, 2, 5, Color(0xFF1F1B18), specular = 0.85f)
                    if (isClose) {
                        val ep = cam.project(eyeP)
                        if (ep != null) {
                            val es = ep.perspScale
                            scene.addCustom(ep.depth - 2.4f) {
                                drawCircle(Color.White, (1.1f * es).coerceAtLeast(0.7f), Offset(ep.sx - 0.6f * es, ep.sy - 0.7f * es))
                                drawCircle(Color(0x99F58CA2), (2.8f * es).coerceAtLeast(1.2f), Offset(ep.sx + (if (ex < 0) -1.2f else 1.2f) * es, ep.sy + 3.2f * es))
                            }
                        }
                    }
                }
                for (nx in listOf(-3.2f, 3.2f)) {
                    val nosP = pt(nx, 20.8f + bob - headDip, 34.7f)
                    scene.addEllipsoid3D(nosP.x, nosP.y, nosP.z, 1.3f, 1.3f, 1.0f, 2, 5, Color(0xFFC96878))
                }
                // Cute ears & polished ivory horns
                scene.addOrientedLimb(pt(-9.5f, 28f + bob - headDip, 19f), pt(-15.8f, 25.5f + bob - headDip, 19f), 3.1f, 1.8f, 5, Color(0xFF2E2A2B))
                scene.addOrientedLimb(pt(9.5f, 28f + bob - headDip, 19f), pt(15.8f, 25.5f + bob - headDip, 19f), 3.1f, 1.8f, 5, Color(0xFF2E2A2B))
                scene.addOrientedLimb(pt(-6.5f, 33f + bob - headDip, 20f), pt(-9.5f, 38.8f + bob - headDip, 21f), 2.4f, 0.9f, 5, Color(0xFFF2E2BF))
                scene.addOrientedLimb(pt(6.5f, 33f + bob - headDip, 20f), pt(9.5f, 38.8f + bob - headDip, 21f), 2.4f, 0.9f, 5, Color(0xFFF2E2BF))
            }

            AnimalType.PIG -> {
                scene.addDisk3D(x, gy + 0.5f, z, 18f, 22f, 9, Color(0x36000000), unlit = true, depthBias = 92f)
                val wallowDip = if (animal.behavior == AnimalBehavior.MUD_WALLOWING) -3.5f else 0f
                val sniffDip = if (animal.behavior == AnimalBehavior.FORAGING_TRUFFLE) abs(sin(time * 7f + x)) * 4f else 0f
                val pigCol = lerp(Color(0xFFF7B1BD), Color(0xFFA67856), (animal.wetness * 0.45f).coerceIn(0f, 0.45f))

                for ((lx, lz, sDir) in listOf(Triple(-6.8f, 9f, 1f), Triple(6.8f, 9f, -1f), Triple(-6.8f, -9f, -1f), Triple(6.8f, -9f, 1f))) {
                    scene.addOrientedLimb(pt(lx, 9.5f + bob + wallowDip, lz), pt(lx, 1.8f, lz + step * 0.8f * sDir), 3.1f, 2.5f, 6, pigCol)
                    scene.addCylinder(pt(lx, 0.3f, lz + step * 0.8f * sDir).x, gy + 0.3f, pt(lx, 0.3f, lz + step * 0.8f * sDir).z, 2.8f, 2.6f, 2.0f, 6, Color(0xFF9E5A68), null, stroke = null)
                }
                val body = pt(0f, 15.5f + bob + wallowDip, -1f)
                scene.addEllipsoid3D(body.x, body.y, body.z, 13.2f, 11.6f, 19.6f, 4, 9, lerp(pigCol, Color(0xFFD17A8A), 0.22f), pigCol, yawRad)
                // Adorable curly corkscrew pig tail!
                val tMid = pt(1.8f, 19.5f + bob + wallowDip, -22.0f)
                scene.addOrientedLimb(pt(0f, 17f + bob + wallowDip, -19.5f), tMid, 1.5f, 1.2f, 5, Color(0xFFE28A9B))
                scene.addOrientedLimb(tMid, pt(-1.6f, 22.0f + bob + wallowDip, -21.2f), 1.2f, 0.9f, 5, Color(0xFFEB9CAD))

                val head = pt(0f, 17.5f + bob + wallowDip - sniffDip, 16.5f)
                scene.addEllipsoid3D(head.x, head.y, head.z, 9.8f, 9.4f, 10.0f, 3, 8, pigCol, lerp(pigCol, Color.White, 0.14f), yawRad)
                val snout = pt(0f, 15.8f + bob + wallowDip - sniffDip, 25.4f)
                scene.addOrientedLimb(head, snout, 4.8f, 4.5f, 7, Color(0xFFEE94A8))
                for (ex in listOf(-5.2f, 5.2f)) {
                    val eyeP = pt(ex, 19.8f + bob + wallowDip - sniffDip, 23.8f)
                    scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.4f, 1.6f, 1.2f, 2, 5, Color(0xFF1F1B18), specular = 0.85f)
                    if (isClose) {
                        val ep = cam.project(eyeP)
                        if (ep != null) {
                            val es = ep.perspScale
                            scene.addCustom(ep.depth - 2.2f) {
                                drawCircle(Color.White, (0.9f * es).coerceAtLeast(0.6f), Offset(ep.sx - 0.5f * es, ep.sy - 0.6f * es))
                                drawCircle(Color(0xAAF26F8C), (2.4f * es).coerceAtLeast(1.1f), Offset(ep.sx + (if (ex < 0) -1.2f else 1.2f) * es, ep.sy + 2.8f * es))
                            }
                        }
                    }
                }
                for (nx in listOf(-1.6f, 1.6f)) {
                    val nosP = pt(nx, 15.8f + bob + wallowDip - sniffDip, 25.8f)
                    scene.addEllipsoid3D(nosP.x, nosP.y, nosP.z, 0.9f, 1.1f, 0.8f, 2, 5, Color(0xFF9E4455))
                }
                val earL = pt(-7.4f, 24.8f + bob + wallowDip - sniffDip, 15.2f)
                val earR = pt(7.4f, 24.8f + bob + wallowDip - sniffDip, 15.2f)
                scene.addEllipsoid3D(earL.x, earL.y, earL.z, 3.4f, 4.4f, 2.8f, 2, 5, Color(0xFFE68FA0), Color(0xFFFFBCCB))
                scene.addEllipsoid3D(earR.x, earR.y, earR.z, 3.4f, 4.4f, 2.8f, 2, 5, Color(0xFFE68FA0), Color(0xFFFFBCCB))
            }

            AnimalType.SHEEP -> {
                scene.addDisk3D(x, gy + 0.5f, z, 19f, 22f, 10, Color(0x36000000), unlit = true, depthBias = 92f)
                val grazeDip = if (animal.behavior == AnimalBehavior.GRAZING) 6.5f + sin(time * 5.2f) * 2f else 0f
                val woolLight = if (animal.wetness > 0.35f) Color(0xFFE0DDD5) else Color(0xFFFFFDF7)
                val woolShadow = if (animal.hasProduct) Color(0xFFF2ECE0) else Color(0xFFDAD3C5)

                for ((lx, lz, sDir) in listOf(Triple(-6.5f, 9f, 1f), Triple(6.5f, 9f, -1f), Triple(-6.5f, -9f, -1f), Triple(6.5f, -9f, 1f))) {
                    scene.addOrientedLimb(pt(lx, 10.5f + bob, lz), pt(lx, 0.5f, lz + step * 0.8f * sDir), 2.5f, 2.1f, 5, Color(0xFF4F4239))
                }
                val puffScale = if (animal.hasProduct) 1.18f else 0.84f
                val body = pt(0f, 17f + bob, -1f)
                scene.addEllipsoid3D(body.x, body.y, body.z, 13.8f * puffScale, 12.6f * puffScale, 18.8f * puffScale, 4, 9, woolShadow, woolLight, yawRad)
                for ((px, py, pz, pr) in listOf(
                    listOf(-7.2f, 21f, 5.2f, 7.8f),
                    listOf(7.2f, 21f, 5.2f, 7.8f),
                    listOf(-6.8f, 19f, -8.2f, 7.5f),
                    listOf(6.8f, 19f, -8.2f, 7.5f),
                    listOf(0f, 24.5f, 0f, 8.6f),
                    listOf(0f, 22f, 9.5f, 7.0f)
                )) {
                    val c = pt(px, py + bob, pz)
                    scene.addEllipsoid3D(c.x, c.y, c.z, pr * puffScale, pr * 0.92f * puffScale, pr * puffScale, 2, 6, woolShadow, woolLight)
                }
                val tail = pt(0f, 18f + bob, -20.5f * puffScale)
                scene.addEllipsoid3D(tail.x, tail.y, tail.z, 4.8f, 4.8f, 4.8f, 2, 5, woolLight)

                val head = pt(0f, 21f + bob - grazeDip, 17.5f)
                scene.addEllipsoid3D(head.x, head.y, head.z, 7.8f, 7.6f, 9.2f, 3, 8, Color(0xFF54473E), Color(0xFF6B5C52), yawRad)
                val tuft = pt(0f, 27.6f + bob - grazeDip, 15.5f)
                scene.addEllipsoid3D(tuft.x, tuft.y, tuft.z, 6.2f, 4.6f, 6.2f, 2, 6, woolLight)
                for (ex in listOf(-4.5f, 4.5f)) {
                    val eyeP = pt(ex, 22.4f + bob - grazeDip, 24.4f)
                    scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.3f, 1.4f, 1.1f, 2, 5, Color(0xFF1A1614), specular = 0.85f)
                    if (isClose) {
                        val ep = cam.project(eyeP)
                        if (ep != null) {
                            val es = ep.perspScale
                            scene.addCustom(ep.depth - 2.2f) {
                                drawCircle(Color.White, (0.9f * es).coerceAtLeast(0.6f), Offset(ep.sx - 0.5f * es, ep.sy - 0.5f * es))
                                drawCircle(Color(0x99F58CA2), (2.0f * es).coerceAtLeast(1.0f), Offset(ep.sx + (if (ex < 0) -1.0f else 1.0f) * es, ep.sy + 2.4f * es))
                            }
                        }
                    }
                }
                scene.addOrientedLimb(pt(-6.5f, 22.5f + bob - grazeDip, 16f), pt(-12.8f, 18f + bob - grazeDip, 15f), 2.6f, 1.5f, 5, Color(0xFF473B33))
                scene.addOrientedLimb(pt(6.5f, 22.5f + bob - grazeDip, 16f), pt(12.8f, 18f + bob - grazeDip, 15f), 2.6f, 1.5f, 5, Color(0xFF473B33))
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
        val cam = scene.camera
        val isClose = hypot(cam.eyePos.x - x, cam.eyePos.z - z) < 620f && !scene.isLowRam

        scene.addDisk3D(x, gy + 0.5f, z, 13f, 16f, 9, Color(0x36000000), unlit = true, depthBias = 92f)

        for ((lx, lz, sDir) in listOf(Triple(-4.8f, 7.5f, 1f), Triple(4.8f, 7.5f, -1f), Triple(-4.8f, -7.5f, -1f), Triple(4.8f, -7.5f, 1f))) {
            val paw = pt(lx, 1.0f, lz + step * sDir)
            scene.addOrientedLimb(pt(lx, 8.5f + bob, lz), paw, 2.3f, 1.8f, 5, coatMain, coatChest)
            scene.addEllipsoid3D(paw.x, gy + 1.0f, paw.z, 2.2f, 1.3f, 2.6f, 2, 5, coatChest)
        }

        // Body & fluffy cream chest
        val body = pt(0f, 12.8f + bob, -1f)
        scene.addEllipsoid3D(body.x, body.y, body.z, 8.0f, 7.4f, 13.8f, 3, 8, Color(0xFFB87028), coatMain, yawRad)
        val chest = pt(0f, 13.2f + bob, 7.2f)
        scene.addEllipsoid3D(chest.x, chest.y, chest.z, 6.6f, 6.4f, 6.0f, 2, 6, coatChest)

        // Cheerful red scarf collar + knotted band + shining gold name tag
        val collar = pt(0f, 16.6f + bob, 9.5f)
        scene.addEllipsoid3D(collar.x, collar.y, collar.z, 6.8f, 3.4f, 6.0f, 2, 6, Color(0xFFD93E36), Color(0xFFEF5A52))
        val tag = pt(0f, 13.8f + bob, 13.4f)
        scene.addEllipsoid3D(tag.x, tag.y, tag.z, 1.8f, 1.9f, 1.0f, 2, 5, Color(0xFFF2C94C), specular = 0.9f)

        // Wagging curved tail with fluffy cream tip!
        val wag = sin(time * 12f) * 6.8f
        val tailTip = pt(wag, 23.4f + bob, -18.5f)
        scene.addOrientedLimb(pt(0f, 15.5f + bob, -13f), tailTip, 2.5f, 1.8f, 5, coatMain, coatChest)
        scene.addEllipsoid3D(tailTip.x, tailTip.y, tailTip.z, 2.5f, 2.5f, 2.5f, 2, 5, coatChest)

        // Head, glossy catchlight eyes, rosy cheeks, snout, happy tongue & perky pointed ears
        val head = pt(0f, 21f + bob, 11.5f)
        scene.addEllipsoid3D(head.x, head.y, head.z, 7.5f, 7.0f, 7.8f, 3, 8, coatMain, coatChest, yawRad)
        for (ex in listOf(-3.8f, 3.8f)) {
            val eyeP = pt(ex, 22.5f + bob, 17.6f)
            scene.addEllipsoid3D(eyeP.x, eyeP.y, eyeP.z, 1.4f, 1.6f, 1.1f, 2, 5, Color(0xFF1E1A18), specular = 0.85f)
            if (isClose) {
                val ep = cam.project(eyeP)
                if (ep != null) {
                    val es = ep.perspScale
                    scene.addCustom(ep.depth - 2.2f) {
                        drawCircle(Color.White, (0.95f * es).coerceAtLeast(0.6f), Offset(ep.sx - 0.5f * es, ep.sy - 0.5f * es))
                        drawCircle(Color(0x99F58CA2), (1.9f * es).coerceAtLeast(0.9f), Offset(ep.sx + (if (ex < 0) -1.0f else 1.0f) * es, ep.sy + 2.2f * es))
                    }
                }
            }
        }
        val snout = pt(0f, 19.2f + bob, 18.4f)
        scene.addEllipsoid3D(snout.x, snout.y, snout.z, 3.8f, 3.0f, 4.4f, 2, 6, coatChest)
        val tongue = pt(0f, 17.4f + bob, 21.0f)
        scene.addEllipsoid3D(tongue.x, tongue.y, tongue.z, 1.4f, 1.1f, 1.5f, 2, 5, Color(0xFFF27993))
        val nose = pt(0f, 20.5f + bob, 22.2f)
        scene.addEllipsoid3D(nose.x, nose.y, nose.z, 1.7f, 1.3f, 1.5f, 2, 5, Color(0xFF231F20), specular = 0.65f)
        scene.addOrientedLimb(pt(-4.8f, 25f + bob, 10f), pt(-7.6f, 32.0f + bob, 10.6f), 3.0f, 0.85f, 5, Color(0xFFB87028), coatChest)
        scene.addOrientedLimb(pt(4.8f, 25f + bob, 10f), pt(7.6f, 32.0f + bob, 10.6f), 3.0f, 0.85f, 5, Color(0xFFB87028), coatChest)
    }
}
