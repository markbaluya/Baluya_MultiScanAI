package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ScanRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MultiScanDatabase : RoomDatabase() {

    abstract fun scanHistoryDao(): ScanHistoryDao

    companion object {
        @Volatile
        private var instance: MultiScanDatabase? = null

        fun getInstance(context: Context): MultiScanDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MultiScanDatabase::class.java,
                    "multiscan_database"
                ).build().also { instance = it }
            }
        }
    }
}
