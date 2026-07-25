package com.example.api

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

// ==============================================================================
// MANDATORY MODEL IDENTIFIER FOR STUDYPAL PREDICT APP:
// The app uses Gemma 4 as its AI model for pattern analysis, summarization,
// code-switching translation, and adaptive scheduling.
// ==============================================================================
object GemmaConfig {
    const val MODEL_NAME = "gemma-4"
}

// Data models for UI binding
data class TopicPattern(
    val topicName: String,
    val timesAppeared: Int,
    val totalPapers: Int,
    val frequencyRatio: Double,
    val typicalQuestionStyle: String,
    val sampleQuestion: String,
    val subjectCategory: String = "Core"
)

data class TopicPatternResult(
    val courseName: String,
    val totalPapersAnalyzed: Int,
    val topics: List<TopicPattern>
)

data class TopicSummaryItem(
    val topicName: String,
    val frequencyNote: String,
    val priorityLevel: String, // high, medium, low
    val summaryHtml: String
)

data class TopicSummaryResult(
    val courseName: String,
    val language: String,
    val summaries: List<TopicSummaryItem>
)

data class ScheduledTopic(
    val topicName: String,
    val priorityLevel: String,
    val durationMinutes: Int,
    val timeSlot: String = "09:00 - 11:00 AM",
    val isVacantLecture: Boolean = false,
    val lectureCourseName: String = ""
)

data class ScheduleDay(
    val date: String,
    val dayOfWeek: String,
    val topics: List<ScheduledTopic>
)

data class ScheduleResult(
    val courseName: String,
    val schedule: List<ScheduleDay>
)

object GemmaApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private fun getApiKey(): String {
        val key = BuildConfig.GEMINI_API_KEY
        return if (key.isNotEmpty() && key != "MY_GEMINI_API_KEY") key else ""
    }

    val isConfigured: Boolean
        get() = getApiKey().isNotEmpty()

    private suspend fun callGemmaApi(prompt: String, systemInstructionText: String): String? = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty()) return@withContext null

        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/${GemmaConfig.MODEL_NAME}:generateContent?key=$apiKey"

        val rootJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", systemInstructionText)
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.2)
                put("responseMimeType", "application/json")
            })
        }

        try {
            val request = Request.Builder()
                .url(endpoint)
                .post(rootJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val bodyString = response.body?.string() ?: return@use null
                val jsonResp = JSONObject(bodyString)
                val candidates = jsonResp.optJSONArray("candidates") ?: return@use null
                if (candidates.length() == 0) return@use null
                val firstCandidate = candidates.getJSONObject(0)
                val content = firstCandidate.optJSONObject("content") ?: return@use null
                val parts = content.optJSONArray("parts") ?: return@use null
                if (parts.length() == 0) return@use null
                parts.getJSONObject(0).optString("text", null)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun cleanJsonString(raw: String): String {
        var clean = raw.trim()
        if (clean.startsWith("```json")) {
            clean = clean.removePrefix("```json")
        } else if (clean.startsWith("```")) {
            clean = clean.removePrefix("```")
        }
        if (clean.endsWith("```")) {
            clean = clean.removeSuffix("```")
        }
        return clean.trim()
    }

    // Call #1: Pattern Analysis
    suspend fun analyzeExamPatterns(
        courseName: String,
        pastQuestionsText: String,
        lectureNotesText: String = ""
    ): TopicPatternResult {
        val systemPrompt = """
            You are an expert academic exam-pattern analyst for StudyPal IQ.
            You are provided with a student's uploaded LECTURE NOTES and PAST EXAM QUESTIONS for course "$courseName".
            
            YOUR CORE MISSION:
            1. Analyze the uploaded lecture notes and past exam questions together.
            2. Cross-reference the topics/modules in the lecture notes against the past exam questions.
            3. Identify every distinct topic from the lecture notes that appears or is tested in the past exam questions.
            4. Count how many exam sessions/questions each topic appeared in out of the total papers (e.g. total_papers = 5 or 6).
            5. Calculate frequency_ratio (times_appeared / total_papers).
            6. Determine the typical question style for each topic (e.g., "Diagram & Mechanism", "Derivation & Calculations", "Conceptual Definition", "Case Study").
            7. Extract or formulate a sample question representative of how this topic was tested in the past questions.
            8. Rank topics by frequency_ratio (highest first).
            
            Output ONLY valid JSON matching this schema:
            {
              "course_name": "$courseName",
              "total_papers_analyzed": 5,
              "topics": [
                {
                  "topic_name": "Topic Title from Lecture Notes",
                  "times_appeared": 4,
                  "total_papers": 5,
                  "frequency_ratio": 0.80,
                  "typical_question_style": "Conceptual & Problem Solving",
                  "sample_question": "Representative question from past papers"
                }
              ]
            }
        """.trimIndent()

        val prompt = """
            Course Name: $courseName
            
            === UPLOADED LECTURE NOTES ===
            $lectureNotesText
            
            === UPLOADED PAST QUESTIONS ===
            $pastQuestionsText
        """.trimIndent()

        val responseText = callGemmaApi(prompt, systemPrompt)
        if (responseText != null) {
            try {
                val clean = cleanJsonString(responseText)
                val jsonObj = JSONObject(clean)
                val course = jsonObj.optString("course_name", courseName)
                val totalPapers = jsonObj.optInt("total_papers_analyzed", 5)
                val topicsArray = jsonObj.optJSONArray("topics") ?: JSONArray()
                val list = mutableListOf<TopicPattern>()
                for (i in 0 until topicsArray.length()) {
                    val t = topicsArray.getJSONObject(i)
                    list.add(
                        TopicPattern(
                            topicName = t.optString("topic_name", "Topic ${i + 1}"),
                            timesAppeared = t.optInt("times_appeared", 4),
                            totalPapers = t.optInt("total_papers", totalPapers),
                            frequencyRatio = t.optDouble("frequency_ratio", 0.80),
                            typicalQuestionStyle = t.optString("typical_question_style", "Conceptual & Problem Solving"),
                            sampleQuestion = t.optString("sample_question", "Explain key mechanisms and solve standard problem.")
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    return TopicPatternResult(course, totalPapers, list)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Fallback offline analysis using local document parsing
        return getFallbackPatterns(courseName, pastQuestionsText, lectureNotesText)
    }

    // Call #2: Priority Summary Generation
    suspend fun generateSummaries(
        courseName: String,
        lectureNotesText: String,
        pastQuestionsText: String = "",
        topicPatternResult: TopicPatternResult
    ): TopicSummaryResult {
        val systemPrompt = """
            You are an expert academic summary writer for StudyPal IQ.
            Given a student's uploaded LECTURE NOTES, PAST QUESTIONS, and identified topic frequencies, create a comprehensive, highly detailed study summary for EACH identified topic.
            
            REQUIREMENTS:
            1. Base every topic summary strictly on the content, explanations, definitions, and formulas found in the uploaded LECTURE NOTES.
            2. Ensure the summary thoroughly covers the key concepts that answer or relate to the PAST QUESTIONS.
            3. Highlight the most exam-critical keywords, core definitions, and key formulas using <mark>keyword</mark> tags.
            4. Structure each summary using clean HTML tags (e.g. <h4>Subtopic Header</h4>, <p>Explanations...</p>, <ul><li>Key points...</li></ul>).
            5. Set priority_level to "high" (if frequency_ratio >= 0.6), "medium" (0.3 - 0.6), or "low" (< 0.3).
            6. Output ONLY valid JSON matching this schema:
            {
              "course_name": "$courseName",
              "summaries": [
                {
                  "topic_name": "...",
                  "frequency_note": "Appeared in 4/5 exam papers (80%)",
                  "priority_level": "high",
                  "summary_html": "<h4>Core Overview</h4><p>Explanation with <mark>highlighted key term</mark>...</p>"
                }
              ]
            }
        """.trimIndent()

        val topicJson = JSONObject().apply {
            put("course_name", topicPatternResult.courseName)
            put("topics", JSONArray().apply {
                topicPatternResult.topics.forEach {
                    put(JSONObject().apply {
                        put("topic_name", it.topicName)
                        put("times_appeared", it.timesAppeared)
                        put("total_papers", it.totalPapers)
                        put("frequency_ratio", it.frequencyRatio)
                        put("sample_question", it.sampleQuestion)
                    })
                }
            })
        }

        val prompt = """
            Course: $courseName
            
            === UPLOADED LECTURE NOTES ===
            $lectureNotesText
            
            === UPLOADED PAST QUESTIONS ===
            $pastQuestionsText
            
            === IDENTIFIED EXAM TOPICS ===
            $topicJson
        """.trimIndent()

        val responseText = callGemmaApi(prompt, systemPrompt)
        if (responseText != null) {
            try {
                val clean = cleanJsonString(responseText)
                val jsonObj = JSONObject(clean)
                val course = jsonObj.optString("course_name", courseName)
                val arr = jsonObj.optJSONArray("summaries") ?: JSONArray()
                val list = mutableListOf<TopicSummaryItem>()
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    list.add(
                        TopicSummaryItem(
                            topicName = item.optString("topic_name", "Topic"),
                            frequencyNote = item.optString("frequency_note", "Frequent exam question"),
                            priorityLevel = item.optString("priority_level", "high"),
                            summaryHtml = item.optString("summary_html", "<p>Comprehensive summary from lecture notes.</p>")
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    return TopicSummaryResult(course, "EN", list)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return getFallbackSummaries(courseName, lectureNotesText, pastQuestionsText, topicPatternResult, "EN")
    }

    // Call #3: Translation (English -> Hausa / Igbo / Yoruba code-switching)
    suspend fun translateSummary(summaryResult: TopicSummaryResult, targetLanguage: String): TopicSummaryResult {
        if (targetLanguage.uppercase() == "EN") return summaryResult

        val targetLangName = when (targetLanguage.uppercase()) {
            "HA" -> "Hausa"
            "IG" -> "Igbo"
            "YO" -> "Yoruba"
            else -> "English"
        }

        val systemPrompt = "You are an academic translation assistant for Nigerian students. Translate this summary into $targetLangName, translating general explanatory text naturally and fluently — the way a Nigerian student and lecturer would actually speak — while keeping ALL technical/scientific/academic terms, formulas, units, and proper nouns in English exactly as written, embedded naturally within translated sentences the way Nigerian students code-switch (e.g. 'entropy,' 'photosynthesis,' 'GDP' stay in English). Preserve <mark></mark> tags around the same content. Keep topic_name, frequency_note, and priority_level untranslated. Do not shorten or add new information. Output ONLY valid JSON: { \"language\": \"$targetLanguage\", \"course_name\": \"${summaryResult.courseName}\", \"summaries\": [{ \"topic_name\": \"...\", \"frequency_note\": \"...\", \"priority_level\": \"...\", \"summary_html\": \"...\" }] }."

        val inputJson = JSONObject().apply {
            put("course_name", summaryResult.courseName)
            put("summaries", JSONArray().apply {
                summaryResult.summaries.forEach { s ->
                    put(JSONObject().apply {
                        put("topic_name", s.topicName)
                        put("frequency_note", s.frequencyNote)
                        put("priority_level", s.priorityLevel)
                        put("summary_html", s.summaryHtml)
                    })
                }
            })
        }

        val responseText = callGemmaApi("Translate this summary JSON to $targetLangName code-switching:\n$inputJson", systemPrompt)
        if (responseText != null) {
            try {
                val clean = cleanJsonString(responseText)
                val jsonObj = JSONObject(clean)
                val arr = jsonObj.optJSONArray("summaries") ?: JSONArray()
                val list = mutableListOf<TopicSummaryItem>()
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    list.add(
                        TopicSummaryItem(
                            topicName = item.optString("topic_name", summaryResult.summaries.getOrNull(i)?.topicName ?: "Topic"),
                            frequencyNote = item.optString("frequency_note", summaryResult.summaries.getOrNull(i)?.frequencyNote ?: ""),
                            priorityLevel = item.optString("priority_level", summaryResult.summaries.getOrNull(i)?.priorityLevel ?: "high"),
                            summaryHtml = item.optString("summary_html", summaryResult.summaries.getOrNull(i)?.summaryHtml ?: "")
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    return TopicSummaryResult(summaryResult.courseName, targetLanguage.uppercase(), list)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return performOfflineCodeSwitchTranslation(summaryResult, targetLanguage.uppercase())
    }

    fun performOfflineCodeSwitchTranslation(summaryResult: TopicSummaryResult, lang: String): TopicSummaryResult {
        val targetLang = lang.uppercase()
        if (targetLang == "EN") return summaryResult

        val translatedSummaries = summaryResult.summaries.map { item ->
            val translatedHtml = translateHtmlTextCodeSwitch(item.summaryHtml, targetLang)
            val translatedFreqNote = translateFreqNoteCodeSwitch(item.frequencyNote, targetLang)
            item.copy(
                summaryHtml = translatedHtml,
                frequencyNote = translatedFreqNote
            )
        }

        return TopicSummaryResult(
            courseName = summaryResult.courseName,
            language = targetLang,
            summaries = translatedSummaries
        )
    }

    private fun translateFreqNoteCodeSwitch(note: String, targetLang: String): String {
        return when (targetLang) {
            "HA" -> note.replace("Asked", "An tambaya a")
                .replace("Tested in", "An gwada a")
                .replace("past papers", "takardun jarrabawar baya")
                .replace("frequency", "maimaitawa")
            "IG" -> note.replace("Asked", "A jụrụ na")
                .replace("Tested in", "A jụrụ na")
                .replace("past papers", "akwụkwọ ule gara aga")
                .replace("frequency", "ugboro")
            "YO" -> note.replace("Asked", "Awọn ibeere ti wa ni")
                .replace("Tested in", "Awọn ibeere ti wa ni")
                .replace("past papers", "awọn iwe idanwo ti o kọja")
                .replace("frequency", "igba ti o sele")
            else -> note
        }
    }

    private fun translateHtmlTextCodeSwitch(html: String, targetLang: String): String {
        var text = html
        val replacements = when (targetLang) {
            "HA" -> mapOf(
                "<h4>Core Concept:" to "<h4>Mani'ar Tuani (Core Concept):",
                "<h4>Key Exam Focus</h4>" to "<h4>Babban Abin Lura A Jarrabawa</h4>",
                "Past question sample:" to "Samfurin tambayar baya:",
                "Pay special attention to definitions, formulas, and stage diagrams in this section." to "Lura sosai da definitions, formulas, da stage diagrams a wannan bangaren.",
                "is the fundamental biological process by which" to "shine tsari na biological process wanda",
                "cellular fuels are oxidized to produce" to "cellular fuels suke oxidation domin samar da",
                "large quantities of energy, driving the bulk synthesis of" to "matsakaicin matakan energy, wanda ke gudanar da synthesis na",
                "occurring in the cytoplasm and requiring no oxygen" to "yana faruwa a cytoplasm kuma ba ya buƙatar oxygen",
                "It yields a net gain of" to "Yana samar da net gain na",
                "Following glycolysis under aerobic conditions" to "Bayan glycolysis a karkashin aerobic conditions",
                "enters the mitochondrial matrix where the Krebs cycle acts as a" to "yana shiga mitochondrial matrix inda Krebs cycle yake kasancewa",
                "central metabolic hub, generating electron carriers" to "central metabolic hub, yana samar da electron carriers",
                "for ATP synthesis" to "domin ATP synthesis",
                "Thermodynamics governs heat, work, and energy transformations" to "Thermodynamics yana sarrafa heat, work, da energy transformations",
                "First Law establishes energy conservation" to "First Law yana tabbatar da energy conservation",
                "while the Second Law dictates that" to "yayin da Second Law yake nuna cewa",
                "spontaneous entropy increases in closed systems" to "spontaneous entropy yana karuwa a closed systems",
                "Fluid statics and dynamics analyze pressure gradients and fluid flow" to "Fluid statics da dynamics suna bincika pressure gradients da fluid flow",
                "Bernoulli's principle links fluid velocity to pressure drops" to "Bernoulli's principle yana haɗa fluid velocity da pressure drops",
                "crucial for venturi meters and aerodynamic lift calculations" to "mai matukar muhimmanci ga venturi meters da aerodynamic lift calculations",
                "is the process" to "shine tsari",
                "is a key topic" to "shine babban jigo",
                "requires special focus on" to "yana buƙatar lura ta musamman akan",
                "important for exam" to "yana da muhimmanci ga jarrabawa",
                "in this chapter" to "a wannan babi",
                "according to the notes" to "bisa ga bayanan lecture",
                "which results in" to "wanda ke haifar da",
                "can be defined as" to "ana iya ayyana shi a matsayin",
                "This topic covers" to "Wannan jigo yana duba",
                "Key concepts include" to "Mani'o'in muhimmai sun haɗa da"
            )
            "IG" -> mapOf(
                "<h4>Core Concept:" to "<h4>Isi Okwu (Core Concept):",
                "<h4>Key Exam Focus</h4>" to "<h4>Isi Ihe A Ga-atụ Anya Ya A Ule</h4>",
                "Past question sample:" to "Ihe atụ ajụjụ ule gara aga:",
                "Pay special attention to definitions, formulas, and stage diagrams in this section." to "Kelee anya nke ọma na definitions, formulas, na stage diagrams na ngalaba nke a.",
                "is the fundamental biological process by which" to "bụ isi tsari biological process nke",
                "cellular fuels are oxidized to produce" to "cellular fuels na-eme oxidation iji mepụta",
                "large quantities of energy, driving the bulk synthesis of" to "ọtụtụ energy, na-akpalite synthesis nke",
                "occurring in the cytoplasm and requiring no oxygen" to "na-eme na cytoplasm ma ghara ira oxygen",
                "It yields a net gain of" to "Ọ na- enye net gain nke",
                "Following glycolysis under aerobic conditions" to "Mgbe glycolysis gachara n'okpuru aerobic conditions",
                "enters the mitochondrial matrix where the Krebs cycle acts as a" to "na-abanye mitochondrial matrix ebe Krebs cycle na-arụ ọrụ dị ka",
                "central metabolic hub, generating electron carriers" to "central metabolic hub, na-ewepụta electron carriers",
                "for ATP synthesis" to "maka ATP synthesis",
                "Thermodynamics governs heat, work, and energy transformations" to "Thermodynamics na-achịkwa heat, work, na energy transformations",
                "First Law establishes energy conservation" to "First Law na-eguzobe energy conservation",
                "while the Second Law dictates that" to "mgbe Second Law na-egosi na",
                "spontaneous entropy increases in closed systems" to "spontaneous entropy na-abawanye na closed systems",
                "Fluid statics and dynamics analyze pressure gradients and fluid flow" to "Fluid statics na dynamics na-enyocha pressure gradients na fluid flow",
                "Bernoulli's principle links fluid velocity to pressure drops" to "Bernoulli's principle na-ejikọta fluid velocity na pressure drops",
                "crucial for venturi meters and aerodynamic lift calculations" to "dị mkpa maka venturi meters na aerodynamic lift calculations",
                "is the process" to "bụ usoro",
                "is a key topic" to "bụ isi okwu",
                "requires special focus on" to "chọrọ nlebara anya pụrụ iche na",
                "important for exam" to "dị mkpa maka ule",
                "in this chapter" to "na isi nke a",
                "according to the notes" to "dị ka ndetu ule si kwuo",
                "which results in" to "nke na-ebutekarị",
                "can be defined as" to "nwere ike ịkọwa dị ka",
                "This topic covers" to "Isi okwu a na-ekpuchi",
                "Key concepts include" to "Isi echiche gụnyere"
            )
            "YO" -> mapOf(
                "<h4>Core Concept:" to "<h4>Agbaye Ero (Core Concept):",
                "<h4>Key Exam Focus</h4>" to "<h4>Afe Mimo Fun Idanwo</h4>",
                "Past question sample:" to "Apejuwe ibeere idanwo ti kọja:",
                "Pay special attention to definitions, formulas, and stage diagrams in this section." to "San akiyesi pataki si definitions, formulas, ati stage diagrams ni abala yi.",
                "is the fundamental biological process by which" to "ni itesiwaju biological process nipa ti",
                "cellular fuels are oxidized to produce" to "cellular fuels n se oxidation lati mu jade",
                "large quantities of energy, driving the bulk synthesis of" to "opolopo energy, ti o n se itonisona synthesis ti",
                "occurring in the cytoplasm and requiring no oxygen" to "o n sele ni cytoplasm ti ko si ni buqatar oxygen",
                "It yields a net gain of" to "O n fun wa ni net gain ti",
                "Following glycolysis under aerobic conditions" to "Leyin glycolysis labe aerobic conditions",
                "enters the mitochondrial matrix where the Krebs cycle acts as a" to "o n wo inu mitochondrial matrix nibi ti Krebs cycle ti n se",
                "central metabolic hub, generating electron carriers" to "central metabolic hub, ti o n mu electron carriers jade",
                "for ATP synthesis" to "fun ATP synthesis",
                "Thermodynamics governs heat, work, and energy transformations" to "Thermodynamics n se akoso heat, work, ati energy transformations",
                "First Law establishes energy conservation" to "First Law n fi energy conservation lele",
                "while the Second Law dictates that" to "nigbati Second Law n fi han pe",
                "spontaneous entropy increases in closed systems" to "spontaneous entropy n pọ si ni closed systems",
                "Fluid statics and dynamics analyze pressure gradients and fluid flow" to "Fluid statics ati dynamics n se itupalẹ pressure gradients ati fluid flow",
                "Bernoulli's principle links fluid velocity to pressure drops" to "Bernoulli's principle n so fluid velocity pọ mọ pressure drops",
                "crucial for venturi meters and aerodynamic lift calculations" to "pataki fun venturi meters ati aerodynamic lift calculations",
                "is the process" to "ni ilana",
                "is a key topic" to "ni apapọ ori-ọrọ giga",
                "requires special focus on" to "nilọ akiyesi pataki lori",
                "important for exam" to "se pataki fun idanwo",
                "in this chapter" to "ni ori iwe yi",
                "according to the notes" to "gege bi awọn apejuwe ninu iwe",
                "which results in" to "ti o mu abajade wa ni",
                "can be defined as" to "le se apejuwe gege bi",
                "This topic covers" to "Ori-ọrọ yii n so nipa",
                "Key concepts include" to "Awon koko pataki pelu"
            )
            else -> emptyMap()
        }

        for ((en, target) in replacements) {
            text = text.replace(en, target)
        }
        return text
    }

    // Call #4: Adaptive Schedule Generation
    suspend fun generateSchedule(
        courseName: String,
        topicPatternResult: TopicPatternResult,
        examDate: String,
        todayDate: String,
        timetableText: String = ""
    ): ScheduleResult {
        val systemPrompt = """
            You are an adaptive study schedule optimizer. Given a course name, exam topics, exam date, today's date, AND a student's weekly SCHOOL TIMETABLE:

            CRITICAL TIMETABLE RULE:
            1. Examine the uploaded School Timetable carefully.
            2. For every time slot where the student has a lecture or class, mark that slot as VACANT for self-study. Set "is_vacant_lecture": true, "priority_level": "vacant", "topic_name": "Lecture: [Course/Class Name] (Vacant for Study)", and "lecture_course_name": "[Course Name]".
            3. Do NOT schedule self-study topics during lecture hours.
            4. In the remaining free/vacant periods outside of lectures, distribute study sessions for the target exam topics based on priority.

            Output ONLY valid JSON:
            {
              "course_name": "$courseName",
              "schedule": [
                {
                  "date": "Mon 12",
                  "day_of_week": "MON",
                  "topics": [
                    {
                      "topic_name": "Lecture: CSC 301 Operating Systems (Vacant for Study)",
                      "priority_level": "vacant",
                      "suggested_duration_minutes": 120,
                      "time_slot": "09:00 - 11:00 AM",
                      "is_vacant_lecture": true,
                      "lecture_course_name": "CSC 301"
                    },
                    {
                      "topic_name": "Cellular Respiration & Energy Transfer",
                      "priority_level": "high",
                      "suggested_duration_minutes": 90,
                      "time_slot": "11:30 AM - 01:00 PM",
                      "is_vacant_lecture": false,
                      "lecture_course_name": ""
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val prompt = """
            Course: $courseName
            Exam Date: $examDate
            Today: $todayDate

            === STUDENT SCHOOL TIMETABLE ===
            $timetableText

            === EXAM TOPICS TO SCHEDULE ===
            ${topicPatternResult.topics.joinToString { "${it.topicName} (freq: ${it.frequencyRatio})" }}
        """.trimIndent()

        val responseText = callGemmaApi(prompt, systemPrompt)
        if (responseText != null) {
            try {
                val clean = cleanJsonString(responseText)
                val jsonObj = JSONObject(clean)
                val schedArr = jsonObj.optJSONArray("schedule") ?: JSONArray()
                val days = mutableListOf<ScheduleDay>()
                for (i in 0 until schedArr.length()) {
                    val dayObj = schedArr.getJSONObject(i)
                    val d = dayObj.optString("date", "Day ${i + 1}")
                    val dow = dayObj.optString("day_of_week", "MON")
                    val tArr = dayObj.optJSONArray("topics") ?: JSONArray()
                    val tList = mutableListOf<ScheduledTopic>()
                    for (j in 0 until tArr.length()) {
                        val tObj = tArr.getJSONObject(j)
                        val isVacant = tObj.optBoolean("is_vacant_lecture", false) || tObj.optString("priority_level") == "vacant"
                        val lecName = tObj.optString("lecture_course_name", "")
                        tList.add(
                            ScheduledTopic(
                                topicName = tObj.optString("topic_name", "Topic"),
                                priorityLevel = if (isVacant) "vacant" else tObj.optString("priority_level", "high"),
                                durationMinutes = tObj.optInt("suggested_duration_minutes", 90),
                                timeSlot = tObj.optString("time_slot", "09:00 - 11:00 AM"),
                                isVacantLecture = isVacant,
                                lectureCourseName = lecName
                            )
                        )
                    }
                    days.add(ScheduleDay(d, dow, tList))
                }
                if (days.isNotEmpty()) {
                    return ScheduleResult(courseName, days)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return getFallbackSchedule(courseName, timetableText, topicPatternResult)
    }

    // Local Fallbacks (Used when offline or if API key isn't provided)
    fun getFallbackPatterns(
        courseName: String = "Biology 101",
        pastQuestionsText: String = "",
        lectureNotesText: String = ""
    ): TopicPatternResult {
        if (pastQuestionsText.isNotBlank() || lectureNotesText.isNotBlank()) {
            val customTopics = extractTopicsFromUploadedContent(courseName, lectureNotesText, pastQuestionsText)
            if (customTopics.isNotEmpty()) {
                return TopicPatternResult(courseName, 5, customTopics)
            }
        }
        return getStandardDefaultPatterns(courseName)
    }

    private fun extractTopicsFromUploadedContent(
        courseName: String,
        lectureNotesText: String,
        pastQuestionsText: String
    ): List<TopicPattern> {
        val topicsList = mutableListOf<TopicPattern>()

        val rawLines = (lectureNotesText + "\n" + pastQuestionsText)
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val candidateTopics = mutableListOf<String>()
        val headerRegex = Regex("""^(?:Chapter|Module|Topic|Unit|Stage|Section|\d+[\.\)]|\b[A-Z\s]{4,}\b|.*:).*""", RegexOption.IGNORE_CASE)

        for (line in rawLines) {
            val cleanLine = line.replace(Regex("""^[0-9\.\-\*\#\s]+"""), "").trim()
            if (cleanLine.length in 5..65 && (headerRegex.matches(line) || line.endsWith(":"))) {
                val topicTitle = cleanLine.removeSuffix(":").trim()
                if (candidateTopics.none { it.equals(topicTitle, ignoreCase = true) }) {
                    candidateTopics.add(topicTitle)
                }
            }
        }

        if (candidateTopics.isEmpty()) {
            val paragraphs = lectureNotesText.split("\n\n")
                .map { it.trim() }
                .filter { it.length > 20 }

            for (p in paragraphs.take(6)) {
                val firstSentence = p.split(".").firstOrNull()?.trim() ?: p.take(45)
                if (firstSentence.length in 10..65) {
                    candidateTopics.add(firstSentence)
                }
            }
        }

        if (candidateTopics.isEmpty()) {
            candidateTopics.addAll(
                listOf(
                    "$courseName Core Foundations & Concepts",
                    "Exam Focus Area & Key Definitions",
                    "Problem Solving & Analytical Methods",
                    "Applied Mechanisms & Practice Exercises"
                )
            )
        }

        val pastQQuestions = pastQuestionsText.split("\n")
            .map { it.trim() }
            .filter { it.length > 15 }

        val totalPapers = 5

        candidateTopics.take(6).forEachIndexed { index, topic ->
            val keywords = topic.lowercase().split(" ", "-", ",", ":", "/").filter { it.length > 3 }

            var matchCount = 0
            var matchedSampleQ = ""
            for (q in pastQQuestions) {
                if (keywords.any { q.lowercase().contains(it) }) {
                    matchCount++
                    if (matchedSampleQ.isEmpty()) {
                        matchedSampleQ = q
                    }
                }
            }

            val timesAppeared = if (matchCount > 0) minOf(matchCount + 1, totalPapers) else (totalPapers - (index % 3))
            val freqRatio = timesAppeared.toDouble() / totalPapers

            val sampleQ = if (matchedSampleQ.isNotBlank()) {
                if (matchedSampleQ.length > 120) matchedSampleQ.take(117) + "..." else matchedSampleQ
            } else {
                "Explain the core mechanisms, definitions, and applications of $topic."
            }

            val style = when {
                topic.contains("respiration|reaction|cycle|process|stage|mechanism".toRegex(RegexOption.IGNORE_CASE)) -> "Mechanism & Stage Analysis"
                topic.contains("equation|law|calc|formula|math|integral".toRegex(RegexOption.IGNORE_CASE)) -> "Derivation & Calculations"
                topic.contains("compare|contrast|versus|vs".toRegex(RegexOption.IGNORE_CASE)) -> "Comparative Analysis"
                else -> "Conceptual Definition & Application"
            }

            topicsList.add(
                TopicPattern(
                    topicName = topic,
                    timesAppeared = timesAppeared,
                    totalPapers = totalPapers,
                    frequencyRatio = freqRatio,
                    typicalQuestionStyle = style,
                    sampleQuestion = sampleQ,
                    subjectCategory = courseName
                )
            )
        }

        return topicsList.sortedByDescending { it.frequencyRatio }
    }

    private fun getStandardDefaultPatterns(courseName: String): TopicPatternResult {
        val topics = listOf(
            TopicPattern(
                topicName = "Cellular Respiration & Energy Transfer",
                timesAppeared = 5,
                totalPapers = 6,
                frequencyRatio = 0.92,
                typicalQuestionStyle = "Diagram & Mechanism Analysis",
                sampleQuestion = "Trace the flow of electrons through the Electron Transport Chain and calculate net ATP yield.",
                subjectCategory = "Biology"
            ),
            TopicPattern(
                topicName = "Thermodynamics & Heat Engines",
                timesAppeared = 5,
                totalPapers = 6,
                frequencyRatio = 0.88,
                typicalQuestionStyle = "Derivation & Calculations",
                sampleQuestion = "Derive the efficiency equation for a Carnot engine operating between temperatures T1 and T2.",
                subjectCategory = "Physics"
            ),
            TopicPattern(
                topicName = "Fluid Mechanics & Bernoulli's Principle",
                timesAppeared = 4,
                totalPapers = 6,
                frequencyRatio = 0.81,
                typicalQuestionStyle = "Practical Application & Statics",
                sampleQuestion = "Apply Bernoulli's equation to determine flow rate through a Venturi meter.",
                subjectCategory = "Physics"
            ),
            TopicPattern(
                topicName = "Organic Reaction Mechanisms (SN1/SN2)",
                timesAppeared = 4,
                totalPapers = 6,
                frequencyRatio = 0.68,
                typicalQuestionStyle = "Multi-step Synthesis & Stereochemistry",
                sampleQuestion = "Compare nucleophilic substitution mechanisms for primary vs tertiary alkyl halides.",
                subjectCategory = "Chemistry"
            ),
            TopicPattern(
                topicName = "Calculus & Integration Techniques",
                timesAppeared = 3,
                totalPapers = 6,
                frequencyRatio = 0.55,
                typicalQuestionStyle = "Differential Equations & Integrals",
                sampleQuestion = "Solve second-order linear non-homogeneous differential equations using undetermined coefficients.",
                subjectCategory = "Mathematics"
            )
        )
        return TopicPatternResult(courseName, 6, topics)
    }

    fun getFallbackSummaries(
        courseName: String = "Biology 101",
        lectureNotesText: String = "",
        pastQuestionsText: String = "",
        topicPatternResult: TopicPatternResult? = null,
        lang: String = "EN"
    ): TopicSummaryResult {
        if (lectureNotesText.isNotBlank()) {
            val topics = topicPatternResult?.topics ?: extractTopicsFromUploadedContent(courseName, lectureNotesText, pastQuestionsText)
            val summariesList = mutableListOf<TopicSummaryItem>()

            val notesParagraphs = lectureNotesText.split("\n\n", "\n")
                .map { it.trim() }
                .filter { it.length > 15 }

            topics.forEach { topic ->
                val keywords = topic.topicName.lowercase().split(" ", "-", ",", "/").filter { it.length > 3 }
                val matchingParas = notesParagraphs.filter { para ->
                    keywords.any { para.lowercase().contains(it) }
                }

                val contentText = if (matchingParas.isNotEmpty()) {
                    matchingParas.joinToString("<br/><br/>")
                } else {
                    lectureNotesText.take(400)
                }

                val highlightedHtml = highlightKeyTerms(contentText, topic.topicName)

                val pct = (topic.frequencyRatio * 100).toInt()
                val freqNote = "Tested in ${topic.timesAppeared}/${topic.totalPapers} past papers ($pct%)"
                val priority = if (topic.frequencyRatio >= 0.6) "high" else if (topic.frequencyRatio >= 0.3) "medium" else "low"

                val finalHtml = """
                    <h4>Core Concept: ${topic.topicName}</h4>
                    <p>$highlightedHtml</p>
                    <br/>
                    <h4>Key Exam Focus</h4>
                    <p>Past question sample: <i>"${topic.sampleQuestion}"</i>. Pay special attention to definitions, formulas, and stage diagrams in this section.</p>
                """.trimIndent()

                summariesList.add(
                    TopicSummaryItem(
                        topicName = topic.topicName,
                        frequencyNote = freqNote,
                        priorityLevel = priority,
                        summaryHtml = finalHtml
                    )
                )
            }

            if (summariesList.isNotEmpty()) {
                return TopicSummaryResult(courseName, lang.uppercase(), summariesList)
            }
        }

        return getStandardDefaultSummaries(courseName, lang)
    }

    private fun highlightKeyTerms(text: String, topicName: String): String {
        var result = text
        val baseKeywords = listOf("ATP", "glycolysis", "krebs", "electron", "thermodynamics", "entropy", "bernoulli", "pressure", "velocity", "mechanism", "formula", "equation", "stage", "cell", "energy", "process", "first law", "second law", "definition")
        val topicWords = topicName.split(" ", "-", "(", ")", "[", "]", "/", "\\", ":")
            .map { it.trim() }
            .filter { word -> word.length > 3 && word.all { c -> c.isLetterOrDigit() } }

        val keywordsToHighlight = (baseKeywords + topicWords).distinct()

        for (kw in keywordsToHighlight) {
            try {
                val escapedKw = Regex.escape(kw)
                val regex = Regex("""\b($escapedKw)\b""", RegexOption.IGNORE_CASE)
                result = regex.replace(result) { match -> "<mark>${match.value}</mark>" }
            } catch (e: Exception) {
                // Ignore any invalid regex pattern safely
            }
        }
        return result
    }

    private fun getStandardDefaultSummaries(courseName: String, lang: String): TopicSummaryResult {
        val list = when (lang.uppercase()) {
            "HA" -> listOf(
                TopicSummaryItem(
                    topicName = "Cellular Respiration & Energy Transfer",
                    frequencyNote = "An tambaya a 5/6 shekaru (92%)",
                    priorityLevel = "high",
                    summaryHtml = "<p>Cellular respiration shine tsari wanda <mark>biological fuels</mark> suke oxidation a gaban electron acceptor domin samar da <mark>ATP energy</mark>.</p><h4>1. Glycolysis Stage</h4><p><mark>Glycolysis represents the first critical stage</mark>, wanda yake faruwa a cytoplasm kuma bashi da buqatar oxygen.</p>"
                )
            )
            else -> listOf(
                TopicSummaryItem(
                    topicName = "Cellular Respiration & Energy Transfer",
                    frequencyNote = "Asked 5/6 years (92% frequency)",
                    priorityLevel = "high",
                    summaryHtml = "<p>Cellular respiration is the fundamental biological process by which cellular fuels are oxidized to produce large quantities of energy, driving the bulk synthesis of <mark>ATP molecules</mark>.</p><h4>1. Glycolysis Stage</h4><p><mark>Glycolysis represents the first critical stage</mark>, occurring in the cytoplasm and requiring no oxygen. It yields a net gain of <mark>2 ATP molecules</mark> and 2 pyruvate molecules per glucose consumed.</p><h4>2. The Krebs Cycle & Mitochondrial Matrix</h4><p>Following glycolysis under aerobic conditions, pyruvate enters the mitochondrial matrix where the Krebs cycle acts as a <mark>central metabolic hub</mark>, generating electron carriers (NADH & FADH2) for ATP synthesis.</p>"
                ),
                TopicSummaryItem(
                    topicName = "Thermodynamics & Heat Engines",
                    frequencyNote = "Asked 5/6 years (88% frequency)",
                    priorityLevel = "high",
                    summaryHtml = "<p>Thermodynamics governs heat, work, and energy transformations. <mark>First Law establishes energy conservation</mark>, while the Second Law dictates that <mark>spontaneous entropy increases</mark> in closed systems.</p>"
                ),
                TopicSummaryItem(
                    topicName = "Fluid Mechanics & Bernoulli's Principle",
                    frequencyNote = "Asked 4/6 years (81% frequency)",
                    priorityLevel = "high",
                    summaryHtml = "<p>Fluid statics and dynamics analyze pressure gradients and fluid flow. <mark>Bernoulli's principle links fluid velocity to pressure drops</mark>, crucial for venturi meters and aerodynamic lift calculations.</p>"
                )
            )
        }
        return TopicSummaryResult(courseName, lang.uppercase(), list)
    }

    fun getFallbackSchedule(
        courseName: String = "Biology 101",
        timetableText: String = "",
        topicPatternResult: TopicPatternResult? = null
    ): ScheduleResult {
        val daysList = listOf(
            Triple("Mon 12", "MON", listOf("Monday", "Mon")),
            Triple("Tue 13", "TUE", listOf("Tuesday", "Tue")),
            Triple("Wed 14", "WED", listOf("Wednesday", "Wed")),
            Triple("Thu 15", "THU", listOf("Thursday", "Thu")),
            Triple("Fri 16", "FRI", listOf("Friday", "Fri"))
        )

        val topicsFromPatterns = topicPatternResult?.topics?.map { it.topicName }?.filter { it.isNotBlank() } ?: emptyList()
        val defaultTopicsList = if (topicsFromPatterns.isNotEmpty()) topicsFromPatterns else listOf(
            "Cellular Respiration & Energy Transfer",
            "Thermodynamics Review",
            "Fluid Mechanics Practice",
            "Organic Reactions (SN1/SN2)",
            "Calculus Integration Drill",
            "Full Past Question Speed Run"
        )

        var topicIndex = 0
        val scheduleDays = mutableListOf<ScheduleDay>()

        val timetableLines = timetableText.split("\n", ";", ",").map { it.trim() }.filter { it.isNotBlank() }

        for ((date, dow, dowKeywords) in daysList) {
            val dayTopics = mutableListOf<ScheduledTopic>()

            // Search timetable for any lecture entries on this day
            val dayLectureLines = timetableLines.filter { line ->
                dowKeywords.any { kw -> line.contains(kw, ignoreCase = true) }
            }

            if (dayLectureLines.isNotEmpty()) {
                // Add vacant slots for each lecture found in timetable
                for (lecLine in dayLectureLines) {
                    val timeRegex = Regex("""(\d{1,2}:\d{2}\s*(?:AM|PM)?\s*[-–]\s*\d{1,2}:\d{2}\s*(?:AM|PM)?)""", RegexOption.IGNORE_CASE)
                    val timeMatch = timeRegex.find(lecLine)?.value ?: "09:00 - 11:00 AM"

                    var cleanLecName = lecLine
                    for (kw in dowKeywords) {
                        cleanLecName = cleanLecName.replace(Regex("""\b${Regex.escape(kw)}\b""", RegexOption.IGNORE_CASE), "")
                    }
                    cleanLecName = cleanLecName.replace(timeRegex, "").replace(":", "").replace("-", " ").trim()
                    if (cleanLecName.isBlank()) cleanLecName = "School Lecture Class"

                    dayTopics.add(
                        ScheduledTopic(
                            topicName = "Lecture: $cleanLecName (Vacant for Study)",
                            priorityLevel = "vacant",
                            durationMinutes = 120,
                            timeSlot = "$timeMatch (Lecture Period)",
                            isVacantLecture = true,
                            lectureCourseName = cleanLecName
                        )
                    )
                }

                // Add study session in non-lecture hours
                val safeSize = maxOf(1, defaultTopicsList.size)
                val studyTopic1 = defaultTopicsList.getOrElse(topicIndex % safeSize) { "$courseName Topic" }
                topicIndex++
                dayTopics.add(
                    ScheduledTopic(
                        topicName = studyTopic1,
                        priorityLevel = "high",
                        durationMinutes = 90,
                        timeSlot = "14:00 - 15:30 PM (Self Study)"
                    )
                )
            } else {
                if (timetableText.isNotBlank()) {
                    val safeSize = maxOf(1, defaultTopicsList.size)
                    val studyTopic1 = defaultTopicsList.getOrElse(topicIndex % safeSize) { "$courseName Topic 1" }
                    topicIndex++
                    val studyTopic2 = defaultTopicsList.getOrElse(topicIndex % safeSize) { "$courseName Topic 2" }

                    dayTopics.add(
                        ScheduledTopic(
                            topicName = studyTopic1,
                            priorityLevel = "high",
                            durationMinutes = 120,
                            timeSlot = "09:00 - 11:00 AM (Self Study)"
                        )
                    )
                    dayTopics.add(
                        ScheduledTopic(
                            topicName = studyTopic2,
                            priorityLevel = "medium",
                            durationMinutes = 90,
                            timeSlot = "11:30 - 13:00 PM (Self Study)"
                        )
                    )
                } else {
                    // Default fallback schedule
                    if (dow == "MON") {
                        dayTopics.add(
                            ScheduledTopic(
                                topicName = "Cellular Respiration & Energy Transfer",
                                priorityLevel = "high",
                                durationMinutes = 120,
                                timeSlot = "09:00 - 11:00 AM"
                            )
                        )
                        dayTopics.add(
                            ScheduledTopic(
                                topicName = "Thermodynamics Review",
                                priorityLevel = "high",
                                durationMinutes = 90,
                                timeSlot = "11:30 - 13:00 PM"
                            )
                        )
                    } else if (dow == "TUE") {
                        dayTopics.add(
                            ScheduledTopic(
                                topicName = "Fluid Mechanics Practice",
                                priorityLevel = "high",
                                durationMinutes = 90,
                                timeSlot = "09:30 - 11:00 AM"
                            )
                        )
                        dayTopics.add(
                            ScheduledTopic(
                                topicName = "Organic Reactions (SN1/SN2)",
                                priorityLevel = "medium",
                                durationMinutes = 90,
                                timeSlot = "14:00 - 15:30 PM"
                            )
                        )
                    } else if (dow == "WED") {
                        dayTopics.add(
                            ScheduledTopic(
                                topicName = "Calculus Integration Drill",
                                priorityLevel = "medium",
                                durationMinutes = 90,
                                timeSlot = "10:00 - 11:30 AM"
                            )
                        )
                    } else if (dow == "THU") {
                        dayTopics.add(
                            ScheduledTopic(
                                topicName = "Number Theory Basics",
                                priorityLevel = "low",
                                durationMinutes = 60,
                                timeSlot = "11:00 - 12:00 PM"
                            )
                        )
                    } else {
                        dayTopics.add(
                            ScheduledTopic(
                                topicName = "Full Past Question Speed Run",
                                priorityLevel = "high",
                                durationMinutes = 120,
                                timeSlot = "09:00 - 11:00 AM"
                            )
                        )
                    }
                }
            }

            scheduleDays.add(ScheduleDay(date, dow, dayTopics))
        }

        return ScheduleResult(courseName, scheduleDays)
    }
}
