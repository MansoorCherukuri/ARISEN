package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CodeTraceResult
import com.example.core.PredictionFeedback
import com.example.core.UiState
import com.example.core.VoiceController
import com.example.data.MentorConfig
import com.example.ui.components.RichCodingResponseView
import com.example.ui.components.TerminalOutputBox

internal enum class IdeBottomTab(val label: String, val tag: String) {
    OUTPUT("Output", "coding_tab_output"),
    DEBUG("Visual Debug", "coding_tab_debug"),
    KAEL_AI("Kael AI", "coding_tab_kael"),
}

@Composable
internal fun IdeBottomPanel(
    isExpanded: Boolean,
    activeTab: IdeBottomTab,
    selectedLanguage: String,
    selectedMode: String,
    skillLevel: String,
    mentorConfig: MentorConfig,
    traceResult: CodeTraceResult?,
    currentStepIndex: Int,
    isAutoPlaying: Boolean,
    predictionInput: String,
    predictionFeedback: PredictionFeedback?,
    codingState: UiState<String>,
    voiceController: VoiceController,
    onSelectTab: (IdeBottomTab) -> Unit,
    onToggleExpanded: () -> Unit,
    onPredictionChange: (String) -> Unit,
    onCheckPrediction: () -> Unit,
    onRunQuick: () -> Unit,
    onStepChange: (Int) -> Unit,
    onToggleAutoPlay: () -> Unit,
    onAskKaelQuestion: (String) -> Unit,
    onSaveArtifact: (type: String, title: String, subject: String, summary: String, content: String, marksTag: String) -> Unit,
    maxExpandedContentHeight: androidx.compose.ui.unit.Dp = 240.dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0E1424))
            .testTag("coding_bottom_drawer"),
    ) {
        HorizontalDivider(color = Color(0xFF233050))
        // Compact VS Code-style Bottom Tab Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                IdeTabHeaderChip(
                    label = if (traceResult?.error != null) "Output (!)" else "Output",
                    icon = Icons.Default.Terminal,
                    selected = isExpanded && activeTab == IdeBottomTab.OUTPUT,
                    tag = IdeBottomTab.OUTPUT.tag,
                    onClick = { onSelectTab(IdeBottomTab.OUTPUT) },
                )
                IdeTabHeaderChip(
                    label = if (traceResult != null && traceResult.steps.isNotEmpty()) "Debug (${traceResult.steps.size})" else "Debug",
                    icon = Icons.Default.BugReport,
                    selected = isExpanded && activeTab == IdeBottomTab.DEBUG,
                    tag = IdeBottomTab.DEBUG.tag,
                    onClick = { onSelectTab(IdeBottomTab.DEBUG) },
                )
                IdeTabHeaderChip(
                    label = mentorConfig.mentorName.take(10),
                    icon = Icons.Default.Psychology,
                    selected = isExpanded && activeTab == IdeBottomTab.KAEL_AI,
                    tag = IdeBottomTab.KAEL_AI.tag,
                    onClick = { onSelectTab(IdeBottomTab.KAEL_AI) },
                )
            }
            IconButton(
                onClick = onToggleExpanded,
                modifier = Modifier.size(48.dp).testTag("coding_drawer_toggle_button"),
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                    contentDescription = if (isExpanded) "Collapse bottom panel" else "Expand bottom panel",
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 115.dp, max = maxExpandedContentHeight)
                    .background(Color(0xFF0B101D))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                when (activeTab) {
                    IdeBottomTab.OUTPUT -> IdeOutputTabContent(
                        traceResult = traceResult,
                        predictionInput = predictionInput,
                        predictionFeedback = predictionFeedback,
                        onPredictionChange = onPredictionChange,
                        onCheckPrediction = onCheckPrediction,
                        onRunQuick = onRunQuick,
                    )

                    IdeBottomTab.DEBUG -> IdeDebugTabContent(
                        traceResult = traceResult,
                        currentStepIndex = currentStepIndex,
                        isAutoPlaying = isAutoPlaying,
                        selectedLanguage = selectedLanguage,
                        mentorName = mentorConfig.mentorName,
                        onStepChange = onStepChange,
                        onToggleAutoPlay = onToggleAutoPlay,
                        onRunQuick = onRunQuick,
                        onAskKaelAboutError = onAskKaelQuestion,
                    )

                    IdeBottomTab.KAEL_AI -> IdeKaelAiTabContent(
                        codingState = codingState,
                        selectedLanguage = selectedLanguage,
                        selectedMode = selectedMode,
                        skillLevel = skillLevel,
                        mentorConfig = mentorConfig,
                        voiceController = voiceController,
                        onAskKaelQuestion = onAskKaelQuestion,
                        onSaveArtifact = onSaveArtifact,
                    )
                }
            }
        }
    }
}

@Composable
private fun IdeTabHeaderChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else Color.Transparent,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun IdeOutputTabContent(
    traceResult: CodeTraceResult?,
    predictionInput: String,
    predictionFeedback: PredictionFeedback?,
    onPredictionChange: (String) -> Unit,
    onCheckPrediction: () -> Unit,
    onRunQuick: () -> Unit,
) {
    var showPredictor by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("coding_panel_output"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (traceResult == null) {
            Text(
                text = "Tap Run to execute your code and view terminal output + step-by-step reasoning.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AssistChip(onClick = onRunQuick, label = { Text("Run Current Code") })
        } else {
            TerminalOutputBox(
                title = "Terminal Output",
                outputText = if (traceResult.error != null && traceResult.finalOutputLines.isEmpty()) {
                    "Stopped at Line ${traceResult.error.lineNumber}: ${traceResult.error.errorTitle}"
                } else {
                    traceResult.finalOutputLines.joinToString("\n")
                },
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().testTag("coding_why_output_card"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Why This Output Happened", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    Text(traceResult.whyOutputSummary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Progressive disclosure: show Predict Output tool only when requested
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Think Before Running", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(
                onClick = { showPredictor = !showPredictor },
                modifier = Modifier.testTag("coding_toggle_predictor_button"),
            ) {
                Text(if (showPredictor) "Hide Predictor" else "Predict Output")
            }
        }
        AnimatedVisibility(visible = showPredictor) {
            PredictOutputCard(
                predictionText = predictionInput,
                feedback = predictionFeedback,
                onPredictionChange = onPredictionChange,
                onCheckPrediction = onCheckPrediction,
            )
        }
    }
}

@Composable
private fun IdeDebugTabContent(
    traceResult: CodeTraceResult?,
    currentStepIndex: Int,
    isAutoPlaying: Boolean,
    selectedLanguage: String,
    mentorName: String,
    onStepChange: (Int) -> Unit,
    onToggleAutoPlay: () -> Unit,
    onRunQuick: () -> Unit,
    onAskKaelAboutError: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("coding_panel_debug"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (traceResult == null) {
            Text(
                text = "Tap Debug to trace execution line by line and watch variables update in real time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AssistChip(onClick = onRunQuick, label = { Text("Start Visual Trace") })
        } else {
            InteractiveTraceAndResultsCard(
                traceResult = traceResult,
                currentStepIndex = currentStepIndex,
                isAutoPlaying = isAutoPlaying,
                selectedLanguage = selectedLanguage,
                onStepChange = onStepChange,
                onToggleAutoPlay = onToggleAutoPlay,
                onAskKaelAboutError = { prompt ->
                    onAskKaelAboutError("$prompt (Please guide me step by step, $mentorName)")
                },
            )
        }
    }
}

@Composable
private fun IdeKaelAiTabContent(
    codingState: UiState<String>,
    selectedLanguage: String,
    selectedMode: String,
    skillLevel: String,
    mentorConfig: MentorConfig,
    voiceController: VoiceController,
    onAskKaelQuestion: (String) -> Unit,
    onSaveArtifact: (type: String, title: String, subject: String, summary: String, content: String, marksTag: String) -> Unit,
) {
    var questionInput by remember { mutableStateOf("") }
    val activeText = when (codingState) {
        is UiState.Streaming -> codingState.partialText
        is UiState.Success -> codingState.data
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("coding_panel_kael"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Inline beginner-friendly Ask Kael question bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = questionInput,
                onValueChange = { questionInput = it },
                placeholder = { Text("Ask ${mentorConfig.mentorName} about this code...") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("coding_kael_question_input"),
            )
            IconButton(
                onClick = {
                    val q = questionInput.trim().ifBlank { "Explain this $selectedLanguage code step by step at my $skillLevel level." }
                    onAskKaelQuestion(q)
                    questionInput = ""
                },
                enabled = codingState !is UiState.Loading,
                modifier = Modifier.size(48.dp).testTag("coding_kael_send_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send coding question to ${mentorConfig.mentorName}",
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        if (codingState is UiState.Idle) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { onAskKaelQuestion("Explain every line of this code simply like I am completely new.") },
                    label = { Text("Explain Simply") },
                )
                AssistChip(
                    onClick = { onAskKaelQuestion("Find any mistakes and guide me gently on how to fix them.") },
                    label = { Text("Check For Bugs") },
                )
            }
        }

        when (codingState) {
            is UiState.Loading -> Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(codingState.message, modifier = Modifier.padding(12.dp))
            }

            else -> if (!activeText.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                        .testTag("coding_ai_response_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${mentorConfig.mentorName} • $selectedLanguage",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        voiceController.speak(
                                            text = activeText,
                                            languageTag = mentorConfig.languageCode ?: "en-IN",
                                            speed = mentorConfig.voiceSpeed.toFloat(),
                                            pitch = mentorConfig.voicePitch.toFloat(),
                                        )
                                    },
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read code trace aloud")
                                }
                                IconButton(onClick = { voiceController.stopSpeaking() }) {
                                    Icon(Icons.Default.Stop, contentDescription = "Stop voice")
                                }
                                IconButton(
                                    onClick = {
                                        onSaveArtifact(
                                            "CODE_NOTE",
                                            "$selectedLanguage: $selectedMode",
                                            "Computer Science",
                                            "$skillLevel coding analysis & trace",
                                            activeText,
                                            selectedLanguage,
                                        )
                                    },
                                ) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = "Save code note")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        RichCodingResponseView(
                            markdownText = activeText,
                            defaultLanguage = selectedLanguage,
                        )
                    }
                }
            }
        }
    }
}
