package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.audio.FarmSfx
import com.example.data.*
import kotlin.math.*
import kotlin.random.Random

class PhysicsEngine {
    private var nextId = 1L
    private var minuteAccumulator = 0f
    private var smokeAccumulator = 0f
    private var weatherParticleAccumulator = 0f
    private var lightningTimer = 7f
    private var houseDoorCooldown = 0f

    fun resetHouseDoorCooldown(seconds: Float = 1.6f) {
        houseDoorCooldown = seconds
    }

    fun triggerJump(state: GameWorldUiState): GameWorldUiState {
        if (state.activeOverlay != ActiveOverlay.NONE || state.fishing.active || state.player.isAirborne) {
            return state
        }
        val puffs = if (state.graphicsQuality == GraphicsQuality.LOW_RAM) 2 else 4
        val newParticles = state.particles.toMutableList()
        repeat(puffs) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            newParticles.add(
                Particle(
                    x = state.player.x + cos(ang) * 6f,
                    y = state.player.y + sin(ang) * 6f,
                    z = 2f,
                    vx = cos(ang) * (24f + Random.nextFloat() * 26f),
                    vy = sin(ang) * (24f + Random.nextFloat() * 26f),
                    vz = 28f + Random.nextFloat() * 18f,
                    size = 4.6f,
                    color = Color(0xCCEDE1C9),
                    life = 0.34f,
                    maxLife = 0.34f,
                    kind = ParticleKind.SMOKE
                )
            )
        }
        return state.copy(
            player = state.player.copy(jumpVz = 290f, isAirborne = true),
            particles = newParticles
        )
    }

    fun step(
        state: GameWorldUiState,
        dtRaw: Float,
        joyX: Float,
        joyY: Float
    ): GameWorldUiState {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        val paused = state.activeOverlay != ActiveOverlay.NONE
        val newWorldTime = state.worldTime + dt
        if (!paused) {
            houseDoorCooldown = (houseDoorCooldown - dt).coerceAtLeast(0f)
        }

        // Wind, river flood level & storm lightning always update smoothly
        val globalWind = WorldConfig.windField(state.player.x, state.player.y, newWorldTime, state.weather)
        val targetFlood = when (state.weather) {
            WeatherType.BADAI -> 0.96f
            WeatherType.HUJAN -> 0.62f
            WeatherType.BERAWAN -> 0.14f
            WeatherType.CERAH, WeatherType.BERANGIN -> 0f
        }
        val floodRate = if (targetFlood > state.riverFloodLevel) 0.048f else 0.022f
        val floodLevel = (state.riverFloodLevel + (targetFlood - state.riverFloodLevel) * (dt * floodRate * 2.5f))
            .coerceIn(0f, 1f)

        var lightning = (state.lightningFlash - dt * 2.8f).coerceAtLeast(0f)
        if (state.weather == WeatherType.BADAI) {
            lightningTimer -= dt
            if (lightningTimer <= 0f) {
                lightning = 0.85f
                lightningTimer = Random.nextFloat() * 7f + 5f
            }
        }

        val hitShakeTimer = (state.hitShakeTimer - dt).coerceAtLeast(0f)

        if (paused) {
            return state.copy(
                worldTime = newWorldTime,
                windStrength = globalWind,
                riverFloodLevel = floodLevel,
                lightningFlash = lightning,
                hitShakeTimer = hitShakeTimer
            )
        }

        // Advance in-game clock (1 in-game minute every 1.25 real seconds)
        minuteAccumulator += dt
        var minuteOfDay = state.minuteOfDay
        if (minuteAccumulator >= 1.25f) {
            minuteAccumulator -= 1.25f
            minuteOfDay = (minuteOfDay + 1).coerceAtMost(1440)
        }

        if (state.currentInterior != InteriorRoomType.NONE) {
            return stepInteriorRoom(
                state = state,
                dt = dt,
                joyX = joyX,
                joyY = joyY,
                newWorldTime = newWorldTime,
                windStrength = globalWind,
                floodLevel = floodLevel,
                lightning = lightning,
                minuteOfDay = minuteOfDay,
                hitShakeTimer = hitShakeTimer
            )
        }

        // 1. Player kinematics with camera-relative 3D movement, sprint stamina, jump gravity, soil mud drag & flood riverbank interaction
        val isRaining = state.weather == WeatherType.HUJAN || state.weather == WeatherType.BADAI
        val isFishing = state.fishing.active
        val standingPlotCoord = WorldConfig.findPlotAt(state.player.x, state.player.y)
        val standingPlot = standingPlotCoord?.let { (c, r) -> state.plots.firstOrNull { it.col == c && it.row == r } }
        val mudDrag = if (standingPlot != null && standingPlot.puddleDepth > 0.25f) 0.84f else 1f
        val inputMag = hypot(joyX, joyY).coerceAtMost(1f)
        val activelySprinting = state.isSprinting && state.stamina > 2f && !isFishing && inputMag > 0.08f
        val sprintMult = if (activelySprinting) 1.55f else 1f
        var stamina = state.stamina
        var isSprinting = state.isSprinting
        if (activelySprinting) {
            stamina = (stamina - 18f * dt).coerceAtLeast(0f)
            if (stamina <= 0.1f) {
                isSprinting = false
            }
        } else {
            stamina = (stamina + 26f * dt).coerceAtMost(100f)
        }
        val maxSpeed = when {
            isFishing -> 0f
            isRaining -> 216f * mudDrag * sprintMult
            else -> 262f * mudDrag * sprintMult
        }

        // Project virtual joystick (screen-space) onto the 3D camera's XZ forward & right basis!
        val cosYaw = cos(state.cameraYaw)
        val sinYaw = sin(state.cameraYaw)
        val worldJoyX = joyX * cosYaw + joyY * sinYaw
        val worldJoyZ = -joyX * sinYaw + joyY * cosYaw

        val targetVx = if (inputMag > 0.08f) worldJoyX * maxSpeed else 0f
        val targetVy = if (inputMag > 0.08f) worldJoyZ * maxSpeed else 0f

        val accel = if (inputMag > 0.08f) 13.5f else 11.5f
        var vx = state.player.vx + (targetVx - state.player.vx) * (accel * dt).coerceAtMost(1f)
        var vy = state.player.vy + (targetVy - state.player.vy) * (accel * dt).coerceAtMost(1f)
        if (hypot(vx, vy) < 3f && inputMag <= 0.08f) {
            vx = 0f
            vy = 0f
        }

        val (nx, ny) = moveWithCollisions(state.player.x, state.player.y, vx * dt, vy * dt, 18f, state.weather, floodLevel)
        val speed = hypot(vx, vy)

        val facing = if (state.isFirstPerson && inputMag <= 0.15f) {
            val fx = -sinYaw
            val fz = -cosYaw
            if (abs(fx) > abs(fz)) {
                if (fx < 0f) FacingDir.LEFT else FacingDir.RIGHT
            } else {
                if (fz < 0f) FacingDir.UP else FacingDir.DOWN
            }
        } else if (inputMag > 0.15f) {
            if (abs(worldJoyX) > abs(worldJoyZ)) {
                if (worldJoyX < 0f) FacingDir.LEFT else FacingDir.RIGHT
            } else {
                if (worldJoyZ < 0f) FacingDir.UP else FacingDir.DOWN
            }
        } else {
            state.player.facing
        }

        val walkPhase = if (speed > 12f && !state.player.isAirborne) state.player.walkPhase + dt * (speed * 0.065f) else state.player.walkPhase
        var isAirborne = state.player.isAirborne
        var jumpVz = state.player.jumpVz
        var stepHopZ = state.player.stepHopZ
        var landedNow = false
        if (isAirborne) {
            jumpVz -= 820f * dt
            stepHopZ += jumpVz * dt
            if (stepHopZ <= 0f) {
                stepHopZ = 0f
                jumpVz = 0f
                isAirborne = false
                landedNow = true
            }
        } else {
            stepHopZ = if (speed > 12f) abs(sin(walkPhase)) * (if (activelySprinting) 7.5f else 5.5f) else 0f
        }

        var swingProg = state.player.toolSwingProgress
        var swingActive = state.player.toolSwingActive
        if (swingActive) {
            swingProg += dt * 4.2f
            if (swingProg >= 1f) {
                swingProg = 0f
                swingActive = false
            }
        }

        var blinkTimer = state.player.blinkTimer - dt
        if (blinkTimer <= -0.14f) {
            blinkTimer = 2.6f + Random.nextFloat() * 2.8f
        }

        val newPlayer = state.player.copy(
            x = nx,
            y = ny,
            vx = vx,
            vy = vy,
            facing = facing,
            walkPhase = walkPhase,
            stepHopZ = stepHopZ,
            jumpVz = jumpVz,
            isAirborne = isAirborne,
            toolSwingProgress = swingProg,
            toolSwingActive = swingActive,
            blinkTimer = blinkTimer
        )

        // Smooth camera with subtle velocity look-ahead
        val camTargetX = (nx + vx * 0.22f).coerceIn(320f, WorldConfig.WORLD_W - 320f)
        val camTargetY = (ny + vy * 0.18f).coerceIn(WorldConfig.MOUNTAIN_MIN_Y, WorldConfig.WORLD_H - 220f)
        val camX = state.cameraX + (camTargetX - state.cameraX) * (dt * 6.8f).coerceAtMost(1f)
        val camY = state.cameraY + (camTargetY - state.cameraY) * (dt * 6.8f).coerceAtMost(1f)

        // 2. Auto-irrigation coverage map from placed sprinklers + soil physics (moisture, puddling, compaction, weathering) + wind waves!
        val irrigatedCoords = HashSet<Pair<Int, Int>>()
        val sprinklerLocations = mutableListOf<Triple<Float, Float, Int>>()
        for (p in state.plots) {
            if (p.sprinklerLevel > 0) {
                val (sx, sy) = WorldConfig.plotCenter(p.col, p.row)
                sprinklerLocations.add(Triple(sx, sy, p.sprinklerLevel))
                if (p.sprinklerLevel == 1) {
                    irrigatedCoords.add(Pair(p.col, p.row))
                    irrigatedCoords.add(Pair(p.col + 1, p.row))
                    irrigatedCoords.add(Pair(p.col - 1, p.row))
                    irrigatedCoords.add(Pair(p.col, p.row + 1))
                    irrigatedCoords.add(Pair(p.col, p.row - 1))
                } else {
                    for (dc in -1..1) for (dr in -1..1) {
                        irrigatedCoords.add(Pair(p.col + dc, p.row + dr))
                    }
                }
            }
        }

        val playerTile = WorldConfig.findPlotAt(nx, ny)
        val newParticles = state.particles.toMutableList()
        val newFloats = state.floatingTexts.toMutableList()
        val maxParticles = if (state.graphicsQuality == GraphicsQuality.LOW_RAM) 55 else 95

        // Landing dust puff & sprint footstep dust puffs
        if (landedNow && newParticles.size < maxParticles) {
            val puffs = if (state.graphicsQuality == GraphicsQuality.LOW_RAM) 2 else 4
            repeat(puffs) {
                val ang = Random.nextFloat() * 2f * PI.toFloat()
                newParticles.add(Particle(nx + cos(ang) * 7f, ny + sin(ang) * 7f, 2f, cos(ang) * 38f, sin(ang) * 38f, 20f, 4.8f, Color(0xCCD9CCAF), 0.30f, 0.30f, ParticleKind.SMOKE))
            }
        } else if (activelySprinting && !isAirborne && speed > 140f && newParticles.size < maxParticles && Random.nextFloat() < dt * 10f) {
            newParticles.add(
                Particle(nx + (Random.nextFloat() - 0.5f) * 8f, ny + (Random.nextFloat() - 0.5f) * 8f, 1.5f, -vx * 0.14f, -vy * 0.14f, 14f, 3.8f, Color(0xA8DFD1B4), 0.28f, 0.28f, ParticleKind.SMOKE)
            )
        }

        // Sprinkler gentle spinning water mist droplets
        if (sprinklerLocations.isNotEmpty() && newParticles.size < maxParticles) {
            for ((sx, sy, sLv) in sprinklerLocations) {
                if (newParticles.size >= maxParticles) break
                if (Random.nextFloat() < dt * (if (sLv >= 2) 5.5f else 3.2f)) {
                    val angle = newWorldTime * 4.2f + (if (sLv >= 2) Random.nextFloat() * 3.14f else 0f)
                    val spd = if (sLv >= 2) 68f else 48f
                    newParticles.add(
                        Particle(
                            x = sx,
                            y = sy,
                            z = 16f,
                            vx = cos(angle) * spd,
                            vy = sin(angle) * spd,
                            vz = 54f,
                            size = 3.8f,
                            color = if (sLv >= 2) Color(0xFFA8ECFF) else Color(0xFF7FD5FF),
                            life = 0.42f,
                            maxLife = 0.42f,
                            kind = ParticleKind.WATER_DROP
                        )
                    )
                }
            }
        }

        var healthSum = 0f
        var healthCount = 0
        var spouseWateredCoord: Pair<Int, Int>? = null
        if (state.spouseNpcId.isNotBlank() && minuteOfDay in 410..620 && !isRaining && Random.nextFloat() < dt * 0.35f) {
            val dryPlot = state.plots.firstOrNull { it.cropId.isNotEmpty() && it.moisture < 0.55f }
            if (dryPlot != null) {
                spouseWateredCoord = Pair(dryPlot.col, dryPlot.row)
                val (spx, spy) = WorldConfig.plotCenter(dryPlot.col, dryPlot.row)
                newFloats.add(FloatingText("♥ Disiram Pasangan", spx, spy - 28f, Color(0xFFFFB5D6)))
                repeat(4) {
                    newParticles.add(Particle(spx, spy, 10f, (Random.nextFloat() - 0.5f) * 50f, (Random.nextFloat() - 0.5f) * 50f, 65f, 4f, Color(0xFF8BE8FF), 0.5f, 0.5f, ParticleKind.WATER_DROP))
                }
            }
        }
        val updatedPlots = state.plots.map { plot ->
            val isIrrigated = Pair(plot.col, plot.row) in irrigatedCoords
            val isPlayerStanding = playerTile != null && playerTile.first == plot.col && playerTile.second == plot.row
            if (!plot.tilled &&
                plot.cropId.isEmpty() &&
                !plot.hasWeed &&
                !isRaining &&
                !isIrrigated &&
                !isPlayerStanding &&
                plot.puddleDepth == 0f &&
                plot.compaction == 0f &&
                plot.moisture <= 0.0505f &&
                plot.health >= 0.9999f &&
                plot.swayAngle == 0f &&
                plot.swayVelocity == 0f &&
                plot.bounceScale >= 0.9999f
            ) {
                return@map plot
            }

            val (px, py) = WorldConfig.plotCenter(plot.col, plot.row)
            val localWind = WorldConfig.windField(px, py, newWorldTime, state.weather)

            var moisture = if (spouseWateredCoord?.first == plot.col && spouseWateredCoord.second == plot.row) 0.90f else plot.moisture
            var puddleDepth = plot.puddleDepth
            var compaction = plot.compaction

            if (isRaining) {
                val rainInflow = if (state.weather == WeatherType.BADAI) 0.145f else 0.075f
                moisture = (moisture + dt * rainInflow).coerceAtMost(1f)
                if (moisture > 0.80f) {
                    val puddleRate = if (state.weather == WeatherType.BADAI) 0.062f else 0.028f
                    puddleDepth = (puddleDepth + dt * puddleRate).coerceAtMost(1f)
                }
                // Heavy rain slowly packs down exposed topsoil
                val rainCompact = if (state.weather == WeatherType.BADAI) 0.011f else 0.0045f
                compaction = (compaction + dt * rainCompact).coerceAtMost(1f)
            } else {
                // Sunshine & dry wind evaporate puddles first, then dry out soil moisture
                val dryMultiplier = 1f + abs(localWind) * 0.35f
                if (puddleDepth > 0f) {
                    val puddleEvap = (state.weather.evapRate * 2.4f + abs(localWind) * 0.008f) * dryMultiplier
                    puddleDepth = (puddleDepth - dt * puddleEvap).coerceAtLeast(0f)
                } else {
                    moisture = (moisture - dt * state.weather.evapRate * 0.42f * dryMultiplier).coerceAtLeast(0.05f)
                }
            }

            // Sprinklers maintain steady healthy moisture without creating puddles
            if (isIrrigated && moisture < 0.78f) {
                moisture = (moisture + dt * 0.085f).coerceAtMost(0.78f)
            }

            // Footstep compaction when walking across the plot (wetter soil compacts faster!)
            if (isPlayerStanding && speed > 18f) {
                val stepCompact = if (moisture > 0.65f || puddleDepth > 0.15f) 0.16f else 0.075f
                compaction = (compaction + dt * stepCompact).coerceAtMost(1f)
                if (puddleDepth > 0.25f && Random.nextFloat() < dt * 7f && newParticles.size < maxParticles) {
                    newParticles.add(
                        Particle(px, py, 2f, (Random.nextFloat() - 0.5f) * 65f, (Random.nextFloat() - 0.5f) * 55f, 75f, 4f, Color(0xFF9ACCE8), 0.38f, 0.38f, ParticleKind.WATER_DROP)
                    )
                }
            }

            // Crop health & weathering affected by moisture, puddles (waterlogging), compaction & weeds
            var health = plot.health
            var growth = plot.growth
            var stage = plot.stage
            if (plot.cropId.isNotEmpty()) {
                var healthDelta = 0f
                if (moisture < 0.20f) healthDelta -= 0.022f           // Parched soil wilt
                if (puddleDepth > 0.58f) healthDelta -= 0.020f        // Root waterlogging from heavy puddles
                if (compaction > 0.68f) healthDelta -= 0.015f         // Compacted crust choking roots
                if (plot.hasWeed) healthDelta -= 0.012f
                if (state.weather == WeatherType.BADAI && healthDelta < 0f) healthDelta -= 0.008f
                if (healthDelta == 0f && moisture in 0.32f..0.88f && puddleDepth < 0.45f && compaction < 0.55f) {
                    healthDelta = 0.022f                              // Healthy recovery
                }
                health = (health + healthDelta * dt).coerceIn(0.15f, 1f)

                if (stage < 4) {
                    val crop = GameCatalog.cropById[plot.cropId]
                    if (crop != null && moisture > 0.32f) {
                        val aerationFactor = (1f - compaction * 0.45f).coerceIn(0.5f, 1f)
                        val growthPerSec = (0.0085f / crop.daysToGrow) * (0.60f + moisture * 0.65f) * health * aerationFactor
                        growth = (growth + dt * growthPerSec).coerceAtMost(1f)
                        stage = (growth * 4f).toInt().coerceIn(0, 4)
                    }
                }
            } else {
                health = (health + dt * 0.04f).coerceAtMost(1f)
            }

            if (plot.tilled || plot.cropId.isNotEmpty()) {
                healthSum += health
                healthCount++
            }

            // Spatially-coherent wind wave + spring-pendulum sway physics for crops & weeds
            var swayAngle = plot.swayAngle
            var swayVel = plot.swayVelocity
            var bounce = plot.bounceScale + (1f - plot.bounceScale) * (dt * 8f).coerceAtMost(1f)

            if (plot.cropId.isNotEmpty() || plot.hasWeed) {
                val windSens = WorldConfig.cropWindSensitivity(plot.cropId)
                val stiffness = 24f
                val damping = 4.5f
                var torque = localWind * 7.2f * windSens - stiffness * swayAngle - damping * swayVel

                // Rain impact shudder & strong gust leaf/water shake
                if (isRaining && Random.nextFloat() < dt * (if (state.weather == WeatherType.BADAI) 6.5f else 2.8f)) {
                    swayVel += (Random.nextFloat() - 0.5f) * 4.2f
                }

                // Physical brushing when farmer walks through the crop!
                val dPlayer = WorldConfig.dist(nx, ny, px, py)
                if (dPlayer < 36f && speed > 18f) {
                    val pushDir = if (vx != 0f) sign(vx) else if (nx < px) 1f else -1f
                    torque += pushDir * (speed * 0.16f)
                }

                swayVel += torque * dt
                swayAngle = (swayAngle + swayVel * dt).coerceIn(-0.68f, 0.68f)
            } else {
                swayAngle = 0f
                swayVel = 0f
            }

            if (moisture == plot.moisture &&
                compaction == plot.compaction &&
                puddleDepth == plot.puddleDepth &&
                health == plot.health &&
                growth == plot.growth &&
                stage == plot.stage &&
                swayAngle == plot.swayAngle &&
                swayVel == plot.swayVelocity &&
                bounce == plot.bounceScale
            ) {
                plot
            } else {
                plot.copy(
                    moisture = moisture,
                    compaction = compaction,
                    puddleDepth = puddleDepth,
                    health = health,
                    growth = growth,
                    stage = stage,
                    swayAngle = swayAngle,
                    swayVelocity = swayVel,
                    bounceScale = bounce
                )
            }
        }
        val farmSoilHealthAvg = if (healthCount > 0) (healthSum / healthCount).coerceIn(0f, 1f) else 1f

        // 3. Feed pellets ballistic bounce physics
        val remainingPellets = mutableListOf<FeedPellet>()
        for (p in state.feedPellets) {
            var pz = p.z + p.vz * dt
            var pvz = p.vz - 420f * dt
            var pvx = p.vx
            var pvy = p.vy
            if (pz <= 0f) {
                pz = 0f
                pvz = -pvz * 0.35f
                if (abs(pvz) < 12f) pvz = 0f
                pvx *= 0.65f
                pvy *= 0.65f
            }
            val nLife = p.life - dt
            if (nLife > 0f) {
                remainingPellets.add(p.copy(x = p.x + pvx * dt, y = p.y + pvy * dt, z = pz, vx = pvx, vy = pvy, vz = pvz, life = nLife))
            }
        }

        // 4. Realistic Weather-Reactive Livestock Simulation (Chickens, Cows & Pigs!)
        val eatenPelletIds = mutableSetOf<Long>()
        val updatedAnimals = state.animals.mapIndexed { idx, animal ->
            var ax = animal.x
            var ay = animal.y
            var avx = animal.vx
            var avy = animal.vy
            var tx = animal.targetX
            var ty = animal.targetY
            var aiTimer = animal.aiTimer - dt
            var hunger = (animal.hunger - dt * 0.0022f).coerceAtLeast(0.05f)
            var fedToday = animal.fedToday
            var affection = animal.affection
            var wetness = animal.wetness
            var mood = animal.mood
            var behavior = animal.behavior
            var hasProduct = animal.hasProduct
            var hopZ = animal.hopZ + animal.hopVz * dt
            var hopVz = animal.hopVz - 480f * dt
            if (hopZ <= 0f) {
                hopZ = 0f
                hopVz = 0f
            }
            var emoteTimer = (animal.emoteTimer - dt).coerceAtLeast(0f)
            var emoteKind = if (emoteTimer > 0f) animal.emoteKind else ""

            // Seek nearest feed pellet first if hungry or not fed yet
            val nearestPellet = remainingPellets
                .filter { it.id !in eatenPelletIds }
                .minByOrNull { WorldConfig.dist(ax, ay, it.x, it.y) }

            val underCoopShelter = ax in 1790f..1965f && ay in 735f..805f
            val underBarnShelter = ax in 1445f..1665f && ay in 745f..820f
            val inPigMudPen = ax in 1475f..1770f && ay in 1365f..1575f

            if (nearestPellet != null && (!fedToday || hunger < 0.85f) && WorldConfig.dist(ax, ay, nearestPellet.x, nearestPellet.y) < 380f) {
                behavior = AnimalBehavior.SEEKING_FEED
                tx = nearestPellet.x
                ty = nearestPellet.y
                if (WorldConfig.dist(ax, ay, nearestPellet.x, nearestPellet.y) < 26f) {
                    eatenPelletIds.add(nearestPellet.id)
                    hunger = 1f
                    fedToday = true
                    mood = (mood + 0.20f).coerceAtMost(1f)
                    affection = (affection + 1).coerceAtMost(10)
                    hopVz = 135f
                    emoteTimer = 1.6f
                    emoteKind = "EAT"
                    newFloats.add(FloatingText("Nyam! ♥", ax, ay - 26f, Color(0xFFFFE066)))
                }
            } else {
                when (animal.type) {
                    AnimalType.CHICKEN -> {
                        if (isRaining) {
                            // Chickens dislike rain and scamper under coop veranda!
                            behavior = AnimalBehavior.HUDDLING_SHELTER
                            tx = 1840f + ((idx % 3) * 38f)
                            ty = 772f
                            if (!underCoopShelter) {
                                wetness = (wetness + dt * 0.14f).coerceAtMost(1f)
                                mood = (mood - dt * 0.025f).coerceAtLeast(0.25f)
                                if (Random.nextFloat() < dt * 1.4f && hopZ == 0f) {
                                    hopVz = 95f // Flapping to shelter
                                }
                            } else {
                                wetness = (wetness - dt * 0.08f).coerceAtLeast(0f)
                            }
                        } else {
                            wetness = (wetness - dt * 0.12f).coerceAtLeast(0f)
                            if (aiTimer <= 0f) {
                                aiTimer = 2.4f + Random.nextFloat() * 3.8f
                                val roll = Random.nextFloat()
                                behavior = when {
                                    state.weather == WeatherType.CERAH && roll < 0.36f -> AnimalBehavior.SUNBATHING
                                    roll < 0.78f -> AnimalBehavior.PECKING
                                    else -> AnimalBehavior.ROAMING
                                }
                                if (behavior != AnimalBehavior.SUNBATHING) {
                                    tx = 1750f + Random.nextFloat() * 420f
                                    ty = 795f + Random.nextFloat() * 410f
                                } else {
                                    tx = ax
                                    ty = ay
                                }
                            }
                            if (behavior == AnimalBehavior.SUNBATHING) {
                                mood = (mood + dt * 0.025f).coerceAtMost(1f)
                            } else if (behavior == AnimalBehavior.PECKING && Random.nextFloat() < dt * 0.85f && hopZ == 0f) {
                                hopVz = 62f // Quick peck hop!
                                if (newParticles.size < 110) {
                                    newParticles.add(
                                        Particle(ax, ay + 4f, 4f, (Random.nextFloat() - 0.5f) * 35f, -10f, 55f, 3.2f, Color(0xFF9C7245), 0.38f, 0.38f, ParticleKind.SOIL_CLOD)
                                    )
                                }
                            }
                        }
                    }

                    AnimalType.COW -> {
                        if (isRaining) {
                            // Cows calmly lumber beneath the Red Barn overhang
                            behavior = AnimalBehavior.HUDDLING_SHELTER
                            tx = 1485f + ((idx % 3) * 58f)
                            ty = 784f
                            if (!underBarnShelter) {
                                wetness = (wetness + dt * 0.11f).coerceAtMost(1f)
                                if (state.weather == WeatherType.BADAI) mood = (mood - dt * 0.018f).coerceAtLeast(0.35f)
                            } else {
                                wetness = (wetness - dt * 0.06f).coerceAtLeast(0f)
                            }
                        } else {
                            wetness = (wetness - dt * 0.10f).coerceAtLeast(0f)
                            if (aiTimer <= 0f) {
                                aiTimer = 3.2f + Random.nextFloat() * 4.5f
                                val roll = Random.nextFloat()
                                behavior = when {
                                    roll < 0.58f -> AnimalBehavior.GRAZING
                                    roll < 0.78f -> AnimalBehavior.DRINKING
                                    else -> AnimalBehavior.ROAMING
                                }
                                if (behavior == AnimalBehavior.DRINKING) {
                                    tx = 1425f + Random.nextFloat() * 80f
                                    ty = 845f + Random.nextFloat() * 65f
                                } else {
                                    tx = 1410f + Random.nextFloat() * 540f
                                    ty = 820f + Random.nextFloat() * 440f
                                }
                            }
                            if (behavior == AnimalBehavior.GRAZING) {
                                mood = (mood + dt * 0.015f).coerceAtMost(1f)
                            }
                        }
                    }

                    AnimalType.PIG -> {
                        if (state.weather == WeatherType.BADAI) {
                            // Lightning scares pigs toward barn shelter wall
                            behavior = AnimalBehavior.HUDDLING_SHELTER
                            tx = 1545f + ((idx % 2) * 52f)
                            ty = 805f
                            if (!underBarnShelter) {
                                mood = (mood - dt * 0.015f).coerceAtLeast(0.45f)
                            }
                        } else if (state.weather == WeatherType.HUJAN) {
                            // Pigs LOVE wallowing in rain mud puddles in their pen!
                            behavior = AnimalBehavior.MUD_WALLOWING
                            if (aiTimer <= 0f || !inPigMudPen) {
                                aiTimer = 2.6f + Random.nextFloat() * 2.8f
                                tx = 1545f + Random.nextFloat() * 145f
                                ty = 1425f + Random.nextFloat() * 95f
                            }
                            wetness = (wetness + dt * 0.16f).coerceAtMost(1f)
                            mood = (mood + dt * 0.045f).coerceAtMost(1f)
                            if (Random.nextFloat() < dt * 2.8f && newParticles.size < 110) {
                                newParticles.add(
                                    Particle(
                                        x = ax + (Random.nextFloat() - 0.5f) * 18f,
                                        y = ay + 4f,
                                        z = 5f,
                                        vx = (Random.nextFloat() - 0.5f) * 65f,
                                        vy = (Random.nextFloat() - 0.5f) * 50f,
                                        vz = 75f,
                                        size = 4.2f,
                                        color = Color(0xFF6B4728),
                                        life = 0.45f,
                                        maxLife = 0.45f,
                                        kind = ParticleKind.SOIL_CLOD
                                    )
                                )
                            }
                            // Joyful mud roll hop & truffle discovery bonus!
                            if (Random.nextFloat() < dt * 0.45f && hopZ == 0f) {
                                hopVz = 105f
                                if (!hasProduct && Random.nextFloat() < 0.08f) {
                                    hasProduct = true
                                    emoteTimer = 2.0f
                                    emoteKind = "TRUFFLE"
                                    newFloats.add(FloatingText("Truffle ditemukan!", ax, ay - 30f, Color(0xFFD8B888)))
                                }
                            }
                        } else {
                            wetness = (wetness - dt * 0.10f).coerceAtLeast(0f)
                            if (aiTimer <= 0f) {
                                aiTimer = 2.8f + Random.nextFloat() * 4.0f
                                val roll = Random.nextFloat()
                                behavior = if (roll < 0.65f) AnimalBehavior.FORAGING_TRUFFLE else AnimalBehavior.ROAMING
                                tx = 1480f + Random.nextFloat() * 285f
                                ty = 1365f + Random.nextFloat() * 205f
                            }
                            if (behavior == AnimalBehavior.FORAGING_TRUFFLE && Random.nextFloat() < dt * 0.5f && newParticles.size < 110) {
                                newParticles.add(
                                    Particle(ax, ay + 6f, 4f, (Random.nextFloat() - 0.5f) * 40f, -15f, 55f, 3.5f, Color(0xFF7D5636), 0.4f, 0.4f, ParticleKind.SOIL_CLOD)
                                )
                            }
                        }
                    }

                    AnimalType.SHEEP -> {
                        if (isRaining) {
                            wetness = (wetness + dt * 0.08f).coerceAtMost(0.65f)
                            behavior = AnimalBehavior.HUDDLING_SHELTER
                            tx = 1525f + (idx % 2) * 56f
                            ty = 795f + (idx % 2) * 18f
                        } else {
                            wetness = (wetness - dt * 0.12f).coerceAtLeast(0f)
                            if (aiTimer <= 0f) {
                                aiTimer = 3.1f + Random.nextFloat() * 4.2f
                                val roll = Random.nextFloat()
                                behavior = when {
                                    roll < 0.55f -> AnimalBehavior.GRAZING
                                    roll < 0.80f -> AnimalBehavior.ROAMING
                                    else -> AnimalBehavior.SUNBATHING
                                }
                                tx = 1540f + Random.nextFloat() * 440f
                                ty = 835f + Random.nextFloat() * 380f
                            }
                        }
                    }
                }
            }

            // Desired velocity toward target
            val dx = tx - ax
            val dy = ty - ay
            val dTarget = hypot(dx, dy)
            var steerX = 0f
            var steerY = 0f
            val movePause = behavior == AnimalBehavior.SUNBATHING || (behavior == AnimalBehavior.GRAZING && dTarget < 35f)
            if (dTarget > 16f && !movePause) {
                val spdMul = when {
                    nearestPellet != null -> 1.35f
                    behavior == AnimalBehavior.HUDDLING_SHELTER -> 1.25f
                    behavior == AnimalBehavior.MUD_WALLOWING -> 0.85f
                    else -> 1f
                }
                val spd = animal.type.baseSpeed * spdMul
                steerX = (dx / dTarget) * spd
                steerY = (dy / dTarget) * spd
            }

            // Soft separation from other animals
            for (j in state.animals.indices) {
                if (j == idx) continue
                val other = state.animals[j]
                val sdx = ax - other.x
                val sdy = ay - other.y
                val sd = hypot(sdx, sdy)
                if (sd in 0.1f..46f) {
                    val push = (46f - sd) * 2.4f
                    steerX += (sdx / sd) * push
                    steerY += (sdy / sd) * push
                }
            }

            // Inertia scaled by animal mass (chickens nimble, cows heavy & smooth)
            val responsiveness = (5.8f / animal.type.mass).coerceIn(1.8f, 8f)
            avx += (steerX - avx) * (responsiveness * dt).coerceAtMost(1f)
            avy += (steerY - avy) * (responsiveness * dt).coerceAtMost(1f)

            val (nax, nay) = moveWithCollisions(ax, ay, avx * dt, avy * dt, 16f, state.weather, floodLevel)
            ax = nax.coerceIn(WorldConfig.pastureBounds.left, WorldConfig.pastureBounds.right)
            ay = nay.coerceIn(WorldConfig.pastureBounds.top, WorldConfig.pastureBounds.bottom)

            val aSpeed = hypot(avx, avy)
            val aWalk = if (aSpeed > 6f) animal.walkPhase + dt * (aSpeed * 0.11f) else animal.walkPhase
            val facingLeft = if (abs(avx) > 4f) avx < 0f else animal.facingLeft

            animal.copy(
                x = ax,
                y = ay,
                vx = avx,
                vy = avy,
                facingLeft = facingLeft,
                hunger = hunger,
                affection = affection,
                fedToday = fedToday,
                hasProduct = hasProduct,
                behavior = behavior,
                wetness = wetness,
                mood = mood,
                walkPhase = aWalk,
                hopZ = hopZ,
                hopVz = hopVz,
                aiTimer = aiTimer,
                targetX = tx,
                targetY = ty,
                emoteTimer = emoteTimer,
                emoteKind = emoteKind
            )
        }
        remainingPellets.removeAll { it.id in eatenPelletIds }

        // 5. Villager NPC schedules & physical greeting behavior
        val isFestivalToday = GameCatalog.isFestivalDay(state.day)
        val updatedNpcs = state.npcs.map { npc ->
            val (tx, ty, activity) = WorldConfig.npcScheduleTarget(npc.id, minuteOfDay, state.weather, isFestivalToday)
            val dPlayer = WorldConfig.dist(npc.x, npc.y, nx, ny)
            var nvx = npc.vx
            var nvy = npc.vy
            var facing = npc.facing
            var hopZ = npc.hopZ + npc.hopVz * dt
            var hopVz = npc.hopVz - 480f * dt
            if (hopZ <= 0f) {
                hopZ = 0f
                hopVz = 0f
            }

            if (dPlayer < 90f) {
                // Pause and politely face the farmer!
                nvx *= (1f - dt * 10f).coerceAtLeast(0f)
                nvy *= (1f - dt * 10f).coerceAtLeast(0f)
                val pdx = nx - npc.x
                val pdy = ny - npc.y
                facing = if (abs(pdx) > abs(pdy)) {
                    if (pdx < 0f) FacingDir.LEFT else FacingDir.RIGHT
                } else {
                    if (pdy < 0f) FacingDir.UP else FacingDir.DOWN
                }
            } else {
                val dx = tx - npc.x
                val dy = ty - npc.y
                val dist = hypot(dx, dy)
                if (dist > 14f) {
                    val speedNpc = 68f
                    val desiredVx = (dx / dist) * speedNpc
                    val desiredVy = (dy / dist) * speedNpc
                    nvx += (desiredVx - nvx) * (dt * 6f).coerceAtMost(1f)
                    nvy += (desiredVy - nvy) * (dt * 6f).coerceAtMost(1f)
                    facing = if (abs(nvx) > abs(nvy)) {
                        if (nvx < 0f) FacingDir.LEFT else FacingDir.RIGHT
                    } else {
                        if (nvy < 0f) FacingDir.UP else FacingDir.DOWN
                    }
                } else {
                    nvx *= (1f - dt * 8f).coerceAtLeast(0f)
                    nvy *= (1f - dt * 8f).coerceAtLeast(0f)
                }
            }

            val (nnx, nny) = moveWithCollisions(npc.x, npc.y, nvx * dt, nvy * dt, 16f, state.weather, floodLevel)
            val nSpeed = hypot(nvx, nvy)
            val nWalk = if (nSpeed > 8f) npc.walkPhase + dt * (nSpeed * 0.08f) else 0f
            npc.copy(
                x = nnx,
                y = nny,
                vx = nvx,
                vy = nvy,
                facing = facing,
                walkPhase = nWalk,
                hopZ = hopZ,
                hopVz = hopVz,
                activityLabel = activity
            )
        }

        // 5b. Loyal 3D Pet Dog Companion ("Pipo") smooth follow & trot physics
        var dogX = state.dogX
        var dogY = state.dogY
        var dogVx = state.dogVx
        var dogVy = state.dogVy
        var dogFacingLeft = state.dogFacingLeft
        var dogWalkPhase = state.dogWalkPhase
        var dogHopZ = (state.dogHopZ + state.dogHopVz * dt)
        var dogHopVz = (state.dogHopVz - 520f * dt)
        if (dogHopZ <= 0f) {
            dogHopZ = 0f
            dogHopVz = 0f
        }
        val followOffsetX = if (facing == FacingDir.RIGHT) -54f else if (facing == FacingDir.LEFT) 54f else -46f
        val followOffsetY = if (facing == FacingDir.DOWN) -48f else 48f
        val targetDogX = (nx + followOffsetX).coerceIn(100f, WorldConfig.WORLD_W - 100f)
        val targetDogY = (ny + followOffsetY).coerceIn(WorldConfig.MOUNTAIN_MIN_Y + 20f, WorldConfig.WORLD_H - 100f)
        val dDog = WorldConfig.dist(dogX, dogY, targetDogX, targetDogY)
        if (dDog > 620f) {
            // Re-sync near farmer after fast travel or exiting buildings
            dogX = nx + followOffsetX * 0.8f
            dogY = ny + followOffsetY * 0.8f
            dogVx = 0f
            dogVy = 0f
        } else {
            val desiredDogSpeed = when {
                dDog > 135f -> 235f
                dDog > 44f -> 155f
                else -> 0f
            }
            val dvxTarget = if (desiredDogSpeed > 0f && dDog > 1f) ((targetDogX - dogX) / dDog) * desiredDogSpeed else 0f
            val dvyTarget = if (desiredDogSpeed > 0f && dDog > 1f) ((targetDogY - dogY) / dDog) * desiredDogSpeed else 0f
            dogVx += (dvxTarget - dogVx) * (dt * 7.5f).coerceAtMost(1f)
            dogVy += (dvyTarget - dogVy) * (dt * 7.5f).coerceAtMost(1f)
            val (nextDx, nextDy) = moveWithCollisions(dogX, dogY, dogVx * dt, dogVy * dt, 13f, state.weather, floodLevel)
            dogX = nextDx
            dogY = nextDy
            val dSpd = hypot(dogVx, dogVy)
            if (dSpd > 8f) {
                dogWalkPhase += dt * (dSpd * 0.085f)
                if (abs(dogVx) > 6f) dogFacingLeft = dogVx < 0f
            } else {
                dogVx = 0f
                dogVy = 0f
                if (abs(nx - dogX) > 10f) dogFacingLeft = nx < dogX
            }
        }

        // 6. Fishing bobber river-current & bite physics
        var fishing = state.fishing
        if (fishing.active) {
            val flowVy = 22f * state.weather.riverSpeed * (1f + floodLevel * 0.55f)
            val bobX = fishing.bobberX + sin(newWorldTime * 4f) * 4f * dt
            val bobY = (fishing.bobberY + flowVy * dt).coerceAtMost(ny + 145f)
            var waitT = fishing.waitTimer - dt
            var biting = fishing.biting
            var biteT = fishing.biteTimer
            if (!biting && waitT <= 0f) {
                biting = true
                biteT = 2.6f
                newParticles.add(
                    Particle(bobX, bobY, 0f, 0f, 0f, 0f, 10f, Color.White, 0.7f, 0.7f, ParticleKind.SPLASH_RING)
                )
                newFloats.add(FloatingText("Ikan Menggigit! Tarik!", bobX, bobY - 22f, Color(0xFFFFE566)))
            } else if (biting) {
                biteT -= dt
                if (Random.nextFloat() < dt * 8f) {
                    newParticles.add(
                        Particle(bobX, bobY, 0f, 0f, 0f, 0f, 8f, Color.White, 0.45f, 0.45f, ParticleKind.SPLASH_RING)
                    )
                }
                if (biteT <= 0f) {
                    biting = false
                    waitT = 2.5f + Random.nextFloat() * 3f
                    newFloats.add(FloatingText("Lepas… tunggu lagi", bobX, bobY - 18f, Color(0xFFFFB5A7)))
                }
            }
            fishing = fishing.copy(bobberX = bobX, bobberY = bobY, waitTimer = waitT, biting = biting, biteTimer = biteT)
        }

        // 7. Dropped items gravity bounce + smooth magnet into farmer's bag
        var inventory = state.inventory
        var cropsHarvested = state.cropsHarvested
        var todayHarvested = state.todayHarvested
        val remainingDrops = mutableListOf<DroppedItem>()
        for (drop in state.droppedItems) {
            val nAge = drop.age + dt
            var dz = drop.z + drop.vz * dt
            var dvz = drop.vz - 460f * dt
            var dvx = drop.vx
            var dvy = drop.vy
            if (dz <= 0f) {
                dz = 0f
                dvz = -dvz * 0.42f
                if (abs(dvz) < 20f) dvz = 0f
                dvx *= 0.7f
                dvy *= 0.7f
            }
            var dx = drop.x + dvx * dt
            var dy = drop.y + dvy * dt

            // After 0.35s bounce, magnetically swoop into the player!
            if (nAge > 0.35f) {
                val toPx = nx - dx
                val toPy = ny - dy
                val d = hypot(toPx, toPy)
                if (d < 26f) {
                    inventory = inventory + (drop.itemId to ((inventory[drop.itemId] ?: 0) + 1))
                    if (GameCatalog.cropById.containsKey(drop.itemId)) {
                        cropsHarvested += 1
                        todayHarvested += 1
                    }
                    val itemName = GameCatalog.items[drop.itemId]?.name ?: drop.itemId
                    newFloats.add(FloatingText("+1 $itemName", nx, ny - 46f, Color(0xFFFFF1A8)))
                    continue
                } else {
                    val pull = 440f * dt
                    dx += (toPx / d) * pull
                    dy += (toPy / d) * pull
                }
            }
            remainingDrops.add(drop.copy(x = dx, y = dy, z = dz, vx = dvx, vy = dvy, vz = dvz, age = nAge))
        }

        // 8. Ambient world physics particles (farmhouse chimney smoke, cherry petals, river rain & flood bank rings)
        smokeAccumulator += dt
        if (smokeAccumulator >= 0.42f) {
            smokeAccumulator = 0f
            newParticles.add(
                Particle(
                    x = WorldConfig.farmhouseRect.right - 46f,
                    y = WorldConfig.farmhouseRect.top + 8f,
                    z = 16f,
                    vx = globalWind * 24f,
                    vy = -20f,
                    vz = 15f,
                    size = 10f,
                    color = Color(0xCCF5F1E8),
                    life = 2.5f,
                    maxLife = 2.5f,
                    kind = ParticleKind.SMOKE
                )
            )
            // Cooking hearth warm ember steam
            newParticles.add(
                Particle(
                    x = WorldConfig.kitchenHearthPos.first,
                    y = WorldConfig.kitchenHearthPos.second - 16f,
                    z = 8f,
                    vx = globalWind * 14f,
                    vy = -20f,
                    vz = 12f,
                    size = 6f,
                    color = Color(0xBBFFF7EA),
                    life = 1.4f,
                    maxLife = 1.4f,
                    kind = ParticleKind.STEAM
                )
            )
        }

        weatherParticleAccumulator += dt
        val spawnInterval = when (state.weather) {
            WeatherType.BERANGIN -> 0.14f
            WeatherType.HUJAN, WeatherType.BADAI -> 0.10f
            else -> 0.52f
        }
        if (weatherParticleAccumulator >= spawnInterval && newParticles.size < 110) {
            weatherParticleAccumulator = 0f
            if (isRaining) {
                // Concentric splash & overflow eddy rings across swollen riverbanks!
                val ry = (camY - 260f + Random.nextFloat() * 520f).coerceIn(120f, WorldConfig.WORLD_H - 120f)
                val hw = WorldConfig.riverHalfWidth(ry, state.weather, floodLevel)
                val rx = WorldConfig.riverCenterX(ry) + (Random.nextFloat() * 2f - 1f) * hw * 0.92f
                newParticles.add(
                    Particle(rx, ry, 0f, 0f, state.weather.riverSpeed * 22f, 0f, 4.5f + floodLevel * 2f, Color(0xBBFFFFFF), 0.55f, 0.55f, ParticleKind.SPLASH_RING)
                )
            } else {
                // Drifting sakura petals / autumn leaves / winter snowflakes in wind
                val petalColor = when (state.season) {
                    Season.SEMI -> Color(0xFFFFB7CE)
                    Season.GUGUR -> Color(0xFFE6833A)
                    Season.DINGIN -> Color(0xFFF5FAFF)
                    else -> Color(0xFF8CD67A)
                }
                val lx = (camX - 420f + Random.nextFloat() * 840f).coerceIn(80f, WorldConfig.WORLD_W - 80f)
                val ly = (camY - 280f + Random.nextFloat() * 440f).coerceIn(100f, WorldConfig.WORLD_H - 100f)
                newParticles.add(
                    Particle(
                        x = lx,
                        y = ly,
                        z = 35f,
                        vx = globalWind * 62f + 16f,
                        vy = 18f + Random.nextFloat() * 14f,
                        vz = -10f,
                        size = 5.5f,
                        color = petalColor,
                        life = 3.2f,
                        maxLife = 3.2f,
                        kind = ParticleKind.LEAF_BLOSSOM
                    )
                )
            }
        }

        // Update all particles
        val aliveParticles = mutableListOf<Particle>()
        for (p in newParticles) {
            val nLife = p.life - dt
            if (nLife <= 0f) continue
            var px = p.x + p.vx * dt
            var py = p.y + p.vy * dt
            var pz = p.z + p.vz * dt
            var pvz = p.vz
            var psize = p.size
            when (p.kind) {
                ParticleKind.SOIL_CLOD, ParticleKind.WATER_DROP, ParticleKind.SEED_SPECK -> {
                    pvz -= 480f * dt
                    if (pz < 0f) pz = 0f
                }
                ParticleKind.SMOKE, ParticleKind.STEAM -> {
                    psize += dt * 7f
                }
                ParticleKind.SPLASH_RING -> {
                    psize += dt * 26f
                }
                ParticleKind.HEART -> {
                    py -= dt * 24f
                }
                ParticleKind.LEAF_BLOSSOM -> {
                    px += sin(newWorldTime * 4f + p.y * 0.02f) * 14f * dt
                    if (pz < 0f) pz = 0f
                }
                else -> Unit
            }
            aliveParticles.add(p.copy(x = px, y = py, z = pz, vz = pvz, size = psize, life = nLife))
        }

        val aliveFloats = newFloats.mapNotNull { ft ->
            val nl = ft.life - dt
            if (nl <= 0f) null else ft.copy(y = ft.y - dt * 24f, life = nl)
        }

        // 9. Determine context-aware Action button label & nearby hint
        val (actionLabel, hint) = computeContextAction(
            state.copy(
                player = newPlayer,
                riverFloodLevel = floodLevel,
                farmSoilHealthAvg = farmSoilHealthAvg,
                plots = updatedPlots,
                animals = updatedAnimals,
                npcs = updatedNpcs,
                dogX = dogX,
                dogY = dogY,
                fishing = fishing
            )
        )

        // Auto-enter ANY of the 6 enterable buildings when walking directly into its front doorway!
        val nearDoorRoom = if (houseDoorCooldown <= 0f && vy < -12f && speed > 30f && !fishing.active) {
            WorldConfig.findEnterableDoorAt(nx, ny, 34f)
        } else null
        val nextInterior = nearDoorRoom ?: state.currentInterior
        if (nearDoorRoom != null) {
            houseDoorCooldown = 2.0f
        }

        val spawnPos = if (nearDoorRoom != null) com.example.render3d.BuildingInteriors3DBuilder.spawnPosFor(nearDoorRoom) else null
        val finalPlayer = if (spawnPos != null) {
            newPlayer.copy(
                x = spawnPos.first,
                y = spawnPos.second,
                vx = 0f,
                vy = 0f,
                facing = FacingDir.UP,
                walkPhase = 0f,
                stepHopZ = 0f,
                jumpVz = 0f,
                isAirborne = false
            )
        } else newPlayer

        val outsideExit = if (nearDoorRoom != null) WorldConfig.exitOutsidePosFor(nearDoorRoom) else null
        val camStart = if (nearDoorRoom != null) {
            val b = com.example.render3d.BuildingInteriors3DBuilder.boundsFor(nearDoorRoom)
            Pair((b[0] + b[1]) * 0.5f, (b[2] + b[3]) * 0.5f)
        } else null

        return state.copy(
            worldTime = newWorldTime,
            windStrength = globalWind,
            riverFloodLevel = floodLevel,
            farmSoilHealthAvg = farmSoilHealthAvg,
            lightningFlash = lightning,
            hitShakeTimer = hitShakeTimer,
            minuteOfDay = minuteOfDay,
            player = finalPlayer,
            cameraX = camStart?.first ?: camX,
            cameraY = camStart?.second ?: camY,
            currentInterior = nextInterior,
            isSprinting = isSprinting,
            stamina = stamina,
            savedOutsideX = outsideExit?.first ?: state.savedOutsideX,
            savedOutsideY = outsideExit?.second ?: state.savedOutsideY,
            plots = updatedPlots,
            animals = updatedAnimals,
            npcs = updatedNpcs,
            dogX = dogX,
            dogY = dogY,
            dogVx = dogVx,
            dogVy = dogVy,
            dogFacingLeft = dogFacingLeft,
            dogWalkPhase = dogWalkPhase,
            dogHopZ = dogHopZ,
            dogHopVz = dogHopVz,
            inventory = inventory,
            cropsHarvested = cropsHarvested,
            todayHarvested = todayHarvested,
            particles = aliveParticles,
            feedPellets = remainingPellets,
            droppedItems = remainingDrops,
            floatingTexts = aliveFloats,
            fishing = fishing,
            contextActionLabel = actionLabel,
            nearbyHint = hint
        )
    }

    private fun stepInteriorRoom(
        state: GameWorldUiState,
        dt: Float,
        joyX: Float,
        joyY: Float,
        newWorldTime: Float,
        windStrength: Float,
        floodLevel: Float,
        lightning: Float,
        minuteOfDay: Int,
        hitShakeTimer: Float
    ): GameWorldUiState {
        val room = state.currentInterior
        val bounds = com.example.render3d.BuildingInteriors3DBuilder.boundsFor(room)
        val exitMat = com.example.render3d.BuildingInteriors3DBuilder.exitMatFor(room)

        val inputMag = hypot(joyX, joyY).coerceAtMost(1f)
        val activelySprinting = state.isSprinting && state.stamina > 2f && inputMag > 0.08f
        var stamina = state.stamina
        var isSprinting = state.isSprinting
        if (activelySprinting) {
            stamina = (stamina - 16f * dt).coerceAtLeast(0f)
            if (stamina <= 0.1f) isSprinting = false
        } else {
            stamina = (stamina + 26f * dt).coerceAtMost(100f)
        }
        val maxSpeed = 218f * (if (activelySprinting) 1.48f else 1f)
        val cosYaw = cos(state.cameraYaw)
        val sinYaw = sin(state.cameraYaw)
        val worldJoyX = joyX * cosYaw + joyY * sinYaw
        val worldJoyZ = -joyX * sinYaw + joyY * cosYaw

        val targetVx = if (inputMag > 0.08f) worldJoyX * maxSpeed else 0f
        val targetVy = if (inputMag > 0.08f) worldJoyZ * maxSpeed else 0f

        var vx = state.player.vx + (targetVx - state.player.vx) * (14f * dt).coerceAtMost(1f)
        var vy = state.player.vy + (targetVy - state.player.vy) * (14f * dt).coerceAtMost(1f)
        if (hypot(vx, vy) < 3f && inputMag <= 0.08f) {
            vx = 0f; vy = 0f
        }

        val r = 18f
        var nx = (state.player.x + vx * dt).coerceIn(bounds[0] + 22f, bounds[1] - 22f)
        var ny = (state.player.y + vy * dt).coerceIn(bounds[2] + 24f, bounds[3] - 18f)

        val indoorColliders = when (room) {
            InteriorRoomType.FARMHOUSE -> listOf(
                androidx.compose.ui.geometry.Rect(92f, 92f, 180f, 200f),   // Bed
                androidx.compose.ui.geometry.Rect(474f, 102f, 586f, 174f), // Kitchen Hearth
                androidx.compose.ui.geometry.Rect(76f, 258f, 134f, 350f),  // Wardrobe
                androidx.compose.ui.geometry.Rect(92f, 396f, 144f, 440f),  // Retro TV
                androidx.compose.ui.geometry.Rect(546f, 258f, 606f, 350f)  // Decor Desk
            )
            InteriorRoomType.RED_BARN -> listOf(
                androidx.compose.ui.geometry.Rect(70f, 70f, 250f, 195f),
                androidx.compose.ui.geometry.Rect(510f, 70f, 690f, 195f),
                androidx.compose.ui.geometry.Rect(334f, 96f, 426f, 138f)
            )
            InteriorRoomType.CHICKEN_COOP -> listOf(
                androidx.compose.ui.geometry.Rect(94f, 138f, 150f, 312f),
                androidx.compose.ui.geometry.Rect(276f, 98f, 364f, 142f)
            )
            InteriorRoomType.BIMA_SHOP, InteriorRoomType.SARI_BAKERY, InteriorRoomType.DARMA_RANCH -> listOf(
                androidx.compose.ui.geometry.Rect(212f, 176f, 468f, 220f),
                androidx.compose.ui.geometry.Rect(94f, 270f, 160f, 342f)
            )
            InteriorRoomType.NONE -> emptyList()
        }
        for (rect in indoorColliders) {
            val exp = androidx.compose.ui.geometry.Rect(rect.left - r, rect.top - r, rect.right + r, rect.bottom + r)
            if (exp.contains(androidx.compose.ui.geometry.Offset(nx, state.player.y))) nx = state.player.x
            if (exp.contains(androidx.compose.ui.geometry.Offset(nx, ny))) ny = state.player.y
        }
        if (room == InteriorRoomType.FARMHOUSE && state.ownedFurniture.contains("tea_table")) {
            val dTable = WorldConfig.dist(nx, ny, 340f, 275f)
            if (dTable in 0.1f..44f) {
                val push = 44f - dTable
                nx += ((nx - 340f) / dTable) * push
                ny += ((ny - 275f) / dTable) * push
            }
        }

        val speed = hypot(vx, vy)
        val facing = if (state.isFirstPerson && inputMag <= 0.15f) {
            val fx = -sinYaw
            val fz = -cosYaw
            if (abs(fx) > abs(fz)) {
                if (fx < 0f) FacingDir.LEFT else FacingDir.RIGHT
            } else {
                if (fz < 0f) FacingDir.UP else FacingDir.DOWN
            }
        } else if (inputMag > 0.15f) {
            if (abs(worldJoyX) > abs(worldJoyZ)) {
                if (worldJoyX < 0f) FacingDir.LEFT else FacingDir.RIGHT
            } else {
                if (worldJoyZ < 0f) FacingDir.UP else FacingDir.DOWN
            }
        } else state.player.facing

        val walkPhase = if (speed > 10f && !state.player.isAirborne) state.player.walkPhase + dt * (speed * 0.07f) else state.player.walkPhase
        var isAirborne = state.player.isAirborne
        var jumpVz = state.player.jumpVz
        var stepHopZ = state.player.stepHopZ
        if (isAirborne) {
            jumpVz -= 820f * dt
            stepHopZ += jumpVz * dt
            if (stepHopZ <= 0f) {
                stepHopZ = 0f
                jumpVz = 0f
                isAirborne = false
            }
        } else {
            stepHopZ = if (speed > 10f) abs(sin(walkPhase)) * (if (activelySprinting) 6.5f else 4.8f) else 0f
        }
        var blinkTimer = state.player.blinkTimer - dt
        if (blinkTimer <= -0.14f) blinkTimer = 2.6f + Random.nextFloat() * 2.8f

        val newPlayer = state.player.copy(
            x = nx,
            y = ny,
            vx = vx,
            vy = vy,
            facing = facing,
            walkPhase = walkPhase,
            stepHopZ = stepHopZ,
            jumpVz = jumpVz,
            isAirborne = isAirborne,
            blinkTimer = blinkTimer
        )
        val midX = (bounds[0] + bounds[1]) * 0.5f
        val midY = (bounds[2] + bounds[3]) * 0.5f
        val targetCamX = if (state.isFirstPerson) nx else nx.coerceIn(midX - 110f, midX + 110f)
        val targetCamY = if (state.isFirstPerson) ny else ny.coerceIn(midY - 80f, midY + 80f)
        val camX = state.cameraX + (targetCamX - state.cameraX) * (dt * 7f).coerceAtMost(1f)
        val camY = state.cameraY + (targetCamY - state.cameraY) * (dt * 7f).coerceAtMost(1f)

        val aliveFloats = state.floatingTexts.mapNotNull { ft ->
            val nl = ft.life - dt
            if (nl <= 0f) null else ft.copy(y = ft.y - dt * 18f, life = nl)
        }

        // Auto-exit back outside when walking onto exit doormat
        val autoExit = houseDoorCooldown <= 0f &&
            abs(nx - exitMat.first) < 44f &&
            ny > exitMat.second - 16f &&
            vy > 12f &&
            speed > 28f
        if (autoExit) {
            houseDoorCooldown = 2.0f
            val fallbackExit = WorldConfig.exitOutsidePosFor(room)
            val ox = fallbackExit.first
            val oy = fallbackExit.second
            return state.copy(
                worldTime = newWorldTime,
                windStrength = windStrength,
                riverFloodLevel = floodLevel,
                lightningFlash = lightning,
                hitShakeTimer = hitShakeTimer,
                minuteOfDay = minuteOfDay,
                currentInterior = InteriorRoomType.NONE,
                isSprinting = isSprinting,
                stamina = stamina,
                player = newPlayer.copy(x = ox, y = oy, vx = 0f, vy = 0f, facing = FacingDir.DOWN, walkPhase = 0f, stepHopZ = 0f, jumpVz = 0f, isAirborne = false),
                cameraX = ox,
                cameraY = oy,
                floatingTexts = aliveFloats
            )
        }

        val (actLabel, hint) = computeInteriorContextAction(state.copy(player = newPlayer))
        return state.copy(
            worldTime = newWorldTime,
            windStrength = windStrength,
            riverFloodLevel = floodLevel,
            lightningFlash = lightning,
            hitShakeTimer = hitShakeTimer,
            minuteOfDay = minuteOfDay,
            player = newPlayer,
            isSprinting = isSprinting,
            stamina = stamina,
            cameraX = camX,
            cameraY = camY,
            floatingTexts = aliveFloats,
            contextActionLabel = actLabel,
            nearbyHint = hint
        )
    }

    private fun moveWithCollisions(
        x: Float,
        y: Float,
        dx: Float,
        dy: Float,
        radius: Float,
        weather: WeatherType,
        floodLevel: Float = 0f
    ): Pair<Float, Float> {
        var nx = (x + dx).coerceIn(80f, WorldConfig.WORLD_W - 80f)
        var ny = (y + dy).coerceIn(WorldConfig.MOUNTAIN_MIN_Y, WorldConfig.WORLD_H - 80f)

        // Check overflowing river & pond collision (unless on bridge or pond dock)
        if (WorldConfig.isInsideRiver(nx, y, weather, floodLevel)) {
            nx = x
        }
        if (WorldConfig.isInsideRiver(nx, ny, weather, floodLevel)) {
            ny = y
        }

        // Sliding resolution against solid buildings
        for (rect in WorldConfig.solidColliders) {
            val expanded = androidx.compose.ui.geometry.Rect(
                rect.left - radius,
                rect.top - radius,
                rect.right + radius,
                rect.bottom + radius
            )
            if (expanded.contains(androidx.compose.ui.geometry.Offset(nx, y))) {
                nx = x
            }
            if (expanded.contains(androidx.compose.ui.geometry.Offset(nx, ny))) {
                ny = y
            }
        }

        // Soft trunk collision for trees
        for (tree in WorldConfig.trees) {
            val trunkY = tree.y + 18f
            val d = WorldConfig.dist(nx, ny, tree.x, trunkY)
            val minD = radius + 15f
            if (d in 0.01f..minD) {
                val push = (minD - d)
                nx += ((nx - tree.x) / d) * push
                ny += ((ny - trunkY) / d) * push
            }
        }

        // Soft boulder & garden well collisions
        for (rock in WorldConfig.rocks) {
            val d = WorldConfig.dist(nx, ny, rock.x, rock.y)
            val minD = radius + rock.radius * 0.72f
            if (d in 0.01f..minD) {
                val push = (minD - d)
                nx += ((nx - rock.x) / d) * push
                ny += ((ny - rock.y) / d) * push
            }
        }
        val dWell = WorldConfig.dist(nx, ny, WorldConfig.gardenWellPos.first, WorldConfig.gardenWellPos.second)
        if (dWell in 0.01f..(radius + 26f)) {
            val push = (radius + 26f - dWell)
            nx += ((nx - WorldConfig.gardenWellPos.first) / dWell) * push
            ny += ((ny - WorldConfig.gardenWellPos.second) / dWell) * push
        }

        return Pair(nx, ny)
    }

    fun getFacingTilePoint(state: GameWorldUiState): Pair<Float, Float> {
        if (state.isFirstPerson) {
            val reach = 46f
            val fx = -sin(state.cameraYaw)
            val fz = -cos(state.cameraYaw)
            return Pair(state.player.x + fx * reach, state.player.y + fz * reach)
        }
        return getFacingTilePoint(state.player)
    }

    fun getFacingTilePoint(player: PlayerPhysicsState): Pair<Float, Float> {
        val reach = 42f
        return when (player.facing) {
            FacingDir.UP -> Pair(player.x, player.y - reach)
            FacingDir.DOWN -> Pair(player.x, player.y + reach)
            FacingDir.LEFT -> Pair(player.x - reach, player.y)
            FacingDir.RIGHT -> Pair(player.x + reach, player.y)
        }
    }

    private fun computeInteriorContextAction(state: GameWorldUiState): Pair<String, String> {
        val room = state.currentInterior
        val px = state.player.x
        val py = state.player.y
        val exitMat = com.example.render3d.BuildingInteriors3DBuilder.exitMatFor(room)
        if (WorldConfig.dist(px, py, exitMat.first, exitMat.second) < 64f) {
            return Pair("Keluar", "Keluar kembali ke luar ruangan")
        }
        return when (room) {
            InteriorRoomType.FARMHOUSE -> {
                val h = com.example.render3d.HouseRoom3DBuilder
                when {
                    WorldConfig.dist(px, py, h.BED_POS.first, h.BED_POS.second) < 78f ->
                        Pair("Tidur", "Kasur Empuk — Tidur & simpan progres ke esok hari")
                    WorldConfig.dist(px, py, h.KITCHEN_POS.first, h.KITCHEN_POS.second) < 82f ->
                        Pair("Masak", "Tungku Dapur Rumah — Masak hidangan lezat")
                    WorldConfig.dist(px, py, h.WARDROBE_POS.first, h.WARDROBE_POS.second) < 72f ->
                        Pair("Kostum", "Lemari Cermin — Ganti baju, rambut & topi")
                    WorldConfig.dist(px, py, h.TV_POS.first, h.TV_POS.second) < 78f ->
                        Pair("TV Cuaca", "TV Prakiraan Cuaca — Ramalan esok: ${state.tomorrowWeather.label}")
                    WorldConfig.dist(px, py, h.DESK_POS.first, h.DESK_POS.second) < 72f ->
                        Pair("Dekor", "Meja Dekorasi — Beli perabot & perluas rumah")
                    state.spouseNpcId.isNotBlank() && WorldConfig.dist(px, py, h.SPOUSE_HOME_POS.first, h.SPOUSE_HOME_POS.second) < 72f -> {
                        val spName = state.npcs.firstOrNull { it.id == state.spouseNpcId }?.name ?: "Pasangan"
                        Pair("Sapa", "Sapa $spName di rumah ♥")
                    }
                    else ->
                        Pair("Dekor", "Rumah Lv ${state.houseLevel} — Dekati kasur, TV, dapur, lemari, atau pintu keluar")
                }
            }
            InteriorRoomType.RED_BARN -> {
                val bp = com.example.render3d.BuildingInteriors3DBuilder.BARN_BOARD_POS
                if (WorldConfig.dist(px, py, bp.first, bp.second) < 92f) {
                    Pair("Kelola", "Papan Kelola Kandang Ternak — Rawat semua & perluas")
                } else Pair("Kelola", "Dalam Kandang Ternak — Dekati papan kelola atau pintu keluar")
            }
            InteriorRoomType.CHICKEN_COOP -> {
                val bp = com.example.render3d.BuildingInteriors3DBuilder.COOP_BOARD_POS
                if (WorldConfig.dist(px, py, bp.first, bp.second) < 88f) {
                    Pair("Kelola", "Papan Kelola Kandang Ayam — Rawat ayam & perluas")
                } else Pair("Kelola", "Dalam Kandang Ayam — Dekati papan kelola atau pintu keluar")
            }
            InteriorRoomType.BIMA_SHOP, InteriorRoomType.SARI_BAKERY, InteriorRoomType.DARMA_RANCH -> {
                val cf = com.example.render3d.BuildingInteriors3DBuilder.SHOP_COUNTER_FRONT
                if (WorldConfig.dist(px, py, cf.first, cf.second) < 105f) {
                    if (room == InteriorRoomType.DARMA_RANCH) Pair("Ternak", "Bicara & beli ternak di meja kasir")
                    else Pair("Toko", "Bicara & berbelanja di meja kasir")
                } else Pair("Toko", "${room.displayTitle} — Dekati meja kasir atau pintu keluar")
            }
            InteriorRoomType.NONE -> Pair("", "")
        }
    }

    private fun performInteriorAction(state: GameWorldUiState): ActionOutcome {
        val room = state.currentInterior
        val px = state.player.x
        val py = state.player.y
        val exitMat = com.example.render3d.BuildingInteriors3DBuilder.exitMatFor(room)
        if (WorldConfig.dist(px, py, exitMat.first, exitMat.second) < 64f) {
            houseDoorCooldown = 2.0f
            val (ox, oy) = WorldConfig.exitOutsidePosFor(room)
            return ActionOutcome(
                state = state.copy(
                    currentInterior = InteriorRoomType.NONE,
                    player = state.player.copy(x = ox, y = oy, vx = 0f, vy = 0f, facing = FacingDir.DOWN, walkPhase = 0f, stepHopZ = 0f, jumpVz = 0f, isAirborne = false),
                    cameraX = ox,
                    cameraY = oy
                ),
                sfx = FarmSfx.UI_TAP
            )
        }
        return when (room) {
            InteriorRoomType.FARMHOUSE -> {
                val h = com.example.render3d.HouseRoom3DBuilder
                when {
                    WorldConfig.dist(px, py, h.BED_POS.first, h.BED_POS.second) < 78f ->
                        ActionOutcome(state = state, shouldSleep = true, sfx = FarmSfx.HEART)
                    WorldConfig.dist(px, py, h.KITCHEN_POS.first, h.KITCHEN_POS.second) < 82f ->
                        ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.KITCHEN), sfx = FarmSfx.UI_TAP)
                    WorldConfig.dist(px, py, h.WARDROBE_POS.first, h.WARDROBE_POS.second) < 72f ->
                        ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.WARDROBE), sfx = FarmSfx.UI_TAP)
                    WorldConfig.dist(px, py, h.TV_POS.first, h.TV_POS.second) < 78f ->
                        ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.TV_FORECAST), sfx = FarmSfx.UI_TAP)
                    WorldConfig.dist(px, py, h.DESK_POS.first, h.DESK_POS.second) < 72f ->
                        ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.HOUSE_INTERIOR), sfx = FarmSfx.UI_TAP)
                    state.spouseNpcId.isNotBlank() && WorldConfig.dist(px, py, h.SPOUSE_HOME_POS.first, h.SPOUSE_HOME_POS.second) < 72f -> {
                        val sp = state.npcs.firstOrNull { it.id == state.spouseNpcId }
                        if (sp != null) {
                            val bonusEnergy = (state.energy + 15).coerceAtMost(state.maxEnergy)
                            ActionOutcome(
                                state = state.copy(
                                    energy = bonusEnergy,
                                    activeOverlay = ActiveOverlay.DIALOG,
                                    activeDialog = ActiveDialog(
                                        npc = sp,
                                        message = "Selamat datang di rumah, ${state.appearance.farmerName}! Teh hangat sudah kuseduh untukmu. (+15 Tenaga) ♥",
                                        hearts = state.npcHearts[sp.id] ?: 50,
                                        expression = NpcExpression.LOVE
                                    )
                                ),
                                sfx = FarmSfx.HEART
                            )
                        } else ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.HOUSE_INTERIOR), sfx = FarmSfx.UI_TAP)
                    }
                    else -> ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.HOUSE_INTERIOR), sfx = FarmSfx.UI_TAP)
                }
            }
            InteriorRoomType.RED_BARN, InteriorRoomType.CHICKEN_COOP -> {
                ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.BARN_INTERIOR), sfx = FarmSfx.ANIMAL)
            }
            InteriorRoomType.BIMA_SHOP, InteriorRoomType.SARI_BAKERY, InteriorRoomType.DARMA_RANCH -> {
                val npcId = when (room) {
                    InteriorRoomType.BIMA_SHOP -> "bima"
                    InteriorRoomType.SARI_BAKERY -> "sari"
                    else -> "darma"
                }
                val npc = state.npcs.firstOrNull { it.id == npcId }
                if (npc != null) {
                    val hearts = state.npcHearts[npc.id] ?: 0
                    val msg = WorldConfig.buildNpcDialogue(npc, state.weather, state.minuteOfDay, hearts, state.appearance.farmerName)
                    ActionOutcome(
                        state = state.copy(
                            activeOverlay = ActiveOverlay.DIALOG,
                            activeDialog = ActiveDialog(npc, msg, hearts)
                        ),
                        sfx = FarmSfx.UI_TAP
                    )
                } else ActionOutcome(state = state)
            }
            InteriorRoomType.NONE -> ActionOutcome(state = state)
        }
    }

    fun computeContextAction(state: GameWorldUiState): Pair<String, String> {
        if (state.currentInterior != InteriorRoomType.NONE) return computeInteriorContextAction(state)
        val px = state.player.x
        val py = state.player.y

        if (state.fishing.active) {
            return if (state.fishing.biting) Pair("Tarik!", "Ikan menggigit kail!") else Pair("Batal", "Menunggu ikan menyambar…")
        }

        // Check nearby villager NPC
        val nearNpc = state.npcs.minByOrNull { WorldConfig.dist(px, py, it.x, it.y) }
        if (nearNpc != null && WorldConfig.dist(px, py, nearNpc.x, nearNpc.y) < 82f) {
            val action = when {
                nearNpc.opensShop -> "Toko"
                nearNpc.opensLivestockShop -> "Ternak"
                else -> "Bicara"
            }
            return Pair(action, "${nearNpc.name} • ${nearNpc.activityLabel}")
        }

        // Check wild forageable mushrooms, berries, or herbs!
        val nearForage = state.forageItems.minByOrNull { WorldConfig.dist(px, py, it.x, it.y) }
        if (nearForage != null && WorldConfig.dist(px, py, nearForage.x, nearForage.y) < 64f) {
            val itemName = GameCatalog.items[nearForage.itemId]?.name ?: "Hasil Alam"
            return Pair("Ambil", "Petik $itemName segar di alam liar")
        }

        // Check Mountain Summit Shrine!
        if (WorldConfig.dist(px, py, WorldConfig.mountainSummitPos.first, WorldConfig.mountainSummitPos.second) < 96f) {
            return if (state.lastShrineDay < state.day) {
                Pair("Berdoa", "Kuil Puncak Gunung — Pulihkan Tenaga & Berkah Kristal")
            } else {
                Pair("Kuil", "Sudah berdoa hari ini — nikmati panorama puncak!")
            }
        }

        // Check any of the 6 enterable building doors!
        val enterableDoor = WorldConfig.findEnterableDoorAt(px, py, 72f)
        if (enterableDoor != null) {
            return Pair("Masuk", "Masuk ke ${enterableDoor.displayTitle}")
        }

        // Check Artisan Craft Station near Barn
        if (WorldConfig.dist(px, py, WorldConfig.artisanStationPos.first, WorldConfig.artisanStationPos.second) < 76f) {
            return Pair("Olah", "Mesin Olahan Artisan (Keju, Mayones, Benang Wol, Teh)")
        }

        // Check Northern Mine Entrance!
        if (WorldConfig.dist(px, py, WorldConfig.mineEntrancePos.first, WorldConfig.mineEntrancePos.second) < 88f) {
            return Pair("Tambang", "Masuk Gua Tambang Utara & Upgrade Alat")
        }

        // Check outdoor kitchen hearth
        if (WorldConfig.dist(px, py, WorldConfig.kitchenHearthPos.first, WorldConfig.kitchenHearthPos.second) < 62f) {
            return Pair("Masak", "Tungku Dapur Lembah")
        }

        // Check shipping bin (sell-only — buying is strictly via village NPCs!)
        if (WorldConfig.dist(px, py, WorldConfig.shippingBinPos.first, WorldConfig.shippingBinPos.second) < 62f) {
            return Pair("Kirim", "Peti Kirim (Jual hasil panen saja)")
        }

        // Check village noticeboard
        if (WorldConfig.dist(px, py, WorldConfig.noticeboardPos.first, WorldConfig.noticeboardPos.second) < 66f) {
            return Pair("Papan", "Papan Petani Online & Kunjungan Teman")
        }

        // Check nearby tree for Axe wood chopping
        if (state.selectedTool == ToolType.AXE) {
            val nearTree = WorldConfig.trees.minByOrNull { WorldConfig.dist(px, py, it.x, it.y + 18f) }
            if (nearTree != null && WorldConfig.dist(px, py, nearTree.x, nearTree.y + 18f) < 86f) {
                return Pair("Tebang", "Kumpulkan Kayu Lembah dari pohon")
            }
        }

        // Check nearby valley boulder for Pickaxe stone/ore mining
        if (state.selectedTool == ToolType.PICKAXE) {
            val nearRock = WorldConfig.rocks.minByOrNull { WorldConfig.dist(px, py, it.x, it.y) }
            if (nearRock != null && WorldConfig.dist(px, py, nearRock.x, nearRock.y) < 82f) {
                return Pair("Pecah", "Tambang Batu & Bijih Tembaga")
            }
        }

        // Check nearby loyal pet dog Pipo
        if (state.selectedTool == ToolType.HAND && WorldConfig.dist(px, py, state.dogX, state.dogY) < 62f) {
            return Pair("Elus", "Elus ${state.dogName} (${state.dogAffection}/10 ♥)")
        }

        // Check nearby animal when using Hand or Feed
        val nearAnimal = state.animals.minByOrNull { WorldConfig.dist(px, py, it.x, it.y) }
        if (nearAnimal != null && WorldConfig.dist(px, py, nearAnimal.x, nearAnimal.y) < 68f) {
            if (state.selectedTool == ToolType.HAND) {
                return if (nearAnimal.hasProduct) {
                    Pair("Ambil", "Ambil ${nearAnimal.type.productName} dari ${nearAnimal.name} • ${nearAnimal.behavior.label}")
                } else {
                    Pair("Elus", "Elus ${nearAnimal.name} (${nearAnimal.behavior.label})")
                }
            } else if (state.selectedTool == ToolType.FEED) {
                return Pair("Tabur", "Beri makan ${nearAnimal.name} (${nearAnimal.behavior.label})")
            }
        }

        // Check riverbank for watering can refill or fishing
        if (WorldConfig.isNearRiverbank(px, py, state.weather, state.riverFloodLevel)) {
            if (state.selectedTool == ToolType.WATERING_CAN && state.waterLevel < 100) {
                return Pair("Isi Air", "Isi penyiram di sungai")
            }
            if (state.selectedTool == ToolType.FISHING_ROD) {
                return Pair("Pancing", "Lempar kail ke sungai")
            }
        }

        // Default to active tool label
        val hint = when (state.selectedTool) {
            ToolType.SEEDS -> {
                val seedName = GameCatalog.items[state.selectedSeedId]?.name ?: "Benih"
                val qty = state.inventory[state.selectedSeedId] ?: 0
                "$seedName ($qty)"
            }
            ToolType.WATERING_CAN -> "Air penyiram: ${state.waterLevel}% (Lv ${state.toolLevels["WATERING_CAN"] ?: 1})"
            ToolType.HOE -> "Cangkul ${GameCatalog.toolTierName(state.toolLevels["HOE"] ?: 1)} (Lv ${state.toolLevels["HOE"] ?: 1})"
            ToolType.AXE -> "Kapak ${GameCatalog.toolTierName(state.toolLevels["AXE"] ?: 1)} • Tebang pohon"
            ToolType.PICKAXE -> "Beliung ${GameCatalog.toolTierName(state.toolLevels["PICKAXE"] ?: 1)} • Pecah batu/tambang"
            ToolType.FEED -> "Pakan tersisa: ${state.inventory["feed"] ?: 0}"
            ToolType.FERTILIZER -> "Pupuk tersisa: ${state.inventory["fertilizer"] ?: 0}"
            else -> ""
        }
        return Pair(state.selectedTool.shortLabel, hint)
    }

    fun performPrimaryAction(state: GameWorldUiState): ActionOutcome {
        if (state.currentInterior != InteriorRoomType.NONE) return performInteriorAction(state)
        val px = state.player.x
        val py = state.player.y

        // 0. If actively fishing, reel in or cancel
        if (state.fishing.active) {
            return handleFishingReel(state)
        }

        // 1. Talk to nearby NPC
        val nearNpc = state.npcs.minByOrNull { WorldConfig.dist(px, py, it.x, it.y) }
        if (nearNpc != null && WorldConfig.dist(px, py, nearNpc.x, nearNpc.y) < 82f) {
            val hearts = state.npcHearts[nearNpc.id] ?: 0
            val msg = WorldConfig.buildNpcDialogue(nearNpc, state.weather, state.minuteOfDay, hearts, state.appearance.farmerName)
            val jumpedNpcs = state.npcs.map {
                if (it.id == nearNpc.id) it.copy(hopVz = 135f) else it
            }
            val newHearts = state.npcHearts + (nearNpc.id to (hearts + 1).coerceAtMost(50))
            return ActionOutcome(
                state = state.copy(
                    npcs = jumpedNpcs,
                    npcHearts = newHearts,
                    activeOverlay = ActiveOverlay.DIALOG,
                    activeDialog = ActiveDialog(nearNpc, msg, (hearts + 1).coerceAtMost(50))
                ),
                shouldSave = true
            )
        }

        // 1b. Pick up nearby wild forageable mushroom / berry / herb!
        val nearForage = state.forageItems.minByOrNull { WorldConfig.dist(px, py, it.x, it.y) }
        if (nearForage != null && WorldConfig.dist(px, py, nearForage.x, nearForage.y) < 64f) {
            val itemName = GameCatalog.items[nearForage.itemId]?.name ?: "Hasil Alam"
            val drop = DroppedItem(nextId++, nearForage.itemId, nearForage.x, nearForage.y, 12f, 0f, -15f, 175f)
            return ActionOutcome(
                state = state.copy(
                    forageItems = state.forageItems.filterNot { it.id == nearForage.id },
                    droppedItems = state.droppedItems + drop,
                    player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f),
                    floatingTexts = state.floatingTexts + FloatingText("Dapat $itemName!", nearForage.x, nearForage.y - 24f, Color(0xFFB8F59A))
                ),
                shouldSave = true,
                sfx = FarmSfx.HARVEST
            )
        }

        // 1c. Pray at Mountain Summit Torii Shrine (1x/day blessing!)
        if (WorldConfig.dist(px, py, WorldConfig.mountainSummitPos.first, WorldConfig.mountainSummitPos.second) < 96f) {
            return if (state.lastShrineDay < state.day) {
                val (sx, sy) = WorldConfig.mountainSummitPos
                val blessedPlots = state.plots.map { p ->
                    if (p.cropId.isNotEmpty()) p.copy(moisture = (p.moisture + 0.18f).coerceAtMost(0.95f), health = 1f) else p
                }
                val sparkles = List(12) {
                    Particle(sx + (Random.nextFloat() - 0.5f) * 32f, sy, 22f, (Random.nextFloat() - 0.5f) * 80f, -25f, 110f, 7f, Color(0xFF7BE8FF), 1.2f, 1.2f, ParticleKind.HEART)
                }
                ActionOutcome(
                    state = state.copy(
                        energy = state.maxEnergy,
                        lastShrineDay = state.day,
                        plots = blessedPlots,
                        inventory = state.inventory + ("valley_crystal" to ((state.inventory["valley_crystal"] ?: 0) + 1)),
                        particles = state.particles + sparkles,
                        floatingTexts = state.floatingTexts + FloatingText("Berkah Kuil! Tenaga Penuh +1 Kristal!", sx, sy - 42f, Color(0xFF8BE8FF)),
                        statusBanner = "Doa dikabulkan di Kuil Puncak! Tenaga penuh, tanah subur & +1 Kristal Lembah!"
                    ),
                    shouldSave = true,
                    sfx = FarmSfx.FESTIVAL
                )
            } else {
                ActionOutcome(
                    state = state.copy(floatingTexts = state.floatingTexts + FloatingText("Kuil tenang & damai…", px, py - 38f, Color(0xFFFFE599)))
                )
            }
        }

        // 2. Interactive world stations (All 6 Walkable 3D Building Interiors, Mine Entrance, Kitchen, Shipping, Board)
        val enterRoom = WorldConfig.findEnterableDoorAt(px, py, 72f)
        if (enterRoom != null) {
            houseDoorCooldown = 2.0f
            val spawn = com.example.render3d.BuildingInteriors3DBuilder.spawnPosFor(enterRoom)
            val bounds = com.example.render3d.BuildingInteriors3DBuilder.boundsFor(enterRoom)
            val outsideExit = WorldConfig.exitOutsidePosFor(enterRoom)
            val sfx = if (enterRoom == InteriorRoomType.RED_BARN || enterRoom == InteriorRoomType.CHICKEN_COOP) FarmSfx.ANIMAL else FarmSfx.UI_TAP
            return ActionOutcome(
                state = state.copy(
                    currentInterior = enterRoom,
                    savedOutsideX = outsideExit.first,
                    savedOutsideY = outsideExit.second,
                    player = state.player.copy(x = spawn.first, y = spawn.second, vx = 0f, vy = 0f, facing = FacingDir.UP, walkPhase = 0f, stepHopZ = 0f, jumpVz = 0f, isAirborne = false),
                    cameraX = (bounds[0] + bounds[1]) * 0.5f,
                    cameraY = (bounds[2] + bounds[3]) * 0.5f
                ),
                sfx = sfx
            )
        }
        if (WorldConfig.dist(px, py, WorldConfig.artisanStationPos.first, WorldConfig.artisanStationPos.second) < 76f) {
            return ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.ARTISAN_MAKER), sfx = FarmSfx.UI_TAP)
        }
        if (WorldConfig.dist(px, py, WorldConfig.mineEntrancePos.first, WorldConfig.mineEntrancePos.second) < 88f) {
            val floor = if (state.mineFloor.cells.isEmpty()) generateMineFloor(1) else state.mineFloor
            return ActionOutcome(
                state = state.copy(activeOverlay = ActiveOverlay.MINE, mineFloor = floor),
                sfx = FarmSfx.PICKAXE_MINE
            )
        }
        if (WorldConfig.dist(px, py, WorldConfig.kitchenHearthPos.first, WorldConfig.kitchenHearthPos.second) < 62f) {
            return ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.KITCHEN), sfx = FarmSfx.UI_TAP)
        }
        if (WorldConfig.dist(px, py, WorldConfig.shippingBinPos.first, WorldConfig.shippingBinPos.second) < 62f) {
            return ActionOutcome(
                state = state.copy(
                    activeOverlay = ActiveOverlay.SHOP,
                    activeShopMode = ShopMode.SELL_ONLY,
                    activeShopTitle = "Peti Kirim Hasil Panen"
                ),
                sfx = FarmSfx.UI_TAP
            )
        }
        if (WorldConfig.dist(px, py, WorldConfig.noticeboardPos.first, WorldConfig.noticeboardPos.second) < 66f) {
            return ActionOutcome(state = state.copy(activeOverlay = ActiveOverlay.VILLAGE_BOARD), sfx = FarmSfx.UI_TAP)
        }

        // 2b. Axe wood chopping near valley trees!
        if (state.selectedTool == ToolType.AXE) {
            val nearTree = WorldConfig.trees.minByOrNull { WorldConfig.dist(px, py, it.x, it.y + 18f) }
            if (nearTree != null && WorldConfig.dist(px, py, nearTree.x, nearTree.y + 18f) < 86f) {
                val axeLv = (state.toolLevels["AXE"] ?: 1).coerceIn(1, 4)
                val energyCost = (4 - axeLv / 2).coerceAtLeast(1)
                if (state.energy < energyCost) {
                    return ActionOutcome(state.copy(floatingTexts = state.floatingTexts + FloatingText("Lelah! Makan atau tidur", px, py - 42f, Color(0xFFFF9B85))))
                }
                val yieldQty = if (axeLv >= 3) 3 else if (axeLv == 2) 2 else 1
                val woodDrops = List(yieldQty) {
                    DroppedItem(nextId++, "wood", nearTree.x, nearTree.y + 22f, 16f, (Random.nextFloat() - 0.5f) * 80f, 35f, 170f)
                }
                val chips = List(10) {
                    Particle(nearTree.x, nearTree.y + 16f, 20f, (Random.nextFloat() - 0.5f) * 130f, (Random.nextFloat() - 0.5f) * 90f, 110f, 5f, Color(0xFFA66E3E), 0.6f, 0.6f, ParticleKind.SOIL_CLOD)
                }
                return ActionOutcome(
                    state = state.copy(
                        energy = (state.energy - energyCost).coerceAtLeast(0),
                        droppedItems = state.droppedItems + woodDrops,
                        particles = state.particles + chips,
                        hitShakeTimer = 0.28f,
                        hitShakeX = nearTree.x,
                        hitShakeY = nearTree.y,
                        player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f),
                        floatingTexts = state.floatingTexts + FloatingText("+$yieldQty Kayu Lembah", nearTree.x, nearTree.y - 12f, Color(0xFFFFE599))
                    ),
                    shouldSave = true,
                    sfx = FarmSfx.AXE_CHOP
                )
            }
        }

        // 2c. Pickaxe boulder mining across the valley!
        if (state.selectedTool == ToolType.PICKAXE) {
            val nearRock = WorldConfig.rocks.minByOrNull { WorldConfig.dist(px, py, it.x, it.y) }
            if (nearRock != null && WorldConfig.dist(px, py, nearRock.x, nearRock.y) < 82f) {
                val pickLv = (state.toolLevels["PICKAXE"] ?: 1).coerceIn(1, 4)
                val energyCost = (4 - pickLv / 2).coerceAtLeast(1)
                if (state.energy < energyCost) {
                    return ActionOutcome(state.copy(floatingTexts = state.floatingTexts + FloatingText("Lelah! Makan atau tidur", px, py - 42f, Color(0xFFFF9B85))))
                }
                val stoneYield = if (pickLv >= 3) 2 else 1
                val bonusOre = Random.nextFloat() < (0.28f + pickLv * 0.14f)
                val rockDrops = mutableListOf<DroppedItem>()
                repeat(stoneYield) {
                    rockDrops.add(DroppedItem(nextId++, "stone", nearRock.x, nearRock.y, 14f, (Random.nextFloat() - 0.5f) * 85f, 25f, 175f))
                }
                if (bonusOre) {
                    rockDrops.add(DroppedItem(nextId++, "copper_ore", nearRock.x, nearRock.y, 18f, (Random.nextFloat() - 0.5f) * 70f, -20f, 200f))
                }
                val sparks = List(10) {
                    Particle(nearRock.x, nearRock.y, 14f, (Random.nextFloat() - 0.5f) * 140f, (Random.nextFloat() - 0.5f) * 90f, 125f, 4.5f, if (bonusOre) Color(0xFFE08B4F) else Color(0xFFB5BEC4), 0.55f, 0.55f, ParticleKind.SLASH_SPARK)
                }
                val msg = if (bonusOre) "+$stoneYield Batu & Bijih Tembaga!" else "+$stoneYield Batu Lembah"
                return ActionOutcome(
                    state = state.copy(
                        energy = (state.energy - energyCost).coerceAtLeast(0),
                        droppedItems = state.droppedItems + rockDrops,
                        particles = state.particles + sparks,
                        hitShakeTimer = 0.28f,
                        hitShakeX = nearRock.x,
                        hitShakeY = nearRock.y,
                        player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f),
                        floatingTexts = state.floatingTexts + FloatingText(msg, nearRock.x, nearRock.y - 18f, Color(0xFFDCEEF8))
                    ),
                    shouldSave = true,
                    sfx = FarmSfx.PICKAXE_MINE
                )
            }
        }

        // 3. Loyal Pet Dog & Animal interaction with Hand
        if (state.selectedTool == ToolType.HAND) {
            if (WorldConfig.dist(px, py, state.dogX, state.dogY) < 62f) {
                val newAff = if (!state.dogPettedToday) (state.dogAffection + 1).coerceAtMost(10) else state.dogAffection
                val heartsBurst = List(4) {
                    Particle(
                        x = state.dogX + (Random.nextFloat() - 0.5f) * 24f,
                        y = state.dogY - 18f,
                        z = 16f,
                        vx = (Random.nextFloat() - 0.5f) * 18f,
                        vy = -24f,
                        size = 8.5f,
                        color = Color(0xFFFF6B8B),
                        life = 1.05f,
                        maxLife = 1.05f,
                        kind = ParticleKind.HEART
                    )
                }
                return ActionOutcome(
                    state = state.copy(
                        dogPettedToday = true,
                        dogAffection = newAff,
                        dogHopVz = 180f,
                        particles = state.particles + heartsBurst,
                        floatingTexts = state.floatingTexts + FloatingText("${state.dogName}: Guk! ♥", state.dogX, state.dogY - 36f, Color(0xFFFFD1DC)),
                        player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f)
                    ),
                    shouldSave = true,
                    sfx = FarmSfx.DOG_BARK
                )
            }
            val nearAnimal = state.animals.minByOrNull { WorldConfig.dist(px, py, it.x, it.y) }
            if (nearAnimal != null && WorldConfig.dist(px, py, nearAnimal.x, nearAnimal.y) < 68f) {
                return interactWithAnimal(state, nearAnimal)
            }
        }

        // 4. Riverbank / Lily Pond / Garden Well refill or cast fishing rod
        if (WorldConfig.isNearRiverbank(px, py, state.weather, state.riverFloodLevel)) {
            if (state.selectedTool == ToolType.WATERING_CAN && state.waterLevel < 100) {
                val splashParticles = List(10) {
                    Particle(
                        x = px + (Random.nextFloat() - 0.5f) * 32f,
                        y = py,
                        z = 6f,
                        vx = (Random.nextFloat() - 0.5f) * 90f,
                        vy = (Random.nextFloat() - 0.5f) * 60f,
                        vz = 110f + Random.nextFloat() * 70f,
                        size = 5f,
                        color = Color(0xFF7FD5FF),
                        life = 0.65f,
                        maxLife = 0.65f,
                        kind = ParticleKind.WATER_DROP
                    )
                }
                return ActionOutcome(
                    state = state.copy(
                        waterLevel = 100,
                        player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f),
                        particles = state.particles + splashParticles,
                        floatingTexts = state.floatingTexts + FloatingText("Penyiram Penuh!", px, py - 42f, Color(0xFF7FD5FF))
                    )
                )
            }
            val nearWellOnly = WorldConfig.dist(px, py, WorldConfig.gardenWellPos.first, WorldConfig.gardenWellPos.second) < 75f
            if (state.selectedTool == ToolType.FISHING_ROD && !nearWellOnly) {
                if (state.energy < 4) {
                    return ActionOutcome(state.copy(floatingTexts = state.floatingTexts + FloatingText("Tenaga habis! Makan atau tidur", px, py - 42f, Color(0xFFFF9B85))))
                }
                val nearPond = WorldConfig.dist(px, py, WorldConfig.pondCenter.first, WorldConfig.pondCenter.second) < WorldConfig.POND_RX + 95f
                val bobX = if (nearPond) WorldConfig.pondCenter.first else WorldConfig.riverCenterX(py)
                val bobY = if (nearPond) WorldConfig.pondCenter.second else py
                return ActionOutcome(
                    state = state.copy(
                        energy = (state.energy - 4).coerceAtLeast(0),
                        player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f),
                        fishing = FishingState(
                            active = true,
                            bobberX = bobX,
                            bobberY = bobY,
                            waitTimer = 2.0f + Random.nextFloat() * 3.0f
                        ),
                        particles = state.particles + Particle(bobX, bobY, 0f, 0f, 0f, 0f, 8f, Color.White, 0.6f, 0.6f, ParticleKind.SPLASH_RING)
                    )
                )
            }
        }

        // 5. Feed throwing physics!
        if (state.selectedTool == ToolType.FEED) {
            val feedQty = state.inventory["feed"] ?: 0
            if (feedQty <= 0) {
                return ActionOutcome(state.copy(floatingTexts = state.floatingTexts + FloatingText("Pakan habis! Beli di Pak Darma (Desa)", px, py - 42f, Color(0xFFFFB5A7))))
            }
            val (tx, ty) = getFacingTilePoint(state)
            val pellets = List(3) {
                val angle = Random.nextFloat() * (2f * PI.toFloat())
                FeedPellet(
                    id = nextId++,
                    x = px,
                    y = py - 8f,
                    z = 22f,
                    vx = (tx - px) * 1.9f + cos(angle) * 35f,
                    vy = (ty - py) * 1.9f + sin(angle) * 35f,
                    vz = 110f + Random.nextFloat() * 55f
                )
            }
            val newInv = if (feedQty <= 1) state.inventory - "feed" else state.inventory + ("feed" to (feedQty - 1))
            return ActionOutcome(
                state = state.copy(
                    inventory = newInv,
                    player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f),
                    feedPellets = state.feedPellets + pellets,
                    floatingTexts = state.floatingTexts + FloatingText("Tabur Pakan!", tx, ty - 24f, Color(0xFFFFE58F))
                ),
                shouldSave = true
            )
        }

        // 6. Farm plot tool physics (Hoe, Watering Can, Seeds, Hand Harvest, Sickle)
        val (targetX, targetY) = getFacingTilePoint(state)
        val plotCoord = WorldConfig.findPlotAt(targetX, targetY) ?: WorldConfig.findPlotAt(px, py)
        if (plotCoord != null) {
            return applyToolToPlot(state, plotCoord.first, plotCoord.second)
        }

        // Even if no plot is hit, trigger satisfying tool swing animation
        return ActionOutcome(
            state = state.copy(player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f))
        )
    }

    private fun handleFishingReel(state: GameWorldUiState): ActionOutcome {
        val f = state.fishing
        val px = state.player.x
        val py = state.player.y
        if (f.biting) {
            val isRainy = state.weather == WeatherType.HUJAN || state.weather == WeatherType.BADAI
            val fishId = if (isRainy || Random.nextFloat() < 0.35f) "fish_catfish" else "fish_carp"
            val drop = DroppedItem(
                id = nextId++,
                itemId = fishId,
                x = f.bobberX,
                y = f.bobberY,
                z = 12f,
                vx = (px - f.bobberX) * 1.6f,
                vy = (py - f.bobberY) * 1.6f,
                vz = 210f
            )
            val splashes = List(10) {
                Particle(
                    f.bobberX, f.bobberY, 4f,
                    (Random.nextFloat() - 0.5f) * 110f,
                    (Random.nextFloat() - 0.5f) * 90f,
                    120f + Random.nextFloat() * 80f,
                    5.5f, Color(0xFFB3E8FF), 0.7f, 0.7f, ParticleKind.WATER_DROP
                )
            }
            return ActionOutcome(
                state = state.copy(
                    fishing = FishingState(active = false),
                    droppedItems = state.droppedItems + drop,
                    particles = state.particles + splashes,
                    floatingTexts = state.floatingTexts + FloatingText("Dapat Ikan!", px, py - 46f, Color(0xFF9DF2B0))
                ),
                shouldSave = true
            )
        }
        return ActionOutcome(state = state.copy(fishing = FishingState(active = false)))
    }

    private fun interactWithAnimal(state: GameWorldUiState, animal: LivestockState): ActionOutcome {
        val drops = state.droppedItems.toMutableList()
        val particles = state.particles.toMutableList()
        val floats = state.floatingTexts.toMutableList()

        var collected = false
        val updatedAnimals = state.animals.map { a ->
            if (a.animalId != animal.animalId) a
            else {
                var hasProd = a.hasProduct
                if (hasProd) {
                    collected = true
                    hasProd = false
                    drops.add(
                        DroppedItem(
                            id = nextId++,
                            itemId = a.type.productId,
                            x = a.x,
                            y = a.y,
                            z = 16f,
                            vx = (Random.nextFloat() - 0.5f) * 60f,
                            vy = -25f,
                            vz = 175f
                        )
                    )
                }
                val newAffection = if (!a.pettedToday) (a.affection + 1).coerceAtMost(10) else a.affection
                a.copy(
                    hasProduct = hasProd,
                    pettedToday = true,
                    affection = newAffection,
                    wetness = (a.wetness * 0.55f).coerceAtLeast(0f),
                    mood = 1f,
                    hopVz = 160f,
                    emoteTimer = 1.6f,
                    emoteKind = "HEART"
                )
            }
        }

        repeat(4) {
            particles.add(
                Particle(
                    x = animal.x + (Random.nextFloat() - 0.5f) * 28f,
                    y = animal.y - 24f,
                    z = 16f,
                    vx = (Random.nextFloat() - 0.5f) * 18f,
                    vy = -26f,
                    size = 9f,
                    color = Color(0xFFFF6B8B),
                    life = 1.1f,
                    maxLife = 1.1f,
                    kind = ParticleKind.HEART
                )
            )
        }
        val msg = if (collected) "Panen ${animal.type.productName}!" else "${animal.name} senang! ♥"
        floats.add(FloatingText(msg, animal.x, animal.y - 40f, Color(0xFFFFD1DC)))

        return ActionOutcome(
            state = state.copy(
                animals = updatedAnimals,
                droppedItems = drops,
                particles = particles,
                floatingTexts = floats,
                player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f)
            ),
            shouldSave = true
        )
    }

    private fun computeAoETargetCoords(col: Int, row: Int, facing: FacingDir, level: Int): List<Pair<Int, Int>> {
        val raw = when {
            level >= 4 -> buildList {
                for (dc in -1..1) for (dr in -1..1) add(Pair(col + dc, row + dr))
            }
            level == 3 -> when (facing) {
                FacingDir.UP -> listOf(Pair(col, row), Pair(col, row - 1), Pair(col, row - 2))
                FacingDir.DOWN -> listOf(Pair(col, row), Pair(col, row + 1), Pair(col, row + 2))
                FacingDir.LEFT -> listOf(Pair(col, row), Pair(col - 1, row), Pair(col - 2, row))
                FacingDir.RIGHT -> listOf(Pair(col, row), Pair(col + 1, row), Pair(col + 2, row))
            }
            level == 2 -> when (facing) {
                FacingDir.UP -> listOf(Pair(col, row), Pair(col, row - 1))
                FacingDir.DOWN -> listOf(Pair(col, row), Pair(col, row + 1))
                FacingDir.LEFT -> listOf(Pair(col, row), Pair(col - 1, row))
                FacingDir.RIGHT -> listOf(Pair(col, row), Pair(col + 1, row))
            }
            else -> listOf(Pair(col, row))
        }
        return raw.filter { (c, r) -> c in 0 until WorldConfig.PLOT_COLS && r in 0 until WorldConfig.PLOT_ROWS }
    }

    private fun applyToolToPlot(state: GameWorldUiState, col: Int, row: Int): ActionOutcome {
        val idx = state.plots.indexOfFirst { it.col == col && it.row == row }
        if (idx == -1) return ActionOutcome(state)
        val plot = state.plots[idx]
        val (cx, cy) = WorldConfig.plotCenter(col, row)
        val px = state.player.x
        val py = state.player.y

        val particles = state.particles.toMutableList()
        val drops = state.droppedItems.toMutableList()
        val floats = state.floatingTexts.toMutableList()
        var energy = state.energy
        var waterLevel = state.waterLevel
        var inventory = state.inventory
        val updatedPlots = state.plots.toMutableList()
        var didChange = false
        var sfx: FarmSfx? = null

        when (state.selectedTool) {
            ToolType.HOE -> {
                val hoeLv = (state.toolLevels["HOE"] ?: 1).coerceIn(1, 4)
                val baseCost = if (hoeLv >= 3) 2 else 3
                val heavySoil = plot.puddleDepth > 0.22f || plot.moisture > 0.76f || plot.compaction > 0.65f
                val extraWeight = when {
                    plot.puddleDepth > 0.52f -> 3
                    heavySoil -> 2
                    else -> 0
                }
                val cost = baseCost + extraWeight
                if (energy < cost) {
                    floats.add(FloatingText("Lelah! Tanah berat ($cost Tenaga)", px, py - 42f, Color(0xFFFF9B85)))
                } else {
                    val targets = computeAoETargetCoords(col, row, state.player.facing, hoeLv)
                    var workedCount = 0
                    var drainedAny = false
                    for ((tc, tr) in targets) {
                        val tIdx = updatedPlots.indexOfFirst { it.col == tc && it.row == tr }
                        if (tIdx != -1) {
                            val tp = updatedPlots[tIdx]
                            val needsTilling = !tp.tilled
                            val needsAeration = tp.tilled && (tp.compaction > 0.28f || tp.puddleDepth > 0.14f)
                            if (needsTilling || needsAeration) {
                                if (tp.puddleDepth > 0.20f) drainedAny = true
                                updatedPlots[tIdx] = tp.copy(
                                    tilled = true,
                                    compaction = 0f,
                                    puddleDepth = (tp.puddleDepth * 0.15f).coerceAtLeast(0f),
                                    hasWeed = false,
                                    bounceScale = 1.14f
                                )
                                workedCount++
                                val (tcx, tcy) = WorldConfig.plotCenter(tc, tr)
                                repeat(if (heavySoil) 8 else 6) {
                                    particles.add(
                                        Particle(
                                            x = tcx + (Random.nextFloat() - 0.5f) * 20f,
                                            y = tcy + (Random.nextFloat() - 0.5f) * 14f,
                                            z = 6f,
                                            vx = (Random.nextFloat() - 0.5f) * 115f,
                                            vy = (Random.nextFloat() - 0.5f) * 85f,
                                            vz = 115f + Random.nextFloat() * 90f,
                                            size = if (heavySoil) 6.5f else 5f + Random.nextFloat() * 3.5f,
                                            color = if (tp.moisture > 0.7f) Color(0xFF56341B) else Color(0xFF7A4F2B),
                                            life = 0.6f,
                                            maxLife = 0.6f,
                                            kind = ParticleKind.SOIL_CLOD
                                        )
                                    )
                                }
                            }
                        }
                    }
                    if (workedCount > 0) {
                        energy = (energy - cost).coerceAtLeast(0)
                        didChange = true
                        sfx = FarmSfx.HOE
                        when {
                            heavySoil -> floats.add(FloatingText("Tanah Becek Berat! (-$cost Tenaga)", cx, cy - 30f, Color(0xFFFFD080)))
                            drainedAny -> floats.add(FloatingText("Gembur & Kuras Genangan!", cx, cy - 28f, Color(0xFFB3E5FC)))
                            workedCount > 1 -> floats.add(FloatingText("Cangkul $workedCount Petak!", cx, cy - 28f, Color(0xFFFFE599)))
                        }
                    }
                }
            }

            ToolType.WATERING_CAN -> {
                val waterLv = (state.toolLevels["WATERING_CAN"] ?: 1).coerceIn(1, 4)
                val cost = if (waterLv >= 3) 1 else 2
                val waterUse = (5 - waterLv + 1).coerceAtLeast(2)
                if (waterLevel <= 0) {
                    floats.add(FloatingText("Air habis! Isi di sungai", px, py - 42f, Color(0xFF8CD3FF)))
                } else if (energy < cost) {
                    floats.add(FloatingText("Lelah! Makan atau tidur", px, py - 42f, Color(0xFFFF9B85)))
                } else {
                    val targets = computeAoETargetCoords(col, row, state.player.facing, waterLv)
                    energy = (energy - cost).coerceAtLeast(0)
                    waterLevel = (waterLevel - waterUse).coerceAtLeast(0)
                    for ((tc, tr) in targets) {
                        val tIdx = updatedPlots.indexOfFirst { it.col == tc && it.row == tr }
                        if (tIdx != -1) {
                            val p = updatedPlots[tIdx]
                            val nextPuddle = if (p.moisture > 0.90f) (p.puddleDepth + 0.08f).coerceAtMost(0.45f) else p.puddleDepth
                            updatedPlots[tIdx] = p.copy(
                                moisture = 0.92f,
                                puddleDepth = nextPuddle,
                                swayVelocity = p.swayVelocity + 3.2f,
                                bounceScale = 1.08f
                            )
                            val (tcx, tcy) = WorldConfig.plotCenter(tc, tr)
                            repeat(6) {
                                particles.add(
                                    Particle(
                                        x = px + (tcx - px) * 0.4f,
                                        y = py - 8f,
                                        z = 24f,
                                        vx = (tcx - px) * 2.1f + (Random.nextFloat() - 0.5f) * 45f,
                                        vy = (tcy - py) * 2.1f + (Random.nextFloat() - 0.5f) * 45f,
                                        vz = 65f + Random.nextFloat() * 40f,
                                        size = 4.5f,
                                        color = Color(0xFF66C7FF),
                                        life = 0.45f,
                                        maxLife = 0.45f,
                                        kind = ParticleKind.WATER_DROP
                                    )
                                )
                            }
                        }
                    }
                    didChange = true
                    sfx = FarmSfx.WATER
                    if (targets.size > 1) {
                        floats.add(FloatingText("Siram ${targets.size} Petak!", cx, cy - 28f, Color(0xFF8CE0FF)))
                    }
                }
            }

            ToolType.SEEDS -> {
                val seedQty = inventory[state.selectedSeedId] ?: 0
                val crop = GameCatalog.cropBySeedId[state.selectedSeedId]
                if (seedQty <= 0 || crop == null) {
                    floats.add(FloatingText("Benih habis! Beli di Pak Bima (Desa)", px, py - 42f, Color(0xFFFFB5A7)))
                } else if (!plot.tilled) {
                    floats.add(FloatingText("Cangkul tanah dulu!", cx, cy - 26f, Color(0xFFFFE58F)))
                } else if (plot.cropId.isNotEmpty()) {
                    floats.add(FloatingText("Sudah ditanami!", cx, cy - 26f, Color(0xFFFFE58F)))
                } else {
                    inventory = if (seedQty <= 1) inventory - state.selectedSeedId else inventory + (state.selectedSeedId to (seedQty - 1))
                    updatedPlots[idx] = plot.copy(cropId = crop.id, stage = 0, growth = 0.05f, health = 1f, bounceScale = 1.18f)
                    didChange = true
                    sfx = FarmSfx.UI_TAP
                    repeat(8) {
                        particles.add(
                            Particle(
                                x = cx,
                                y = cy,
                                z = 18f,
                                vx = (Random.nextFloat() - 0.5f) * 75f,
                                vy = (Random.nextFloat() - 0.5f) * 65f,
                                vz = 95f + Random.nextFloat() * 55f,
                                size = 4f,
                                color = Color(0xFFEBD28D),
                                life = 0.5f,
                                maxLife = 0.5f,
                                kind = ParticleKind.SEED_SPECK
                            )
                        )
                    }
                    floats.add(FloatingText("Tanam ${crop.name}", cx, cy - 28f, Color(0xFFB8F29A)))
                }
            }

            ToolType.HAND -> {
                if (plot.cropId.isNotEmpty() && plot.stage >= 4) {
                    val crop = GameCatalog.cropById[plot.cropId]
                    if (crop != null) {
                        val bonusDrop = when {
                            plot.fertilized -> if (Random.nextFloat() < 0.72f) 3 else 2
                            plot.health >= 0.88f && Random.nextFloat() < 0.45f -> 2
                            else -> 1
                        }
                        repeat(bonusDrop) {
                            drops.add(
                                DroppedItem(
                                    id = nextId++,
                                    itemId = crop.id,
                                    x = cx + (it * 8f),
                                    y = cy,
                                    z = 14f,
                                    vx = (Random.nextFloat() - 0.5f) * 60f,
                                    vy = -35f,
                                    vz = 190f
                                )
                            )
                        }
                        if (plot.fertilized) {
                            floats.add(FloatingText("Panen Emas ★ +$bonusDrop ${crop.name}", cx, cy - 32f, Color(0xFFFFE57F)))
                        } else if (bonusDrop > 1) {
                            floats.add(FloatingText("Panen Prima! +$bonusDrop ${crop.name}", cx, cy - 32f, Color(0xFFFFE57F)))
                        }
                        updatedPlots[idx] = if (crop.regrows) {
                            plot.copy(stage = 2, growth = 0.5f, fertilized = false, bounceScale = 1.22f, swayVelocity = 5.5f)
                        } else {
                            plot.copy(cropId = "", stage = 0, growth = 0f, health = 1f, fertilized = false, bounceScale = 1.1f)
                        }
                        didChange = true
                        sfx = FarmSfx.HARVEST
                    }
                } else if (plot.hasWeed) {
                    updatedPlots[idx] = plot.copy(hasWeed = false)
                    drops.add(DroppedItem(nextId++, "weed_herb", cx, cy, 10f, 0f, -20f, 150f))
                    didChange = true
                    sfx = FarmSfx.HARVEST
                }
            }

            ToolType.SICKLE -> {
                if (plot.hasWeed) {
                    updatedPlots[idx] = plot.copy(hasWeed = false)
                    drops.add(DroppedItem(nextId++, "weed_herb", cx, cy, 10f, 0f, -20f, 165f))
                    didChange = true
                    sfx = FarmSfx.HARVEST
                    repeat(8) {
                        particles.add(
                            Particle(
                                cx, cy, 10f,
                                (Random.nextFloat() - 0.5f) * 120f,
                                (Random.nextFloat() - 0.5f) * 80f,
                                95f, 5f, Color(0xFF7AD668), 0.5f, 0.5f, ParticleKind.SLASH_SPARK
                            )
                        )
                    }
                } else if (plot.cropId.isNotEmpty() && plot.stage >= 4) {
                    val crop = GameCatalog.cropById[plot.cropId]
                    if (crop != null) {
                        val bonusDrop = when {
                            plot.fertilized -> if (Random.nextFloat() < 0.72f) 3 else 2
                            plot.health >= 0.88f && Random.nextFloat() < 0.45f -> 2
                            else -> 1
                        }
                        repeat(bonusDrop) {
                            drops.add(DroppedItem(nextId++, crop.id, cx + (it * 8f), cy, 14f, 0f, -35f, 190f))
                        }
                        if (plot.fertilized) {
                            floats.add(FloatingText("Panen Emas ★ +$bonusDrop ${crop.name}", cx, cy - 32f, Color(0xFFFFE57F)))
                        } else if (bonusDrop > 1) {
                            floats.add(FloatingText("Panen Prima! +$bonusDrop ${crop.name}", cx, cy - 32f, Color(0xFFFFE57F)))
                        }
                        updatedPlots[idx] = if (crop.regrows) {
                            plot.copy(stage = 2, growth = 0.5f, fertilized = false, swayVelocity = 6f)
                        } else {
                            plot.copy(cropId = "", stage = 0, growth = 0f, health = 1f, fertilized = false)
                        }
                        didChange = true
                        sfx = FarmSfx.HARVEST
                    }
                }
            }

            ToolType.FERTILIZER -> {
                val fertQty = inventory["fertilizer"] ?: 0
                if (fertQty <= 0) {
                    floats.add(FloatingText("Pupuk habis! Beli di Pak Bima", px, py - 42f, Color(0xFFFFB5A7)))
                } else if (!plot.tilled) {
                    floats.add(FloatingText("Cangkul tanah dulu!", cx, cy - 26f, Color(0xFFFFE58F)))
                } else if (plot.fertilized) {
                    floats.add(FloatingText("Sudah diberi pupuk!", cx, cy - 26f, Color(0xFFB8F29A)))
                } else {
                    inventory = if (fertQty <= 1) inventory - "fertilizer" else inventory + ("fertilizer" to (fertQty - 1))
                    updatedPlots[idx] = plot.copy(fertilized = true, health = 1f, bounceScale = 1.15f)
                    didChange = true
                    sfx = FarmSfx.HARVEST
                    repeat(8) {
                        particles.add(
                            Particle(
                                cx, cy, 14f,
                                (Random.nextFloat() - 0.5f) * 75f,
                                (Random.nextFloat() - 0.5f) * 65f,
                                90f, 4.8f, Color(0xFFA2E856), 0.55f, 0.55f, ParticleKind.SEED_SPECK
                            )
                        )
                    }
                    floats.add(FloatingText("Pupuk Subur! ★", cx, cy - 28f, Color(0xFFA2E856)))
                }
            }

            else -> Unit
        }

        return ActionOutcome(
            state = state.copy(
                plots = updatedPlots,
                energy = energy,
                waterLevel = waterLevel,
                inventory = inventory,
                particles = particles,
                droppedItems = drops,
                floatingTexts = floats,
                player = state.player.copy(toolSwingActive = true, toolSwingProgress = 0.01f)
            ),
            shouldSave = didChange,
            sfx = sfx
        )
    }

    fun generateMineFloor(floor: Int): MineFloorState {
        val cells = MutableList(15) { i ->
            val r = Random.nextFloat()
            val kind = when {
                r < 0.14f -> MineRockKind.EMPTY
                floor >= 5 && r < 0.30f -> MineRockKind.CRYSTAL
                floor >= 4 && r < 0.52f -> MineRockKind.GOLD
                floor >= 2 && r < 0.62f -> MineRockKind.SILVER
                r < 0.78f -> MineRockKind.COPPER
                else -> MineRockKind.STONE
            }
            val hp = when (kind) {
                MineRockKind.GOLD, MineRockKind.CRYSTAL -> 2
                MineRockKind.EMPTY -> 0
                else -> 1
            }
            MineCell(index = i, kind = kind, hp = hp)
        }
        return MineFloorState(floor = floor.coerceIn(1, 5), cells = cells, ladderFound = false)
    }

    private fun rollWeatherForSeason(season: Season): WeatherType {
        val roll = Random.nextFloat()
        return when (season) {
            Season.SEMI -> when {
                roll < 0.45f -> WeatherType.CERAH
                roll < 0.68f -> WeatherType.BERAWAN
                roll < 0.84f -> WeatherType.BERANGIN
                else -> WeatherType.HUJAN
            }
            Season.PANAS -> when {
                roll < 0.55f -> WeatherType.CERAH
                roll < 0.72f -> WeatherType.BERANGIN
                roll < 0.88f -> WeatherType.HUJAN
                else -> WeatherType.BADAI
            }
            Season.GUGUR -> when {
                roll < 0.35f -> WeatherType.CERAH
                roll < 0.65f -> WeatherType.BERANGIN
                roll < 0.88f -> WeatherType.BERAWAN
                else -> WeatherType.HUJAN
            }
            Season.HUJAN -> when {
                roll < 0.22f -> WeatherType.BERAWAN
                roll < 0.68f -> WeatherType.HUJAN
                else -> WeatherType.BADAI
            }
            Season.DINGIN -> when {
                roll < 0.42f -> WeatherType.CERAH
                roll < 0.78f -> WeatherType.BERAWAN
                else -> WeatherType.BERANGIN
            }
        }
    }

    fun advanceToNextDay(state: GameWorldUiState, faintedAtMidnight: Boolean = false): GameWorldUiState {
        val nextDay = state.day + 1
        val seasonIdx = ((nextDay - 1) / 14) % Season.entries.size
        val nextSeason = Season.entries[seasonIdx]
        val tomorrowSeasonIdx = (nextDay / 14) % Season.entries.size
        val tomorrowSeason = Season.entries[tomorrowSeasonIdx]

        // Apply yesterday's TV Forecast today, and roll tomorrow's forecast accurately!
        val nextWeather = state.tomorrowWeather
        val nextTomorrowWeather = rollWeatherForSeason(tomorrowSeason)
        val willRain = nextWeather == WeatherType.HUJAN || nextWeather == WeatherType.BADAI
        val nextFloodLevel = when (nextWeather) {
            WeatherType.BADAI -> 0.85f
            WeatherType.HUJAN -> 0.45f
            WeatherType.BERAWAN -> 0.10f
            else -> 0f
        }

        // Sprinkler irrigation coverage overnight
        val irrigatedCoords = HashSet<Pair<Int, Int>>()
        for (p in state.plots) {
            if (p.sprinklerLevel == 1) {
                irrigatedCoords.add(Pair(p.col, p.row))
                irrigatedCoords.add(Pair(p.col + 1, p.row))
                irrigatedCoords.add(Pair(p.col - 1, p.row))
                irrigatedCoords.add(Pair(p.col, p.row + 1))
                irrigatedCoords.add(Pair(p.col, p.row - 1))
            } else if (p.sprinklerLevel >= 2) {
                for (dc in -1..1) for (dr in -1..1) irrigatedCoords.add(Pair(p.col + dc, p.row + dr))
            }
        }

        // Grow watered crops overnight, apply soil moisture, puddling, sprinkler hydration & health!
        val grownPlots = state.plots.map { plot ->
            val irrigated = Pair(plot.col, plot.row) in irrigatedCoords
            val morningMoisture = if (willRain) 0.96f else if (irrigated) 0.78f else (plot.moisture * 0.40f).coerceAtLeast(0.12f)
            val morningPuddle = when (nextWeather) {
                WeatherType.BADAI -> (plot.puddleDepth + 0.65f).coerceAtMost(0.95f)
                WeatherType.HUJAN -> (plot.puddleDepth + 0.35f).coerceAtMost(0.60f)
                else -> 0f
            }
            var health = plot.health
            var growth = plot.growth
            var stage = plot.stage
            if (plot.cropId.isNotEmpty()) {
                val stress = (if (plot.moisture < 0.2f && !irrigated && !willRain) -0.15f else 0f) +
                    (if (plot.compaction > 0.72f) -0.10f else 0f) +
                    (if (plot.puddleDepth > 0.65f) -0.10f else 0f)
                health = (health + if (stress < 0f) stress else 0.12f).coerceIn(0.2f, 1f)

                if (stage < 4) {
                    val crop = GameCatalog.cropById[plot.cropId]
                    if (crop != null) {
                        val effectiveMoisture = if (irrigated || willRain) max(plot.moisture, 0.78f) else plot.moisture
                        val moistureBonus = if (effectiveMoisture >= 0.38f) 1.0f else 0.35f
                        val healthFactor = (0.6f + health * 0.45f)
                        val fertBonus = if (plot.fertilized) 1.25f else 1f
                        growth = (growth + (1f / crop.daysToGrow) * moistureBonus * healthFactor * fertBonus).coerceAtMost(1f)
                        stage = (growth * 4f).toInt().coerceIn(0, 4)
                    }
                }
            }
            val newWeed = if (!plot.tilled && plot.cropId.isEmpty() && !plot.hasWeed && Random.nextFloat() < 0.08f) true else plot.hasWeed
            plot.copy(
                growth = growth,
                stage = stage,
                moisture = morningMoisture,
                puddleDepth = morningPuddle,
                health = health,
                hasWeed = newWeed
            )
        }

        // Livestock overnight product generation & weather mood impact!
        val updatedAnimals = state.animals.map { a ->
            val pigRainBonus = a.type == AnimalType.PIG && nextWeather == WeatherType.HUJAN
            val produces = a.fedToday || a.hunger >= 0.45f || pigRainBonus
            a.copy(
                ageDays = a.ageDays + 1,
                hasProduct = a.hasProduct || produces,
                fedToday = false,
                pettedToday = false,
                hunger = (a.hunger - 0.35f).coerceAtLeast(0.25f),
                wetness = if (willRain) 0.45f else 0f,
                mood = if (pigRainBonus) 1f else if (nextWeather == WeatherType.BADAI) 0.68f else 0.88f,
                behavior = if (pigRainBonus) AnimalBehavior.MUD_WALLOWING else AnimalBehavior.ROAMING
            )
        }

        // Spouse loving morning breakfast gift!
        var nextInventory = state.inventory
        val spouseNpc = state.npcs.firstOrNull { it.id == state.spouseNpcId }
        val spouseMorningRaw = if (spouseNpc != null) {
            val breakfastId = if (nextDay % 2 == 0) "dish_omelet" else "dish_corn_milk"
            nextInventory = nextInventory + (breakfastId to ((nextInventory[breakfastId] ?: 0) + 1))
            val dishName = GameCatalog.items[breakfastId]?.name ?: "Sarapan"
            "${spouseNpc.name} menyiapkan $dishName ♥"
        } else ""
        val spouseMsg = if (spouseMorningRaw.isNotEmpty()) " • $spouseMorningRaw" else ""

        val festivalRaw = if (GameCatalog.isFestivalDay(nextDay)) {
            "HARI FESTIVAL: ${GameCatalog.festivalForSeason(nextSeason).title}!"
        } else ""
        val festNote = if (festivalRaw.isNotEmpty()) " • $festivalRaw" else ""

        val cropsReadyCount = grownPlots.count { it.cropId.isNotEmpty() && it.stage >= 4 }
        val productsReadyCount = updatedAnimals.count { it.hasProduct }
        val nextEnergy = if (faintedAtMidnight) {
            (state.maxEnergy * 0.75f).toInt().coerceAtLeast(35)
        } else {
            state.maxEnergy
        }
        val report = DailySummaryReport(
            endedDay = state.day,
            newDay = nextDay,
            newSeason = nextSeason,
            weatherToday = nextWeather,
            tomorrowForecast = nextTomorrowWeather,
            faintedAtMidnight = faintedAtMidnight,
            earnedYesterday = state.todayEarned,
            harvestedYesterday = state.todayHarvested,
            cropsGrownCount = cropsReadyCount,
            productsReadyCount = productsReadyCount,
            seasonChanged = nextSeason != state.season,
            spouseMorningNote = spouseMorningRaw,
            festivalNote = festivalRaw
        )

        houseDoorCooldown = 2.0f
        return state.copy(
            day = nextDay,
            season = nextSeason,
            minuteOfDay = 390, // 06:30 fresh morning!
            weather = nextWeather,
            tomorrowWeather = nextTomorrowWeather,
            riverFloodLevel = nextFloodLevel,
            energy = nextEnergy,
            inventory = nextInventory,
            plots = grownPlots,
            animals = updatedAnimals,
            dogX = 612f,
            dogY = 820f,
            dogVx = 0f,
            dogVy = 0f,
            dogPettedToday = false,
            todayEarned = 0,
            todayHarvested = 0,
            dailySummary = report,
            forageItems = WorldConfig.createDailyForageItems(nextDay),
            mineFloor = generateMineFloor(1),
            fishing = FishingState(active = false),
            currentInterior = InteriorRoomType.NONE,
            activeOverlay = ActiveOverlay.DAILY_SUMMARY,
            player = state.player.copy(
                x = WorldConfig.farmhouseDoor.first,
                y = WorldConfig.farmhouseDoor.second + 20f,
                vx = 0f,
                vy = 0f,
                facing = FacingDir.DOWN
            ),
            cameraX = WorldConfig.farmhouseDoor.first,
            cameraY = WorldConfig.farmhouseDoor.second + 20f,
            floatingTexts = listOf(
                FloatingText(
                    "Hari $nextDay • Musim ${nextSeason.label} (${nextWeather.label})",
                    WorldConfig.farmhouseDoor.first,
                    WorldConfig.farmhouseDoor.second - 35f,
                    Color(0xFFFFF1A8),
                    2.8f,
                    2.8f
                )
            ),
            statusBanner = "Selamat pagi! Hari $nextDay (${nextWeather.label})$spouseMsg$festNote"
        )
    }

    private data class RectBounds(val left: Float, val top: Float, val right: Float, val bottom: Float)
}

data class ActionOutcome(
    val state: GameWorldUiState,
    val shouldSave: Boolean = false,
    val shouldSleep: Boolean = false,
    val sfx: FarmSfx? = null
)
