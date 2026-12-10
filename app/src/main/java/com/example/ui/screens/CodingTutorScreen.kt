package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AvatarImageStore
import com.example.core.BeginnerCodeTracer
import com.example.core.CodeSyntaxEngine
import com.example.core.CodeTraceResult
import com.example.core.CodingLessonItem
import com.example.core.CodingLevels
import com.example.core.CodingProgressStore
import com.example.core.PredictionFeedback
import com.example.core.TokenExplanation
import com.example.core.UiState
import com.example.core.VoiceController
import com.example.data.AcademicCatalogs
import com.example.data.LabLaunchTarget
import com.example.data.MentorConfig
import com.example.ui.components.HolographicMentorAvatar
import kotlinx.coroutines.delay

@Composable
fun CodingTutorScreen(
    mentorConfig: MentorConfig,
    codingState: UiState<String>,
    onOpenMentor: () -> Unit,
    onRunCodingAssistant: (language: String, mode: String, level: String, codeOrPrompt: String) -> Unit,
    onSaveArtifact: (type: String, title: String, subject: String, summary: String, content: String, marksTag: String) -> Unit,
    launchTarget: LabLaunchTarget? = null,
    onConsumeLaunchTarget: () -> Unit = {},
    currentUserId: String = "default",
) {
    val context = LocalContext.current
    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val allLanguages = remember {
        (AcademicCatalogs.programmingLanguages + listOf("Dart", "R", "MATLAB/Octave", "Scala", "Assembly")).distinct()
    }

    val initialProgress = remember(currentUserId) { CodingProgressStore.peek(currentUserId) }
    var selectedLanguage by remember { mutableStateOf("Python") }
    var skillLevel by remember(currentUserId) { mutableStateOf(initialProgress.level) }
    var completedLessons by remember(currentUserId) { mutableStateOf(initialProgress.completedLessonIds) }
    var selectedMode by remember {
        mutableStateOf(
            if (initialProgress.level == CodingLevels.ZERO) "Teach From Scratch" else "Trace & Explain"
        )
    }
    var codeInput by remember {
        mutableStateOf(levelAwareStarterCode("Python", initialProgress.level))
    }

    // Progressive disclosure UI states
    var inspectMode by remember { mutableStateOf(false) }
    var showLegend by remember { mutableStateOf(false) }
    var showLessonsSheet by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var isDrawerExpanded by remember { mutableStateOf(false) }
    var activeDrawerTab by remember { mutableStateOf(IdeBottomTab.OUTPUT) }

    // Execution, debugging, and prediction states
    var selectedTokenExplanation by remember { mutableStateOf<TokenExplanation?>(null) }
    var predictionInput by remember { mutableStateOf("") }
    var predictionFeedback by remember { mutableStateOf<PredictionFeedback?>(null) }
    var activeTrace by remember { mutableStateOf<CodeTraceResult?>(null) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var isAutoPlaying by remember { mutableStateOf(false) }

    LaunchedEffect(currentUserId) {
        val loaded = CodingProgressStore.load(context, currentUserId)
        skillLevel = loaded.level
        completedLessons = loaded.completedLessonIds
        if (launchTarget == null) {
            codeInput = levelAwareStarterCode(selectedLanguage, loaded.level)
        }
    }

    LaunchedEffect(launchTarget) {
        if (launchTarget != null && launchTarget.route == "coding_tutor") {
            val lang = launchTarget.presetKey.trim()
            if (lang.startsWith("CUSTOM:", ignoreCase = true)) {
                val customTopic = lang.removePrefix("CUSTOM:").trim()
                codeInput = "# Custom Computer Science / Algorithm Lab:\n# $customTopic\n"
                activeDrawerTab = IdeBottomTab.KAEL_AI
                isDrawerExpanded = true
                onRunCodingAssistant(selectedLanguage, "Teach From Scratch", skillLevel, customTopic)
            } else if (lang.isNotBlank() && allLanguages.any { it.equals(lang, ignoreCase = true) }) {
                val canonical = allLanguages.first { it.equals(lang, ignoreCase = true) }
                selectedLanguage = canonical
                codeInput = levelAwareStarterCode(canonical, skillLevel)
            }
            activeTrace = null
            onConsumeLaunchTarget()
        }
    }

    LaunchedEffect(isAutoPlaying, activeTrace) {
        val trace = activeTrace ?: return@LaunchedEffect
        if (!isAutoPlaying || trace.steps.isEmpty()) return@LaunchedEffect
        while (isAutoPlaying && currentStepIndex < trace.steps.lastIndex) {
            delay(900L)
            currentStepIndex += 1
        }
        isAutoPlaying = false
    }

    val modes = remember {
        listOf(
            "Teach From Scratch",
            "Debug & Fix Step-by-Step",
            "Trace & Explain",
            "Practice Challenge",
            "Time/Space Big-O",
            "Optimize Code",
            "Guided Project",
        )
    }

    val practiceExercises = remember(selectedLanguage, skillLevel) {
        BeginnerCodeTracer.beginnerExercisesFor(selectedLanguage, skillLevel)
    }

    fun triggerLocalTrace(alsoCheckPrediction: Boolean = false) {
        val trace = BeginnerCodeTracer.trace(codeInput, selectedLanguage)
        activeTrace = trace
        currentStepIndex = 0
        isAutoPlaying = false
        if (alsoCheckPrediction || predictionInput.isNotBlank()) {
            predictionFeedback = BeginnerCodeTracer.comparePrediction(predictionInput, trace.finalOutputLines)
        }
    }

    fun selectLevel(newLevel: String, assessed: Boolean = false) {
        skillLevel = newLevel
        CodingProgressStore.setLevel(context, currentUserId, newLevel, assessed = assessed)
        selectedMode = if (newLevel == CodingLevels.ZERO) "Teach From Scratch" else "Trace & Explain"
        codeInput = levelAwareStarterCode(selectedLanguage, newLevel)
        activeTrace = null
        predictionFeedback = null
        selectedTokenExplanation = null
    }

    fun launchLesson(lesson: CodingLessonItem) {
        val updated = CodingProgressStore.markLessonCompleted(context, currentUserId, lesson.id)
        completedLessons = updated.completedLessonIds
        if (skillLevel != lesson.stage) {
            skillLevel = lesson.stage
            CodingProgressStore.setLevel(context, currentUserId, lesson.stage)
        }
        val mode = if (lesson.id.contains("debug") || lesson.title.contains("Bug", ignoreCase = true) || lesson.title.contains("Traceback", ignoreCase = true)) {
            "Debug & Fix Step-by-Step"
        } else {
            "Teach From Scratch"
        }
        selectedMode = mode
        val starter = levelAwareStarterCode(selectedLanguage, lesson.stage, debugDrill = mode.startsWith("Debug"))
        codeInput = starter
        activeTrace = BeginnerCodeTracer.trace(starter, selectedLanguage)
        currentStepIndex = 0
        activeDrawerTab = IdeBottomTab.KAEL_AI
        isDrawerExpanded = true
        onRunCodingAssistant(
            selectedLanguage,
            mode,
            lesson.stage,
            "Curriculum Lesson ${lesson.stepNumber}: ${lesson.title}\n${lesson.focusPrompt}\n\nReference starter in $selectedLanguage:\n$starter",
        )
    }

    val activeTraceLine = if (isDrawerExpanded && activeDrawerTab == IdeBottomTab.DEBUG) {
        activeTrace?.steps?.getOrNull(currentStepIndex)?.lineNumber
    } else null

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D18)),
    ) {
        val adaptiveDrawerMaxHeight = (maxHeight * 0.34f).coerceIn(120.dp, 280.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Compact IDE Top Bar: Language Selector + Lessons Trigger + Kael Mentor Shortcut
            IdeTopHeaderBar(
                selectedLanguage = selectedLanguage,
                completedLessonsCount = completedLessons.size,
                mentorConfig = mentorConfig,
                onOpenLanguagePicker = { showLanguagePicker = true },
                onOpenLessons = { showLessonsSheet = true },
                onOpenMentor = onOpenMentor,
            )

            // 2. Dominant Syntax-Highlighted Code Editor
            IdeCodeEditorWorkspace(
                codeInput = codeInput,
                selectedLanguage = selectedLanguage,
                selectedMode = selectedMode,
                availableModes = modes,
                inspectMode = inspectMode,
                showLegend = showLegend,
                activeTraceLine = activeTraceLine,
                selectedTokenExplanation = selectedTokenExplanation,
                onCodeChange = {
                    codeInput = it
                    activeTrace = null
                    predictionFeedback = null
                    selectedTokenExplanation = null
                },
                onToggleInspectMode = { inspectMode = it },
                onToggleLegend = { showLegend = !showLegend },
                onSelectMode = { selectedMode = it },
                onFormatCode = {
                    codeInput = CodeSyntaxEngine.formatIndentation(codeInput, selectedLanguage)
                },
                onLoadSample = {
                    codeInput = levelAwareStarterCode(selectedLanguage, skillLevel, debugDrill = false)
                    activeTrace = null
                    predictionFeedback = null
                    selectedTokenExplanation = null
                    isDrawerExpanded = false
                },
                onLoadBugDrill = {
                    selectedMode = "Debug & Fix Step-by-Step"
                    codeInput = levelAwareStarterCode(selectedLanguage, skillLevel, debugDrill = true)
                    activeTrace = null
                    predictionFeedback = null
                    selectedTokenExplanation = null
                    isDrawerExpanded = false
                },
                onSelectToken = { tok ->
                    selectedTokenExplanation = CodeSyntaxEngine.explainToken(tok, selectedLanguage)
                },
                onDismissToken = { selectedTokenExplanation = null },
                modifier = Modifier.weight(1f),
            )

            HorizontalDivider(color = Color(0xFF233050))

            // 3. Clear, Accessible Primary Actions: Run | Debug | Ask Kael
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1424))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("coding_action_strip"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        triggerLocalTrace()
                        activeDrawerTab = IdeBottomTab.OUTPUT
                        isDrawerExpanded = true
                        onRunCodingAssistant(selectedLanguage, selectedMode, skillLevel, codeInput)
                    },
                    enabled = codeInput.isNotBlank() && codingState !is UiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("run_coding_tutor_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Run", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        selectedMode = "Debug & Fix Step-by-Step"
                        triggerLocalTrace()
                        activeDrawerTab = IdeBottomTab.DEBUG
                        isDrawerExpanded = true
                        onRunCodingAssistant(selectedLanguage, "Debug & Fix Step-by-Step", skillLevel, codeInput)
                    },
                    enabled = codeInput.isNotBlank() && codingState !is UiState.Loading,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("coding_debug_button"),
                ) {
                    Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Debug", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        activeDrawerTab = IdeBottomTab.KAEL_AI
                        isDrawerExpanded = true
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1.1f).heightIn(min = 48.dp).testTag("coding_ask_kael_button"),
                ) {
                    Icon(Icons.Default.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Ask ${mentorConfig.mentorName.take(6)}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 4. Expandable Bottom Drawer (Terminal Output | Visual Debug | Kael AI Guide)
            IdeBottomPanel(
                isExpanded = isDrawerExpanded,
                activeTab = activeDrawerTab,
                selectedLanguage = selectedLanguage,
                selectedMode = selectedMode,
                skillLevel = skillLevel,
                mentorConfig = mentorConfig,
                traceResult = activeTrace,
                currentStepIndex = currentStepIndex,
                isAutoPlaying = isAutoPlaying,
                predictionInput = predictionInput,
                predictionFeedback = predictionFeedback,
                codingState = codingState,
                voiceController = voiceController,
                maxExpandedContentHeight = adaptiveDrawerMaxHeight,
                onSelectTab = { tab ->
                    if (isDrawerExpanded && activeDrawerTab == tab) {
                        isDrawerExpanded = false
                    } else {
                        if (tab == IdeBottomTab.OUTPUT || tab == IdeBottomTab.DEBUG) {
                            if (activeTrace == null && codeInput.isNotBlank()) {
                                triggerLocalTrace()
                            }
                        }
                        activeDrawerTab = tab
                        isDrawerExpanded = true
                    }
                },
                onToggleExpanded = { isDrawerExpanded = !isDrawerExpanded },
                onPredictionChange = { predictionInput = it },
                onCheckPrediction = { triggerLocalTrace(alsoCheckPrediction = true) },
                onRunQuick = {
                    triggerLocalTrace()
                    activeDrawerTab = if (activeDrawerTab == IdeBottomTab.DEBUG) IdeBottomTab.DEBUG else IdeBottomTab.OUTPUT
                    isDrawerExpanded = true
                },
                onStepChange = { newIdx ->
                    isAutoPlaying = false
                    currentStepIndex = newIdx
                },
                onToggleAutoPlay = {
                    val steps = activeTrace?.steps.orEmpty()
                    if (steps.isNotEmpty()) {
                        if (currentStepIndex >= steps.lastIndex) currentStepIndex = 0
                        isAutoPlaying = !isAutoPlaying
                    }
                },
                onAskKaelQuestion = { question ->
                    activeDrawerTab = IdeBottomTab.KAEL_AI
                    isDrawerExpanded = true
                    onRunCodingAssistant(
                        selectedLanguage,
                        selectedMode,
                        skillLevel,
                        "Student question: $question\n\nCode in editor ($selectedLanguage):\n$codeInput",
                    )
                },
                onSaveArtifact = onSaveArtifact,
            )
        }

        // Separate Overlay 1: Beginner Lessons, Roadmap & Level Assessment
        CodingLessonsSheetOverlay(
            visible = showLessonsSheet,
            selectedLanguage = selectedLanguage,
            skillLevel = skillLevel,
            completedLessons = completedLessons,
            practiceExercises = practiceExercises,
            onClose = { showLessonsSheet = false },
            onSelectLevel = { lvl, assessed -> selectLevel(lvl, assessed) },
            onStartLesson = { lesson -> launchLesson(lesson) },
            onLoadExercise = { ex ->
                codeInput = ex.starterCode
                activeTrace = null
                predictionInput = ""
                predictionFeedback = null
                inspectMode = false
                selectedTokenExplanation = null
                isDrawerExpanded = false
            },
            onRunCustomTopic = { topic ->
                activeDrawerTab = IdeBottomTab.KAEL_AI
                isDrawerExpanded = true
                onRunCodingAssistant(
                    selectedLanguage,
                    "Teach From Scratch",
                    skillLevel,
                    "Teach and trace \"$topic\" in $selectedLanguage starting cleanly at my level ($skillLevel).",
                )
            },
        )

        // Separate Overlay 2: Compact Language Selector
        CodingLanguagePickerOverlay(
            visible = showLanguagePicker,
            languages = allLanguages,
            selectedLanguage = selectedLanguage,
            onDismiss = { showLanguagePicker = false },
            onSelectLanguage = { lang ->
                selectedLanguage = lang
                codeInput = levelAwareStarterCode(lang, skillLevel)
                activeTrace = null
                predictionFeedback = null
                selectedTokenExplanation = null
            },
        )
    }
}

@Composable
private fun IdeTopHeaderBar(
    selectedLanguage: String,
    completedLessonsCount: Int,
    mentorConfig: MentorConfig,
    onOpenLanguagePicker: () -> Unit,
    onOpenLessons: () -> Unit,
    onOpenMentor: () -> Unit,
) {
    val preset = AcademicCatalogs.mentorAvatars.find { it.id == mentorConfig.avatarId }
        ?: AcademicCatalogs.mentorAvatars.first()
    val customKey = AvatarImageStore.mentorSlotPhotoKey(mentorConfig.userId, mentorConfig.avatarId)

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101728))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("coding_ide_top_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Compact Language Selector Pill
            Surface(
                color = Color(0xFF17213B),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.shapes.small)
                    .clickable(onClick = onOpenLanguagePicker)
                    .testTag("coding_language_picker_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectedLanguage,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select programming language",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Separate Lessons & Topics Catalog Trigger
            Surface(
                color = Color(0xFF17213B),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(1.dp, Color(0xFF2B3A60), MaterialTheme.shapes.small)
                    .clickable(onClick = onOpenLessons)
                    .testTag("coding_lessons_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (completedLessonsCount > 0) "Lessons ($completedLessonsCount)" else "Lessons",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Compact Kael / Global Mentor Shortcut
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f), CircleShape)
                    .clickable(onClick = onOpenMentor)
                    .testTag("coding_mentor_shortcut"),
            ) {
                Row(
                    modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HolographicMentorAvatar(
                        customPhotoKey = customKey,
                        fallbackResId = preset.drawableRes,
                        contentDescription = "Open ${mentorConfig.mentorName} studio",
                        visualMode = mentorConfig.visualMode,
                        outfitTheme = mentorConfig.outfitTheme,
                        compact = true,
                        modifier = Modifier.size(28.dp).clip(CircleShape),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = mentorConfig.mentorName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        HorizontalDivider(color = Color(0xFF233050))
    }
}
