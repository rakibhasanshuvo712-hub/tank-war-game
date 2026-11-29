package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CampaignCatalog
import com.example.model.DifficultyMode
import com.example.model.GameMode
import com.example.model.TheaterBiome
import com.example.ui.theme.FlirEmerald
import com.example.ui.theme.TacticalAmber

@Composable
fun HomeScreen(
    uiState: AppUiState,
    onDeployMission: (Int) -> Unit,
    onOpenCampaign: () -> Unit,
    onOpenHangar: () -> Unit,
    onToggleAudio: (Boolean) -> Unit,
    onSelectMode: (GameMode) -> Unit = {},
    onSelectDifficulty: (DifficultyMode) -> Unit = {},
    onSelectBiome: (TheaterBiome) -> Unit = {}
) {
    val activeStats = uiState.effectiveStatsFor()
    val nextMissionId = uiState.nextRecommendedMissionId()
    val nextMission = CampaignCatalog.getMission(nextMissionId)
    val completedCount = uiState.missionProgress.values.count { it.completed }
    val totalMissions = CampaignCatalog.missions.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 92.dp)
        ) {
            // Cinematic Full-Bleed Battlefield Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_battlefield_1795886503125),
                    contentDescription = "Modern Abrams and Leopard 2 main battle tanks in urban combat",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xBB0B0E12),
                                    Color(0x330B0E12),
                                    Color(0xDD0B0E12),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )

                // Top Command Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xCC131820),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = "War Credits",
                                tint = TacticalAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${uiState.profile.credits} CR",
                                style = MaterialTheme.typography.labelMedium,
                                color = TacticalAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color(0xCC131820),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, FlirEmerald.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "OFFLINE 3D ENGINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = FlirEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        IconButton(
                            onClick = { onToggleAudio(!uiState.profile.audioEnabled) },
                            modifier = Modifier.testTag("toggle_audio_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.profile.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Toggle combat audio",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Title & Tagline overlay at lower-left
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalAmber,
                        letterSpacing = 2.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Destructible 3D theaters • Real-time sloped armor ballistics • 6 Modern MBTs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Primary Deploy Card (Mode & Difficulty + Launch)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.55f)),
                    tonalElevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "COMBAT MODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GameMode.entries.forEach { mode ->
                                val selected = uiState.selectedGameMode == mode
                                Surface(
                                    color = if (selected) TacticalAmber.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (selected) TacticalAmber else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectMode(mode) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) TacticalAmber else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = mode.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DIFFICULTY:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            DifficultyMode.entries.forEach { diff ->
                                val selected = uiState.selectedDifficulty == diff
                                Surface(
                                    color = if (selected) FlirEmerald.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, if (selected) FlirEmerald else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectDifficulty(diff) }
                                ) {
                                    Text(
                                        text = "${diff.label} ${diff.creditMult}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = if (selected) FlirEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        if (uiState.selectedGameMode != GameMode.CAMPAIGN) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TheaterBiome.entries.forEach { biome ->
                                    val selected = uiState.selectedBiome == biome
                                    Surface(
                                        color = if (selected) TacticalAmber.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, if (selected) TacticalAmber else MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onSelectBiome(biome) }
                                    ) {
                                        Text(
                                            text = biome.label.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = if (selected) TacticalAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (uiState.selectedGameMode) {
                                        GameMode.CAMPAIGN -> "NEXT OPERATION • ${nextMission.codeName}"
                                        GameMode.SURVIVAL -> "ENDLESS BLITZ • ${uiState.selectedBiome.label}"
                                        GameMode.BOSS_RUSH -> "TITAN HUNT • ${uiState.selectedBiome.label}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = when (uiState.selectedGameMode) {
                                        GameMode.CAMPAIGN -> nextMission.title.uppercase()
                                        GameMode.SURVIVAL -> "WAVE SURVIVAL"
                                        GameMode.BOSS_RUSH -> "PROTOTYPE BOSS RUSH"
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when (uiState.selectedGameMode) {
                                        GameMode.CAMPAIGN -> "${nextMission.theater} • ${nextMission.biome.label}"
                                        GameMode.SURVIVAL -> "Escalating armored waves • Resupply every wave"
                                        GameMode.BOSS_RUSH -> "3 Super-Heavy Boss MBTs with ERA + APS"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                val baseReward = when (uiState.selectedGameMode) {
                                    GameMode.CAMPAIGN -> nextMission.rewardCredits
                                    GameMode.SURVIVAL -> 1600
                                    GameMode.BOSS_RUSH -> 4200
                                }
                                Text(
                                    text = "+${(baseReward * uiState.selectedDifficulty.creditMult).toInt()} CR",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TacticalAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onDeployMission(nextMission.id) },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(50.dp)
                                    .testTag("deploy_mission_button"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TacticalAmber,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_deploy), style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onOpenCampaign,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("all_missions_button"),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("THEATERS", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Active MBT Readiness & Specialized Armor Bay Card
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenHangar() }
                        .testTag("active_mbt_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "COMBAT READY MBT • ${activeStats.spec.nation}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FlirEmerald
                                )
                                Text(
                                    text = activeStats.spec.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${activeStats.spec.gunLabel} • ${activeStats.armor.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = "Customize Tank",
                                        tint = TacticalAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("3D BAY", style = MaterialTheme.typography.labelLarge, color = TacticalAmber)
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TacticalStatPill(
                                icon = Icons.Default.Security,
                                label = "FRONT RHAe",
                                value = "${activeStats.frontArmorMm} mm",
                                modifier = Modifier.weight(1f)
                            )
                            TacticalStatPill(
                                icon = Icons.Default.GpsFixed,
                                label = "RELOAD",
                                value = "${String.format("%.1f", activeStats.reloadSec)}s",
                                modifier = Modifier.weight(1f)
                            )
                            TacticalStatPill(
                                icon = Icons.Default.Speed,
                                label = "TOP SPEED",
                                value = "${activeStats.topSpeedKph.toInt()} kph",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (activeStats.hasAps || activeStats.armor.hasEraBlocks) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (activeStats.armor.hasEraBlocks) {
                                    BadgeTag("REACTIVE ERA", FlirEmerald)
                                }
                                if (activeStats.armor.hasSlatCage) {
                                    BadgeTag("SLAT CAGE", MaterialTheme.colorScheme.tertiary)
                                }
                                if (activeStats.hasAps) {
                                    BadgeTag("HARD-KILL APS", TacticalAmber)
                                }
                            }
                        }
                    }
                }

                // Instant Proving Grounds Sandbox Test Range
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, FlirEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDeployMission(CampaignCatalog.provingGroundsMission.id) }
                        .testTag("proving_grounds_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DESTRUCTION SANDBOX • RANGE-00",
                                style = MaterialTheme.typography.labelSmall,
                                color = FlirEmerald
                            )
                            Text(
                                text = "PROVING GROUNDS TEST RANGE",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Test APFSDS/HEAT ballistics, collapse buildings & detonate silos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        BadgeTag("LAUNCH", FlirEmerald)
                    }
                }

                // Service Record Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RecordTile("CAMPAIGN", "$completedCount / $totalMissions OPS", Modifier.weight(1f))
                    RecordTile("MBTs DESTROYED", "${uiState.profile.totalKills}", Modifier.weight(1f))
                    RecordTile("STRUCTURES RAZED", "${uiState.profile.totalStructuresDestroyed}", Modifier.weight(1f))
                }
            }
        }

        // Bottom Tactical Command Navigation Bar (with navigationBarsPadding!)
        TacticalBottomBar(
            currentTab = 0,
            onCommand = {},
            onCampaign = onOpenCampaign,
            onHangar = onOpenHangar,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun TacticalStatPill(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BadgeTag(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun RecordTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = TacticalAmber)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun TacticalBottomBar(
    currentTab: Int,
    onCommand: () -> Unit,
    onCampaign: () -> Unit,
    onHangar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xF010151C),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomNavTab(
                label = stringResource(R.string.nav_command),
                icon = Icons.Default.MilitaryTech,
                selected = currentTab == 0,
                testTag = "nav_command_tab",
                onClick = onCommand,
                modifier = Modifier.weight(1f)
            )
            BottomNavTab(
                label = stringResource(R.string.nav_campaign),
                icon = Icons.Default.Public,
                selected = currentTab == 1,
                testTag = "nav_campaign_tab",
                onClick = onCampaign,
                modifier = Modifier.weight(1f)
            )
            BottomNavTab(
                label = stringResource(R.string.nav_hangar),
                icon = Icons.Default.Build,
                selected = currentTab == 2,
                testTag = "nav_hangar_tab",
                onClick = onHangar,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) TacticalAmber.copy(alpha = 0.16f) else Color.Transparent
    val tint = if (selected) TacticalAmber else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) TacticalAmber.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = tint, maxLines = 1)
    }
}
