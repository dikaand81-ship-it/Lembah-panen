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

        // Compute true 3D elevation at camera target so camera smoothly climbs hills & arched bridges!
        val targetGroundY = ValleyHeightfield.heightAt(state.cameraX, state.cameraY, state.weather, state.riverFloodLevel)
        val camDist = (640f / state.cameraZoom.coerceIn(0.68f, 1.48f))

        val camera = Camera3D(
            target = Vec3(state.cameraX, targetGroundY + 26f, state.cameraY),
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
            else -> Color(0xFF8FD6FF)
        }
        val fogColor = when {
            state.weather == WeatherType.BADAI -> Color(0xFF6B7F94)
            state.weather == WeatherType.HUJAN -> Color(0xFF9EB5C4)
            m >= 1120 -> Color(0xFF2E3F66)
            m >= 970 -> Color(0xFFF2B679)
            else -> Color(0xFFCDEBF7)
        }

        val scene = Scene3DCollector(
            camera = camera,
            sunDir = sunDir,
            ambientSky = ambientSky,
            fogColor = fogColor,
            isEvening = isEvening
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
    }
}
