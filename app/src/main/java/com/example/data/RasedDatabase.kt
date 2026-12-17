package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SourceEntity::class,
        AlertRuleEntity::class,
        AlertEventEntity::class,
        BusinessSummaryEntity::class,
        ChatMessageEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RasedDatabase : RoomDatabase() {
    abstract fun rasedDao(): RasedDao

    companion object {
        @Volatile
        private var instance: RasedDatabase? = null

        fun getInstance(context: Context): RasedDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RasedDatabase::class.java,
                    "rased_business_db",
                ).build().also { instance = it }
            }
        }
    }
}
