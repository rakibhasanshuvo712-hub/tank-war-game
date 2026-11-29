package com.example.engine

import com.example.model.CampaignMission
import com.example.model.DifficultyMode
import com.example.model.EffectiveTankStats
import com.example.model.GameMode
import com.example.model.ShellType
import com.example.model.StructureType
import com.example.model.TankArchetype
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class OpticsMode(val label: String, val fovDeg: Float, val thermal: Boolean) {
    THIRD_PERSON("1X EXT", 56f, false),
    GUNNER_ZOOM("4X OPT", 22f, false),
    FLIR_THERMAL("6X FLIR", 16f, true)
}

enum class PenVerdict { NONE, PENETRATE, MARGINAL, RICOCHET }

data class CombatFeedEntry(
    val id: Long,
    val message: String,
    val isCritical: Boolean = false,
    val isPositive: Boolean = true
)

data class MinimapContact(
    val relX: Float,
    val relZ: Float,
    val isAlive: Boolean,
    val isObjective: Boolean
)

data class ProjectedMarker(
    val label: String,
    val screenX: Float, // 0..1 normalized viewport X
    val screenY: Float, // 0..1 normalized viewport Y
    val distanceMeters: Int,
    val hpRatio: Float,
    val isEnemy: Boolean,
    val hasApsReady: Boolean = false
)

data class CompassPip(
    val bearingDeg: Float,
    val isEnemy: Boolean
)

data class HudTelemetrySnapshot(
    val hp: Int,
    val maxHp: Int,
    val speedKph: Int,
    val hullYawDeg: Float,
    val turretYawDeg: Float,
    val gunPitchDeg: Float,
    val reloadProgress: Float,
    val reloadRemainingSec: Float,
    val selectedShell: ShellType,
    val apfsdsAmmo: Int,
    val heatAmmo: Int,
    val heAmmo: Int,
    val opticsMode: OpticsMode,
    val hasAps: Boolean,
    val apsReady: Boolean,
    val apsCooldownSec: Float,
    val smokeReady: Boolean,
    val smokeCooldownSec: Float,
    val repairCharges: Int,
    val repairActiveProgress: Float,
    val rangeMeters: Int,
    val penVerdict: PenVerdict,
    val aimTargetName: String?,
    val aimTargetHpRatio: Float,
    val frontArmorIntegrity: Float,
    val leftArmorIntegrity: Float,
    val rightArmorIntegrity: Float,
    val rearArmorIntegrity: Float,
    val enemiesRemaining: Int,
    val totalEnemies: Int,
    val objectiveStructuresRemaining: Int,
    val totalObjectiveStructures: Int,
    val structuresDestroyed: Int,
    val ricochetsDeflected: Int,
    val shotsFired: Int,
    val shotsHit: Int,
    val incomingWarning: Boolean,
    val lastHitRelAngleDeg: Float,
    val lastHitIndicatorAlpha: Float,
    val missionElapsedSec: Int,
    val isVictory: Boolean,
    val isDefeat: Boolean,
    val damageFlashAlpha: Float,
    val feedEntries: List<CombatFeedEntry>,
    val minimapEnemies: List<MinimapContact>,
    val minimapStructures: List<MinimapContact>,
    val compassPips: List<CompassPip>,
    val screenMarkers: List<ProjectedMarker> = emptyList(),
    val waveNumber: Int = 1,
    val totalKills: Int = 0,
    val artilleryReady: Boolean = true,
    val artilleryCooldownSec: Float = 0f,
    val gameMode: GameMode = GameMode.CAMPAIGN,
    val difficulty: DifficultyMode = DifficultyMode.VETERAN,
    val isPlayerInCover: Boolean = false,
    val isPlayerHidden: Boolean = false,
    val minimapHideouts: List<MinimapContact> = emptyList()
)

class CombatTank(
    val id: String,
    val callsign: String,
    val isPlayer: Boolean,
    val archetype: TankArchetype,
    var x: Float,
    var y: Float,
    var z: Float,
    var hullYawDeg: Float,
    var turretYawDeg: Float,
    var gunPitchDeg: Float = 0f,
    var hullPitchDeg: Float = 0f,
    var hullRollDeg: Float = 0f,
    var recoilPitchVel: Float = 0f,
    var recoilPitchOffset: Float = 0f,
    var barrelRecoil: Float = 0f,
    var speedMs: Float = 0f,
    val maxHp: Int,
    var hp: Int = maxHp,
    val frontArmorMm: Int,
    val sideArmorMm: Int,
    val rearArmorMm: Int,
    val topSpeedMs: Float,
    val hullTurnDegPerSec: Float,
    val turretTurnDegPerSec: Float,
    val reloadSec: Float,
    val penMultiplier: Float,
    val hasEra: Boolean,
    val hasSlatCage: Boolean,
    val hasAps: Boolean,
    val apsMaxCooldown: Float,
    val stealthFactor: Float,
    val wedgeBonusSlopeDeg: Float,
    val primaryRgb: FloatArray,
    val secondaryRgb: FloatArray,
    val accentRgb: FloatArray,
    val hullLength: Float = 7.4f,
    val hullWidth: Float = 3.5f,
    val barrelLength: Float = 5.6f
) {
    var reloadTimer: Float = 0f
    var mgCooldownTimer: Float = 0f
    var apsTimer: Float = 0f
    var smokeTimer: Float = 0f
    var smokeActiveSec: Float = 0f
    var alive: Boolean = true
    var hitFlash: Float = 0f
    var trackOffset: Float = 0f
    var turretBlownTilt: Float = 0f
    var frontIntegrity: Float = 1f
    var leftIntegrity: Float = 1f
    var rightIntegrity: Float = 1f
    var rearIntegrity: Float = 1f

    // AI specific state
    var aiTargetYaw: Float = hullYawDeg
    var aiStrafeDir: Float = if (Random.nextBoolean()) 1f else -1f
    var aiDecisionTimer: Float = Random.nextFloat() * 2.5f
    var aiAimLockTimer: Float = 0f
}

class DestructibleStructure(
    val id: Int,
    val type: StructureType,
    var x: Float,
    var y: Float,
    var z: Float,
    val yawDeg: Float,
    val halfX: Float,
    val halfY: Float,
    val halfZ: Float,
    val maxHp: Int,
    var hp: Int = maxHp,
    val isObjectiveTarget: Boolean = false,
    val isUpperStory: Boolean = false,
    val parentId: Int = -1,
    val crushableByTank: Boolean = false,
    val explosiveOnDestroy: Boolean = false
) {
    var alive: Boolean = true
    var damageTint: Float = 0f
}

class DebrisChunk(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var rotX: Float,
    var rotY: Float,
    var rotZ: Float,
    var vRotX: Float,
    var vRotY: Float,
    var scaleX: Float,
    var scaleY: Float,
    var scaleZ: Float,
    val rgb: FloatArray,
    var life: Float,
    val maxLife: Float
)

class BallisticShell(
    val ownerId: String,
    val fromPlayer: Boolean,
    val shellType: ShellType,
    val penMultiplier: Float,
    var x: Float,
    var y: Float,
    var z: Float,
    var prevX: Float,
    var prevY: Float,
    var prevZ: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float = 3.2f,
    var bouncesLeft: Int = 1,
    val isCoaxRound: Boolean = false
)

class WorldParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var size: Float,
    val growthRate: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    var alpha: Float,
    var life: Float,
    val maxLife: Float,
    val isHot: Boolean = false
)

class BlastCrater(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float
)

/**
 * Thread-safe real-time 3D tank combat physics, continuous swept ballistics, destructible world, and AI simulation.
 */
class TankPhysicsWorld(
    val mission: CampaignMission,
    val playerStats: EffectiveTankStats,
    private val audio: CombatAudioEngine,
    private val onHapticPulse: (Int) -> Unit,
    val gameMode: GameMode = GameMode.CAMPAIGN,
    val difficulty: DifficultyMode = DifficultyMode.VETERAN
) {
    val worldLock = Any()

    val biome = mission.biome
    val terrainSeed = mission.id * 17 + 5

    val player: CombatTank
    val enemies = mutableListOf<CombatTank>()
    val structures = mutableListOf<DestructibleStructure>()
    val debris = mutableListOf<DebrisChunk>()
    val shells = mutableListOf<BallisticShell>()
    val particles = mutableListOf<WorldParticle>()
    val craters = mutableListOf<BlastCrater>()

    // Dynamic flash point light for gunfire & explosions
    var flashLightPos = Vec3(0f, -100f, 0f)
    var flashLightIntensity = 0f
    var cameraShake = 0f
    var damageFlashAlpha = 0f
    var lastHitWorldBearingDeg = 0f
    var lastHitIndicatorAlpha = 0f

    // Player controls (updated from UI thread)
    @Volatile var inputThrottle: Float = 0f // -1..1
    @Volatile var inputSteer: Float = 0f    // -1..1
    @Volatile var desiredTurretYawOffset: Float = 0f
    @Volatile var desiredGunPitchDeg: Float = 0f
    @Volatile var opticsMode: OpticsMode = OpticsMode.THIRD_PERSON
    @Volatile var selectedShell: ShellType = ShellType.APFSDS
    @Volatile var isPaused: Boolean = false

    private var fireRequested = false
    private var coaxBurstRemaining = 0
    private var smokeRequested = false
    private var repairRequested = false
    private var artilleryRequested = false

    var waveNumber = 1
    var totalKillsCount = 0
    private var artilleryCooldownTimer = 0f
    private val artilleryMaxCooldown = 22f
    private var fireRevealTimer = 0f
    var isPlayerInCover = false
    var isPlayerHidden = false

    var repairCharges = 2
    private var repairTimerSec = 0f
    private val repairDurationSec = 3.5f

    var apfsdsAmmo = playerStats.apfsdsCount
    var heatAmmo = playerStats.heatCount
    var heAmmo = playerStats.heCount

    var elapsedSec = 0f
    var structuresDestroyedCount = 0
    var ricochetsDeflectedCount = 0
    var shotsFiredCount = 0
    var shotsHitCount = 0
    var isVictory = false
    var isDefeat = false

    private var feedIdCounter = 1L
    private val feed = ArrayDeque<CombatFeedEntry>()
    private var totalObjectiveStructures = 0

    // Cached rangefinder state
    private var cachedRangeMeters = 120
    private var cachedPenVerdict = PenVerdict.NONE
    private var cachedAimTargetName: String? = null
    private var cachedAimTargetHpRatio = 0f
    private var incomingLaserWarning = false

    init {
        val py = sampleHeight(mission.playerStartX, mission.playerStartZ)
        player = CombatTank(
            id = "player",
            callsign = playerStats.spec.name,
            isPlayer = true,
            archetype = playerStats.spec.archetype,
            x = mission.playerStartX,
            y = py,
            z = mission.playerStartZ,
            hullYawDeg = mission.playerStartYawDeg,
            turretYawDeg = mission.playerStartYawDeg,
            maxHp = playerStats.maxHp * 3,
            frontArmorMm = playerStats.frontArmorMm,
            sideArmorMm = playerStats.sideArmorMm,
            rearArmorMm = playerStats.rearArmorMm,
            topSpeedMs = playerStats.topSpeedKph / 3.6f * 0.85f,
            hullTurnDegPerSec = playerStats.hullTurnDegPerSec,
            turretTurnDegPerSec = playerStats.spec.turretTurnDegPerSec,
            reloadSec = (playerStats.reloadSec * 0.45f).coerceAtLeast(1.1f),
            penMultiplier = playerStats.spec.penMultiplier,
            hasEra = playerStats.armor.hasEraBlocks,
            hasSlatCage = playerStats.armor.hasSlatCage,
            hasAps = playerStats.hasAps,
            apsMaxCooldown = playerStats.apsCooldownSec.coerceAtLeast(6.5f),
            stealthFactor = playerStats.stealthFactor,
            wedgeBonusSlopeDeg = playerStats.wedgeBonusSlopeDeg,
            primaryRgb = playerStats.camo.primaryRgb,
            secondaryRgb = playerStats.camo.secondaryRgb,
            accentRgb = playerStats.camo.accentRgb,
            hullLength = playerStats.spec.hullLength,
            hullWidth = playerStats.spec.hullWidth,
            barrelLength = playerStats.spec.barrelLength
        )
        desiredTurretYawOffset = mission.playerStartYawDeg

        mission.enemies.forEachIndexed { idx, e ->
            val ey = sampleHeight(e.x, e.z)
            enemies.add(
                CombatTank(
                    id = "enemy_$idx",
                    callsign = e.callsign,
                    isPlayer = false,
                    archetype = e.archetype,
                    x = e.x,
                    y = ey,
                    z = e.z,
                    hullYawDeg = Math3D.yawDegFromDir(player.x - e.x, player.z - e.z),
                    turretYawDeg = Math3D.yawDegFromDir(player.x - e.x, player.z - e.z),
                    maxHp = (e.maxHp * difficulty.enemyHpMult).toInt().coerceAtLeast(300),
                    frontArmorMm = e.frontArmorMm,
                    sideArmorMm = e.sideArmorMm,
                    rearArmorMm = (e.sideArmorMm * 0.55f).toInt(),
                    topSpeedMs = e.speedKph / 3.6f * 0.65f,
                    hullTurnDegPerSec = 36f,
                    turretTurnDegPerSec = 34f,
                    reloadSec = (e.reloadSec * difficulty.enemyReloadMult).coerceAtLeast(3.5f),
                    penMultiplier = 0.94f,
                    hasEra = e.hasEra,
                    hasSlatCage = e.hasAps,
                    hasAps = e.hasAps,
                    apsMaxCooldown = 11f,
                    stealthFactor = 0f,
                    wedgeBonusSlopeDeg = 5f,
                    primaryRgb = e.camoRgb,
                    secondaryRgb = floatArrayOf(e.camoRgb[0] * 0.72f, e.camoRgb[1] * 0.72f, e.camoRgb[2] * 0.72f),
                    accentRgb = floatArrayOf(0.16f, 0.16f, 0.17f)
                )
            )
        }

        var structId = 1
        mission.structures.forEach { s ->
            val sy = sampleHeight(s.x, s.z)
            when (s.type) {
                StructureType.BUILDING_BLOCK -> {
                    val baseId = structId++
                    val w = 4.6f * s.scale
                    val h = 2.9f * s.scale
                    val d = 4.4f * s.scale
                    structures.add(
                        DestructibleStructure(
                            id = baseId,
                            type = StructureType.BUILDING_BLOCK,
                            x = s.x,
                            y = sy + h,
                            z = s.z,
                            yawDeg = s.yawDeg,
                            halfX = w,
                            halfY = h,
                            halfZ = d,
                            maxHp = 780,
                            isObjectiveTarget = s.isObjectiveTarget
                        )
                    )
                    structures.add(
                        DestructibleStructure(
                            id = structId++,
                            type = StructureType.BUILDING_BLOCK,
                            x = s.x,
                            y = sy + h * 2.9f,
                            z = s.z,
                            yawDeg = s.yawDeg,
                            halfX = w * 0.95f,
                            halfY = h * 0.9f,
                            halfZ = d * 0.95f,
                            maxHp = 520,
                            isUpperStory = true,
                            parentId = baseId
                        )
                    )
                }
                StructureType.CONCRETE_BUNKER -> {
                    structures.add(
                        DestructibleStructure(
                            id = structId++,
                            type = StructureType.CONCRETE_BUNKER,
                            x = s.x,
                            y = sy + 1.9f * s.scale,
                            z = s.z,
                            yawDeg = s.yawDeg,
                            halfX = 3.8f * s.scale,
                            halfY = 1.9f * s.scale,
                            halfZ = 3.0f * s.scale,
                            maxHp = 640,
                            isObjectiveTarget = s.isObjectiveTarget
                        )
                    )
                }
                StructureType.FUEL_SILO -> {
                    structures.add(
                        DestructibleStructure(
                            id = structId++,
                            type = StructureType.FUEL_SILO,
                            x = s.x,
                            y = sy + 3.2f * s.scale,
                            z = s.z,
                            yawDeg = s.yawDeg,
                            halfX = 2.8f * s.scale,
                            halfY = 3.2f * s.scale,
                            halfZ = 2.8f * s.scale,
                            maxHp = 320,
                            isObjectiveTarget = s.isObjectiveTarget,
                            explosiveOnDestroy = true
                        )
                    )
                }
                StructureType.JERSEY_BARRIER -> {
                    structures.add(
                        DestructibleStructure(
                            id = structId++,
                            type = StructureType.JERSEY_BARRIER,
                            x = s.x,
                            y = sy + 1.0f * s.scale,
                            z = s.z,
                            yawDeg = s.yawDeg,
                            halfX = 4.2f * s.scale,
                            halfY = 1.05f * s.scale,
                            halfZ = 0.85f * s.scale,
                            maxHp = 220,
                            crushableByTank = true
                        )
                    )
                }
                StructureType.WATCHTOWER -> {
                    structures.add(
                        DestructibleStructure(
                            id = structId++,
                            type = StructureType.WATCHTOWER,
                            x = s.x,
                            y = sy + 4.4f * s.scale,
                            z = s.z,
                            yawDeg = s.yawDeg,
                            halfX = 1.8f * s.scale,
                            halfY = 4.4f * s.scale,
                            halfZ = 1.8f * s.scale,
                            maxHp = 300
                        )
                    )
                }
                StructureType.PINE_TREE -> {
                    structures.add(
                        DestructibleStructure(
                            id = structId++,
                            type = StructureType.PINE_TREE,
                            x = s.x,
                            y = sy + 3.6f * s.scale,
                            z = s.z,
                            yawDeg = s.yawDeg,
                            halfX = 1.3f * s.scale,
                            halfY = 3.6f * s.scale,
                            halfZ = 1.3f * s.scale,
                            maxHp = 95,
                            crushableByTank = true
                        )
                    )
                }
                StructureType.CAMO_NET_HIDEOUT -> {
                    structures.add(
                        DestructibleStructure(
                            id = structId++,
                            type = StructureType.CAMO_NET_HIDEOUT,
                            x = s.x,
                            y = sy + 1.8f * s.scale,
                            z = s.z,
                            yawDeg = s.yawDeg,
                            halfX = 5.0f * s.scale,
                            halfY = 3.2f * s.scale,
                            halfZ = 5.0f * s.scale,
                            maxHp = 99999
                        )
                    )
                }
            }
        }
        totalObjectiveStructures = structures.count { it.isObjectiveTarget }
        pushFeed("${mission.codeName}: ${mission.primaryObjective}", isCritical = false, isPositive = true)
    }

    fun sampleHeight(x: Float, z: Float): Float =
        Math3D.sampleTerrainHeight(x, z, biome.terrainAmplitude, terrainSeed)

    /**
     * Dragging right (dx > 0) rotates turret right; dragging up (dy < 0) elevates gun barrel up.
     */
    fun adjustAimDelta(deltaX: Float, deltaY: Float) {
        val sens = when (opticsMode) {
            OpticsMode.THIRD_PERSON -> 0.24f
            OpticsMode.GUNNER_ZOOM -> 0.11f
            OpticsMode.FLIR_THERMAL -> 0.08f
        }
        desiredTurretYawOffset = Math3D.normalizeAngleDeg(desiredTurretYawOffset - deltaX * sens)
        desiredGunPitchDeg = Math3D.clamp(desiredGunPitchDeg - deltaY * sens * 0.65f, -9f, 18f)
    }

    fun requestFire() {
        fireRequested = true
    }

    fun requestCoaxBurst() {
        coaxBurstRemaining = 5
    }

    fun requestSmokeScreen() {
        smokeRequested = true
    }

    fun requestFieldRepair() {
        repairRequested = true
    }

    fun requestArtilleryStrike() {
        artilleryRequested = true
    }

    fun cycleOptics() {
        opticsMode = when (opticsMode) {
            OpticsMode.THIRD_PERSON -> OpticsMode.GUNNER_ZOOM
            OpticsMode.GUNNER_ZOOM -> if (playerStats.hasFlir) OpticsMode.FLIR_THERMAL else OpticsMode.THIRD_PERSON
            OpticsMode.FLIR_THERMAL -> OpticsMode.THIRD_PERSON
        }
    }

    fun step(rawDt: Float) {
        if (isPaused || isVictory || isDefeat) return
        val dt = rawDt.coerceIn(0.001f, 0.045f)

        synchronized(worldLock) {
            elapsedSec += dt
            flashLightIntensity = max(0f, flashLightIntensity - dt * 5.2f)
            cameraShake = max(0f, cameraShake - dt * 2.4f)
            damageFlashAlpha = max(0f, damageFlashAlpha - dt * 1.9f)
            lastHitIndicatorAlpha = max(0f, lastHitIndicatorAlpha - dt * 0.75f)
            artilleryCooldownTimer = max(0f, artilleryCooldownTimer - dt)
            fireRevealTimer = max(0f, fireRevealTimer - dt)

            isPlayerInCover = structures.any { st ->
                st.alive && (
                    (st.type == StructureType.CAMO_NET_HIDEOUT &&
                        abs(player.x - st.x) < st.halfX + 1.2f &&
                        abs(player.z - st.z) < st.halfZ + 1.2f) ||
                    (st.type == StructureType.PINE_TREE &&
                        (player.x - st.x) * (player.x - st.x) + (player.z - st.z) * (player.z - st.z) < 42f)
                )
            }
            isPlayerHidden = isPlayerInCover && fireRevealTimer <= 0f

            updatePlayerTank(dt)
            updateEnemies(dt)
            updateShells(dt)
            updateDebris(dt)
            updateParticles(dt)
            updateRangefinder()
            checkMissionOutcome()
        }
    }

    private fun updatePlayerTank(dt: Float) {
        if (!player.alive) return

        // Field Repair Kit progress
        if (repairRequested) {
            repairRequested = false
            if (repairCharges > 0 && repairTimerSec <= 0f && player.hp < player.maxHp) {
                repairCharges--
                repairTimerSec = repairDurationSec
                pushFeed("FIELD REPAIR IN PROGRESS...", isPositive = true)
            }
        }
        if (repairTimerSec > 0f) {
            repairTimerSec = max(0f, repairTimerSec - dt)
            if (repairTimerSec == 0f) {
                val healAmt = (player.maxHp * 0.38f).toInt()
                player.hp = min(player.maxHp, player.hp + healAmt)
                player.frontIntegrity = min(1f, player.frontIntegrity + 0.45f)
                player.leftIntegrity = min(1f, player.leftIntegrity + 0.45f)
                player.rightIntegrity = min(1f, player.rightIntegrity + 0.45f)
                player.rearIntegrity = min(1f, player.rearIntegrity + 0.45f)
                pushFeed("ARMOR & HULL REPAIRED (+$healAmt HP)", isCritical = true, isPositive = true)
            }
        }

        val steer = inputSteer.coerceIn(-1f, 1f)
        val throttle = inputThrottle.coerceIn(-1f, 1f)
        if (abs(steer) > 0.05f) {
            val turnSign = if (player.speedMs < -1.2f) -1f else 1f
            player.hullYawDeg = Math3D.normalizeAngleDeg(
                player.hullYawDeg - steer * player.hullTurnDegPerSec * dt * turnSign
            )
        }

        val targetSpeed = if (throttle >= 0f) {
            throttle * player.topSpeedMs
        } else {
            throttle * player.topSpeedMs * 0.54f
        }
        val accelRate = if (abs(targetSpeed) > abs(player.speedMs)) 10.2f else 14.5f
        val deltaV = targetSpeed - player.speedMs
        player.speedMs += deltaV.coerceIn(-accelRate * dt, accelRate * dt)

        moveTankWithPhysics(player, dt)

        player.turretYawDeg = Math3D.moveAngleTowards(
            player.turretYawDeg,
            desiredTurretYawOffset,
            player.turretTurnDegPerSec * dt
        )
        player.gunPitchDeg = Math3D.clamp(
            player.gunPitchDeg + (desiredGunPitchDeg - player.gunPitchDeg) * min(1f, dt * 11f),
            -9f,
            18f
        )

        updateTankTimersAndSuspension(player, dt)

        // Coaxial 12.7mm / 7.62mm machine gun burst
        if (coaxBurstRemaining > 0 && player.mgCooldownTimer <= 0f) {
            coaxBurstRemaining--
            player.mgCooldownTimer = 0.085f
            fireCoaxRound(player)
        }

        if (smokeRequested) {
            smokeRequested = false
            if (player.smokeTimer <= 0f) {
                player.smokeTimer = 18f
                player.smokeActiveSec = 6.5f
                spawnSmokeScreen(player)
                pushFeed("THERMAL SMOKE DEPLOYED", isPositive = true)
            }
        }

        if (artilleryRequested) {
            artilleryRequested = false
            if (artilleryCooldownTimer <= 0f) {
                artilleryCooldownTimer = artilleryMaxCooldown
                callArtilleryBarrage()
            }
        }

        if (fireRequested) {
            fireRequested = false
            if (player.reloadTimer <= 0f) {
                if (consumeAmmo(selectedShell)) {
                    fireMainCannon(player, selectedShell)
                    shotsFiredCount++
                    onHapticPulse(75)
                } else {
                    autoSwitchAvailableShell()
                }
            }
        }
    }

    private fun fireCoaxRound(tank: CombatTank) {
        val dir = Math3D.forwardFromYawPitch(
            tank.turretYawDeg + (Random.nextFloat() - 0.5f) * 1.4f,
            tank.gunPitchDeg + (Random.nextFloat() - 0.5f) * 0.9f
        )
        val mx = tank.x + dir.x * 2.8f
        val my = tank.y + 2.35f + dir.y * 2.8f
        val mz = tank.z + dir.z * 2.8f
        val speed = 135f
        shells.add(
            BallisticShell(
                ownerId = tank.id,
                fromPlayer = tank.isPlayer,
                shellType = ShellType.HE_FRAG,
                penMultiplier = 0.25f,
                x = mx, y = my, z = mz,
                prevX = mx, prevY = my, prevZ = mz,
                vx = dir.x * speed,
                vy = dir.y * speed,
                vz = dir.z * speed,
                life = 1.4f,
                bouncesLeft = 0,
                isCoaxRound = true
            )
        )
        audio.playCoaxShot()
    }

    private fun consumeAmmo(type: ShellType): Boolean = when (type) {
        ShellType.APFSDS -> if (apfsdsAmmo > 0) { apfsdsAmmo--; true } else false
        ShellType.HEAT_MP -> if (heatAmmo > 0) { heatAmmo--; true } else false
        ShellType.HE_FRAG -> if (heAmmo > 0) { heAmmo--; true } else false
    }

    private fun autoSwitchAvailableShell() {
        selectedShell = when {
            apfsdsAmmo > 0 -> ShellType.APFSDS
            heatAmmo > 0 -> ShellType.HEAT_MP
            heAmmo > 0 -> ShellType.HE_FRAG
            else -> selectedShell
        }
    }

    private fun moveTankWithPhysics(tank: CombatTank, dt: Float) {
        val yawRad = tank.hullYawDeg * Math3D.DEG_TO_RAD
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)

        val nextX = Math3D.clamp(tank.x + fwdX * tank.speedMs * dt, -104f, 104f)
        val nextZ = Math3D.clamp(tank.z + fwdZ * tank.speedMs * dt, -104f, 104f)

        var blocked = false
        val tankRadius = tank.hullWidth * 0.62f

        for (s in structures) {
            if (!s.alive || s.isUpperStory || s.type == StructureType.CAMO_NET_HIDEOUT) continue
            val dx = abs(nextX - s.x)
            val dz = abs(nextZ - s.z)
            if (dx < s.halfX + tankRadius && dz < s.halfZ + tankRadius) {
                if (s.crushableByTank && abs(tank.speedMs) > 1.8f) {
                    destroyStructure(s, Vec3(fwdX, 0.35f, fwdZ), fromPlayer = tank.isPlayer)
                    tank.speedMs *= 0.72f
                    if (tank.isPlayer) {
                        cameraShake = max(cameraShake, 0.38f)
                        onHapticPulse(45)
                    }
                } else {
                    blocked = true
                    break
                }
            }
        }

        if (!blocked) {
            val allTanks = if (tank.isPlayer) enemies else (enemies + player)
            for (other in allTanks) {
                if (other === tank || !other.alive) continue
                val ddx = nextX - other.x
                val ddz = nextZ - other.z
                if (ddx * ddx + ddz * ddz < 28f) {
                    blocked = true
                    break
                }
            }
        }

        if (!blocked) {
            tank.x = nextX
            tank.z = nextZ
            tank.trackOffset += tank.speedMs * dt

            // Kick up realistic track dust clouds when moving fast
            if (abs(tank.speedMs) > 4.5f && Random.nextFloat() < dt * 9f) {
                val side = if (Random.nextBoolean()) 1f else -1f
                val rx = -cos(yawRad) * side * (tank.hullWidth * 0.45f)
                val rz = sin(yawRad) * side * (tank.hullWidth * 0.45f)
                spawnParticle(
                    tank.x - fwdX * (tank.hullLength * 0.42f) + rx,
                    tank.y + 0.35f,
                    tank.z - fwdZ * (tank.hullLength * 0.42f) + rz,
                    -fwdX * 1.4f + (Random.nextFloat() - 0.5f) * 1.2f,
                    0.9f + Random.nextFloat() * 0.7f,
                    -fwdZ * 1.4f + (Random.nextFloat() - 0.5f) * 1.2f,
                    size = 0.65f, growth = 1.6f,
                    r = biome.groundLowRgb[0] * 0.9f,
                    g = biome.groundLowRgb[1] * 0.9f,
                    b = biome.groundLowRgb[2] * 0.85f,
                    alpha = 0.38f, life = 0.85f, isHot = false
                )
            }
        } else {
            tank.speedMs *= -0.15f
        }

        val groundY = sampleHeight(tank.x, tank.z)
        tank.y = groundY
        val normal = Math3D.sampleTerrainNormal(tank.x, tank.z, biome.terrainAmplitude, terrainSeed)
        val rightX = -cos(yawRad)
        val rightZ = sin(yawRad)
        val slopeForward = -(normal.x * fwdX + normal.z * fwdZ)
        val slopeRight = normal.x * rightX + normal.z * rightZ
        val targetPitch = Math3D.clamp(slopeForward * 50f, -22f, 22f)
        val targetRoll = Math3D.clamp(slopeRight * 45f, -18f, 18f)
        tank.hullPitchDeg += (targetPitch - tank.hullPitchDeg) * min(1f, dt * 8f)
        tank.hullRollDeg += (targetRoll - tank.hullRollDeg) * min(1f, dt * 8f)
    }

    private fun updateTankTimersAndSuspension(tank: CombatTank, dt: Float) {
        if (tank.reloadTimer > 0f) tank.reloadTimer = max(0f, tank.reloadTimer - dt)
        if (tank.mgCooldownTimer > 0f) tank.mgCooldownTimer = max(0f, tank.mgCooldownTimer - dt)
        if (tank.apsTimer > 0f) tank.apsTimer = max(0f, tank.apsTimer - dt)
        if (tank.smokeTimer > 0f) tank.smokeTimer = max(0f, tank.smokeTimer - dt)
        if (tank.smokeActiveSec > 0f) tank.smokeActiveSec = max(0f, tank.smokeActiveSec - dt)
        if (tank.hitFlash > 0f) tank.hitFlash = max(0f, tank.hitFlash - dt * 3.5f)
        if (tank.barrelRecoil > 0f) tank.barrelRecoil = max(0f, tank.barrelRecoil - dt * 2.6f)

        val springK = 42f
        val damping = 7.2f
        val accel = -springK * tank.recoilPitchOffset - damping * tank.recoilPitchVel
        tank.recoilPitchVel += accel * dt
        tank.recoilPitchOffset += tank.recoilPitchVel * dt

        if (tank.alive && tank.hp < tank.maxHp * 0.45f && Random.nextFloat() < dt * 7f) {
            spawnParticle(
                tank.x + (Random.nextFloat() - 0.5f) * 1.4f,
                tank.y + 2.0f,
                tank.z + (Random.nextFloat() - 0.5f) * 1.4f,
                (Random.nextFloat() - 0.5f) * 0.8f,
                2.2f + Random.nextFloat() * 1.2f,
                (Random.nextFloat() - 0.5f) * 0.8f,
                size = 0.7f, growth = 1.4f,
                r = 0.14f, g = 0.14f, b = 0.15f,
                alpha = 0.65f, life = 1.6f, isHot = true
            )
        }
    }

    private fun updateEnemies(dt: Float) {
        var anyLockingPlayer = false
        for (enemy in enemies) {
            if (!enemy.alive) {
                if (Random.nextFloat() < dt * 4.5f) {
                    val isFlame = Random.nextFloat() < 0.3f
                    spawnParticle(
                        enemy.x + (Random.nextFloat() - 0.5f) * 1.5f,
                        enemy.y + 1.8f,
                        enemy.z + (Random.nextFloat() - 0.5f) * 1.5f,
                        (Random.nextFloat() - 0.5f) * 0.6f,
                        2.6f + Random.nextFloat() * 1.2f,
                        (Random.nextFloat() - 0.5f) * 0.6f,
                        size = if (isFlame) 0.75f else 1.0f,
                        growth = if (isFlame) 0.8f else 1.8f,
                        r = if (isFlame) 1.0f else 0.11f,
                        g = if (isFlame) 0.45f else 0.11f,
                        b = if (isFlame) 0.12f else 0.12f,
                        alpha = if (isFlame) 0.85f else 0.6f,
                        life = if (isFlame) 0.55f else 2.2f,
                        isHot = true
                    )
                }
                continue
            }

            updateTankTimersAndSuspension(enemy, dt)

            val dx = player.x - enemy.x
            val dz = player.z - enemy.z
            val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
            val bearingToPlayer = Math3D.yawDegFromDir(dx, dz)

            val maxDetectRange = 148f * (1f - player.stealthFactor * 0.45f)
            val playerObscured = player.smokeActiveSec > 0f || (isPlayerHidden && dist > 22f)
            val hasLos = !playerObscured && dist < maxDetectRange && hasLineOfSight(
                enemy.x, enemy.y + 2.3f, enemy.z,
                player.x, player.y + 2.0f, player.z
            )

            enemy.aiDecisionTimer -= dt
            if (enemy.aiDecisionTimer <= 0f) {
                enemy.aiDecisionTimer = 2.0f + Random.nextFloat() * 2.5f
                enemy.aiStrafeDir = if (Random.nextBoolean()) 1f else -1f
                enemy.aiTargetYaw = if (dist > 62f) {
                    Math3D.normalizeAngleDeg(bearingToPlayer + enemy.aiStrafeDir * 18f)
                } else if (dist < 34f) {
                    Math3D.normalizeAngleDeg(bearingToPlayer + enemy.aiStrafeDir * 68f)
                } else {
                    Math3D.normalizeAngleDeg(bearingToPlayer + enemy.aiStrafeDir * 35f)
                }
            }

            enemy.hullYawDeg = Math3D.moveAngleTowards(
                enemy.hullYawDeg,
                enemy.aiTargetYaw,
                enemy.hullTurnDegPerSec * dt
            )
            val desiredSpeed = when {
                !hasLos -> enemy.topSpeedMs * 0.65f
                dist > 72f -> enemy.topSpeedMs * 0.72f
                dist < 30f -> enemy.topSpeedMs * 0.35f
                else -> enemy.topSpeedMs * 0.48f
            }
            enemy.speedMs += (desiredSpeed - enemy.speedMs) * min(1f, dt * 3f)
            moveTankWithPhysics(enemy, dt)

            val leadSec = (dist / 85f).coerceAtMost(0.8f)
            val leadX = player.x + sin(player.hullYawDeg * Math3D.DEG_TO_RAD) * player.speedMs * leadSec * 0.55f
            val leadZ = player.z + cos(player.hullYawDeg * Math3D.DEG_TO_RAD) * player.speedMs * leadSec * 0.55f
            val aimYaw = Math3D.yawDegFromDir(leadX - enemy.x, leadZ - enemy.z)
            enemy.turretYawDeg = Math3D.moveAngleTowards(enemy.turretYawDeg, aimYaw, enemy.turretTurnDegPerSec * dt)

            val dy = (player.y + 1.6f) - (enemy.y + 2.2f)
            val gravityComp = dist * 0.015f
            val aimPitch = Math3D.clamp(
                (kotlin.math.atan2(dy + gravityComp, dist) * Math3D.RAD_TO_DEG),
                -8f, 15f
            )
            enemy.gunPitchDeg += (aimPitch - enemy.gunPitchDeg) * min(1f, dt * 5f)

            val turretErr = abs(Math3D.normalizeAngleDeg(aimYaw - enemy.turretYawDeg))
            if (hasLos && turretErr < 7.5f && enemy.reloadTimer <= 0.9f) {
                enemy.aiAimLockTimer += dt
                if (enemy.aiAimLockTimer > 0.35f) {
                    anyLockingPlayer = true
                }
                if (enemy.reloadTimer <= 0f && enemy.aiAimLockTimer >= 0.85f) {
                    enemy.aiAimLockTimer = 0f
                    fireMainCannon(enemy, ShellType.APFSDS, accuracyJitterDeg = 1.6f + player.stealthFactor * 2.8f)
                }
            } else {
                enemy.aiAimLockTimer = max(0f, enemy.aiAimLockTimer - dt)
            }
        }
        incomingLaserWarning = anyLockingPlayer
    }

    private fun fireMainCannon(tank: CombatTank, shellType: ShellType, accuracyJitterDeg: Float = 0f) {
        tank.reloadTimer = tank.reloadSec
        tank.barrelRecoil = 1.0f

        val relAngle = Math3D.normalizeAngleDeg(tank.turretYawDeg - tank.hullYawDeg) * Math3D.DEG_TO_RAD
        tank.recoilPitchVel += cos(relAngle) * 18.5f

        val jitterYaw = if (accuracyJitterDeg > 0f) (Random.nextFloat() - 0.5f) * accuracyJitterDeg else 0f
        val jitterPitch = if (accuracyJitterDeg > 0f) (Random.nextFloat() - 0.5f) * accuracyJitterDeg * 0.5f else 0f
        val dir = Math3D.forwardFromYawPitch(tank.turretYawDeg + jitterYaw, tank.gunPitchDeg + jitterPitch)

        val muzzleDist = tank.barrelLength * 0.88f
        val mx = tank.x + dir.x * muzzleDist
        val my = tank.y + 2.25f + dir.y * muzzleDist
        val mz = tank.z + dir.z * muzzleDist

        val simSpeed = (shellType.muzzleVelocityMs / 13.5f).coerceIn(68f, 138f)

        shells.add(
            BallisticShell(
                ownerId = tank.id,
                fromPlayer = tank.isPlayer,
                shellType = shellType,
                penMultiplier = tank.penMultiplier,
                x = mx, y = my, z = mz,
                prevX = mx, prevY = my, prevZ = mz,
                vx = dir.x * simSpeed,
                vy = dir.y * simSpeed,
                vz = dir.z * simSpeed
            )
        )

        flashLightPos = Vec3(mx, my, mz)
        flashLightIntensity = 1.4f
        if (tank.isPlayer) {
            cameraShake = max(cameraShake, 0.55f)
            fireRevealTimer = 1.5f
        }
        audio.playCannonFire()

        for (i in 0 until 8) {
            val spread = 3.5f
            val isFlame = i < 4
            spawnParticle(
                mx, my, mz,
                dir.x * (6f + Random.nextFloat() * 10f) + (Random.nextFloat() - 0.5f) * spread,
                dir.y * 6f + Random.nextFloat() * 2.5f,
                dir.z * (6f + Random.nextFloat() * 10f) + (Random.nextFloat() - 0.5f) * spread,
                size = if (isFlame) 1.0f else 1.25f,
                growth = if (isFlame) 3.2f else 2.4f,
                r = if (isFlame) 1.0f else 0.72f,
                g = if (isFlame) 0.72f else 0.70f,
                b = if (isFlame) 0.25f else 0.66f,
                alpha = if (isFlame) 0.95f else 0.58f,
                life = if (isFlame) 0.22f else 0.9f,
                isHot = true
            )
        }
    }

    /**
     * Continuous 4-substep swept ballistic integration prevents fast APFSDS shells from ever tunneling through barriers or tanks.
     */
    private fun updateShells(dt: Float) {
        val subSteps = 4
        val subDt = dt / subSteps

        val iterator = shells.iterator()
        while (iterator.hasNext()) {
            val s = iterator.next()
            s.life -= dt
            if (s.life <= 0f) {
                iterator.remove()
                continue
            }

            s.prevX = s.x
            s.prevY = s.y
            s.prevZ = s.z

            var consumed = false
            for (stepIdx in 0 until subSteps) {
                s.vy -= 9.81f * s.shellType.gravityScale * subDt
                s.x += s.vx * subDt
                s.y += s.vy * subDt
                s.z += s.vz * subDt

                if (abs(s.x) > 142f || abs(s.z) > 142f) {
                    consumed = true
                    break
                }

                // 1. Check Tank Hits & Hard-Kill APS interception
                val candidateTanks = if (s.fromPlayer) enemies else listOf(player)
                for (target in candidateTanks) {
                    if (!target.alive) continue
                    val dx = s.x - target.x
                    val dy = s.y - (target.y + 1.55f)
                    val dz = s.z - target.z
                    val distSq = dx * dx + dy * dy + dz * dz

                    if (target.hasAps && target.apsTimer <= 0f && !s.isCoaxRound && distSq < 68f) {
                        target.apsTimer = target.apsMaxCooldown
                        audio.playApsIntercept()
                        spawnExplosionParticles(s.x, s.y, s.z, scale = 0.65f, hotWhite = true)
                        if (target.isPlayer) {
                            pushFeed("HARD-KILL APS INTERCEPTED SHELL!", isCritical = true, isPositive = true)
                            cameraShake = max(cameraShake, 0.35f)
                        } else {
                            pushFeed("${target.callsign} APS INTERCEPTED SHOT", isCritical = false, isPositive = false)
                        }
                        consumed = true
                        break
                    }

                    if (abs(dx) < target.hullLength * 0.54f && abs(dz) < target.hullLength * 0.54f && abs(dy) < 2.05f) {
                        if (s.isCoaxRound) {
                            // Coax MG chips APS/light armor & throws sparks
                            if (target.hasAps && target.apsTimer <= 0f) {
                                target.apsTimer = target.apsMaxCooldown * 0.45f
                                pushFeed("COAX MG DISRUPTED ${target.callsign} APS!", isPositive = true)
                            }
                            target.hp = max(1, target.hp - 18)
                            spawnSparks(s.x, s.y, s.z, count = 5)
                            consumed = true
                            break
                        } else {
                            val ricocheted = resolveArmorBallistics(s, target)
                            if (ricocheted && s.bouncesLeft > 0) {
                                s.bouncesLeft--
                            } else {
                                consumed = true
                            }
                            break
                        }
                    }
                }
                if (consumed) break

                // 2. Destructible Structures
                for (st in structures) {
                    if (!st.alive || st.type == StructureType.CAMO_NET_HIDEOUT) continue
                    if (abs(s.x - st.x) <= st.halfX + 0.45f &&
                        abs(s.y - st.y) <= st.halfY + 0.45f &&
                        abs(s.z - st.z) <= st.halfZ + 0.45f
                    ) {
                        if (s.isCoaxRound) {
                            st.hp -= 55
                            st.damageTint = (1f - (st.hp.toFloat() / st.maxHp)).coerceIn(0f, 1f)
                            spawnSparks(s.x, s.y, s.z, count = 4)
                            if (st.hp <= 0) {
                                destroyStructure(st, Vec3(s.vx, s.vy, s.vz).normalized(), fromPlayer = s.fromPlayer)
                            }
                        } else {
                            applyStructureHit(st, s)
                            applySplashDamage(s.x, s.y, s.z, s.shellType.blastRadius, s.shellType.structuralDamage * 0.55f, s.fromPlayer)
                        }
                        consumed = true
                        break
                    }
                }
                if (consumed) break

                // 3. Terrain impact
                val groundY = sampleHeight(s.x, s.z)
                if (s.y <= groundY) {
                    s.y = groundY
                    if (s.isCoaxRound) {
                        spawnSparks(s.x, groundY + 0.1f, s.z, count = 3)
                    } else {
                        spawnExplosionParticles(s.x, groundY + 0.3f, s.z, scale = if (s.shellType == ShellType.HE_FRAG) 1.35f else 0.85f)
                        addCrater(s.x, groundY + 0.05f, s.z, radius = if (s.shellType == ShellType.HE_FRAG) 3.4f else 2.0f)
                        applySplashDamage(s.x, groundY, s.z, s.shellType.blastRadius, s.shellType.structuralDamage * 0.6f, s.fromPlayer)
                        audio.playExplosion(heavy = s.shellType != ShellType.APFSDS)
                    }
                    consumed = true
                    break
                }
            }

            if (consumed) {
                iterator.remove()
            }
        }
    }

    private fun resolveArmorBallistics(shell: BallisticShell, target: CombatTank): Boolean {
        val velVec = Vec3(shell.vx, shell.vy, shell.vz).normalized()
        val incomingDir = Vec3(-velVec.x, -velVec.y, -velVec.z)

        if (target.isPlayer) {
            lastHitWorldBearingDeg = Math3D.yawDegFromDir(incomingDir.x, incomingDir.z)
            lastHitIndicatorAlpha = 1.0f
        }

        val hullRad = target.hullYawDeg * Math3D.DEG_TO_RAD
        val fwd = Vec3(sin(hullRad), 0f, cos(hullRad))
        val right = Vec3(-cos(hullRad), 0f, sin(hullRad))

        val hitVec = Vec3(shell.x - target.x, 0f, shell.z - target.z).normalized()
        val dotFwd = hitVec.dot(fwd)
        val dotRight = hitVec.dot(right)

        val zoneName: String
        val baseArmorMm: Float
        val surfaceNormal: Vec3

        when {
            dotFwd > 0.58f -> {
                zoneName = "FRONT"
                baseArmorMm = target.frontArmorMm.toFloat() * (0.65f + 0.35f * target.frontIntegrity)
                surfaceNormal = fwd
            }
            dotFwd < -0.58f -> {
                zoneName = "REAR"
                baseArmorMm = target.rearArmorMm.toFloat() * (0.65f + 0.35f * target.rearIntegrity)
                surfaceNormal = Vec3(-fwd.x, 0f, -fwd.z)
            }
            dotRight >= 0f -> {
                zoneName = "RIGHT FLANK"
                baseArmorMm = target.sideArmorMm.toFloat() * (0.65f + 0.35f * target.rightIntegrity)
                surfaceNormal = right
            }
            else -> {
                zoneName = "LEFT FLANK"
                baseArmorMm = target.sideArmorMm.toFloat() * (0.65f + 0.35f * target.leftIntegrity)
                surfaceNormal = Vec3(-right.x, 0f, -right.z)
            }
        }

        val cosInc = abs(incomingDir.dot(surfaceNormal)).coerceIn(0.12f, 1f)
        var incidenceDeg = acos(cosInc) * Math3D.RAD_TO_DEG
        if (zoneName == "FRONT") {
            incidenceDeg = (incidenceDeg + target.wedgeBonusSlopeDeg).coerceAtMost(84f)
        }

        val effectiveArmorMm = baseArmorMm / cos(incidenceDeg * Math3D.DEG_TO_RAD).coerceAtLeast(0.22f)
        var shellPenMm = shell.shellType.penetrationMm * shell.penMultiplier
        if (shell.shellType == ShellType.HEAT_MP && target.hasEra) {
            shellPenMm *= 0.62f
        }

        val ricochetAngle = if (shell.shellType == ShellType.APFSDS) 68f else 74f
        if (incidenceDeg > ricochetAngle && shell.shellType != ShellType.HE_FRAG) {
            val vDotN = velVec.dot(surfaceNormal)
            val refl = velVec - surfaceNormal * (2f * vDotN)
            val speed = Vec3(shell.vx, shell.vy, shell.vz).length() * 0.55f
            shell.vx = refl.x * speed
            shell.vy = abs(refl.y * speed) + 8f
            shell.vz = refl.z * speed
            audio.playRicochet()
            spawnSparks(shell.x, shell.y, shell.z, count = 14)

            if (target.isPlayer) {
                ricochetsDeflectedCount++
                pushFeed("ARMOR RICOCHET (${incidenceDeg.toInt()}°)!", isCritical = false, isPositive = true)
            } else if (shell.fromPlayer) {
                pushFeed("SHOT RICOCHETED OFF ${target.callsign} (${incidenceDeg.toInt()}°)", isCritical = false, isPositive = false)
            }
            return true
        }

        val penetrated = shellPenMm >= effectiveArmorMm * 0.88f
        val damage = if (penetrated) {
            val critBonus = if (zoneName == "REAR") 1.45f else if (zoneName.contains("FLANK")) 1.18f else 1.0f
            (shell.shellType.armorDamage * critBonus).toInt()
        } else if (shell.shellType == ShellType.HE_FRAG) {
            (shell.shellType.armorDamage * 0.65f).toInt()
        } else {
            (shell.shellType.armorDamage * 0.16f).toInt()
        }

        target.hp = max(0, target.hp - damage)
        target.hitFlash = 1.0f

        val degrade = if (penetrated) 0.22f else 0.08f
        when (zoneName) {
            "FRONT" -> target.frontIntegrity = max(0.2f, target.frontIntegrity - degrade)
            "REAR" -> target.rearIntegrity = max(0.2f, target.rearIntegrity - degrade)
            "RIGHT FLANK" -> target.rightIntegrity = max(0.2f, target.rightIntegrity - degrade)
            else -> target.leftIntegrity = max(0.2f, target.leftIntegrity - degrade)
        }

        if (shell.fromPlayer) shotsHitCount++

        if (penetrated) {
            audio.playArmorPenetration()
            spawnExplosionParticles(shell.x, shell.y, shell.z, scale = 0.9f)
            spawnSparks(shell.x, shell.y, shell.z, count = 18)
            if (target.isPlayer) {
                damageFlashAlpha = 0.75f
                cameraShake = max(cameraShake, 0.7f)
                onHapticPulse(95)
                pushFeed("$zoneName ARMOR BREACH -$damage HP", isCritical = true, isPositive = false)
            } else {
                val critTag = if (zoneName == "REAR") "AMMO RACK CRIT! " else ""
                pushFeed("$critTag$zoneName PENETRATION -$damage", isCritical = zoneName == "REAR", isPositive = true)
            }
        } else {
            audio.playRicochet()
            spawnSparks(shell.x, shell.y, shell.z, count = 12)
            if (target.isPlayer) {
                ricochetsDeflectedCount++
                cameraShake = max(cameraShake, 0.35f)
                pushFeed("ARMOR ABSORBED HIT (${effectiveArmorMm.toInt()}mm RHAe)", isPositive = true)
            } else {
                pushFeed("NON-PENETRATION ON ${target.callsign} $zoneName", isPositive = false)
            }
        }

        if (target.hp <= 0 && target.alive) {
            target.alive = false
            target.turretBlownTilt = if (zoneName == "REAR") 28f else 14f
            audio.playExplosion(heavy = true)
            spawnExplosionParticles(target.x, target.y + 1.8f, target.z, scale = 2.0f)
            spawnDebrisBurst(target.x, target.y + 1.6f, target.z, count = 14, rgb = target.primaryRgb, power = 16f)
            addCrater(target.x, target.y + 0.05f, target.z, radius = 4.2f)
            flashLightPos = Vec3(target.x, target.y + 3f, target.z)
            flashLightIntensity = 2.0f
            cameraShake = max(cameraShake, 0.85f)
            if (target.isPlayer) {
                isDefeat = true
                pushFeed("HULL DESTROYED — MISSION FAILED", isCritical = true, isPositive = false)
            } else {
                pushFeed("${target.callsign} DESTROYED!", isCritical = true, isPositive = true)
                onHapticPulse(110)
            }
        }
        return false
    }

    private fun applyStructureHit(st: DestructibleStructure, shell: BallisticShell) {
        val impactDir = Vec3(shell.vx, shell.vy, shell.vz).normalized()
        st.hp -= shell.shellType.structuralDamage
        st.damageTint = (1f - (st.hp.toFloat() / st.maxHp)).coerceIn(0f, 1f)
        spawnExplosionParticles(shell.x, shell.y, shell.z, scale = 0.85f)
        spawnDebrisBurst(shell.x, shell.y, shell.z, count = 5, rgb = structureColor(st.type), power = 9f)
        if (st.hp <= 0 && st.alive) {
            destroyStructure(st, impactDir, fromPlayer = shell.fromPlayer)
        } else {
            audio.playExplosion(heavy = false)
        }
    }

    private fun destroyStructure(st: DestructibleStructure, impulseDir: Vec3, fromPlayer: Boolean) {
        if (!st.alive) return
        st.alive = false
        if (fromPlayer) structuresDestroyedCount++

        val col = structureColor(st.type)
        val count = when (st.type) {
            StructureType.BUILDING_BLOCK -> 16
            StructureType.FUEL_SILO -> 18
            StructureType.CONCRETE_BUNKER -> 14
            else -> 9
        }
        spawnDebrisBurst(st.x, st.y, st.z, count = count, rgb = col, power = if (st.explosiveOnDestroy) 20f else 13f, dirBias = impulseDir)
        spawnExplosionParticles(st.x, st.y, st.z, scale = if (st.explosiveOnDestroy) 2.5f else 1.45f)
        addCrater(st.x, sampleHeight(st.x, st.z) + 0.05f, st.z, radius = if (st.explosiveOnDestroy) 5.5f else 3.2f)
        audio.playExplosion(heavy = true)

        flashLightPos = Vec3(st.x, st.y + 2f, st.z)
        flashLightIntensity = if (st.explosiveOnDestroy) 2.4f else 1.1f

        if (st.explosiveOnDestroy) {
            cameraShake = max(cameraShake, 0.9f)
            pushFeed("FUEL SILO DETONATED — SHOCKWAVE!", isCritical = true, isPositive = true)
            applySplashDamage(st.x, st.y, st.z, radius = 19f, damage = 540f, fromPlayer = fromPlayer)
        } else if (st.isObjectiveTarget) {
            pushFeed("TARGET STRUCTURE DESTROYED!", isCritical = true, isPositive = true)
        } else if (st.type == StructureType.BUILDING_BLOCK && !st.isUpperStory) {
            pushFeed("BUILDING COLLAPSED!", isPositive = true)
        }

        if (!st.isUpperStory) {
            for (child in structures) {
                if (child.alive && child.parentId == st.id) {
                    destroyStructure(child, Vec3(0f, -0.5f, 0f), fromPlayer)
                }
            }
        }
    }

    private fun applySplashDamage(cx: Float, cy: Float, cz: Float, radius: Float, damage: Float, fromPlayer: Boolean) {
        for (st in structures) {
            if (!st.alive) continue
            val dx = st.x - cx
            val dz = st.z - cz
            val dist = sqrt(dx * dx + dz * dz)
            if (dist < radius) {
                val falloff = 1f - dist / radius
                st.hp -= (damage * falloff).toInt()
                st.damageTint = (1f - (st.hp.toFloat() / st.maxHp)).coerceIn(0f, 1f)
                if (st.hp <= 0) {
                    destroyStructure(st, Vec3(dx, 2f, dz).normalized(), fromPlayer)
                }
            }
        }
        val targets = enemies + player
        for (t in targets) {
            if (!t.alive) continue
            val dx = t.x - cx
            val dz = t.z - cz
            val dist = sqrt(dx * dx + dz * dz)
            if (dist < radius) {
                val falloff = 1f - dist / radius
                val dmg = (damage * 0.72f * falloff).toInt()
                if (dmg > 20) {
                    t.hp = max(0, t.hp - dmg)
                    t.hitFlash = 0.8f
                    if (t.hp <= 0 && t.alive) {
                        t.alive = false
                        t.turretBlownTilt = 22f
                        spawnExplosionParticles(t.x, t.y + 1.8f, t.z, scale = 1.9f)
                        if (t.isPlayer) {
                            isDefeat = true
                        } else {
                            pushFeed("${t.callsign} DESTROYED BY BLAST!", isCritical = true, isPositive = true)
                        }
                    }
                }
            }
        }
    }

    private fun hasLineOfSight(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Boolean {
        val steps = 14
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            val px = x1 + (x2 - x1) * t
            val py = y1 + (y2 - y1) * t
            val pz = z1 + (z2 - z1) * t
            if (py < sampleHeight(px, pz) + 0.25f) return false
            for (st in structures) {
                if (!st.alive || st.type == StructureType.PINE_TREE || st.type == StructureType.JERSEY_BARRIER || st.type == StructureType.CAMO_NET_HIDEOUT) continue
                if (abs(px - st.x) < st.halfX && abs(py - st.y) < st.halfY && abs(pz - st.z) < st.halfZ) {
                    return false
                }
            }
        }
        return true
    }

    private fun updateRangefinder() {
        val dir = Math3D.forwardFromYawPitch(player.turretYawDeg, player.gunPitchDeg)
        val ox = player.x + dir.x * 4.5f
        val oy = player.y + 2.25f + dir.y * 4.5f
        val oz = player.z + dir.z * 4.5f

        var bestDist = 180f
        var hitEnemy: CombatTank? = null
        var hitPoint = Vec3()

        for (step in 1..48) {
            val d = step * 3.8f
            val px = ox + dir.x * d
            val py = oy + dir.y * d
            val pz = oz + dir.z * d

            for (e in enemies) {
                if (!e.alive) continue
                if (abs(px - e.x) < 4.2f && abs(pz - e.z) < 4.2f && abs(py - (e.y + 1.6f)) < 2.3f) {
                    bestDist = d
                    hitEnemy = e
                    hitPoint = Vec3(px, py, pz)
                    break
                }
            }
            if (hitEnemy != null) break

            var hitSolid = false
            for (st in structures) {
                if (!st.alive) continue
                if (abs(px - st.x) < st.halfX && abs(py - st.y) < st.halfY && abs(pz - st.z) < st.halfZ) {
                    bestDist = d
                    hitSolid = true
                    break
                }
            }
            if (hitSolid || py <= sampleHeight(px, pz)) {
                bestDist = d
                break
            }
        }

        cachedRangeMeters = bestDist.toInt()
        if (hitEnemy != null) {
            cachedAimTargetName = hitEnemy.callsign
            cachedAimTargetHpRatio = hitEnemy.hp.toFloat() / hitEnemy.maxHp.coerceAtLeast(1)
            val hullRad = hitEnemy.hullYawDeg * Math3D.DEG_TO_RAD
            val fwd = Vec3(sin(hullRad), 0f, cos(hullRad))
            val hitVec = Vec3(hitPoint.x - hitEnemy.x, 0f, hitPoint.z - hitEnemy.z).normalized()
            val dotFwd = hitVec.dot(fwd)
            val armorMm = if (dotFwd > 0.55f) hitEnemy.frontArmorMm else hitEnemy.sideArmorMm
            val penMm = selectedShell.penetrationMm * player.penMultiplier
            cachedPenVerdict = when {
                penMm >= armorMm * 1.05f -> PenVerdict.PENETRATE
                penMm >= armorMm * 0.78f -> PenVerdict.MARGINAL
                else -> PenVerdict.RICOCHET
            }
        } else {
            cachedAimTargetName = null
            cachedAimTargetHpRatio = 0f
            cachedPenVerdict = PenVerdict.NONE
        }
    }

    private fun callArtilleryBarrage() {
        val dir = Math3D.forwardFromYawPitch(player.turretYawDeg, 0f)
        val targetEnemy = enemies.filter { it.alive }.minByOrNull { e ->
            val dx = e.x - player.x
            val dz = e.z - player.z
            dx * dx + dz * dz
        }
        val tx = targetEnemy?.x ?: (player.x + dir.x * cachedRangeMeters.coerceIn(25, 110))
        val tz = targetEnemy?.z ?: (player.z + dir.z * cachedRangeMeters.coerceIn(25, 110))
        for (i in 0 until 4) {
            val ox = tx + (Random.nextFloat() - 0.5f) * 14f
            val oz = tz + (Random.nextFloat() - 0.5f) * 14f
            val sy = sampleHeight(ox, oz) + 52f + i * 9f
            shells.add(
                BallisticShell(
                    ownerId = player.id,
                    fromPlayer = true,
                    shellType = ShellType.HE_FRAG,
                    penMultiplier = 1.45f,
                    x = ox, y = sy, z = oz,
                    prevX = ox, prevY = sy + 2f, prevZ = oz,
                    vx = (Random.nextFloat() - 0.5f) * 3f,
                    vy = -48f,
                    vz = (Random.nextFloat() - 0.5f) * 3f,
                    life = 3.0f,
                    bouncesLeft = 0
                )
            )
        }
        audio.playCannonFire()
        pushFeed("ARTILLERY BARRAGE INBOUND!", isCritical = true, isPositive = true)
    }

    private fun checkMissionOutcome() {
        val aliveEnemies = enemies.count { it.alive }
        val aliveObjStructures = structures.count { it.alive && it.isObjectiveTarget }
        if (gameMode == GameMode.SURVIVAL) {
            if (aliveEnemies == 0 && player.alive) {
                spawnNextSurvivalWave()
            }
            return
        }
        if (aliveEnemies == 0 && aliveObjStructures == 0 && player.alive) {
            isVictory = true
            audio.playVictory()
            pushFeed("ALL OBJECTIVES NEUTRALIZED — VICTORY!", isCritical = true, isPositive = true)
        }
    }

    private fun spawnNextSurvivalWave() {
        waveNumber++
        val heal = (player.maxHp * 0.25f).toInt()
        player.hp = min(player.maxHp, player.hp + heal)
        apfsdsAmmo += 8
        heatAmmo += 4
        heAmmo += 4
        if (waveNumber % 2 == 1 && repairCharges < 3) repairCharges++

        val count = (2 + waveNumber / 2).coerceAtMost(5)
        val archetypes = TankArchetype.entries
        val hpScale = (1f + (waveNumber - 1) * 0.14f) * difficulty.enemyHpMult
        for (i in 0 until count) {
            val angle = ((i.toFloat() / count) * 2f * kotlin.math.PI.toFloat()) + Random.nextFloat() * 0.5f
            val radius = 78f + Random.nextFloat() * 24f
            val sx = (sin(angle) * radius).coerceIn(-105f, 105f)
            val sz = (cos(angle) * radius).coerceIn(-105f, 105f)
            val sy = sampleHeight(sx, sz)
            val arch = archetypes[(waveNumber + i) % archetypes.size]
            val isBoss = waveNumber >= 3 && i == 0
            enemies.add(
                CombatTank(
                    id = "wave_${waveNumber}_$i",
                    callsign = if (isBoss) "W$waveNumber TITAN" else "W$waveNumber ${arch.name}",
                    isPlayer = false,
                    archetype = arch,
                    x = sx, y = sy, z = sz,
                    hullYawDeg = Math3D.yawDegFromDir(player.x - sx, player.z - sz),
                    turretYawDeg = Math3D.yawDegFromDir(player.x - sx, player.z - sz),
                    maxHp = ((if (isBoss) 1450 else 900) * hpScale).toInt(),
                    frontArmorMm = 480 + waveNumber * 20,
                    sideArmorMm = 210 + waveNumber * 10,
                    rearArmorMm = 120,
                    topSpeedMs = 12.5f,
                    hullTurnDegPerSec = 36f,
                    turretTurnDegPerSec = 36f,
                    reloadSec = (7.2f * difficulty.enemyReloadMult).coerceAtLeast(3.8f),
                    penMultiplier = 0.96f,
                    hasEra = waveNumber >= 2,
                    hasSlatCage = isBoss,
                    hasAps = isBoss,
                    apsMaxCooldown = 11f,
                    stealthFactor = 0f,
                    wedgeBonusSlopeDeg = 5f,
                    primaryRgb = floatArrayOf(0.42f, 0.38f, 0.30f),
                    secondaryRgb = floatArrayOf(0.28f, 0.25f, 0.20f),
                    accentRgb = floatArrayOf(0.16f, 0.16f, 0.17f)
                )
            )
        }
        pushFeed("WAVE $waveNumber INBOUND! (+$heal HP & AMMO)", isCritical = true, isPositive = true)
    }

    private fun updateDebris(dt: Float) {
        val it = debris.iterator()
        while (it.hasNext()) {
            val d = it.next()
            d.life -= dt
            if (d.life <= 0f) {
                it.remove()
                continue
            }
            d.vy -= 18.5f * dt
            d.x += d.vx * dt
            d.y += d.vy * dt
            d.z += d.vz * dt
            d.rotX += d.vRotX * dt
            d.rotY += d.vRotY * dt
            val gy = sampleHeight(d.x, d.z) + d.scaleY * 0.5f
            if (d.y < gy) {
                d.y = gy
                d.vy = abs(d.vy) * 0.34f
                d.vx *= 0.65f
                d.vz *= 0.65f
                d.vRotX *= 0.6f
                d.vRotY *= 0.6f
            }
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) {
                it.remove()
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.vx *= (1f - dt * 1.4f).coerceAtLeast(0.2f)
            p.vz *= (1f - dt * 1.4f).coerceAtLeast(0.2f)
            p.size += p.growthRate * dt
            p.alpha = (p.life / p.maxLife).coerceIn(0f, 1f) * 0.85f
        }
    }

    private fun spawnSmokeScreen(tank: CombatTank) {
        for (i in 0 until 18) {
            val angle = i * (360f / 18f) * Math3D.DEG_TO_RAD
            val dist = 3.5f + Random.nextFloat() * 4.5f
            spawnParticle(
                tank.x + sin(angle) * dist,
                tank.y + 1.5f + Random.nextFloat() * 1.8f,
                tank.z + cos(angle) * dist,
                sin(angle) * 2.5f,
                1.0f + Random.nextFloat() * 0.8f,
                cos(angle) * 2.5f,
                size = 2.6f, growth = 1.6f,
                r = 0.78f, g = 0.80f, b = 0.82f,
                alpha = 0.82f, life = 5.5f, isHot = false
            )
        }
    }

    private fun spawnExplosionParticles(x: Float, y: Float, z: Float, scale: Float, hotWhite: Boolean = false) {
        for (i in 0 until 14) {
            val isFire = i < 7
            val speed = (3f + Random.nextFloat() * 11f) * scale
            val theta = Random.nextFloat() * 6.28f
            val up = (2f + Random.nextFloat() * 9f) * scale
            spawnParticle(
                x, y, z,
                cos(theta) * speed, up, sin(theta) * speed,
                size = (if (isFire) 1.3f else 1.7f) * scale,
                growth = (if (isFire) 3.4f else 2.2f) * scale,
                r = if (hotWhite) 1.0f else if (isFire) 1.0f else 0.22f,
                g = if (hotWhite) 0.96f else if (isFire) 0.56f else 0.21f,
                b = if (hotWhite) 0.88f else if (isFire) 0.14f else 0.20f,
                alpha = 0.9f,
                life = if (isFire) 0.45f * scale else 1.6f * scale,
                isHot = isFire || hotWhite
            )
        }
    }

    private fun spawnSparks(x: Float, y: Float, z: Float, count: Int) {
        for (i in 0 until count) {
            val theta = Random.nextFloat() * 6.28f
            val sp = 6f + Random.nextFloat() * 14f
            spawnParticle(
                x, y, z,
                cos(theta) * sp, 3f + Random.nextFloat() * 9f, sin(theta) * sp,
                size = 0.35f, growth = 0.1f,
                r = 1.0f, g = 0.86f, b = 0.35f,
                alpha = 1.0f, life = 0.38f, isHot = true
            )
        }
    }

    private fun spawnDebrisBurst(
        x: Float, y: Float, z: Float,
        count: Int,
        rgb: FloatArray,
        power: Float,
        dirBias: Vec3 = Vec3(0f, 0.4f, 0f)
    ) {
        if (debris.size > 110) {
            repeat(min(count, debris.size)) { debris.removeAt(0) }
        }
        for (i in 0 until count) {
            val theta = Random.nextFloat() * 6.28f
            val p = power * (0.45f + Random.nextFloat() * 0.85f)
            val s = 0.45f + Random.nextFloat() * 0.9f
            debris.add(
                DebrisChunk(
                    x = x + (Random.nextFloat() - 0.5f) * 2.5f,
                    y = y + Random.nextFloat() * 1.8f,
                    z = z + (Random.nextFloat() - 0.5f) * 2.5f,
                    vx = cos(theta) * p + dirBias.x * power * 0.5f,
                    vy = 4f + Random.nextFloat() * p * 0.9f,
                    vz = sin(theta) * p + dirBias.z * power * 0.5f,
                    rotX = Random.nextFloat() * 360f,
                    rotY = Random.nextFloat() * 360f,
                    rotZ = Random.nextFloat() * 360f,
                    vRotX = (Random.nextFloat() - 0.5f) * 320f,
                    vRotY = (Random.nextFloat() - 0.5f) * 320f,
                    scaleX = s,
                    scaleY = s * (0.5f + Random.nextFloat() * 0.6f),
                    scaleZ = s * (0.6f + Random.nextFloat() * 0.7f),
                    rgb = floatArrayOf(
                        (rgb[0] * (0.75f + Random.nextFloat() * 0.35f)).coerceIn(0f, 1f),
                        (rgb[1] * (0.75f + Random.nextFloat() * 0.35f)).coerceIn(0f, 1f),
                        (rgb[2] * (0.75f + Random.nextFloat() * 0.35f)).coerceIn(0f, 1f)
                    ),
                    life = 11f + Random.nextFloat() * 6f,
                    maxLife = 17f
                )
            )
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        size: Float, growth: Float,
        r: Float, g: Float, b: Float,
        alpha: Float, life: Float, isHot: Boolean
    ) {
        if (particles.size > 150) particles.removeAt(0)
        particles.add(WorldParticle(x, y, z, vx, vy, vz, size, growth, r, g, b, alpha, life, life, isHot))
    }

    private fun addCrater(x: Float, y: Float, z: Float, radius: Float) {
        if (craters.size > 28) craters.removeAt(0)
        craters.add(BlastCrater(x, y, z, radius))
    }

    private fun structureColor(type: StructureType): FloatArray = when (type) {
        StructureType.BUILDING_BLOCK -> floatArrayOf(0.56f, 0.54f, 0.51f)
        StructureType.CONCRETE_BUNKER -> floatArrayOf(0.45f, 0.46f, 0.44f)
        StructureType.FUEL_SILO -> floatArrayOf(0.74f, 0.32f, 0.22f)
        StructureType.JERSEY_BARRIER -> floatArrayOf(0.62f, 0.62f, 0.60f)
        StructureType.WATCHTOWER -> floatArrayOf(0.42f, 0.38f, 0.33f)
        StructureType.PINE_TREE -> floatArrayOf(0.18f, 0.34f, 0.20f)
        StructureType.CAMO_NET_HIDEOUT -> floatArrayOf(0.24f, 0.36f, 0.22f)
    }

    private fun pushFeed(msg: String, isCritical: Boolean = false, isPositive: Boolean = true) {
        feed.addFirst(CombatFeedEntry(feedIdCounter++, msg, isCritical, isPositive))
        while (feed.size > 4) feed.removeLast()
    }

    fun exportHudSnapshot(projectedMarkers: List<ProjectedMarker> = emptyList()): HudTelemetrySnapshot = synchronized(worldLock) {
        val radarRange = 135f
        val pips = ArrayList<CompassPip>()
        for (e in enemies) {
            if (!e.alive) continue
            pips.add(CompassPip(Math3D.yawDegFromDir(e.x - player.x, e.z - player.z), isEnemy = true))
        }
        for (s in structures) {
            if (s.alive && s.isObjectiveTarget) {
                pips.add(CompassPip(Math3D.yawDegFromDir(s.x - player.x, s.z - player.z), isEnemy = false))
            }
        }

        HudTelemetrySnapshot(
            hp = player.hp,
            maxHp = player.maxHp,
            speedKph = (abs(player.speedMs) * 3.6f * 1.18f).toInt(),
            hullYawDeg = player.hullYawDeg,
            turretYawDeg = player.turretYawDeg,
            gunPitchDeg = player.gunPitchDeg,
            reloadProgress = if (player.reloadSec > 0f) (1f - player.reloadTimer / player.reloadSec).coerceIn(0f, 1f) else 1f,
            reloadRemainingSec = player.reloadTimer,
            selectedShell = selectedShell,
            apfsdsAmmo = apfsdsAmmo,
            heatAmmo = heatAmmo,
            heAmmo = heAmmo,
            opticsMode = opticsMode,
            hasAps = player.hasAps,
            apsReady = player.hasAps && player.apsTimer <= 0f,
            apsCooldownSec = player.apsTimer,
            smokeReady = player.smokeTimer <= 0f,
            smokeCooldownSec = player.smokeTimer,
            repairCharges = repairCharges,
            repairActiveProgress = if (repairTimerSec > 0f) (1f - repairTimerSec / repairDurationSec).coerceIn(0f, 1f) else 0f,
            rangeMeters = cachedRangeMeters,
            penVerdict = cachedPenVerdict,
            aimTargetName = cachedAimTargetName,
            aimTargetHpRatio = cachedAimTargetHpRatio,
            frontArmorIntegrity = player.frontIntegrity,
            leftArmorIntegrity = player.leftIntegrity,
            rightArmorIntegrity = player.rightIntegrity,
            rearArmorIntegrity = player.rearIntegrity,
            enemiesRemaining = enemies.count { it.alive },
            totalEnemies = enemies.size,
            objectiveStructuresRemaining = structures.count { it.alive && it.isObjectiveTarget },
            totalObjectiveStructures = totalObjectiveStructures,
            structuresDestroyed = structuresDestroyedCount,
            ricochetsDeflected = ricochetsDeflectedCount,
            shotsFired = shotsFiredCount,
            shotsHit = shotsHitCount,
            incomingWarning = incomingLaserWarning,
            lastHitRelAngleDeg = Math3D.normalizeAngleDeg(lastHitWorldBearingDeg - player.turretYawDeg),
            lastHitIndicatorAlpha = lastHitIndicatorAlpha,
            missionElapsedSec = elapsedSec.toInt(),
            isVictory = isVictory,
            isDefeat = isDefeat,
            damageFlashAlpha = damageFlashAlpha,
            feedEntries = feed.toList(),
            minimapEnemies = enemies.map {
                MinimapContact(
                    relX = ((it.x - player.x) / radarRange).coerceIn(-1f, 1f),
                    relZ = ((it.z - player.z) / radarRange).coerceIn(-1f, 1f),
                    isAlive = it.alive,
                    isObjective = true
                )
            },
            minimapStructures = structures.filter { it.alive && !it.isUpperStory && it.type != StructureType.PINE_TREE && it.type != StructureType.CAMO_NET_HIDEOUT }.map {
                MinimapContact(
                    relX = ((it.x - player.x) / radarRange).coerceIn(-1f, 1f),
                    relZ = ((it.z - player.z) / radarRange).coerceIn(-1f, 1f),
                    isAlive = true,
                    isObjective = it.isObjectiveTarget
                )
            },
            minimapHideouts = structures.filter { it.alive && it.type == StructureType.CAMO_NET_HIDEOUT }.map {
                MinimapContact(
                    relX = ((it.x - player.x) / radarRange).coerceIn(-1f, 1f),
                    relZ = ((it.z - player.z) / radarRange).coerceIn(-1f, 1f),
                    isAlive = true,
                    isObjective = false
                )
            },
            compassPips = pips,
            screenMarkers = projectedMarkers,
            waveNumber = waveNumber,
            totalKills = enemies.count { !it.alive },
            artilleryReady = artilleryCooldownTimer <= 0f,
            artilleryCooldownSec = artilleryCooldownTimer,
            gameMode = gameMode,
            difficulty = difficulty,
            isPlayerInCover = isPlayerInCover,
            isPlayerHidden = isPlayerHidden
        )
    }
}
