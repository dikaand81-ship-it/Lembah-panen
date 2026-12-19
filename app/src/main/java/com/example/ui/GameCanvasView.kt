package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.*
import com.example.render.CharacterAndAnimalRenderer.drawAtmosphereAndWeatherOverlay
import com.example.render3d.*
import com.example.render3d.World3DBuilder.drawSkyDome3D
import kotlin.math.abs

/**
 * True-3D Perspective Orbiting World Canvas for Lembah Panen!
 * - Real 3D FOV perspective camera with 360° touch-drag orbit, vertical tilt & pinch zoom
 * - 3D sky dome with moving sun/moon & 360° misty mountains
 * - Continuous 3D terrain heightfield (northern hills, sunken river canyon, arched 3D bridges, farm terrace)
 * - Lambertian + hemispheric 3D sun lighting, backface culling, aerial perspective fog & Painter's Z-sorting
 */
@Composable
fun GameCanvasView(
    state: GameWorldUiState,
    onOrbitCamera: (Float, Float) -> Unit = { _, _ -> },
    onZoomCamera: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.WHITE
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(210, 30, 18, 10))
        }
    }
    val shopTagPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.rgb(48, 28, 12)
        }
    }
    val floatPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(5f, 0f, 2f, android.graphics.Color.argb(220, 26, 14, 8))
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (abs(pan.x) > 0.5f || abs(pan.y) > 0.5f) {
                        onOrbitCamera(-pan.x * 0.0052f, pan.y * 0.0036f)
                    }
                    if (abs(zoom - 1f) > 0.005f) {
                        onZoomCamera(zoom)
                    }
                }
            }
    ) {
        val m = state.minuteOfDay
        val isEvening = m >= 1045

        if (state.currentInterior != InteriorRoomType.NONE) {
            // Walkable True-3D Building Interior Room (FPS eye-level or 3D cutaway!)
            val baseDist = if (state.currentInterior == InteriorRoomType.RED_BARN) 490f else 445f
            val camDist = if (state.isFirstPerson) 0f else (baseDist / state.cameraZoom.coerceIn(0.68f, 1.48f))
            val eyeTarget = if (state.isFirstPerson) {
                val bob = state.player.stepHopZ * 0.56f
                Vec3(state.player.x, 48f + bob, state.player.y)
            } else {
                Vec3(state.cameraX, 26f, state.cameraY)
            }
            val camera = Camera3D(
                target = eyeTarget,
                yawRad = state.cameraYaw,
                pitchRad = state.cameraPitch,
                distance = camDist,
                screenW = size.width,
                screenH = size.height
            )
            if (state.currentInterior == InteriorRoomType.FARMHOUSE) {
                HouseRoom3DBuilder.drawHouseBackdrop(this, state)
            } else {
                BuildingInteriors3DBuilder.drawBackdrop(this, state.currentInterior, state)
            }

            val isNight = m >= 1100 || m < 350
            val hasHearthGlow = state.currentInterior == InteriorRoomType.FARMHOUSE && state.ownedFurniture.contains("fireplace_stone")
            val scene = Scene3DCollector(
                camera = camera,
                sunDir = Vec3(0.40f, 0.86f, 0.34f).normalized(),
                ambientSky = when {
                    isNight && hasHearthGlow -> Color(0xFFB88862)
                    isNight -> Color(0xFF9C846E)
                    else -> Color(0xFFFFDFB5)
                },
                fogColor = if (isNight) Color(0xFF261E2B) else Color(0xFF3E291B),
                isEvening = isEvening,
                sunTint = when {
                    isNight && hasHearthGlow -> Color(0xFFFFC16E)
                    isNight -> Color(0xFFFFCC85)
                    else -> Color(0xFFFFF4D6)
                },
                groundBounce = Color(0xFF945F38),
                quality = state.graphicsQuality
            )
            if (state.currentInterior == InteriorRoomType.FARMHOUSE) {
                HouseRoom3DBuilder.addHouseRoom3D(
                    scene = scene,
                    state = state,
                    labelPaint = labelPaint,
                    floatPaint = floatPaint
                )
            } else {
                BuildingInteriors3DBuilder.addInterior3D(
                    scene = scene,
                    state = state,
                    labelPaint = labelPaint,
                    floatPaint = floatPaint
                )
            }
            scene.flushTo(this)
            // Soft cozy interior edge vignette (skip full-screen radial shader on 3/4GB RAM profile)
            if (state.graphicsQuality != GraphicsQuality.LOW_RAM) {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, if (isNight) Color(0x36120B08) else Color(0x1E26160D)),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = maxOf(size.width, size.height) * 0.72f
                    ),
                    topLeft = androidx.compose.ui.geometry.Offset.Zero,
                    size = size
                )
            }
            if (state.isFirstPerson) {
                FirstPersonViewmodelRenderer.drawFirstPersonHandsAndTool(this, state)
            }
            return@Canvas
        }

        // Compute true 3D elevation at eye/target so camera smoothly climbs hills & arched bridges!
        val focusX = if (state.isFirstPerson) state.player.x else state.cameraX
        val focusY = if (state.isFirstPerson) state.player.y else state.cameraY
        val targetGroundY = ValleyHeightfield.heightAt(focusX, focusY, state.weather, state.riverFloodLevel)
        val camDist = if (state.isFirstPerson) 0f else (640f / state.cameraZoom.coerceIn(0.68f, 1.48f))
        val eyeHeight = if (state.isFirstPerson) 48f + state.player.stepHopZ * 0.56f else 26f

        val camera = Camera3D(
            target = Vec3(focusX, targetGroundY + eyeHeight, focusY),
            yawRad = state.cameraYaw,
            pitchRad = state.cameraPitch,
            distance = camDist,
            screenW = size.width,
            screenH = size.height
        )

        // 1. 360° 3D Sky Dome, Glowing Sun/Moon, Drifting Horizon Clouds & Distant Mountain Ring
        drawSkyDome3D(state, camera)

        // 2. Dynamic Time-of-Day & Weather 3D Lighting Palette
        val sunDir = ValleyHeightfield.sunDirection(m)
        val ambientSky = when {
            state.weather == WeatherType.BADAI -> Color(0xFF6B8094)
            state.weather == WeatherType.HUJAN -> Color(0xFF8AA8BC)
            m >= 1120 -> Color(0xFF3A5288)
            m >= 970 -> Color(0xFFFFA566)
            m < 450 -> Color(0xFFFFC7A0)
            else -> Color(0xFF8ED8FF)
        }
        val fogColor = when {
            state.weather == WeatherType.BADAI -> Color(0xFF6B7F94)
            state.weather == WeatherType.HUJAN -> Color(0xFF9EB5C4)
            m >= 1120 -> Color(0xFF2E3F66)
            m >= 970 -> Color(0xFFF2B679)
            m < 450 -> Color(0xFFF5C99E)
            else -> Color(0xFFCDEBF7)
        }
        val sunTint = when {
            state.weather == WeatherType.BADAI -> Color(0xFFB5C7D9)
            state.weather == WeatherType.HUJAN -> Color(0xFFCDE0EB)
            m >= 1120 -> Color(0xFF9AB8FF)
            m >= 970 -> Color(0xFFFFB266)
            m < 450 -> Color(0xFFFFD8AC)
            else -> Color(0xFFFFF6DE)
        }
        val groundBounce = when {
            state.season == Season.DINGIN -> Color(0xFFA8C2D6)
            state.season == Season.GUGUR -> Color(0xFF8C7D3D)
            m >= 1120 -> Color(0xFF233647)
            else -> Color(0xFF4F783A)
        }

        val scene = Scene3DCollector(
            camera = camera,
            sunDir = sunDir,
            ambientSky = ambientSky,
            fogColor = fogColor,
            isEvening = isEvening,
            sunTint = sunTint,
            groundBounce = groundBounce,
            quality = state.graphicsQuality
        )

        // 3. 3D Heightfield Terrain Mesh, Sunken River Canyon, Translucent 3D Water & Pond Lilies
        World3DBuilder.addTerrainMesh3D(scene, state)

        // 4. 3D Raised Timber Farm Terrace & 96 Individual 3D Extruded Soil Bed Prisms
        CropAndEntity3DRenderer.addFarmFieldAndPlots3D(scene, state)

        // 5. Full 4-Sided 3D Buildings, Roofs, Silos, Arched Bridges, Windmills, Gazebo, Fountain, Lamps, Rocks & Trees
        World3DBuilder.addAllWorldStructures3D(scene, state)

        // 6. 3D Wildflowers, Meadow Grass & Fluttering Butterflies
        CropAndEntity3DRenderer.addMeadowFloraAndButterflies3D(scene, state)

        // 7. 3D Crops, Livestock, Villager NPCs + Shop Badges, Player, Fishing Line, Drops, Particles & Labels
        CropAndEntity3DRenderer.addCropsAnimalsCharactersAndFx3D(
            scene = scene,
            state = state,
            labelPaint = labelPaint,
            shopTagPaint = shopTagPaint,
            floatPaint = floatPaint
        )

        // 8. Painter's Algorithm Back-to-Front True-3D Flush!
        scene.flushTo(this)

        // 9. Screen-space Weather Rain/Storm Streaks, Lightning Flash, Sunbeams & Night Fireflies
        drawAtmosphereAndWeatherOverlay(state)

        // 10. Foreground First-Person Hands & Equipped Tool Viewmodel
        if (state.isFirstPerson) {
            FirstPersonViewmodelRenderer.drawFirstPersonHandsAndTool(this, state)
        }
    }
}
