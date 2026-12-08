package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NearNestDao {
    @Query("SELECT * FROM houses ORDER BY createdAtMillis DESC")
    fun observeAllHouses(): Flow<List<HouseEntity>>

    @Query("SELECT * FROM houses WHERE id = :id LIMIT 1")
    fun observeHouseById(id: String): Flow<HouseEntity?>

    @Query("SELECT COUNT(*) FROM houses")
    suspend fun getHouseCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHouses(houses: List<HouseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHouse(house: HouseEntity)

    @Query("UPDATE houses SET isSavedOffline = :saved WHERE id = :id")
    suspend fun setHouseSavedOffline(id: String, saved: Boolean)

    @Query("DELETE FROM houses WHERE id = :id")
    suspend fun deleteHouseById(id: String)

    @Query("SELECT * FROM area_packs ORDER BY sortOrder ASC")
    fun observeAreaPacks(): Flow<List<AreaPackEntity>>

    @Query("SELECT COUNT(*) FROM area_packs")
    suspend fun getAreaPackCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAreaPacks(packs: List<AreaPackEntity>)

    @Query("UPDATE area_packs SET isDownloaded = :downloaded, lastUpdatedLabel = :updatedLabel WHERE id = :id")
    suspend fun updatePackDownloadState(id: String, downloaded: Boolean, updatedLabel: String)

    @Query("UPDATE area_packs SET lastUpdatedLabel = :updatedLabel WHERE id = :id")
    suspend fun touchPackUpdated(id: String, updatedLabel: String)
}
