package com.example

import com.example.data.CommanderProfileEntity
import com.example.data.GameDao
import com.example.data.GameRepository
import com.example.data.MissionProgressEntity
import com.example.data.TankLoadoutEntity
import com.example.model.CampaignCatalog
import com.example.model.TankCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryGameDao : GameDao {
    private val profile = MutableStateFlow<CommanderProfileEntity?>(null)
    private val loadouts = MutableStateFlow<List<TankLoadoutEntity>>(emptyList())
    private val missions = MutableStateFlow<List<MissionProgressEntity>>(emptyList())

    override fun observeProfile(): Flow<CommanderProfileEntity?> = profile
    override suspend fun getProfileOnce(): CommanderProfileEntity? = profile.value
    override suspend fun upsertProfile(profile: CommanderProfileEntity) {
        this.profile.value = profile
    }

    override fun observeAllLoadouts(): Flow<List<TankLoadoutEntity>> = loadouts
    override suspend fun getLoadoutOnce(tankId: String): TankLoadoutEntity? =
        loadouts.value.firstOrNull { it.tankId == tankId }

    override suspend fun upsertLoadout(loadout: TankLoadoutEntity) {
        loadouts.value = loadouts.value.filterNot { it.tankId == loadout.tankId } + loadout
    }

    override suspend fun insertLoadoutsIfAbsent(loadouts: List<TankLoadoutEntity>) {
        val existing = this.loadouts.value.map { it.tankId }.toSet()
        this.loadouts.value = this.loadouts.value + loadouts.filter { it.tankId !in existing }
    }

    override fun observeMissionProgress(): Flow<List<MissionProgressEntity>> = missions
    override suspend fun getMissionProgressOnce(missionId: Int): MissionProgressEntity? =
        missions.value.firstOrNull { it.missionId == missionId }

    override suspend fun upsertMissionProgress(progress: MissionProgressEntity) {
        missions.value = (missions.value.filterNot { it.missionId == progress.missionId } + progress)
            .sortedBy { it.missionId }
    }

    override suspend fun insertMissionProgressIfAbsent(list: List<MissionProgressEntity>) {
        val existing = missions.value.map { it.missionId }.toSet()
        missions.value = (missions.value + list.filter { it.missionId !in existing })
            .sortedBy { it.missionId }
    }
}

class GameRepositoryTest {

    @Test
    fun `seeding unlocks Abrams Leopard 2A7V and T-90M with 4500 starting credits`() = runTest {
        val repo = GameRepository(InMemoryGameDao())
        repo.ensureSeeded()

        val profile = repo.profileFlow.first()
        assertEquals(4500, profile.credits)
        assertEquals("m1a2_abrams", profile.selectedTankId)

        val loadouts = repo.loadoutsFlow.first().associateBy { it.tankId }
        assertEquals(6, loadouts.size)
        assertTrue(loadouts["m1a2_abrams"]!!.unlocked)
        assertTrue(loadouts["leopard_2a7v"]!!.unlocked)
        assertTrue(loadouts["t90m_proryv"]!!.unlocked)
        assertFalse(loadouts["challenger_3"]!!.unlocked)
    }

    @Test
    fun `purchasing specialized armor deducts credits and activates APS and RHAe bonuses`() = runTest {
        val repo = GameRepository(InMemoryGameDao())
        repo.ensureSeeded()

        val ok = repo.purchaseOrEquipArmor("t90m_proryv", "t90_arena_m")
        assertTrue(ok)

        val profile = repo.profileFlow.first()
        assertEquals(4500 - 2150, profile.credits)

        val t90 = repo.loadoutsFlow.first().first { it.tankId == "t90m_proryv" }
        assertEquals("t90_arena_m", t90.equippedArmorId)

        val stats = TankCatalog.computeEffectiveStats(
            tankId = "t90m_proryv",
            armorId = t90.equippedArmorId,
            camoId = t90.equippedCamoId,
            powerpackId = t90.equippedPowerpackId,
            fcsId = t90.equippedFcsId,
            apfsdsCount = t90.apfsdsCount,
            heatCount = t90.heatCount,
            heCount = t90.heCount
        )
        assertTrue(stats.hasAps)
        assertTrue(stats.armor.hasEraBlocks)
        assertTrue(stats.armor.hasSlatCage)
        assertEquals(735 + 155, stats.frontArmorMm)
    }

    @Test
    fun `mission victory awards credits records stars and unlocks next campaign operation`() = runTest {
        val repo = GameRepository(InMemoryGameDao())
        repo.ensureSeeded()

        val initialMissions = repo.missionsFlow.first().associateBy { it.missionId }
        assertFalse(initialMissions[3]!!.unlocked)

        repo.recordMissionResult(
            missionId = 2,
            victory = true,
            stars = 3,
            durationSec = 110,
            kills = 4,
            structuresDestroyed = 6,
            creditsEarned = 1900
        )

        val updatedMissions = repo.missionsFlow.first().associateBy { it.missionId }
        assertTrue(updatedMissions[2]!!.completed)
        assertEquals(3, updatedMissions[2]!!.bestStars)
        assertTrue(updatedMissions[3]!!.unlocked)

        val profile = repo.profileFlow.first()
        assertEquals(4500 + 1900, profile.credits)
        assertEquals(4, profile.totalKills)
        assertEquals(6, profile.totalStructuresDestroyed)
    }

    @Test
    fun `proving grounds and all 6 campaign missions resolve cleanly`() {
        assertEquals(6, CampaignCatalog.missions.size)
        CampaignCatalog.missions.forEach { m ->
            assertEquals(m.id, CampaignCatalog.getMission(m.id).id)
            assertTrue(m.enemies.isNotEmpty())
            assertTrue(m.structures.isNotEmpty())
        }
        val sandbox = CampaignCatalog.getMission(99)
        assertEquals("Proving Grounds", sandbox.title)
    }
}
