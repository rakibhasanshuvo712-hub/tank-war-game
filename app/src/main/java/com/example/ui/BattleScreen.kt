package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.CombatAudioEngine
import com.example.engine.HudTelemetrySnapshot
import com.example.engine.OpticsMode
import com.example.engine.Tank3DViewport
import com.example.engine.TankGLRenderer
import com.example.engine.TankPhysicsWorld
import com.example.model.CampaignCatalog
import com.example.model.DifficultyMode
import com.example.model.GameMode
import com.example.model.ShellType
import com.example.model.TheaterBiome
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.FlirEmerald
import com.example.ui.theme.TacticalAmber

@Composable
fun BattleScreen(
    missionId: Int,
    gameMode: GameMode = GameMode.CAMPAIGN,
    difficulty: DifficultyMode = DifficultyMode.VETERAN,
    biome: TheaterBiome = TheaterBiome.DESERT_CANYON,
    sessionNonce: Long,
    uiState: AppUiState,
    onRecordOutcome: (missionId: Int, victory: Boolean, stars: Int, durationSec: Int, kills: Int, structuresDestroyed: Int, creditsEarned: Int) -> Unit,
    onNextMission: (Int) -> Unit,
    onRestartMission: (Int) -> Unit,
    onExitToHq: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val mission = remember(missionId, gameMode, biome) {
        when (gameMode) {
            GameMode.CAMPAIGN -> CampaignCatalog.getMission(missionId)
            GameMode.SURVIVAL -> CampaignCatalog.createSurvivalMission(biome)
            GameMode.BOSS_RUSH -> CampaignCatalog.createBossRushMission(biome)
        }
    }
    val playerStats = remember(missionId, sessionNonce) { uiState.effectiveStatsFor() }

    val audioEngine = remember(missionId, sessionNonce) {
        CombatAudioEngine(context).apply {
            enabled = uiState.profile.audioEnabled
            startBattleMusic(mission.biome)
        }
    }

    DisposableEffect(audioEngine) {
        onDispose {
            audioEngine.release()
        }
    }

    val hapticTrigger: (Int) -> Unit = remember(context) {
        { ms ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib?.vibrate(VibrationEffect.createOneShot(ms.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vib?.vibrate(ms.toLong())
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    val physicsWorld = remember(missionId, sessionNonce) {
        TankPhysicsWorld(
            mission = mission,
            playerStats = playerStats,
            audio = audioEngine,
            onHapticPulse = hapticTrigger,
            gameMode = gameMode,
            difficulty = difficulty
        )
    }

    var hud by remember(missionId, sessionNonce) {
        mutableStateOf(physicsWorld.exportHudSnapshot())
    }
    var paused by remember { mutableStateOf(false) }
    var outcomeRecorded by remember(missionId, sessionNonce) { mutableStateOf(false) }

    val renderer = remember(physicsWorld) {
        TankGLRenderer(
            battleWorld = physicsWorld,
            onHudFrame = { snapshot -> hud = snapshot }
        )
    }

    LaunchedEffect(hud.isVictory, hud.isDefeat) {
        if ((hud.isVictory || hud.isDefeat) && !outcomeRecorded) {
            outcomeRecorded = true
            val kills = hud.totalEnemies - hud.enemiesRemaining
            val hpRatio = hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)
            val stars = when {
                !hud.isVictory -> 0
                hpRatio >= 0.65f -> 3
                hpRatio >= 0.35f -> 2
                else -> 1
            }
            val earned = if (hud.isVictory) {
                ((mission.rewardCredits + hud.structuresDestroyed * 45 + hud.ricochetsDeflected * 35) * difficulty.creditMult).toInt()
            } else {
                ((hud.totalKills * 180 + hud.structuresDestroyed * 25 + (hud.waveNumber - 1) * 400) * difficulty.creditMult).toInt()
            }
            onRecordOutcome(mission.id, hud.isVictory, stars, hud.missionElapsedSec, kills, hud.structuresDestroyed, earned)
        }
    }

    BackHandler {
        if (!hud.isVictory && !hud.isDefeat) {
            paused = !paused
            physicsWorld.isPaused = paused
        } else {
            onExitToHq()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // 1. Full-Bleed OpenGL ES 3.0 3D Battlefield (drag anywhere to rotate turret & elevate gun)
        Tank3DViewport(
            renderer = renderer,
            modifier = Modifier
                .fillMaxSize()
                .testTag("battle_3d_viewport"),
            onTouchDrag = { dx, dy ->
                if (!paused && !hud.isVictory && !hud.isDefeat) {
                    physicsWorld.adjustAimDelta(dx, dy)
                }
            }
        )

        // 2. 3D-Projected Floating Target Brackets over Hostile MBTs & Objective Structures
        ProjectedTargetMarkersLayer(hud = hud)

        // 3. Red Armor-Breach Vignette Flash
        if (hud.damageFlashAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AlertCrimson.copy(alpha = hud.damageFlashAlpha * 0.32f))
            )
        }

        // 4. Center Ballistic Reticle, Directional Hit Chevron & Rangefinder
        BallisticReticleOverlay(hud = hud)

        // 5. Top Center Tactical Compass Tape
        TacticalCompassTape(
            hud = hud,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        )

        // 6. Top Left & Right HUD Strips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color(0xBB0B0E12),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = {
                                paused = true
                                physicsWorld.isPaused = true
                            },
                            modifier = Modifier
                                .size(if (isLandscape) 38.dp else 44.dp)
                                .testTag("battle_pause_button")
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause Battle", tint = Color.White)
                        }
                    }

                    Surface(
                        color = Color(0xBB0B0E12),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = {
                                val act = context as? Activity
                                act?.requestedOrientation = if (isLandscape) {
                                    ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                            },
                            modifier = Modifier.size(if (isLandscape) 38.dp else 44.dp)
                        ) {
                            Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate Screen", tint = TacticalAmber)
                        }
                    }

                    Surface(
                        color = Color(0xBB0B0E12),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text(
                                text = if (hud.gameMode == GameMode.SURVIVAL) {
                                    "WAVE ${hud.waveNumber} • KILLS: ${hud.totalKills}"
                                } else {
                                    "HOSTILES: ${hud.enemiesRemaining}/${hud.totalEnemies}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = AlertCrimson,
                                fontWeight = FontWeight.Bold
                            )
                            if (hud.totalObjectiveStructures > 0) {
                                Text(
                                    text = "TARGETS: ${hud.objectiveStructuresRemaining}/${hud.totalObjectiveStructures}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber
                                )
                            } else {
                                Text(
                                    text = "${hud.difficulty.label} • RAZED: ${hud.structuresDestroyed}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FlirEmerald
                                )
                            }
                        }
                    }
                }

                if (hud.isPlayerInCover) {
                    Surface(
                        color = if (hud.isPlayerHidden) FlirEmerald.copy(alpha = 0.85f) else TacticalAmber.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (hud.isPlayerHidden) "HIDDEN • CAMO COVER" else "COVER COMPROMISED (FIRING)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (hud.incomingWarning) {
                    Surface(
                        color = AlertCrimson.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "WARNING: LASER TARGET LOCK",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    hud.feedEntries.take(3).forEach { entry ->
                        Surface(
                            color = Color(0xAA0B0E12),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = entry.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    entry.isCritical && !entry.isPositive -> AlertCrimson
                                    entry.isCritical -> TacticalAmber
                                    entry.isPositive -> FlirEmerald
                                    else -> Color(0xFFD0DBE6)
                                },
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TacticalMinimapRadar(
                    hud = hud,
                    modifier = if (isLandscape) Modifier.size(82.dp) else Modifier
                )
                Surface(
                    color = Color(0xBB0B0E12),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = hud.opticsMode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hud.opticsMode == OpticsMode.FLIR_THERMAL) FlirEmerald else TacticalAmber,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // 7. Bottom Controls Deck (responsive for Landscape & Portrait)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = if (isLandscape) 16.dp else 14.dp, vertical = if (isLandscape) 8.dp else 12.dp)
        ) {
            // Left: Armor Schematic + Track Drive Joystick
            if (isLandscape) {
                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VirtualDriveJoystick(
                        onInputChanged = { throttle, steer ->
                            physicsWorld.inputThrottle = throttle
                            physicsWorld.inputSteer = steer
                        }
                    )
                    ArmorSchematicWidget(hud = hud)
                }
            } else {
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArmorSchematicWidget(hud = hud)
                    VirtualDriveJoystick(
                        onInputChanged = { throttle, steer ->
                            physicsWorld.inputThrottle = throttle
                            physicsWorld.inputSteer = steer
                        }
                    )
                }
            }

            // Center Bottom: Ballistic Shell Selector
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShellSelectChip(
                    shell = ShellType.APFSDS,
                    count = hud.apfsdsAmmo,
                    selected = hud.selectedShell == ShellType.APFSDS,
                    onClick = { physicsWorld.selectedShell = ShellType.APFSDS }
                )
                ShellSelectChip(
                    shell = ShellType.HEAT_MP,
                    count = hud.heatAmmo,
                    selected = hud.selectedShell == ShellType.HEAT_MP,
                    onClick = { physicsWorld.selectedShell = ShellType.HEAT_MP }
                )
                ShellSelectChip(
                    shell = ShellType.HE_FRAG,
                    count = hud.heAmmo,
                    selected = hud.selectedShell == ShellType.HE_FRAG,
                    onClick = { physicsWorld.selectedShell = ShellType.HE_FRAG }
                )
            }

            // Right: APS Status, Repair / Smoke / Optics / Coax MG, and Main Cannon FIRE Button
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (hud.hasAps) {
                    Surface(
                        color = Color(0xCC0B0E12),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (hud.apsReady) FlirEmerald else TacticalAmber)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = if (hud.apsReady) FlirEmerald else TacticalAmber, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (hud.apsReady) "APS READY" else "APS ${String.format("%.1f", hud.apsCooldownSec)}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hud.apsReady) FlirEmerald else TacticalAmber
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Artillery Barrage Strike
                    TacticalActionChip(
                        label = if (hud.artilleryReady) "ARTY" else "${hud.artilleryCooldownSec.toInt()}s",
                        icon = Icons.Default.Warning,
                        accent = if (hud.artilleryReady) AlertCrimson else Color.Gray,
                        testTag = "battle_artillery_button",
                        onClick = { physicsWorld.requestArtilleryStrike() }
                    )
                    // Field Repair Kit
                    val repairing = hud.repairActiveProgress > 0.01f
                    TacticalActionChip(
                        label = if (repairing) "${(hud.repairActiveProgress * 100).toInt()}%" else "FIX x${hud.repairCharges}",
                        icon = Icons.Default.Build,
                        accent = if (hud.repairCharges > 0 && hud.hp < hud.maxHp) FlirEmerald else Color.Gray,
                        testTag = "battle_repair_button",
                        onClick = { physicsWorld.requestFieldRepair() }
                    )
                    // Smoke Countermeasure
                    TacticalActionChip(
                        label = if (hud.smokeReady) "SMOKE" else "${hud.smokeCooldownSec.toInt()}s",
                        icon = Icons.Default.Cloud,
                        accent = if (hud.smokeReady) MaterialTheme.colorScheme.tertiary else Color.Gray,
                        testTag = "battle_smoke_button",
                        onClick = { physicsWorld.requestSmokeScreen() }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        TacticalActionChip(
                            label = hud.opticsMode.label,
                            icon = Icons.Default.RemoveRedEye,
                            accent = if (hud.opticsMode == OpticsMode.FLIR_THERMAL) FlirEmerald else TacticalAmber,
                            testTag = "battle_optics_button",
                            onClick = { physicsWorld.cycleOptics() }
                        )
                        TacticalActionChip(
                            label = "COAX MG",
                            icon = Icons.Default.FlashOn,
                            accent = TacticalAmber,
                            testTag = "battle_coax_button",
                            onClick = { physicsWorld.requestCoaxBurst() }
                        )
                    }

                    // Main 120mm / 125mm Cannon FIRE Button
                    val canFire = hud.reloadProgress >= 0.99f
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(if (canFire) AlertCrimson else Color(0xCC2A1A1A))
                            .border(2.5.dp, if (canFire) TacticalAmber else Color(0x88FFFFFF), CircleShape)
                            .clickable { physicsWorld.requestFire() }
                            .testTag("battle_fire_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.GpsFixed, contentDescription = "Fire Main Cannon", tint = Color.White, modifier = Modifier.size(26.dp))
                            Text(
                                text = if (canFire) "FIRE" else "${String.format("%.1f", hud.reloadRemainingSec)}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // 8. Pause Modal Overlay
        if (paused && !hud.isVictory && !hud.isDefeat) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB070A0E)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("OPERATION PAUSED", style = MaterialTheme.typography.headlineMedium, color = TacticalAmber)
                        Text(
                            "${mission.codeName}: ${mission.title}\nDrag screen to aim turret • Left joystick to drive • COAX MG strips enemy APS.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                paused = false
                                physicsWorld.isPaused = false
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_battle_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber)
                        ) {
                            Text("RESUME COMBAT", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { onRestartMission(mission.id) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restart_battle_button")
                        ) {
                            Text("RESTART OPERATION", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onExitToHq,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exit_hq_button")
                        ) {
                            Text("RETURN TO HQ", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 9. After-Action Report Modal
        if (hud.isVictory || hud.isDefeat) {
            AfterActionOverlay(
                missionId = mission.id,
                missionTitle = mission.title,
                rewardBase = mission.rewardCredits,
                hud = hud,
                onNextMission = {
                    val nextId = CampaignCatalog.missions.firstOrNull { it.id == mission.id + 1 }?.id
                    if (nextId != null) onNextMission(nextId) else onExitToHq()
                },
                onReplay = { onRestartMission(mission.id) },
                onExitToHq = onExitToHq
            )
        }
    }
}

@Composable
private fun ShellSelectChip(
    shell: ShellType,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) TacticalAmber.copy(alpha = 0.25f) else Color(0xBB0B0E12),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.2.dp, if (selected) TacticalAmber else Color(0x66FFFFFF)),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag("shell_${shell.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(shell.shortName, style = MaterialTheme.typography.labelSmall, color = if (selected) TacticalAmber else Color.White)
            Text("x$count", style = MaterialTheme.typography.labelSmall, color = if (count > 0) FlirEmerald else AlertCrimson)
        }
    }
}

@Composable
private fun TacticalActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0xCC0B0E12),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.2.dp, accent),
        modifier = Modifier
            .height(44.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
private fun AfterActionOverlay(
    missionId: Int,
    missionTitle: String,
    rewardBase: Int,
    hud: HudTelemetrySnapshot,
    onNextMission: () -> Unit,
    onReplay: () -> Unit,
    onExitToHq: () -> Unit
) {
    val kills = hud.totalEnemies - hud.enemiesRemaining
    val hpRatio = hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)
    val stars = when {
        !hud.isVictory -> 0
        hpRatio >= 0.65f -> 3
        hpRatio >= 0.35f -> 2
        else -> 1
    }
    val creditsEarned = if (hud.isVictory) {
        rewardBase + hud.structuresDestroyed * 45 + hud.ricochetsDeflected * 35
    } else {
        kills * 150 + hud.structuresDestroyed * 25
    }
    val accuracy = if (hud.shotsFired > 0) (hud.shotsHit * 100 / hud.shotsFired) else 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9070A0E)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, if (hud.isVictory) FlirEmerald else AlertCrimson),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (hud.isVictory) "MISSION ACCOMPLISHED" else "VEHICLE DESTROYED",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (hud.isVictory) FlirEmerald else AlertCrimson
                )
                Text(missionTitle.uppercase(), style = MaterialTheme.typography.labelLarge, color = TacticalAmber)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= stars) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = null,
                            tint = if (i <= stars) TacticalAmber else Color.Gray,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AarStatRow("HOSTILE MBTs DESTROYED", "$kills / ${hud.totalEnemies}")
                        AarStatRow("STRUCTURES DEMOLISHED", "${hud.structuresDestroyed}")
                        AarStatRow("RICOCHETS DEFLECTED", "${hud.ricochetsDeflected}")
                        AarStatRow("GUNNER ACCURACY", "$accuracy%")
                        AarStatRow("WAR CREDITS EARNED", "+$creditsEarned CR", valueColor = TacticalAmber)
                    }
                }

                if (hud.isVictory && missionId in 1 until CampaignCatalog.missions.size) {
                    Button(
                        onClick = onNextMission,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("aar_next_mission_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber)
                    ) {
                        Text("NEXT OPERATION", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReplay,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("aar_replay_button")
                    ) {
                        Text("REPLAY", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onExitToHq,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("aar_hq_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Text("HQ / ARMOR BAY", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun AarStatRow(label: String, value: String, valueColor: Color = Color.White) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = valueColor, fontWeight = FontWeight.Bold)
    }
}
