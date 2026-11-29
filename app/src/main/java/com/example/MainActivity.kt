package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.GameMode
import com.example.ui.AppScreen
import com.example.ui.BattleScreen
import com.example.ui.BriefingScreen
import com.example.ui.CampaignScreen
import com.example.ui.HangarScreen
import com.example.ui.HomeScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.IronVanguardTheme
import com.example.ui.theme.TacticalAmber

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            IronVanguardTheme {
                IronVanguardApp()
            }
        }
    }
}

@Composable
fun IronVanguardApp(viewModel: MainViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (!uiState.isReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = TacticalAmber)
        }
        return
    }

    when (val screen = uiState.screen) {
        AppScreen.Home -> {
            HomeScreen(
                uiState = uiState,
                onDeployMission = { id ->
                    when (uiState.selectedGameMode) {
                        GameMode.CAMPAIGN -> viewModel.navigateTo(AppScreen.Briefing(id))
                        GameMode.SURVIVAL -> viewModel.navigateTo(
                            AppScreen.Battle(
                                missionId = 900 + uiState.selectedBiome.ordinal,
                                gameMode = GameMode.SURVIVAL,
                                difficulty = uiState.selectedDifficulty,
                                biome = uiState.selectedBiome
                            )
                        )
                        GameMode.BOSS_RUSH -> viewModel.navigateTo(
                            AppScreen.Battle(
                                missionId = 950 + uiState.selectedBiome.ordinal,
                                gameMode = GameMode.BOSS_RUSH,
                                difficulty = uiState.selectedDifficulty,
                                biome = uiState.selectedBiome
                            )
                        )
                    }
                },
                onOpenCampaign = { viewModel.navigateTo(AppScreen.Campaign) },
                onOpenHangar = { viewModel.navigateTo(AppScreen.Hangar) },
                onToggleAudio = { enabled -> viewModel.toggleAudio(enabled) },
                onSelectMode = { mode -> viewModel.setGameMode(mode) },
                onSelectDifficulty = { diff -> viewModel.setDifficulty(diff) },
                onSelectBiome = { biome -> viewModel.setBiome(biome) }
            )
        }

        AppScreen.Campaign -> {
            CampaignScreen(
                uiState = uiState,
                onSelectMission = { id -> viewModel.navigateTo(AppScreen.Briefing(id)) },
                onBack = { viewModel.navigateTo(AppScreen.Home) },
                onOpenHangar = { viewModel.navigateTo(AppScreen.Hangar) }
            )
        }

        AppScreen.Hangar -> {
            HangarScreen(
                uiState = uiState,
                onSelectOrUnlockTank = { id -> viewModel.selectOrUnlockTank(id) },
                onEquipArmor = { tId, aId -> viewModel.equipOrBuyArmor(tId, aId) },
                onEquipCamo = { tId, cId -> viewModel.equipOrBuyCamo(tId, cId) },
                onEquipPowerpack = { tId, pId -> viewModel.equipOrBuyPowerpack(tId, pId) },
                onEquipFcs = { tId, fId -> viewModel.equipOrBuyFcs(tId, fId) },
                onUpdateAmmo = { tId, ap, heat, he -> viewModel.updateAmmo(tId, ap, heat, he) },
                onDeployNext = { viewModel.navigateTo(AppScreen.Briefing(uiState.nextRecommendedMissionId())) },
                onClearBanner = { viewModel.clearBanner() },
                onBack = { viewModel.navigateTo(AppScreen.Home) }
            )
        }

        is AppScreen.Briefing -> {
            BriefingScreen(
                missionId = screen.missionId,
                uiState = uiState,
                onLaunchBattle = { id ->
                    viewModel.navigateTo(
                        AppScreen.Battle(
                            missionId = id,
                            gameMode = GameMode.CAMPAIGN,
                            difficulty = uiState.selectedDifficulty
                        )
                    )
                },
                onOpenHangar = { viewModel.navigateTo(AppScreen.Hangar) },
                onBack = { viewModel.navigateTo(AppScreen.Campaign) }
            )
        }

        is AppScreen.Battle -> {
            BattleScreen(
                missionId = screen.missionId,
                gameMode = screen.gameMode,
                difficulty = screen.difficulty,
                biome = screen.biome,
                sessionNonce = screen.sessionNonce,
                uiState = uiState,
                onRecordOutcome = { mId, vic, stars, dur, kills, structs, credits ->
                    viewModel.recordBattleOutcome(mId, vic, stars, dur, kills, structs, credits)
                },
                onNextMission = { nextId -> viewModel.navigateTo(AppScreen.Briefing(nextId)) },
                onRestartMission = { mId ->
                    viewModel.navigateTo(
                        AppScreen.Battle(
                            missionId = mId,
                            gameMode = screen.gameMode,
                            difficulty = screen.difficulty,
                            biome = screen.biome,
                            sessionNonce = System.currentTimeMillis()
                        )
                    )
                },
                onExitToHq = { viewModel.navigateTo(AppScreen.Home) }
            )
        }
    }
}
