package com.example.data

import com.example.model.CampaignCatalog
import com.example.model.TankCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val dao: GameDao) {
    val profileFlow: Flow<CommanderProfileEntity> = dao.observeProfile().map {
        it ?: CommanderProfileEntity()
    }
    val loadoutsFlow: Flow<List<TankLoadoutEntity>> = dao.observeAllLoadouts()
    val missionsFlow: Flow<List<MissionProgressEntity>> = dao.observeMissionProgress()

    suspend fun ensureSeeded() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(CommanderProfileEntity())
        }
        val defaultLoadouts = TankCatalog.tanks.map { tank ->
            val defaultCamo = when (tank.id) {
                "m1a2_abrams" -> "desert_tan"
                "t90m_proryv" -> "russian_taiga"
                else -> "nato_carc"
            }
            val stockArmor = tank.armorUpgrades.first().id
            TankLoadoutEntity(
                tankId = tank.id,
                unlocked = tank.unlockedByDefault,
                equippedArmorId = stockArmor,
                ownedArmorIdsCsv = stockArmor,
                equippedCamoId = defaultCamo,
                ownedCamoIdsCsv = "nato_carc,desert_tan,russian_taiga",
                equippedPowerpackId = "stock_engine",
                ownedPowerpackIdsCsv = "stock_engine",
                equippedFcsId = "stock_fcs",
                ownedFcsIdsCsv = "stock_fcs",
                apfsdsCount = 22,
                heatCount = 12,
                heCount = 8
            )
        }
        dao.insertLoadoutsIfAbsent(defaultLoadouts)

        val defaultMissions = CampaignCatalog.missions.map { m ->
            MissionProgressEntity(
                missionId = m.id,
                unlocked = m.id <= 2 // First two theaters immediately playable; rest unlock sequentially
            )
        }
        dao.insertMissionProgressIfAbsent(defaultMissions)
    }

    suspend fun selectTank(tankId: String) {
        val loadout = dao.getLoadoutOnce(tankId) ?: return
        if (!loadout.unlocked) return
        val profile = dao.getProfileOnce() ?: CommanderProfileEntity()
        dao.upsertProfile(profile.copy(selectedTankId = tankId))
    }

    suspend fun unlockTank(tankId: String): Boolean {
        val spec = TankCatalog.getTank(tankId)
        val profile = dao.getProfileOnce() ?: CommanderProfileEntity()
        val loadout = dao.getLoadoutOnce(tankId) ?: return false
        if (loadout.unlocked) return true
        if (profile.credits < spec.unlockCost) return false
        dao.upsertProfile(profile.copy(credits = profile.credits - spec.unlockCost, selectedTankId = tankId))
        dao.upsertLoadout(loadout.copy(unlocked = true))
        return true
    }

    suspend fun purchaseOrEquipArmor(tankId: String, armorId: String): Boolean {
        val armor = TankCatalog.getArmor(tankId, armorId)
        val profile = dao.getProfileOnce() ?: CommanderProfileEntity()
        val loadout = dao.getLoadoutOnce(tankId) ?: return false
        val owned = loadout.ownedArmorSet()
        return if (armorId in owned) {
            dao.upsertLoadout(loadout.copy(equippedArmorId = armorId))
            true
        } else if (profile.credits >= armor.cost) {
            dao.upsertProfile(profile.copy(credits = profile.credits - armor.cost))
            val updatedOwned = (owned + armorId).joinToString(",")
            dao.upsertLoadout(loadout.copy(equippedArmorId = armorId, ownedArmorIdsCsv = updatedOwned))
            true
        } else {
            false
        }
    }

    suspend fun purchaseOrEquipCamo(tankId: String, camoId: String): Boolean {
        val camo = TankCatalog.getCamo(camoId)
        val profile = dao.getProfileOnce() ?: CommanderProfileEntity()
        val loadout = dao.getLoadoutOnce(tankId) ?: return false
        val owned = loadout.ownedCamoSet()
        return if (camoId in owned) {
            dao.upsertLoadout(loadout.copy(equippedCamoId = camoId))
            true
        } else if (profile.credits >= camo.cost) {
            dao.upsertProfile(profile.copy(credits = profile.credits - camo.cost))
            val updatedOwned = (owned + camoId).joinToString(",")
            dao.upsertLoadout(loadout.copy(equippedCamoId = camoId, ownedCamoIdsCsv = updatedOwned))
            true
        } else {
            false
        }
    }

    suspend fun purchaseOrEquipPowerpack(tankId: String, powerpackId: String): Boolean {
        val pp = TankCatalog.getPowerpack(powerpackId)
        val profile = dao.getProfileOnce() ?: CommanderProfileEntity()
        val loadout = dao.getLoadoutOnce(tankId) ?: return false
        val owned = loadout.ownedPowerpackSet()
        return if (powerpackId in owned) {
            dao.upsertLoadout(loadout.copy(equippedPowerpackId = powerpackId))
            true
        } else if (profile.credits >= pp.cost) {
            dao.upsertProfile(profile.copy(credits = profile.credits - pp.cost))
            val updatedOwned = (owned + powerpackId).joinToString(",")
            dao.upsertLoadout(loadout.copy(equippedPowerpackId = powerpackId, ownedPowerpackIdsCsv = updatedOwned))
            true
        } else {
            false
        }
    }

    suspend fun purchaseOrEquipFcs(tankId: String, fcsId: String): Boolean {
        val fcs = TankCatalog.getFcs(fcsId)
        val profile = dao.getProfileOnce() ?: CommanderProfileEntity()
        val loadout = dao.getLoadoutOnce(tankId) ?: return false
        val owned = loadout.ownedFcsSet()
        return if (fcsId in owned) {
            dao.upsertLoadout(loadout.copy(equippedFcsId = fcsId))
            true
        } else if (profile.credits >= fcs.cost) {
            dao.upsertProfile(profile.copy(credits = profile.credits - fcs.cost))
            val updatedOwned = (owned + fcsId).joinToString(",")
            dao.upsertLoadout(loadout.copy(equippedFcsId = fcsId, ownedFcsIdsCsv = updatedOwned))
            true
        } else {
            false
        }
    }

    suspend fun updateAmmoRack(tankId: String, apfsds: Int, heat: Int, he: Int) {
        val loadout = dao.getLoadoutOnce(tankId) ?: return
        dao.upsertLoadout(
            loadout.copy(
                apfsdsCount = apfsds.coerceIn(6, 36),
                heatCount = heat.coerceIn(2, 24),
                heCount = he.coerceIn(2, 20)
            )
        )
    }

    suspend fun setAudioEnabled(enabled: Boolean) {
        val profile = dao.getProfileOnce() ?: CommanderProfileEntity()
        dao.upsertProfile(profile.copy(audioEnabled = enabled))
    }

    suspend fun recordMissionResult(
        missionId: Int,
        victory: Boolean,
        stars: Int,
        durationSec: Int,
        kills: Int,
        structuresDestroyed: Int,
        creditsEarned: Int
    ) {
        val profile = dao.getProfileOnce() ?: CommanderProfileEntity()
        dao.upsertProfile(
            profile.copy(
                credits = profile.credits + creditsEarned,
                totalKills = profile.totalKills + kills,
                totalStructuresDestroyed = profile.totalStructuresDestroyed + structuresDestroyed
            )
        )
        if (victory) {
            val current = dao.getMissionProgressOnce(missionId) ?: MissionProgressEntity(missionId, true)
            val bestTime = if (current.bestTimeSec == 0) durationSec else minOf(current.bestTimeSec, durationSec)
            dao.upsertMissionProgress(
                current.copy(
                    unlocked = true,
                    completed = true,
                    bestStars = maxOf(current.bestStars, stars),
                    bestTimeSec = bestTime
                )
            )
            val nextMission = CampaignCatalog.missions.firstOrNull { it.id == missionId + 1 }
            if (nextMission != null) {
                val nextProg = dao.getMissionProgressOnce(nextMission.id)
                    ?: MissionProgressEntity(nextMission.id, true)
                dao.upsertMissionProgress(nextProg.copy(unlocked = true))
            }
        }
    }
}
