package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StudyMaterialEntity::class,
        TopicPatternEntity::class,
        TopicSummaryEntity::class,
        StudyScheduleEntity::class,
        UserSettingsEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class StudyPalDatabase : RoomDatabase() {
    abstract fun studyPalDao(): StudyPalDao

    companion object {
        @Volatile
        private var INSTANCE: StudyPalDatabase? = null

        fun getDatabase(context: Context): StudyPalDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StudyPalDatabase::class.java,
                    "studypal_predict_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
