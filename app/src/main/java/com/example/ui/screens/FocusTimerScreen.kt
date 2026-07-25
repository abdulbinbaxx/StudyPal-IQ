package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.TimerMode
import com.example.ui.components.GlassCard
import com.example.ui.components.SpatialBackground
import com.example.ui.components.SpatialTopBar
import com.example.ui.theme.*

@Composable
fun FocusTimerScreen(
    secondsRemaining: Int,
    timerRunning: Boolean,
    timerMode: TimerMode,
    activeCourseName: String,
    focusMinutes: Int,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onSetDurations: (focusMins: Int, breakMins: Int) -> Unit,
    onOpenBrainBreak: () -> Unit,
    onBack: () -> Unit
) {
    val mins = secondsRemaining / 60
    val secs = secondsRemaining % 60
    val formattedTime = String.format("%02d:%02d", mins, secs)

    SpatialBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            SpatialTopBar(
                title = "Focus Companion",
                showBack = true,
                onBackClick = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                // Course Studying Pill
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.border(1.dp, PrimaryGreenContainer, CircleShape)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = PrimaryGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Studying: $activeCourseName",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen
                        )
                    }
                }

                // Large Glass Circular Timer Ring
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .shadow(20.dp, CircleShape, spotColor = PrimaryGreenContainer)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, Color(0xFFE8F5E9))
                            )
                        )
                        .border(
                            width = 4.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(PrimaryGreenContainer, PrimaryFixed)
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = if (timerMode == TimerMode.FOCUS) PrimaryGreenContainer else PriorityMediumColor
                        ) {
                            Text(
                                text = if (timerMode == TimerMode.FOCUS) "FOCUS SESSION" else "BRAIN BREAK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 56.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = OnBackgroundDark
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = if (timerRunning) "Session Active" else "Paused",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnBackgroundDark.copy(alpha = 0.6f)
                        )
                    }
                }

                // Preset Duration Toggles
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(15, 25, 45).forEach { m ->
                        val isSelected = focusMinutes == m
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isSelected) PrimaryGreen else SecondaryContainer)
                                .clickable { onSetDurations(m, 5) }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${m}m Focus",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else OnSecondaryContainer
                            )
                        }
                    }
                }

                // Control Action Buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (timerRunning) onPauseTimer() else onStartTimer()
                        },
                        modifier = Modifier
                            .height(60.dp)
                            .width(180.dp)
                            .shadow(12.dp, CircleShape),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryGreenContainer,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (timerRunning) "Pause" else "Start Session",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Brain Break Button
                    OutlinedButton(
                        onClick = onOpenBrainBreak,
                        modifier = Modifier.height(60.dp),
                        shape = CircleShape,
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = Brush.linearGradient(colors = listOf(PrimaryGreen, PrimaryGreen))
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Extension,
                            contentDescription = null,
                            tint = PrimaryGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Brain Break Game",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PrimaryGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(60.dp))
            }
        }
    }
}
