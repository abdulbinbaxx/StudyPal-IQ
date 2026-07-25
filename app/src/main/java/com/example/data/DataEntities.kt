package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_materials")
data class StudyMaterialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseName: String,
    val lectureNotesText: String,
    val pastQuestionsText: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "topic_patterns")
data class TopicPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseName: String,
    val totalPapersAnalyzed: Int,
    val topicsJson: String, // Cached JSON string from Gemma 4
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "topic_summaries")
data class TopicSummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseName: String,
    val languageCode: String, // EN, HA, IG, YO
    val summariesJson: String, // Cached JSON string from Gemma 4
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_schedules")
data class StudyScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseName: String,
    val examDate: String,
    val scheduleJson: String, // Cached JSON string from Gemma 4
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val studentName: String = "Alex Student",
    val institution: String = "University",
    val department: String = "Computer Science",
    val level: String = "300 Level",
    val session: String = "2025/2026",
    val semester: String = "1st Semester",
    val targetCourse: String = "Biology 101",
    val daysUntilExam: Int = 14,
    val dailyGoalMins: Int = 45,
    val preferredLanguage: String = "EN",
    val onboarded: Boolean = false,
    val wifiOnlyDownload: Boolean = true,
    val timetableText: String = ""
)
