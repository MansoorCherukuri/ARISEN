package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.UiState
import com.example.core.VoiceController
import com.example.data.DepartmentDiscipline
import com.example.data.MentorConfig
import com.example.data.SpecializedDepartment
import com.example.data.SpecializedDepartmentsCatalog
import com.example.data.StudentProfile
import com.example.ui.components.ActiveMentorBanner

private data class MatchedDiscipline(
    val department: SpecializedDepartment,
    val discipline: DepartmentDiscipline,
)

private fun departmentIcon(deptId: String): ImageVector = when (deptId) {
    "dept_inclusive" -> Icons.Default.AccessibilityNew
    "dept_personal_dev" -> Icons.Default.Psychology
    "dept_career_guidance" -> Icons.Default.School
    "dept_assessment" -> Icons.AutoMirrored.Filled.FactCheck
    "dept_sports" -> Icons.Default.FitnessCenter
    "dept_arts" -> Icons.Default.Palette
    "dept_research" -> Icons.Default.Science
    "dept_agri" -> Icons.Default.Grass
    "dept_design" -> Icons.Default.Architecture
    "dept_law" -> Icons.Default.Gavel
    "dept_commerce" -> Icons.Default.BusinessCenter
    "dept_medical" -> Icons.Default.LocalHospital
    "dept_engineering" -> Icons.Default.Engineering
    "dept_humanities" -> Icons.AutoMirrored.Filled.MenuBook
    else -> Icons.Default.AccountBalance
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DepartmentsScreen(
    profile: StudentProfile?,
    mentorConfig: MentorConfig,
    departmentState: UiState<String>,
    onOpenMentor: () -> Unit,
    onRunDepartmentCoach: (
        departmentName: String,
        disciplineName: String,
        mode: String,
        prompt: String,
        accessibleReading: Boolean,
    ) -> Unit,
    onSaveArtifact: (type: String, title: String, subject: String, summary: String, content: String, tag: String) -> Unit,
    initialDepartmentId: String? = null,
) {
    val context = LocalContext.current
    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val initialDept = remember(initialDepartmentId) {
        initialDepartmentId?.let { id ->
            SpecializedDepartmentsCatalog.departments.find { it.id == id }
        }
    }
    var activeDepartment by remember(initialDept) { mutableStateOf(initialDept) }
    var activeDiscipline by remember(initialDept) {
        mutableStateOf(initialDept?.disciplines?.firstOrNull())
    }
    var selectedMode by remember(initialDept) {
        mutableStateOf(initialDept?.aiModes?.firstOrNull() ?: "Concept Tutor")
    }
    var userPrompt by remember { mutableStateOf("") }
    var accessibleReadingMode by remember(initialDept) {
        mutableStateOf(initialDept?.id == "dept_inclusive")
    }

    fun openDepartment(dept: SpecializedDepartment, discipline: DepartmentDiscipline = dept.disciplines.first()) {
        activeDepartment = dept
        activeDiscipline = discipline
        selectedMode = dept.aiModes.firstOrNull() ?: "Concept Tutor"
        accessibleReadingMode = dept.id == "dept_inclusive"
    }

    val openDept = activeDepartment
    if (openDept != null) {
        BackHandler {
            activeDepartment = null
        }
        val currentDiscipline = activeDiscipline ?: openDept.disciplines.first()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("department_detail_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ActiveMentorBanner(
                    mentorConfig = mentorConfig,
                    contextLabel = openDept.shortName,
                    onOpenMentorStudio = onOpenMentor,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { activeDepartment = null },
                    modifier = Modifier.testTag("department_back_to_all_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("All 14 AI Departments")
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), MaterialTheme.shapes.medium),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = departmentIcon(openDept.id),
                                contentDescription = openDept.name,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Department ${openDept.number} • ${openDept.disciplines.size} Specializations",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(openDept.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                openDept.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "Select Specialization (${openDept.disciplines.size})",
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    openDept.disciplines.forEach { disc ->
                        FilterChip(
                            selected = currentDiscipline.id == disc.id,
                            onClick = { activeDiscipline = disc },
                            label = { Text(disc.name) },
                            modifier = Modifier.testTag("discipline_chip_${disc.id}"),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Focus: ${currentDiscipline.focusSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            item {
                Text("AI Coaching Mode", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(openDept.aiModes) { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dyslexia-Friendly & Accessible Reading", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Shorter chunks, plain steps & wider line spacing",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = accessibleReadingMode,
                        onCheckedChange = { accessibleReadingMode = it },
                        modifier = Modifier.testTag("department_accessible_switch"),
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = userPrompt,
                    onValueChange = { userPrompt = it },
                    label = { Text("Ask, paste an answer to evaluate, or request a plan in ${currentDiscipline.name}") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("department_prompt_input"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val effectivePrompt = userPrompt.ifBlank {
                            "Give me a structured mastery guide, key concepts, practical examples, and 2 practice tasks for ${currentDiscipline.name} ($selectedMode)."
                        }
                        onRunDepartmentCoach(
                            openDept.name,
                            currentDiscipline.name,
                            selectedMode,
                            effectivePrompt,
                            accessibleReadingMode,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("department_generate_button"),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Run ${mentorConfig.mentorName} • $selectedMode")
                }
            }

            item {
                when (departmentState) {
                    is UiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Generating specialized guidance for ${currentDiscipline.name}...")
                        }
                    }

                    is UiState.Streaming -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                        ) {
                            Text(
                                text = departmentState.partialText,
                                style = if (accessibleReadingMode) {
                                    MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp, letterSpacing = 0.5.sp)
                                } else {
                                    MaterialTheme.typography.bodyMedium
                                },
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }

                    is UiState.Success -> {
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
                                        "${currentDiscipline.name} • $selectedMode",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            voiceController.speak(
                                                text = departmentState.data,
                                                languageTag = mentorConfig.languageCode ?: "en-IN",
                                                speed = mentorConfig.voiceSpeed.toFloat(),
                                                pitch = mentorConfig.voicePitch.toFloat(),
                                            )
                                        },
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read aloud")
                                    }
                                    IconButton(
                                        onClick = {
                                            onSaveArtifact(
                                                "DEPARTMENT_NOTE",
                                                "${currentDiscipline.name} ($selectedMode)",
                                                openDept.shortName,
                                                departmentState.data.take(180),
                                                departmentState.data,
                                                "Dept ${openDept.number}",
                                            )
                                        },
                                    ) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to library")
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = departmentState.data,
                                    style = if (accessibleReadingMode) {
                                        MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp, letterSpacing = 0.5.sp)
                                    } else {
                                        MaterialTheme.typography.bodyMedium
                                    },
                                )
                            }
                        }
                    }

                    is UiState.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = departmentState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    else -> {}
                }
            }
        }
        return
    }

    val query = searchQuery.trim()
    val filteredDepartments = remember(query, selectedCategory) {
        SpecializedDepartmentsCatalog.departments.filter { dept ->
            val catOk = selectedCategory == "All" || dept.categoryGroup == selectedCategory
            val queryOk = query.isBlank() ||
                dept.name.contains(query, ignoreCase = true) ||
                dept.tagline.contains(query, ignoreCase = true) ||
                dept.disciplines.any {
                    it.name.contains(query, ignoreCase = true) ||
                        it.focusSummary.contains(query, ignoreCase = true)
                }
            catOk && queryOk
        }
    }

    val matchingDisciplines = remember(query, selectedCategory) {
        if (query.isBlank()) {
            emptyList()
        } else {
            SpecializedDepartmentsCatalog.departments
                .filter { selectedCategory == "All" || it.categoryGroup == selectedCategory }
                .flatMap { dept ->
                    dept.disciplines
                        .filter {
                            it.name.contains(query, ignoreCase = true) ||
                                it.focusSummary.contains(query, ignoreCase = true)
                        }
                        .map { disc -> MatchedDiscipline(dept, disc) }
                }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("departments_directory_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ActiveMentorBanner(
                mentorConfig = mentorConfig,
                contextLabel = "14 AI Departments Guide",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Specialized AI Departments", style = MaterialTheme.typography.headlineSmall)
            Text(
                "${SpecializedDepartmentsCatalog.departments.size} Departments • ${SpecializedDepartmentsCatalog.totalDisciplineCount} AI Programs for ${profile?.displayName ?: "Students"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search all 14 departments & 167 subjects (e.g., Robotics, MBBS, Moot Court, Dairy)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear department search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("departments_search_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SpecializedDepartmentsCatalog.categoryGroups) { group ->
                    FilterChip(
                        selected = selectedCategory == group,
                        onClick = { selectedCategory = group },
                        label = { Text(group) },
                        modifier = Modifier.testTag("dept_filter_chip_$group"),
                    )
                }
            }
        }

        if (matchingDisciplines.isNotEmpty()) {
            item {
                Text(
                    "Direct Subject Matches (${matchingDisciplines.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(matchingDisciplines.take(12), key = { it.discipline.id }) { match ->
                Card(
                    onClick = { openDepartment(match.department, match.discipline) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                        .testTag("matched_discipline_${match.discipline.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(match.discipline.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${match.department.shortName} • ${match.discipline.focusSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open ${match.discipline.name}", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        item {
            Text(
                "Academic & Professional Departments (${filteredDepartments.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        items(filteredDepartments, key = { it.id }) { dept ->
            Card(
                onClick = { openDepartment(dept) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), MaterialTheme.shapes.medium)
                    .testTag("department_card_${dept.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = departmentIcon(dept.id),
                                contentDescription = dept.name,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(
                                        text = "#${dept.number} • ${dept.disciplines.size} Disciplines",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(dept.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                dept.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open ${dept.shortName}",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Text(
                        text = dept.disciplines.take(4).joinToString(" • ") { it.name.removePrefix("AI ") } +
                            if (dept.disciplines.size > 4) " +${dept.disciplines.size - 4} more" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
