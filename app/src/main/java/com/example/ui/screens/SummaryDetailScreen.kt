package com.example.ui.screens

import android.text.Html
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.TopicSummaryItem
import com.example.api.TopicSummaryResult
import com.example.ui.components.GlassCard
import com.example.ui.components.SpatialBackground
import com.example.ui.components.SpatialTopBar
import com.example.ui.theme.*

@Composable
fun SummaryDetailScreen(
    summaryResult: TopicSummaryResult?,
    selectedLanguage: String,
    onLanguageChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val languages = listOf("EN", "HA", "IG", "YO")

    SpatialBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            SpatialTopBar(
                title = "Gemma 4 Priority Summary",
                showBack = true,
                onBackClick = onBack
            )

            // Floating Code-Switching Language Toggle Pills Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.8f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = null,
                            tint = PrimaryGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Language:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        languages.forEach { lang ->
                            val isSelected = selectedLanguage.uppercase() == lang
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) PrimaryGreen else SecondaryContainer)
                                    .clickable { onLanguageChange(lang) }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (lang) {
                                        "EN" -> "EN"
                                        "HA" -> "Hausa"
                                        "IG" -> "Igbo"
                                        "YO" -> "Yoruba"
                                        else -> lang
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else OnSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (summaryResult == null || summaryResult.summaries.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            cornerRadius = 24.dp,
                            elevation = 6.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(SecondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = PrimaryGreen,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = "No Summary Available Yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = OnBackgroundDark,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Upload your lecture notes and past questions to generate an exam-focused summary with code-switching language support.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnBackgroundDark.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(summaryResult.summaries) { item ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 24.dp,
                            elevation = 6.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = when (item.priorityLevel.lowercase()) {
                                            "high" -> PriorityHighColor.copy(alpha = 0.15f)
                                            "medium" -> TertiaryFixed
                                            else -> SecondaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = item.frequencyNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when (item.priorityLevel.lowercase()) {
                                                "high" -> PriorityHighColor
                                                "medium" -> OnTertiaryFixed
                                                else -> PrimaryGreen
                                            },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }

                                    Text(
                                        text = "3 min read",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnBackgroundDark.copy(alpha = 0.6f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = item.topicName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = OnBackgroundDark
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Parse HTML <mark> tags into soft glowing highlight spans
                                val annotatedContent = parseMarkHtml(item.summaryHtml)
                                Text(
                                    text = annotatedContent,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = OnBackgroundDark,
                                    lineHeight = 24.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Function to convert HTML containing <mark> tags into Compose AnnotatedString with soft glowing highlights
private fun parseMarkHtml(htmlString: String): AnnotatedString {
    val cleanHtml = htmlString
        .replace("<h4>", "\n\n<b>")
        .replace("</h4>", "</b>\n")
        .replace("<p>", "")
        .replace("</p>", "\n\n")

    val parts = cleanHtml.split("<mark>", "</mark>")
    return buildAnnotatedString {
        var isMarked = false
        for (part in parts) {
            if (isMarked) {
                withStyle(
                    style = SpanStyle(
                        background = Color(0xFF8DF8B7), // Soft glowing green highlight background
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00391F)
                    )
                ) {
                    append(part)
                }
            } else {
                val plainText = Html.fromHtml(part, Html.FROM_HTML_MODE_LEGACY).toString()
                append(plainText)
            }
            isMarked = !isMarked
        }
    }
}
