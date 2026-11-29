package com.rdp.sync.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "session_history")
data class SessionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val deviceName: String,
    val host: String,
    val startedAt: Long,
    val endedAt: Long,
    val durationSeconds: Long,
    val rxBytes: Long,
    val txBytes: Long,
    @ColumnInfo(defaultValue = "'USER_DISCONNECT'") val disconnectReason: String = "USER_DISCONNECT"
)
