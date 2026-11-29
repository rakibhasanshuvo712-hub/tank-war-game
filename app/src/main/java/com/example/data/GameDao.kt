package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM commander_profile WHERE id = 1")
    fun observeProfile(): Flow<CommanderProfileEntity?>

    @Query("SELECT * FROM commander_profile WHERE id = 1")
    suspend fun getProfileOnce(): CommanderProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: CommanderProfileEntity)

    @Query("SELECT * FROM tank_loadouts")
    fun observeAllLoadouts(): Flow<List<TankLoadoutEntity>>

    @Query("SELECT * FROM tank_loadouts WHERE tankId = :tankId")
    suspend fun getLoadoutOnce(tankId: String): TankLoadoutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoadout(loadout: TankLoadoutEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLoadoutsIfAbsent(loadouts: List<TankLoadoutEntity>)

    @Query("SELECT * FROM mission_progress ORDER BY missionId ASC")
    fun observeMissionProgress(): Flow<List<MissionProgressEntity>>

    @Query("SELECT * FROM mission_progress WHERE missionId = :missionId")
    suspend fun getMissionProgressOnce(missionId: Int): MissionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMissionProgress(progress: MissionProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissionProgressIfAbsent(list: List<MissionProgressEntity>)
}
