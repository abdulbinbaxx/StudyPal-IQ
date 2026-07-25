package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.*
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class ProcessingStage {
    IDLE,
    READING_PAST_PAPERS,
    DETECTING_PATTERNS,
    GENERATING_SUMMARY,
    GENERATING_SCHEDULE,
    COMPLETED,
    ERROR
}

enum class TimerMode {
    FOCUS,
    BREAK
}

data class BreakGameState(
    val round: Int = 1,
    val totalRounds: Int = 5,
    val sequence: List<Int> = emptyList(),
    val userSteps: List<Int> = emptyList(),
    val showingSequence: Boolean = false,
    val activeTile: Int? = null,
    val roundCompleted: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: StudyPalRepository

    // App Navigation State
    private val _currentScreen = MutableStateFlow("onboarding") // onboarding, dashboard, upload, processing, topic_results, summary_detail, schedule, focus_timer, break_game, settings
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    private val _onboarded = MutableStateFlow(false)
    val onboarded: StateFlow<Boolean> = _onboarded.asStateFlow()

    // Student Profile State (collected during onboarding)
    private val _studentName = MutableStateFlow("Alex Student")
    val studentName: StateFlow<String> = _studentName.asStateFlow()

    private val _institution = MutableStateFlow("University")
    val institution: StateFlow<String> = _institution.asStateFlow()

    private val _department = MutableStateFlow("Computer Science")
    val department: StateFlow<String> = _department.asStateFlow()

    private val _level = MutableStateFlow("300 Level")
    val level: StateFlow<String> = _level.asStateFlow()

    private val _session = MutableStateFlow("2025/2026")
    val session: StateFlow<String> = _session.asStateFlow()

    private val _semester = MutableStateFlow("1st Semester")
    val semester: StateFlow<String> = _semester.asStateFlow()

    private val _dailyGoalMins = MutableStateFlow(45)
    val dailyGoalMins: StateFlow<Int> = _dailyGoalMins.asStateFlow()

    private val _daysUntilExam = MutableStateFlow(14)
    val daysUntilExam: StateFlow<Int> = _daysUntilExam.asStateFlow()

    // Language Preference (EN, HA, IG, YO)
    private val _selectedLanguage = MutableStateFlow("EN")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    // School Timetable text
    private val _timetableText = MutableStateFlow("")
    val timetableText: StateFlow<String> = _timetableText.asStateFlow()

    // Course state
    private val _activeCourseName = MutableStateFlow("Biology 101")
    val activeCourseName: StateFlow<String> = _activeCourseName.asStateFlow()

    // Analysis Stage
    private val _processingStage = MutableStateFlow(ProcessingStage.IDLE)
    val processingStage: StateFlow<ProcessingStage> = _processingStage.asStateFlow()

    private val _processingStatusText = MutableStateFlow("")
    val processingStatusText: StateFlow<String> = _processingStatusText.asStateFlow()

    // Analysis Outputs cached locally
    private val _topicPatternResult = MutableStateFlow<TopicPatternResult?>(null)
    val topicPatternResult: StateFlow<TopicPatternResult?> = _topicPatternResult.asStateFlow()

    private val _summaryResult = MutableStateFlow<TopicSummaryResult?>(null)
    val summaryResult: StateFlow<TopicSummaryResult?> = _summaryResult.asStateFlow()

    private val _scheduleResult = MutableStateFlow<ScheduleResult?>(null)
    val scheduleResult: StateFlow<ScheduleResult?> = _scheduleResult.asStateFlow()

    // Focus Timer State
    private val _focusMinutes = MutableStateFlow(45)
    val focusMinutes: StateFlow<Int> = _focusMinutes.asStateFlow()

    private val _breakMinutes = MutableStateFlow(5)
    val breakMinutes: StateFlow<Int> = _breakMinutes.asStateFlow()

    private val _secondsRemaining = MutableStateFlow(45 * 60)
    val secondsRemaining: StateFlow<Int> = _secondsRemaining.asStateFlow()

    private val _timerRunning = MutableStateFlow(false)
    val timerRunning: StateFlow<Boolean> = _timerRunning.asStateFlow()

    private val _timerMode = MutableStateFlow(TimerMode.FOCUS)
    val timerMode: StateFlow<TimerMode> = _timerMode.asStateFlow()

    private var timerJob: Job? = null

    // Break Memory Game State
    private val _breakGameState = MutableStateFlow(BreakGameState())
    val breakGameState: StateFlow<BreakGameState> = _breakGameState.asStateFlow()

    init {
        val dao = StudyPalDatabase.getDatabase(application).studyPalDao()
        repository = StudyPalRepository(dao)

        // Observe repository user settings
        viewModelScope.launch {
            repository.userSettings.collectLatest { settings ->
                if (settings != null) {
                    _selectedLanguage.value = settings.preferredLanguage
                    _onboarded.value = settings.onboarded
                    _studentName.value = settings.studentName
                    _institution.value = settings.institution
                    _department.value = settings.department
                    _level.value = settings.level
                    _session.value = settings.session
                    _semester.value = settings.semester
                    _activeCourseName.value = settings.targetCourse
                    _dailyGoalMins.value = settings.dailyGoalMins
                    _daysUntilExam.value = settings.daysUntilExam
                    _timetableText.value = settings.timetableText
                    if (!settings.onboarded) {
                        _currentScreen.value = "onboarding"
                    } else if (_currentScreen.value == "onboarding") {
                        _currentScreen.value = "dashboard"
                    }
                } else {
                    _onboarded.value = false
                    _currentScreen.value = "onboarding"
                }
            }
        }

        // Observe stored user materials from DB if previously uploaded by the user
        viewModelScope.launch {
            repository.latestMaterial.collectLatest { mat ->
                if (mat != null && (mat.lectureNotesText.isNotBlank() || mat.pastQuestionsText.isNotBlank())) {
                    val patterns = GemmaApiClient.getFallbackPatterns(mat.courseName, mat.pastQuestionsText, mat.lectureNotesText)
                    if (patterns.topics.isNotEmpty()) {
                        _topicPatternResult.value = patterns
                        _summaryResult.value = GemmaApiClient.getFallbackSummaries(mat.courseName, mat.lectureNotesText, mat.pastQuestionsText, patterns, _selectedLanguage.value)
                        _scheduleResult.value = GemmaApiClient.getFallbackSchedule(mat.courseName)
                    }
                }
            }
        }
    }

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
    }

    fun completeOnboarding(
        name: String,
        school: String,
        department: String,
        level: String,
        session: String,
        semester: String,
        daysUntilExam: Int,
        goalMins: Int,
        lang: String
    ) {
        val finalName = name.trim().ifBlank { "Alex Student" }
        val finalSchool = school.trim().ifBlank { "University" }
        val finalDept = department.trim().ifBlank { "Computer Science" }
        val finalLevel = level.trim().ifBlank { "300 Level" }
        val finalSession = session.trim().ifBlank { "2025/2026" }
        val finalSemester = semester.trim().ifBlank { "1st Semester" }
        val finalCourse = "$finalDept ($finalLevel, $finalSemester)"

        _studentName.value = finalName
        _institution.value = finalSchool
        _department.value = finalDept
        _level.value = finalLevel
        _session.value = finalSession
        _semester.value = finalSemester
        _activeCourseName.value = finalCourse
        _daysUntilExam.value = daysUntilExam.coerceAtLeast(1)
        _dailyGoalMins.value = goalMins
        _selectedLanguage.value = lang
        _focusMinutes.value = goalMins
        _secondsRemaining.value = goalMins * 60
        _onboarded.value = true

        viewModelScope.launch {
            repository.updateUserSettings(
                UserSettingsEntity(
                    studentName = finalName,
                    institution = finalSchool,
                    department = finalDept,
                    level = finalLevel,
                    session = finalSession,
                    semester = finalSemester,
                    targetCourse = finalCourse,
                    daysUntilExam = daysUntilExam.coerceAtLeast(1),
                    dailyGoalMins = goalMins,
                    preferredLanguage = lang,
                    onboarded = true
                )
            )

            val englishDefault = GemmaApiClient.getFallbackSummaries(finalCourse, lang = "EN")
            originalEnglishSummary = englishDefault
            val initialSummary = if (lang.uppercase() != "EN") {
                GemmaApiClient.translateSummary(englishDefault, lang)
            } else {
                englishDefault
            }
            _topicPatternResult.value = GemmaApiClient.getFallbackPatterns(finalCourse)
            _summaryResult.value = initialSummary
            _scheduleResult.value = GemmaApiClient.getFallbackSchedule(finalCourse)
        }
        _currentScreen.value = "dashboard"
    }

    fun updateDaysUntilExam(days: Int) {
        val safeDays = days.coerceAtLeast(1)
        _daysUntilExam.value = safeDays
        viewModelScope.launch {
            repository.updateUserSettings(
                UserSettingsEntity(
                    studentName = _studentName.value,
                    institution = _institution.value,
                    department = _department.value,
                    level = _level.value,
                    session = _session.value,
                    semester = _semester.value,
                    targetCourse = _activeCourseName.value,
                    daysUntilExam = safeDays,
                    dailyGoalMins = _dailyGoalMins.value,
                    preferredLanguage = _selectedLanguage.value,
                    onboarded = true
                )
            )
        }
    }

    private var originalEnglishSummary: TopicSummaryResult? = null

    fun setLanguage(langCode: String) {
        val oldLang = _selectedLanguage.value
        _selectedLanguage.value = langCode
        viewModelScope.launch {
            repository.updateUserSettings(
                UserSettingsEntity(
                    studentName = _studentName.value,
                    institution = _institution.value,
                    department = _department.value,
                    level = _level.value,
                    session = _session.value,
                    semester = _semester.value,
                    targetCourse = _activeCourseName.value,
                    dailyGoalMins = _dailyGoalMins.value,
                    preferredLanguage = langCode,
                    onboarded = true
                )
            )
            // Fetch cached or translate via Gemma 4 API
            val sourceSummary = originalEnglishSummary ?: _summaryResult.value
            if (sourceSummary != null && oldLang != langCode) {
                _processingStatusText.value = "Translating summary to $langCode..."
                val translated = GemmaApiClient.translateSummary(sourceSummary, langCode)
                withContext(Dispatchers.Main) {
                    _summaryResult.value = translated
                }
                repository.saveSummary(translated.courseName, langCode, translated.summaries.toString())
            }
        }
    }

    // Trigger Pattern Analysis pipeline
    fun analyzeMaterials(courseName: String, notesText: String, pastQuestionsText: String) {
        val safeCourseName = courseName.ifBlank { "Biology 101" }
        _activeCourseName.value = safeCourseName
        _currentScreen.value = "processing"

        // Cap input text to prevent OutOfMemory or huge payload issues
        val safeNotes = notesText.take(20000)
        val safePastQuestions = pastQuestionsText.take(20000)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Step 1: Reading past papers & lecture notes
                withContext(Dispatchers.Main) {
                    _processingStage.value = ProcessingStage.READING_PAST_PAPERS
                    _processingStatusText.value = "Cross-referencing lecture notes with past questions for $safeCourseName..."
                }
                delay(800)

                // Step 2: Detecting patterns with Gemma 4
                withContext(Dispatchers.Main) {
                    _processingStage.value = ProcessingStage.DETECTING_PATTERNS
                    _processingStatusText.value = "Identifying topics in lecture notes that appear in past questions..."
                }

                val patterns = try {
                    if (GemmaApiClient.isConfigured) {
                        GemmaApiClient.analyzeExamPatterns(safeCourseName, safePastQuestions, safeNotes)
                    } else {
                        GemmaApiClient.getFallbackPatterns(safeCourseName, safePastQuestions, safeNotes)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    GemmaApiClient.getFallbackPatterns(safeCourseName, safePastQuestions, safeNotes)
                }

                withContext(Dispatchers.Main) {
                    _topicPatternResult.value = patterns
                }
                try {
                    repository.saveTopicPattern(safeCourseName, patterns.totalPapersAnalyzed, patterns.topics.toString())
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(800)

                // Step 3: Generating summary with Gemma 4
                withContext(Dispatchers.Main) {
                    _processingStage.value = ProcessingStage.GENERATING_SUMMARY
                    _processingStatusText.value = "Creating comprehensive study summary from uploaded lecture notes..."
                }

                val rawSummaries = try {
                    if (GemmaApiClient.isConfigured) {
                        GemmaApiClient.generateSummaries(safeCourseName, safeNotes, safePastQuestions, patterns)
                    } else {
                        GemmaApiClient.getFallbackSummaries(safeCourseName, safeNotes, safePastQuestions, patterns, "EN")
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    GemmaApiClient.getFallbackSummaries(safeCourseName, safeNotes, safePastQuestions, patterns, "EN")
                }

                originalEnglishSummary = rawSummaries

                val finalSummaries = if (_selectedLanguage.value.uppercase() != "EN") {
                    GemmaApiClient.translateSummary(rawSummaries, _selectedLanguage.value)
                } else {
                    rawSummaries
                }

                withContext(Dispatchers.Main) {
                    _summaryResult.value = finalSummaries
                }
                try {
                    repository.saveSummary(safeCourseName, _selectedLanguage.value, finalSummaries.summaries.toString())
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(800)

                // Step 4: Generating schedule with Gemma 4
                withContext(Dispatchers.Main) {
                    _processingStage.value = ProcessingStage.GENERATING_SCHEDULE
                    _processingStatusText.value = "Optimizing adaptive study timeline around school timetable..."
                }

                val schedule = try {
                    if (GemmaApiClient.isConfigured) {
                        GemmaApiClient.generateSchedule(safeCourseName, patterns, "2026-08-01", "2026-07-24", _timetableText.value)
                    } else {
                        GemmaApiClient.getFallbackSchedule(safeCourseName, _timetableText.value, patterns)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    GemmaApiClient.getFallbackSchedule(safeCourseName, _timetableText.value, patterns)
                }

                withContext(Dispatchers.Main) {
                    _scheduleResult.value = schedule
                }
                try {
                    repository.saveSchedule(safeCourseName, "2026-08-01", schedule.schedule.toString())
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                withContext(Dispatchers.Main) {
                    _processingStage.value = ProcessingStage.COMPLETED
                    _currentScreen.value = "topic_results"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Ultimate catch block to prevent any crash
                val fallbackPatterns = GemmaApiClient.getFallbackPatterns(safeCourseName, safePastQuestions, safeNotes)
                val fallbackSummaries = GemmaApiClient.getFallbackSummaries(safeCourseName, safeNotes, safePastQuestions, fallbackPatterns, _selectedLanguage.value)
                val fallbackSchedule = GemmaApiClient.getFallbackSchedule(safeCourseName, _timetableText.value, fallbackPatterns)

                withContext(Dispatchers.Main) {
                    _topicPatternResult.value = fallbackPatterns
                    _summaryResult.value = fallbackSummaries
                    _scheduleResult.value = fallbackSchedule
                    _processingStage.value = ProcessingStage.COMPLETED
                    _currentScreen.value = "topic_results"
                }
            }
        }
    }

    fun updateTimetableAndGenerateSchedule(timetable: String) {
        val trimmed = timetable.trim()
        _timetableText.value = trimmed
        viewModelScope.launch {
            repository.updateUserSettings(
                UserSettingsEntity(
                    studentName = _studentName.value,
                    institution = _institution.value,
                    department = _department.value,
                    level = _level.value,
                    session = _session.value,
                    semester = _semester.value,
                    targetCourse = _activeCourseName.value,
                    daysUntilExam = _daysUntilExam.value,
                    dailyGoalMins = _dailyGoalMins.value,
                    preferredLanguage = _selectedLanguage.value,
                    onboarded = _onboarded.value,
                    timetableText = trimmed
                )
            )

            val currentPatterns = _topicPatternResult.value ?: GemmaApiClient.getFallbackPatterns(_activeCourseName.value)
            val schedule = if (GemmaApiClient.isConfigured) {
                GemmaApiClient.generateSchedule(_activeCourseName.value, currentPatterns, "2026-08-01", "2026-07-24", trimmed)
            } else {
                GemmaApiClient.getFallbackSchedule(_activeCourseName.value, trimmed, currentPatterns)
            }
            _scheduleResult.value = schedule
            repository.saveSchedule(_activeCourseName.value, "2026-08-01", schedule.schedule.toString())
        }
    }

    fun cancelAnalysis() {
        _processingStage.value = ProcessingStage.IDLE
        _currentScreen.value = "upload"
    }

    // Timer logic
    fun startFocusSession() {
        if (_timerRunning.value) return
        _timerRunning.value = true
        timerJob = viewModelScope.launch {
            while (_secondsRemaining.value > 0 && _timerRunning.value) {
                delay(1000)
                _secondsRemaining.value -= 1
            }
            if (_secondsRemaining.value == 0) {
                _timerRunning.value = false
                if (_timerMode.value == TimerMode.FOCUS) {
                    // Switch to break and automatically open Brain Break game!
                    _timerMode.value = TimerMode.BREAK
                    _secondsRemaining.value = _breakMinutes.value * 60
                    startBreakGame()
                    _currentScreen.value = "break_game"
                } else {
                    _timerMode.value = TimerMode.FOCUS
                    _secondsRemaining.value = _focusMinutes.value * 60
                    _currentScreen.value = "focus_timer"
                }
            }
        }
    }

    fun pauseFocusSession() {
        _timerRunning.value = false
        timerJob?.cancel()
    }

    fun setSessionDurations(focusMins: Int, breakMins: Int) {
        _focusMinutes.value = focusMins
        _breakMinutes.value = breakMins
        if (!_timerRunning.value && _timerMode.value == TimerMode.FOCUS) {
            _secondsRemaining.value = focusMins * 60
        }
    }

    // Break Memory Game Logic (3x3 grid)
    fun startBreakGame() {
        val initialSeq = listOf(Random.nextInt(0, 9))
        _breakGameState.value = BreakGameState(
            round = 1,
            totalRounds = 5,
            sequence = initialSeq,
            userSteps = emptyList(),
            showingSequence = true
        )
        playSequence(initialSeq)
    }

    private fun playSequence(seq: List<Int>) {
        viewModelScope.launch {
            _breakGameState.value = _breakGameState.value.copy(showingSequence = true, activeTile = null)
            delay(500)
            for (tile in seq) {
                _breakGameState.value = _breakGameState.value.copy(activeTile = tile)
                delay(600)
                _breakGameState.value = _breakGameState.value.copy(activeTile = null)
                delay(250)
            }
            _breakGameState.value = _breakGameState.value.copy(showingSequence = false)
        }
    }

    fun handleBreakTileTap(tileIndex: Int) {
        val state = _breakGameState.value
        if (state.showingSequence || state.roundCompleted) return

        val newUserSteps = state.userSteps + tileIndex
        val currentStep = newUserSteps.size - 1

        if (tileIndex == state.sequence[currentStep]) {
            // Correct tile
            if (newUserSteps.size == state.sequence.size) {
                // Round completed!
                if (state.round >= state.totalRounds) {
                    _breakGameState.value = state.copy(roundCompleted = true, activeTile = tileIndex)
                } else {
                    val nextRound = state.round + 1
                    val nextSeq = state.sequence + Random.nextInt(0, 9)
                    _breakGameState.value = state.copy(
                        round = nextRound,
                        sequence = nextSeq,
                        userSteps = emptyList(),
                        activeTile = tileIndex
                    )
                    viewModelScope.launch {
                        delay(400)
                        _breakGameState.value = _breakGameState.value.copy(activeTile = null)
                        playSequence(nextSeq)
                    }
                }
            } else {
                _breakGameState.value = state.copy(userSteps = newUserSteps, activeTile = tileIndex)
                viewModelScope.launch {
                    delay(200)
                    if (_breakGameState.value.activeTile == tileIndex) {
                        _breakGameState.value = _breakGameState.value.copy(activeTile = null)
                    }
                }
            }
        } else {
            // Non-punishing reset for round sequence
            playSequence(state.sequence)
        }
    }

    fun skipBreak() {
        _timerMode.value = TimerMode.FOCUS
        _secondsRemaining.value = _focusMinutes.value * 60
        _currentScreen.value = "focus_timer"
    }

    fun clearLocalData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            _topicPatternResult.value = GemmaApiClient.getFallbackPatterns("Biology 101")
            _summaryResult.value = GemmaApiClient.getFallbackSummaries("Biology 101", "EN")
            _scheduleResult.value = GemmaApiClient.getFallbackSchedule("Biology 101")
        }
    }
}
