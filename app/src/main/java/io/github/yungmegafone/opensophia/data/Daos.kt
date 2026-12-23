package io.github.yungmegafone.opensophia.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchDao {
    @Query("SELECT * FROM watches ORDER BY createdAt DESC")
    fun watches(): Flow<List<WatchEntity>>

    @Insert
    suspend fun insert(watch: WatchEntity): Long

    @Delete
    suspend fun delete(watch: WatchEntity)
}

@Dao
interface ObservationDao {
    @Upsert
    suspend fun upsert(observation: ObservationEntity)

    @Query("SELECT * FROM observations_log ORDER BY lastSeen DESC")
    suspend fun all(): List<ObservationEntity>

    @Query("DELETE FROM observations_log")
    suspend fun clear()
}
