package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CodingProgressStore
import com.example.core.GlobalMentorStore
import com.example.core.MentorPromptBuilder
import com.example.core.UiState
import com.example.data.AiRepository
import com.example.data.CareerRoadmapResult
import com.example.data.ChatTurn
import com.example.data.FirestoreRepository
import com.example.data.GeneratedQuestionPaper
import com.example.data.MentorConfig
import com.example.data.PlannedSession
import com.example.data.QuizQuestion
import com.example.data.SavedArtifact
import com.example.data.StudentProfile
import com.example.data.StudyTask
import com.example.data.TopicProgress
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AppViewModels"
private const val STOP_TIMEOUT_MS = 5000L

class StudentViewModel(
    private val firestoreRepo: FirestoreRepository,
    private val aiRepo: AiRepository,
    val currentUserId: String,
    initialName: String,
    initialEmail: String,
    appContext: Context? = null,
) : ViewModel() {

    private val appCtx: Context? = appContext?.applicationContext
    private val _optimisticMentorConfig = MutableStateFlow(GlobalMentorStore.peekCached(currentUserId))
    private var lastLocalMentorEditMs = 0L
    private var mentorSyncJob: Job? = null

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            if (_optimisticMentorConfig.value == null) {
                val loaded = GlobalMentorStore.loadCached(appCtx, currentUserId)
                if (loaded != null && lastLocalMentorEditMs == 0L) {
                    _optimisticMentorConfig.value = loaded
                }
            }
            delay(350L)
            firestoreRepo.ensureDefaultProfile(currentUserId, initialName, initialEmail)
            if (GlobalMentorStore.hasPendingLocalSync(appCtx, currentUserId)) {
                _optimisticMentorConfig.value?.let { cached ->
                    val retryRes = firestoreRepo.saveMentorConfig(cached.copy(userId = currentUserId))
                    if (retryRes.isSuccess) {
                        GlobalMentorStore.markCloudSynced(appCtx, currentUserId)
                    }
                }
            }
        }
    }

    private fun mapStreamError(error: Throwable, label: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        return UiState.Error(rootError.message ?: "Failed to observe $label")
    }

    val profileState: StateFlow<UiState<StudentProfile?>> = firestoreRepo.observeProfile(currentUserId)
        .map<StudentProfile?, UiState<StudentProfile?>> { UiState.Success(it) }
        .catch { emit(mapStreamError(it, "profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val remoteMentorConfigFlow = firestoreRepo.observeMentorConfig(currentUserId)
        .map<MentorConfig?, MentorConfig?> { it }
        .onStart { emit(null) }
        .catch { err ->
            Log.w(TAG, "Mentor config stream fallback to local cache", err)
            emit(null)
        }

    val mentorConfigState: StateFlow<UiState<MentorConfig>> = combine(
        remoteMentorConfigFlow,
        _optimisticMentorConfig,
    ) { remote, local ->
        val recentlyEditedLocally = local != null && (System.currentTimeMillis() - lastLocalMentorEditMs) < 4000L
        val pendingOfflineWrite = local != null && GlobalMentorStore.hasPendingLocalSync(appCtx, currentUserId)
        val resolved = when {
            recentlyEditedLocally || pendingOfflineWrite -> local
            remote != null -> {
                GlobalMentorStore.saveCached(appCtx, currentUserId, remote, pendingSync = false)
                remote
            }
            local != null -> local
            else -> MentorConfig(userId = currentUserId)
        }
        GlobalMentorStore.setActive(resolved)
        UiState.Success(resolved)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        UiState.Success(_optimisticMentorConfig.value ?: MentorConfig(userId = currentUserId)),
    )

    val tasksState: StateFlow<UiState<List<StudyTask>>> = firestoreRepo.observeTasks(currentUserId)
        .map<List<StudyTask>, UiState<List<StudyTask>>> { UiState.Success(it) }
        .catch { emit(mapStreamError(it, "tasks")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val artifactsState: StateFlow<UiState<List<SavedArtifact>>> = firestoreRepo.observeSavedArtifacts(currentUserId)
        .map<List<SavedArtifact>, UiState<List<SavedArtifact>>> { UiState.Success(it) }
        .catch { emit(mapStreamError(it, "savedArtifacts")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val syllabusState: StateFlow<UiState<List<TopicProgress>>> = firestoreRepo.observeSyllabusProgress(currentUserId)
        .map<List<TopicProgress>, UiState<List<TopicProgress>>> { UiState.Success(it) }
        .catch { emit(mapStreamError(it, "syllabusProgress")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _planState = MutableStateFlow<UiState<List<PlannedSession>>>(UiState.Idle)
    val planState: StateFlow<UiState<List<PlannedSession>>> = _planState.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun saveProfile(profile: StudentProfile) {
        viewModelScope.launch {
            val res = firestoreRepo.saveProfile(profile.copy(userId = currentUserId, onboardingDone = true))
            _statusBanner.value = if (res.isSuccess) {
                "Profile synced to cloud."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun applyMentorConfigLive(config: MentorConfig) {
        val clean = config.copy(userId = currentUserId)
        lastLocalMentorEditMs = System.currentTimeMillis()
        _optimisticMentorConfig.value = clean
        GlobalMentorStore.saveCached(appCtx, currentUserId, clean, pendingSync = true)
        mentorSyncJob?.cancel()
        mentorSyncJob = viewModelScope.launch {
            delay(450L)
            val res = firestoreRepo.saveMentorConfig(clean)
            if (res.isSuccess) {
                GlobalMentorStore.markCloudSynced(appCtx, currentUserId)
            }
        }
    }

    fun saveMentorConfig(config: MentorConfig) {
        val clean = config.copy(userId = currentUserId)
        lastLocalMentorEditMs = System.currentTimeMillis()
        _optimisticMentorConfig.value = clean
        GlobalMentorStore.saveCached(appCtx, currentUserId, clean, pendingSync = true)
        mentorSyncJob?.cancel()
        mentorSyncJob = viewModelScope.launch {
            val res = firestoreRepo.saveMentorConfig(clean)
            _statusBanner.value = if (res.isSuccess) {
                GlobalMentorStore.markCloudSynced(appCtx, currentUserId)
                "AI Mentor applied across all sections & saved to cloud."
            } else {
                "AI Mentor applied across all sections locally (${res.exceptionOrNull()?.localizedMessage ?: "cloud sync pending"})."
            }
        }
    }

    fun addTask(
        title: String,
        subject: String,
        category: String,
        priority: String,
        difficulty: String,
        dueLabel: String,
        reminderEnabled: Boolean,
        xpReward: Long = 25L,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val task = StudyTask(
                userId = currentUserId,
                title = title.trim(),
                subject = subject.trim().ifBlank { "General" },
                category = category,
                priority = priority,
                difficulty = difficulty,
                completed = false,
                xpReward = xpReward,
                reminderEnabled = reminderEnabled,
                dueLabel = dueLabel.ifBlank { "Today" },
            )
            val res = firestoreRepo.addTask(task)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not add task"
            }
        }
    }

    fun toggleTask(task: StudyTask) {
        viewModelScope.launch {
            val res = firestoreRepo.toggleTaskCompleted(currentUserId, task)
            if (res.isSuccess && !task.completed) {
                _statusBanner.value = "+${task.xpReward} XP earned for completing '${task.title}'!"
            } else if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update task"
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteTask(currentUserId, taskId)
        }
    }

    fun saveStudyArtifact(
        type: String,
        title: String,
        subject: String,
        summary: String,
        content: String,
        marksTag: String = "",
    ) {
        viewModelScope.launch {
            val artifact = SavedArtifact(
                userId = currentUserId,
                artifactType = type,
                title = title,
                subject = subject,
                summary = summary,
                content = content,
                marksTag = marksTag,
            )
            val res = firestoreRepo.saveArtifact(artifact)
            _statusBanner.value = if (res.isSuccess) {
                "Saved to Digital Library (+20 XP)."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not save artifact"
            }
        }
    }

    fun deleteArtifact(artifactId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteArtifact(currentUserId, artifactId)
        }
    }

    fun toggleTopicCompletion(
        board: String,
        subject: String,
        chapter: String,
        currentlyCompleted: Boolean,
        masteryScore: Long = 80L,
    ) {
        viewModelScope.launch {
            val key = "${board}_${subject}_$chapter"
            val progress = TopicProgress(
                userId = currentUserId,
                board = board,
                subject = subject,
                chapter = chapter,
                completed = !currentlyCompleted,
                masteryScore = if (!currentlyCompleted) masteryScore else 0L,
            )
            val res = firestoreRepo.upsertTopicProgress(key, progress)
            if (res.isSuccess && !currentlyCompleted) {
                _statusBanner.value = "Chapter marked complete (+15 XP)!"
            }
        }
    }

    fun awardQuizXp(xp: Long) {
        viewModelScope.launch {
            val res = firestoreRepo.awardXp(currentUserId, xp)
            if (res.isSuccess) {
                _statusBanner.value = "Quiz completed! +$xp XP added."
            }
        }
    }

    fun generateAiStudyPlan(
        profile: StudentProfile?,
        goal: String,
        hoursPerDay: Int,
        horizon: String,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        viewModelScope.launch {
            _planState.value = UiState.Loading
            try {
                val contextStr = "${profile?.educationalLevel ?: "Higher Secondary"}, ${profile?.boardOrUniversity ?: "CBSE"}, ${profile?.classOrCourse ?: "MPC"}"
                val mentorInstruction = MentorPromptBuilder.buildSystemInstruction(
                    mentorConfig = mentorConfig,
                    roleContext = "Study Schedule Strategist in ARISEN",
                )
                val sessions = aiRepo.generateStudyPlan(contextStr, goal, hoursPerDay, horizon, mentorInstruction)
                _planState.value = UiState.Success(sessions)
            } catch (e: TimeoutCancellationException) {
                _planState.value = UiState.Error("Study planner timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study plan generation failed", e)
                _planState.value = UiState.Error(e.localizedMessage ?: "Failed to generate study plan.")
            }
        }
    }
}

class MentorViewModel(private val aiRepo: AiRepository) : ViewModel() {
    private val _messages = MutableStateFlow<List<ChatTurn>>(emptyList())
    val messages: StateFlow<List<ChatTurn>> = _messages.asStateFlow()

    private val _replyState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val replyState: StateFlow<UiState<String>> = _replyState.asStateFlow()

    fun sendMessage(
        mentorConfig: MentorConfig,
        profile: StudentProfile?,
        userText: String,
    ) {
        val cleanText = userText.trim()
        if (cleanText.isBlank()) return
        val priorHistory = _messages.value
        _messages.value = priorHistory + ChatTurn(isUser = true, text = cleanText)

        val codingLevel = CodingProgressStore.peek(profile?.userId ?: mentorConfig.userId).level
        val systemPrompt = buildString {
            appendLine(MentorPromptBuilder.buildSystemInstruction(mentorConfig, "1-on-1 Live AI Mentor in ARISEN"))
            appendLine(
                "Student Profile: ${profile?.displayName ?: "Student"}, ${profile?.educationalLevel ?: "Higher Secondary"}, " +
                    "Board/University: ${profile?.boardOrUniversity ?: "CBSE"}, Course: ${profile?.classOrCourse ?: "General"}, " +
                    "Profile Language: ${profile?.preferredLanguage ?: "English"}, " +
                    "Current Coding Level: $codingLevel, " +
                    "Academic Interests: ${profile?.academicInterests ?: "STEM"}, " +
                    "Career Interests: ${profile?.careerInterests ?: "Engineering"}.",
            )
            appendLine(
                """
                TEACHING BEHAVIOUR & CODING QUESTION RULES (For ${mentorConfig.mentorName}):
                - Act like a patient, encouraging personal teacher. Never assume the student already knows programming or jargon.
                - Use simple, beginner-friendly English and keep paragraphs short and uncluttered.
                - If the student asks a coding, syntax, or debugging question:
                  1. Detect their knowledge level (active coding stage: $codingLevel) and tailor depth gently.
                  2. Break concepts into small numbered steps with headings (## Simple Explanation, ## Analogy & Words to Know, ## Small Example, ## Expected Output, ## Why It Works, ## Quick Summary).
                  3. Use a tiny everyday real-world analogy and briefly define unfamiliar coding terms.
                  4. Put code inside fenced ```language blocks and put expected output in a separate ```output block, then explain how each line creates that output.
                  5. When the student makes a mistake or shares an error, praise the attempt, explain positively why the mistake happened, and guide them step by step instead of dumping bare answers.
                  6. End with a short 2-line summary and invite follow-up questions.
                """.trimIndent(),
            )
            append("Always distinguish verified syllabus facts from supplementary intuition and stay encouraging.")
        }

        viewModelScope.launch {
            _replyState.value = UiState.Loading
            try {
                var finalReply = ""
                aiRepo.streamMentorChat(systemPrompt, priorHistory, cleanText).collect { partial ->
                    finalReply = partial
                    _replyState.value = UiState.Streaming(partial)
                }
                if (finalReply.isNotBlank()) {
                    _messages.value = _messages.value + ChatTurn(isUser = false, text = finalReply)
                    _replyState.value = UiState.Success(finalReply)
                } else {
                    _replyState.value = UiState.Error("Mentor returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                _replyState.value = UiState.Error("Mentor response timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mentor chat failed", e)
                _replyState.value = UiState.Error(e.localizedMessage ?: "Mentor failed to respond.")
            }
        }
    }

    fun clearChat() {
        _messages.value = emptyList()
        _replyState.value = UiState.Idle
    }
}

class AiToolsViewModel(private val aiRepo: AiRepository) : ViewModel() {

    private val _answerState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val answerState: StateFlow<UiState<String>> = _answerState.asStateFlow()

    private val _paperState = MutableStateFlow<UiState<GeneratedQuestionPaper>>(UiState.Idle)
    val paperState: StateFlow<UiState<GeneratedQuestionPaper>> = _paperState.asStateFlow()

    private val _pyqState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val pyqState: StateFlow<UiState<String>> = _pyqState.asStateFlow()

    private val _quizState = MutableStateFlow<UiState<List<QuizQuestion>>>(UiState.Idle)
    val quizState: StateFlow<UiState<List<QuizQuestion>>> = _quizState.asStateFlow()

    private val _codingState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val codingState: StateFlow<UiState<String>> = _codingState.asStateFlow()

    private val _mathState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val mathState: StateFlow<UiState<String>> = _mathState.asStateFlow()

    private val _labExperimentState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val labExperimentState: StateFlow<UiState<String>> = _labExperimentState.asStateFlow()

    private val _languageState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val languageState: StateFlow<UiState<String>> = _languageState.asStateFlow()

    private val _libraryState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val libraryState: StateFlow<UiState<String>> = _libraryState.asStateFlow()

    private val _researchState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val researchState: StateFlow<UiState<String>> = _researchState.asStateFlow()

    private val _careerState = MutableStateFlow<UiState<CareerRoadmapResult>>(UiState.Idle)
    val careerState: StateFlow<UiState<CareerRoadmapResult>> = _careerState.asStateFlow()

    private val _departmentState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val departmentState: StateFlow<UiState<String>> = _departmentState.asStateFlow()

    private fun buildMentorSystemInstruction(mentorConfig: MentorConfig): String =
        MentorPromptBuilder.buildSystemInstruction(mentorConfig)

    private fun launchStream(
        target: MutableStateFlow<UiState<String>>,
        prompt: String,
        systemInstruction: String? = null,
    ) {
        viewModelScope.launch {
            target.value = UiState.Loading
            try {
                var finalText = ""
                aiRepo.streamPrompt(prompt, systemInstruction).collect { partial ->
                    finalText = partial
                    target.value = UiState.Streaming(partial)
                }
                target.value = if (finalText.isNotBlank()) {
                    UiState.Success(finalText)
                } else {
                    UiState.Error("Model returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                target.value = UiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI stream error", e)
                target.value = UiState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }

    fun runUnlimitedLabExperiment(
        discipline: String,
        eraOrLevel: String,
        experimentTopic: String,
        parametersOrHypothesis: String = "",
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        val cleanTopic = experimentTopic.trim()
        if (cleanTopic.isBlank()) return
        val systemInstruction = MentorPromptBuilder.buildSystemInstruction(
            mentorConfig = mentorConfig,
            roleContext = "Chief Experimental Scientist & Lab Instructor across all eras of scientific discovery",
        )
        viewModelScope.launch {
            _labExperimentState.value = UiState.Loading
            try {
                var finalText = ""
                aiRepo.streamUnlimitedLabExperiment(
                    discipline = discipline,
                    eraOrLevel = eraOrLevel,
                    experimentTopic = cleanTopic,
                    parametersOrHypothesis = parametersOrHypothesis,
                    mentorInstruction = systemInstruction,
                ).collect { partial ->
                    finalText = partial
                    _labExperimentState.value = UiState.Streaming(partial)
                }
                _labExperimentState.value = if (finalText.isNotBlank()) {
                    UiState.Success(finalText)
                } else {
                    UiState.Error("Lab simulator returned an empty report.")
                }
            } catch (e: TimeoutCancellationException) {
                _labExperimentState.value = UiState.Error("Lab experiment simulation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unlimited lab experiment failed", e)
                _labExperimentState.value = UiState.Error(e.localizedMessage ?: "Failed to simulate experiment.")
            }
        }
    }

    fun generateExamAnswer(
        board: String,
        subject: String,
        questionOrTopic: String,
        marks: Int,
        simpleLanguage: Boolean,
        includeDiagramText: Boolean,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        val prompt = """
            Generate a board-accurate examination answer strictly scaled to $marks Marks.
            Board / University: $board
            Subject: $subject
            Question / Topic: $questionOrTopic
            Simple Language Requested: $simpleLanguage
            Include ASCII/Structured Diagram & Formula Breakdown: $includeDiagramText
            Requirements:
            - Match exact depth and word count expected for a $marks-mark Indian board/university marking scheme.
            - For 1-2 marks: crisp definition + key formula/unit only.
            - For 3-6 marks: structured bullet points, formula, and brief derivation/example.
            - For 8-15 marks: formal introduction, labeled diagram layout, full derivation/steps, real-world application, and conclusion.
            - Clearly separate [Verified Syllabus Content] from [Supplementary Intuition].
        """.trimIndent()
        launchStream(_answerState, prompt, buildMentorSystemInstruction(mentorConfig))
    }

    fun generateQuestionPaper(
        boardOrExam: String,
        subject: String,
        chapters: String,
        totalMarks: Int,
        durationMinutes: Int,
        difficulty: String,
        internalChoices: Boolean,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        viewModelScope.launch {
            _paperState.value = UiState.Loading
            try {
                val paper = aiRepo.generateQuestionPaper(
                    boardOrExam = boardOrExam,
                    subject = subject,
                    chapters = chapters,
                    totalMarks = totalMarks,
                    durationMinutes = durationMinutes,
                    difficulty = difficulty,
                    includeInternalChoices = internalChoices,
                    mentorInstruction = buildMentorSystemInstruction(mentorConfig),
                )
                _paperState.value = UiState.Success(paper)
            } catch (e: TimeoutCancellationException) {
                _paperState.value = UiState.Error("Paper generation timed out. Try fewer sections or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Question paper error", e)
                _paperState.value = UiState.Error(e.localizedMessage ?: "Failed to generate question paper.")
            }
        }
    }

    fun analyzePreviousPapers(
        boardOrExam: String,
        subject: String,
        chapterFocus: String,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        val prompt = """
            Provide an authentic Previous-Year Question Paper Pattern Analysis for:
            Board / Exam: $boardOrExam
            Subject: $subject
            Focus: $chapterFocus
            Include:
            1. Typical Chapter Weightage & Marks Distribution
            2. Frequently Tested Concepts & Question Formats (MCQ / Short / Long / Numericals)
            3. Recent Pattern Evolution & Difficulty Trends
            4. High-Priority Revision Checklist
            Note explicitly that historical trends help prioritize study and never guarantee exact future exam questions.
        """.trimIndent()
        launchStream(_pyqState, prompt, buildMentorSystemInstruction(mentorConfig))
    }

    fun generateQuiz(
        subject: String,
        topic: String,
        examTarget: String,
        difficulty: String,
        count: Int = 5,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        viewModelScope.launch {
            _quizState.value = UiState.Loading
            try {
                val questions = aiRepo.generateQuiz(
                    subject = subject,
                    topic = topic,
                    examTarget = examTarget,
                    difficulty = difficulty,
                    count = count,
                    mentorInstruction = buildMentorSystemInstruction(mentorConfig),
                )
                _quizState.value = UiState.Success(questions)
            } catch (e: TimeoutCancellationException) {
                _quizState.value = UiState.Error("Quiz generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz error", e)
                _quizState.value = UiState.Error(e.localizedMessage ?: "Failed to generate quiz.")
            }
        }
    }

    fun runCodingAssistant(
        language: String,
        mode: String,
        level: String,
        codeOrPrompt: String,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        val levelPedagogy = when {
            level.contains("Zero", ignoreCase = true) || level.contains("Absolute", ignoreCase = true) -> """
                PEDAGOGY FOR COMPLETE BEGINNER (ZERO PRIOR CODING):
                - Assume the student knows NOTHING about programming yet. Never use unexplained technical terms.
                - Explain symbols (=, (), "", :, {}) and unfamiliar coding words in plain English with everyday analogies (like labeled storage boxes or cooking steps).
                - Walk through execution line by line from top to bottom, showing how each variable starts and changes.
                - For Errors/Debugging: reassure the student positively, pinpoint the exact line and mistake, explain WHY the computer got confused, and give simple step-by-step fix instructions.
                - Keep paragraphs short (2-3 sentences max) and finish with a friendly 3-line practice task.
            """.trimIndent()
            level.contains("Beginner", ignoreCase = true) -> """
                PEDAGOGY FOR BEGINNER:
                - Reinforce variables, loops, lists/arrays, functions, and reading error tracebacks in simple language.
                - Show variable values before/after important steps so changes are crystal clear.
                - Highlight classic beginner bugs (missing quotes, off-by-one, infinite loops, 0-based indexing) positively and guide the student to fix them.
                - End with a short summary and 1 gentle practice exercise.
            """.trimIndent()
            level.contains("Intermediate", ignoreCase = true) -> """
                PEDAGOGY FOR INTERMEDIATE:
                - Break down modular structure, recursion/OOP/hash maps, dry-run variable state transitions, and edge-case testing.
                - Contrast brute-force vs cleaner design with clear Time & Space Big-O trade-offs.
            """.trimIndent()
            else -> """
                PEDAGOGY FOR ADVANCED:
                - Focus on algorithmic mastery (graphs, DP, concurrency, memory safety), subtle edge/overflow/race bugs, optimization trade-offs, and test assertions.
            """.trimIndent()
        }

        val prompt = """
            You are ${mentorConfig.mentorName}, a patient, encouraging personal AI Coding & Debugging Teacher operating in isolated analytical sandbox mode (never claim live server execution).
            Language: $language
            Student Proficiency Level: $level
            Action Mode: $mode
            $levelPedagogy

            Input Code / Lesson Topic / Question:
            $codeOrPrompt

            Format your response cleanly using Markdown headings, numbered steps, fenced ```${language.lowercase()} code blocks, and a separate ```output block:
            ## Simple Explanation & Real-World Analogy
            (Understand the student's question & level; explain clearly in simple English and define any unfamiliar programming terms.)

            ## Execution Result
            ```output
            (Exact expected output, or exact error message if code has a bug)
            ```

            ## Step-by-Step Line Walkthrough
            (Explain what each important line does in numbered steps, from top to bottom.)

            ## How Variables Change & Why Output Was Produced
            (Show each variable's value step by step and explain why the final output appeared.)

            ## Errors & Friendly Fix Instructions
            (If there are bugs or common beginner pitfalls, explain gently why they happen, how to fix them step by step, and show clean working code inside a fenced code block. Otherwise share 1 helpful tip to avoid mistakes.)

            ## Quick Summary & Beginner Practice Exercise
            (2-sentence takeaway + 1 tiny practice challenge encouraging the student to ask questions.)
        """.trimIndent()
        launchStream(_codingState, prompt, buildMentorSystemInstruction(mentorConfig))
    }

    fun solveMathProblem(
        topic: String,
        expressionOrProblem: String,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        val prompt = """
            Solve this mathematics problem step-by-step in the AI Mathematics Laboratory.
            Domain: $topic
            Problem: $expressionOrProblem
            Provide:
            1. Formula / Theorem Used
            2. Clear Step-by-Step Derivation
            3. Common Mistakes to Avoid
            4. One Practice Follow-up Question with Answer
        """.trimIndent()
        launchStream(_mathState, prompt, buildMentorSystemInstruction(mentorConfig))
    }

    fun runLanguagePractice(
        targetLanguage: String,
        mode: String,
        proficiency: String,
        userInput: String,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        val prompt = """
            You are a multilingual AI Language Coach.
            Target Language: $targetLanguage
            Practice Mode: $mode (Reading / Writing / Speaking / Grammar / Vocabulary / Translation / Conversation)
            Student Level: $proficiency
            Student Input / Topic: $userInput
            Provide native-script example, Romanized pronunciation guide, English meaning, grammar tips, and 2 interactive follow-up prompts.
        """.trimIndent()
        launchStream(_languageState, prompt, buildMentorSystemInstruction(mentorConfig))
    }

    fun runLibraryAssistant(
        documentTitle: String,
        documentText: String,
        action: String,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        val prompt = """
            AI Digital Library Assistant ($action).
            Resource Title: $documentTitle
            Passage / Notes:
            $documentText
            Provide concise, well-structured academic output respecting open educational attribution.
        """.trimIndent()
        launchStream(_libraryState, prompt, buildMentorSystemInstruction(mentorConfig))
    }

    fun runProjectAndResearchAssistant(
        category: String,
        academicLevel: String,
        mode: String,
        topicPrompt: String,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        val prompt = """
            AI Project Development & Research Centre ($mode).
            Category: $category
            Academic Level: $academicLevel
            Topic / Idea Input: $topicPrompt
            Provide:
            - Refined Problem Statement & Innovation Angle
            - Required Tech/Lab Stack & Prerequisites
            - Step-by-Step Architecture / Methodology & Testing Plan
            - Documentation Outline & Citation / Literature Guidance
        """.trimIndent()
        launchStream(_researchState, prompt, buildMentorSystemInstruction(mentorConfig))
    }

    fun generateCareerRoadmap(
        qualification: String,
        interests: String,
        skills: String,
        region: String,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        viewModelScope.launch {
            _careerState.value = UiState.Loading
            try {
                val result = aiRepo.generateCareerRoadmap(
                    qualification = qualification,
                    interests = interests,
                    skills = skills,
                    preferredLocation = region,
                    mentorInstruction = buildMentorSystemInstruction(mentorConfig),
                )
                _careerState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _careerState.value = UiState.Error("Career analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Career roadmap error", e)
                _careerState.value = UiState.Error(e.localizedMessage ?: "Failed to build career roadmap.")
            }
        }
    }

    fun runDepartmentCoach(
        departmentName: String,
        disciplineName: String,
        mode: String,
        userPrompt: String,
        accessibleReading: Boolean,
        profile: StudentProfile? = null,
        mentorConfig: MentorConfig = GlobalMentorStore.activeConfig.value,
    ) {
        val accessibilityRule = if (accessibleReading) {
            "- Format strictly for dyslexia-friendly & accessible reading: short clear paragraphs (max 2 sentences each), numbered step chunks, zero dense walls of text, and bolded key terms in plain words."
        } else {
            "- Structure clearly with key definitions, real-world/Indian academic examples, practical steps, and quick self-check questions."
        }
        val prompt = """
            Specialized Department: $departmentName
            Selected Subject / Program: $disciplineName
            Interactive AI Mode: $mode
            Student Profile: ${profile?.educationalLevel ?: "Higher Secondary"}, ${profile?.boardOrUniversity ?: "CBSE"}, Course: ${profile?.classOrCourse ?: "General"}, Preferred Language: ${profile?.preferredLanguage ?: "English"}
            Student Request / Submission:
            $userPrompt

            Requirements:
            $accessibilityRule
            - Provide domain-accurate coaching tailored specifically to $disciplineName under $departmentName.
            - If the mode evaluates written/oral/project work, provide a clear score breakdown, strengths, specific learning gaps, and an improved model version.
            - Never fabricate unverified external stats or guarantee admissions.
        """.trimIndent()
        launchStream(_departmentState, prompt, buildMentorSystemInstruction(mentorConfig))
    }
}
