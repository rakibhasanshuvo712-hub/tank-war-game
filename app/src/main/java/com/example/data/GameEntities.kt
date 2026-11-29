package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "commander_profile")
data class CommanderProfileEntity(
    @PrimaryKey val id: Int = 1,
    val credits: Int = 4500,
    val selectedTankId: String = "m1a2_abrams",
    val totalKills: Int = 0,
    val totalStructuresDestroyed: Int = 0,
    val audioEnabled: Boolean = true
)

@Entity(tableName = "tank_loadouts")
data class TankLoadoutEntity(
    @PrimaryKey val tankId: String,
    val unlocked: Boolean,
    val equippedArmorId: String,
    val ownedArmorIdsCsv: String,
    val equippedCamoId: String,
    val ownedCamoIdsCsv: String,
    val equippedPowerpackId: String,
    val ownedPowerpackIdsCsv: String,
    val equippedFcsId: String,
    val ownedFcsIdsCsv: String,
    val apfsdsCount: Int = 22,
    val heatCount: Int = 12,
    val heCount: Int = 8
) {
    fun ownedArmorSet(): Set<String> = ownedArmorIdsCsv.split(',').filter { it.isNotBlank() }.toSet()
    fun ownedCamoSet(): Set<String> = ownedCamoIdsCsv.split(',').filter { it.isNotBlank() }.toSet()
    fun ownedPowerpackSet(): Set<String> = ownedPowerpackIdsCsv.split(',').filter { it.isNotBlank() }.toSet()
    fun ownedFcsSet(): Set<String> = ownedFcsIdsCsv.split(',').filter { it.isNotBlank() }.toSet()
}

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
    @PrimaryKey val missionId: Int,
    val unlocked: Boolean,
    val completed: Boolean = false,
    val bestStars: Int = 0,
    val bestTimeSec: Int = 0
)
