package com.example.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.example.data.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object CharacterAndAnimalRenderer {

    /**
     * Reusable Harvest Moon-style articulated chibi character renderer!
     * Used both in-world (farmer & NPCs) and at larger scale on the Character Customization screen.
     */
    fun DrawScope.drawHarvestMoonCharacter(
        cx: Float,
        cy: Float,
        scale: Float,
        gender: Gender,
        hairStyle: Int,
        hairColor: Color,
        skinTone: Color,
        outfitColor: Color,
        accentColor: Color,
        hatStyle: Int,
        facing: FacingDir,
        walkPhase: Float,
        hopZ: Float,
        isBlinking: Boolean,
        equippedTool: ToolType? = null,
        toolSwingProgress: Float = 0f,
        windStrength: Float = 0.3f,
        time: Float = 0f,
        expression: NpcExpression = NpcExpression.NEUTRAL
    ) {
        val s = scale
        val y = cy - hopZ * s
        val stride = sin(walkPhase) * 6f * s
        val armSwing = -sin(walkPhase) * 5f * s
        val hairBounce = (abs(sin(walkPhase)) * 2.5f + sin(time * 3.5f) * (1f + windStrength * 2f)) * s
        val outline = Color(0xFF332116)

        // 3D Contact shadow + subtle angled sunlight drop shadow
        drawOval(
            color = Color(0x28000000),
            topLeft = Offset(cx - 14f * s, cy - 3f * s),
            size = Size(36f * s, 12f * s)
        )
        drawOval(
            color = Color(0x42000000),
            topLeft = Offset(cx - 17f * s, cy - 4f * s),
            size = Size(34f * s, 11f * s)
        )

        // Back hair (for girls with long hair or twin braids, behind torso)
        if (gender == Gender.GIRL) {
            when (hairStyle) {
                0 -> { // Twin braids
                    drawRoundRect(hairColor, Offset(cx - 20f * s, y - 34f * s), Size(9f * s, 26f * s), CornerRadius(5f * s, 5f * s))
                    drawRoundRect(hairColor, Offset(cx + 11f * s, y - 34f * s), Size(9f * s, 26f * s), CornerRadius(5f * s, 5f * s))
                    drawCircle(accentColor, 3.2f * s, Offset(cx - 15.5f * s, y - 10f * s))
                    drawCircle(accentColor, 3.2f * s, Offset(cx + 15.5f * s, y - 10f * s))
                }
                2 -> { // Long flowing hair swaying gently in wind
                    drawOval(hairColor, Offset(cx - 21f * s + hairBounce * 0.4f, y - 42f * s), Size(42f * s, 38f * s))
                }
            }
        }

        // Boots & Legs
        val bootColor = Color(0xFF6B3F22)
        drawRoundRect(bootColor, Offset(cx - 10f * s, y - 10f * s + stride * 0.45f), Size(8.5f * s, 11f * s), CornerRadius(4f * s, 4f * s))
        drawRoundRect(bootColor, Offset(cx + 1.5f * s, y - 10f * s - stride * 0.45f), Size(8.5f * s, 11f * s), CornerRadius(4f * s, 4f * s))

        // Torso / Harvest Moon Overalls (Boy) or Farm Apron Dress (Girl)
        val shirtColor = Color(0xFFFFF8EB)
        if (gender == Gender.BOY) {
            // Shirt base
            drawRoundRect(shirtColor, Offset(cx - 13f * s, y - 28f * s), Size(26f * s, 20f * s), CornerRadius(8f * s, 8f * s))
            // Classic overalls bib & pants
            drawRoundRect(outfitColor, Offset(cx - 12f * s, y - 22f * s), Size(24f * s, 15f * s), CornerRadius(6f * s, 6f * s))
            drawRect(outfitColor, Offset(cx - 8f * s, y - 27f * s), Size(4.5f * s, 9f * s))
            drawRect(outfitColor, Offset(cx + 3.5f * s, y - 27f * s), Size(4.5f * s, 9f * s))
            // Brass overall buttons
            drawCircle(Color(0xFFF2C94C), 2.1f * s, Offset(cx - 5.8f * s, y - 20f * s))
            drawCircle(Color(0xFFF2C94C), 2.1f * s, Offset(cx + 5.8f * s, y - 20f * s))
            // Chest pocket
            drawRoundRect(lerp(outfitColor, Color.Black, 0.14f), Offset(cx - 5f * s, y - 17f * s), Size(10f * s, 6f * s), CornerRadius(2f * s, 2f * s))
        } else {
            // Cozy blouse + flared pleated apron dress
            drawRoundRect(shirtColor, Offset(cx - 13f * s, y - 28f * s), Size(26f * s, 14f * s), CornerRadius(7f * s, 7f * s))
            val skirt = Path().apply {
                moveTo(cx - 11f * s, y - 21f * s)
                lineTo(cx + 11f * s, y - 21f * s)
                lineTo(cx + 16f * s, y - 6f * s)
                lineTo(cx - 16f * s, y - 6f * s)
                close()
            }
            drawPath(skirt, outfitColor)
            // White rustic apron overlay + waist ribbon
            val apron = Path().apply {
                moveTo(cx - 7f * s, y - 20f * s)
                lineTo(cx + 7f * s, y - 20f * s)
                lineTo(cx + 9.5f * s, y - 8f * s)
                lineTo(cx - 9.5f * s, y - 8f * s)
                close()
            }
            drawPath(apron, Color(0xFFFFFAF0))
            drawRect(accentColor, Offset(cx - 11.5f * s, y - 21f * s), Size(23f * s, 3.5f * s))
        }

        // Swinging Arms
        val leftArmY = y - 24f * s + armSwing * 0.5f
        val rightArmY = y - 24f * s - armSwing * 0.5f
        drawRoundRect(shirtColor, Offset(cx - 17.5f * s, leftArmY), Size(6.5f * s, 12f * s), CornerRadius(3.5f * s, 3.5f * s))
        drawCircle(skinTone, 3.5f * s, Offset(cx - 14.2f * s, leftArmY + 12f * s))

        drawRoundRect(shirtColor, Offset(cx + 11f * s, rightArmY), Size(6.5f * s, 12f * s), CornerRadius(3.5f * s, 3.5f * s))
        drawCircle(skinTone, 3.5f * s, Offset(cx + 14.2f * s, rightArmY + 12f * s))

        // Rounded Expressive Chibi Head (classic Harvest Moon proportions!)
        val headCy = y - 41f * s
        val headR = 17.5f * s
        drawCircle(skinTone, headR, Offset(cx, headCy))
        drawCircle(outline.copy(alpha = 0.5f), headR, Offset(cx, headCy), style = Stroke(1.3f * s))

        // Facial expression (unless facing UP)
        if (facing != FacingDir.UP) {
            val gazeX = when (facing) {
                FacingDir.LEFT -> -4.2f * s
                FacingDir.RIGHT -> 4.2f * s
                else -> 0f
            }
            // Rosy Harvest Moon cheeks (brighter when happy/in love!)
            val blushAlpha = if (expression == NpcExpression.LOVE || expression == NpcExpression.HAPPY) 0.72f else 0.40f
            drawOval(Color(0xFFF2798F).copy(alpha = blushAlpha), Offset(cx - 12f * s + gazeX * 0.6f, headCy + 3.5f * s), Size(6.5f * s, 4f * s))
            drawOval(Color(0xFFF2798F).copy(alpha = blushAlpha), Offset(cx + 5.5f * s + gazeX * 0.6f, headCy + 3.5f * s), Size(6.5f * s, 4f * s))

            // Gleaming anime eyes (expressive!)
            val eyeY = headCy + 0.5f * s
            for (exOffset in listOf(-6.2f * s, 6.2f * s)) {
                val ex = cx + exOffset + gazeX
                when {
                    isBlinking -> {
                        drawLine(outline, Offset(ex - 3f * s, eyeY), Offset(ex + 3f * s, eyeY), strokeWidth = 2f * s, cap = StrokeCap.Round)
                    }
                    expression == NpcExpression.HAPPY || expression == NpcExpression.LOVE -> {
                        // Cheerful curved smiling eyes
                        drawArc(
                            color = outline,
                            startAngle = 190f,
                            sweepAngle = 160f,
                            useCenter = false,
                            topLeft = Offset(ex - 3.4f * s, eyeY - 2.6f * s),
                            size = Size(6.8f * s, 5.2f * s),
                            style = Stroke(2.2f * s, cap = StrokeCap.Round)
                        )
                    }
                    else -> {
                        drawOval(Color(0xFF281B14), Offset(ex - 3f * s, eyeY - 4.2f * s), Size(6f * s, 8.2f * s))
                        drawCircle(Color.White, 1.8f * s, Offset(ex - 1f * s, eyeY - 2f * s))
                        drawCircle(Color.White.copy(alpha = 0.65f), 0.9f * s, Offset(ex + 1.2f * s, eyeY + 1.4f * s))
                        if (gender == Gender.GIRL) {
                            drawLine(outline, Offset(ex - 3.4f * s, eyeY - 3.5f * s), Offset(ex + 3.4f * s, eyeY - 3.5f * s), strokeWidth = 1.6f * s)
                        }
                    }
                }
            }
            // Expressive mouth
            when (expression) {
                NpcExpression.SURPRISED -> {
                    drawCircle(Color(0xFF9C4A38), 2.5f * s, Offset(cx + gazeX * 0.8f, headCy + 8.5f * s))
                }
                NpcExpression.HAPPY, NpcExpression.LOVE -> {
                    drawArc(
                        color = Color(0xFFC94B5A),
                        startAngle = 10f,
                        sweepAngle = 160f,
                        useCenter = true,
                        topLeft = Offset(cx - 4.2f * s + gazeX * 0.8f, headCy + 5.5f * s),
                        size = Size(8.4f * s, 6f * s)
                    )
                }
                NpcExpression.NEUTRAL -> {
                    drawArc(
                        color = Color(0xFF8C4A38),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(cx - 3.5f * s + gazeX * 0.8f, headCy + 6.5f * s),
                        size = Size(7f * s, 4.5f * s),
                        style = Stroke(1.7f * s, cap = StrokeCap.Round)
                    )
                }
            }
            if (expression == NpcExpression.LOVE) {
                val hx = cx + 16f * s
                val hy = headCy - 14f * s + sin(time * 5f) * 2f * s
                drawCircle(Color(0xFFE53956), 3.2f * s, Offset(hx - 2f * s, hy))
                drawCircle(Color(0xFFE53956), 3.2f * s, Offset(hx + 2f * s, hy))
                val hp = Path().apply {
                    moveTo(hx - 4.8f * s, hy + 1f * s)
                    lineTo(hx + 4.8f * s, hy + 1f * s)
                    lineTo(hx, hy + 6.5f * s)
                    close()
                }
                drawPath(hp, Color(0xFFE53956))
            }
        }

        // Layered Hair Crown & Bangs
        drawCharacterHair(cx, headCy, headR, s, gender, hairStyle, hairColor, accentColor, facing, hairBounce)

        // Headgear (Straw Hat, Red Bandana, Flower Ribbon, None)
        drawCharacterHeadgear(cx, headCy, headR, s, hatStyle, accentColor, hairBounce)

        // Equipped Tool in Hand with smooth swing arc!
        if (equippedTool != null && equippedTool != ToolType.HAND) {
            drawEquippedTool(cx, rightArmY + 10f * s, s, equippedTool, facing, toolSwingProgress)
        }
    }

    private fun DrawScope.drawCharacterHair(
        cx: Float,
        headCy: Float,
        headR: Float,
        s: Float,
        gender: Gender,
        hairStyle: Int,
        hairColor: Color,
        accentColor: Color,
        facing: FacingDir,
        bounce: Float
    ) {
        val hiHair = lerp(hairColor, Color.White, 0.2f)
        // Base hair cap covering top & back of head
        if (facing == FacingDir.UP) {
            drawCircle(hairColor, headR * 1.06f, Offset(cx, headCy - 1f * s))
        } else {
            drawArc(
                color = hairColor,
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = true,
                topLeft = Offset(cx - headR * 1.08f, headCy - headR * 1.12f),
                size = Size(headR * 2.16f, headR * 1.65f)
            )
            // Side locks
            drawRoundRect(hairColor, Offset(cx - headR * 1.05f, headCy - 6f * s), Size(5.5f * s, 14f * s), CornerRadius(3f * s, 3f * s))
            drawRoundRect(hairColor, Offset(cx + headR * 1.05f - 5.5f * s, headCy - 6f * s), Size(5.5f * s, 14f * s), CornerRadius(3f * s, 3f * s))
        }

        // Style-specific bangs & hair silhouette
        if (gender == Gender.BOY) {
            when (hairStyle) {
                0 -> { // Classic Harvest Moon bangs
                    for (dx in listOf(-9f, -2f, 5f, 11f)) {
                        val spike = Path().apply {
                            moveTo(cx + (dx - 3.5f) * s, headCy - 12f * s)
                            lineTo(cx + dx * s, headCy - 2f * s + abs(dx) * 0.15f * s)
                            lineTo(cx + (dx + 3.5f) * s, headCy - 12f * s)
                            close()
                        }
                        drawPath(spike, hairColor)
                    }
                }
                1 -> { // Spiky cheerful crop
                    for (dx in listOf(-12f, -4f, 4f, 12f)) {
                        val tuft = Path().apply {
                            moveTo(cx + (dx - 4f) * s, headCy - 13f * s)
                            lineTo(cx + dx * s + bounce * 0.3f, headCy - 23f * s)
                            lineTo(cx + (dx + 4f) * s, headCy - 13f * s)
                            close()
                        }
                        drawPath(tuft, hairColor)
                    }
                }
                2 -> { // Neat side-part sweep
                    drawOval(hairColor, Offset(cx - 15f * s, headCy - 18f * s), Size(22f * s, 11f * s))
                    drawOval(hairColor, Offset(cx + 2f * s, headCy - 17f * s), Size(14f * s, 10f * s))
                }
                else -> { // Ponytail at back
                    drawOval(hairColor, Offset(cx + 12f * s, headCy - 10f * s + bounce * 0.4f), Size(10f * s, 16f * s))
                    drawCircle(accentColor, 2.8f * s, Offset(cx + 14f * s, headCy - 8f * s))
                }
            }
        } else {
            when (hairStyle) {
                1 -> { // Cute bob
                    drawOval(hairColor, Offset(cx - 20f * s, headCy - 8f * s), Size(9f * s, 19f * s))
                    drawOval(hairColor, Offset(cx + 11f * s, headCy - 8f * s), Size(9f * s, 19f * s))
                }
                3 -> { // Cute twin/top bun
                    drawCircle(hairColor, 8.5f * s, Offset(cx, headCy - headR * 1.18f))
                    drawCircle(accentColor, 3.2f * s, Offset(cx - 5f * s, headCy - headR * 0.95f))
                }
            }
            // Soft curved front bangs
            if (facing != FacingDir.UP) {
                drawOval(hairColor, Offset(cx - 13f * s, headCy - 16f * s), Size(14f * s, 10f * s))
                drawOval(hairColor, Offset(cx - 1f * s, headCy - 16f * s), Size(14f * s, 10f * s))
            }
        }
        // Soft anime hair shine arc
        drawArc(
            color = hiHair.copy(alpha = 0.55f),
            startAngle = 215f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(cx - 11f * s, headCy - 16f * s),
            size = Size(22f * s, 12f * s),
            style = Stroke(2.2f * s, cap = StrokeCap.Round)
        )
    }

    private fun DrawScope.drawCharacterHeadgear(
        cx: Float,
        headCy: Float,
        headR: Float,
        s: Float,
        hatStyle: Int,
        accentColor: Color,
        bounce: Float
    ) {
        when (hatStyle) {
            0 -> { // Classic Golden Harvest Moon Straw Hat!
                drawOval(Color(0xFFD9AE55), Offset(cx - 25f * s, headCy - 19f * s), Size(50f * s, 13f * s))
                drawArc(
                    color = Color(0xFFEBC56E),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - 15f * s, headCy - 29f * s),
                    size = Size(30f * s, 24f * s)
                )
                // Red hat ribbon band
                drawRoundRect(Color(0xFFC94236), Offset(cx - 15f * s, headCy - 18f * s), Size(30f * s, 4.5f * s), CornerRadius(2f * s, 2f * s))
            }
            1 -> { // Red Adventurer Bandana with fluttering tails
                drawRoundRect(Color(0xFFC93E36), Offset(cx - headR * 1.02f, headCy - 15f * s), Size(headR * 2.04f, 6.5f * s), CornerRadius(3f * s, 3f * s))
                drawOval(Color(0xFFC93E36), Offset(cx + headR * 0.85f, headCy - 14f * s + bounce * 0.4f), Size(10f * s, 5f * s))
            }
            2 -> { // Charming Floral Ribbon Headband
                drawArc(
                    color = accentColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - headR * 1.02f, headCy - headR * 1.05f),
                    size = Size(headR * 2.04f, headR * 1.5f),
                    style = Stroke(4f * s, cap = StrokeCap.Round)
                )
                // Little daisy blossom on side
                val fx = cx - 12f * s
                val fy = headCy - 14f * s
                for (a in 0..4) {
                    val rad = a * (2f * PI.toFloat() / 5f)
                    drawCircle(Color.White, 2.8f * s, Offset(fx + cos(rad) * 3.5f * s, fy + sin(rad) * 3.5f * s))
                }
                drawCircle(Color(0xFFF4C842), 2.3f * s, Offset(fx, fy))
            }
            else -> Unit // No hat
        }
    }

    private fun DrawScope.drawEquippedTool(
        cx: Float,
        handY: Float,
        s: Float,
        tool: ToolType,
        facing: FacingDir,
        swingProg: Float
    ) {
        val dir = if (facing == FacingDir.LEFT) -1f else 1f
        val pivotX = cx + dir * 13f * s
        val swingDeg = if (swingProg > 0f) {
            sin(swingProg * PI.toFloat()) * 78f * dir
        } else 0f

        rotate(degrees = swingDeg, pivot = Offset(pivotX, handY)) {
            when (tool) {
                ToolType.HOE -> {
                    drawLine(Color(0xFF7D4E2B), Offset(pivotX, handY + 4f * s), Offset(pivotX + dir * 18f * s, handY - 14f * s), strokeWidth = 3.5f * s, cap = StrokeCap.Round)
                    drawRoundRect(Color(0xFF8E9BA6), Offset(pivotX + dir * 14f * s - 4f * s, handY - 17f * s), Size(11f * s, 7f * s), CornerRadius(2f * s, 2f * s))
                }
                ToolType.WATERING_CAN -> {
                    val wx = pivotX + dir * 8f * s
                    drawRoundRect(Color(0xFF4BA3D6), Offset(wx - 7f * s, handY - 6f * s), Size(14f * s, 11f * s), CornerRadius(3f * s, 3f * s))
                    drawLine(Color(0xFF4BA3D6), Offset(wx + dir * 6f * s, handY), Offset(wx + dir * 14f * s, handY - 6f * s), strokeWidth = 3.2f * s, cap = StrokeCap.Round)
                }
                ToolType.SEEDS -> {
                    drawOval(Color(0xFFE0C080), Offset(pivotX - 5f * s, handY - 5f * s), Size(12f * s, 13f * s))
                    drawCircle(Color(0xFF56A84C), 2.8f * s, Offset(pivotX + 1f * s, handY + 1f * s))
                }
                ToolType.SICKLE -> {
                    drawLine(Color(0xFF7D4E2B), Offset(pivotX, handY + 2f * s), Offset(pivotX + dir * 10f * s, handY - 8f * s), strokeWidth = 3f * s, cap = StrokeCap.Round)
                    drawArc(Color(0xFFD8E2EA), 200f, 150f, false, Offset(pivotX + dir * 5f * s - 7f * s, handY - 19f * s), Size(18f * s, 15f * s), style = Stroke(3.2f * s, cap = StrokeCap.Round))
                }
                ToolType.FEED -> {
                    drawOval(Color(0xFF9C6639), Offset(pivotX - 6f * s, handY - 3f * s), Size(14f * s, 8f * s))
                    drawOval(Color(0xFFF2C957), Offset(pivotX - 4f * s, handY - 5f * s), Size(10f * s, 5f * s))
                }
                ToolType.FISHING_ROD -> {
                    drawLine(Color(0xFFB38442), Offset(pivotX, handY + 2f * s), Offset(pivotX + dir * 28f * s, handY - 24f * s), strokeWidth = 2.8f * s, cap = StrokeCap.Round)
                }
                else -> Unit
            }
        }
    }

    /**
     * Draw adorable, detailed Harvest Moon Livestock (Chicken, Cow, Pig) with hop & walk physics!
     */
    fun DrawScope.drawLivestock(animal: LivestockState, time: Float) {
        val x = animal.x
        val y = animal.y - animal.hopZ
        val dir = if (animal.facingLeft) -1f else 1f
        val bob = abs(sin(animal.walkPhase)) * 3.5f

        when (animal.type) {
            AnimalType.CHICKEN -> {
                val sunDrop = if (animal.behavior == AnimalBehavior.SUNBATHING) 4f else 0f
                val peckDip = if (animal.behavior == AnimalBehavior.PECKING) abs(sin(time * 9f + x)) * 6.5f else 0f
                drawOval(Color(0x33000000), Offset(x - 13f, animal.y + 4f), Size(26f, 9f))
                if (animal.behavior != AnimalBehavior.SUNBATHING) {
                    drawLine(Color(0xFFE89028), Offset(x - 4f, y + 2f), Offset(x - 4f, y + 8f), strokeWidth = 2.4f)
                    drawLine(Color(0xFFE89028), Offset(x + 4f, y + 2f), Offset(x + 4f, y + 8f), strokeWidth = 2.4f)
                }
                val featherCol = if (animal.wetness > 0.35f) Color(0xFFEBE4D5) else Color(0xFFFFFBF2)
                drawOval(featherCol, Offset(x - 14f, y - 14f - bob + sunDrop), Size(28f, 20f))
                drawOval(Color(0x445E4632), Offset(x - 14f, y - 14f - bob + sunDrop), Size(28f, 20f), style = Stroke(1.3f))
                val wingFlap = if (animal.behavior == AnimalBehavior.HUDDLING_SHELTER) sin(time * 12f) * 3f else sin(animal.walkPhase * 1.5f) * 3f
                drawOval(Color(0xFFF2E6CE), Offset(x - 6f, y - 8f - bob + sunDrop + wingFlap), Size(13f, 8f))
                val hx = x + dir * (10f + peckDip * 0.4f)
                val hy = y - 15f - bob + sunDrop + peckDip
                drawCircle(featherCol, 8.5f, Offset(hx, hy))
                drawCircle(Color(0xFFD93E36), 3.6f, Offset(hx - dir * 1f, hy - 9f))
                drawCircle(Color(0xFFD93E36), 3f, Offset(hx + dir * 3f, hy - 8f))
                val beak = Path().apply {
                    moveTo(hx + dir * 7f, hy - 2f)
                    lineTo(hx + dir * 13f, hy + 1f)
                    lineTo(hx + dir * 7f, hy + 4f)
                    close()
                }
                drawPath(beak, Color(0xFFF2A428))
                if (animal.behavior == AnimalBehavior.SUNBATHING) {
                    drawLine(Color(0xFF281B14), Offset(hx + dir * 1.5f, hy - 2f), Offset(hx + dir * 5f, hy - 2f), strokeWidth = 1.6f)
                } else {
                    drawCircle(Color(0xFF281B14), 2f, Offset(hx + dir * 3.5f, hy - 2f))
                }
            }

            AnimalType.COW -> {
                val headDip = when (animal.behavior) {
                    AnimalBehavior.GRAZING -> 9f + sin(time * 5f) * 2.5f
                    AnimalBehavior.DRINKING -> 11f + sin(time * 6f) * 2f
                    else -> 0f
                }
                drawOval(Color(0x36000000), Offset(x - 26f, animal.y + 8f), Size(52f, 15f))
                val tailSwing = sin(time * (if (animal.behavior == AnimalBehavior.GRAZING) 6f else 4f) + x) * 5.5f
                drawLine(Color(0xFF332D2B), Offset(x - dir * 22f, y - 10f - bob), Offset(x - dir * 28f, y - 1f + tailSwing), strokeWidth = 3f, cap = StrokeCap.Round)
                val step = sin(animal.walkPhase) * 3.5f
                drawRoundRect(Color(0xFF3A3432), Offset(x - 16f, y - 2f + step), Size(7f, 14f), CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFF3A3432), Offset(x + 9f, y - 2f - step), Size(7f, 14f), CornerRadius(3f, 3f))
                drawOval(Color(0xFFFFFDF8), Offset(x - 25f, y - 26f - bob), Size(50f, 32f))
                drawOval(Color(0xFF2E2A2B), Offset(x - 12f, y - 22f - bob), Size(15f, 12f))
                drawOval(Color(0xFF2E2A2B), Offset(x + 5f, y - 14f - bob), Size(11f, 9f))
                drawOval(Color(0x444A392C), Offset(x - 25f, y - 26f - bob), Size(50f, 32f), style = Stroke(1.5f))
                val hx = x + dir * 20f
                val hy = y - 22f - bob + headDip
                drawOval(Color(0xFF2E2A2B), Offset(hx - 14f, hy - 12f), Size(8f, 6f))
                drawOval(Color(0xFF2E2A2B), Offset(hx + 6f, hy - 12f), Size(8f, 6f))
                drawCircle(Color(0xFFFFFDF8), 13.5f, Offset(hx, hy))
                drawCircle(Color(0xFFEEDAB3), 3.4f, Offset(hx - 7f, hy - 12f))
                drawCircle(Color(0xFFEEDAB3), 3.4f, Offset(hx + 7f, hy - 12f))
                drawOval(Color(0xFFF6B4BE), Offset(hx - 10f, hy - 1f), Size(20f, 13f))
                drawCircle(Color(0xFFB56A78), 1.8f, Offset(hx - 4f, hy + 4.5f))
                drawCircle(Color(0xFFB56A78), 1.8f, Offset(hx + 4f, hy + 4.5f))
                drawCircle(Color(0xFF281B14), 2.5f, Offset(hx - 5f, hy - 5f))
                drawCircle(Color(0xFF281B14), 2.5f, Offset(hx + 5f, hy - 5f))
                drawCircle(Color.White, 0.9f, Offset(hx - 5.6f, hy - 5.8f))
                drawCircle(Color.White, 0.9f, Offset(hx + 4.4f, hy - 5.8f))
            }

            AnimalType.PIG -> {
                val wallowDip = if (animal.behavior == AnimalBehavior.MUD_WALLOWING) 4f else 0f
                val sniffDip = if (animal.behavior == AnimalBehavior.FORAGING_TRUFFLE) abs(sin(time * 7f + x)) * 4.5f else 0f
                drawOval(Color(0x36000000), Offset(x - 20f, animal.y + 6f), Size(40f, 12f))
                drawArc(Color(0xFFE28A9B), 0f, 270f, false, Offset(x - dir * 24f, y - 14f - bob + wallowDip), Size(9f, 9f), style = Stroke(2.4f))
                val step = sin(animal.walkPhase) * 3f
                drawRoundRect(Color(0xFFC97282), Offset(x - 12f, y - 1f + step), Size(6.5f, 11f), CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFFC97282), Offset(x + 6f, y - 1f - step), Size(6.5f, 11f), CornerRadius(3f, 3f))
                val pigCol = lerp(Color(0xFFF7B1BD), Color(0xFFA67856), (animal.wetness * 0.45f).coerceIn(0f, 0.45f))
                drawOval(pigCol, Offset(x - 20f, y - 21f - bob + wallowDip), Size(40f, 25f))
                if (animal.wetness > 0.25f) {
                    // Cute muddy splash patches when wallowing!
                    drawOval(Color(0x996B4527), Offset(x - 10f, y - 17f - bob + wallowDip), Size(14f, 8f))
                    drawOval(Color(0x885C3A1E), Offset(x + 3f, y - 10f - bob + wallowDip), Size(10f, 6f))
                }
                drawOval(Color(0x44854452), Offset(x - 20f, y - 21f - bob + wallowDip), Size(40f, 25f), style = Stroke(1.4f))
                val hx = x + dir * 15f
                val hy = y - 16f - bob + wallowDip + sniffDip
                drawCircle(pigCol, 11f, Offset(hx, hy))
                drawOval(Color(0xFFE68FA0), Offset(hx - 10f, hy - 12f), Size(7f, 7f))
                drawOval(Color(0xFFE68FA0), Offset(hx + 3f, hy - 12f), Size(7f, 7f))
                drawOval(Color(0xFFE88699), Offset(hx + dir * 3f - 6f, hy - 2f), Size(12f, 8.5f))
                drawCircle(Color(0xFF9C4D5E), 1.6f, Offset(hx + dir * 3f - 2.5f, hy + 2f))
                drawCircle(Color(0xFF9C4D5E), 1.6f, Offset(hx + dir * 3f + 2.5f, hy + 2f))
                drawCircle(Color(0xFF281B14), 2.1f, Offset(hx + dir * 2f, hy - 5f))
            }

            AnimalType.SHEEP -> {
                val grazeDip = if (animal.behavior == AnimalBehavior.GRAZING) 6f + sin(time * 5f) * 2f else 0f
                drawOval(Color(0x36000000), Offset(x - 21f, animal.y + 6f), Size(42f, 13f))
                val step = sin(animal.walkPhase) * 3f
                drawRoundRect(Color(0xFF3E352F), Offset(x - 12f, y + step), Size(6f, 12f), CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFF3E352F), Offset(x + 6f, y - step), Size(6f, 12f), CornerRadius(3f, 3f))
                val woolCol = if (animal.wetness > 0.35f) Color(0xFFE7E2D4) else Color(0xFFFFFDF7)
                drawOval(woolCol, Offset(x - 21f, y - 22f - bob), Size(42f, 27f))
                drawCircle(woolCol, 10f, Offset(x - 11f, y - 16f - bob))
                drawCircle(woolCol, 11f, Offset(x, y - 20f - bob))
                drawCircle(woolCol, 10f, Offset(x + 11f, y - 15f - bob))
                val hx = x + dir * 16f
                val hy = y - 15f - bob + grazeDip
                drawCircle(Color(0xFF3E352F), 10f, Offset(hx, hy))
                drawCircle(woolCol, 6f, Offset(hx, hy - 7f))
                drawCircle(Color(0xFFFFFDF7), 2.1f, Offset(hx + dir * 3f, hy - 2f))
                drawCircle(Color(0xFF1F1612), 1.1f, Offset(hx + dir * 3.2f, hy - 2f))
            }
        }

        // Rain wetness droplets for soaked chickens/cows
        if (animal.type != AnimalType.PIG && animal.wetness > 0.42f) {
            drawCircle(Color(0xCC80D8FF), 2.5f, Offset(x - 10f, y - 26f))
            drawCircle(Color(0xCC80D8FF), 2.2f, Offset(x + 12f, y - 22f))
        }

        // Ready-to-harvest product bubble bobbing above happy animal!
        if (animal.hasProduct) {
            val bubbleY = y - 42f + sin(time * 5f + x) * 3.5f
            drawCircle(Color(0xEEFFFDF5), 11f, Offset(x, bubbleY))
            drawCircle(Color(0xFFE7A92E), 11f, Offset(x, bubbleY), style = Stroke(2f))
            when (animal.type) {
                AnimalType.CHICKEN -> drawOval(Color(0xFFFFEAB0), Offset(x - 4.5f, bubbleY - 6f), Size(9f, 12f))
                AnimalType.COW -> drawRoundRect(Color(0xFFD6EEFF), Offset(x - 4f, bubbleY - 6f), Size(8f, 12f), CornerRadius(3f, 3f))
                AnimalType.PIG -> drawCircle(Color(0xFF7D5A44), 5.5f, Offset(x, bubbleY))
                AnimalType.SHEEP -> drawCircle(Color(0xFFEDE4D3), 5.8f, Offset(x, bubbleY))
            }
        }
    }

    fun DrawScope.drawFishingLineAndBobber(state: GameWorldUiState) {
        val f = state.fishing
        if (!f.active) return
        val dir = if (state.player.facing == FacingDir.LEFT) -1f else 1f
        val tipX = state.player.x + dir * 36f
        val tipY = state.player.y - 36f
        val bobBounce = if (f.biting) sin(state.worldTime * 28f) * 6f else sin(state.worldTime * 4.5f) * 2.5f
        val by = f.bobberY + bobBounce

        val line = Path().apply {
            moveTo(tipX, tipY)
            quadraticTo((tipX + f.bobberX) * 0.5f, (tipY + by) * 0.5f + 26f, f.bobberX, by)
        }
        drawPath(line, Color(0xCCFFFFFF), style = Stroke(1.8f))

        // Red-and-white classic fishing bobber
        drawCircle(Color.White, 6.5f, Offset(f.bobberX, by))
        drawArc(Color(0xFFE03E32), 180f, 180f, true, Offset(f.bobberX - 6.5f, by - 6.5f), Size(13f, 13f))
    }

    fun DrawScope.drawDroppedItemsAndPellets(state: GameWorldUiState) {
        // Scattered feed pellets
        for (p in state.feedPellets) {
            drawCircle(Color(0x33000000), 4.5f, Offset(p.x, p.y + 2f))
            drawCircle(Color(0xFFE8B84B), 4.5f, Offset(p.x, p.y - p.z))
            drawCircle(Color(0xFFFFE599), 2f, Offset(p.x - 1f, p.y - p.z - 1f))
        }
        // Bouncing harvested produce / animal products / fish
        for (drop in state.droppedItems) {
            val def = GameCatalog.items[drop.itemId]
            val accent = def?.accentColor ?: Color(0xFFFFE066)
            drawOval(Color(0x33000000), Offset(drop.x - 8f, drop.y - 2f), Size(16f, 6f))
            drawCircle(Color(0xEEFFFDF5), 11f, Offset(drop.x, drop.y - drop.z - 6f))
            drawCircle(accent, 7.5f, Offset(drop.x, drop.y - drop.z - 6f))
            drawCircle(Color.White.copy(alpha = 0.65f), 2.5f, Offset(drop.x - 2.5f, drop.y - drop.z - 8.5f))
        }
    }

    fun DrawScope.drawParticles(particles: List<Particle>) {
        for (p in particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val py = p.y - p.z
            when (p.kind) {
                ParticleKind.SPLASH_RING -> {
                    drawOval(
                        color = p.color.copy(alpha = alpha * 0.7f),
                        topLeft = Offset(p.x - p.size, py - p.size * 0.55f),
                        size = Size(p.size * 2f, p.size * 1.1f),
                        style = Stroke(2f)
                    )
                }
                ParticleKind.HEART -> {
                    val r = p.size * 0.45f
                    drawCircle(p.color.copy(alpha = alpha), r, Offset(p.x - r * 0.7f, py))
                    drawCircle(p.color.copy(alpha = alpha), r, Offset(p.x + r * 0.7f, py))
                    val tri = Path().apply {
                        moveTo(p.x - r * 1.45f, py + r * 0.25f)
                        lineTo(p.x + r * 1.45f, py + r * 0.25f)
                        lineTo(p.x, py + r * 2.1f)
                        close()
                    }
                    drawPath(tri, p.color.copy(alpha = alpha))
                }
                ParticleKind.LEAF_BLOSSOM -> {
                    drawOval(p.color.copy(alpha = alpha), Offset(p.x - p.size, py - p.size * 0.5f), Size(p.size * 2f, p.size * 1.1f))
                }
                else -> {
                    drawCircle(p.color.copy(alpha = alpha), p.size, Offset(p.x, py))
                }
            }
        }
    }

    private val scratchOverlayPath = Path()

    /**
     * Screen-space Weather Streaks (Rain, Storm, Wind Ribbons) & Time-of-Day Atmospheric Lighting!
     */
    fun DrawScope.drawAtmosphereAndWeatherOverlay(state: GameWorldUiState) {
        val w = size.width
        val h = size.height
        val t = state.worldTime
        val m = state.minuteOfDay
        val isLowRam = state.graphicsQuality == GraphicsQuality.LOW_RAM
        val isBalanced = state.graphicsQuality == GraphicsQuality.BALANCED

        // Dual-depth parallax slanted rain streaks + subtle rain mist in HUJAN / BADAI
        if (state.weather == WeatherType.HUJAN || state.weather == WeatherType.BADAI) {
            val isStorm = state.weather == WeatherType.BADAI
            val slant = state.windStrength * 17f + 11f
            // Horizon misty rain wash
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0x1E6C889C), Color.Transparent, Color(0x183A5266))
                ),
                topLeft = Offset.Zero,
                size = Size(w, h)
            )
            // Far background fine droplets
            val farCount = when {
                isLowRam -> if (isStorm) 36 else 22
                isBalanced -> if (isStorm) 54 else 32
                else -> if (isStorm) 76 else 44
            }
            val farSpeed = if (isStorm) 740f else 540f
            for (i in 0 until farCount) {
                val rx = ((i * 223.1f + t * slant * 6.5f) % (w + 140f)) - 70f
                val ry = ((i * 159.7f + t * farSpeed) % (h + 140f)) - 70f
                drawLine(
                    color = Color(0x4CB8DCFF),
                    start = Offset(rx, ry),
                    end = Offset(rx - slant * 0.65f, ry + 18f),
                    strokeWidth = if (isStorm) 1.4f else 1.1f,
                    cap = StrokeCap.Round
                )
            }
            // Near crisp foreground streaks
            val nearCount = when {
                isLowRam -> if (isStorm) 34 else 22
                isBalanced -> if (isStorm) 52 else 30
                else -> if (isStorm) 72 else 42
            }
            val nearSpeed = if (isStorm) 1060f else 780f
            for (i in 0 until nearCount) {
                val rx = ((i * 193.7f + t * slant * 10.5f) % (w + 140f)) - 70f
                val ry = ((i * 137.3f + t * nearSpeed) % (h + 140f)) - 70f
                drawLine(
                    color = Color(0x9AE0F4FF),
                    start = Offset(rx, ry),
                    end = Offset(rx - slant * 1.1f, ry + 32f),
                    strokeWidth = if (isStorm) 2.5f else 1.8f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Soft glowing multi-size winter snowflakes during Season.DINGIN!
        if (state.season == Season.DINGIN) {
            val snowCount = if (isLowRam) 28 else if (isBalanced) 44 else 62
            for (i in 0 until snowCount) {
                val sx = ((i * 179.3f + sin(t * 1.4f + i) * 36f + t * state.windStrength * 26f) % (w + 60f) + w + 60f) % (w + 60f) - 30f
                val sy = ((i * 127.9f + t * (54f + (i % 4) * 16f)) % (h + 60f)) - 30f
                val sr = 2.2f + (i % 3) * 1.2f
                if (i % 4 == 0) {
                    drawCircle(Color(0x36FFFFFF), sr * 2.4f, Offset(sx, sy))
                }
                drawCircle(Color(0xE8FFFFFF), sr, Offset(sx, sy))
            }
        }

        // Drifting Sakura blossom petals (Season.SEMI) & Autumn maple leaves (Season.GUGUR)
        if ((state.season == Season.SEMI || state.season == Season.GUGUR) && state.weather != WeatherType.BADAI) {
            val isSpring = state.season == Season.SEMI
            val petalCount = if (isLowRam) 12 else if (isBalanced) 18 else 26
            for (i in 0 until petalCount) {
                val px = ((i * 211.7f + sin(t * 1.2f + i * 0.8f) * 36f + t * (28f + state.windStrength * 44f)) % (w + 80f) + w + 80f) % (w + 80f) - 40f
                val py = ((i * 149.3f + t * (36f + (i % 3) * 12f)) % (h + 80f)) - 40f
                val col = if (isSpring) {
                    if (i % 2 == 0) Color(0xC8FFB8D2) else Color(0xB8FFE6F0)
                } else {
                    if (i % 2 == 0) Color(0xD8E67E22) else Color(0xD8F5B041)
                }
                val pw = if (isSpring) 7f else 9.5f
                val ph = if (isSpring) 4.4f else 5.8f
                drawOval(col, Offset(px, py), Size(pw, ph))
            }
        }

        // Translucent swirling wind ribbons in BERANGIN / BADAI
        if (state.weather == WeatherType.BERANGIN || state.weather == WeatherType.BADAI) {
            val windCount = if (isLowRam) 3 else 6
            for (i in 0..windCount) {
                val wx = ((i * 270f + t * (220f + state.windStrength * 95f)) % (w + 260f)) - 130f
                val wy = (i * 110f + 54f) % h
                scratchOverlayPath.reset()
                scratchOverlayPath.moveTo(wx, wy)
                scratchOverlayPath.quadraticTo(wx + 48f, wy - 14f, wx + 98f, wy + 2f)
                drawPath(scratchOverlayPath, Color.White.copy(alpha = 0.28f), style = Stroke(2.4f, cap = StrokeCap.Round))
            }
        }

        // Directional FPS Solar Bloom + Optical Lens Flare Ghosts when facing sun on CERAH days!
        if (state.weather == WeatherType.CERAH && m in 390..1080) {
            val dayFrac = ((m - 360f) / 840f).coerceIn(0f, 1f)
            val sunAzimuth = -0.9f + dayFrac * 1.8f - state.cameraYaw
            val facingSun = cos(sunAzimuth)
            if (facingSun > 0.32f) {
                val flareStrength = ((facingSun - 0.32f) / 0.68f).coerceIn(0f, 1f)
                val sunX = w * 0.5f + sin(sunAzimuth) * w * 0.46f
                val horizonApprox = if (state.isFirstPerson) h * 0.46f else h * 0.22f
                val sunY = (horizonApprox - sin(dayFrac * PI.toFloat()) * (horizonApprox * 0.72f) - 14f).coerceIn(-40f, h * 0.55f)
                val cx = w * 0.5f
                val cy = h * 0.5f
                val bloomCol = if (m >= 970 || m < 440) Color(0xFFFFB266) else Color(0xFFFFF4BD)

                // Wide golden atmospheric bloom aura
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(bloomCol.copy(alpha = 0.26f * flareStrength), bloomCol.copy(alpha = 0.08f * flareStrength), Color.Transparent),
                        Offset(sunX, sunY),
                        w * 0.36f
                    ),
                    radius = w * 0.36f,
                    center = Offset(sunX, sunY)
                )

                // Soft optical lens-flare bokeh discs aligned along the sun -> screen-center axis
                val flareSpecs = listOf(
                    Triple(0.32f, 22f, Color(0x42FFF6BA)),
                    Triple(0.65f, 38f, Color(0x2EFFD88A)),
                    Triple(1.18f, 16f, Color(0x30A6E8FF)),
                    Triple(1.48f, 46f, Color(0x24FFE099)),
                    Triple(1.78f, 24f, Color(0x28FFD4B8))
                )
                for ((stepFrac, rBase, fCol) in flareSpecs) {
                    val fx = sunX + (cx - sunX) * stepFrac
                    val fy = sunY + (cy - sunY) * stepFrac
                    val rad = rBase * (0.75f + 0.35f * flareStrength)
                    drawCircle(
                        color = fCol.copy(alpha = fCol.alpha * flareStrength),
                        radius = rad,
                        center = Offset(fx, fy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f * flareStrength),
                        radius = rad,
                        center = Offset(fx, fy),
                        style = Stroke(1.3f)
                    )
                }
            } else if (!isLowRam) {
                // Warm oblique morning/afternoon god-ray beams when sun is angled across the sky
                for (r in 0..2) {
                    val beamX = w * (0.14f + r * 0.28f) + sin(t * 0.35f + r) * 18f
                    scratchOverlayPath.reset()
                    scratchOverlayPath.moveTo(beamX, 0f)
                    scratchOverlayPath.lineTo(beamX + 115f, 0f)
                    scratchOverlayPath.lineTo(beamX + 268f, h)
                    scratchOverlayPath.lineTo(beamX + 118f, h)
                    scratchOverlayPath.close()
                    drawPath(
                        scratchOverlayPath,
                        brush = Brush.verticalGradient(
                            listOf(Color(0x18FFF6C4), Color.Transparent),
                            startY = 0f,
                            endY = h * 0.85f
                        )
                    )
                }
            }
        }

        // Time-of-day atmospheric color grading (Dawn -> Bright Day -> Warm Golden Sunset -> Cozy Starry Night)
        val tintColor = when {
            m < 450 -> Color(0x26FFB770) // Soft rose-gold dawn
            m < 950 -> Color.Transparent  // Crisp bright daylight
            m < 1135 -> {
                val frac = (m - 950) / 185f
                Color(0xFFFF8C42).copy(alpha = frac * 0.24f) // Warm golden-hour sunset
            }
            else -> {
                val frac = ((m - 1135) / 180f).coerceIn(0f, 1f)
                lerp(Color(0x38FF8C42), Color(0x6218294A), frac) // Cozy evening dusk
            }
        }
        if (tintColor != Color.Transparent) {
            drawRect(tintColor, Offset.Zero, Size(w, h))
        }

        // Soft glowing fireflies drifting across screen at dusk/night!
        if (m >= 1040 && state.weather != WeatherType.BADAI) {
            val fireflyCount = if (isLowRam) 8 else if (isBalanced) 12 else 17
            for (f in 0..fireflyCount) {
                val fx = ((f * 173f + sin(t * 0.9f + f * 1.4f) * 48f) % w + w) % w
                val fy = ((f * 119f + cos(t * 1.1f + f * 1.8f) * 38f) % h + h) % h
                val glow = 0.35f + 0.65f * abs(sin(t * 2.8f + f))
                drawCircle(Color(0x36FFF08A).copy(alpha = glow * 0.32f), 14f, Offset(fx, fy))
                drawCircle(Color(0xFFFFFAAD).copy(alpha = glow), 3.3f, Offset(fx, fy))
            }
        }

        // Storm cloud cool dim & occasional lightning flash
        if (state.weather == WeatherType.BADAI) {
            drawRect(Color(0x2A1B2A3D), Offset.Zero, Size(w, h))
        }
        if (state.lightningFlash > 0.01f) {
            drawRect(Color.White.copy(alpha = state.lightningFlash * 0.48f), Offset.Zero, Size(w, h))
        }

        // Soft cinematic edge vignette framing the 3D scene while keeping center crystal crisp
        if (!isLowRam) {
            val vigColor = if (m >= 1120 || state.weather == WeatherType.BADAI) Color(0x3C0C1628) else Color(0x2226190E)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Transparent, vigColor),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.72f
                ),
                topLeft = Offset.Zero,
                size = Size(w, h)
            )
        }
    }
}
