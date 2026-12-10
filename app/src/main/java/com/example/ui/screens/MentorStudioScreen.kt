package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.AvatarImageStore
import com.example.core.LocalAvatarMotionController
import com.example.core.LocalAvatarMotionState
import com.example.core.LocalAvatarMotionStateHolder
import com.example.core.MotionMath
import com.example.core.UiState
import com.example.core.VoiceController
import com.example.core.sameContentAs
import com.example.data.AcademicCatalogs
import com.example.data.ChatTurn
import com.example.data.MentorConfig
import com.example.data.StudentProfile
import com.example.ui.components.AsyncAvatarImage
import com.example.ui.components.HolographicMentorAvatar
import com.example.ui.components.RichCodingResponseView
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MentorStudioScreen(
    profile: StudentProfile?,
    mentorConfig: MentorConfig,
    chatHistory: List<ChatTurn>,
    replyState: UiState<String>,
    onSaveMentorConfig: (MentorConfig) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onSaveReplyToLibrary: (String) -> Unit,
    onLiveUpdateMentorConfig: (MentorConfig) -> Unit = {},
) {
    val context = LocalContext.current
    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var autoSpeak by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(replyState) {
        if (autoSpeak && replyState is UiState.Success) {
            voiceController.speak(
                text = replyState.data,
                languageTag = mentorConfig.languageCode ?: "en-IN",
                speed = mentorConfig.voiceSpeed.toFloat(),
                pitch = mentorConfig.voicePitch.toFloat(),
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Live AI Mentor") },
                modifier = Modifier.testTag("mentor_chat_tab"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Customize Mentor") },
                modifier = Modifier.testTag("mentor_customize_tab"),
            )
        }

        if (selectedTab == 0) {
            MentorChatTab(
                mentorConfig = mentorConfig,
                chatHistory = chatHistory,
                replyState = replyState,
                autoSpeak = autoSpeak,
                voiceStatus = voiceStatus,
                onToggleAutoSpeak = {
                    autoSpeak = !autoSpeak
                    if (!autoSpeak) voiceController.stopSpeaking()
                },
                onSpeakText = { text ->
                    voiceController.speak(
                        text = text,
                        languageTag = mentorConfig.languageCode ?: "en-IN",
                        speed = mentorConfig.voiceSpeed.toFloat(),
                        pitch = mentorConfig.voicePitch.toFloat(),
                    )
                },
                onStopSpeak = { voiceController.stopSpeaking() },
                onStartMic = { onTranscribed ->
                    voiceController.startListening(
                        languageTag = mentorConfig.languageCode ?: "en-IN",
                        onResult = { spoken ->
                            voiceStatus = null
                            onTranscribed(spoken)
                        },
                        onError = { err -> voiceStatus = err },
                    )
                },
                onVoiceStatus = { voiceStatus = it },
                onSendMessage = onSendMessage,
                onClearChat = onClearChat,
                onSaveReplyToLibrary = onSaveReplyToLibrary,
                onOpenCustomize = { selectedTab = 1 },
            )
        } else {
            MentorCustomizationTab(
                mentorConfig = mentorConfig,
                onLiveUpdateMentorConfig = onLiveUpdateMentorConfig,
                onSaveMentorConfig = { cfg ->
                    onSaveMentorConfig(cfg)
                    selectedTab = 0
                },
                onTestVoice = { name, speed, pitch, langCode ->
                    voiceController.speak(
                        text = "Hello! I am $name, your personalized ARISEN mentor.",
                        languageTag = langCode,
                        speed = speed,
                        pitch = pitch,
                    )
                },
            )
        }
    }
}

@Composable
private fun MentorChatTab(
    mentorConfig: MentorConfig,
    chatHistory: List<ChatTurn>,
    replyState: UiState<String>,
    autoSpeak: Boolean,
    voiceStatus: String?,
    onToggleAutoSpeak: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onStartMic: ((String) -> Unit) -> Unit,
    onVoiceStatus: (String?) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onSaveReplyToLibrary: (String) -> Unit,
    onOpenCustomize: () -> Unit,
) {
    val context = LocalContext.current
    var promptInput by remember { mutableStateOf("") }
    val avatarPreset = AcademicCatalogs.mentorAvatars.find { it.id == mentorConfig.avatarId }
        ?: AcademicCatalogs.mentorAvatars.first()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartMic { spoken -> promptInput = spoken }
        } else {
            onVoiceStatus("Microphone permission denied. Type your question or grant mic access.")
        }
    }

    val motionHolder = LocalAvatarMotionStateHolder.current
    val fallbackMotion = LocalAvatarMotionState.current
    val motionController = LocalAvatarMotionController.current
    val motionSourceBadge by remember(motionHolder, fallbackMotion) {
        derivedStateOf { (motionHolder?.value ?: fallbackMotion).source.badge }
    }
    val voiceActive by remember(motionHolder, fallbackMotion) {
        derivedStateOf { (motionHolder?.value ?: fallbackMotion).voicePulse > 0.08f }
    }
    val cameraEnabled by remember(motionHolder, fallbackMotion) {
        derivedStateOf { (motionHolder?.value ?: fallbackMotion).cameraEnabled }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            motionController?.setCameraTrackingEnabled(true)
            onVoiceStatus(null)
        } else {
            motionController?.setCameraTrackingEnabled(false)
            onVoiceStatus("Camera permission denied — using Gyroscope + Touch Hologram fallback.")
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .border(
                    width = 1.dp,
                    color = if (MotionMath.isHolographicMode(mentorConfig.visualMode)) {
                        Color(0xFF22D3EE).copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    },
                    shape = MaterialTheme.shapes.medium,
                ),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val customMentorKey = AvatarImageStore.mentorSlotPhotoKey(mentorConfig.userId, mentorConfig.avatarId)
                    HolographicMentorAvatar(
                        customPhotoKey = customMentorKey,
                        fallbackResId = avatarPreset.drawableRes,
                        contentDescription = mentorConfig.mentorName,
                        visualMode = mentorConfig.visualMode,
                        outfitTheme = mentorConfig.outfitTheme,
                        compact = false,
                        enableTouchDrag = true,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("mentor_chat_holographic_avatar"),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mentorConfig.mentorName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${mentorConfig.personality} • ${mentorConfig.teachingDepth}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    IconButton(
                        onClick = onToggleAutoSpeak,
                        modifier = Modifier.testTag("mentor_autospeak_button"),
                    ) {
                        Icon(
                            imageVector = if (autoSpeak) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle auto speak",
                            tint = if (autoSpeak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenCustomize) {
                        Icon(Icons.Default.Tune, contentDescription = "Customize mentor")
                    }
                    IconButton(onClick = {
                        onStopSpeak()
                        onClearChat()
                    }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear conversation")
                    }
                }
                if (MotionMath.isHolographicMode(mentorConfig.visualMode)) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val pulseSuffix = if (voiceActive) " • VOICE" else ""
                        Text(
                            text = "$motionSourceBadge$pulseSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF22D3EE),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mentor_motion_telemetry_label"),
                        )
                        FilterChip(
                            selected = cameraEnabled,
                            onClick = {
                                if (cameraEnabled) {
                                    motionController?.setCameraTrackingEnabled(false)
                                } else {
                                    val hasCam = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasCam) {
                                        motionController?.setCameraTrackingEnabled(true)
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                            },
                            label = { Text(if (cameraEnabled) "Cam On" else "Cam Track") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("mentor_chat_cam_toggle"),
                        )
                        AssistChip(
                            onClick = { motionController?.recenter() },
                            label = { Text("Recenter") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CenterFocusStrong,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("mentor_chat_recenter_button"),
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val quickPrompts = listOf(
                "Explain Newton's laws with real examples",
                "Create a 7-day revision plan for my exams",
                "Explain recursion simply with Python code",
                "Give me career paths after Class 12",
            )
            items(quickPrompts) { qp ->
                AssistChip(
                    onClick = { onSendMessage(qp) },
                    label = { Text(qp) },
                )
            }
        }

        if (!voiceStatus.isNullOrBlank()) {
            Text(
                text = voiceStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (chatHistory.isEmpty() && replyState is UiState.Idle) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "${mentorConfig.mentorName}: ${mentorConfig.customGreeting ?: "Ask me any academic doubt, exam concept, or career question!"}",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Mode: ${mentorConfig.visualMode} • ${mentorConfig.outfitTheme} • ${mentorConfig.explanationLength} answers",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(chatHistory) { turn ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (turn.isUser) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (turn.isUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .border(
                                1.dp,
                                if (turn.isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                MaterialTheme.shapes.medium,
                            ),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (turn.isUser) "You" else mentorConfig.mentorName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (turn.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            if (turn.isUser) {
                                Text(turn.text, style = MaterialTheme.typography.bodyMedium)
                            } else {
                                RichCodingResponseView(markdownText = turn.text)
                            }
                            if (!turn.isUser) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    IconButton(onClick = { onSpeakText(turn.text) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read aloud")
                                    }
                                    IconButton(onClick = { onSaveReplyToLibrary(turn.text) }) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to library")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (replyState is UiState.Loading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("${mentorConfig.mentorName} is thinking...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (replyState is UiState.Streaming) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(0.92f),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "${mentorConfig.mentorName} (streaming...)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            RichCodingResponseView(markdownText = replyState.partialText)
                        }
                    }
                }
            }

            if (replyState is UiState.Error) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = replyState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = {
                    val hasMic = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasMic) {
                        onStartMic { spoken -> promptInput = spoken }
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.testTag("mentor_mic_button"),
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Voice input", tint = MaterialTheme.colorScheme.secondary)
            }
            OutlinedTextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                placeholder = { Text("Ask ${mentorConfig.mentorName}...") },
                maxLines = 3,
                modifier = Modifier.weight(1f).testTag("mentor_prompt_input"),
            )
            IconButton(
                onClick = {
                    if (promptInput.isNotBlank()) {
                        onSendMessage(promptInput)
                        promptInput = ""
                    }
                },
                modifier = Modifier.testTag("mentor_send_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send to mentor",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun MentorCustomizationTab(
    mentorConfig: MentorConfig,
    onLiveUpdateMentorConfig: (MentorConfig) -> Unit,
    onSaveMentorConfig: (MentorConfig) -> Unit,
    onTestVoice: (String, Float, Float, String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mentorName by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.mentorName) }
    var avatarId by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.avatarId) }
    var visualMode by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.visualMode) }
    var outfitTheme by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.outfitTheme) }
    var personality by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.personality) }
    var voiceSpeed by remember(mentorConfig.userId) { mutableFloatStateOf(mentorConfig.voiceSpeed.toFloat()) }
    var voicePitch by remember(mentorConfig.userId) { mutableFloatStateOf(mentorConfig.voicePitch.toFloat()) }
    var teachingDepth by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.teachingDepth) }
    var explanationLength by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.explanationLength) }
    var examOriented by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.examOriented) }
    var stepByStep by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.stepByStep) }
    var greeting by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.customGreeting.orEmpty()) }
    var languageCode by remember(mentorConfig.userId) { mutableStateOf(mentorConfig.languageCode ?: "en-IN") }
    var presetFilter by remember { mutableStateOf("All") }
    var photoStatus by remember { mutableStateOf<String?>(null) }
    var lastSyncedConfig by remember(mentorConfig.userId) { mutableStateOf(mentorConfig) }

    LaunchedEffect(mentorConfig) {
        if (!mentorConfig.sameContentAs(lastSyncedConfig) && mentorConfig.avatarId.isNotBlank()) {
            mentorName = mentorConfig.mentorName
            avatarId = mentorConfig.avatarId
            visualMode = mentorConfig.visualMode
            outfitTheme = mentorConfig.outfitTheme
            personality = mentorConfig.personality
            voiceSpeed = mentorConfig.voiceSpeed.toFloat()
            voicePitch = mentorConfig.voicePitch.toFloat()
            teachingDepth = mentorConfig.teachingDepth
            explanationLength = mentorConfig.explanationLength
            examOriented = mentorConfig.examOriented
            stepByStep = mentorConfig.stepByStep
            greeting = mentorConfig.customGreeting.orEmpty()
            languageCode = mentorConfig.languageCode ?: "en-IN"
            lastSyncedConfig = mentorConfig
        }
    }

    fun buildDraftConfig(): MentorConfig {
        val preset = AcademicCatalogs.mentorAvatars.find { it.id == avatarId }
            ?: AcademicCatalogs.mentorAvatars.first()
        return mentorConfig.copy(
            mentorName = mentorName.ifBlank { preset.defaultName },
            avatarId = avatarId,
            category = preset.category,
            visualMode = visualMode,
            outfitTheme = outfitTheme,
            personality = personality,
            voiceSpeed = voiceSpeed.toDouble(),
            voicePitch = voicePitch.toDouble(),
            teachingDepth = teachingDepth,
            explanationLength = explanationLength,
            examOriented = examOriented,
            stepByStep = stepByStep,
            customGreeting = greeting,
            languageCode = languageCode,
        )
    }

    fun emitLiveUpdate() {
        val next = buildDraftConfig()
        if (!next.sameContentAs(lastSyncedConfig)) {
            lastSyncedConfig = next
            onLiveUpdateMentorConfig(next)
        }
    }

    LaunchedEffect(mentorName, greeting, voiceSpeed, voicePitch) {
        kotlinx.coroutines.delay(180L)
        emitLiveUpdate()
    }

    DisposableEffect(mentorConfig.userId) {
        onDispose {
            emitLiveUpdate()
        }
    }

    val selectedPreset = remember(avatarId) {
        AcademicCatalogs.mentorAvatars.find { it.id == avatarId } ?: AcademicCatalogs.mentorAvatars.first()
    }
    val selectedSlotPhotoKey = remember(mentorConfig.userId, avatarId) {
        AvatarImageStore.mentorSlotPhotoKey(mentorConfig.userId, avatarId)
    }
    val hasSelectedSlotPhoto = AvatarImageStore.rememberHasPhoto(selectedSlotPhotoKey)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = AvatarImageStore.savePickedPhoto(context, selectedSlotPhotoKey, uri)
                if (ok) {
                    if (mentorName.isBlank()) mentorName = selectedPreset.defaultName
                    emitLiveUpdate()
                    photoStatus = "Attached custom photo to ${selectedPreset.defaultName}! Applied across all sections."
                } else {
                    photoStatus = "Could not load selected image."
                }
            }
        }
    }

    val visiblePresets = remember(presetFilter) {
        when (presetFilter) {
            "Classic Real" -> AcademicCatalogs.mentorAvatars.filter { it.id.startsWith("classic_") }
            "Fan-Tribute" -> AcademicCatalogs.mentorAvatars.filter { it.id.startsWith("tribute_") }
            "Original" -> AcademicCatalogs.mentorAvatars.filter {
                !it.id.startsWith("tribute_") && !it.id.startsWith("classic_") && it.id != "custom_user_photo"
            }
            "My Photo" -> AcademicCatalogs.mentorAvatars.filter { it.id == "custom_user_photo" }
            else -> AcademicCatalogs.mentorAvatars
        }
    }

    val motionHolder = LocalAvatarMotionStateHolder.current
    val fallbackMotion = LocalAvatarMotionState.current
    val motionController = LocalAvatarMotionController.current
    val motionStatusText by remember(motionHolder, fallbackMotion) {
        derivedStateOf {
            val m = motionHolder?.value ?: fallbackMotion
            "${m.source.badge}${m.cameraStatusNote?.let { " • $it" } ?: ""}"
        }
    }
    val customCamEnabled by remember(motionHolder, fallbackMotion) {
        derivedStateOf { (motionHolder?.value ?: fallbackMotion).cameraEnabled }
    }
    var cameraFeedback by remember { mutableStateOf<String?>(null) }
    val customCameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            motionController?.setCameraTrackingEnabled(true)
            cameraFeedback = "Front-camera face tracking active."
        } else {
            motionController?.setCameraTrackingEnabled(false)
            cameraFeedback = "Camera permission denied — using Gyroscope + Touch Hologram."
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mentor_customize_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Classic Real, Tribute & Holographic Mentors", style = MaterialTheme.typography.titleMedium)
            Text(
                "Drag the 3D hologram or tilt your device. Pick prabhas, STARK, anime/hero slots, or attach your own real picture.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = Color(0xFF22D3EE).copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.medium,
                    ),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HolographicMentorAvatar(
                            customPhotoKey = selectedSlotPhotoKey,
                            fallbackResId = selectedPreset.drawableRes,
                            contentDescription = "${selectedPreset.defaultName} slot preview",
                            visualMode = visualMode,
                            outfitTheme = outfitTheme,
                            compact = false,
                            enableTouchDrag = true,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .size(92.dp)
                                .testTag("mentor_studio_holographic_preview"),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Slot: ${selectedPreset.defaultName}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (hasSelectedSlotPhoto) "Custom real photo attached" else "Built-in slot art • Holographic 3D",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = motionStatusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF22D3EE),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Cam Face Track", style = MaterialTheme.typography.labelMedium)
                                Switch(
                                    checked = customCamEnabled,
                                    onCheckedChange = { wantCam ->
                                        if (!wantCam) {
                                            motionController?.setCameraTrackingEnabled(false)
                                            cameraFeedback = null
                                        } else {
                                            val hasCam = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.CAMERA,
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasCam) {
                                                motionController?.setCameraTrackingEnabled(true)
                                                cameraFeedback = null
                                            } else {
                                                customCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("mentor_studio_camera_switch"),
                                )
                                IconButton(
                                    onClick = { motionController?.recenter() },
                                    modifier = Modifier.testTag("mentor_studio_recenter_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CenterFocusStrong,
                                        contentDescription = "Recenter 3D hologram",
                                        tint = Color(0xFF22D3EE),
                                    )
                                }
                            }
                        }
                    }
                    if (!cameraFeedback.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = cameraFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("mentor_upload_photo_button"),
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasSelectedSlotPhoto) "Change ${selectedPreset.defaultName} Photo" else "Attach Photo to ${selectedPreset.defaultName}")
                }
                if (hasSelectedSlotPhoto) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                AvatarImageStore.clearPhoto(context, selectedSlotPhotoKey)
                                photoStatus = "Restored default art for ${selectedPreset.defaultName}."
                            }
                        },
                        modifier = Modifier.testTag("mentor_clear_photo_button"),
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Reset slot photo")
                    }
                }
            }
            if (!photoStatus.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = photoStatus.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Classic Real", "Fan-Tribute", "Original", "My Photo")) { filter ->
                    FilterChip(
                        selected = presetFilter == filter,
                        onClick = { presetFilter = filter },
                        label = { Text(filter) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.testTag("mentor_avatar_row"),
            ) {
                items(visiblePresets, key = { it.id }) { preset ->
                    val selected = avatarId == preset.id
                    val cardCustomKey = AvatarImageStore.mentorSlotPhotoKey(mentorConfig.userId, preset.id)
                    val cardHasCustom = AvatarImageStore.rememberHasPhoto(cardCustomKey)
                    val intensePreview = visualMode == "Classic Intense Vignette" || preset.id.startsWith("classic_")
                    Card(
                        modifier = Modifier
                            .width(164.dp)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                shape = MaterialTheme.shapes.medium,
                            )
                            .clickable {
                                avatarId = preset.id
                                mentorName = preset.defaultName
                                personality = preset.defaultPersonality
                                greeting = preset.defaultGreeting
                                voicePitch = preset.defaultVoicePitch.toFloat()
                                voiceSpeed = preset.defaultVoiceSpeed.toFloat()
                                emitLiveUpdate()
                            }
                            .testTag("avatar_card_${preset.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AsyncAvatarImage(
                                customPhotoKey = cardCustomKey,
                                fallbackResId = preset.drawableRes,
                                contentDescription = "${preset.defaultName} (${preset.inspiredBadge})",
                                contentScale = ContentScale.Crop,
                                classicIntenseVignette = intensePreview,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(MaterialTheme.shapes.medium),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(preset.defaultName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (cardHasCustom) "Attached Photo Ready" else preset.inspiredBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                preset.defaultPersonality,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = mentorName,
                onValueChange = { mentorName = it },
                label = { Text("Custom Mentor Name (Editable Slot Name)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("mentor_name_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = greeting,
                onValueChange = { greeting = it },
                label = { Text("Personalized Greeting") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Text("Avatar Appearance & Outfit Aura", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AcademicCatalogs.visualModes) { mode ->
                    FilterChip(
                        selected = visualMode == mode,
                        onClick = {
                            visualMode = mode
                            if (mode == "Holographic + Cam") {
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    motionController?.setCameraTrackingEnabled(true)
                                } else {
                                    customCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            } else if (mode == "2D Portrait Frame") {
                                motionController?.setCameraTrackingEnabled(false)
                            }
                            emitLiveUpdate()
                        },
                        label = { Text(mode) },
                        modifier = Modifier.testTag("visual_mode_chip_$mode"),
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AcademicCatalogs.outfitThemes) { outfit ->
                    FilterChip(
                        selected = outfitTheme == outfit,
                        onClick = {
                            outfitTheme = outfit
                            emitLiveUpdate()
                        },
                        label = { Text(outfit) },
                    )
                }
            }
        }

        item {
            Text("Personality Archetype", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AcademicCatalogs.mentorPersonalities) { p ->
                    FilterChip(
                        selected = personality == p,
                        onClick = {
                            personality = p
                            emitLiveUpdate()
                        },
                        label = { Text(p) },
                    )
                }
            }
        }

        item {
            Text("Voice & Language Settings", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AcademicCatalogs.indianLanguages.take(8)) { (name, code) ->
                    FilterChip(
                        selected = languageCode == code,
                        onClick = {
                            languageCode = code
                            emitLiveUpdate()
                        },
                        label = { Text(name) },
                    )
                }
            }
            Text("Speaking Speed: ${String.format(Locale.US, "%.2fx", voiceSpeed)}", style = MaterialTheme.typography.bodySmall)
            Slider(value = voiceSpeed, onValueChange = { voiceSpeed = it }, valueRange = 0.6f..1.8f)
            Text("Voice Pitch: ${String.format(Locale.US, "%.2f", voicePitch)}", style = MaterialTheme.typography.bodySmall)
            Slider(value = voicePitch, onValueChange = { voicePitch = it }, valueRange = 0.6f..1.6f)
            AssistChip(
                onClick = { onTestVoice(mentorName.ifBlank { "Mentor" }, voiceSpeed, voicePitch, languageCode) },
                label = { Text("Preview Mentor Voice") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null) },
            )
        }

        item {
            Text("Teaching Depth & Style", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Beginner", "Intermediate", "Advanced", "Research")) { d ->
                    FilterChip(
                        selected = teachingDepth == d,
                        onClick = {
                            teachingDepth = d
                            emitLiveUpdate()
                        },
                        label = { Text(d) },
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Concise", "Balanced", "Deep Detailed")) { l ->
                    FilterChip(
                        selected = explanationLength == l,
                        onClick = {
                            explanationLength = l
                            emitLiveUpdate()
                        },
                        label = { Text(l) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Exam-Oriented Marking Focus")
                Switch(
                    checked = examOriented,
                    onCheckedChange = {
                        examOriented = it
                        emitLiveUpdate()
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Step-by-Step Explanations")
                Switch(
                    checked = stepByStep,
                    onCheckedChange = {
                        stepByStep = it
                        emitLiveUpdate()
                    },
                )
            }
        }

        item {
            Button(
                onClick = {
                    val saved = buildDraftConfig()
                    lastSyncedConfig = saved
                    onSaveMentorConfig(saved)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_mentor_config_button"),
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Mentor Customization")
            }
        }
    }
}
