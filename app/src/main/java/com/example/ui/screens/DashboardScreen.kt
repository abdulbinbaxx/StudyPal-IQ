package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.TopicPatternResult
import com.example.ui.components.GlassCard
import com.example.ui.components.SpatialBackground
import com.example.ui.components.SpatialTopBar
import com.example.ui.theme.*

@Composable
fun DashboardScreen(
    studentName: String,
    courseName: String,
    department: String,
    level: String,
    semester: String,
    daysUntilExam: Int = 14,
    patternResult: TopicPatternResult?,
    onUpdateExamDays: (Int) -> Unit = {},
    onAnalyze: (courseName: String, notesText: String, pastQuestionsText: String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedCourse by remember { mutableStateOf(courseName) }

    // Initially empty past questions and lecture notes text
    var pastQuestionsText by remember { mutableStateOf("") }
    var lectureNotesText by remember { mutableStateOf("") }

    // Initially unattached document states
    var isPastQuestionsAttached by remember { mutableStateOf(false) }
    var isNotesAttached by remember { mutableStateOf(false) }
    var uploadedFileNamePQ by remember { mutableStateOf("") }
    var uploadedFileNameNotes by remember { mutableStateOf("") }

    // Manual text editing toggle options
    var showManualPQInput by remember { mutableStateOf(false) }
    var showManualNotesInput by remember { mutableStateOf(false) }

    // Activity Result Launchers for picking real document files
    val pqLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val (fileName, content) = readDocumentFromUri(context, it)
            uploadedFileNamePQ = fileName
            pastQuestionsText = content
            isPastQuestionsAttached = true
        }
    }

    val notesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val (fileName, content) = readDocumentFromUri(context, it)
            uploadedFileNameNotes = fileName
            lectureNotesText = content
            isNotesAttached = true
        }
    }

    // Days remaining state synced with onboarding input
    var daysRemaining by remember(daysUntilExam) { mutableIntStateOf(daysUntilExam) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    SpatialBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            SpatialTopBar(
                title = "StudyPal IQ",
                onSettingsClick = { onNavigate("settings") }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // -------------------------------------------------------------
                // 1. TIME REMAINING TO EXAMS CARD
                // -------------------------------------------------------------
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    elevation = 10.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Welcome, $studentName",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryGreen
                                )
                                Text(
                                    text = "$department • $level • $semester",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnBackgroundDark.copy(alpha = 0.65f)
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = SecondaryContainer,
                                modifier = Modifier.clickable { showDatePickerDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EditCalendar,
                                        contentDescription = "Edit Date",
                                        tint = PrimaryGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Change Date",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryGreen
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "TIME REMAINING TO EXAMS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = OnBackgroundDark.copy(alpha = 0.6f),
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Large Countdown Display Boxes
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Days Box
                            CountdownBlock(
                                value = "$daysRemaining",
                                unit = "DAYS",
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = ":",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryGreen
                            )
                            // Hours Box
                            CountdownBlock(
                                value = "08",
                                unit = "HOURS",
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = ":",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryGreen
                            )
                            // Minutes Box
                            CountdownBlock(
                                value = "45",
                                unit = "MINS",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PrimaryFixed.copy(alpha = 0.35f),
                                modifier = Modifier.border(1.dp, PrimaryGreen.copy(alpha = 0.4f), CircleShape)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Event,
                                        contentDescription = null,
                                        tint = PrimaryGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Target Exam: Aug 15, 2026",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryGreen
                                    )
                                }
                            }

                            Text(
                                text = "Exam Readiness: High",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = PriorityHighColor
                            )
                        }
                    }
                }

                // -------------------------------------------------------------
                // 2. DOCUMENT UPLOADER HUB
                // -------------------------------------------------------------
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    elevation = 10.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(PrimaryGreenContainer, PrimaryFixed)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudUpload,
                                        contentDescription = "Upload Documents",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = "Upload Documents",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )
                                    Text(
                                        text = "Upload past papers & lecture notes for AI analysis",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnBackgroundDark.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Target Course Input
                        OutlinedTextField(
                            value = selectedCourse,
                            onValueChange = { selectedCourse = it },
                            label = { Text("Course Name / Code") },
                            placeholder = { Text("e.g. CSC 301 - Operating Systems") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Book,
                                    contentDescription = null,
                                    tint = PrimaryGreen
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_course_input"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                unfocusedBorderColor = Color.LightGray,
                                focusedContainerColor = Color.White.copy(alpha = 0.9f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.7f)
                            )
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // --- 1. Past Question Papers Dropzone ---
                        Text(
                            text = "1. Past Question Papers",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnBackgroundDark
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isPastQuestionsAttached) SecondaryContainer.copy(alpha = 0.5f)
                                    else Color.White.copy(alpha = 0.8f)
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (isPastQuestionsAttached) PrimaryGreen else Color.LightGray,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable {
                                    if (!isPastQuestionsAttached) {
                                        pqLauncher.launch("*/*")
                                    }
                                }
                                .padding(16.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isPastQuestionsAttached) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(PrimaryGreen),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.InsertDriveFile,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = uploadedFileNamePQ,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = OnBackgroundDark
                                                )
                                                Text(
                                                    text = "${pastQuestionsText.length} characters • Document Attached",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PrimaryGreen
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { pqLauncher.launch("*/*") }) {
                                                Icon(
                                                    imageVector = Icons.Default.Sync,
                                                    contentDescription = "Change File",
                                                    tint = PrimaryGreen
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    isPastQuestionsAttached = false
                                                    uploadedFileNamePQ = ""
                                                    pastQuestionsText = ""
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove File",
                                                    tint = Color.Red.copy(alpha = 0.7f)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Empty Upload Sign State
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(SecondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudUpload,
                                            contentDescription = "Upload Sign",
                                            tint = PrimaryGreen,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Upload Past Question Document",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )

                                    Text(
                                        text = "Tap to choose PDF, TXT, or DOC file from device",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnBackgroundDark.copy(alpha = 0.6f)
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { pqLauncher.launch("*/*") },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PrimaryGreen,
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AttachFile,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Select Document",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        TextButton(
                                            onClick = { showManualPQInput = !showManualPQInput }
                                        ) {
                                            Text(
                                                text = if (showManualPQInput) "Hide Text Box" else "Or Paste Text",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = PrimaryGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Optional Manual Text Pasting Box for Past Questions
                        AnimatedVisibility(visible = showManualPQInput && !isPastQuestionsAttached) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                OutlinedTextField(
                                    value = pastQuestionsText,
                                    onValueChange = {
                                        pastQuestionsText = it
                                        if (it.isNotBlank()) {
                                            uploadedFileNamePQ = "Pasted_Past_Questions.txt"
                                        }
                                    },
                                    label = { Text("Paste Past Questions Text") },
                                    placeholder = { Text("e.g. 2023 Question 1: Explain cellular respiration...") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 3,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                                    )
                                )
                                if (pastQuestionsText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(
                                        onClick = { isPastQuestionsAttached = true }
                                    ) {
                                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Confirm Pasted Questions Document", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // --- 2. Lecture Notes & Syllabus Dropzone ---
                        Text(
                            text = "2. Lecture Notes & Syllabus",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnBackgroundDark
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isNotesAttached) SecondaryContainer.copy(alpha = 0.5f)
                                    else Color.White.copy(alpha = 0.8f)
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (isNotesAttached) PrimaryGreen else Color.LightGray,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable {
                                    if (!isNotesAttached) {
                                        notesLauncher.launch("*/*")
                                    }
                                }
                                .padding(16.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isNotesAttached) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(PrimaryGreen),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Description,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = uploadedFileNameNotes,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = OnBackgroundDark
                                                )
                                                Text(
                                                    text = "${lectureNotesText.length} characters • Notes Attached",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PrimaryGreen
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { notesLauncher.launch("*/*") }) {
                                                Icon(
                                                    imageVector = Icons.Default.Sync,
                                                    contentDescription = "Change File",
                                                    tint = PrimaryGreen
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    isNotesAttached = false
                                                    uploadedFileNameNotes = ""
                                                    lectureNotesText = ""
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove File",
                                                    tint = Color.Red.copy(alpha = 0.7f)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Empty Upload Sign State
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(SecondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudUpload,
                                            contentDescription = "Upload Sign",
                                            tint = PrimaryGreen,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Upload Lecture Notes Document",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )

                                    Text(
                                        text = "Tap to choose PDF, TXT, or DOC file from device",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnBackgroundDark.copy(alpha = 0.6f)
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { notesLauncher.launch("*/*") },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PrimaryGreen,
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AttachFile,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Select Document",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        TextButton(
                                            onClick = { showManualNotesInput = !showManualNotesInput }
                                        ) {
                                            Text(
                                                text = if (showManualNotesInput) "Hide Text Box" else "Or Paste Text",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = PrimaryGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Optional Manual Text Pasting Box for Lecture Notes
                        AnimatedVisibility(visible = showManualNotesInput && !isNotesAttached) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                OutlinedTextField(
                                    value = lectureNotesText,
                                    onValueChange = {
                                        lectureNotesText = it
                                        if (it.isNotBlank()) {
                                            uploadedFileNameNotes = "Pasted_Lecture_Notes.txt"
                                        }
                                    },
                                    label = { Text("Paste Lecture Notes Text") },
                                    placeholder = { Text("e.g. Chapter 1: Introduction to Operating Systems...") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 3,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                                    )
                                )
                                if (lectureNotesText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(
                                        onClick = { isNotesAttached = true }
                                    ) {
                                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Confirm Pasted Notes Document", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Quick Option to load sample documents if student wants to test quickly
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    isPastQuestionsAttached = true
                                    isNotesAttached = true
                                    uploadedFileNamePQ = "Sample_Past_Questions_2021-2025.pdf"
                                    uploadedFileNameNotes = "Sample_Lecture_Notes_Modules_1-6.pdf"
                                    pastQuestionsText = "2021 Question 1: Explain cellular respiration and total ATP yield.\n2022 Question 3: Compare Glycolysis and Krebs cycle.\n2023 Question 2: Trace electron transport chain.\n2024 Question 1: Thermodynamics in biology."
                                    lectureNotesText = "Cellular respiration converts nutrients into ATP. Stage 1: Glycolysis occurs in cytoplasm yielding 2 ATP. Stage 2: Krebs Cycle in mitochondrial matrix. Stage 3: Electron transport chain produces 32 ATP."
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = PrimaryGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Load Sample Exam Past Papers",
                                    color = PrimaryGreen,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Primary Action Button: Analyze Documents
                        Button(
                            onClick = {
                                val finalCourse = selectedCourse.ifBlank { "CSC 301 - Operating Systems" }
                                onAnalyze(finalCourse, lectureNotesText, pastQuestionsText)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .shadow(10.dp, CircleShape, spotColor = PrimaryGreenContainer)
                                .testTag("dashboard_analyze_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryGreenContainer,
                                contentColor = Color.White
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Analyze Documents",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // 3. SHORTCUT TO PREVIOUS ANALYSIS (IF AVAILABLE)
                // -------------------------------------------------------------
                if (patternResult != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate("topic_results") }
                            .padding(bottom = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Analytics,
                                    contentDescription = null,
                                    tint = PrimaryGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Previous Pattern Results Available",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )
                                    Text(
                                        text = "${patternResult.topics.size} High-Probability Topics Analyzed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrimaryGreen
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "View",
                                tint = PrimaryGreen
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    // Change Exam Date Dialog
    if (showDatePickerDialog) {
        AlertDialog(
            onDismissRequest = { showDatePickerDialog = false },
            title = {
                Text(
                    text = "Adjust Exam Date",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Set the number of days remaining until your semester exams start:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(7, 14, 21, 30).forEach { days ->
                            val isSelected = daysRemaining == days
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) PrimaryGreen else SecondaryContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { daysRemaining = days }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${days}d",
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else PrimaryGreen
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateExamDays(daysRemaining)
                        showDatePickerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Save Target")
                }
            }
        )
    }
}

@Composable
private fun CountdownBlock(
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.85f),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = PrimaryGreen
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = OnBackgroundDark.copy(alpha = 0.6f)
            )
        }
    }
}

// Helper function to resolve document file name and content string from systemUri
private fun readDocumentFromUri(context: Context, uri: Uri): Pair<String, String> {
    var fileName = "Uploaded_Document"
    var contentText = ""
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    val queriedName = cursor.getString(nameIndex)
                    if (!queriedName.isNull_or_blank()) {
                        fileName = queriedName
                    }
                }
            }
        }
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            val bytes = inputStream.readBytes()
            val text = String(bytes)
            contentText = if (text.isNotBlank()) text else "Attached document file: $fileName"
        }
    } catch (e: Exception) {
        contentText = "Attached document file: $fileName"
    }
    return Pair(fileName, contentText)
}

private fun String?.isNull_or_blank(): Boolean {
    return this == null || this.isBlank()
}
