package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyPalDao {
    @Query("SELECT * FROM study_materials ORDER BY updatedAt DESC LIMIT 1")
    fun getLatestMaterial(): Flow<StudyMaterialEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterial(material: StudyMaterialEntity): Long

    @Query("SELECT * FROM topic_patterns ORDER BY createdAt DESC LIMIT 1")
    fun getLatestTopicPattern(): Flow<TopicPatternEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopicPattern(pattern: TopicPatternEntity): Long

    @Query("SELECT * FROM topic_summaries WHERE languageCode = :languageCode ORDER BY createdAt DESC LIMIT 1")
    suspend fun getSummaryByLanguage(languageCode: String): TopicSummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummary(summary: TopicSummaryEntity): Long

    @Query("SELECT * FROM study_schedules ORDER BY createdAt DESC LIMIT 1")
    fun getLatestSchedule(): Flow<StudyScheduleEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: StudyScheduleEntity): Long

    @Query("SELECT * FROM user_settings WHERE id = 1")
    fun getUserSettings(): Flow<UserSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserSettings(settings: UserSettingsEntity)

    @Query("DELETE FROM study_materials")
    suspend fun clearMaterials()

    @Query("DELETE FROM topic_patterns")
    suspend fun clearPatterns()

    @Query("DELETE FROM topic_summaries")
    suspend fun clearSummaries()

    @Query("DELETE FROM study_schedules")
    suspend fun clearSchedules()
}
