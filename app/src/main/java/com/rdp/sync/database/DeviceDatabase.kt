package com.rdp.sync.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rdp.sync.data.Device
import com.rdp.sync.data.DeviceDao
import com.rdp.sync.data.SavedGateway
import com.rdp.sync.data.SavedGatewayDao
import com.rdp.sync.data.SavedCredential
import com.rdp.sync.data.SavedCredentialDao
import com.rdp.sync.data.SessionHistoryEntity
import com.rdp.sync.data.SessionHistoryDao

@Database(entities = [Device::class, SavedGateway::class, SavedCredential::class, SessionHistoryEntity::class], version = 10, exportSchema = false)
abstract class DeviceDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun savedGatewayDao(): SavedGatewayDao
    abstract fun savedCredentialDao(): SavedCredentialDao
    abstract fun sessionHistoryDao(): SessionHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: DeviceDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN rdpServerName TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN passwordFormat INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN clipboardSync INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE devices ADD COLUMN remoteAudio INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE devices ADD COLUMN adminMode INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS saved_gateways (
                        id TEXT PRIMARY KEY NOT NULL,
                        name TEXT NOT NULL,
                        hostname TEXT NOT NULL,
                        port INTEGER NOT NULL DEFAULT 443,
                        useSessionCredentials INTEGER NOT NULL DEFAULT 1,
                        username TEXT NOT NULL DEFAULT '',
                        password TEXT NOT NULL DEFAULT ''
                    )
                """.trimIndent())
                
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS saved_credentials (
                        id TEXT PRIMARY KEY NOT NULL,
                        label TEXT NOT NULL,
                        username TEXT NOT NULL,
                        password TEXT NOT NULL,
                        domain TEXT NOT NULL DEFAULT ''
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN orientationOverride TEXT NOT NULL DEFAULT 'GLOBAL'")
                db.execSQL("ALTER TABLE devices ADD COLUMN soundMode TEXT NOT NULL DEFAULT 'LOCAL'")
                db.execSQL("ALTER TABLE devices ADD COLUMN redirectMicrophone INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE devices ADD COLUMN redirectCamera INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE devices ADD COLUMN redirectLocation INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE devices ADD COLUMN redirectStorage INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE devices ADD COLUMN swapMouseButtons INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE devices ADD COLUMN desktopScaleFactor INTEGER NOT NULL DEFAULT 100")
                db.execSQL("ALTER TABLE devices ADD COLUMN gatewayId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE devices ADD COLUMN bypassGatewayForLocal INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE devices ADD COLUMN credentialId TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN resolutionMode TEXT NOT NULL DEFAULT 'PROFILE'")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN inputMode TEXT NOT NULL DEFAULT 'DIRECT_TOUCH'")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN launchMode TEXT NOT NULL DEFAULT 'DESKTOP'")
                db.execSQL("ALTER TABLE devices ADD COLUMN remoteAppProgram TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE devices ADD COLUMN remoteAppArgs TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE devices ADD COLUMN remoteAppWorkDir TEXT NOT NULL DEFAULT ''")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS session_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        deviceId INTEGER NOT NULL,
                        deviceName TEXT NOT NULL,
                        host TEXT NOT NULL,
                        startedAt INTEGER NOT NULL,
                        endedAt INTEGER NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        rxBytes INTEGER NOT NULL,
                        txBytes INTEGER NOT NULL,
                        disconnectReason TEXT NOT NULL DEFAULT 'USER_DISCONNECT'
                    )
                """.trimIndent())
            }
        }

        fun getDatabase(context: Context): DeviceDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DeviceDatabase::class.java,
                    "device_database"
                ).addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5,
                    MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9,
                    MIGRATION_9_10
                )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
