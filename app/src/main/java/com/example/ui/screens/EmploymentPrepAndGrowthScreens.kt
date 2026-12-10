package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.School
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.EmploymentAlertConfig
import com.example.data.EmploymentCatalog
import com.example.data.SkillTrackEntry
import com.example.data.StudentProfile

@Composable
fun EmploymentAiOutputCard(
    title: String,
    subjectTag: String,
    state: UiState<String>,
    onSaveToLibrary: (title: String, subject: String, content: String) -> Unit,
) {
    val activeText = when (state) {
        is UiState.Streaming -> state.partialText
        is UiState.Success -> state.data
        else -> null
    }
    when (state) {
        is UiState.Loading -> CircularProgressIndicator()
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        else -> if (!activeText.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                    .testTag("employment_ai_output_card"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                        IconButton(onClick = { onSaveToLibrary(title, subjectTag, activeText) }) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to Digital Library")
                        }
                    }
                    Text(activeText, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun AiJobMatchingSectionContent(
    prefs: EmploymentAlertConfig,
    profile: StudentProfile?,
    coachState: UiState<String>,
    onRunJobMatcher: (EmploymentAlertConfig, ageYears: String, focusQuestion: String) -> Unit,
    onSaveToLibrary: (String, String, String) -> Unit,
) {
    var education by remember(prefs) { mutableStateOf(prefs.educationTier) }
    var experience by remember(prefs) { mutableStateOf(prefs.experienceLevel) }
    var ageYears by remember { mutableStateOf("22") }
    var skills by remember(prefs) { mutableStateOf(prefs.skills.orEmpty().ifBlank { "MS Office, Communication, Python" }) }
    var locations by remember(prefs) { mutableStateOf(prefs.preferredLocations.orEmpty().ifBlank { "Hyderabad, Bengaluru, Remote" }) }
    var inclusion by remember(prefs) { mutableStateOf(prefs.inclusionFocus ?: "General") }
    var goal by remember(prefs) { mutableStateOf(prefs.careerGoal.orEmpty().ifBlank { "Find stable government or software career opportunities" }) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("AI Job Matching & Career Guidance", style = MaterialTheme.typography.titleMedium)
            Text(
                "Discover roles, required exams, and skill gaps matched to your qualification, age, skills, experience & location.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Qualification Tier", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EmploymentCatalog.educationTiers.filter { it != "All" }) { tier ->
                    FilterChip(selected = education == tier, onClick = { education = tier }, label = { Text(tier) })
                }
            }
            Text("Community / Inclusion Track", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EmploymentCatalog.inclusionGroups) { inc ->
                    FilterChip(selected = inclusion == inc, onClick = { inclusion = inc }, label = { Text(inc) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = ageYears,
                    onValueChange = { ageYears = it },
                    label = { Text("Age") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = experience,
                    onValueChange = { experience = it },
                    label = { Text("Experience") },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f),
                )
            }
            OutlinedTextField(
                value = skills,
                onValueChange = { skills = it },
                label = { Text("Skills & Certifications") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = locations,
                onValueChange = { locations = it },
                label = { Text("Preferred Locations / Remote") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = goal,
                onValueChange = { goal = it },
                label = { Text("Career Goal or Question") },
                modifier = Modifier.fillMaxWidth().testTag("ai_job_match_goal_input"),
            )
            Button(
                onClick = {
                    val updated = prefs.copy(
                        educationTier = education,
                        experienceLevel = experience,
                        skills = skills,
                        preferredLocations = locations,
                        careerGoal = goal,
                        inclusionFocus = inclusion,
                    )
                    onRunJobMatcher(updated, ageYears, goal)
                },
                enabled = coachState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_ai_job_match_button"),
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run AI Job Matching & Guidance")
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    EmploymentAiOutputCard(
        title = "AI Job Match & Career Path ($education)",
        subjectTag = "Employment Guidance",
        state = coachState,
        onSaveToLibrary = onSaveToLibrary,
    )
}

@Composable
fun ResumeAndInterviewCenterContent(
    preferredLanguage: String,
    coachState: UiState<String>,
    onRunTool: (mode: String, targetRole: String, candidateSummary: String, lang: String) -> Unit,
    onSaveToLibrary: (String, String, String) -> Unit,
) {
    val tools = listOf(
        "Resume Builder",
        "Cover Letter Generator",
        "Interview Preparation",
        "Mock Interview Q&A",
        "Aptitude Practice",
        "Communication Training",
        "Portfolio Development",
    )
    var selectedTool by remember { mutableStateOf(tools.first()) }
    var targetRole by remember { mutableStateOf("Software / Junior Analyst / SSC Candidate") }
    var background by remember { mutableStateOf("Final year graduate with Python, SQL, project leadership, and strong English communication skills.") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Resume, Interview & Portfolio Studio", style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tools) { tool ->
                    FilterChip(
                        selected = selectedTool == tool,
                        onClick = { selectedTool = tool },
                        label = { Text(tool) },
                        modifier = Modifier.testTag("resume_tool_chip_$tool"),
                    )
                }
            }
            OutlinedTextField(
                value = targetRole,
                onValueChange = { targetRole = it },
                label = { Text("Target Role / Exam / Company") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = background,
                onValueChange = { background = it },
                label = { Text("Your Education, Projects, Experience or Mock Prompt") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("resume_background_input"),
            )
            Button(
                onClick = { onRunTool(selectedTool, targetRole, background, preferredLanguage) },
                enabled = coachState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_resume_tool_button"),
            ) {
                Icon(Icons.Default.BusinessCenter, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate $selectedTool")
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    EmploymentAiOutputCard(
        title = selectedTool,
        subjectTag = targetRole,
        state = coachState,
        onSaveToLibrary = onSaveToLibrary,
    )
}

@Composable
fun SkillDevelopmentSectionContent(
    preferredLanguage: String,
    coachState: UiState<String>,
    onRunSkillCoach: (track: SkillTrackEntry, level: String, goal: String, lang: String) -> Unit,
    onSaveToLibrary: (String, String, String) -> Unit,
) {
    val context = LocalContext.current
    var selectedTrack by remember { mutableStateOf(EmploymentCatalog.skillTracks.first()) }
    var level by remember { mutableStateOf("Beginner") }
    var goal by remember { mutableStateOf("Build job-ready practical skills in 4 weeks") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("AI Skill Development Centre", style = MaterialTheme.typography.titleMedium)
            Text("Selected Track: ${selectedTrack.title}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("Beginner", "Intermediate", "Job-Switch")) { lv ->
                    FilterChip(selected = level == lv, onClick = { level = lv }, label = { Text(lv) })
                }
            }
            OutlinedTextField(
                value = goal,
                onValueChange = { goal = it },
                label = { Text("Learning Goal") },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onRunSkillCoach(selectedTrack, level, goal, preferredLanguage) },
                enabled = coachState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_skill_coach_button"),
            ) {
                Icon(Icons.Default.School, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start AI 4-Week Skill Plan")
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    EmploymentCatalog.skillTracks.forEach { track ->
        Card(
            onClick = { selectedTrack = track },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .border(
                    width = if (selectedTrack.id == track.id) 2.dp else 1.dp,
                    color = if (selectedTrack.id == track.id) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.medium,
                )
                .testTag("skill_track_${track.id}"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${track.title} (${track.domain})", style = MaterialTheme.typography.titleSmall)
                Text("For: ${track.targetAudience}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Text("Modules: ${track.modules.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { openExternalHttpsUrl(context, track.officialPortalUrl) }) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Open ${track.officialPortalName}")
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    EmploymentAiOutputCard(
        title = "${selectedTrack.title} Roadmap",
        subjectTag = selectedTrack.domain,
        state = coachState,
        onSaveToLibrary = onSaveToLibrary,
    )
}

@Composable
fun SelfEmploymentAndSchemesContent(
    isSchemesSection: Boolean,
    preferredLanguage: String,
    coachState: UiState<String>,
    onRunBusinessCoach: (idea: String, cityBudget: String, inclusion: String, lang: String) -> Unit,
    onSaveToLibrary: (String, String, String) -> Unit,
) {
    val context = LocalContext.current
    var inclusionFilter by remember { mutableStateOf("All") }
    var idea by remember { mutableStateOf("Digital marketing, web design & local MSME service agency") }
    var cityBudget by remember { mutableStateOf("Tier-2 City / Rural Town, starter budget INR 50,000") }

    if (!isSchemesSection) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), MaterialTheme.shapes.medium),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Freelancing, Startups & Self-Employment Builder", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = idea,
                    onValueChange = { idea = it },
                    label = { Text("Freelance Skill or Startup / Business Idea") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = cityBudget,
                    onValueChange = { cityBudget = it },
                    label = { Text("Location & Initial Budget") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onRunBusinessCoach(idea, cityBudget, inclusionFilter, preferredLanguage) },
                    enabled = coachState !is UiState.Loading,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_business_coach_button"),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Build Business Plan & Scheme Match")
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        EmploymentAiOutputCard(
            title = "Business & Freelance Blueprint",
            subjectTag = "Self-Employment",
            state = coachState,
            onSaveToLibrary = onSaveToLibrary,
        )
        Spacer(modifier = Modifier.height(10.dp))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Diversity3, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Inclusive Support & Govt Employment Schemes", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Dedicated support for Rural Communities, Women & Career Restart, Persons with Disabilities (PwD), and Fresh Graduates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("All", "Rural Community", "Women & Career Restart", "Persons with Disabilities (PwD)", "Fresh Graduate")) { f ->
                    FilterChip(selected = inclusionFilter == f, onClick = { inclusionFilter = f }, label = { Text(f) })
                }
            }
        }
    }

    val schemes = EmploymentCatalog.govtSchemes.filter {
        inclusionFilter == "All" || it.inclusionFocus.contains(inclusionFilter, ignoreCase = true)
    }
    schemes.forEach { scheme ->
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                .testTag("scheme_card_${scheme.id}"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(scheme.name, style = MaterialTheme.typography.titleSmall)
                Text(scheme.ministry, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Text(scheme.benefitSummary, style = MaterialTheme.typography.bodySmall)
                Text("Eligibility: ${scheme.eligibility}", style = MaterialTheme.typography.bodySmall)
                Text("Focus: ${scheme.inclusionFocus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                OutlinedButton(onClick = { openExternalHttpsUrl(context, scheme.officialUrl) }) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Visit Official Scheme Portal")
                }
            }
        }
    }
}

@Composable
fun EmployeeGrowthSectionContent(
    preferredLanguage: String,
    coachState: UiState<String>,
    onRunGrowthCoach: (currentRole: String, experienceYears: String, goal: String, lang: String) -> Unit,
    onSaveToLibrary: (String, String, String) -> Unit,
) {
    var currentRole by remember { mutableStateOf("Software Engineer / Operations Associate") }
    var experienceYears by remember { mutableStateOf("3 Years") }
    var growthGoal by remember { mutableStateOf("Promotion & Salary Growth") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Employed Professionals Growth Studio", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Dedicated system for working professionals targeting promotions, salary negotiation, role pivots, and leadership readiness.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(
                    listOf(
                        "Promotion & Salary Growth",
                        "Career Domain Switch",
                        "Better Job Transition",
                        "Leadership & Workplace Skills",
                    )
                ) { g ->
                    FilterChip(selected = growthGoal == g, onClick = { growthGoal = g }, label = { Text(g) })
                }
            }
            OutlinedTextField(
                value = currentRole,
                onValueChange = { currentRole = it },
                label = { Text("Current Role & Domain") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = experienceYears,
                onValueChange = { experienceYears = it },
                label = { Text("Years of Experience") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onRunGrowthCoach(currentRole, experienceYears, growthGoal, preferredLanguage) },
                enabled = coachState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_employee_growth_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate 90-Day Career Growth Plan")
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    EmploymentAiOutputCard(
        title = "Employee Growth Strategy ($growthGoal)",
        subjectTag = currentRole,
        state = coachState,
        onSaveToLibrary = onSaveToLibrary,
    )
}
