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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AvatarImageStore
import com.example.data.AcademicCatalogs
import com.example.data.MentorConfig
import com.example.data.StudentProfile
import com.example.data.StudyTask
import com.example.ui.components.AsyncAvatarImage
import com.example.ui.components.HolographicMentorAvatar

object AppRoutes {
    const val HOME = "home"
    const val MENTOR = "mentor"
    const val EXAMS = "exams"
    const val STEM_HUB = "stem_hub"
    const val MORE_HUB = "more_hub"
    const val PROFILE = "profile"
    const val STUDY_PLANNER = "study_planner"
    const val CODING_TUTOR = "coding_tutor"
    const val SCIENCE_LAB = "science_lab"
    const val MATH_LAB = "math_lab"
    const val LANGUAGE_CENTRE = "language_centre"
    const val COMPETITIVE = "competitive"
    const val COLLEGES = "colleges"
    const val LIBRARY = "library"
    const val RESEARCH = "research"
    const val CAREER = "career"
    const val DEPARTMENTS = "departments"
    const val EMPLOYMENT = "employment"
}

private data class ModuleShortcut(
    val title: String,
    val subtitle: String,
    val route: String,
    val icon: ImageVector,
    val tag: String,
)

@Composable
fun HomeDashboardScreen(
    profile: StudentProfile?,
    mentorConfig: MentorConfig,
    tasks: List<StudyTask>,
    completedTopicsCount: Int,
    onNavigate: (String) -> Unit,
    onToggleTask: (StudyTask) -> Unit,
    showExtendedSections: Boolean = true,
) {
    val avatarPreset = AcademicCatalogs.mentorAvatars.find { it.id == mentorConfig.avatarId }
        ?: AcademicCatalogs.mentorAvatars.first()
    val customMentorKey = AvatarImageStore.mentorSlotPhotoKey(mentorConfig.userId, mentorConfig.avatarId)
    val rawStudentPhotoKey = profile?.userId?.takeIf { it.isNotBlank() }?.let {
        AvatarImageStore.studentPhotoKey(it)
    }
    val hasStudentPhoto = AvatarImageStore.rememberHasPhoto(rawStudentPhotoKey)
    val studentPhotoKey = rawStudentPhotoKey?.takeIf { hasStudentPhoto }

    val xp = profile?.xpPoints ?: 100L
    val level = (xp / 250L) + 1L
    val levelProgress = ((xp % 250L).toFloat() / 250f).coerceIn(0f, 1f)
    val pendingTasks = tasks.filter { !it.completed }.take(3)

    val allModules = androidx.compose.runtime.remember {
        listOf(
            ModuleShortcut("AI Mentor Studio", "Voice chat, avatars & coaching", AppRoutes.MENTOR, Icons.Default.AutoAwesome, "module_mentor"),
            ModuleShortcut("Exam Intelligence", "1M-15M answers, papers & PYQs", AppRoutes.EXAMS, Icons.Default.Quiz, "module_exams"),
            ModuleShortcut("Study Planner", "AI timetable, tasks & streaks", AppRoutes.STUDY_PLANNER, Icons.Default.CalendarMonth, "module_planner"),
            ModuleShortcut("AI Coding Tutor", "15+ languages, DSA & sandbox", AppRoutes.CODING_TUTOR, Icons.Default.AutoAwesome, "module_coding"),
            ModuleShortcut("Virtual Science Lab", "118 elements, Physics & History", AppRoutes.SCIENCE_LAB, Icons.Default.Science, "module_science"),
            ModuleShortcut("Mathematics Lab", "Graphing, Monte Carlo & solver", AppRoutes.MATH_LAB, Icons.Default.Bolt, "module_math"),
            ModuleShortcut("Language Centre", "14 Indian & 8 global tongues", AppRoutes.LANGUAGE_CENTRE, Icons.AutoMirrored.Filled.MenuBook, "module_language"),
            ModuleShortcut("Competitive Prep", "JEE, NEET, UPSC, SSC & GATE", AppRoutes.COMPETITIVE, Icons.Default.LocalFireDepartment, "module_competitive"),
            ModuleShortcut("Colleges & Univ", "Directories, fees & cutoffs", AppRoutes.COLLEGES, Icons.Default.Apps, "module_colleges"),
            ModuleShortcut("Digital Library", "Open books & saved notes", AppRoutes.LIBRARY, Icons.AutoMirrored.Filled.MenuBook, "module_library"),
            ModuleShortcut("Project & Research", "School to PhD lab studio", AppRoutes.RESEARCH, Icons.Default.Science, "module_research"),
            ModuleShortcut("Career Guidance", "Skills & qualification roadmap", AppRoutes.CAREER, Icons.Default.Work, "module_career"),
            ModuleShortcut("14 AI Departments", "167 specialized disciplines", AppRoutes.DEPARTMENTS, Icons.Default.Apps, "module_departments"),
            ModuleShortcut("Employment & Jobs", "Official portals, alerts & scam check", AppRoutes.EMPLOYMENT, Icons.Default.Work, "module_employment"),
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        shape = MaterialTheme.shapes.large,
                    ),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surface,
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            HolographicMentorAvatar(
                                customPhotoKey = customMentorKey,
                                fallbackResId = avatarPreset.drawableRes,
                                contentDescription = mentorConfig.mentorName,
                                visualMode = mentorConfig.visualMode,
                                outfitTheme = mentorConfig.outfitTheme,
                                compact = false,
                                enableTouchDrag = true,
                                modifier = Modifier
                                    .size(72.dp)
                                    .testTag("home_holographic_mentor_avatar"),
                            )
                            if (studentPhotoKey != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                AsyncAvatarImage(
                                    customPhotoKey = studentPhotoKey,
                                    fallbackResId = avatarPreset.drawableRes,
                                    contentDescription = profile?.displayName ?: "My Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hi, ${profile?.displayName ?: "Scholar"}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${profile?.boardOrUniversity ?: "CBSE"} • ${profile?.classOrCourse ?: "Class 12"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${mentorConfig.mentorName}: \"${mentorConfig.customGreeting ?: "Ready to study?"}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatPill(
                                icon = Icons.Default.Bolt,
                                label = "$xp XP • Lv $level",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f),
                            )
                            StatPill(
                                icon = Icons.Default.LocalFireDepartment,
                                label = "${profile?.streakDays ?: 1}d Streak",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                            )
                            StatPill(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                label = "$completedTopicsCount Topics",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { levelProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onNavigate(AppRoutes.MENTOR) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_talk_mentor_chip"),
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Talk to ${mentorConfig.mentorName}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onNavigate(AppRoutes.STUDY_PLANNER) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_planner_button"),
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Study Plan", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (showExtendedSections) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Today's Focus",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Open Planner",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .clickable { onNavigate(AppRoutes.STUDY_PLANNER) }
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .testTag("home_open_planner_link"),
                )
            }
        }

        if (pendingTasks.isEmpty()) {
            item {
                Card(
                    onClick = { onNavigate(AppRoutes.STUDY_PLANNER) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                        .testTag("home_empty_tasks_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("No pending tasks yet", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Tap to add a goal or build an AI timetable",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        } else {
            items(pendingTasks, key = { it.id }) { task ->
                Card(
                    onClick = { onToggleTask(task) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                        .testTag("home_task_${task.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Complete task",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${task.subject} • ${task.dueLabel ?: "Today"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = "+${task.xpReward} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "All ARISEN Modules",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        items(allModules.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { module ->
                    Card(
                        onClick = { onNavigate(module.route) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 112.dp)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                shape = MaterialTheme.shapes.medium,
                            )
                            .testTag(module.tag),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = module.icon,
                                    contentDescription = module.title,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = module.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = module.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        }
    }
}

@Composable
private fun StatPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
