package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiRepository"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val topicTag: String,
)

data class PaperSection(
    val sectionTitle: String,
    val instructions: String,
    val questions: List<PaperQuestionItem>,
)

data class PaperQuestionItem(
    val number: String,
    val prompt: String,
    val marks: Int,
    val internalChoice: String?,
    val answerOutline: String,
)

data class GeneratedQuestionPaper(
    val paperTitle: String,
    val boardOrExam: String,
    val totalMarks: Int,
    val durationMinutes: Int,
    val disclaimer: String,
    val sections: List<PaperSection>,
)

data class PlannedSession(
    val timeSlot: String,
    val subject: String,
    val title: String,
    val difficulty: String,
    val priority: String,
    val xpReward: Int,
)

data class CareerRoadmapResult(
    val recommendedRole: String,
    val fitSummary: String,
    val requiredSkills: List<String>,
    val entranceExamsOrCerts: List<String>,
    val milestones: List<String>,
)

data class ChatTurn(
    val isUser: Boolean,
    val text: String,
)

data class ParsedJobNoticeResult(
    val companyOrDept: String,
    val postName: String,
    val sector: String,
    val qualifications: String,
    val ageLimit: String,
    val salary: String,
    val vacancies: String,
    val location: String,
    val workMode: String,
    val applicationFee: String,
    val startDate: String,
    val lastDate: String,
    val deadlineIsoDate: String,
    val selectionProcess: String,
    val officialLink: String,
    val publishedDate: String,
    val verificationAdvisory: String,
)

class AiRepository {

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String? = null,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstructionText?.let { text ->
            content { text(text) }
        },
    )

    private val primaryGeneralModel by lazy {
        createTextModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackGeneralModel by lazy {
        createTextModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear MCQ stem"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices",
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index 0..3"),
                        "explanation" to Schema.string(description = "Concise concept explanation"),
                        "topicTag" to Schema.string(description = "Subtopic name"),
                    ),
                ),
            ),
        ),
    )

    private fun quizConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL_NAME, generationConfig = quizConfig(ThinkingLevel.LOW))
    }
    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL_NAME, generationConfig = quizConfig(ThinkingLevel.MINIMAL))
    }

    private val paperSchema = Schema.obj(
        properties = mapOf(
            "paperTitle" to Schema.string(),
            "boardOrExam" to Schema.string(),
            "totalMarks" to Schema.integer(),
            "durationMinutes" to Schema.integer(),
            "disclaimer" to Schema.string(),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sectionTitle" to Schema.string(),
                        "instructions" to Schema.string(),
                        "questions" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "number" to Schema.string(),
                                    "prompt" to Schema.string(),
                                    "marks" to Schema.integer(),
                                    "internalChoice" to Schema.string(nullable = true),
                                    "answerOutline" to Schema.string(),
                                ),
                                optionalProperties = listOf("internalChoice"),
                            ),
                        ),
                    ),
                ),
            ),
        ),
    )

    private fun paperConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = paperSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryPaperModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL_NAME, generationConfig = paperConfig(ThinkingLevel.LOW))
    }
    private val fallbackPaperModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL_NAME, generationConfig = paperConfig(ThinkingLevel.MINIMAL))
    }

    private val studyPlanSchema = Schema.obj(
        properties = mapOf(
            "sessions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timeSlot" to Schema.string(),
                        "subject" to Schema.string(),
                        "title" to Schema.string(),
                        "difficulty" to Schema.string(),
                        "priority" to Schema.string(),
                        "xpReward" to Schema.integer(),
                    ),
                ),
            ),
        ),
    )

    private fun studyPlanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studyPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL_NAME, generationConfig = studyPlanConfig(ThinkingLevel.LOW))
    }
    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL_NAME, generationConfig = studyPlanConfig(ThinkingLevel.MINIMAL))
    }

    private val careerSchema = Schema.obj(
        properties = mapOf(
            "recommendedRole" to Schema.string(),
            "fitSummary" to Schema.string(),
            "requiredSkills" to Schema.array(items = Schema.string()),
            "entranceExamsOrCerts" to Schema.array(items = Schema.string()),
            "milestones" to Schema.array(items = Schema.string()),
        ),
    )

    private fun careerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = careerSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCareerModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL_NAME, generationConfig = careerConfig(ThinkingLevel.LOW))
    }
    private val fallbackCareerModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL_NAME, generationConfig = careerConfig(ThinkingLevel.MINIMAL))
    }

    private val jobNoticeSchema = Schema.obj(
        properties = mapOf(
            "companyOrDept" to Schema.string(),
            "postName" to Schema.string(),
            "sector" to Schema.string(),
            "qualifications" to Schema.string(),
            "ageLimit" to Schema.string(),
            "salary" to Schema.string(),
            "vacancies" to Schema.string(),
            "location" to Schema.string(),
            "workMode" to Schema.string(),
            "applicationFee" to Schema.string(),
            "startDate" to Schema.string(),
            "lastDate" to Schema.string(),
            "deadlineIsoDate" to Schema.string(description = "YYYY-MM-DD if stated, else empty string"),
            "selectionProcess" to Schema.string(),
            "officialLink" to Schema.string(),
            "publishedDate" to Schema.string(),
            "verificationAdvisory" to Schema.string(),
        ),
    )

    private fun jobNoticeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = jobNoticeSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryJobNoticeModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL_NAME, generationConfig = jobNoticeConfig(ThinkingLevel.LOW))
    }
    private val fallbackJobNoticeModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL_NAME, generationConfig = jobNoticeConfig(ThinkingLevel.MINIMAL))
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryGeneralModel,
        fallback: GenerativeModel = fallbackGeneralModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamPrompt(
        prompt: String,
        systemInstruction: String? = null,
    ): Flow<String> = flow {
        val primary = if (systemInstruction == null) {
            primaryGeneralModel
        } else {
            createTextModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, systemInstruction)
        }
        val fallback = if (systemInstruction == null) {
            fallbackGeneralModel
        } else {
            createTextModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, systemInstruction)
        }

        val fullText = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }
    }

    fun streamMentorChat(
        systemInstruction: String,
        history: List<ChatTurn>,
        userMessage: String,
    ): Flow<String> = flow {
        val primary = createTextModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, systemInstruction)
        val fallback = createTextModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, systemInstruction)
        val sdkHistory: List<Content> = history.takeLast(12).map { turn ->
            content(if (turn.isUser) "user" else "model") { text(turn.text) }
        }

        val reply = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (reply.isBlank()) {
            throw IllegalStateException("Mentor returned an empty response.")
        }
    }

    suspend fun generateQuiz(
        subject: String,
        topic: String,
        examTarget: String,
        difficulty: String,
        count: Int = 5,
        mentorInstruction: String? = null,
    ): List<QuizQuestion> {
        val prompt = """
            Generate $count high-quality multiple-choice questions for an Indian student.
            Exam / Board Target: $examTarget
            Subject: $subject
            Chapter / Topic: $topic
            Difficulty: $difficulty
            Each question must have exactly 4 distinct options, a valid correctIndex (0-3),
            a concise concept explanation reflecting your active mentor personality & language preferences, and a subtopic tag.
        """.trimIndent()

        val primary = if (mentorInstruction.isNullOrBlank()) primaryQuizModel else {
            Firebase.ai.generativeModel(
                PRIMARY_MODEL_NAME,
                generationConfig = quizConfig(ThinkingLevel.LOW),
                systemInstruction = content { text(mentorInstruction) },
            )
        }
        val fallback = if (mentorInstruction.isNullOrBlank()) fallbackQuizModel else {
            Firebase.ai.generativeModel(
                FALLBACK_MODEL_NAME,
                generationConfig = quizConfig(ThinkingLevel.MINIMAL),
                systemInstruction = content { text(mentorInstruction) },
            )
        }

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Empty quiz JSON")

        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("questions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("options")
            val options = (0 until optsArr.length()).map { j -> optsArr.getString(j) }
            QuizQuestion(
                question = obj.getString("question"),
                options = options,
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0)),
                explanation = obj.optString("explanation", ""),
                topicTag = obj.optString("topicTag", topic),
            )
        }
    }

    suspend fun generateQuestionPaper(
        boardOrExam: String,
        subject: String,
        chapters: String,
        totalMarks: Int,
        durationMinutes: Int,
        difficulty: String,
        includeInternalChoices: Boolean,
        mentorInstruction: String? = null,
    ): GeneratedQuestionPaper {
        val prompt = """
            Create an original practice model question paper matching official Indian board/university pattern.
            Board / University / Exam: $boardOrExam
            Subject: $subject
            Chapters Covered: $chapters
            Total Marks: $totalMarks
            Duration Minutes: $durationMinutes
            Difficulty: $difficulty
            Include Internal Choices: $includeInternalChoices
            Include clear sections (e.g., Section A MCQs/1-Mark, Section B Short Answer, Section C Long Answer),
            exact marks per question summing cleanly to $totalMarks, and a structured answerOutline for every question.
            In the disclaimer field, clearly state that this is a practice model paper and never claims questions will appear in actual exams.
        """.trimIndent()

        val primary = if (mentorInstruction.isNullOrBlank()) primaryPaperModel else {
            Firebase.ai.generativeModel(
                PRIMARY_MODEL_NAME,
                generationConfig = paperConfig(ThinkingLevel.LOW),
                systemInstruction = content { text(mentorInstruction) },
            )
        }
        val fallback = if (mentorInstruction.isNullOrBlank()) fallbackPaperModel else {
            Firebase.ai.generativeModel(
                FALLBACK_MODEL_NAME,
                generationConfig = paperConfig(ThinkingLevel.MINIMAL),
                systemInstruction = content { text(mentorInstruction) },
            )
        }

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Empty question paper JSON")

        val root = JSONObject(jsonStr)
        val sectionsArr = root.getJSONArray("sections")
        val sections = (0 until sectionsArr.length()).map { sIdx ->
            val secObj = sectionsArr.getJSONObject(sIdx)
            val qArr = secObj.getJSONArray("questions")
            val questions = (0 until qArr.length()).map { qIdx ->
                val qObj = qArr.getJSONObject(qIdx)
                PaperQuestionItem(
                    number = qObj.optString("number", "${qIdx + 1}"),
                    prompt = qObj.getString("prompt"),
                    marks = qObj.optInt("marks", 2),
                    internalChoice = qObj.optString("internalChoice").takeIf { it.isNotBlank() && it != "null" },
                    answerOutline = qObj.optString("answerOutline", ""),
                )
            }
            PaperSection(
                sectionTitle = secObj.getString("sectionTitle"),
                instructions = secObj.optString("instructions", ""),
                questions = questions,
            )
        }
        return GeneratedQuestionPaper(
            paperTitle = root.optString("paperTitle", "$subject Model Question Paper"),
            boardOrExam = root.optString("boardOrExam", boardOrExam),
            totalMarks = root.optInt("totalMarks", totalMarks),
            durationMinutes = root.optInt("durationMinutes", durationMinutes),
            disclaimer = root.optString(
                "disclaimer",
                "Practice model paper aligned to syllabus pattern; not a prediction of actual exam questions.",
            ),
            sections = sections,
        )
    }

    suspend fun generateStudyPlan(
        profileSummary: String,
        goal: String,
        hoursPerDay: Int,
        planHorizon: String,
        mentorInstruction: String? = null,
    ): List<PlannedSession> {
        val prompt = """
            Build an adaptive $planHorizon study schedule for an Indian student.
            Student Context: $profileSummary
            Goal / Exam Date: $goal
            Available Study Hours Per Day: $hoursPerDay
            Return 5 to 6 focused study sessions with realistic timeSlot labels, subject, specific topic title,
            difficulty (EASY, MEDIUM, or HARD), priority (HIGH, MEDIUM, or LOW), and xpReward (15 to 60).
        """.trimIndent()

        val primary = if (mentorInstruction.isNullOrBlank()) primaryPlanModel else {
            Firebase.ai.generativeModel(
                PRIMARY_MODEL_NAME,
                generationConfig = studyPlanConfig(ThinkingLevel.LOW),
                systemInstruction = content { text(mentorInstruction) },
            )
        }
        val fallback = if (mentorInstruction.isNullOrBlank()) fallbackPlanModel else {
            Firebase.ai.generativeModel(
                FALLBACK_MODEL_NAME,
                generationConfig = studyPlanConfig(ThinkingLevel.MINIMAL),
                systemInstruction = content { text(mentorInstruction) },
            )
        }

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Empty study plan JSON")

        val arr = JSONObject(jsonStr).getJSONArray("sessions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            PlannedSession(
                timeSlot = obj.optString("timeSlot", "Evening Slot"),
                subject = obj.optString("subject", "General"),
                title = obj.optString("title", "Focused Revision"),
                difficulty = obj.optString("difficulty", "MEDIUM").uppercase(),
                priority = obj.optString("priority", "MEDIUM").uppercase(),
                xpReward = obj.optInt("xpReward", 25).coerceIn(10, 100),
            )
        }
    }

    suspend fun generateCareerRoadmap(
        qualification: String,
        interests: String,
        skills: String,
        preferredLocation: String,
        mentorInstruction: String? = null,
    ): CareerRoadmapResult {
        val prompt = """
            Generate a personalized Indian & global career guidance roadmap.
            Current Qualification: $qualification
            Interests & Goals: $interests
            Current Skills: $skills
            Region / Preference: $preferredLocation
            Provide a top recommendedRole, fitSummary, 5 concrete requiredSkills,
            relevant entranceExamsOrCerts, and 5 sequential milestones.
        """.trimIndent()

        val primary = if (mentorInstruction.isNullOrBlank()) primaryCareerModel else {
            Firebase.ai.generativeModel(
                PRIMARY_MODEL_NAME,
                generationConfig = careerConfig(ThinkingLevel.LOW),
                systemInstruction = content { text(mentorInstruction) },
            )
        }
        val fallback = if (mentorInstruction.isNullOrBlank()) fallbackCareerModel else {
            Firebase.ai.generativeModel(
                FALLBACK_MODEL_NAME,
                generationConfig = careerConfig(ThinkingLevel.MINIMAL),
                systemInstruction = content { text(mentorInstruction) },
            )
        }

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Empty career roadmap JSON")

        val obj = JSONObject(jsonStr)
        fun readList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).map { arr.getString(it) }
        }
        return CareerRoadmapResult(
            recommendedRole = obj.optString("recommendedRole", "AI & Software Systems Engineer"),
            fitSummary = obj.optString("fitSummary", ""),
            requiredSkills = readList("requiredSkills"),
            entranceExamsOrCerts = readList("entranceExamsOrCerts"),
            milestones = readList("milestones"),
        )
    }

    fun streamUnlimitedLabExperiment(
        discipline: String,
        eraOrLevel: String,
        experimentTopic: String,
        parametersOrHypothesis: String,
        mentorInstruction: String,
    ): Flow<String> {
        val prompt = """
            Design and run a complete Virtual Scientific Laboratory Practical Workbench for ANY experiment since the discovery of science.
            Discipline: $discipline
            Era / Academic Level: $eraOrLevel
            Experiment / Practical / Historical Discovery: $experimentTopic
            Custom Parameters / Hypothesis / Reagents: ${parametersOrHypothesis.ifBlank { "Standard canonical laboratory setup" }}

            Structure the Virtual Lab Report clearly:
            1. Historical Discovery & Scientific Principle (pioneer, year/era, fundamental laws & equations)
            2. Apparatus, Chemicals / Specimen & Safety Precautions (clearly state virtual simulation safety boundaries)
            3. Step-by-Step Experimental Procedure
            4. Simulated Observation Table & Quantitative Calculation (realistic values + formulas + units)
            5. Sources of Error, Real-World Applications & 2 Viva Questions with Answers
        """.trimIndent()
        return streamPrompt(prompt, mentorInstruction)
    }

    suspend fun parseJobNotice(
        rawNoticeText: String,
        targetLanguage: String = "English",
    ): ParsedJobNoticeResult {
        val prompt = """
            Parse this user-provided Indian/global recruitment notice strictly from the supplied text.
            Output readable details translated/summarized clearly in: $targetLanguage.
            CRITICAL ANTI-HALLUCINATION RULE:
            - Extract ONLY facts explicitly present in the pasted notice text.
            - NEVER invent salaries, vacancy counts, deadlines, fees, or URLs.
            - If any field is missing from the input text, set it to "Not stated in notice — verify on official portal" (and set deadlineIsoDate to "" if no explicit YYYY-MM-DD last date exists).
            - In verificationAdvisory, warn clearly if links look unofficial or request money.

            Pasted Notice Text:
            $rawNoticeText
        """.trimIndent()

        val jsonStr = runWithFallback(primaryJobNoticeModel, fallbackJobNoticeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Empty job notice JSON")
        val obj = JSONObject(jsonStr)
        val missing = "Not stated in notice — verify on official portal"
        return ParsedJobNoticeResult(
            companyOrDept = obj.optString("companyOrDept", missing).ifBlank { missing },
            postName = obj.optString("postName", missing).ifBlank { missing },
            sector = obj.optString("sector", "Private Sector").ifBlank { "Private Sector" },
            qualifications = obj.optString("qualifications", missing).ifBlank { missing },
            ageLimit = obj.optString("ageLimit", missing).ifBlank { missing },
            salary = obj.optString("salary", missing).ifBlank { missing },
            vacancies = obj.optString("vacancies", missing).ifBlank { missing },
            location = obj.optString("location", "India").ifBlank { "India" },
            workMode = obj.optString("workMode", "Full-Time").ifBlank { "Full-Time" },
            applicationFee = obj.optString("applicationFee", missing).ifBlank { missing },
            startDate = obj.optString("startDate", missing).ifBlank { missing },
            lastDate = obj.optString("lastDate", missing).ifBlank { missing },
            deadlineIsoDate = obj.optString("deadlineIsoDate", "").trim(),
            selectionProcess = obj.optString("selectionProcess", missing).ifBlank { missing },
            officialLink = obj.optString("officialLink", "").trim(),
            publishedDate = obj.optString("publishedDate", missing).ifBlank { missing },
            verificationAdvisory = obj.optString(
                "verificationAdvisory",
                "User-submitted notice (unverified). Cross-check on the official .gov.in or corporate career portal before applying.",
            ),
        )
    }
}
