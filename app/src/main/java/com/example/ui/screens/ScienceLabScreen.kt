package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.core.VoiceController
import com.example.data.AcademicCatalogs
import com.example.data.HistoricalPracticalEntry
import com.example.data.LabLaunchTarget
import com.example.data.MentorConfig
import com.example.data.UniversalLabCatalog
import com.example.ui.components.ActiveMentorBanner
import java.util.Locale
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private data class PhysicsExperimentSpec(
    val title: String,
    val keywords: String,
)

private data class ChemReactionSpec(
    val title: String,
    val equation: String,
    val notes: String,
)

private data class BiologyPracticalSpec(
    val title: String,
    val summary: String,
    val aim: String,
    val apparatus: String,
    val procedure: String,
    val observation: String,
)

@Composable
fun ScienceLabScreen(
    mentorConfig: MentorConfig,
    onOpenMentor: () -> Unit,
    launchTarget: LabLaunchTarget? = null,
    onConsumeLaunchTarget: () -> Unit = {},
    labExperimentState: UiState<String> = UiState.Idle,
    onRunUnlimitedLab: (discipline: String, eraOrLevel: String, topic: String, params: String) -> Unit = { _, _, _, _ -> },
    onSaveArtifact: (type: String, title: String, subject: String, summary: String, content: String, marksTag: String) -> Unit = { _, _, _, _, _, _ -> },
) {
    val context = LocalContext.current
    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    var selectedLab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var physicsExperiment by remember { mutableStateOf("Projectile Motion") }
    var atomicNumber by remember { mutableIntStateOf(6) }
    var expandedBiologyTitle by remember { mutableStateOf<String?>(null) }

    var customDiscipline by remember { mutableStateOf("Physics") }
    var customEra by remember { mutableStateOf("All Eras") }
    var customTopic by remember { mutableStateOf("Galileo's Falling Bodies & Pendulum Isochronism") }
    var customParams by remember { mutableStateOf("Vary length 0.5m to 2.5m; compute T = 2*pi*sqrt(L/g) and error margin") }

    fun openWorkbenchWith(discipline: String, era: String, topic: String, params: String, autoRun: Boolean = true) {
        customDiscipline = discipline
        customEra = era.ifBlank { "All Eras" }
        customTopic = topic
        customParams = params
        selectedLab = 3
        if (autoRun && topic.isNotBlank()) {
            onRunUnlimitedLab(discipline, customEra, topic, params)
        }
    }

    LaunchedEffect(launchTarget) {
        if (launchTarget != null && launchTarget.route == "science_lab") {
            val key = launchTarget.presetKey.trim()
            if (key.startsWith("CUSTOM:", ignoreCase = true)) {
                val topic = key.removePrefix("CUSTOM:").trim()
                val inferredDisc = when (launchTarget.subTabIndex) {
                    1 -> "Chemistry"
                    2 -> "Biology"
                    else -> "Physics"
                }
                openWorkbenchWith(
                    discipline = inferredDisc,
                    era = "Custom University / Research",
                    topic = topic,
                    params = "Full historical & quantitative simulation",
                    autoRun = true,
                )
            } else {
                selectedLab = launchTarget.subTabIndex.coerceIn(0, 3)
                when (selectedLab) {
                    0 -> if (key.isNotBlank()) {
                        val liveTitles = setOf(
                            "Projectile Motion",
                            "Prism Optics Refraction",
                            "Ohm's Law Circuit",
                            "Simple Pendulum (Galileo SHM)",
                            "Young's Double-Slit Interference",
                            "Boyle's Ideal Gas Piston (P*V = nRT)",
                        )
                        if (liveTitles.contains(key)) {
                            physicsExperiment = key
                        } else {
                            openWorkbenchWith("Physics", "All Eras", key, "", autoRun = true)
                        }
                    }
                    1 -> key.toIntOrNull()?.let { atomicNumber = it.coerceIn(1, 118) }
                    2 -> if (key.isNotBlank()) expandedBiologyTitle = key
                }
            }
            onConsumeLaunchTarget()
        }
    }

    val labs = listOf("Physics", "Chemistry", "Biology", "AI History Lab")
    val scienceMatches = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            emptyList()
        } else {
            AcademicCatalogs.labPracticals.filter { entry ->
                entry.targetRoute == "science_lab" && (
                    entry.title.contains(q, ignoreCase = true) ||
                        entry.subject.contains(q, ignoreCase = true) ||
                        entry.description.contains(q, ignoreCase = true) ||
                        entry.keywords.contains(q, ignoreCase = true)
                    )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        ActiveMentorBanner(
            mentorConfig = mentorConfig,
            contextLabel = "Science Lab Instructor",
            onOpenMentorStudio = onOpenMentor,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search any experiment since 3000 BCE or element 1–118...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear lab search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("science_lab_search_input"),
        )
        if (scienceMatches.isNotEmpty() || searchQuery.isNotBlank()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (searchQuery.isNotBlank()) {
                    item {
                        AssistChip(
                            onClick = {
                                val disc = when (selectedLab) {
                                    1 -> "Chemistry"
                                    2 -> "Biology"
                                    else -> "Physics"
                                }
                                openWorkbenchWith(disc, "All Eras", searchQuery.trim(), "", autoRun = true)
                            },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Simulate \"$searchQuery\"") },
                            modifier = Modifier.testTag("science_simulate_search_chip"),
                        )
                    }
                }
                items(scienceMatches, key = { it.id }) { match ->
                    AssistChip(
                        onClick = {
                            selectedLab = match.subTabIndex.coerceIn(0, 2)
                            when (selectedLab) {
                                0 -> if (match.presetKey.isNotBlank()) physicsExperiment = match.presetKey
                                1 -> match.presetKey.toIntOrNull()?.let { atomicNumber = it.coerceIn(1, 118) }
                                2 -> if (match.presetKey.isNotBlank()) expandedBiologyTitle = match.presetKey
                            }
                        },
                        label = { Text("${match.subject}: ${match.title}") },
                        modifier = Modifier.testTag("science_quick_jump_${match.id}"),
                    )
                }
            }
        }
        TabRow(selectedTabIndex = selectedLab) {
            labs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedLab == idx,
                    onClick = { selectedLab = idx },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("science_lab_tab_$idx"),
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Virtual Simulation Mode: Visualize 118 elements, live physics laws, and unlimited practicals safely.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        when (selectedLab) {
            0 -> PhysicsVirtualLab(
                experiment = physicsExperiment,
                onExperimentSelected = { physicsExperiment = it },
                searchQuery = searchQuery,
                onLaunchCustomWorkbench = { topic, params ->
                    openWorkbenchWith("Physics", "All Eras", topic, params, autoRun = true)
                },
            )
            1 -> ChemistryVirtualLab(
                atomicNumber = atomicNumber,
                onAtomicNumberSelected = { atomicNumber = it.coerceIn(1, 118) },
                searchQuery = searchQuery,
                onLaunchCustomWorkbench = { topic, params ->
                    openWorkbenchWith("Chemistry", "All Eras", topic, params, autoRun = true)
                },
            )
            2 -> BiologyVirtualLab(
                expandedTitle = expandedBiologyTitle,
                onToggleExpanded = { title ->
                    expandedBiologyTitle = if (expandedBiologyTitle == title) null else title
                },
                searchQuery = searchQuery,
                onLaunchCustomWorkbench = { topic, params ->
                    openWorkbenchWith("Biology", "All Eras", topic, params, autoRun = true)
                },
            )
            else -> UnlimitedScienceHistoryLab(
                mentorConfig = mentorConfig,
                discipline = customDiscipline,
                onDisciplineChange = { customDiscipline = it },
                era = customEra,
                onEraChange = { customEra = it },
                topic = customTopic,
                onTopicChange = { customTopic = it },
                params = customParams,
                onParamsChange = { customParams = it },
                searchQuery = searchQuery,
                labExperimentState = labExperimentState,
                onRunExperiment = { onRunUnlimitedLab(customDiscipline, customEra, customTopic, customParams) },
                onSelectArchiveEntry = { entry ->
                    openWorkbenchWith(entry.discipline, entry.era, entry.title, entry.equationOrLaw, autoRun = true)
                },
                onSpeakReport = { text ->
                    voiceController.speak(
                        text = text,
                        languageTag = mentorConfig.languageCode ?: "en-IN",
                        speed = mentorConfig.voiceSpeed.toFloat(),
                        pitch = mentorConfig.voicePitch.toFloat(),
                    )
                },
                onStopVoice = { voiceController.stopSpeaking() },
                onSaveReport = { content ->
                    onSaveArtifact(
                        "LAB_PRACTICAL",
                        customTopic.ifBlank { "Virtual Lab Practical" },
                        customDiscipline,
                        "Virtual practical report ($customEra)",
                        content,
                        "Lab Practical",
                    )
                },
            )
        }
    }
}

@Composable
private fun PhysicsVirtualLab(
    experiment: String,
    onExperimentSelected: (String) -> Unit,
    searchQuery: String,
    onLaunchCustomWorkbench: (topic: String, params: String) -> Unit,
) {
    var velocity by remember { mutableFloatStateOf(28f) }
    var angleDeg by remember { mutableFloatStateOf(45f) }
    var gravityBody by remember { mutableStateOf("Earth (9.81)") }
    var refractiveIndex by remember { mutableFloatStateOf(1.5f) }
    var incidenceDeg by remember { mutableFloatStateOf(35f) }
    var voltage by remember { mutableFloatStateOf(12f) }
    var resistance by remember { mutableFloatStateOf(6f) }
    var pendulumLength by remember { mutableFloatStateOf(1.2f) }
    var pendulumAmpDeg by remember { mutableFloatStateOf(22f) }
    var wavelengthNm by remember { mutableFloatStateOf(550f) }
    var slitSeparationMm by remember { mutableFloatStateOf(0.5f) }
    var gasVolumeL by remember { mutableFloatStateOf(2.0f) }
    var gasTempK by remember { mutableFloatStateOf(300f) }

    val experiments = remember {
        listOf(
            PhysicsExperimentSpec("Projectile Motion", "kinematics trajectory angle velocity gravity range mars moon"),
            PhysicsExperimentSpec("Prism Optics Refraction", "light optics snell refraction glass medium ray newton"),
            PhysicsExperimentSpec("Ohm's Law Circuit", "electricity voltage current resistance power circuit faraday"),
            PhysicsExperimentSpec("Simple Pendulum (Galileo SHM)", "pendulum galileo oscillation period harmonic gravity time"),
            PhysicsExperimentSpec("Young's Double-Slit Interference", "wave light interference slit fringe wavelength quantum optics"),
            PhysicsExperimentSpec("Boyle's Ideal Gas Piston (P*V = nRT)", "boyle gas pressure volume temperature piston thermodynamics"),
        )
    }
    val filteredExperiments = remember(searchQuery, experiments) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            experiments
        } else {
            experiments.filter { it.title.contains(q, true) || it.keywords.contains(q, true) }
        }
    }
    val historyItems = remember(searchQuery) {
        val q = searchQuery.trim()
        UniversalLabCatalog.historicalArchive.filter { entry ->
            (entry.discipline == "Physics" || entry.discipline == "Astronomy & Space") &&
                (q.isBlank() || entry.title.contains(q, true) || entry.keywords.contains(q, true) || entry.pioneerAndYear.contains(q, true))
        }
    }

    LaunchedEffect(filteredExperiments) {
        if (filteredExperiments.isNotEmpty() && filteredExperiments.none { it.title == experiment }) {
            onExperimentSelected(filteredExperiments.first().title)
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val cyanColor = MaterialTheme.colorScheme.secondary
    val amberColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            if (filteredExperiments.isEmpty()) {
                OutlinedButton(
                    onClick = { onLaunchCustomWorkbench(searchQuery.ifBlank { "Custom Physics Experiment" }, "") },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_unlimited_workbench_button"),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simulate \"$searchQuery\" in Unlimited AI Physics Lab")
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredExperiments, key = { it.title }) { exp ->
                        FilterChip(
                            selected = experiment == exp.title,
                            onClick = { onExperimentSelected(exp.title) },
                            label = { Text(exp.title) },
                            modifier = Modifier.testTag("physics_sim_chip_${exp.title}"),
                        )
                    }
                }
            }
        }

        if (filteredExperiments.isNotEmpty()) {
            when (experiment) {
                "Projectile Motion" -> {
                    val g = when {
                        gravityBody.startsWith("Moon") -> 1.62f
                        gravityBody.startsWith("Mars") -> 3.72f
                        else -> 9.81f
                    }
                    val rad = angleDeg * PI.toFloat() / 180f
                    val timeOfFlight = (2f * velocity * sin(rad)) / g
                    val maxHeight = (velocity * velocity * sin(rad) * sin(rad)) / (2f * g)
                    val range = (velocity * velocity * sin(2f * rad)) / g

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Projectile Trajectory Canvas", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf("Earth (9.81)", "Mars (3.72)", "Moon (1.62)")) { body ->
                                        FilterChip(
                                            selected = gravityBody == body,
                                            onClick = { gravityBody = body },
                                            label = { Text(body) },
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small),
                                ) {
                                    val pad = 24f
                                    val w = size.width - 2 * pad
                                    val h = size.height - 2 * pad
                                    drawLine(gridColor, Offset(pad, size.height - pad), Offset(size.width - pad, size.height - pad), strokeWidth = 2f)
                                    drawLine(gridColor, Offset(pad, pad), Offset(pad, size.height - pad), strokeWidth = 2f)

                                    val maxScaleRange = maxOf(160f, range * 1.15f)
                                    val maxScaleHeight = maxOf(80f, maxHeight * 1.2f)
                                    val path = Path()
                                    val steps = 40
                                    for (i in 0..steps) {
                                        val t = (timeOfFlight * i) / steps
                                        val xMeters = velocity * cos(rad) * t
                                        val yMeters = (velocity * sin(rad) * t) - (0.5f * g * t * t)
                                        val px = pad + (xMeters / maxScaleRange).coerceIn(0f, 1f) * w
                                        val py = (size.height - pad) - (yMeters / maxScaleHeight).coerceIn(0f, 1f) * h
                                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                    }
                                    drawPath(path, color = cyanColor, style = Stroke(width = 5f))
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Initial Velocity: ${velocity.toInt()} m/s", style = MaterialTheme.typography.bodySmall)
                                Slider(value = velocity, onValueChange = { velocity = it }, valueRange = 10f..40f)
                                Text("Launch Angle: ${angleDeg.toInt()} deg", style = MaterialTheme.typography.bodySmall)
                                Slider(value = angleDeg, onValueChange = { angleDeg = it }, valueRange = 15f..80f)
                                Text(
                                    "Observation ($gravityBody): Range = ${String.format(Locale.US, "%.1f", range)} m • Max Height = ${String.format(Locale.US, "%.1f", maxHeight)} m • Flight = ${String.format(Locale.US, "%.2f", timeOfFlight)} s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }

                "Prism Optics Refraction" -> {
                    val sinR = (sin(incidenceDeg * PI / 180.0) / refractiveIndex).coerceIn(-1.0, 1.0)
                    val refractedDeg = (asin(sinR) * 180.0 / PI).toFloat()
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Snell's Law & Refraction Visualizer", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small),
                                ) {
                                    val midY = size.height * 0.5f
                                    val midX = size.width * 0.5f
                                    drawRect(
                                        color = primaryColor.copy(alpha = 0.18f),
                                        topLeft = Offset(0f, midY),
                                        size = Size(size.width, size.height - midY),
                                    )
                                    drawLine(gridColor, Offset(midX, 12f), Offset(midX, size.height - 12f), strokeWidth = 2f)
                                    val incRad = incidenceDeg * PI.toFloat() / 180f
                                    val refRad = refractedDeg * PI.toFloat() / 180f
                                    val len = 130f
                                    drawLine(
                                        color = amberColor,
                                        start = Offset(midX - len * tan(incRad).coerceAtMost(1.8f), midY - len),
                                        end = Offset(midX, midY),
                                        strokeWidth = 5f,
                                    )
                                    drawLine(
                                        color = cyanColor,
                                        start = Offset(midX, midY),
                                        end = Offset(midX + len * tan(refRad).coerceAtMost(1.8f), midY + len),
                                        strokeWidth = 5f,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Angle of Incidence (i): ${incidenceDeg.toInt()} deg", style = MaterialTheme.typography.bodySmall)
                                Slider(value = incidenceDeg, onValueChange = { incidenceDeg = it }, valueRange = 5f..75f)
                                Text("Medium Refractive Index (n): ${String.format(Locale.US, "%.2f", refractiveIndex)}", style = MaterialTheme.typography.bodySmall)
                                Slider(value = refractiveIndex, onValueChange = { refractiveIndex = it }, valueRange = 1.0f..2.4f)
                                Text(
                                    "Snell's Law Observation: Refracted Angle (r) = ${String.format(Locale.US, "%.1f", refractedDeg)} deg",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }

                "Simple Pendulum (Galileo SHM)" -> {
                    val periodSec = 2f * PI.toFloat() * sqrt(pendulumLength / 9.81f)
                    val freqHz = 1f / periodSec
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Galileo Pendulum Isochronism (T = 2π√(L/g))", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small),
                                ) {
                                    val pivot = Offset(size.width / 2f, 24f)
                                    val rodPx = 60f + (pendulumLength / 3f) * (size.height - 65f)
                                    val rad = pendulumAmpDeg * PI.toFloat() / 180f
                                    val bobLeft = Offset(pivot.x - rodPx * sin(rad), pivot.y + rodPx * cos(rad))
                                    val bobRight = Offset(pivot.x + rodPx * sin(rad), pivot.y + rodPx * cos(rad))
                                    drawLine(gridColor, Offset(pivot.x, pivot.y), Offset(pivot.x, pivot.y + rodPx), strokeWidth = 2f)
                                    drawLine(gridColor, pivot, bobLeft, strokeWidth = 2f)
                                    drawLine(cyanColor, pivot, bobRight, strokeWidth = 4f)
                                    drawCircle(cyanColor.copy(alpha = 0.35f), radius = 14f, center = bobLeft)
                                    drawCircle(amberColor, radius = 16f, center = bobRight)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("String Length (L): ${String.format(Locale.US, "%.2f", pendulumLength)} m", style = MaterialTheme.typography.bodySmall)
                                Slider(value = pendulumLength, onValueChange = { pendulumLength = it }, valueRange = 0.2f..3.0f)
                                Text("Displacement Angle: ${pendulumAmpDeg.toInt()} deg", style = MaterialTheme.typography.bodySmall)
                                Slider(value = pendulumAmpDeg, onValueChange = { pendulumAmpDeg = it }, valueRange = 5f..35f)
                                Text(
                                    "Period T = ${String.format(Locale.US, "%.2f", periodSec)} s • Frequency = ${String.format(Locale.US, "%.2f", freqHz)} Hz (independent of mass)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }

                "Young's Double-Slit Interference" -> {
                    val dScreenM = 1.5f
                    val fringeMm = ((wavelengthNm * 1e-9f) * dScreenM / (slitSeparationMm * 1e-3f)) * 1000f
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Thomas Young's Double-Slit Fringes (β = λD/d)", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(175.dp)
                                        .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small),
                                ) {
                                    val midY = size.height * 0.55f
                                    drawLine(gridColor, Offset(16f, midY), Offset(size.width - 16f, midY), strokeWidth = 2f)
                                    val path = Path()
                                    val waveFactor = (2f * PI.toFloat()) / (fringeMm.coerceIn(0.4f, 6f) * 28f)
                                    val samples = 140
                                    for (i in 0..samples) {
                                        val px = 16f + ((size.width - 32f) * i / samples)
                                        val deltaX = px - size.width / 2f
                                        val intensity = cos(deltaX * waveFactor * 0.5f).pow(2)
                                        val py = midY - intensity * (size.height * 0.42f)
                                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                    }
                                    drawPath(path, color = cyanColor, style = Stroke(width = 4f))
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Wavelength (λ): ${wavelengthNm.toInt()} nm", style = MaterialTheme.typography.bodySmall)
                                Slider(value = wavelengthNm, onValueChange = { wavelengthNm = it }, valueRange = 400f..700f)
                                Text("Slit Separation (d): ${String.format(Locale.US, "%.2f", slitSeparationMm)} mm", style = MaterialTheme.typography.bodySmall)
                                Slider(value = slitSeparationMm, onValueChange = { slitSeparationMm = it }, valueRange = 0.2f..1.5f)
                                Text(
                                    "Fringe Width (β) at D=1.5m: ${String.format(Locale.US, "%.2f", fringeMm)} mm",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }

                "Boyle's Ideal Gas Piston (P*V = nRT)" -> {
                    val rGas = 8.314f // n = 1 mol -> P (kPa) = R*T / V(L)
                    val pressureKpa = (rGas * gasTempK) / gasVolumeL.coerceAtLeast(0.5f)
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Boyle & Charles Ideal Gas Piston (n = 1 mol)", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small),
                                ) {
                                    val left = 28f
                                    val right = size.width - 28f
                                    val top = 20f
                                    val bottom = size.height - 20f
                                    drawRect(gridColor, topLeft = Offset(left, top), size = Size(right - left, bottom - top), style = Stroke(width = 4f))
                                    val pistonX = left + ((gasVolumeL / 5f).coerceIn(0.15f, 0.95f) * (right - left))
                                    drawRect(primaryColor.copy(alpha = 0.16f), topLeft = Offset(left, top), size = Size(pistonX - left, bottom - top))
                                    drawLine(amberColor, Offset(pistonX, top), Offset(pistonX, bottom), strokeWidth = 8f)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Volume (V): ${String.format(Locale.US, "%.2f", gasVolumeL)} L", style = MaterialTheme.typography.bodySmall)
                                Slider(value = gasVolumeL, onValueChange = { gasVolumeL = it }, valueRange = 0.5f..5.0f)
                                Text("Temperature (T): ${gasTempK.toInt()} K", style = MaterialTheme.typography.bodySmall)
                                Slider(value = gasTempK, onValueChange = { gasTempK = it }, valueRange = 200f..600f)
                                Text(
                                    "Measured Pressure (P = nRT/V): ${String.format(Locale.US, "%.1f", pressureKpa)} kPa",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }

                else -> {
                    val current = voltage / resistance.coerceAtLeast(0.5f)
                    val power = voltage * current
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Ohm's Law Virtual Circuit (V = I x R)", style = MaterialTheme.typography.titleMedium)
                                Text("Voltage (V): ${String.format(Locale.US, "%.1f", voltage)} V")
                                Slider(value = voltage, onValueChange = { voltage = it }, valueRange = 1f..24f)
                                Text("Resistance (R): ${String.format(Locale.US, "%.1f", resistance)} Ohm")
                                Slider(value = resistance, onValueChange = { resistance = it }, valueRange = 1f..20f)
                                Text(
                                    "Result Analysis: Current I = ${String.format(Locale.US, "%.2f", current)} A • Power P = ${String.format(Locale.US, "%.1f", power)} W",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (historyItems.isNotEmpty()) {
            item {
                Text("Historical & Modern Physics Archive (${historyItems.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(historyItems, key = { it.id }) { entry ->
                Card(
                    onClick = { onLaunchCustomWorkbench(entry.title, entry.equationOrLaw) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${entry.title} • ${entry.pioneerAndYear}", style = MaterialTheme.typography.titleSmall)
                        Text(entry.equationOrLaw, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Text(entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onLaunchCustomWorkbench(searchQuery.ifBlank { experiment }, "") },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_unlimited_workbench_button"),
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Simulate Any Physics Practical in AI Lab")
            }
        }
    }
}

@Composable
private fun ChemistryVirtualLab(
    atomicNumber: Int,
    onAtomicNumberSelected: (Int) -> Unit,
    searchQuery: String,
    onLaunchCustomWorkbench: (topic: String, params: String) -> Unit,
) {
    var elementCategoryFilter by remember { mutableStateOf("All 118") }
    val categoryGroups = remember {
        listOf("All 118", "1-20 Light", "Transition Metals", "Lanthanides", "Actinides", "Superheavy 104+")
    }

    val reactions = remember {
        listOf(
            ChemReactionSpec(
                "Acid-Base Neutralization Titration",
                "HCl (aq) + NaOH (aq) -> NaCl (aq) + H2O (l)",
                "Phenolphthalein shifts from colorless to pale pink at equivalence point (pH 7.0).",
            ),
            ChemReactionSpec(
                "Sodium & Chlorine Ionic Synthesis",
                "2Na (s) + Cl2 (g) -> 2NaCl (s)",
                "Na loses its 3s1 valence electron to Cl, forming a stable ionic crystal lattice.",
            ),
            ChemReactionSpec(
                "Magnesium Ribbon Combustion",
                "2Mg (s) + O2 (g) -> 2MgO (s)",
                "Burns with dazzling white flame producing basic white magnesium oxide ash.",
            ),
            ChemReactionSpec(
                "Limewater CO2 Confirmation Test",
                "Ca(OH)2 (aq) + CO2 (g) -> CaCO3 (s) + H2O (l)",
                "Calcium carbonate precipitate turns clear limewater milky white.",
            ),
            ChemReactionSpec(
                "Haber-Bosch Ammonia Equilibrium",
                "N2 (g) + 3H2 (g) <-> 2NH3 (g)  (Delta H = -92.4 kJ/mol)",
                "High pressure (~200 atm) and iron catalyst optimize exothermic nitrogen fixation.",
            ),
            ChemReactionSpec(
                "Voltaic Daniell Galvanic Cell",
                "Zn (s) + Cu2+ (aq) -> Zn2+ (aq) + Cu (s)  (E0 = +1.10 V)",
                "Spontaneous redox transfer across salt bridge creates continuous EMF.",
            ),
            ChemReactionSpec(
                "KMnO4 Redox Titration",
                "MnO4- + 8H+ + 5Fe2+ -> Mn2+ + 5Fe3+ + 4H2O",
                "Self-indicating purple permanganate turns colorless until excess drop endpoint.",
            ),
            ChemReactionSpec(
                "Curie Radiometric Alpha Decay",
                "226Ra -> 222Rn + 4He (alpha)  (t_1/2 = 1600 yr)",
                "Demonstrates nuclear transmutation and first-order radioactive half-life kinetics.",
            ),
        )
    }

    val filteredElements = remember(searchQuery, elementCategoryFilter) {
        val q = searchQuery.trim()
        UniversalLabCatalog.allElements.filter { el ->
            val groupOk = when (elementCategoryFilter) {
                "1-20 Light" -> el.atomicNumber <= 20
                "Transition Metals" -> el.category == "Transition Metal"
                "Lanthanides" -> el.category == "Lanthanide"
                "Actinides" -> el.category == "Actinide"
                "Superheavy 104+" -> el.atomicNumber >= 104
                else -> true
            }
            val queryOk = q.isBlank() ||
                el.name.contains(q, true) ||
                el.symbol.equals(q, true) ||
                el.summary.contains(q, true) ||
                el.atomicNumber.toString() == q
            groupOk && queryOk
        }
    }
    val filteredReactions = remember(searchQuery, reactions) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            reactions
        } else {
            reactions.filter {
                it.title.contains(q, true) || it.equation.contains(q, true) || it.notes.contains(q, true)
            }
        }
    }

    val safeZ = atomicNumber.coerceIn(1, 118)
    val selected = UniversalLabCatalog.allElements.find { it.atomicNumber == safeZ }
        ?: UniversalLabCatalog.allElements.first()
    val shells = remember(safeZ) { UniversalLabCatalog.electronShellsFor(safeZ) }
    val nucleusColor = MaterialTheme.colorScheme.tertiary
    val orbitColor = MaterialTheme.colorScheme.outline
    val electronColor = MaterialTheme.colorScheme.secondary

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Complete Periodic Atomic Lab (All 118 IUPAC Elements)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categoryGroups) { grp ->
                    FilterChip(
                        selected = elementCategoryFilter == grp,
                        onClick = { elementCategoryFilter = grp },
                        label = { Text(grp) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (filteredElements.isEmpty()) {
                Text(
                    "No elements match \"$searchQuery\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredElements, key = { it.atomicNumber }) { el ->
                        FilterChip(
                            selected = safeZ == el.atomicNumber,
                            onClick = { onAtomicNumberSelected(el.atomicNumber) },
                            label = { Text("${el.atomicNumber} ${el.name}") },
                            modifier = Modifier.testTag("chem_element_chip_${el.atomicNumber}"),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Atomic Number Z = $safeZ (${selected.name})", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = safeZ.toFloat(),
                onValueChange = { onAtomicNumberSelected(it.roundToInt().coerceIn(1, 118)) },
                valueRange = 1f..118f,
            )
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(nucleusColor, radius = 14f, center = center)
                        val maxRadius = minOf(size.width, size.height) * 0.44f
                        val innerRadius = 26f
                        val step = if (shells.size <= 1) 0f else (maxRadius - innerRadius) / (shells.size - 1)
                        shells.forEachIndexed { idx, count ->
                            val r = if (shells.size == 1) 44f else innerRadius + idx * step
                            drawCircle(orbitColor, radius = r, center = center, style = Stroke(width = 2f))
                            for (e in 0 until count) {
                                val theta = (2f * PI.toFloat() * e) / count
                                drawCircle(
                                    color = electronColor,
                                    radius = if (count > 18) 3.5f else 5.5f,
                                    center = Offset(center.x + r * cos(theta), center.y + r * sin(theta)),
                                )
                            }
                        }
                    }
                    Text("${selected.name} • ${selected.summary}", style = MaterialTheme.typography.titleSmall)
                    Text("Shell Configuration: ${shells.joinToString(" - ")}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        if (filteredReactions.isNotEmpty()) {
            item {
                Text("Reactions, Synthesis & Qualitative Archive", style = MaterialTheme.typography.titleMedium)
            }
            items(filteredReactions, key = { it.title }) { reaction ->
                Card(
                    onClick = { onLaunchCustomWorkbench(reaction.title, reaction.equation) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(reaction.title, style = MaterialTheme.typography.titleSmall)
                        Text(reaction.equation, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Text(reaction.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onLaunchCustomWorkbench(searchQuery.ifBlank { "${selected.name} Reaction & Spectroscopy Lab" }, "") },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Simulate Any Chemistry Reaction in AI Lab")
            }
        }
    }
}

@Composable
private fun BiologyVirtualLab(
    expandedTitle: String?,
    onToggleExpanded: (String) -> Unit,
    searchQuery: String,
    onLaunchCustomWorkbench: (topic: String, params: String) -> Unit,
) {
    val modules = remember {
        listOf(
            BiologyPracticalSpec(
                title = "Eukaryotic Cell Structure",
                summary = "Hooke/Leeuwenhoek microscopy: Nucleus, Mitochondria, Ribosomes, ER & Golgi Apparatus.",
                aim = "Observe and distinguish eukaryotic plant and animal cell organelles under compound microscopy.",
                apparatus = "Compound microscope, onion peel / cheek cell slide, safranin / methylene blue stain.",
                procedure = "1. Mount thin specimen on clean glass slide.\n2. Add 1 drop stain and place coverslip gently without air bubbles.\n3. Focus first under 10x, then inspect organelles at 40x.",
                observation = "Distinct stained nucleus, cell membrane, cytoplasm and bounding cell wall (plant cells) become clearly visible.",
            ),
            BiologyPracticalSpec(
                title = "Human Circulatory & Respiratory System",
                summary = "Harvey double circulation, 4-chambered heart & alveolar O2/CO2 diffusion.",
                aim = "Trace pulmonary and systemic blood pathways along with alveolar gas exchange.",
                apparatus = "Anatomical heart/lung cross-section model, spirometry reference chart.",
                procedure = "1. Track deoxygenated blood from Vena Cava -> Right Atrium -> Right Ventricle -> Lungs.\n2. Trace oxygenated return via Pulmonary Vein -> Left Atrium -> Left Ventricle -> Aorta.",
                observation = "Left ventricular myocardium is thickest to sustain high-pressure systemic circulation.",
            ),
            BiologyPracticalSpec(
                title = "Photosynthesis (Chloroplast)",
                summary = "Ingenhousz & Calvin cycle: Light reactions in thylakoids and CO2 fixation in stroma.",
                aim = "Verify starch synthesis in chlorophyll-containing leaves exposed to sunlight.",
                apparatus = "Potted plant, beaker, boiling water bath, 70% ethanol, iodine solution.",
                procedure = "1. Destarch plant in dark for 48 hours, then expose to sunlight for 4 hours.\n2. Boil leaf in water, decolorize in warm ethanol bath, and add iodine drops.",
                observation = "Exposed green regions turn blue-black with iodine, confirming starch accumulation.",
            ),
            BiologyPracticalSpec(
                title = "Molecular Genetics & DNA Replication",
                summary = "Franklin Photo 51, semiconservative replication via Helicase & Polymerase (5'->3'), mRNA & Translation.",
                aim = "Extract visible DNA strands and trace central dogma base-pairing rules.",
                apparatus = "Crushed fruit lysate, dish detergent, protease/meat tenderizer, chilled ethanol.",
                procedure = "1. Lyse cells with detergent and gentle stirring.\n2. Slowly layer ice-cold ethanol along test tube wall to precipitate DNA.",
                observation = "Fine white fibrous DNA threads spool at the aqueous-ethanol interface.",
            ),
            BiologyPracticalSpec(
                title = "Pasteur Swan-Neck Germ Theory Practical",
                summary = "Louis Pasteur (1859) refutation of spontaneous generation & aseptic microbiology.",
                aim = "Demonstrate that microbes enter broth only from airborne contaminants rather than spontaneous birth.",
                apparatus = "Nutrient broth flasks, S-curved swan-neck glass tube, Bunsen burner.",
                procedure = "1. Boil identical broth flasks to sterilize.\n2. Leave swan-neck intact on one and break neck on control.\n3. Inspect turbidity after 7 days.",
                observation = "Intact swan-neck broth remains clear; open flask develops microbial turbidity.",
            ),
            BiologyPracticalSpec(
                title = "Mendel Pea Genetics & Punnett Ratio Lab",
                summary = "Gregor Mendel (1865) monohybrid 3:1 & dihybrid 9:3:3:1 segregation ratios.",
                aim = "Verify dominant/recessive inheritance probabilities across F1 and F2 generations.",
                apparatus = "Trait inheritance alleles chart, chi-square statistical worksheet.",
                procedure = "1. Cross homozygous dominant TT with recessive tt to observe uniform F1 Tt.\n2. Self-cross F1 x F1 and count F2 genotype/phenotype frequencies.",
                observation = "F2 phenotypes converge closely to 3 Tall : 1 Dwarf (chi-square p > 0.05).",
            ),
            BiologyPracticalSpec(
                title = "Miller-Urey Prebiotic Synthesis Lab",
                summary = "Miller & Urey (1953) spark-discharge origin-of-life organic synthesis.",
                aim = "Investigate abiotic formation of amino acids under reducing early-Earth gases.",
                apparatus = "Closed glass spark chamber, CH4/NH3/H2/H2O vapor loop, tungsten electrodes, condenser.",
                procedure = "1. Boil water reservoir to circulate gas mixture.\n2. Apply continuous high-voltage sparks for 1 week.\n3. Analyze condensate via chromatography.",
                observation = "Glycine, alanine and organic carboxylic acids form without living enzymes.",
            ),
            BiologyPracticalSpec(
                title = "PCR & CRISPR-Cas9 Biotechnology Lab",
                summary = "Kary Mullis thermal cycling (2^n amplification) & Doudna-Charpentier programmable gene editing.",
                aim = "Trace denaturation/annealing/extension cycles and gRNA-targeted Cas9 cleavage.",
                apparatus = "Thermocycler simulation, Taq polymerase, forward/reverse primers, dNTPs, Cas9-sgRNA.",
                procedure = "1. Denature dsDNA at 95 C -> 2. Anneal primers at 55 C -> 3. Extend at 72 C for 30 cycles.",
                observation = "Target DNA region amplifies >1 billion-fold; Cas9 cuts adjacent to 5'-NGG-3' PAM site.",
            ),
        )
    }

    val filtered = remember(searchQuery, modules) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            modules
        } else {
            modules.filter {
                it.title.contains(q, true) ||
                    it.summary.contains(q, true) ||
                    it.aim.contains(q, true) ||
                    it.observation.contains(q, true)
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (filtered.isEmpty()) {
            item {
                OutlinedButton(
                    onClick = { onLaunchCustomWorkbench(searchQuery.ifBlank { "Custom Biology Experiment" }, "") },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simulate \"$searchQuery\" in Unlimited AI Biology Lab")
                }
            }
        }
        items(filtered, key = { it.title }) { mod ->
            val isExpanded = expandedTitle == mod.title
            Card(
                onClick = { onToggleExpanded(mod.title) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                    .testTag("bio_practical_${mod.title}"),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Science, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mod.title, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(mod.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse practical steps" else "Expand practical steps",
                        )
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Aim: ${mod.aim}", style = MaterialTheme.typography.bodySmall)
                            Text("Apparatus: ${mod.apparatus}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Procedure:\n${mod.procedure}", style = MaterialTheme.typography.bodySmall)
                            Text("Observation: ${mod.observation}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            AssistChip(
                                onClick = { onLaunchCustomWorkbench(mod.title, mod.aim) },
                                label = { Text("Run Full AI Quantitative Simulation") },
                            )
                        }
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = { onLaunchCustomWorkbench(searchQuery.ifBlank { "Custom Biology & Medicine Practical" }, "") },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Simulate Any Biology / Medical Practical in AI Lab")
            }
        }
    }
}

@Composable
private fun UnlimitedScienceHistoryLab(
    mentorConfig: MentorConfig,
    discipline: String,
    onDisciplineChange: (String) -> Unit,
    era: String,
    onEraChange: (String) -> Unit,
    topic: String,
    onTopicChange: (String) -> Unit,
    params: String,
    onParamsChange: (String) -> Unit,
    searchQuery: String,
    labExperimentState: UiState<String>,
    onRunExperiment: () -> Unit,
    onSelectArchiveEntry: (HistoricalPracticalEntry) -> Unit,
    onSpeakReport: (String) -> Unit,
    onStopVoice: () -> Unit,
    onSaveReport: (String) -> Unit,
) {
    val disciplines = remember {
        listOf("Physics", "Chemistry", "Biology", "Astronomy & Space", "Earth & Climate", "Engineering & Robotics", "Medicine & Biotech", "Quantum & Nuclear")
    }
    val filteredArchive = remember(searchQuery, era, discipline) {
        val q = searchQuery.trim()
        UniversalLabCatalog.historicalArchive.filter { entry ->
            val eraOk = era == "All Eras" || entry.era == era
            val queryOk = q.isBlank() ||
                entry.title.contains(q, true) ||
                entry.pioneerAndYear.contains(q, true) ||
                entry.keywords.contains(q, true) ||
                entry.discipline.contains(q, true)
            eraOk && queryOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("unlimited_science_lab_list"),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.HistoryEdu, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlimited Practicals Since the Discovery of Science", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Type or select ANY historical discovery, school/university lab, or custom hypothesis across all eras of human science.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(disciplines) { d ->
                            FilterChip(selected = discipline == d, onClick = { onDisciplineChange(d) }, label = { Text(d) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(UniversalLabCatalog.historicalEras) { e ->
                            FilterChip(selected = era == e, onClick = { onEraChange(e) }, label = { Text(e) })
                        }
                    }
                    OutlinedTextField(
                        value = topic,
                        onValueChange = onTopicChange,
                        label = { Text("Any Experiment / Discovery Name") },
                        placeholder = { Text("e.g. Millikan Oil Drop 1909, Haber Process, Rosalind Franklin Photo 51...") },
                        modifier = Modifier.fillMaxWidth().testTag("unlimited_lab_topic_input"),
                    )
                    OutlinedTextField(
                        value = params,
                        onValueChange = onParamsChange,
                        label = { Text("Variables, Apparatus or Hypothesis (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = onRunExperiment,
                        enabled = topic.isNotBlank() && labExperimentState !is UiState.Loading,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("unlimited_lab_run_button"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simulate Unlimited Practical (${mentorConfig.mentorName})")
                    }
                }
            }
        }

        item {
            val activeText = when (labExperimentState) {
                is UiState.Streaming -> labExperimentState.partialText
                is UiState.Success -> labExperimentState.data
                else -> null
            }
            when (labExperimentState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(labExperimentState.message, modifier = Modifier.padding(12.dp))
                }
                else -> if (!activeText.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Simulated Lab Report", style = MaterialTheme.typography.titleMedium)
                                Row {
                                    IconButton(
                                        onClick = { onSpeakReport(activeText) },
                                        modifier = Modifier.testTag("unlimited_lab_speak_button"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read report aloud with mentor voice")
                                    }
                                    IconButton(onClick = onStopVoice) {
                                        Icon(Icons.Default.Stop, contentDescription = "Stop voice")
                                    }
                                    IconButton(
                                        onClick = { onSaveReport(activeText) },
                                        modifier = Modifier.testTag("unlimited_lab_save_button"),
                                    ) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save lab report to Digital Library")
                                    }
                                }
                            }
                            Text(
                                "Voice: ${mentorConfig.voiceStyle} • ${mentorConfig.languageCode} • ${String.format(Locale.US, "%.1f", mentorConfig.voiceSpeed)}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(activeText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        item {
            Text("Curated Milestones Across Science History (${filteredArchive.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(filteredArchive, key = { it.id }) { entry ->
            Card(
                onClick = { onSelectArchiveEntry(entry) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(entry.title, style = MaterialTheme.typography.titleSmall)
                    Text("${entry.pioneerAndYear} • ${entry.discipline}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Text(entry.equationOrLaw, style = MaterialTheme.typography.labelSmall)
                    Text(entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
