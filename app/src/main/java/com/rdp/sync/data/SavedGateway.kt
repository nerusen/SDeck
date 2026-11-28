package com.rdp.sync.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_gateways")
data class SavedGateway(
    @PrimaryKey val id: String,
    val name: String,
    val hostname: String,
    val port: Int = 443,
    val useSessionCredentials: Boolean = true,
    val username: String = "",
    val password: String = ""
)

@Dao
interface SavedGatewayDao {
    @Query("SELECT * FROM saved_gateways ORDER BY name ASC")
    fun getAllFlow(): Flow<List<SavedGateway>>
    
    @Query("SELECT * FROM saved_gateways ORDER BY name ASC")
    suspend fun getAll(): List<SavedGateway>
    
    @Query("SELECT * FROM saved_gateways WHERE id = :id")
    suspend fun getById(id: String): SavedGateway?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(gateway: SavedGateway)
    
    @Delete
    suspend fun delete(gateway: SavedGateway)
}
