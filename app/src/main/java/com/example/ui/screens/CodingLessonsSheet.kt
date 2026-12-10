package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CodingCurriculumCatalog
import com.example.core.CodingLessonItem
import com.example.core.CodingLevels
import com.example.core.CodingPracticeExercise

@Composable
internal fun CodingLessonsSheetOverlay(
    visible: Boolean,
    selectedLanguage: String,
    skillLevel: String,
    completedLessons: Set<String>,
    practiceExercises: List<CodingPracticeExercise>,
    onClose: () -> Unit,
    onSelectLevel: (level: String, assessed: Boolean) -> Unit,
    onStartLesson: (CodingLessonItem) -> Unit,
    onLoadExercise: (CodingPracticeExercise) -> Unit,
    onRunCustomTopic: (String) -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 8 },
        exit = fadeOut() + slideOutVertically { it / 8 },
    ) {
        BackHandler(enabled = visible, onBack = onClose)

        var searchQuery by remember { mutableStateOf("") }
        var curriculumFilter by remember { mutableStateOf("All Stages") }
        var showDiagnostic by remember { mutableStateOf(false) }
        var q1Basics by remember { mutableIntStateOf(0) }
        var q2LoopsDebug by remember { mutableIntStateOf(0) }
        var q3Dsa by remember { mutableIntStateOf(0) }

        val q = searchQuery.trim()
        val filteredLessons = remember(q, curriculumFilter) {
            CodingCurriculumCatalog.lessons.filter { lesson ->
                val stageMatch = curriculumFilter == "All Stages" || lesson.stage == curriculumFilter
                val queryMatch = q.isBlank() ||
                    lesson.title.contains(q, ignoreCase = true) ||
                    lesson.summary.contains(q, ignoreCase = true) ||
                    lesson.stage.contains(q, ignoreCase = true)
                stageMatch && queryMatch
            }
        }
        val nextLesson = remember(skillLevel, completedLessons) {
            CodingCurriculumCatalog.lessons.firstOrNull {
                it.stage == skillLevel && !completedLessons.contains(it.id)
            } ?: CodingCurriculumCatalog.lessons.firstOrNull {
                !completedLessons.contains(it.id)
            } ?: CodingCurriculumCatalog.lessons.first()
        }

        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize().testTag("coding_lessons_sheet"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0E1424))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lessons, Roadmap & Exercises", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Structured learning from Zero to Advanced • $selectedLanguage",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(48.dp).testTag("coding_lessons_close_button"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close lessons")
                    }
                }
                HorizontalDivider(color = Color(0xFF233050))

                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("coding_lessons_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search beginner lessons & debugging topics...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear coding search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("coding_search_input"),
                        )
                    }

                    if (q.isBlank()) {
                        item {
                            CodingLevelCard(
                                skillLevel = skillLevel,
                                completedCount = completedLessons.size,
                                totalCount = CodingCurriculumCatalog.lessons.size,
                                showDiagnostic = showDiagnostic,
                                nextLesson = nextLesson,
                                onSelectLevel = { onSelectLevel(it, false) },
                                onToggleDiagnostic = { showDiagnostic = !showDiagnostic },
                                onStartLesson = {
                                    onStartLesson(it)
                                    onClose()
                                },
                            )
                        }
                        if (showDiagnostic) {
                            item {
                                CodingLevelQuizCard(
                                    q1Basics = q1Basics,
                                    q2LoopsDebug = q2LoopsDebug,
                                    q3Dsa = q3Dsa,
                                    onSetQ1 = { q1Basics = it },
                                    onSetQ2 = { q2LoopsDebug = it },
                                    onSetQ3 = { q3Dsa = it },
                                    onApplyDiagnostic = {
                                        val detected = CodingCurriculumCatalog.evaluatePlacementLevel(q1Basics, q2LoopsDebug, q3Dsa)
                                        onSelectLevel(detected, true)
                                        showDiagnostic = false
                                    },
                                )
                            }
                        }
                    }

                    if (q.isNotBlank() && filteredLessons.isEmpty()) {
                        item {
                            AssistChip(
                                onClick = {
                                    onRunCustomTopic(q)
                                    onClose()
                                },
                                label = { Text("Ask Kael to teach \"$q\" at $skillLevel level") },
                            )
                        }
                    }

                    item {
                        Text("Progressive Roadmap (Basics -> Intermediate -> Advanced)", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("All Stages") + CodingLevels.all) { stage ->
                                FilterChip(
                                    selected = curriculumFilter == stage,
                                    onClick = { curriculumFilter = stage },
                                    label = { Text(if (stage == CodingLevels.ZERO) "From Zero" else stage) },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("coding_curriculum_row"),
                        ) {
                            items(filteredLessons, key = { it.id }) { lesson ->
                                val done = completedLessons.contains(lesson.id)
                                Card(
                                    onClick = {
                                        onStartLesson(lesson)
                                        onClose()
                                    },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (lesson.stage == skillLevel) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                    ),
                                    modifier = Modifier
                                        .width(230.dp)
                                        .border(
                                            width = 1.dp,
                                            color = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                            shape = MaterialTheme.shapes.medium,
                                        )
                                        .testTag("coding_lesson_${lesson.id}"),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = MaterialTheme.shapes.small,
                                            ) {
                                                Text(
                                                    text = if (lesson.stage == CodingLevels.ZERO) "From Zero" else lesson.stage,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                            if (done) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Practiced",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(lesson.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = lesson.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        BeginnerPracticeExercisesSection(
                            exercises = practiceExercises,
                            onLoadExercise = {
                                onLoadExercise(it)
                                onClose()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CodingLanguagePickerOverlay(
    visible: Boolean,
    languages: List<String>,
    selectedLanguage: String,
    onDismiss: () -> Unit,
    onSelectLanguage: (String) -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        BackHandler(enabled = visible, onBack = onDismiss)
        var langQuery by remember { mutableStateOf("") }
        val filtered = remember(langQuery, languages) {
            val q = langQuery.trim()
            if (q.isBlank()) languages else languages.filter { it.contains(q, ignoreCase = true) }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(onClick = onDismiss)
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = Color(0xFF101728),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), MaterialTheme.shapes.large)
                    .clickable(enabled = false) {}
                    .testTag("coding_language_dialog"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Select Language (${languages.size})", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close language picker")
                        }
                    }
                    OutlinedTextField(
                        value = langQuery,
                        onValueChange = { langQuery = it },
                        placeholder = { Text("Filter languages (Python, Kotlin, Java...)...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("coding_language_search_input"),
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    ) {
                        items(filtered) { lang ->
                            val isSel = lang == selectedLanguage
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                                    .clickable {
                                        onSelectLanguage(lang)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                                    .testTag("coding_lang_chip_$lang"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = lang,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                )
                                if (isSel) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodingLevelCard(
    skillLevel: String,
    completedCount: Int,
    totalCount: Int,
    showDiagnostic: Boolean,
    nextLesson: CodingLessonItem,
    onSelectLevel: (String) -> Unit,
    onToggleDiagnostic: () -> Unit,
    onStartLesson: (CodingLessonItem) -> Unit,
) {
    val progress = (completedCount.toFloat() / totalCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Level: $skillLevel",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.testTag("coding_active_level_text"),
                        )
                        Text(
                            text = "$completedCount / $totalCount lessons practiced (Basics -> Advanced)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = onToggleDiagnostic,
                    modifier = Modifier.testTag("coding_assessment_toggle_button"),
                ) {
                    Text(if (showDiagnostic) "Hide Check" else "Check Level")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = CodingLevels.stageDescription(skillLevel),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CodingLevels.all) { lvl ->
                    FilterChip(
                        selected = skillLevel == lvl,
                        onClick = { onSelectLevel(lvl) },
                        label = { Text(lvl) },
                        modifier = Modifier.testTag("coding_level_chip_$lvl"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { onStartLesson(nextLesson) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("coding_start_from_zero_button"),
            ) {
                Text(
                    text = if (completedCount == 0) "Start From Beginning (Lesson 1)" else "Next: ${nextLesson.title}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CodingLevelQuizCard(
    q1Basics: Int,
    q2LoopsDebug: Int,
    q3Dsa: Int,
    onSetQ1: (Int) -> Unit,
    onSetQ2: (Int) -> Unit,
    onSetQ3: (Int) -> Unit,
    onApplyDiagnostic: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Quick 3-Question Level Check", style = MaterialTheme.typography.titleSmall)
            LevelChoiceRow(
                question = "1. Have you written code or variables (like x = 5) before?",
                options = listOf("Never coded" to 0, "Seen print/vars" to 1, "Write if/else" to 2, "Very fluent" to 3),
                selectedScore = q1Basics,
                onSelect = onSetQ1,
                tagPrefix = "diag_q1",
            )
            LevelChoiceRow(
                question = "2. Comfort with loops & fixing error messages (bugs)?",
                options = listOf("No idea yet" to 0, "Learning loops" to 1, "Can fix errors" to 2, "Debug traces fast" to 3),
                selectedScore = q2LoopsDebug,
                onSelect = onSetQ2,
                tagPrefix = "diag_q2",
            )
            LevelChoiceRow(
                question = "3. Familiarity with recursion, OOP, DSA, or Big-O?",
                options = listOf("None" to 0, "Basic lists" to 1, "OOP/Maps" to 2, "Graphs/DP" to 3),
                selectedScore = q3Dsa,
                onSelect = onSetQ3,
                tagPrefix = "diag_q3",
            )
            Button(
                onClick = onApplyDiagnostic,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("coding_apply_assessment_button"),
            ) {
                Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Detect & Apply My Level")
            }
        }
    }
}

@Composable
private fun LevelChoiceRow(
    question: String,
    options: List<Pair<String, Int>>,
    selectedScore: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(question, style = MaterialTheme.typography.bodySmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(options) { (label, score) ->
                FilterChip(
                    selected = selectedScore == score,
                    onClick = { onSelect(score) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("${tagPrefix}_$score"),
                )
            }
        }
    }
}
