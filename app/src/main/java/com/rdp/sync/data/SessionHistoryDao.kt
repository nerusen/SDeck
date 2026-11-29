package com.rdp.sync.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

 data class DeviceTrafficSummary(val totalRx: Long?, val totalTx: Long?)

@Dao
interface SessionHistoryDao {
    @Query("SELECT * FROM session_history WHERE deviceId = :deviceId ORDER BY startedAt DESC")
    fun observeHistoryForDevice(deviceId: Long): Flow<List<SessionHistoryEntity>>

    @Query("SELECT SUM(rxBytes) AS totalRx, SUM(txBytes) AS totalTx FROM session_history WHERE deviceId = :deviceId")
    fun observeTotalBytesForDevice(deviceId: Long): Flow<DeviceTrafficSummary?>

    @Insert
    suspend fun insert(entry: SessionHistoryEntity)

    @Query("DELETE FROM session_history WHERE deviceId = :deviceId")
    suspend fun clearForDevice(deviceId: Long)
}
