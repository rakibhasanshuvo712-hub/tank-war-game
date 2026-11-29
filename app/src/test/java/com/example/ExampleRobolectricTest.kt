package com.example

import com.example.model.TankCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun `all six modern MBTs include specialized armor upgrade trees`() {
        assertEquals(6, TankCatalog.tanks.size)
        TankCatalog.tanks.forEach { tank ->
            assertTrue(
                "${tank.name} must have at least 4 armor packages (stock + 3 specialized)",
                tank.armorUpgrades.size >= 4
            )
            assertTrue(
                "${tank.name} must offer a hard-kill APS upgrade",
                tank.armorUpgrades.any { it.hasApsSystem }
            )
        }
    }
}
