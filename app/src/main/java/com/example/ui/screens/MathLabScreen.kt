package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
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
import com.example.data.LabLaunchTarget
import com.example.data.MentorConfig
import com.example.ui.components.ActiveMentorBanner
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private data class MathPracticalPreset(
    val id: String,
    val label: String,
    val topic: String,
    val sampleProblem: String,
    val graphMode: String? = null,
)

internal fun evaluateMathFunction(
    isQuadratic: Boolean,
    a: Float,
    b: Float,
    c: Float,
    x: Float,
): Float = if (isQuadratic) {
    a * x * x + b * x + c
} else {
    val freq = if (abs(b) < 0.1f) 0.5f else b
    a * 2f * sin(freq * x) + c
}

internal fun evaluateUniversalMathCurve(
    mode: String,
    a: Float,
    b: Float,
    c: Float,
    x: Float,
): Float {
    val freq = if (abs(b) < 0.1f) 0.8f else b
    return when {
        mode.startsWith("Quadratic") -> evaluateMathFunction(true, a, b, c, x)
        mode.startsWith("Sine") -> evaluateMathFunction(false, a, b, c, x)
        mode.startsWith("Cubic") -> (a * 0.25f) * x * x * x + b * x + c
        mode.startsWith("Exponential") -> (a * exp((b * 0.4f * x).coerceIn(-6f, 6f)) + c).coerceIn(-8f, 8f)
        mode.startsWith("Gaussian") -> {
            val sigma = (abs(c) * 0.4f + 0.5f).coerceAtLeast(0.4f)
            val dx = x - b
            (a * 2.5f) * exp(-(dx * dx) / (2f * sigma * sigma))
        }
        mode.startsWith("Logistic") -> {
            val k = (abs(b) + 0.5f)
            (a * 3f) / (1f + exp((-k * x).coerceIn(-12f, 12f))) + c
        }
        mode.startsWith("Fourier") -> {
            val s1 = sin(freq * x)
            val s3 = sin(3f * freq * x) / 3f
            val s5 = sin(5f * freq * x) / 5f
            val s7 = sin(7f * freq * x) / 7f
            a * 2.2f * (4f / PI.toFloat()) * (s1 + s3 + s5 + s7) + c
        }
        mode.startsWith("Reciprocal") -> {
            val denom = x - b
            if (abs(denom) < 0.2f) (if (denom >= 0f) 6f else -6f) else (a / denom + c).coerceIn(-8f, 8f)
        }
        else -> evaluateMathFunction(true, a, b, c, x)
    }
}

@Composable
fun MathLabScreen(
    mentorConfig: MentorConfig,
    mathState: UiState<String>,
    onOpenMentor: () -> Unit,
    onSolveMath: (topic: String, problem: String) -> Unit,
    launchTarget: LabLaunchTarget? = null,
    onConsumeLaunchTarget: () -> Unit = {},
) {
    val context = LocalContext.current
    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    var searchQuery by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Quadratic f(x)=ax^2+bx+c") }
    var coeffA by remember { mutableFloatStateOf(0.5f) }
    var coeffB by remember { mutableFloatStateOf(0f) }
    var coeffC by remember { mutableFloatStateOf(-1f) }
    var xProbe by remember { mutableFloatStateOf(1.5f) }
    var diceStats by remember { mutableStateOf("Roll virtual dice to inspect empirical probability") }
    var totalRolls by remember { mutableIntStateOf(0) }
    var monteCarloPoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var monteCarloInside by remember { mutableIntStateOf(0) }
    var monteCarloTotal by remember { mutableIntStateOf(0) }

    var mathTopic by remember { mutableStateOf("Calculus") }
    var problemInput by remember { mutableStateOf("Find the derivative and critical points of f(x) = x^3 - 6x^2 + 9x + 2") }

    val plotModes = remember {
        listOf(
            "Quadratic f(x)=ax^2+bx+c",
            "Sine Wave f(x)=a*sin(bx)+c",
            "Cubic Polynomial",
            "Exponential Growth/Decay",
            "Gaussian Bell Curve",
            "Logistic Growth & Chaos",
            "Fourier Square Wave",
            "Reciprocal Hyperbola",
        )
    }
    val solverTopics = remember {
        listOf(
            "Algebra",
            "Calculus",
            "Trigonometry",
            "Linear Algebra",
            "Probability",
            "Differential Eq",
            "Number Theory & Primes",
            "Complex Analysis",
            "Fourier & Signals",
            "Topology & Fractals",
            "Game Theory",
        )
    }
    val presets = remember {
        listOf(
            MathPracticalPreset(
                "preset_quad",
                "Quadratic Roots & Vertex",
                "Algebra",
                "Find the roots, vertex and discriminant of f(x) = 2x^2 - 7x + 3",
                "Quadratic f(x)=ax^2+bx+c",
            ),
            MathPracticalPreset(
                "preset_sine",
                "Sine Wave Amplitude & Period",
                "Trigonometry",
                "Determine amplitude, period and phase shift of f(x) = 2*sin(-2x) + 1",
                "Sine Wave f(x)=a*sin(bx)+c",
            ),
            MathPracticalPreset(
                "preset_calc",
                "Derivative Critical Points",
                "Calculus",
                "Find the derivative and critical points of f(x) = x^3 - 6x^2 + 9x + 2",
                "Cubic Polynomial",
            ),
            MathPracticalPreset(
                "preset_linalg",
                "3x3 Matrix Determinant & Inverse",
                "Linear Algebra",
                "Compute the determinant and eigenvalues of [[2, 1], [1, 2]] step by step",
            ),
            MathPracticalPreset(
                "preset_prob",
                "Dice & Bayes Probability",
                "Probability",
                "Two fair dice are rolled. Find the probability that the sum is at least 9.",
            ),
            MathPracticalPreset(
                "preset_diffeq",
                "First-Order Differential Eq",
                "Differential Eq",
                "Solve the linear ODE dy/dx + 2y = e^(-x) with y(0) = 1",
                "Exponential Growth/Decay",
            ),
            MathPracticalPreset(
                "preset_fourier",
                "Fourier Square-Wave Harmonics",
                "Fourier & Signals",
                "Derive the Fourier sine series expansion of a 2*pi-periodic square wave and Gibbs phenomenon.",
                "Fourier Square Wave",
            ),
            MathPracticalPreset(
                "preset_gauss",
                "Gauss Normal & Monte Carlo Pi",
                "Probability",
                "Derive the variance sigma^2 of the Gaussian integral and prove why Monte Carlo darts converge to pi/4.",
                "Gaussian Bell Curve",
            ),
            MathPracticalPreset(
                "preset_chaos",
                "May-Feigenbaum Logistic Chaos",
                "Calculus",
                "Analyze fixed points and bifurcation cascade of x_(n+1) = r * x_n * (1 - x_n).",
                "Logistic Growth & Chaos",
            ),
            MathPracticalPreset(
                "preset_euler",
                "Euler Identity & Riemann Zeta",
                "Number Theory & Primes",
                "Connect Euler's product formula over prime numbers with the Basel sum pi^2/6.",
            ),
        )
    }

    LaunchedEffect(launchTarget) {
        if (launchTarget != null && launchTarget.route == "math_lab") {
            val key = launchTarget.presetKey.trim()
            if (key.isNotBlank()) {
                when {
                    key.startsWith("CUSTOM:", ignoreCase = true) -> {
                        val customTopic = key.removePrefix("CUSTOM:").trim()
                        mathTopic = "Open Mathematical Investigation"
                        problemInput = "Derive, prove, and illustrate step-by-step with historical origin and numerical verification: $customTopic"
                        onSolveMath(mathTopic, problemInput)
                    }
                    plotModes.contains(key) -> mode = key
                    solverTopics.contains(key) -> {
                        mathTopic = key
                        presets.find { it.topic == key }?.let { problemInput = it.sampleProblem }
                    }
                }
            }
            onConsumeLaunchTarget()
        }
    }

    val q = searchQuery.trim()
    val filteredModes = remember(q, plotModes) {
        if (q.isBlank()) plotModes else plotModes.filter { it.contains(q, true) }
    }
    val filteredTopics = remember(q, solverTopics) {
        if (q.isBlank()) solverTopics else solverTopics.filter { it.contains(q, true) }
    }
    val filteredPresets = remember(q, presets) {
        if (q.isBlank()) presets else presets.filter {
            it.label.contains(q, true) || it.topic.contains(q, true) || it.sampleProblem.contains(q, true)
        }
    }

    val axisColor = MaterialTheme.colorScheme.outline
    val curveColor = MaterialTheme.colorScheme.secondary
    val tangentColor = MaterialTheme.colorScheme.tertiary
    val probeY = evaluateUniversalMathCurve(mode, coeffA, coeffB, coeffC, xProbe)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("math_lab_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ActiveMentorBanner(
                mentorConfig = mentorConfig,
                contextLabel = "Mathematics Lab Coach",
                onOpenMentorStudio = onOpenMentor,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("AI Mathematics Laboratory", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search any theorem, curve, or math topic in history...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear math search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("math_lab_search_input"),
            )
            if (filteredPresets.isNotEmpty() || q.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (q.isNotBlank()) {
                        item {
                            AssistChip(
                                onClick = {
                                    problemInput = "Explore and solve step-by-step: $q"
                                    onSolveMath("Open Investigation", problemInput)
                                },
                                label = { Text("Explore \"$q\" with AI Math") },
                            )
                        }
                    }
                    items(filteredPresets, key = { it.id }) { preset ->
                        AssistChip(
                            onClick = {
                                mathTopic = preset.topic
                                problemInput = preset.sampleProblem
                                preset.graphMode?.let { mode = it }
                            },
                            label = { Text("${preset.topic}: ${preset.label}") },
                        )
                    }
                }
            }
            if (filteredModes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("math_curve_row"),
                ) {
                    items(filteredModes) { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m) },
                            modifier = Modifier.testTag("math_curve_chip_$m"),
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
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Multi-Family Function & Derivative Plotter", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small),
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val scaleX = size.width / 10f
                        val scaleY = size.height / 10f

                        drawLine(axisColor, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 2f)
                        drawLine(axisColor, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 2f)

                        val path = Path()
                        val samples = 120
                        for (i in 0..samples) {
                            val x = -5f + (10f * i / samples)
                            val y = evaluateUniversalMathCurve(mode, coeffA, coeffB, coeffC, x)
                            val px = cx + x * scaleX
                            val py = cy - y * scaleY
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(path, color = curveColor, style = Stroke(width = 5f))

                        val pyProbe = cy - probeY * scaleY
                        drawCircle(tangentColor, radius = 9f, center = Offset(cx + xProbe * scaleX, pyProbe))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "a = ${String.format(Locale.US, "%.2f", coeffA)}, b = ${String.format(Locale.US, "%.2f", coeffB)}, c = ${String.format(Locale.US, "%.2f", coeffC)}",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Slider(value = coeffA, onValueChange = { coeffA = it }, valueRange = -2f..2f)
                    Slider(value = coeffB, onValueChange = { coeffB = it }, valueRange = -3f..3f)
                    Slider(value = coeffC, onValueChange = { coeffC = it }, valueRange = -3f..3f)
                    Text(
                        "Probe x = ${String.format(Locale.US, "%.2f", xProbe)} -> f(x) = ${String.format(Locale.US, "%.2f", probeY)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Slider(value = xProbe, onValueChange = { xProbe = it }, valueRange = -4f..4f)
                }
            }
        }

        if (q.isBlank() || "probability statistics dice trials monte carlo pi".contains(q, true)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Probability, Monte Carlo Pi & Statistics Lab", style = MaterialTheme.typography.titleMedium)
                        Text(diceStats, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        OutlinedButton(
                            onClick = {
                                val batch = 100
                                val counts = IntArray(6)
                                repeat(batch) { counts[Random.nextInt(6)]++ }
                                totalRolls += batch
                                diceStats = "Batch $batch (Total $totalRolls): " +
                                    counts.mapIndexed { idx, c -> "${idx + 1}:$c%" }.joinToString("  ")
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simulate 100 Fair Dice Trials")
                        }
                        if (monteCarloTotal > 0) {
                            val piEst = 4.0 * monteCarloInside / monteCarloTotal
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small),
                            ) {
                                val boxSize = minOf(size.width, size.height) - 16f
                                val left = (size.width - boxSize) / 2f
                                val top = 8f
                                drawRect(axisColor, topLeft = Offset(left, top), size = Size(boxSize, boxSize), style = Stroke(width = 2f))
                                drawArc(
                                    color = curveColor,
                                    startAngle = 270f,
                                    sweepAngle = 90f,
                                    useCenter = false,
                                    topLeft = Offset(left - boxSize, top),
                                    size = Size(boxSize * 2f, boxSize * 2f),
                                    style = Stroke(width = 3f),
                                )
                                monteCarloPoints.takeLast(300).forEach { (px, py) ->
                                    val inside = (px * px + py * py) <= 1f
                                    drawCircle(
                                        color = if (inside) curveColor else tangentColor,
                                        radius = 3.5f,
                                        center = Offset(left + px * boxSize, top + (1f - py) * boxSize),
                                    )
                                }
                            }
                            Text(
                                "Monte Carlo Pi Estimate ($monteCarloInside/$monteCarloTotal inside): π ≈ ${String.format(Locale.US, "%.4f", piEst)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val newPts = List(200) { Random.nextFloat() to Random.nextFloat() }
                                val insideBatch = newPts.count { (px, py) -> px * px + py * py <= 1f }
                                monteCarloPoints = (monteCarloPoints + newPts).takeLast(600)
                                monteCarloInside += insideBatch
                                monteCarloTotal += newPts.size
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("monte_carlo_pi_button"),
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Throw 200 Monte Carlo Pi Darts")
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Unlimited Proof, Theorem & Step-by-Step AI Solver", style = MaterialTheme.typography.titleMedium)
                    val topicsToShow = filteredTopics.ifEmpty { solverTopics }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(topicsToShow) { t ->
                            FilterChip(selected = mathTopic == t, onClick = { mathTopic = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(
                        value = problemInput,
                        onValueChange = { problemInput = it },
                        label = { Text("Enter ANY Equation, Theorem, Proof or Math Practical") },
                        modifier = Modifier.fillMaxWidth().testTag("math_problem_input"),
                    )
                    Button(
                        onClick = { onSolveMath(mathTopic, problemInput) },
                        enabled = problemInput.isNotBlank() && mathState !is UiState.Loading,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("solve_math_button"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Solve Step-by-Step")
                    }
                }
            }
        }

        item {
            val activeText = when (mathState) {
                is UiState.Streaming -> mathState.partialText
                is UiState.Success -> mathState.data
                else -> null
            }
            when (mathState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(mathState.message, color = MaterialTheme.colorScheme.error)
                else -> if (!activeText.isNullOrBlank()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Mentor Explanation (${mentorConfig.languageCode})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                Row {
                                    IconButton(onClick = {
                                        voiceController.speak(
                                            text = activeText,
                                            languageTag = mentorConfig.languageCode ?: "en-IN",
                                            speed = mentorConfig.voiceSpeed.toFloat(),
                                            pitch = mentorConfig.voicePitch.toFloat(),
                                        )
                                    }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read math solution aloud")
                                    }
                                    IconButton(onClick = { voiceController.stopSpeaking() }) {
                                        Icon(Icons.Default.Stop, contentDescription = "Stop voice")
                                    }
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
