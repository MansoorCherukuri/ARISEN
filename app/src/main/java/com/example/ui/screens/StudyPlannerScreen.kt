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
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.MentorConfig
import com.example.data.PlannedSession
import com.example.data.StudentProfile
import com.example.data.StudyTask
import com.example.ui.components.ActiveMentorBanner

@Composable
fun StudyPlannerScreen(
    profile: StudentProfile?,
    mentorConfig: MentorConfig,
    tasks: List<StudyTask>,
    planState: UiState<List<PlannedSession>>,
    onOpenMentor: () -> Unit,
    onGeneratePlan: (goal: String, hoursPerDay: Int, horizon: String) -> Unit,
    onAddTask: (title: String, subject: String, category: String, priority: String, difficulty: String, dueLabel: String, reminder: Boolean, xp: Long) -> Unit,
    onToggleTask: (StudyTask) -> Unit,
    onDeleteTask: (String) -> Unit,
) {
    var goalInput by remember { mutableStateOf("Board & Competitive Exam Revision") }
    var hoursPerDay by remember { mutableIntStateOf(4) }
    var horizon by remember { mutableStateOf("Daily") }

    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskSubject by remember { mutableStateOf("Mathematics") }
    var newTaskCategory by remember { mutableStateOf("ACADEMIC") }
    var newTaskPriority by remember { mutableStateOf("HIGH") }
    var newTaskDifficulty by remember { mutableStateOf("MEDIUM") }
    var newTaskDue by remember { mutableStateOf("Today 7:00 PM") }
    var reminderEnabled by remember { mutableStateOf(true) }

    val xp = profile?.xpPoints ?: 100L
    val unlockedBadges = buildList {
        add("First Step Scholar")
        if (xp >= 150) add("Momentum Builder")
        if (xp >= 300) add("Quiz Challenger")
        if (tasks.count { it.completed } >= 3) add("Task Finisher")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ActiveMentorBanner(
                mentorConfig = mentorConfig,
                contextLabel = "Study Schedule Strategist",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("AI Study Planner, Tasks & Achievements", style = MaterialTheme.typography.headlineSmall)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("$xp XP • ${profile?.streakDays ?: 1}-Day Study Streak", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Badges: ${unlockedBadges.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Adaptive AI Timetable Generator", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it },
                        label = { Text("Exam Target / Study Focus") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Daily", "Weekly", "Monthly", "Exam Sprint")) { h ->
                            FilterChip(selected = horizon == h, onClick = { horizon = h }, label = { Text(h) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(2, 4, 6, 8)) { hrs ->
                            FilterChip(
                                selected = hoursPerDay == hrs,
                                onClick = { hoursPerDay = hrs },
                                label = { Text("${hrs}h / day") },
                            )
                        }
                    }
                    Button(
                        onClick = { onGeneratePlan(goalInput, hoursPerDay, horizon) },
                        enabled = planState !is UiState.Loading,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_study_plan_button"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate AI Study Plan")
                    }

                    when (planState) {
                        is UiState.Loading -> CircularProgressIndicator()
                        is UiState.Error -> Text(planState.message, color = MaterialTheme.colorScheme.error)
                        is UiState.Success -> {
                            planState.data.forEach { session ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${session.timeSlot} • ${session.subject}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                            Text(session.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${session.difficulty} • ${session.priority} • +${session.xpReward} XP", style = MaterialTheme.typography.bodySmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onAddTask(
                                                    session.title,
                                                    session.subject,
                                                    "EXAM_PREP",
                                                    session.priority,
                                                    session.difficulty,
                                                    session.timeSlot,
                                                    true,
                                                    session.xpReward.toLong(),
                                                )
                                            },
                                        ) {
                                            Text("Add")
                                        }
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create Task & Reminder", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newTaskTitle,
                        onValueChange = { newTaskTitle = it },
                        label = { Text("Task Title (Assignment, Practical, Revision)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_task_title_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newTaskSubject,
                            onValueChange = { newTaskSubject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = newTaskDue,
                            onValueChange = { newTaskDue = it },
                            label = { Text("Reminder Time") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("ACADEMIC", "ASSIGNMENT", "PRACTICAL", "EXAM_PREP", "PERSONAL")) { cat ->
                            FilterChip(selected = newTaskCategory == cat, onClick = { newTaskCategory = cat }, label = { Text(cat) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("EASY", "MEDIUM", "HARD")) { diff ->
                            FilterChip(selected = newTaskDifficulty == diff, onClick = { newTaskDifficulty = diff }, label = { Text(diff) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enable Deadline Reminder")
                        }
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                    Button(
                        onClick = {
                            if (newTaskTitle.isNotBlank()) {
                                val xpReward = when (newTaskDifficulty) {
                                    "HARD" -> 45L
                                    "MEDIUM" -> 25L
                                    else -> 15L
                                }
                                onAddTask(
                                    newTaskTitle,
                                    newTaskSubject,
                                    newTaskCategory,
                                    newTaskPriority,
                                    newTaskDifficulty,
                                    newTaskDue,
                                    reminderEnabled,
                                    xpReward,
                                )
                                newTaskTitle = ""
                            }
                        },
                        enabled = newTaskTitle.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_task_button"),
                    ) {
                        Icon(Icons.Default.AddTask, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Cloud-Synced Task")
                    }
                }
            }
        }

        item {
            Text("All Tasks (${tasks.size})", style = MaterialTheme.typography.titleLarge)
        }

        items(tasks, key = { it.id }) { task ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onToggleTask(task) }) {
                        Icon(
                            imageVector = if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Toggle complete",
                            tint = if (task.completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${task.subject} • ${task.category} • ${task.difficulty} • ${task.dueLabel ?: "Today"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onDeleteTask(task.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
