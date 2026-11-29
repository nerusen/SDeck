package com.rdp.sync.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_credentials")
data class SavedCredential(
    @PrimaryKey val id: String,
    val label: String,
    val username: String,
    val password: String,
    @ColumnInfo(defaultValue = "''") val domain: String = ""
)

@Dao
interface SavedCredentialDao {
    @Query("SELECT * FROM saved_credentials ORDER BY label ASC")
    fun getAllFlow(): Flow<List<SavedCredential>>
    
    @Query("SELECT * FROM saved_credentials ORDER BY label ASC")
    suspend fun getAll(): List<SavedCredential>
    
    @Query("SELECT * FROM saved_credentials WHERE id = :id")
    suspend fun getById(id: String): SavedCredential?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(credential: SavedCredential)
    
    @Delete
    suspend fun delete(credential: SavedCredential)
}
