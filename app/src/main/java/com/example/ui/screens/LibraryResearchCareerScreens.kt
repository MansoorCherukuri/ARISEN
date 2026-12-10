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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Work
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.AcademicCatalogs
import com.example.data.CareerRoadmapResult
import com.example.data.MentorConfig
import com.example.data.SavedArtifact
import com.example.data.StudentProfile
import com.example.ui.components.ActiveMentorBanner

@Composable
fun DigitalLibraryScreen(
    mentorConfig: MentorConfig,
    savedArtifacts: List<SavedArtifact>,
    libraryState: UiState<String>,
    onOpenMentor: () -> Unit,
    onRunAssistant: (title: String, passage: String, action: String) -> Unit,
    onDeleteArtifact: (String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var docTitle by remember { mutableStateOf("NCERT Electrostatics Summary") }
    var docPassage by remember { mutableStateOf("Electric flux through a closed Gaussian surface equals enclosed charge divided by epsilon_0. Conductors have zero internal electric field in electrostatic equilibrium.") }
    var actionMode by remember { mutableStateOf("Revision Notes & Key Concepts") }

    val filteredOer = AcademicCatalogs.libraryResources.filter {
        searchQuery.isBlank() ||
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.subject.contains(searchQuery, ignoreCase = true) ||
            it.authorOrPublisher.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ActiveMentorBanner(
                mentorConfig = mentorConfig,
                contextLabel = "Digital Library Reader",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("AI Digital Library & Open Resources", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search textbooks, subjects, or authors...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("library_search_input"),
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), MaterialTheme.shapes.medium),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI Library Document Assistant", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = docTitle,
                        onValueChange = { docTitle = it },
                        label = { Text("Document / Chapter Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = docPassage,
                        onValueChange = { docPassage = it },
                        label = { Text("Paste Study Notes or Passage") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Revision Notes & Key Concepts", "Chapter Summary", "Document Q&A Questions", "Explain Simply")) { a ->
                            FilterChip(selected = actionMode == a, onClick = { actionMode = a }, label = { Text(a) })
                        }
                    }
                    Button(
                        onClick = { onRunAssistant(docTitle, docPassage, actionMode) },
                        enabled = docPassage.isNotBlank() && libraryState !is UiState.Loading,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_library_ai_button"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyze with AI Assistant")
                    }
                    val aiText = when (libraryState) {
                        is UiState.Streaming -> libraryState.partialText
                        is UiState.Success -> libraryState.data
                        else -> null
                    }
                    if (libraryState is UiState.Loading) CircularProgressIndicator()
                    else if (libraryState is UiState.Error) Text(libraryState.message, color = MaterialTheme.colorScheme.error)
                    else if (!aiText.isNullOrBlank()) {
                        Text(aiText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            Text("Open Educational Resources (Copyright-Safe)", style = MaterialTheme.typography.titleMedium)
        }
        items(filteredOer, key = { it.id }) { res ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(res.title, style = MaterialTheme.typography.titleSmall)
                    }
                    Text("${res.authorOrPublisher} • ${res.courseLevel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(res.abstractText, style = MaterialTheme.typography.bodySmall)
                    Text(res.licenseNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = {
                            docTitle = res.title
                            docPassage = res.abstractText
                            onRunAssistant(res.title, res.abstractText, actionMode)
                        },
                    ) {
                        Text("Summarize with AI")
                    }
                }
            }
        }

        item {
            Text("Your Cloud-Saved Study Collection (${savedArtifacts.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(savedArtifacts, key = { it.id }) { art ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(art.title, style = MaterialTheme.typography.titleSmall)
                            Text("${art.artifactType} • ${art.subject} ${art.marksTag}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        IconButton(onClick = { onDeleteArtifact(art.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete saved note", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Text(art.content.take(400), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun ResearchProjectScreen(
    profile: StudentProfile?,
    mentorConfig: MentorConfig,
    researchState: UiState<String>,
    onOpenMentor: () -> Unit,
    onRunAssistant: (category: String, level: String, mode: String, topic: String) -> Unit,
    onSaveArtifact: (String, String, String, String, String, String) -> Unit,
) {
    var category by remember { mutableStateOf(AcademicCatalogs.projectCategories.first()) }
    var level by remember(profile) { mutableStateOf(profile?.educationalLevel ?: "Engineering (B.Tech / B.E)") }
    var mode by remember { mutableStateOf("Project Architecture & Guide") }
    var topic by remember { mutableStateOf("AI-powered Crop Disease Early Detection using Edge Vision") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ActiveMentorBanner(
                mentorConfig = mentorConfig,
                contextLabel = "Research & Innovation Mentor",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("AI Project Development & Research Centre", style = MaterialTheme.typography.headlineSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AcademicCatalogs.projectCategories) { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Project Architecture & Guide", "Research Literature & Citations", "Project Idea Discovery", "Testing & Viva Prep")) { m ->
                    FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                }
            }
            OutlinedTextField(
                value = level,
                onValueChange = { level = it },
                label = { Text("Academic Level (School / Diploma / B.Tech / PG / PhD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Project Idea or Research Topic") },
                modifier = Modifier.fillMaxWidth().testTag("research_topic_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onRunAssistant(category, level, mode, topic) },
                enabled = topic.isNotBlank() && researchState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_research_button"),
            ) {
                Icon(Icons.Default.RocketLaunch, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate Project / Research Blueprint")
            }
        }

        item {
            val activeText = when (researchState) {
                is UiState.Streaming -> researchState.partialText
                is UiState.Success -> researchState.data
                else -> null
            }
            when (researchState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(researchState.message, color = MaterialTheme.colorScheme.error)
                else -> if (!activeText.isNullOrBlank()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("$category Blueprint", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                                IconButton(
                                    onClick = { onSaveArtifact("PROJECT", topic.take(120), category, mode, activeText, level) },
                                ) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = "Save blueprint")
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
fun CareerGuidanceScreen(
    profile: StudentProfile?,
    mentorConfig: MentorConfig,
    careerState: UiState<CareerRoadmapResult>,
    onOpenMentor: () -> Unit,
    onGenerateCareer: (qualification: String, interests: String, skills: String, region: String) -> Unit,
    onSaveArtifact: (String, String, String, String, String, String) -> Unit,
) {
    var qualification by remember(profile) { mutableStateOf("${profile?.educationalLevel ?: "Higher Secondary"} (${profile?.classOrCourse ?: "MPC"})") }
    var interests by remember(profile) { mutableStateOf(profile?.careerInterests ?: "AI Systems, Robotics & Product Engineering") }
    var skills by remember { mutableStateOf("Python, Mathematics, Problem Solving") }
    var region by remember(profile) { mutableStateOf(profile?.stateName ?: "India & Global") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ActiveMentorBanner(
                mentorConfig = mentorConfig,
                contextLabel = "Career & Skill Advisor",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("AI Career Guidance & Skill Roadmap", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = qualification,
                onValueChange = { qualification = it },
                label = { Text("Current Qualification & Stream") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = interests,
                onValueChange = { interests = it },
                label = { Text("Career Interests") },
                modifier = Modifier.fillMaxWidth().testTag("career_interests_input"),
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = skills,
                onValueChange = { skills = it },
                label = { Text("Current Skills") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = region,
                onValueChange = { region = it },
                label = { Text("Preferred Region / Market") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { onGenerateCareer(qualification, interests, skills, region) },
                enabled = careerState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_career_button"),
            ) {
                Icon(Icons.Default.Work, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Build Career Roadmap")
            }
        }

        item {
            when (careerState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(careerState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    val res = careerState.data
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(res.recommendedRole, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
                                IconButton(
                                    onClick = {
                                        val body = buildString {
                                            appendLine("Role: ${res.recommendedRole}")
                                            appendLine(res.fitSummary)
                                            appendLine("\nSkills: ${res.requiredSkills.joinToString(", ")}")
                                            appendLine("Exams/Certs: ${res.entranceExamsOrCerts.joinToString(", ")}")
                                            appendLine("\nMilestones:")
                                            res.milestones.forEachIndexed { idx, m -> appendLine("${idx + 1}. $m") }
                                        }
                                        onSaveArtifact("CAREER_ROADMAP", res.recommendedRole, "Career", res.fitSummary.take(200), body, "Roadmap")
                                    },
                                ) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = "Save roadmap")
                                }
                            }
                            Text(res.fitSummary, style = MaterialTheme.typography.bodyMedium)
                            Text("Key Skills to Master:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            res.requiredSkills.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            Text("Relevant Entrance Exams / Certifications:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            res.entranceExamsOrCerts.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            Text("Actionable Milestones:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            res.milestones.forEachIndexed { idx, m -> Text("${idx + 1}. $m", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}
