package com.example.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import com.example.model.EffectiveTankStats
import com.example.model.StructureType
import com.example.model.TankArchetype
import com.example.model.TheaterBiome
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Dual-mode OpenGL ES 3.0 PBR-inspired 3D renderer:
 * 1. Real-time Combat Mode (sky dome + sun disc, contact shadows, beveled MBT meshes, destructible world, FLIR thermal).
 * 2. Interactive 3D Hangar Mode (360-degree showcase + live Test Fire recoil & muzzle flash demonstration).
 *
 * Optimized for 60 FPS with VAO-backed meshes, zero per-frame matrix/color allocations,
 * distance culling, and main-thread-dispatched HUD telemetry updates.
 */
class TankGLRenderer(
    private val battleWorld: TankPhysicsWorld? = null,
    private val onHudFrame: ((HudTelemetrySnapshot) -> Unit)? = null
) : GLSurfaceView.Renderer {

    @Volatile var hangarStats: EffectiveTankStats? = null
    @Volatile var hangarOrbitYawDeg: Float = 38f
    @Volatile var hangarOrbitPitchDeg: Float = 18f
    @Volatile var hangarAutoSpin: Boolean = true
    @Volatile var hangarTestFireTrigger: Long = 0L

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastHandledTestFire = 0L
    private var hangarBarrelRecoil = 0f
    private var hangarPitchOffset = 0f
    private var hangarPitchVel = 0f
    private var hangarFlashIntensity = 0f

    private var program = 0
    private var meshes: MeshLibrary? = null

    private var aPosLoc = 0
    private var aNormLoc = 0
    private var aTintLoc = 1

    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uBaseColorLoc = 0
    private var uSecondaryColorLoc = 0
    private var uCamoScaleLoc = 0
    private var uRoughnessLoc = 0
    private var uEmissiveLoc = 0
    private var uAlphaLoc = 0
    private var uThermalModeLoc = 0
    private var uHeatSignatureLoc = 0
    private var uSunDirLoc = 0
    private var uSunColorLoc = 0
    private var uAmbientColorLoc = 0
    private var uFogColorLoc = 0
    private var uFogDensityLoc = 0
    private var uCameraPosLoc = 0
    private var uFlashPosLoc = 0
    private var uFlashIntensityLoc = 0
    private var uTerrainDetailLoc = 0

    // Pre-allocated matrices & scratch buffers (zero GC pressure in onDrawFrame)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)
    private val hullBase = FloatArray(16)
    private val turretBase = FloatArray(16)
    private val gunBase = FloatArray(16)
    private val barrelMat = FloatArray(16)

    private val clipVec = FloatArray(4)
    private val vec4In = floatArrayOf(0f, 0f, 0f, 1f)

    private val cPrimary = FloatArray(3)
    private val cSecondary = FloatArray(3)
    private val cTrack = floatArrayOf(0.11f, 0.115f, 0.12f)
    private val cSteelDark = FloatArray(3)
    private val cEra = FloatArray(3)
    private val cHeadlight = floatArrayOf(1.0f, 0.92f, 0.68f)
    private val cEye = floatArrayOf(0.88f, 0.20f, 0.14f)
    private val cSlat = floatArrayOf(0.32f, 0.34f, 0.37f)
    private val cAps = floatArrayOf(0.24f, 0.27f, 0.31f)
    private val cApsReady = floatArrayOf(0.20f, 0.88f, 0.62f)
    private val cApsCool = floatArrayOf(0.90f, 0.56f, 0.16f)
    private val cShadow = floatArrayOf(0.04f, 0.045f, 0.05f)
    private val cTemp1 = FloatArray(3)
    private val cTemp2 = FloatArray(3)
    private val cWhite = floatArrayOf(1f, 1f, 1f)
    private val cCrater = floatArrayOf(0.14f, 0.12f, 0.10f)
    private val cTracerCoax = floatArrayOf(1.0f, 0.95f, 0.65f)
    private val cTracerPlayer = floatArrayOf(1.0f, 0.85f, 0.32f)
    private val cTracerEnemy = floatArrayOf(1.0f, 0.36f, 0.22f)
    private val cFlashCore = floatArrayOf(1.0f, 0.78f, 0.25f)
    private val cFlashOuter = floatArrayOf(1f, 0.5f, 0.1f)
    private val cTreeTrunk = floatArrayOf(0.30f, 0.22f, 0.15f)
    private val cWindowGlass = floatArrayOf(0.11f, 0.13f, 0.16f)
    private val cBarrierSec = floatArrayOf(0.45f, 0.44f, 0.42f)
    private val cBunkerSec = floatArrayOf(0.34f, 0.35f, 0.33f)

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var lastFrameNanos = 0L
    private var hudPushAccum = 0f

    private var camPosX = 0f
    private var camPosY = 10f
    private var camPosZ = 20f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        program = compileShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosLoc = 0
        aNormLoc = 1
        aTintLoc = 2

        uMvpLoc = GLES30.glGetUniformLocation(program, "uMVP")
        uModelLoc = GLES30.glGetUniformLocation(program, "uModel")
        uBaseColorLoc = GLES30.glGetUniformLocation(program, "uBaseColor")
        uSecondaryColorLoc = GLES30.glGetUniformLocation(program, "uSecondaryColor")
        uCamoScaleLoc = GLES30.glGetUniformLocation(program, "uCamoScale")
        uRoughnessLoc = GLES30.glGetUniformLocation(program, "uRoughness")
        uEmissiveLoc = GLES30.glGetUniformLocation(program, "uEmissive")
        uAlphaLoc = GLES30.glGetUniformLocation(program, "uAlpha")
        uThermalModeLoc = GLES30.glGetUniformLocation(program, "uThermalMode")
        uHeatSignatureLoc = GLES30.glGetUniformLocation(program, "uHeatSignature")
        uSunDirLoc = GLES30.glGetUniformLocation(program, "uSunDir")
        uSunColorLoc = GLES30.glGetUniformLocation(program, "uSunColor")
        uAmbientColorLoc = GLES30.glGetUniformLocation(program, "uAmbientColor")
        uFogColorLoc = GLES30.glGetUniformLocation(program, "uFogColor")
        uFogDensityLoc = GLES30.glGetUniformLocation(program, "uFogDensity")
        uCameraPosLoc = GLES30.glGetUniformLocation(program, "uCameraPos")
        uFlashPosLoc = GLES30.glGetUniformLocation(program, "uFlashPos")
        uFlashIntensityLoc = GLES30.glGetUniformLocation(program, "uFlashIntensity")
        uTerrainDetailLoc = GLES30.glGetUniformLocation(program, "uTerrainDetail")

        meshes?.releaseAll()
        meshes = MeshLibrary().apply {
            battleWorld?.let { rebuildTerrain(it.biome, it.terrainSeed) }
        }
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        val world = battleWorld
        if (world != null) {
            world.step(dt)
            val projectedMarkers = renderBattleScene(world)
            hudPushAccum += dt
            if (hudPushAccum >= 0.055f) {
                hudPushAccum = 0f
                val snapshot = world.exportHudSnapshot(projectedMarkers)
                onHudFrame?.let { cb ->
                    mainHandler.post { cb(snapshot) }
                }
            }
        } else {
            renderHangarScene(dt)
        }
    }

    private fun renderHangarScene(dt: Float) {
        val lib = meshes ?: return
        val stats = hangarStats ?: return

        if (hangarTestFireTrigger != lastHandledTestFire) {
            lastHandledTestFire = hangarTestFireTrigger
            hangarBarrelRecoil = 1.0f
            hangarPitchVel = 19f
            hangarFlashIntensity = 2.4f
        }
        hangarBarrelRecoil = max(0f, hangarBarrelRecoil - dt * 2.5f)
        hangarFlashIntensity = max(0f, hangarFlashIntensity - dt * 6.5f)
        val springAcc = -40f * hangarPitchOffset - 6.8f * hangarPitchVel
        hangarPitchVel += springAcc * dt
        hangarPitchOffset += hangarPitchVel * dt

        if (hangarAutoSpin) {
            hangarOrbitYawDeg = Math3D.normalizeAngleDeg(hangarOrbitYawDeg + dt * 11f)
        }

        GLES30.glClearColor(0.055f, 0.070f, 0.092f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(program)

        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 42f, aspect, 0.4f, 120f)

        val dist = if (aspect > 1.2f) 11.2f else 12.6f
        val yawR = hangarOrbitYawDeg * Math3D.DEG_TO_RAD
        val pitchR = hangarOrbitPitchDeg.coerceIn(7f, 44f) * Math3D.DEG_TO_RAD
        camPosX = sin(yawR) * cos(pitchR) * dist
        camPosY = sin(pitchR) * dist + 1.5f
        camPosZ = cos(yawR) * cos(pitchR) * dist
        Matrix.setLookAtM(viewMatrix, 0, camPosX, camPosY, camPosZ, 0f, 1.45f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUniform3f(uSunDirLoc, 0.45f, 0.82f, 0.35f)
        GLES30.glUniform3f(uSunColorLoc, 1.12f, 1.02f, 0.88f)
        GLES30.glUniform3f(uAmbientColorLoc, 0.28f, 0.33f, 0.40f)
        GLES30.glUniform3f(uFogColorLoc, 0.055f, 0.070f, 0.092f)
        GLES30.glUniform1f(uFogDensityLoc, 0.020f)
        GLES30.glUniform3f(uCameraPosLoc, camPosX, camPosY, camPosZ)
        if (hangarFlashIntensity > 0.05f) {
            GLES30.glUniform3f(uFlashPosLoc, 0.6f, 2.3f, stats.spec.barrelLength + 1.5f)
            GLES30.glUniform1f(uFlashIntensityLoc, hangarFlashIntensity)
        } else {
            GLES30.glUniform3f(uFlashPosLoc, -5f, 6f, 5f)
            GLES30.glUniform1f(uFlashIntensityLoc, 0.62f)
        }
        GLES30.glUniform1i(uThermalModeLoc, 0)
        GLES30.glUniform1f(uTerrainDetailLoc, 0f)

        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(lib.hangarFloor, modelMatrix, cWhite, cWhite, 0f, 0.58f, 0f, 1f, 0f)

        val previewTank = CombatTank(
            id = "hangar_preview",
            callsign = stats.spec.name,
            isPlayer = true,
            archetype = stats.spec.archetype,
            x = 0f, y = 0f, z = 0f,
            hullYawDeg = 18f,
            turretYawDeg = 6f,
            gunPitchDeg = 3.5f,
            recoilPitchOffset = hangarPitchOffset,
            barrelRecoil = hangarBarrelRecoil,
            maxHp = stats.maxHp,
            frontArmorMm = stats.frontArmorMm,
            sideArmorMm = stats.sideArmorMm,
            rearArmorMm = stats.rearArmorMm,
            topSpeedMs = 15f,
            hullTurnDegPerSec = 40f,
            turretTurnDegPerSec = 45f,
            reloadSec = stats.reloadSec,
            penMultiplier = 1f,
            hasEra = stats.armor.hasEraBlocks,
            hasSlatCage = stats.armor.hasSlatCage,
            hasAps = stats.hasAps,
            apsMaxCooldown = 8f,
            stealthFactor = stats.stealthFactor,
            wedgeBonusSlopeDeg = stats.wedgeBonusSlopeDeg,
            primaryRgb = stats.camo.primaryRgb,
            secondaryRgb = stats.camo.secondaryRgb,
            accentRgb = stats.camo.accentRgb,
            hullLength = stats.spec.hullLength,
            hullWidth = stats.spec.hullWidth,
            barrelLength = stats.spec.barrelLength
        )
        drawTank(lib, previewTank, isNight = false)

        if (hangarFlashIntensity > 0.25f) {
            val s = hangarFlashIntensity * 0.95f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0.72f, 2.28f, stats.spec.barrelLength + 1.4f)
            Matrix.scaleM(modelMatrix, 0, s, s, s * 1.4f)
            drawMesh(lib.sphere, modelMatrix, cFlashCore, cFlashOuter, 0f, 0.2f, 1.0f, 0.92f, 1.0f)
        }
    }

    private fun renderBattleScene(world: TankPhysicsWorld): List<ProjectedMarker> {
        val lib = meshes ?: return emptyList()
        val projected = ArrayList<ProjectedMarker>(16)

        synchronized(world.worldLock) {
            val biome = world.biome
            val thermal = world.opticsMode.thermal
            val isNight = biome == TheaterBiome.NIGHT_AIRBASE

            if (thermal) {
                GLES30.glClearColor(0.02f, 0.05f, 0.04f, 1f)
            } else {
                GLES30.glClearColor(biome.skyColor[0], biome.skyColor[1], biome.skyColor[2], 1f)
            }
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUseProgram(program)

            val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
            Matrix.perspectiveM(projMatrix, 0, world.opticsMode.fovDeg, aspect, 0.5f, 380f)

            val p = world.player
            val aimDir = Math3D.forwardFromYawPitch(p.turretYawDeg, p.gunPitchDeg)
            val shakeAmt = world.cameraShake * 0.45f
            val sx = (Random.nextFloat() - 0.5f) * shakeAmt
            val sy = (Random.nextFloat() - 0.5f) * shakeAmt

            if (world.opticsMode == OpticsMode.THIRD_PERSON) {
                val backDist = if (aspect > 1.2f) 12.6f else 14.2f
                val camX = p.x - aimDir.x * backDist + sx
                val camZ = p.z - aimDir.z * backDist
                val groundUnderCam = world.sampleHeight(camX, camZ)
                val camY = (p.y + 5.4f - aimDir.y * 4.5f).coerceAtLeast(groundUnderCam + 2.0f) + sy
                camPosX = camX; camPosY = camY; camPosZ = camZ
                val lookX = p.x + aimDir.x * 42f
                val lookY = p.y + 2.3f + aimDir.y * 42f
                val lookZ = p.z + aimDir.z * 42f
                Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
            } else {
                val camX = p.x + aimDir.x * 2.1f + sx * 0.35f
                val camY = p.y + 2.45f + aimDir.y * 2.1f + sy * 0.35f
                val camZ = p.z + aimDir.z * 2.1f
                camPosX = camX; camPosY = camY; camPosZ = camZ
                Matrix.setLookAtM(
                    viewMatrix, 0,
                    camX, camY, camZ,
                    camX + aimDir.x * 120f, camY + aimDir.y * 120f, camZ + aimDir.z * 120f,
                    0f, 1f, 0f
                )
            }
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

            val sunLen = sqrt(
                biome.sunDir[0] * biome.sunDir[0] +
                    biome.sunDir[1] * biome.sunDir[1] +
                    biome.sunDir[2] * biome.sunDir[2]
            ).coerceAtLeast(0.01f)
            val sdx = biome.sunDir[0] / sunLen
            val sdy = biome.sunDir[1] / sunLen
            val sdz = biome.sunDir[2] / sunLen

            GLES30.glUniform3f(uSunDirLoc, sdx, sdy, sdz)
            GLES30.glUniform3f(uSunColorLoc, biome.sunColor[0], biome.sunColor[1], biome.sunColor[2])
            GLES30.glUniform3f(uAmbientColorLoc, biome.ambientColor[0], biome.ambientColor[1], biome.ambientColor[2])
            GLES30.glUniform3f(uFogColorLoc, biome.fogColor[0], biome.fogColor[1], biome.fogColor[2])
            GLES30.glUniform1f(uFogDensityLoc, if (thermal) biome.fogDensity * 0.45f else biome.fogDensity)
            GLES30.glUniform3f(uCameraPosLoc, camPosX, camPosY, camPosZ)
            GLES30.glUniform3f(uFlashPosLoc, world.flashLightPos.x, world.flashLightPos.y, world.flashLightPos.z)
            GLES30.glUniform1f(uFlashIntensityLoc, world.flashLightIntensity)
            GLES30.glUniform1i(uThermalModeLoc, if (thermal) 1 else 0)

            // 0. Atmospheric Sky Dome & Celestial Sun / Moon Disc
            if (!thermal) {
                GLES30.glDepthMask(false)
                GLES30.glUniform1f(uTerrainDetailLoc, 0f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, camPosX, camPosY - 10f, camPosZ)
                Matrix.scaleM(modelMatrix, 0, 310f, 220f, 310f)
                drawMesh(lib.skyDome, modelMatrix, biome.skyColor, biome.fogColor, 0f, 1.0f, 0.65f, 1f, 0.05f)

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, camPosX + sdx * 255f, camPosY + sdy * 255f, camPosZ + sdz * 255f)
                Matrix.scaleM(modelMatrix, 0, 24f, 24f, 24f)
                drawMesh(lib.sphere, modelMatrix, biome.sunColor, biome.sunColor, 0f, 0.1f, 1.0f, 0.95f, 0.2f)
                GLES30.glDepthMask(true)
            }

            // 1. Terrain Heightfield (with procedural micro-detail)
            lib.terrain?.let { tMesh ->
                GLES30.glUniform1f(uTerrainDetailLoc, 1.0f)
                Matrix.setIdentityM(modelMatrix, 0)
                drawMesh(tMesh, modelMatrix, cWhite, cWhite, 0f, 0.92f, 0f, 1f, 0.08f)
                GLES30.glUniform1f(uTerrainDetailLoc, 0f)
            }

            // 2. Blast Craters (distance culled)
            for (c in world.craters) {
                val dx = c.x - camPosX
                val dz = c.z - camPosZ
                if (dx * dx + dz * dz > 26000f) continue
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, c.x, c.y + 0.08f, c.z)
                Matrix.scaleM(modelMatrix, 0, c.radius * 2f, 1f, c.radius * 2f)
                drawMesh(lib.disc, modelMatrix, cCrater, cCrater, 0f, 0.95f, 0f, 0.82f, 0.42f)
            }

            // 3. Destructible Structures + Project Objective Markers
            for (s in world.structures) {
                if (!s.alive) continue
                drawStructure(lib, s)
                if (s.isObjectiveTarget) {
                    projectWorldPoint(s.x, s.y + s.halfY + 2.2f, s.z)?.let { (nx, ny) ->
                        val dist = sqrt((s.x - p.x) * (s.x - p.x) + (s.z - p.z) * (s.z - p.z)).toInt()
                        val label = if (s.type == StructureType.FUEL_SILO) "FUEL SILO" else "BUNKER OBJ"
                        projected.add(ProjectedMarker(label, nx, ny, dist, s.hp.toFloat() / s.maxHp, isEnemy = false))
                    }
                }
            }

            // 4. Player & Enemy MBTs + Project Hostile Target Brackets
            if (world.opticsMode == OpticsMode.THIRD_PERSON) {
                drawTank(lib, p, isNight)
            }
            for (enemy in world.enemies) {
                drawTank(lib, enemy, isNight)
                if (enemy.alive) {
                    projectWorldPoint(enemy.x, enemy.y + 4.1f, enemy.z)?.let { (nx, ny) ->
                        val dist = sqrt((enemy.x - p.x) * (enemy.x - p.x) + (enemy.z - p.z) * (enemy.z - p.z)).toInt()
                        projected.add(
                            ProjectedMarker(
                                label = enemy.callsign,
                                screenX = nx,
                                screenY = ny,
                                distanceMeters = dist,
                                hpRatio = enemy.hp.toFloat() / enemy.maxHp.coerceAtLeast(1),
                                isEnemy = true,
                                hasApsReady = enemy.hasAps && enemy.apsTimer <= 0f
                            )
                        )
                    }
                }
            }

            // 5. Tumbling Physics Rubble Debris
            for (d in world.debris) {
                val dx = d.x - camPosX
                val dz = d.z - camPosZ
                if (dx * dx + dz * dz > 24000f) continue
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, d.x, d.y, d.z)
                Matrix.rotateM(modelMatrix, 0, d.rotY, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, d.rotX, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, d.scaleX, d.scaleY, d.scaleZ)
                drawMesh(lib.cube, modelMatrix, d.rgb, d.rgb, 0f, 0.85f, 0f, 1f, 0.25f)
            }

            // 6. Ballistic Shell & Coax Tracers
            for (sh in world.shells) {
                val dx = sh.x - sh.prevX
                val dz = sh.z - sh.prevZ
                val yaw = Math3D.yawDegFromDir(dx, dz)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sh.x, sh.y, sh.z)
                Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
                val thick = if (sh.isCoaxRound) 0.12f else 0.28f
                val len = if (sh.isCoaxRound) 2.5f else 4.6f
                Matrix.scaleM(modelMatrix, 0, thick, thick, len)
                val col = if (sh.isCoaxRound) cTracerCoax else if (sh.fromPlayer) cTracerPlayer else cTracerEnemy
                drawMesh(lib.cube, modelMatrix, col, col, 0f, 0.2f, 1.0f, 1f, 1.0f)
            }

            // 7. Volumetric Smoke, Explosions, Sparks
            GLES30.glDepthMask(false)
            for (pt in world.particles) {
                val dx = pt.x - camPosX
                val dz = pt.z - camPosZ
                if (dx * dx + dz * dz > 25000f) continue
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, pt.x, pt.y, pt.z)
                Matrix.scaleM(modelMatrix, 0, pt.size, pt.size, pt.size)
                cTemp1[0] = pt.r; cTemp1[1] = pt.g; cTemp1[2] = pt.b
                drawMesh(
                    lib.sphere,
                    modelMatrix,
                    cTemp1,
                    cTemp1,
                    0f,
                    0.95f,
                    if (pt.isHot) 0.92f else 0.05f,
                    pt.alpha,
                    if (pt.isHot) 1.0f else 0.15f
                )
            }
            GLES30.glDepthMask(true)
        }
        return projected
    }

    private fun projectWorldPoint(wx: Float, wy: Float, wz: Float): Pair<Float, Float>? {
        vec4In[0] = wx; vec4In[1] = wy; vec4In[2] = wz; vec4In[3] = 1f
        Matrix.multiplyMV(clipVec, 0, vpMatrix, 0, vec4In, 0)
        if (clipVec[3] <= 0.1f) return null
        val ndcX = clipVec[0] / clipVec[3]
        val ndcY = clipVec[1] / clipVec[3]
        if (ndcX < -1.05f || ndcX > 1.05f || ndcY < -1.05f || ndcY > 1.05f) return null
        return Pair((ndcX + 1f) * 0.5f, (1f - ndcY) * 0.5f)
    }

    private fun drawStructure(lib: MeshLibrary, s: DestructibleStructure) {
        val darken = 1f - s.damageTint * 0.42f
        val objGlow = if (s.isObjectiveTarget) 0.22f else 0f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, s.x, s.y, s.z)
        Matrix.rotateM(modelMatrix, 0, s.yawDeg, 0f, 1f, 0f)

        when (s.type) {
            StructureType.BUILDING_BLOCK -> {
                cTemp1[0] = 0.54f * darken; cTemp1[1] = 0.52f * darken; cTemp1[2] = 0.49f * darken
                cTemp2[0] = 0.32f * darken; cTemp2[1] = 0.33f * darken; cTemp2[2] = 0.35f * darken
                Matrix.scaleM(modelMatrix, 0, s.halfX * 2f, s.halfY * 2f, s.halfZ * 2f)
                drawMesh(lib.cube, modelMatrix, cTemp1, cTemp2, 0.8f, 0.88f, objGlow, 1f, 0.16f)

                Matrix.setIdentityM(tempMatrix, 0)
                Matrix.translateM(tempMatrix, 0, s.x, s.y + s.halfY * 0.15f, s.z)
                Matrix.rotateM(tempMatrix, 0, s.yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(tempMatrix, 0, s.halfX * 2.02f, s.halfY * 0.42f, s.halfZ * 1.4f)
                drawMesh(lib.cube, tempMatrix, cWindowGlass, cWindowGlass, 0f, 0.25f, 0f, 1f, 0.12f)
            }
            StructureType.CONCRETE_BUNKER -> {
                cTemp1[0] = 0.46f * darken; cTemp1[1] = 0.47f * darken; cTemp1[2] = 0.45f * darken
                Matrix.scaleM(modelMatrix, 0, s.halfX * 2f, s.halfY * 2f, s.halfZ * 2f)
                drawMesh(lib.bevelCube, modelMatrix, cTemp1, cBunkerSec, 0.5f, 0.9f, objGlow, 1f, 0.22f)
                Matrix.setIdentityM(tempMatrix, 0)
                Matrix.translateM(tempMatrix, 0, s.x, s.y + s.halfY * 1.15f, s.z)
                Matrix.rotateM(tempMatrix, 0, s.yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(tempMatrix, 0, s.halfX * 2.15f, s.halfY * 0.35f, s.halfZ * 2.15f)
                cTemp2[0] = 0.35f * darken; cTemp2[1] = 0.36f * darken; cTemp2[2] = 0.34f * darken
                drawMesh(lib.cube, tempMatrix, cTemp2, cTemp1, 0f, 0.85f, objGlow, 1f, 0.2f)
            }
            StructureType.FUEL_SILO -> {
                cTemp1[0] = 0.76f * darken; cTemp1[1] = 0.30f * darken; cTemp1[2] = 0.20f * darken
                cTemp2[0] = 0.55f * darken; cTemp2[1] = 0.56f * darken; cTemp2[2] = 0.58f * darken
                Matrix.scaleM(modelMatrix, 0, s.halfX * 2f, s.halfY * 2f, s.halfZ * 2f)
                drawMesh(lib.cylinder, modelMatrix, cTemp2, cTemp1, 0f, 0.42f, objGlow * 1.2f, 1f, 0.55f)
                Matrix.setIdentityM(tempMatrix, 0)
                Matrix.translateM(tempMatrix, 0, s.x, s.y + s.halfY * 0.1f, s.z)
                Matrix.scaleM(tempMatrix, 0, s.halfX * 2.05f, s.halfY * 0.55f, s.halfZ * 2.05f)
                drawMesh(lib.cylinder, tempMatrix, cTemp1, cTemp1, 0f, 0.45f, 0.25f, 1f, 0.65f)
            }
            StructureType.JERSEY_BARRIER -> {
                cTemp1[0] = 0.62f * darken; cTemp1[1] = 0.61f * darken; cTemp1[2] = 0.58f * darken
                Matrix.scaleM(modelMatrix, 0, s.halfX * 2f, s.halfY * 2f, s.halfZ * 2f)
                drawMesh(lib.bevelCube, modelMatrix, cTemp1, cBarrierSec, 0f, 0.92f, 0f, 1f, 0.12f)
            }
            StructureType.WATCHTOWER -> {
                cTemp1[0] = 0.36f * darken; cTemp1[1] = 0.35f * darken; cTemp1[2] = 0.33f * darken
                Matrix.scaleM(modelMatrix, 0, s.halfX * 1.1f, s.halfY * 1.7f, s.halfZ * 1.1f)
                drawMesh(lib.cube, modelMatrix, cTemp1, cTemp1, 0f, 0.78f, 0f, 1f, 0.18f)
                Matrix.setIdentityM(tempMatrix, 0)
                Matrix.translateM(tempMatrix, 0, s.x, s.y + s.halfY * 0.72f, s.z)
                Matrix.scaleM(tempMatrix, 0, s.halfX * 2.2f, s.halfY * 0.45f, s.halfZ * 2.2f)
                cTemp2[0] = 0.48f * darken; cTemp2[1] = 0.45f * darken; cTemp2[2] = 0.40f * darken
                drawMesh(lib.bevelCube, tempMatrix, cTemp2, cTemp1, 0f, 0.8f, 0f, 1f, 0.22f)
            }
            StructureType.PINE_TREE -> {
                Matrix.setIdentityM(tempMatrix, 0)
                Matrix.translateM(tempMatrix, 0, s.x, s.y - s.halfY * 0.65f, s.z)
                Matrix.scaleM(tempMatrix, 0, 0.7f, s.halfY * 0.8f, 0.7f)
                drawMesh(lib.cylinder, tempMatrix, cTreeTrunk, cTreeTrunk, 0f, 0.9f, 0f, 1f, 0.12f)
                cTemp1[0] = 0.16f * darken; cTemp1[1] = 0.32f * darken; cTemp1[2] = 0.20f * darken
                Matrix.setIdentityM(tempMatrix, 0)
                Matrix.translateM(tempMatrix, 0, s.x, s.y + s.halfY * 0.05f, s.z)
                Matrix.scaleM(tempMatrix, 0, s.halfX * 3.1f, s.halfY * 1.5f, s.halfZ * 3.1f)
                drawMesh(lib.cone, tempMatrix, cTemp1, cTemp1, 0f, 0.92f, 0f, 1f, 0.14f)
            }
            StructureType.CAMO_NET_HIDEOUT -> {
                // Overhead camo netting canopy + 4 corner posts (drive-through tank shelter)
                cTemp1[0] = 0.20f; cTemp1[1] = 0.34f; cTemp1[2] = 0.19f
                cTemp2[0] = 0.34f; cTemp2[1] = 0.32f; cTemp2[2] = 0.22f
                Matrix.setIdentityM(hullBase, 0)
                Matrix.translateM(hullBase, 0, s.x, s.y - s.halfY * 0.56f, s.z)
                Matrix.rotateM(hullBase, 0, s.yawDeg, 0f, 1f, 0f)

                // Elevated camo canopy roof
                drawPart(hullBase, lib.bevelCube, 0f, 4.1f, 0f, s.halfX * 2.0f, 0.35f, s.halfZ * 2.0f, cTemp1, cTemp2, 1.8f, 0.92f, 0.1f, alpha = 0.86f)
                // 4 corner posts
                val px = s.halfX * 0.88f
                val pz = s.halfZ * 0.88f
                drawPart(hullBase, lib.cylinder, -px, 2.0f, -pz, 0.25f, 4.1f, 0.25f, cTreeTrunk, cTreeTrunk, 0f, 0.85f, 0.1f)
                drawPart(hullBase, lib.cylinder, px, 2.0f, -pz, 0.25f, 4.1f, 0.25f, cTreeTrunk, cTreeTrunk, 0f, 0.85f, 0.1f)
                drawPart(hullBase, lib.cylinder, -px, 2.0f, pz, 0.25f, 4.1f, 0.25f, cTreeTrunk, cTreeTrunk, 0f, 0.85f, 0.1f)
                drawPart(hullBase, lib.cylinder, px, 2.0f, pz, 0.25f, 4.1f, 0.25f, cTreeTrunk, cTreeTrunk, 0f, 0.85f, 0.1f)
            }
        }
    }

    private fun drawTank(lib: MeshLibrary, t: CombatTank, isNight: Boolean) {
        val deadMult = if (t.alive) 1f else 0.26f
        val flash = t.hitFlash * 0.55f
        cPrimary[0] = (t.primaryRgb[0] * deadMult + flash).coerceIn(0f, 1f)
        cPrimary[1] = (t.primaryRgb[1] * deadMult + flash * 0.5f).coerceIn(0f, 1f)
        cPrimary[2] = (t.primaryRgb[2] * deadMult + flash * 0.2f).coerceIn(0f, 1f)

        cSecondary[0] = t.secondaryRgb[0] * deadMult
        cSecondary[1] = t.secondaryRgb[1] * deadMult
        cSecondary[2] = t.secondaryRgb[2] * deadMult

        cSteelDark[0] = 0.18f * deadMult
        cSteelDark[1] = 0.19f * deadMult
        cSteelDark[2] = 0.21f * deadMult

        val heatHull = if (t.alive) 0.78f else 0.45f
        val heatEngine = if (t.alive) 1.0f else 0.72f

        Matrix.setIdentityM(hullBase, 0)
        Matrix.translateM(hullBase, 0, t.x, t.y, t.z)
        Matrix.rotateM(hullBase, 0, t.hullYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(hullBase, 0, t.hullPitchDeg + t.recoilPitchOffset, 1f, 0f, 0f)
        Matrix.rotateM(hullBase, 0, t.hullRollDeg, 0f, 0f, 1f)

        val hl = t.hullLength
        val hw = t.hullWidth

        // Ground contact shadow disc
        drawPart(hullBase, lib.disc, 0f, 0.06f, 0f, hw * 1.48f, 1f, hl * 1.24f, cShadow, cShadow, 0f, 1f, 0f, alpha = 0.55f)

        // Beveled upper hull + sloped glacis wedge + rear engine louver deck
        drawPart(hullBase, lib.bevelCube, 0f, 0.96f, -0.25f, hw * 0.76f, 0.92f, hl * 0.76f, cPrimary, cSecondary, 1.3f, 0.46f, heatHull)
        drawPart(hullBase, lib.wedge, 0f, 0.94f, hl * 0.36f, hw * 0.74f, 0.90f, hl * 0.24f, cPrimary, cSecondary, 1.3f, 0.42f, heatHull)
        drawPart(hullBase, lib.cube, 0f, 1.44f, -hl * 0.26f, hw * 0.56f, 0.14f, hl * 0.28f, cSteelDark, cSteelDark, 0f, 0.55f, heatEngine)

        if (t.alive) {
            val hlGlow = if (isNight) 0.95f else 0.18f
            drawPart(hullBase, lib.cube, -hw * 0.36f, 1.24f, hl * 0.42f, 0.22f, 0.14f, 0.16f, cHeadlight, cHeadlight, 0f, 0.2f, 0.7f, emissive = hlGlow)
            drawPart(hullBase, lib.cube, hw * 0.36f, 1.24f, hl * 0.42f, 0.22f, 0.14f, 0.16f, cHeadlight, cHeadlight, 0f, 0.2f, 0.7f, emissive = hlGlow)
        }

        // Left & right tracks, armored side skirts, and 5 road wheels per side
        for (i in 0..1) {
            val side = if (i == 0) -1f else 1f
            val sx = side * (hw * 0.44f)
            drawPart(hullBase, lib.cube, sx, 0.52f, 0f, 0.68f, 0.88f, hl * 0.88f, cTrack, cTrack, 0f, 0.85f, 0.55f)
            drawPart(hullBase, lib.bevelCube, side * (hw * 0.50f), 0.92f, 0.05f, 0.16f, 0.64f, hl * 0.84f, cPrimary, cSecondary, 1.4f, 0.46f, heatHull)
            for (wIdx in -2..2) {
                Matrix.setIdentityM(tempMatrix, 0)
                Matrix.translateM(tempMatrix, 0, side * (hw * 0.46f), 0.38f, wIdx * (hl * 0.165f))
                Matrix.rotateM(tempMatrix, 0, 90f, 0f, 0f, 1f)
                Matrix.scaleM(tempMatrix, 0, 0.62f, 0.38f, 0.62f)
                Matrix.multiplyMM(modelMatrix, 0, hullBase, 0, tempMatrix, 0)
                drawMesh(lib.cylinder, modelMatrix, cSteelDark, cSteelDark, 0f, 0.6f, 0f, 1f, 0.48f)
            }
        }

        if (t.hasEra) {
            cEra[0] = (cPrimary[0] * 0.84f + 0.06f).coerceIn(0f, 1f)
            cEra[1] = (cPrimary[1] * 0.86f + 0.05f).coerceIn(0f, 1f)
            cEra[2] = (cPrimary[2] * 0.82f).coerceIn(0f, 1f)
            for (sideIdx in 0..1) {
                val side = if (sideIdx == 0) -1f else 1f
                for (i in 0 until 5) {
                    val bz = -hl * 0.26f + i * (hl * 0.145f)
                    drawPart(hullBase, lib.cube, side * (hw * 0.54f), 0.98f, bz, 0.18f, 0.52f, 0.82f, cEra, cSecondary, 0f, 0.52f, heatHull * 0.8f)
                }
            }
            for (gxIdx in -1..1) {
                drawPart(hullBase, lib.cube, gxIdx * 0.8f, 1.10f, hl * 0.34f, 0.68f, 0.22f, 0.52f, cEra, cSecondary, 0f, 0.52f, heatHull * 0.85f)
            }
        }

        if (t.hasSlatCage) {
            drawPart(hullBase, lib.cube, 0f, 0.75f, -hl * 0.50f, hw * 0.92f, 0.07f, 0.10f, cSlat, cSlat, 0f, 0.35f, 0.5f)
            drawPart(hullBase, lib.cube, 0f, 1.02f, -hl * 0.50f, hw * 0.92f, 0.07f, 0.10f, cSlat, cSlat, 0f, 0.35f, 0.5f)
            drawPart(hullBase, lib.cube, 0f, 1.28f, -hl * 0.50f, hw * 0.92f, 0.07f, 0.10f, cSlat, cSlat, 0f, 0.35f, 0.5f)
        }

        Matrix.setIdentityM(turretBase, 0)
        Matrix.translateM(turretBase, 0, t.x, t.y + 1.68f, t.z)
        Matrix.rotateM(turretBase, 0, t.turretYawDeg, 0f, 1f, 0f)
        val relPitch = t.hullPitchDeg * cos((t.turretYawDeg - t.hullYawDeg) * Math3D.DEG_TO_RAD)
        Matrix.rotateM(turretBase, 0, relPitch * 0.55f + t.recoilPitchOffset * 0.7f + t.turretBlownTilt * 0.6f, 1f, 0f, 0f)
        if (t.turretBlownTilt > 0.1f) {
            Matrix.rotateM(turretBase, 0, t.turretBlownTilt, 0f, 0f, 1f)
        }

        when (t.archetype) {
            TankArchetype.ABRAMS -> {
                drawPart(turretBase, lib.bevelCube, 0f, 0.25f, -0.35f, 2.85f, 0.88f, 3.1f, cPrimary, cSecondary, 1.3f, 0.44f, heatHull)
                drawPart(turretBase, lib.wedge, 0f, 0.24f, 1.55f, 2.55f, 0.85f, 1.15f, cPrimary, cSecondary, 1.3f, 0.42f, heatHull)
                drawPart(turretBase, lib.cube, 0f, 0.35f, -2.18f, 2.35f, 0.62f, 0.72f, cSteelDark, cSteelDark, 0f, 0.65f, 0.5f)
            }
            TankArchetype.LEOPARD2 -> {
                drawPart(turretBase, lib.bevelCube, 0f, 0.26f, -0.45f, 2.75f, 0.86f, 3.05f, cPrimary, cSecondary, 1.4f, 0.44f, heatHull)
                drawPart(turretBase, lib.wedge, -0.78f, 0.24f, 1.62f, 1.18f, 0.86f, 1.55f, cPrimary, cSecondary, 1.4f, 0.40f, heatHull)
                drawPart(turretBase, lib.wedge, 0.78f, 0.24f, 1.62f, 1.18f, 0.86f, 1.55f, cPrimary, cSecondary, 1.4f, 0.40f, heatHull)
            }
            TankArchetype.T90M -> {
                drawPart(turretBase, lib.bevelCube, 0f, 0.16f, -0.15f, 2.58f, 0.72f, 2.35f, cPrimary, cSecondary, 1.5f, 0.46f, heatHull)
                drawPart(turretBase, lib.wedge, -0.68f, 0.15f, 1.32f, 1.05f, 0.68f, 0.95f, cPrimary, cSecondary, 1.5f, 0.44f, heatHull)
                drawPart(turretBase, lib.wedge, 0.68f, 0.15f, 1.32f, 1.05f, 0.68f, 0.95f, cPrimary, cSecondary, 1.5f, 0.44f, heatHull)
                drawPart(turretBase, lib.cube, 0f, 0.22f, -1.65f, 1.75f, 0.56f, 0.85f, cSecondary, cPrimary, 0f, 0.55f, 0.55f)
                drawPart(turretBase, lib.cube, -0.72f, 0.25f, 1.55f, 0.26f, 0.22f, 0.22f, cEye, cEye, 0f, 0.25f, 0.95f, emissive = 0.65f)
                drawPart(turretBase, lib.cube, 0.72f, 0.25f, 1.55f, 0.26f, 0.22f, 0.22f, cEye, cEye, 0f, 0.25f, 0.95f, emissive = 0.65f)
            }
            TankArchetype.CHALLENGER3 -> {
                drawPart(turretBase, lib.bevelCube, 0f, 0.30f, -0.25f, 2.95f, 0.98f, 3.25f, cPrimary, cSecondary, 1.3f, 0.46f, heatHull)
                drawPart(turretBase, lib.wedge, 0f, 0.28f, 1.65f, 2.70f, 0.94f, 1.1f, cPrimary, cSecondary, 1.3f, 0.44f, heatHull)
            }
            TankArchetype.K2_PANTHER, TankArchetype.TYPE10 -> {
                drawPart(turretBase, lib.bevelCube, 0f, 0.22f, -0.35f, 2.62f, 0.78f, 2.95f, cPrimary, cSecondary, 1.4f, 0.42f, heatHull)
                drawPart(turretBase, lib.wedge, 0f, 0.21f, 1.48f, 2.38f, 0.76f, 1.25f, cPrimary, cSecondary, 1.4f, 0.40f, heatHull)
            }
        }

        // Commander CITV Optics, Cupola, Roof .50 Cal MG & Twin Radio Whip Antennas
        drawPart(turretBase, lib.cylinder, -0.68f, 0.85f, -0.35f, 0.44f, 0.42f, 0.44f, cSteelDark, cSteelDark, 0f, 0.35f, 0.75f)
        drawPart(turretBase, lib.cylinder, 0.58f, 0.80f, -0.55f, 0.66f, 0.22f, 0.66f, cPrimary, cSecondary, 0f, 0.5f, heatHull)
        drawPart(turretBase, lib.cube, 0.58f, 1.05f, -0.10f, 0.16f, 0.18f, 1.25f, cSteelDark, cSteelDark, 0f, 0.35f, 0.6f)
        drawPart(turretBase, lib.cylinder, -1.05f, 1.65f, -1.55f, 0.04f, 2.1f, 0.04f, cSteelDark, cSteelDark, 0f, 0.4f, 0.3f)
        drawPart(turretBase, lib.cylinder, 1.05f, 1.55f, -1.55f, 0.04f, 1.9f, 0.04f, cSteelDark, cSteelDark, 0f, 0.4f, 0.3f)

        if (t.hasEra) {
            drawPart(turretBase, lib.cube, -1.46f, 0.24f, 0.1f, 0.24f, 0.62f, 2.0f, cEra, cSecondary, 0f, 0.50f, heatHull)
            drawPart(turretBase, lib.cube, 1.46f, 0.24f, 0.1f, 0.24f, 0.62f, 2.0f, cEra, cSecondary, 0f, 0.50f, heatHull)
        }

        if (t.hasAps) {
            val ledCol = if (t.apsTimer <= 0f) cApsReady else cApsCool
            drawPart(turretBase, lib.cube, -1.56f, 0.48f, -0.55f, 0.34f, 0.44f, 0.68f, cAps, cAps, 0f, 0.32f, 0.85f)
            drawPart(turretBase, lib.cube, -1.72f, 0.52f, -0.55f, 0.08f, 0.18f, 0.32f, ledCol, ledCol, 0f, 0.2f, 1.0f, emissive = 0.85f)
            drawPart(turretBase, lib.cube, 1.56f, 0.48f, -0.55f, 0.34f, 0.44f, 0.68f, cAps, cAps, 0f, 0.32f, 0.85f)
            drawPart(turretBase, lib.cube, 1.72f, 0.52f, -0.55f, 0.08f, 0.18f, 0.32f, ledCol, ledCol, 0f, 0.2f, 1.0f, emissive = 0.85f)
        }

        Matrix.setIdentityM(tempMatrix, 0)
        Matrix.translateM(tempMatrix, 0, 0f, 0.26f, 1.25f - t.barrelRecoil * 0.65f)
        Matrix.rotateM(tempMatrix, 0, -t.gunPitchDeg, 1f, 0f, 0f)
        Matrix.multiplyMM(gunBase, 0, turretBase, 0, tempMatrix, 0)

        drawPart(gunBase, lib.bevelCube, 0f, 0f, 0.15f, 0.78f, 0.56f, 0.68f, cSteelDark, cSteelDark, 0f, 0.45f, 0.85f)

        // Main 120mm/125mm barrel + bore evacuator + muzzle brake
        Matrix.setIdentityM(barrelMat, 0)
        Matrix.translateM(barrelMat, 0, 0f, 0f, t.barrelLength * 0.5f)
        Matrix.rotateM(barrelMat, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(barrelMat, 0, 0.26f, t.barrelLength, 0.26f)
        Matrix.multiplyMM(modelMatrix, 0, gunBase, 0, barrelMat, 0)
        drawMesh(lib.cylinder, modelMatrix, cPrimary, cSteelDark, 0f, 0.34f, 0f, 1f, 0.94f)

        Matrix.setIdentityM(barrelMat, 0)
        Matrix.translateM(barrelMat, 0, 0f, 0f, t.barrelLength * 0.46f)
        Matrix.rotateM(barrelMat, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(barrelMat, 0, 0.42f, 0.95f, 0.42f)
        Matrix.multiplyMM(modelMatrix, 0, gunBase, 0, barrelMat, 0)
        drawMesh(lib.cylinder, modelMatrix, cSecondary, cSteelDark, 0f, 0.38f, 0f, 1f, 0.95f)

        Matrix.setIdentityM(barrelMat, 0)
        Matrix.translateM(barrelMat, 0, 0f, 0f, t.barrelLength * 0.97f)
        Matrix.rotateM(barrelMat, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(barrelMat, 0, 0.36f, 0.42f, 0.36f)
        Matrix.multiplyMM(modelMatrix, 0, gunBase, 0, barrelMat, 0)
        drawMesh(lib.cylinder, modelMatrix, cSteelDark, cSteelDark, 0f, 0.30f, 0f, 1f, 0.96f)
    }

    private fun drawPart(
        parent: FloatArray,
        mesh: GpuMesh,
        tx: Float, ty: Float, tz: Float,
        sx: Float, sy: Float, sz: Float,
        baseRgb: FloatArray,
        secRgb: FloatArray,
        camoScale: Float,
        roughness: Float,
        heat: Float,
        emissive: Float = 0f,
        alpha: Float = 1f
    ) {
        Matrix.setIdentityM(tempMatrix, 0)
        Matrix.translateM(tempMatrix, 0, tx, ty, tz)
        Matrix.scaleM(tempMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(modelMatrix, 0, parent, 0, tempMatrix, 0)
        drawMesh(mesh, modelMatrix, baseRgb, secRgb, camoScale, roughness, emissive, alpha, heat)
    }

    private fun drawMesh(
        mesh: GpuMesh,
        model: FloatArray,
        baseRgb: FloatArray,
        secRgb: FloatArray,
        camoScale: Float,
        roughness: Float,
        emissive: Float,
        alpha: Float,
        heat: Float
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, model, 0)
        GLES30.glUniform3f(uBaseColorLoc, baseRgb[0], baseRgb[1], baseRgb[2])
        GLES30.glUniform3f(uSecondaryColorLoc, secRgb[0], secRgb[1], secRgb[2])
        GLES30.glUniform1f(uCamoScaleLoc, camoScale)
        GLES30.glUniform1f(uRoughnessLoc, roughness)
        GLES30.glUniform1f(uEmissiveLoc, emissive)
        GLES30.glUniform1f(uAlphaLoc, alpha)
        GLES30.glUniform1f(uHeatSignatureLoc, heat)
        mesh.bindAndDraw(aPosLoc, aNormLoc, aTintLoc)
    }

    private fun compileShaderProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            precision highp float;
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNorm;
            layout(location = 2) in vec3 aTint;

            uniform mat4 uMVP;
            uniform mat4 uModel;

            out vec3 vWorldPos;
            out vec3 vWorldNorm;
            out vec3 vLocalPos;
            out vec3 vTint;

            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNorm = normalize(mat3(uModel) * aNorm);
                vLocalPos = aPos;
                vTint = aTint;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision highp float;

            in vec3 vWorldPos;
            in vec3 vWorldNorm;
            in vec3 vLocalPos;
            in vec3 vTint;

            uniform vec3 uBaseColor;
            uniform vec3 uSecondaryColor;
            uniform float uCamoScale;
            uniform float uRoughness;
            uniform float uEmissive;
            uniform float uAlpha;
            uniform int uThermalMode;
            uniform float uHeatSignature;
            uniform float uTerrainDetail;

            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform vec3 uFlashPos;
            uniform float uFlashIntensity;

            out vec4 fragColor;

            void main() {
                vec3 N = normalize(vWorldNorm);
                vec3 V = normalize(uCameraPos - vWorldPos);
                float dist = length(uCameraPos - vWorldPos);

                vec3 albedo = uBaseColor;
                if (uCamoScale > 0.01) {
                    float pattern = sin(vLocalPos.x * 5.2 * uCamoScale + vLocalPos.z * 3.7 * uCamoScale)
                                  * cos(vLocalPos.y * 4.5 * uCamoScale - vLocalPos.z * 4.1 * uCamoScale);
                    float mask = smoothstep(0.05, 0.28, pattern);
                    albedo = mix(uBaseColor, uSecondaryColor, mask);
                }
                albedo *= vTint;

                if (uTerrainDetail > 0.5) {
                    float micro = sin(vWorldPos.x * 1.9) * cos(vWorldPos.z * 1.9) * 0.055
                                + sin(vWorldPos.x * 5.3 + vWorldPos.z * 4.7) * 0.025;
                    albedo *= (1.0 + micro);
                }

                if (uThermalMode == 1) {
                    float ndl = max(dot(N, uSunDir), 0.0) * 0.25 + 0.15;
                    float heat = clamp(uHeatSignature + uEmissive * 0.6, 0.0, 1.0);
                    float rim = pow(1.0 - max(dot(N, V), 0.0), 2.5) * 0.25;
                    float lum = clamp(heat * 0.85 + ndl * 0.28 + rim * heat, 0.04, 1.0);
                    vec3 cold = vec3(0.03, 0.11, 0.08);
                    vec3 warm = vec3(0.18, 0.76, 0.50);
                    vec3 hot = vec3(0.95, 1.0, 0.90);
                    vec3 flir = lum < 0.55
                        ? mix(cold, warm, lum / 0.55)
                        : mix(warm, hot, (lum - 0.55) / 0.45);
                    float fogF = clamp(exp(-dist * uFogDensity), 0.15, 1.0);
                    fragColor = vec4(mix(vec3(0.02, 0.06, 0.05), flir, fogF), uAlpha);
                    return;
                }

                vec3 L = normalize(uSunDir);
                float NdotL = max(dot(N, L), 0.0);
                vec3 H = normalize(L + V);
                float shininess = mix(96.0, 8.0, clamp(uRoughness, 0.05, 1.0));
                float spec = pow(max(dot(N, H), 0.0), shininess) * mix(0.68, 0.06, uRoughness);
                float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.2) * (1.0 - uRoughness * 0.7) * 0.30;

                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = mix(uAmbientColor * 0.55, uAmbientColor * 1.15, hemi);

                vec3 toFlash = uFlashPos - vWorldPos;
                float flashDist = length(toFlash);
                float flashAtten = uFlashIntensity / (1.0 + flashDist * flashDist * 0.025);
                float flashDiff = max(dot(N, normalize(toFlash)), 0.0) * flashAtten;
                vec3 flashLight = vec3(1.0, 0.64, 0.24) * flashDiff;

                vec3 lit = albedo * (ambient + uSunColor * NdotL * 1.12)
                         + uSunColor * (spec + fresnel)
                         + flashLight
                         + albedo * uEmissive * 1.35;

                lit = (lit * (2.51 * lit + 0.03)) / (lit * (2.43 * lit + 0.59) + 0.14);

                float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.45)), 0.0, 1.0);
                vec3 finalRgb = mix(uFogColor, lit, fogFactor);
                fragColor = vec4(finalRgb, uAlpha);
            }
        """
    }
}
