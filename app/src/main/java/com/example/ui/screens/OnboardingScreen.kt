package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassCard
import com.example.ui.components.SpatialBackground
import com.example.ui.theme.*

@Composable
fun OnboardingScreen(
    initialLanguage: String,
    onCompleteOnboarding: (
        name: String,
        school: String,
        department: String,
        level: String,
        session: String,
        semester: String,
        daysUntilExam: Int,
        goalMins: Int,
        lang: String
    ) -> Unit
) {
    var currentStep by remember { mutableStateOf(1) }

    // Form Fields State
    var studentName by remember { mutableStateOf("") }
    var schoolName by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("Computer Science") }
    var level by remember { mutableStateOf("300 Level") }
    var session by remember { mutableStateOf("2025/2026") }
    var semester by remember { mutableStateOf("1st Semester") }
    var daysUntilExam by remember { mutableIntStateOf(14) }
    var customDaysInput by remember { mutableStateOf("14") }
    var dailyGoalMins by remember { mutableStateOf(45) }
    var selectedLang by remember { mutableStateOf(initialLanguage) }

    val levelOptions = listOf("100 Level", "200 Level", "300 Level", "400 Level", "500 Level", "Postgraduate")
    val sessionOptions = listOf("2025/2026", "2024/2025", "2023/2024")
    val semesterOptions = listOf("1st Semester", "2nd Semester")
    val deptSuggestions = listOf("Computer Science", "Microbiology", "Electrical Eng", "Law", "Economics", "Medicine")
    val goalOptions = listOf(25, 45, 60, 90)

    val languages = listOf(
        LangOption("EN", "English", "Academic Core"),
        LangOption("HA", "Hausa", "Harxen Kwaleji"),
        LangOption("IG", "Igbo", "Asụsụ Akwụkwọ"),
        LangOption("YO", "Yoruba", "Èdè Ẹ̀kọ́")
    )

    SpatialBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header & Step Progress Indicator
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(PrimaryGreenContainer, PrimaryFixed)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = "App Logo",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = SecondaryContainer
                    ) {
                        Text(
                            text = "Step $currentStep of 3",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Progress Bar
                LinearProgressIndicator(
                    progress = { currentStep / 3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = PrimaryGreen,
                    trackColor = Color.White.copy(alpha = 0.5f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Form Content Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "OnboardingWizardStep"
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (step) {
                            1 -> {
                                // Step 1: Personal Details
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 28.dp,
                                    elevation = 10.dp
                                ) {
                                    Text(
                                        text = "Welcome to StudyPal IQ",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryGreen
                                    )

                                    Text(
                                        text = "Enter your personal profile details to customize your exam pattern predictions.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OnBackgroundDark.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                                    )

                                    // Full Name Field
                                    OutlinedTextField(
                                        value = studentName,
                                        onValueChange = { studentName = it },
                                        label = { Text("Your Name / Display Name") },
                                        placeholder = { Text("e.g. Alex Johnson") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                tint = PrimaryGreen
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_name_input"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryGreen,
                                            unfocusedBorderColor = Color.LightGray,
                                            focusedContainerColor = Color.White.copy(alpha = 0.9f),
                                            unfocusedContainerColor = Color.White.copy(alpha = 0.7f)
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Institution / School Field
                                    OutlinedTextField(
                                        value = schoolName,
                                        onValueChange = { schoolName = it },
                                        label = { Text("University / School / Institution") },
                                        placeholder = { Text("e.g. University of Lagos") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.School,
                                                contentDescription = null,
                                                tint = PrimaryGreen
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_school_input"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryGreen,
                                            unfocusedBorderColor = Color.LightGray,
                                            focusedContainerColor = Color.White.copy(alpha = 0.9f),
                                            unfocusedContainerColor = Color.White.copy(alpha = 0.7f)
                                        )
                                    )
                                }
                            }

                            2 -> {
                                // Step 2: Academic Details (Department, Level, Session, Semester)
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 28.dp,
                                    elevation = 10.dp
                                ) {
                                    Text(
                                        text = "Academic Information",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryGreen
                                    )

                                    Text(
                                        text = "Provide your academic placement details: Department, Level, Academic Session, and Semester.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OnBackgroundDark.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                                    )

                                    // 1. Department Field
                                    Text(
                                        text = "Department",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    OutlinedTextField(
                                        value = department,
                                        onValueChange = { department = it },
                                        label = { Text("Department Name") },
                                        placeholder = { Text("e.g. Computer Science") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.AccountBalance,
                                                contentDescription = null,
                                                tint = PrimaryGreen
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_department_input"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryGreen,
                                            unfocusedBorderColor = Color.LightGray,
                                            focusedContainerColor = Color.White.copy(alpha = 0.9f),
                                            unfocusedContainerColor = Color.White.copy(alpha = 0.7f)
                                        )
                                    )

                                    // Quick Department Chips
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        deptSuggestions.take(3).forEach { suggestion ->
                                            AssistChip(
                                                onClick = { department = suggestion },
                                                label = { Text(suggestion, fontSize = 11.sp) },
                                                colors = AssistChipDefaults.assistChipColors(
                                                    containerColor = Color.White.copy(alpha = 0.7f)
                                                )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    // 2. Level Field
                                    Text(
                                        text = "Level",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        levelOptions.chunked(3).forEach { chunk ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                chunk.forEach { lvl ->
                                                    val isSelected = level == lvl
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = if (isSelected) PrimaryGreen else Color.White.copy(alpha = 0.6f),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .border(
                                                                1.dp,
                                                                if (isSelected) PrimaryGreen else Color.LightGray,
                                                                RoundedCornerShape(14.dp)
                                                            )
                                                            .clickable { level = lvl }
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(vertical = 12.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = lvl,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isSelected) Color.White else OnBackgroundDark
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    // 3. Academic Session Field
                                    Text(
                                        text = "Academic Session",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        sessionOptions.forEach { sess ->
                                            val isSelected = session == sess
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSelected) PrimaryGreen else Color.White.copy(alpha = 0.6f),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) PrimaryGreen else Color.LightGray,
                                                        RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable { session = sess }
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(vertical = 12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = sess,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) Color.White else OnBackgroundDark
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    // 4. Semester Field
                                    Text(
                                        text = "Semester",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        semesterOptions.forEach { sem ->
                                            val isSelected = semester == sem
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSelected) PrimaryGreen else Color.White.copy(alpha = 0.6f),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) PrimaryGreen else Color.LightGray,
                                                        RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable { semester = sem }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = if (sem.contains("1st")) Icons.Default.LooksOne else Icons.Default.LooksTwo,
                                                        contentDescription = null,
                                                        tint = if (isSelected) Color.White else PrimaryGreen,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                     Text(
                                                        text = sem,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) Color.White else OnBackgroundDark
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(20.dp))

                                    // 5. Time Remaining to Exams Field
                                    Text(
                                        text = "Time Remaining to Exams",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )

                                    Text(
                                        text = "Select or enter the estimated number of days remaining until your exam paper.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnBackgroundDark.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                                    )

                                    // Quick Selection Pills
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val presetDays = listOf(
                                            7 to "1 Wk",
                                            14 to "2 Wks",
                                            21 to "3 Wks",
                                            30 to "1 Mo",
                                            60 to "2 Mos"
                                        )
                                        presetDays.forEach { (days, label) ->
                                            val isSelected = daysUntilExam == days
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) PrimaryGreen else Color.White.copy(alpha = 0.6f),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) PrimaryGreen else Color.LightGray,
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable {
                                                        daysUntilExam = days
                                                        customDaysInput = days.toString()
                                                    }
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(vertical = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) Color.White else OnBackgroundDark
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Custom Days Input Field
                                    OutlinedTextField(
                                        value = customDaysInput,
                                        onValueChange = { input ->
                                            val filtered = input.filter { it.isDigit() }.take(3)
                                            customDaysInput = filtered
                                            filtered.toIntOrNull()?.let { d ->
                                                if (d in 1..365) daysUntilExam = d
                                            }
                                        },
                                        label = { Text("Days Remaining to Exams") },
                                        placeholder = { Text("e.g. 14") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Event,
                                                contentDescription = null,
                                                tint = PrimaryGreen
                                            )
                                        },
                                        trailingIcon = {
                                            Text(
                                                text = "Days",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryGreen,
                                                modifier = Modifier.padding(end = 12.dp)
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_exam_days_input"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryGreen,
                                            unfocusedBorderColor = Color.LightGray,
                                            focusedContainerColor = Color.White.copy(alpha = 0.9f),
                                            unfocusedContainerColor = Color.White.copy(alpha = 0.7f)
                                        )
                                    )
                                }
                            }

                            3 -> {
                                // Step 3: Daily Goals & Language
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 28.dp,
                                    elevation = 10.dp
                                ) {
                                    Text(
                                        text = "Goals & Language",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryGreen
                                    )

                                    Text(
                                        text = "Set your daily focus timer target and code-switching language preference.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OnBackgroundDark.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                                    )

                                    Text(
                                        text = "Daily Focus Session Target",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Daily Goal Mins Option Pills
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        goalOptions.forEach { goal ->
                                            val isSelected = dailyGoalMins == goal
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) PrimaryGreen else Color.White.copy(alpha = 0.7f))
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) PrimaryGreen else Color.LightGray,
                                                        CircleShape
                                                    )
                                                    .clickable { dailyGoalMins = goal }
                                                    .padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${goal}m",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) Color.White else OnBackgroundDark
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(20.dp))

                                    Text(
                                        text = "Preferred Summary Language",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnBackgroundDark
                                    )
                                    Text(
                                        text = "Summaries feature natural code-switching while preserving technical terms.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnBackgroundDark.copy(alpha = 0.6f),
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    )

                                    // Language Options
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        languages.forEach { lang ->
                                            val isSelected = selectedLang == lang.code
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(
                                                        if (isSelected) PrimaryGreen else Color.White.copy(alpha = 0.6f)
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (isSelected) PrimaryGreen else Color.White,
                                                        shape = RoundedCornerShape(16.dp)
                                                    )
                                                    .clickable { selectedLang = lang.code }
                                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (isSelected) Color.White.copy(alpha = 0.2f) else SecondaryContainer
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = lang.code,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isSelected) Color.White else PrimaryGreen
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Column {
                                                            Text(
                                                                text = lang.name,
                                                                style = MaterialTheme.typography.bodyLarge,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (isSelected) Color.White else OnBackgroundDark
                                                            )
                                                            Text(
                                                                text = lang.subtitle,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isSelected) Color.White.copy(alpha = 0.8f) else OnBackgroundDark.copy(alpha = 0.6f)
                                                            )
                                                        }
                                                    }

                                                    RadioButton(
                                                        selected = isSelected,
                                                        onClick = { selectedLang = lang.code },
                                                        colors = RadioButtonDefaults.colors(
                                                            selectedColor = Color.White,
                                                            unselectedColor = SecondaryBlue
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Navigation Buttons Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 1) {
                    OutlinedButton(
                        onClick = { currentStep -= 1 },
                        modifier = Modifier
                            .weight(0.4f)
                            .height(56.dp),
                        shape = CircleShape,
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = Brush.linearGradient(colors = listOf(PrimaryGreen, PrimaryGreen))
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryGreen
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Back",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen
                        )
                    }
                }

                Button(
                    onClick = {
                        if (currentStep < 3) {
                            currentStep += 1
                        } else {
                            onCompleteOnboarding(
                                studentName,
                                schoolName,
                                department,
                                level,
                                session,
                                semester,
                                daysUntilExam,
                                dailyGoalMins,
                                selectedLang
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(if (currentStep > 1) 0.6f else 1f)
                        .height(56.dp)
                        .shadow(12.dp, CircleShape, spotColor = PrimaryGreenContainer)
                        .testTag("onboarding_continue_button"),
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
                        Text(
                            text = if (currentStep < 3) "Continue" else "Complete",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }
}

private data class LangOption(
    val code: String,
    val name: String,
    val subtitle: String
)
