package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.AcademicCatalogs
import com.example.data.GeneratedQuestionPaper
import com.example.data.MentorConfig
import com.example.data.QuizQuestion
import com.example.data.StudentProfile
import com.example.data.TopicProgress
import com.example.ui.components.ActiveMentorBanner

@Composable
fun ExamIntelligenceScreen(
    profile: StudentProfile?,
    mentorConfig: MentorConfig,
    syllabusProgress: List<TopicProgress>,
    answerState: UiState<String>,
    paperState: UiState<GeneratedQuestionPaper>,
    pyqState: UiState<String>,
    quizState: UiState<List<QuizQuestion>>,
    onOpenMentor: () -> Unit,
    onToggleChapter: (board: String, subject: String, chapter: String, completed: Boolean) -> Unit,
    onGenerateAnswer: (board: String, subject: String, topic: String, marks: Int, simple: Boolean, diagram: Boolean) -> Unit,
    onGeneratePaper: (board: String, subject: String, chapters: String, marks: Int, mins: Int, diff: String, choices: Boolean) -> Unit,
    onAnalyzePyq: (board: String, subject: String, focus: String) -> Unit,
    onGenerateQuiz: (subject: String, topic: String, exam: String, diff: String) -> Unit,
    onQuizCompletedXp: (Long) -> Unit,
    onSaveArtifact: (type: String, title: String, subject: String, summary: String, content: String, marksTag: String) -> Unit,
    initialTab: Int = 0,
    onConsumeInitialTab: () -> Unit = {},
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val tabs = listOf("Subjects & Syllabus", "1M-15M Answers", "Paper & PYQ", "Mock Quiz")

    LaunchedEffect(initialTab) {
        if (initialTab != 0) {
            selectedTab = initialTab.coerceIn(0, tabs.lastIndex)
            onConsumeInitialTab()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        ActiveMentorBanner(
            mentorConfig = mentorConfig,
            contextLabel = "Exam & Syllabus Coach",
            onOpenMentorStudio = onOpenMentor,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("exam_tab_$idx"),
                )
            }
        }

        when (selectedTab) {
            0 -> SyllabusAndSubjectsTab(
                defaultBoard = profile?.boardOrUniversity ?: AcademicCatalogs.boardsAndUniversities.first(),
                syllabusProgress = syllabusProgress,
                onToggleChapter = onToggleChapter,
            )
            1 -> MarksAnswerGeneratorTab(
                defaultBoard = profile?.boardOrUniversity ?: "CBSE (NCERT)",
                answerState = answerState,
                onGenerateAnswer = onGenerateAnswer,
                onSaveArtifact = onSaveArtifact,
            )
            2 -> QuestionPaperAndPyqTab(
                defaultBoard = profile?.boardOrUniversity ?: "CBSE (NCERT)",
                paperState = paperState,
                pyqState = pyqState,
                onGeneratePaper = onGeneratePaper,
                onAnalyzePyq = onAnalyzePyq,
                onSaveArtifact = onSaveArtifact,
            )
            3 -> QuizMockTestTab(
                defaultBoard = profile?.boardOrUniversity ?: "CBSE / JEE",
                quizState = quizState,
                onGenerateQuiz = onGenerateQuiz,
                onQuizCompletedXp = onQuizCompletedXp,
            )
        }
    }
}

@Composable
private fun SyllabusAndSubjectsTab(
    defaultBoard: String,
    syllabusProgress: List<TopicProgress>,
    onToggleChapter: (String, String, String, Boolean) -> Unit,
) {
    var selectedBoard by remember(defaultBoard) { mutableStateOf(defaultBoard) }
    var selectedSubject by remember { mutableStateOf(AcademicCatalogs.subjectDomains.first()) }
    var searchQuery by remember { mutableStateOf("") }

    val completedMap = remember(syllabusProgress) {
        syllabusProgress.associateBy { "${it.board}|${it.subject}|${it.chapter}" }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Board / University Syllabus Tracker", style = MaterialTheme.typography.titleLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AcademicCatalogs.boardsAndUniversities) { board ->
                    FilterChip(
                        selected = selectedBoard == board,
                        onClick = { selectedBoard = board },
                        label = { Text(board) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AcademicCatalogs.subjectDomains) { subj ->
                    FilterChip(
                        selected = selectedSubject.id == subj.id,
                        onClick = { selectedSubject = subj },
                        label = { Text(subj.name) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Filter chapters...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Official Source: ${selectedSubject.officialSource}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        "Supplementary Resource: ${selectedSubject.supplementarySource}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        val filteredChapters = selectedSubject.chapters.filter {
            searchQuery.isBlank() || it.contains(searchQuery, ignoreCase = true)
        }
        items(filteredChapters) { chapter ->
            val key = "$selectedBoard|${selectedSubject.name}|$chapter"
            val done = completedMap[key]?.completed == true
            Card(
                onClick = { onToggleChapter(selectedBoard, selectedSubject.name, chapter, done) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        MaterialTheme.shapes.medium,
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = if (done) "Completed" else "Incomplete",
                        tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(chapter, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (done) "Completed • Cloud Synced" else "Tap to mark complete (+15 XP)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarksAnswerGeneratorTab(
    defaultBoard: String,
    answerState: UiState<String>,
    onGenerateAnswer: (String, String, String, Int, Boolean, Boolean) -> Unit,
    onSaveArtifact: (String, String, String, String, String, String) -> Unit,
) {
    var board by remember(defaultBoard) { mutableStateOf(defaultBoard) }
    var subject by remember { mutableStateOf("Physics") }
    var topicInput by remember { mutableStateOf("Gauss's Law in Electrostatics and Electric Flux") }
    var selectedMarks by remember { mutableIntStateOf(5) }
    var customMarksText by remember { mutableStateOf("") }
    var simpleLanguage by remember { mutableStateOf(true) }
    var includeDiagrams by remember { mutableStateOf(true) }

    val markWeights = listOf(1, 2, 3, 4, 5, 6, 8, 10, 12, 15)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Marks-Weighted Exam Answer Engine", style = MaterialTheme.typography.titleLarge)
            Text(
                "Generates syllabus-matched answers with exact depth, formulas & verified vs supplementary tags.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AcademicCatalogs.subjectDomains) { item ->
                    FilterChip(
                        selected = subject == item.name,
                        onClick = { subject = item.name },
                        label = { Text(item.name) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = board,
                onValueChange = { board = it },
                label = { Text("Board / University") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = topicInput,
                onValueChange = { topicInput = it },
                label = { Text("Question or Topic") },
                modifier = Modifier.fillMaxWidth().testTag("exam_topic_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("Select Marks Weightage", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(markWeights) { m ->
                    FilterChip(
                        selected = selectedMarks == m && customMarksText.isBlank(),
                        onClick = {
                            selectedMarks = m
                            customMarksText = ""
                        },
                        label = { Text("${m}M") },
                    )
                }
            }
            OutlinedTextField(
                value = customMarksText,
                onValueChange = { customMarksText = it.filter { ch -> ch.isDigit() }.take(2) },
                label = { Text("Or Custom Marks (e.g. 20)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Use Simple Student-Friendly Language")
                Switch(checked = simpleLanguage, onCheckedChange = { simpleLanguage = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Include Diagrams & Derivations")
                Switch(checked = includeDiagrams, onCheckedChange = { includeDiagrams = it })
            }

            val finalMarks = customMarksText.toIntOrNull()?.coerceIn(1, 50) ?: selectedMarks
            Button(
                onClick = {
                    onGenerateAnswer(board, subject, topicInput, finalMarks, simpleLanguage, includeDiagrams)
                },
                enabled = topicInput.isNotBlank() && answerState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_exam_answer_button"),
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate ${finalMarks}-Mark Answer")
            }
        }

        item {
            val activeText = when (answerState) {
                is UiState.Streaming -> answerState.partialText
                is UiState.Success -> answerState.data
                else -> null
            }
            when (answerState) {
                is UiState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Structuring marking-scheme answer...")
                    }
                }
                is UiState.Error -> {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(answerState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }
                else -> if (!activeText.isNullOrBlank()) {
                    val finalMarks = customMarksText.toIntOrNull()?.coerceIn(1, 50) ?: selectedMarks
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "$subject • $finalMarks Marks",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                IconButton(
                                    onClick = {
                                        onSaveArtifact(
                                            "EXAM_ANSWER",
                                            topicInput.take(120),
                                            subject,
                                            "$board • $finalMarks Marks answer",
                                            activeText,
                                            "$finalMarks Marks",
                                        )
                                    },
                                ) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = "Save answer")
                                }
                            }
                            Text(activeText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionPaperAndPyqTab(
    defaultBoard: String,
    paperState: UiState<GeneratedQuestionPaper>,
    pyqState: UiState<String>,
    onGeneratePaper: (String, String, String, Int, Int, String, Boolean) -> Unit,
    onAnalyzePyq: (String, String, String) -> Unit,
    onSaveArtifact: (String, String, String, String, String, String) -> Unit,
) {
    var board by remember(defaultBoard) { mutableStateOf(defaultBoard) }
    var subject by remember { mutableStateOf("Mathematics") }
    var chapters by remember { mutableStateOf("Calculus, Matrices & Probability") }
    var totalMarksText by remember { mutableStateOf("50") }
    var durationText by remember { mutableStateOf("90") }
    var difficulty by remember { mutableStateOf("Balanced") }
    var internalChoices by remember { mutableStateOf(true) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Model Paper Generator & PYQ Analytics", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = board,
                onValueChange = { board = it },
                label = { Text("Board / University / Competitive Exam") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = chapters,
                onValueChange = { chapters = it },
                label = { Text("Chapters / Syllabus Scope") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = totalMarksText,
                    onValueChange = { totalMarksText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Total Marks") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Duration (mins)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Easy", "Balanced", "Hard", "JEE/Board Mix")) { d ->
                    FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Include Internal Choices (OR questions)")
                Switch(checked = internalChoices, onCheckedChange = { internalChoices = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onGeneratePaper(
                            board,
                            subject,
                            chapters,
                            totalMarksText.toIntOrNull()?.coerceIn(10, 200) ?: 50,
                            durationText.toIntOrNull()?.coerceIn(15, 240) ?: 90,
                            difficulty,
                            internalChoices,
                        )
                    },
                    enabled = paperState !is UiState.Loading,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("generate_paper_button"),
                ) {
                    Text("Model Paper")
                }
                OutlinedButton(
                    onClick = { onAnalyzePyq(board, subject, chapters) },
                    enabled = pyqState !is UiState.Loading,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("analyze_pyq_button"),
                ) {
                    Text("PYQ Trends")
                }
            }
        }

        item {
            when (paperState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(paperState.message, modifier = Modifier.padding(12.dp))
                }
                is UiState.Success -> {
                    val paper = paperState.data
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(paper.paperTitle, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${paper.boardOrExam} • ${paper.totalMarks} Marks • ${paper.durationMinutes} mins",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val body = buildString {
                                            appendLine(paper.paperTitle)
                                            appendLine(paper.disclaimer)
                                            paper.sections.forEach { sec ->
                                                appendLine("\n${sec.sectionTitle}: ${sec.instructions}")
                                                sec.questions.forEach { q ->
                                                    appendLine("${q.number}. ${q.prompt} [${q.marks}M]")
                                                    q.internalChoice?.let { appendLine("   OR $it") }
                                                    appendLine("   Key: ${q.answerOutline}")
                                                }
                                            }
                                        }
                                        onSaveArtifact("QUESTION_PAPER", paper.paperTitle, subject, "${paper.totalMarks}M model paper", body, "${paper.totalMarks}M")
                                    },
                                ) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = "Save paper")
                                }
                            }
                            Text(
                                paper.disclaimer,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                            paper.sections.forEach { sec ->
                                Text(sec.sectionTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(sec.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                sec.questions.forEach { q ->
                                    Text("${q.number}. ${q.prompt} (${q.marks}M)", style = MaterialTheme.typography.bodyMedium)
                                    q.internalChoice?.let {
                                        Text("OR: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Text("Answer Key: ${q.answerOutline}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        item {
            val pyqText = when (pyqState) {
                is UiState.Streaming -> pyqState.partialText
                is UiState.Success -> pyqState.data
                else -> null
            }
            if (pyqState is UiState.Loading) {
                CircularProgressIndicator()
            } else if (!pyqText.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Previous Paper Pattern Analysis", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(pyqText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizMockTestTab(
    defaultBoard: String,
    quizState: UiState<List<QuizQuestion>>,
    onGenerateQuiz: (String, String, String, String) -> Unit,
    onQuizCompletedXp: (Long) -> Unit,
) {
    var subject by remember { mutableStateOf("Physics") }
    var topic by remember { mutableStateOf("Laws of Motion & Friction") }
    var examTarget by remember(defaultBoard) { mutableStateOf(defaultBoard) }
    var difficulty by remember { mutableStateOf("Medium") }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    var submitted by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("AI Quiz & Mock Test Centre", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = examTarget,
                onValueChange = { examTarget = it },
                label = { Text("Exam / Board Target") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Chapter / Topic") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Easy", "Medium", "Hard", "JEE/NEET Level")) { d ->
                    FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                }
            }
            Button(
                onClick = {
                    selectedAnswers.clear()
                    submitted = false
                    onGenerateQuiz(subject, topic, examTarget, difficulty)
                },
                enabled = quizState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_quiz_button"),
            ) {
                Text("Launch 5-Question AI Mock Quiz")
            }
        }

        when (quizState) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(quizState.message, modifier = Modifier.padding(12.dp))
                }
            }
            is UiState.Success -> {
                val questions = quizState.data
                items(questions.indices.toList()) { idx ->
                    val q = questions[idx]
                    val chosen = selectedAnswers[idx]
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Q${idx + 1}. ${q.question}", style = MaterialTheme.typography.titleSmall)
                            q.options.forEachIndexed { optIdx, opt ->
                                val isSelected = chosen == optIdx
                                val isCorrect = submitted && optIdx == q.correctIndex
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { if (!submitted) selectedAnswers[idx] = optIdx },
                                    label = {
                                        Text(
                                            when {
                                                isCorrect -> "$opt (Correct)"
                                                submitted && isSelected -> "$opt (Your choice)"
                                                else -> opt
                                            }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (submitted) {
                                Text(
                                    "Explanation (${q.topicTag}): ${q.explanation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }
                item {
                    if (!submitted && questions.isNotEmpty()) {
                        Button(
                            onClick = {
                                submitted = true
                                val score = questions.indices.count { selectedAnswers[it] == questions[it].correctIndex }
                                onQuizCompletedXp((score * 15L) + 10L)
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_quiz_button"),
                        ) {
                            Text("Submit & Evaluate Performance")
                        }
                    } else if (submitted) {
                        val score = questions.indices.count { selectedAnswers[it] == questions[it].correctIndex }
                        val weakTopics = questions.indices
                            .filter { selectedAnswers[it] != questions[it].correctIndex }
                            .map { questions[it].topicTag }
                            .distinct()
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Score: $score / ${questions.size}", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    if (weakTopics.isEmpty()) "Mastery achieved across all tested concepts!"
                                    else "Weak areas to revise: ${weakTopics.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}
