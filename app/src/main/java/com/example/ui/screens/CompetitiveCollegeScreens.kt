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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AcademicCatalogs
import com.example.data.CompetitiveExamItem
import com.example.data.MentorConfig
import com.example.ui.components.ActiveMentorBanner
import java.util.Locale

@Composable
fun CompetitivePrepScreen(
    mentorConfig: MentorConfig,
    onOpenMentor: () -> Unit,
    onLaunchMockQuiz: (examName: String, subject: String) -> Unit,
    onAddPrepTask: (examName: String) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    val categories = listOf("All", "Engineering", "Medical", "Government", "Postgraduate & PSU", "Additional Competitive")

    val filtered = AcademicCatalogs.competitiveExams.filter { exam ->
        (selectedCategory == "All" || exam.category == selectedCategory) &&
            (search.isBlank() || exam.name.contains(search, ignoreCase = true) || exam.keySubjects.any { it.contains(search, ignoreCase = true) })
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
                contextLabel = "Competitive Exam Strategist",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("Competitive Examination Centre", style = MaterialTheme.typography.headlineSmall)
            Text(
                "JEE, NEET, AP/TS EAPCET, UPSC, SSC, Banking, GATE, CUET, CAT & CLAT prep tools.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search exam or subject...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("competitive_search_input"),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
            }
        }

        items(filtered, key = { it.id }) { exam ->
            CompetitiveExamCard(
                exam = exam,
                onLaunchQuiz = { onLaunchMockQuiz(exam.name, exam.keySubjects.firstOrNull() ?: "General") },
                onAddTask = { onAddPrepTask(exam.name) },
            )
        }
    }
}

@Composable
private fun CompetitiveExamCard(
    exam: CompetitiveExamItem,
    onLaunchQuiz: () -> Unit,
    onAddTask: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(exam.name, style = MaterialTheme.typography.titleMedium)
                    Text(exam.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
            }
            Text("Eligibility: ${exam.eligibility}", style = MaterialTheme.typography.bodySmall)
            Text("Pattern: ${exam.patternSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Subjects: ${exam.keySubjects.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
            Text("Official Portal: ${exam.officialPortal}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onLaunchQuiz, modifier = Modifier.weight(1f)) {
                    Text("Practice Quiz")
                }
                OutlinedButton(onClick = onAddTask, modifier = Modifier.weight(1f)) {
                    Text("Add to Planner")
                }
            }
        }
    }
}

@Composable
fun CollegeUniversityScreen(
    mentorConfig: MentorConfig,
    onOpenMentor: () -> Unit,
    onOpenAcademicPlanner: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var attendedClasses by remember { mutableFloatStateOf(42f) }
    var totalClasses by remember { mutableFloatStateOf(50f) }
    val attendancePct = if (totalClasses > 0f) (attendedClasses / totalClasses) * 100f else 0f

    val filtered = AcademicCatalogs.collegesDirectory.filter {
        search.isBlank() ||
            it.name.contains(search, ignoreCase = true) ||
            it.location.contains(search, ignoreCase = true) ||
            it.courses.contains(search, ignoreCase = true)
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
                contextLabel = "College & Admissions Guide",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("College & University Information Centre", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search colleges, cities or courses...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("college_search_input"),
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("College Academic Attendance Tracker", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Attendance: ${String.format(Locale.US, "%.1f", attendancePct)}% (${attendedClasses.toInt()}/${totalClasses.toInt()} classes) • ${if (attendancePct >= 75f) "Eligible (>=75%)" else "Below 75% threshold"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (attendancePct >= 75f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    )
                    Text("Classes Attended: ${attendedClasses.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = attendedClasses, onValueChange = { attendedClasses = it.coerceAtMost(totalClasses) }, valueRange = 0f..120f)
                    Text("Total Classes Held: ${totalClasses.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = totalClasses, onValueChange = {
                        totalClasses = it.coerceAtLeast(1f)
                        if (attendedClasses > totalClasses) attendedClasses = totalClasses
                    }, valueRange = 1f..120f)
                    OutlinedButton(onClick = onOpenAcademicPlanner, modifier = Modifier.fillMaxWidth()) {
                        Text("Manage Timetable, Assignments & Practicals")
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { college ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(college.name, style = MaterialTheme.typography.titleMedium)
                            Text("${college.location} • ${college.type}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Text("Courses: ${college.courses}", style = MaterialTheme.typography.bodySmall)
                    Text("Fees: ${college.feeRange}", style = MaterialTheme.typography.bodySmall)
                    Text("Scholarships: ${college.scholarships}", style = MaterialTheme.typography.bodySmall)
                    Text("Placements: ${college.placementHighlight}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Official Website: ${college.officialWebsite}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
