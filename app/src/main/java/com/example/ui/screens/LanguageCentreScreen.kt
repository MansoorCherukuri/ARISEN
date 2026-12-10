package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.UiState
import com.example.core.VoiceController
import com.example.data.AcademicCatalogs
import com.example.data.LabLaunchTarget
import com.example.data.MentorConfig
import com.example.ui.components.ActiveMentorBanner

@Composable
fun LanguageCentreScreen(
    mentorConfig: MentorConfig,
    languageState: UiState<String>,
    onOpenMentor: () -> Unit,
    onRunPractice: (language: String, mode: String, proficiency: String, input: String) -> Unit,
    launchTarget: LabLaunchTarget? = null,
    onConsumeLaunchTarget: () -> Unit = {},
) {
    val context = LocalContext.current
    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) { onDispose { voiceController.release() } }

    val allLanguages = remember { AcademicCatalogs.indianLanguages + AcademicCatalogs.internationalLanguages }
    var searchQuery by remember { mutableStateOf("") }
    var selectedLang by remember { mutableStateOf(allLanguages[1]) } // Telugu default
    var practiceMode by remember { mutableStateOf("Speaking & Pronunciation") }
    var proficiency by remember { mutableStateOf("Beginner") }
    var inputPrompt by remember { mutableStateOf("How do I greet a professor politely and introduce myself?") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(launchTarget) {
        if (launchTarget != null && launchTarget.route == "language_centre") {
            val match = allLanguages.find { it.first.equals(launchTarget.presetKey, ignoreCase = true) }
            if (match != null) {
                selectedLang = match
            }
            onConsumeLaunchTarget()
        }
    }

    val q = searchQuery.trim()
    val filteredIndian = remember(q) {
        if (q.isBlank()) AcademicCatalogs.indianLanguages
        else AcademicCatalogs.indianLanguages.filter { it.first.contains(q, true) || it.second.contains(q, true) }
    }
    val filteredInternational = remember(q) {
        if (q.isBlank()) AcademicCatalogs.internationalLanguages
        else AcademicCatalogs.internationalLanguages.filter { it.first.contains(q, true) || it.second.contains(q, true) }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            voiceController.startListening(
                languageTag = selectedLang.second,
                onResult = { spoken ->
                    voiceNotice = "Recognized: $spoken"
                    inputPrompt = spoken
                },
                onError = { err -> voiceNotice = err },
            )
        } else {
            voiceNotice = "Microphone permission required for speaking practice."
        }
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
                contextLabel = "Multilingual Voice Coach",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("AI Language Learning Centre", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Indian & Global languages with native script, pronunciation TTS, grammar & conversation drills.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Indian & Global languages...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear language search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("language_search_input"),
            )
        }

        if (q.isNotBlank() && filteredIndian.isEmpty() && filteredInternational.isEmpty()) {
            item {
                Text(
                    "No languages match \"$searchQuery\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (filteredIndian.isNotEmpty()) {
            item {
                Text("Indian Languages", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredIndian) { pair ->
                        FilterChip(
                            selected = selectedLang.first == pair.first,
                            onClick = { selectedLang = pair },
                            label = { Text(pair.first) },
                            modifier = Modifier.testTag("language_chip_${pair.first}"),
                        )
                    }
                }
            }
        }

        if (filteredInternational.isNotEmpty()) {
            item {
                Text("International Languages", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredInternational) { pair ->
                        FilterChip(
                            selected = selectedLang.first == pair.first,
                            onClick = { selectedLang = pair },
                            label = { Text(pair.first) },
                            modifier = Modifier.testTag("language_chip_${pair.first}"),
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Speaking & Pronunciation", "Grammar & Writing", "Vocabulary Builder", "Translation", "Conversation Practice", "Level Assessment")) { m ->
                    FilterChip(selected = practiceMode == m, onClick = { practiceMode = m }, label = { Text(m) })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Beginner", "Intermediate", "Fluent")) { lvl ->
                    FilterChip(selected = proficiency == lvl, onClick = { proficiency = lvl }, label = { Text(lvl) })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inputPrompt,
                    onValueChange = { inputPrompt = it },
                    label = { Text("Phrase, Topic or Translation Text") },
                    modifier = Modifier.weight(1f).testTag("language_input"),
                )
                IconButton(
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            voiceController.startListening(
                                languageTag = selectedLang.second,
                                onResult = { spoken ->
                                    voiceNotice = "Recognized: $spoken"
                                    inputPrompt = spoken
                                },
                                onError = { err -> voiceNotice = err },
                            )
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Speak phrase", tint = MaterialTheme.colorScheme.secondary)
                }
            }
            if (!voiceNotice.isNullOrBlank()) {
                Text(voiceNotice.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onRunPractice(selectedLang.first, practiceMode, proficiency, inputPrompt) },
                enabled = inputPrompt.isNotBlank() && languageState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_language_practice_button"),
            ) {
                Icon(Icons.Default.Translate, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Practice ${selectedLang.first}")
            }
        }

        item {
            val activeText = when (languageState) {
                is UiState.Streaming -> languageState.partialText
                is UiState.Success -> languageState.data
                else -> null
            }
            when (languageState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(languageState.message, color = MaterialTheme.colorScheme.error)
                else -> if (!activeText.isNullOrBlank()) {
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
                                Text("${selectedLang.first} Coach", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                                IconButton(
                                    onClick = {
                                        voiceController.speak(
                                            text = activeText,
                                            languageTag = selectedLang.second,
                                            speed = mentorConfig.voiceSpeed.toFloat(),
                                            pitch = mentorConfig.voicePitch.toFloat(),
                                        )
                                    },
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen pronunciation")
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
