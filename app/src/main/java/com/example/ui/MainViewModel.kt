package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommanderProfileEntity
import com.example.data.GameDatabase
import com.example.data.GameRepository
import com.example.data.MissionProgressEntity
import com.example.data.TankLoadoutEntity
import com.example.model.CampaignCatalog
import com.example.model.DifficultyMode
import com.example.model.EffectiveTankStats
import com.example.model.GameMode
import com.example.model.TankCatalog
import com.example.model.TheaterBiome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Home : AppScreen
    data object Campaign : AppScreen
    data object Hangar : AppScreen
    data class Briefing(val missionId: Int) : AppScreen
    data class Battle(
        val missionId: Int,
        val gameMode: GameMode = GameMode.CAMPAIGN,
        val difficulty: DifficultyMode = DifficultyMode.VETERAN,
        val biome: TheaterBiome = TheaterBiome.DESERT_CANYON,
        val sessionNonce: Long = System.currentTimeMillis()
    ) : AppScreen
}

data class AppUiState(
    val isReady: Boolean = false,
    val screen: AppScreen = AppScreen.Home,
    val profile: CommanderProfileEntity = CommanderProfileEntity(),
    val loadouts: Map<String, TankLoadoutEntity> = emptyMap(),
    val missionProgress: Map<Int, MissionProgressEntity> = emptyMap(),
    val statusBanner: String? = null,
    val selectedGameMode: GameMode = GameMode.CAMPAIGN,
    val selectedDifficulty: DifficultyMode = DifficultyMode.VETERAN,
    val selectedBiome: TheaterBiome = TheaterBiome.DESERT_CANYON
) {
    fun effectiveStatsFor(tankId: String = profile.selectedTankId): EffectiveTankStats {
        val l = loadouts[tankId]
        val spec = TankCatalog.getTank(tankId)
        return TankCatalog.computeEffectiveStats(
            tankId = spec.id,
            armorId = l?.equippedArmorId ?: spec.armorUpgrades.first().id,
            camoId = l?.equippedCamoId ?: "nato_carc",
            powerpackId = l?.equippedPowerpackId ?: "stock_engine",
            fcsId = l?.equippedFcsId ?: "stock_fcs",
            apfsdsCount = l?.apfsdsCount ?: 22,
            heatCount = l?.heatCount ?: 12,
            heCount = l?.heCount ?: 8
        )
    }

    fun nextRecommendedMissionId(): Int {
        val next = CampaignCatalog.missions.firstOrNull { m ->
            val p = missionProgress[m.id]
            p?.unlocked == true && p.completed == false
        }
        return next?.id ?: CampaignCatalog.missions.first().id
    }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(GameDatabase.getInstance(application).gameDao())

    private val currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    private val statusBanner = MutableStateFlow<String?>(null)
    private val selectedMode = MutableStateFlow(GameMode.CAMPAIGN)
    private val selectedDifficulty = MutableStateFlow(DifficultyMode.VETERAN)
    private val selectedBiome = MutableStateFlow(TheaterBiome.DESERT_CANYON)

    val uiState: StateFlow<AppUiState> = combine(
        repository.profileFlow,
        repository.loadoutsFlow,
        repository.missionsFlow,
        currentScreen,
        statusBanner,
        selectedMode,
        selectedDifficulty,
        selectedBiome
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val profile = values[0] as CommanderProfileEntity
        @Suppress("UNCHECKED_CAST")
        val loadoutsList = values[1] as List<TankLoadoutEntity>
        @Suppress("UNCHECKED_CAST")
        val missionsList = values[2] as List<MissionProgressEntity>
        val screen = values[3] as AppScreen
        val banner = values[4] as String?
        val mode = values[5] as GameMode
        val diff = values[6] as DifficultyMode
        val biome = values[7] as TheaterBiome
        AppUiState(
            isReady = loadoutsList.isNotEmpty(),
            screen = screen,
            profile = profile,
            loadouts = loadoutsList.associateBy { it.tankId },
            missionProgress = missionsList.associateBy { it.missionId },
            statusBanner = banner,
            selectedGameMode = mode,
            selectedDifficulty = diff,
            selectedBiome = biome
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun navigateTo(screen: AppScreen) {
        statusBanner.value = null
        currentScreen.value = screen
    }

    fun clearBanner() {
        statusBanner.value = null
    }

    fun setGameMode(mode: GameMode) {
        selectedMode.value = mode
    }

    fun setDifficulty(difficulty: DifficultyMode) {
        selectedDifficulty.value = difficulty
    }

    fun setBiome(biome: TheaterBiome) {
        selectedBiome.value = biome
    }

    fun selectOrUnlockTank(tankId: String) {
        viewModelScope.launch {
            val loadout = uiState.value.loadouts[tankId]
            if (loadout?.unlocked == true) {
                repository.selectTank(tankId)
            } else {
                val ok = repository.unlockTank(tankId)
                statusBanner.value = if (ok) {
                    "${TankCatalog.getTank(tankId).name} acquired and deployed to Armor Bay."
                } else {
                    "Insufficient War Credits. Complete campaign operations to earn more credits."
                }
            }
        }
    }

    fun equipOrBuyArmor(tankId: String, armorId: String) {
        viewModelScope.launch {
            val ok = repository.purchaseOrEquipArmor(tankId, armorId)
            val armor = TankCatalog.getArmor(tankId, armorId)
            statusBanner.value = if (ok) {
                "Mounted ${armor.name}."
            } else {
                "Need ${armor.cost} CR to fabricate ${armor.shortTag}."
            }
        }
    }

    fun equipOrBuyCamo(tankId: String, camoId: String) {
        viewModelScope.launch {
            val ok = repository.purchaseOrEquipCamo(tankId, camoId)
            val camo = TankCatalog.getCamo(camoId)
            statusBanner.value = if (ok) {
                "Applied ${camo.name} livery."
            } else {
                "Need ${camo.cost} CR to unlock ${camo.name}."
            }
        }
    }

    fun equipOrBuyPowerpack(tankId: String, powerpackId: String) {
        viewModelScope.launch {
            val ok = repository.purchaseOrEquipPowerpack(tankId, powerpackId)
            val pp = TankCatalog.getPowerpack(powerpackId)
            statusBanner.value = if (ok) {
                "Installed ${pp.name}."
            } else {
                "Need ${pp.cost} CR to install ${pp.name}."
            }
        }
    }

    fun equipOrBuyFcs(tankId: String, fcsId: String) {
        viewModelScope.launch {
            val ok = repository.purchaseOrEquipFcs(tankId, fcsId)
            val fcs = TankCatalog.getFcs(fcsId)
            statusBanner.value = if (ok) {
                "Calibrated ${fcs.name}."
            } else {
                "Need ${fcs.cost} CR to install ${fcs.name}."
            }
        }
    }

    fun updateAmmo(tankId: String, apfsds: Int, heat: Int, he: Int) {
        viewModelScope.launch {
            repository.updateAmmoRack(tankId, apfsds, heat, he)
        }
    }

    fun toggleAudio(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAudioEnabled(enabled)
        }
    }

    fun recordBattleOutcome(
        missionId: Int,
        victory: Boolean,
        stars: Int,
        durationSec: Int,
        kills: Int,
        structuresDestroyed: Int,
        creditsEarned: Int
    ) {
        viewModelScope.launch {
            repository.recordMissionResult(
                missionId = missionId,
                victory = victory,
                stars = stars,
                durationSec = durationSec,
                kills = kills,
                structuresDestroyed = structuresDestroyed,
                creditsEarned = creditsEarned
            )
        }
    }
}
