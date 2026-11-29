package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.model.CampaignCatalog
import com.example.model.CampaignMission
import com.example.ui.theme.FlirEmerald
import com.example.ui.theme.TacticalAmber

@Composable
fun CampaignScreen(
    uiState: AppUiState,
    onSelectMission: (Int) -> Unit,
    onBack: () -> Unit,
    onOpenHangar: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("campaign_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Command")
                    }
                    Column {
                        Text("SINGLE-PLAYER CAMPAIGN", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "6 Destructible Armored Theaters • Offline Ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        "${uiState.profile.credits} CR",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(CampaignCatalog.missions, key = { it.id }) { mission ->
                    val progress = uiState.missionProgress[mission.id]
                    val unlocked = progress?.unlocked ?: (mission.id <= 2)
                    val stars = progress?.bestStars ?: 0
                    val completed = progress?.completed ?: false
                    MissionTheaterCard(
                        mission = mission,
                        unlocked = unlocked,
                        completed = completed,
                        stars = stars,
                        onClick = { if (unlocked) onSelectMission(mission.id) }
                    )
                }
            }
        }

        TacticalBottomBar(
            currentTab = 1,
            onCommand = onBack,
            onCampaign = {},
            onHangar = onOpenHangar,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun MissionTheaterCard(
    mission: CampaignMission,
    unlocked: Boolean,
    completed: Boolean,
    stars: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (completed) FlirEmerald.copy(alpha = 0.55f)
            else if (unlocked) TacticalAmber.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (unlocked) 1f else 0.58f)
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("mission_card_${mission.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                Image(
                    painter = painterResource(id = mission.bannerRes),
                    contentDescription = "${mission.title} theater banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x550B0E12), Color(0xCC0B0E12))
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadgeTag("${mission.codeName} • ${mission.biome.label}", TacticalAmber)
                    BadgeTag(mission.difficultyLabel, if (mission.difficultyLabel == "APEX" || mission.difficultyLabel == "ELITE") MaterialTheme.colorScheme.error else FlirEmerald)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = mission.title.uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = mission.theater,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD0DBE6)
                        )
                    }

                    if (!unlocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked mission",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Row {
                            for (i in 1..3) {
                                Icon(
                                    imageVector = if (i <= stars) Icons.Default.Star else Icons.Outlined.StarBorder,
                                    contentDescription = null,
                                    tint = if (i <= stars) TacticalAmber else Color(0xAAFFFFFF),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mission.primaryObjective,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${mission.enemies.size} Hostile MBTs • ${mission.structures.size} Destructible Structures",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "+${mission.rewardCredits} CR",
                    style = MaterialTheme.typography.labelMedium,
                    color = TacticalAmber
                )
            }
        }
    }
}
