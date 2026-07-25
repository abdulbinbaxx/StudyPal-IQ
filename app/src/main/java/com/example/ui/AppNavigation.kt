package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ui.components.SpatialBottomBar
import com.example.ui.screens.*

@Composable
fun AppNavigation(viewModel: MainViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val onboarded by viewModel.onboarded.collectAsState()
    val studentName by viewModel.studentName.collectAsState()
    val institution by viewModel.institution.collectAsState()
    val department by viewModel.department.collectAsState()
    val level by viewModel.level.collectAsState()
    val semester by viewModel.semester.collectAsState()
    val daysUntilExam by viewModel.daysUntilExam.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val activeCourseName by viewModel.activeCourseName.collectAsState()
    val processingStage by viewModel.processingStage.collectAsState()
    val processingStatusText by viewModel.processingStatusText.collectAsState()
    val patternResult by viewModel.topicPatternResult.collectAsState()
    val summaryResult by viewModel.summaryResult.collectAsState()
    val scheduleResult by viewModel.scheduleResult.collectAsState()
    val timetableText by viewModel.timetableText.collectAsState()
    val focusMinutes by viewModel.focusMinutes.collectAsState()
    val secondsRemaining by viewModel.secondsRemaining.collectAsState()
    val timerRunning by viewModel.timerRunning.collectAsState()
    val timerMode by viewModel.timerMode.collectAsState()
    val breakGameState by viewModel.breakGameState.collectAsState()

    val hideBottomBar = currentScreen == "onboarding" || currentScreen == "processing" || currentScreen == "break_game"

    Scaffold(
        bottomBar = {
            if (!hideBottomBar) {
                SpatialBottomBar(
                    currentScreen = currentScreen,
                    onNavigate = { route -> viewModel.navigateTo(route) }
                )
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = currentScreen,
                label = "ScreenTransition"
            ) { screen ->
                when (screen) {
                    "onboarding" -> OnboardingScreen(
                        initialLanguage = selectedLanguage,
                        onCompleteOnboarding = { name, school, dept, lvl, sess, sem, examDays, goalMins, lang ->
                            viewModel.completeOnboarding(name, school, dept, lvl, sess, sem, examDays, goalMins, lang)
                        }
                    )

                    "dashboard" -> DashboardScreen(
                        studentName = studentName,
                        courseName = activeCourseName,
                        department = department,
                        level = level,
                        semester = semester,
                        daysUntilExam = daysUntilExam,
                        patternResult = patternResult,
                        onUpdateExamDays = { days -> viewModel.updateDaysUntilExam(days) },
                        onAnalyze = { course, notes, pastQuestions ->
                            viewModel.analyzeMaterials(course, notes, pastQuestions)
                        },
                        onNavigate = { route -> viewModel.navigateTo(route) }
                    )

                    "upload" -> UploadScreen(
                        onAnalyze = { course, notes, pastQuestions ->
                            viewModel.analyzeMaterials(course, notes, pastQuestions)
                        },
                        onBack = { viewModel.navigateTo("dashboard") }
                    )

                    "processing" -> ProcessingScreen(
                        stage = processingStage,
                        statusText = processingStatusText,
                        onCancel = { viewModel.cancelAnalysis() }
                    )

                    "topic_results" -> TopicResultsScreen(
                        patternResult = patternResult,
                        onTopicClick = { _ ->
                            viewModel.navigateTo("summary_detail")
                        },
                        onNavigateToUpload = {
                            viewModel.navigateTo("upload")
                        },
                        onBack = { viewModel.navigateTo("dashboard") }
                    )

                    "summary_detail" -> SummaryDetailScreen(
                        summaryResult = summaryResult,
                        selectedLanguage = selectedLanguage,
                        onLanguageChange = { lang ->
                            viewModel.setLanguage(lang)
                        },
                        onBack = { viewModel.navigateTo("topic_results") }
                    )

                    "schedule" -> ScheduleScreen(
                        scheduleResult = scheduleResult,
                        timetableText = timetableText,
                        onUpdateTimetable = { newTimetable ->
                            viewModel.updateTimetableAndGenerateSchedule(newTimetable)
                        },
                        onStartFocusSession = {
                            viewModel.navigateTo("focus_timer")
                        },
                        onBack = { viewModel.navigateTo("dashboard") }
                    )

                    "focus_timer" -> FocusTimerScreen(
                        secondsRemaining = secondsRemaining,
                        timerRunning = timerRunning,
                        timerMode = timerMode,
                        activeCourseName = activeCourseName,
                        focusMinutes = focusMinutes,
                        onStartTimer = { viewModel.startFocusSession() },
                        onPauseTimer = { viewModel.pauseFocusSession() },
                        onSetDurations = { focus, breakMins -> viewModel.setSessionDurations(focus, breakMins) },
                        onOpenBrainBreak = {
                            viewModel.startBreakGame()
                            viewModel.navigateTo("break_game")
                        },
                        onBack = { viewModel.navigateTo("dashboard") }
                    )

                    "break_game" -> BreakGameScreen(
                        gameState = breakGameState,
                        onTileClick = { tileIndex -> viewModel.handleBreakTileTap(tileIndex) },
                        onSkipBreak = { viewModel.skipBreak() }
                    )

                    "settings" -> SettingsScreen(
                        studentName = studentName,
                        institution = institution,
                        selectedLanguage = selectedLanguage,
                        onLanguageChange = { lang -> viewModel.setLanguage(lang) },
                        onClearData = { viewModel.clearLocalData() },
                        onBack = { viewModel.navigateTo("dashboard") }
                    )

                    else -> DashboardScreen(
                        studentName = studentName,
                        courseName = activeCourseName,
                        department = department,
                        level = level,
                        semester = semester,
                        patternResult = patternResult,
                        onAnalyze = { course, notes, pastQuestions ->
                            viewModel.analyzeMaterials(course, notes, pastQuestions)
                        },
                        onNavigate = { route -> viewModel.navigateTo(route) }
                    )
                }
            }
        }
    }
}
