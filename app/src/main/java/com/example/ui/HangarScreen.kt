package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.Tank3DViewport
import com.example.engine.TankGLRenderer
import com.example.model.EffectiveTankStats
import com.example.model.ShellType
import com.example.model.TankCatalog
import com.example.ui.theme.FlirEmerald
import com.example.ui.theme.TacticalAmber

private enum class HangarTab(val label: String) {
    FLEET("MBT FLEET"),
    ARMOR("ARMOR"),
    CAMO("CAMO"),
    SYSTEMS("SYSTEMS"),
    AMMO("AMMO")
}

@Composable
fun HangarScreen(
    uiState: AppUiState,
    onSelectOrUnlockTank: (String) -> Unit,
    onEquipArmor: (String, String) -> Unit,
    onEquipCamo: (String, String) -> Unit,
    onEquipPowerpack: (String, String) -> Unit,
    onEquipFcs: (String, String) -> Unit,
    onUpdateAmmo: (String, Int, Int, Int) -> Unit,
    onDeployNext: () -> Unit,
    onClearBanner: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var inspectedTankId by remember(uiState.profile.selectedTankId) {
        mutableStateOf(uiState.profile.selectedTankId)
    }
    var selectedTab by remember { mutableStateOf(HangarTab.ARMOR) }

    val inspectedLoadout = uiState.loadouts[inspectedTankId]
    val inspectedStats = uiState.effectiveStatsFor(inspectedTankId)
    val isUnlocked = inspectedLoadout?.unlocked ?: false

    // Live 3D OpenGL ES 3.0 Turntable Renderer & Test Fire Audio
    val renderer = remember { TankGLRenderer(battleWorld = null) }
    val hangarAudio = remember { com.example.engine.CombatAudioEngine() }

    LaunchedEffect(uiState.profile.audioEnabled) {
        hangarAudio.enabled = uiState.profile.audioEnabled
    }

    LaunchedEffect(inspectedStats) {
        renderer.hangarStats = inspectedStats
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Upper Live 3D Turntable Showcase
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(295.dp)
        ) {
            Tank3DViewport(
                renderer = renderer,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("hangar_3d_viewport"),
                onTouchDrag = { dx, dy ->
                    renderer.hangarAutoSpin = false
                    renderer.hangarOrbitYawDeg = (renderer.hangarOrbitYawDeg - dx * 0.45f) % 360f
                    renderer.hangarOrbitPitchDeg = (renderer.hangarOrbitPitchDeg + dy * 0.25f).coerceIn(8f, 44f)
                }
            )

            // Subtle bottom fade into UI tray
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))
                    )
            )

            // Top Hangar Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("hangar_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column {
                        Text(
                            text = inspectedStats.spec.name.uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${inspectedStats.spec.nation} • ${inspectedStats.spec.gunLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber
                        )
                    }
                }
                Surface(
                    color = Color(0xCC131820),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "${uiState.profile.credits} CR",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Camera Inspection Presets + Live Test Fire Button
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    HangarCamPill("FRONT") {
                        renderer.hangarAutoSpin = false
                        renderer.hangarOrbitYawDeg = 22f
                        renderer.hangarOrbitPitchDeg = 16f
                    }
                    HangarCamPill("FLANK") {
                        renderer.hangarAutoSpin = false
                        renderer.hangarOrbitYawDeg = 96f
                        renderer.hangarOrbitPitchDeg = 15f
                    }
                    HangarCamPill("REAR") {
                        renderer.hangarAutoSpin = false
                        renderer.hangarOrbitYawDeg = 188f
                        renderer.hangarOrbitPitchDeg = 20f
                    }
                    HangarCamPill("SPIN") {
                        renderer.hangarAutoSpin = true
                    }
                }

                Surface(
                    color = Color(0xDDE5484D),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, TacticalAmber),
                    modifier = Modifier
                        .clickable {
                            renderer.hangarTestFireTrigger = System.nanoTime()
                            hangarAudio.playCannonFire()
                        }
                        .testTag("hangar_test_fire_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("TEST FIRE", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Compact Telemetry Stat Strip
        TankStatsBarStrip(stats = inspectedStats)

        // Feedback Banner
        uiState.statusBanner?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClearBanner() }
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Customization Category Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HangarTab.entries) { tab ->
                val active = tab == selectedTab
                Surface(
                    color = if (active) TacticalAmber else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .clickable { selectedTab = tab }
                        .testTag("hangar_tab_${tab.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Tab Body
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                HangarTab.FLEET -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(TankCatalog.tanks, key = { it.id }) { tank ->
                            val loadout = uiState.loadouts[tank.id]
                            val unlocked = loadout?.unlocked ?: tank.unlockedByDefault
                            val isActive = uiState.profile.selectedTankId == tank.id
                            val isInspected = inspectedTankId == tank.id

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isInspected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isInspected) 1.5.dp else 1.dp,
                                    color = if (isActive) FlirEmerald else if (isInspected) TacticalAmber else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        inspectedTankId = tank.id
                                        if (unlocked) onSelectOrUnlockTank(tank.id)
                                    }
                                    .testTag("fleet_tank_${tank.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(tank.name, style = MaterialTheme.typography.titleMedium)
                                            Spacer(Modifier.width(8.dp))
                                            BadgeTag(tank.nation, MaterialTheme.colorScheme.tertiary)
                                        }
                                        Text(
                                            "${tank.gunLabel} • ${tank.roleTag}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TacticalAmber
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            tank.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    if (isActive) {
                                        BadgeTag("ACTIVE", FlirEmerald)
                                    } else if (unlocked) {
                                        BadgeTag("SELECT", TacticalAmber)
                                    } else {
                                        Button(
                                            onClick = {
                                                inspectedTankId = tank.id
                                                onSelectOrUnlockTank(tank.id)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber)
                                        ) {
                                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("${tank.unlockCost}", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HangarTab.ARMOR -> {
                    val ownedSet = inspectedLoadout?.ownedArmorSet() ?: emptySet()
                    val equippedId = inspectedLoadout?.equippedArmorId ?: inspectedStats.armor.id
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(inspectedStats.spec.armorUpgrades, key = { it.id }) { upgrade ->
                            val owned = upgrade.id in ownedSet
                            val equipped = upgrade.id == equippedId
                            UpgradeOptionCard(
                                title = upgrade.name,
                                subtitle = upgrade.description,
                                statsLine = buildString {
                                    if (upgrade.frontArmorBonusMm > 0) append("+${upgrade.frontArmorBonusMm}mm Front  ")
                                    if (upgrade.sideArmorBonusMm > 0) append("+${upgrade.sideArmorBonusMm}mm Side  ")
                                    if (upgrade.hpBonus > 0) append("+${upgrade.hpBonus} HP  ")
                                    if (upgrade.hasApsSystem) append("APS ${upgrade.apsCooldownSec}s  ")
                                    if (upgrade.stealthFactor > 0f) append("IR STEALTH  ")
                                    if (isEmpty()) append("Factory Standard Protection")
                                },
                                cost = upgrade.cost,
                                owned = owned,
                                equipped = equipped,
                                enabled = isUnlocked,
                                testTag = "armor_upgrade_${upgrade.id}",
                                onClick = { onEquipArmor(inspectedTankId, upgrade.id) }
                            )
                        }
                    }
                }

                HangarTab.CAMO -> {
                    val ownedSet = inspectedLoadout?.ownedCamoSet() ?: emptySet()
                    val equippedId = inspectedLoadout?.equippedCamoId ?: "nato_carc"
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(TankCatalog.camos, key = { it.id }) { camo ->
                            val owned = camo.id in ownedSet
                            val equipped = camo.id == equippedId
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (equipped) FlirEmerald else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isUnlocked) { onEquipCamo(inspectedTankId, camo.id) }
                                    .testTag("camo_${camo.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(camo.previewHex))
                                                .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(camo.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "Applied live to 3D composite hull & turret",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    EquipBadge(equipped, owned, camo.cost)
                                }
                            }
                        }
                    }
                }

                HangarTab.SYSTEMS -> {
                    val ownedPp = inspectedLoadout?.ownedPowerpackSet() ?: emptySet()
                    val eqPp = inspectedLoadout?.equippedPowerpackId ?: "stock_engine"
                    val ownedFcs = inspectedLoadout?.ownedFcsSet() ?: emptySet()
                    val eqFcs = inspectedLoadout?.equippedFcsId ?: "stock_fcs"
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text("ENGINE & POWERPACK", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                        }
                        items(TankCatalog.powerpacks, key = { it.id }) { pp ->
                            UpgradeOptionCard(
                                title = pp.name,
                                subtitle = pp.description,
                                statsLine = if (pp.speedBonusKph > 0f) "+${pp.speedBonusKph.toInt()} kph Top Speed  +${pp.turnRateBonus.toInt()}°/s Traverse" else "Factory Baseline",
                                cost = pp.cost,
                                owned = pp.id in ownedPp,
                                equipped = pp.id == eqPp,
                                enabled = isUnlocked,
                                testTag = "powerpack_${pp.id}",
                                onClick = { onEquipPowerpack(inspectedTankId, pp.id) }
                            )
                        }
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text("FIRE CONTROL & OPTICS", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                        }
                        items(TankCatalog.fcsUpgrades, key = { it.id }) { fcs ->
                            UpgradeOptionCard(
                                title = fcs.name,
                                subtitle = fcs.description,
                                statsLine = if (fcs.reloadReductionSec > 0f) "-${fcs.reloadReductionSec}s Reload  •  6X Thermal FLIR" else "Laser Rangefinder + 6X FLIR",
                                cost = fcs.cost,
                                owned = fcs.id in ownedFcs,
                                equipped = fcs.id == eqFcs,
                                enabled = isUnlocked,
                                testTag = "fcs_${fcs.id}",
                                onClick = { onEquipFcs(inspectedTankId, fcs.id) }
                            )
                        }
                    }
                }

                HangarTab.AMMO -> {
                    val ap = inspectedLoadout?.apfsdsCount ?: 22
                    val heat = inspectedLoadout?.heatCount ?: 12
                    val he = inspectedLoadout?.heCount ?: 8
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            AmmoRackRow(
                                shell = ShellType.APFSDS,
                                count = ap,
                                enabled = isUnlocked,
                                onDelta = { d -> onUpdateAmmo(inspectedTankId, ap + d, heat, he) }
                            )
                        }
                        item {
                            AmmoRackRow(
                                shell = ShellType.HEAT_MP,
                                count = heat,
                                enabled = isUnlocked,
                                onDelta = { d -> onUpdateAmmo(inspectedTankId, ap, heat + d, he) }
                            )
                        }
                        item {
                            AmmoRackRow(
                                shell = ShellType.HE_FRAG,
                                count = he,
                                enabled = isUnlocked,
                                onDelta = { d -> onUpdateAmmo(inspectedTankId, ap, heat, he + d) }
                            )
                        }
                    }
                }
            }
        }

        // Bottom Deploy / Unlock Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isUnlocked) "VEHICLE READY" else "LOCKED MBT",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUnlocked) FlirEmerald else TacticalAmber
                    )
                    Text(
                        text = inspectedStats.spec.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (isUnlocked) {
                    Button(
                        onClick = {
                            onSelectOrUnlockTank(inspectedTankId)
                            onDeployNext()
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hangar_deploy_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalAmber,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("DEPLOY MBT", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = { onSelectOrUnlockTank(inspectedTankId) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hangar_unlock_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalAmber,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("UNLOCK (${inspectedStats.spec.unlockCost} CR)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun TankStatsBarStrip(stats: EffectiveTankStats) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatProgressItem("FRONT RHAe", "${stats.frontArmorMm}mm", (stats.frontArmorMm / 1050f).coerceIn(0f, 1f), Modifier.weight(1f))
        StatProgressItem("SIDE RHAe", "${stats.sideArmorMm}mm", (stats.sideArmorMm / 560f).coerceIn(0f, 1f), Modifier.weight(1f))
        StatProgressItem("HULL HP", "${stats.maxHp}", (stats.maxHp / 2300f).coerceIn(0f, 1f), Modifier.weight(1f))
        StatProgressItem("SPEED", "${stats.topSpeedKph.toInt()} kph", (stats.topSpeedKph / 85f).coerceIn(0f, 1f), Modifier.weight(1f))
    }
}

@Composable
private fun StatProgressItem(label: String, value: String, progress: Float, modifier: Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = TacticalAmber,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun UpgradeOptionCard(
    title: String,
    subtitle: String,
    statsLine: String,
    cost: Int,
    owned: Boolean,
    equipped: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (equipped) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (equipped) 1.5.dp else 1.dp,
            color = if (equipped) FlirEmerald else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(statsLine, style = MaterialTheme.typography.labelSmall, color = FlirEmerald)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(10.dp))
            EquipBadge(equipped, owned, cost)
        }
    }
}

@Composable
private fun EquipBadge(equipped: Boolean, owned: Boolean, cost: Int) {
    when {
        equipped -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Equipped", tint = FlirEmerald, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("MOUNTED", style = MaterialTheme.typography.labelSmall, color = FlirEmerald)
            }
        }
        owned -> BadgeTag("EQUIP", TacticalAmber)
        else -> BadgeTag("$cost CR", TacticalAmber)
    }
}

@Composable
private fun AmmoRackRow(
    shell: ShellType,
    count: Int,
    enabled: Boolean,
    onDelta: (Int) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(shell.fullName, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Vel ${shell.muzzleVelocityMs.toInt()} m/s • Pen ${shell.penetrationMm}mm • Struct ${shell.structuralDamage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalAmber
                )
                Spacer(Modifier.height(2.dp))
                Text(shell.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onDelta(-2) }, enabled = enabled) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease ${shell.shortName}")
                }
                Text("$count", style = MaterialTheme.typography.titleMedium, color = FlirEmerald)
                IconButton(onClick = { onDelta(2) }, enabled = enabled) {
                    Icon(Icons.Default.Add, contentDescription = "Increase ${shell.shortName}")
                }
            }
        }
    }
}

@Composable
private fun HangarCamPill(label: String, onClick: () -> Unit) {
    Surface(
        color = Color(0xCC0B0E12),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, Color(0x66FFFFFF)),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("hangar_cam_${label.lowercase()}")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
        )
    }
}
