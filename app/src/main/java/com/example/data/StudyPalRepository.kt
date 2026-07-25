package com.example.data

import kotlinx.coroutines.flow.Flow

class StudyPalRepository(private val dao: StudyPalDao) {

    val latestMaterial: Flow<StudyMaterialEntity?> = dao.getLatestMaterial()
    val latestTopicPattern: Flow<TopicPatternEntity?> = dao.getLatestTopicPattern()
    val latestSchedule: Flow<StudyScheduleEntity?> = dao.getLatestSchedule()
    val userSettings: Flow<UserSettingsEntity?> = dao.getUserSettings()

    suspend fun saveMaterial(courseName: String, notesText: String, pastQuestionsText: String) {
        dao.insertMaterial(
            StudyMaterialEntity(
                courseName = courseName,
                lectureNotesText = notesText,
                pastQuestionsText = pastQuestionsText
            )
        )
    }

    suspend fun saveTopicPattern(courseName: String, totalPapers: Int, topicsJson: String) {
        dao.insertTopicPattern(
            TopicPatternEntity(
                courseName = courseName,
                totalPapersAnalyzed = totalPapers,
                topicsJson = topicsJson
            )
        )
    }

    suspend fun saveSummary(courseName: String, languageCode: String, summaryJson: String) {
        dao.insertSummary(
            TopicSummaryEntity(
                courseName = courseName,
                languageCode = languageCode,
                summariesJson = summaryJson
            )
        )
    }

    suspend fun getSummary(languageCode: String): TopicSummaryEntity? {
        return dao.getSummaryByLanguage(languageCode)
    }

    suspend fun saveSchedule(courseName: String, examDate: String, scheduleJson: String) {
        dao.insertSchedule(
            StudyScheduleEntity(
                courseName = courseName,
                examDate = examDate,
                scheduleJson = scheduleJson
            )
        )
    }

    suspend fun updateUserSettings(settings: UserSettingsEntity) {
        dao.insertUserSettings(settings)
    }

    suspend fun clearAllLocalData() {
        dao.clearMaterials()
        dao.clearPatterns()
        dao.clearSummaries()
        dao.clearSchedules()
    }
}
