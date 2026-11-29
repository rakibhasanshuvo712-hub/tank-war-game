package com.example

import com.example.engine.BallisticShell
import com.example.engine.CombatAudioEngine
import com.example.engine.OpticsMode
import com.example.engine.TankPhysicsWorld
import com.example.model.CampaignCatalog
import com.example.model.ShellType
import com.example.model.StructureType
import com.example.model.TankCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TankPhysicsEngineTest {

    private fun createTestWorld(
        missionId: Int = 1,
        tankId: String = "m1a2_abrams",
        armorId: String = "abrams_trophy"
    ): TankPhysicsWorld {
        val mission = CampaignCatalog.getMission(missionId)
        val stats = TankCatalog.computeEffectiveStats(
            tankId = tankId,
            armorId = armorId,
            camoId = "desert_tan",
            powerpackId = "stock_engine",
            fcsId = "stock_fcs",
            apfsdsCount = 20,
            heatCount = 10,
            heCount = 10
        )
        val mutedAudio = CombatAudioEngine().apply { enabled = false }
        return TankPhysicsWorld(mission, stats, mutedAudio) {}
    }

    @Test
    fun `aim delta elevates gun up when dragging upward and turns right when dragging right`() {
        val world = createTestWorld()
        val initialYaw = world.desiredTurretYawOffset
        val initialPitch = world.desiredGunPitchDeg

        // Dragging UP has negative deltaY -> gun pitch increases
        world.adjustAimDelta(deltaX = 0f, deltaY = -40f)
        assertTrue(world.desiredGunPitchDeg > initialPitch)

        // Dragging RIGHT has positive deltaX -> turret yaw decreases (right in right-handed GL)
        world.adjustAimDelta(deltaX = 50f, deltaY = 0f)
        assertTrue(world.desiredTurretYawOffset < initialYaw)
    }

    @Test
    fun `firing main cannon consumes ammo applies recoil and spawns ballistic shell`() {
        val world = createTestWorld()
        val initialAmmo = world.apfsdsAmmo
        world.selectedShell = ShellType.APFSDS
        world.requestFire()
        world.step(0.016f)

        assertEquals(initialAmmo - 1, world.apfsdsAmmo)
        assertTrue(world.player.barrelRecoil > 0.5f)
        assertTrue(world.player.reloadTimer > 0f)
        assertTrue(world.shells.isNotEmpty())
        assertEquals(1, world.shotsFiredCount)
    }

    @Test
    fun `hard-kill APS intercepts incoming enemy shell and enters cooldown`() {
        val world = createTestWorld(tankId = "m1a2_abrams", armorId = "abrams_trophy")
        assertTrue(world.player.hasAps)
        assertEquals(0f, world.player.apsTimer, 0.001f)
        val hpBefore = world.player.hp

        // Spawn incoming enemy APFSDS 7 meters from player (inside APS bubble)
        world.shells.add(
            BallisticShell(
                ownerId = "enemy_0",
                fromPlayer = false,
                shellType = ShellType.APFSDS,
                penMultiplier = 1f,
                x = world.player.x,
                y = world.player.y + 1.6f,
                z = world.player.z - 6.0f,
                prevX = world.player.x,
                prevY = world.player.y + 1.6f,
                prevZ = world.player.z - 7.0f,
                vx = 0f,
                vy = 0f,
                vz = 90f
            )
        )
        world.step(0.02f)

        assertEquals(hpBefore, world.player.hp)
        assertTrue("APS should enter cooldown after intercept", world.player.apsTimer > 1f)
        assertTrue("Intercepted shell should be removed", world.shells.isEmpty())
    }

    @Test
    fun `destroying ground floor of building collapses upper story and spawns tumbling rubble`() {
        val world = createTestWorld(missionId = 2) // Urban ruins with 2-story buildings
        val groundFloor = world.structures.first { it.type == StructureType.BUILDING_BLOCK && !it.isUpperStory }
        val upperFloor = world.structures.first { it.parentId == groundFloor.id }
        assertTrue(groundFloor.alive && upperFloor.alive)

        // Fire heavy HE-FRAG directly into the ground floor
        groundFloor.hp = 100
        world.shells.add(
            BallisticShell(
                ownerId = "player",
                fromPlayer = true,
                shellType = ShellType.HE_FRAG,
                penMultiplier = 1f,
                x = groundFloor.x,
                y = groundFloor.y,
                z = groundFloor.z - groundFloor.halfZ - 0.1f,
                prevX = groundFloor.x,
                prevY = groundFloor.y,
                prevZ = groundFloor.z - groundFloor.halfZ - 1f,
                vx = 0f,
                vy = 0f,
                vz = 70f
            )
        )
        world.step(0.02f)

        assertFalse("Ground floor should be destroyed", groundFloor.alive)
        assertFalse("Upper story must collapse when ground floor falls", upperFloor.alive)
        assertTrue("Destruction must spawn 3D debris chunks", world.debris.size >= 10)
        assertTrue("Structures destroyed counter must increment", world.structuresDestroyedCount >= 2)
    }

    @Test
    fun `field repair kit restores damaged hull and armor integrity`() {
        val world = createTestWorld()
        world.player.hp = 600
        world.player.frontIntegrity = 0.4f
        world.requestFieldRepair()

        // Advance simulation through the 3.5s repair duration
        repeat(120) { world.step(0.035f) }

        assertTrue("Repair should heal tank HP", world.player.hp > 600)
        assertTrue("Repair should restore front armor integrity", world.player.frontIntegrity > 0.7f)
        assertEquals(1, world.repairCharges)
    }

    @Test
    fun `optics cycles cleanly through 1x 4x and 6x FLIR thermal`() {
        val world = createTestWorld()
        assertEquals(OpticsMode.THIRD_PERSON, world.opticsMode)
        world.cycleOptics()
        assertEquals(OpticsMode.GUNNER_ZOOM, world.opticsMode)
        world.cycleOptics()
        assertEquals(OpticsMode.FLIR_THERMAL, world.opticsMode)
        world.cycleOptics()
        assertEquals(OpticsMode.THIRD_PERSON, world.opticsMode)
    }
}
