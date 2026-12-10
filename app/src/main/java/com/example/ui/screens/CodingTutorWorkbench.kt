package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CodeSyntaxEngine
import com.example.core.CodeToken
import com.example.core.CodeTokenRole
import com.example.core.CodeTraceResult
import com.example.core.CodingPracticeExercise
import com.example.core.PredictionFeedback
import com.example.core.PredictionMatchKind
import com.example.core.TokenExplanation
import com.example.ui.components.SyntaxHighlightedCodeBox
import com.example.ui.components.TerminalOutputBox
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
internal fun SyntaxLegendBar() {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val legendItems = listOf(
        CodeTokenRole.KEYWORD to "Keyword",
        CodeTokenRole.FUNCTION to "Function",
        CodeTokenRole.VARIABLE to "Variable",
        CodeTokenRole.STRING to "String",
        CodeTokenRole.NUMBER to "Number",
        CodeTokenRole.OPERATOR to "Operator",
        CodeTokenRole.COMMENT to "Comment",
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("coding_syntax_legend"),
    ) {
        items(legendItems) { (role, label) ->
            val dotColor = CodeSyntaxEngine.roleColor(role, isDark)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                Spacer(modifier = Modifier.width(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun editorFileNameFor(language: String): String = when (language.lowercase()) {
    "python" -> "main.py"
    "kotlin" -> "Main.kt"
    "java" -> "Main.java"
    "c" -> "main.c"
    "c++" -> "main.cpp"
    "javascript" -> "index.js"
    "typescript" -> "index.ts"
    "sql" -> "query.sql"
    "html/css" -> "index.html"
    "dart" -> "main.dart"
    "go" -> "main.go"
    "rust" -> "main.rs"
    else -> "code.txt"
}

@Composable
internal fun IdeCodeEditorWorkspace(
    codeInput: String,
    selectedLanguage: String,
    selectedMode: String,
    availableModes: List<String>,
    inspectMode: Boolean,
    showLegend: Boolean,
    activeTraceLine: Int?,
    selectedTokenExplanation: TokenExplanation?,
    onCodeChange: (String) -> Unit,
    onToggleInspectMode: (Boolean) -> Unit,
    onToggleLegend: () -> Unit,
    onSelectMode: (String) -> Unit,
    onFormatCode: () -> Unit,
    onLoadSample: () -> Unit,
    onLoadBugDrill: () -> Unit,
    onSelectToken: (CodeToken) -> Unit,
    onDismissToken: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lines = remember(codeInput) { codeInput.replace("\r\n", "\n").lines().ifEmpty { listOf("") } }
    val tokens = remember(codeInput, selectedLanguage) { CodeSyntaxEngine.tokenize(codeInput, selectedLanguage) }
    val visualTransform = remember(selectedLanguage, isDark) {
        CodeSyntaxEngine.createSyntaxVisualTransformation(selectedLanguage, isDark)
    }
    var showOverflowMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF090D18)),
    ) {
        // Slim VS Code-style Editor File Tab & Quick Tools Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E1424))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    color = Color(0xFF090D18),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.border(1.dp, Color(0xFF233050), MaterialTheme.shapes.small),
                ) {
                    Text(
                        text = editorFileNameFor(selectedLanguage),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                FilterChip(
                    selected = !inspectMode,
                    onClick = { onToggleInspectMode(false) },
                    label = { Text("Edit", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("coding_mode_edit_chip"),
                )
                FilterChip(
                    selected = inspectMode,
                    onClick = { onToggleInspectMode(true) },
                    label = { Text("Tap Symbols", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("coding_mode_inspect_chip"),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onFormatCode,
                    modifier = Modifier.size(48.dp).testTag("coding_indent_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = "Format indentation",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = { showOverflowMenu = !showOverflowMenu },
                    modifier = Modifier.size(48.dp).testTag("coding_editor_more_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Editor options",
                        tint = if (showOverflowMenu) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        AnimatedVisibility(visible = showLegend) {
            SyntaxLegendBar()
        }

        // Main Scrollable Code Surface (Largest, Dominant Element)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF090D18)),
        ) {
            if (!inspectMode) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.padding(end = 12.dp)) {
                        lines.forEachIndexed { idx, _ ->
                            val lineNum = idx + 1
                            val isActive = activeTraceLine == lineNum
                            Text(
                                text = lineNum.toString().padStart(2, '0'),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 21.sp,
                                color = if (isActive) MaterialTheme.colorScheme.secondary else Color(0xFF4E5D7E),
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                    BasicTextField(
                        value = codeInput,
                        onValueChange = onCodeChange,
                        visualTransformation = visualTransform,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 21.sp,
                            color = Color(0xFFF1F5F9),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 240.dp)
                            .testTag("coding_editor_input"),
                    )
                }
            } else {
                // Tap-to-Learn Inspector View: scrollable code lines above + pinned quick-tap token pills strip below
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("coding_tap_inspector_view"),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        lines.forEachIndexed { idx, lineText ->
                            val lineNum = idx + 1
                            val isActive = activeTraceLine == lineNum
                            val lineTokens = remember(lineText, selectedLanguage) {
                                CodeSyntaxEngine.tokenize(lineText, selectedLanguage)
                            }
                            val annotatedLine = remember(lineText, selectedLanguage, isDark) {
                                CodeSyntaxEngine.highlightCode(lineText.ifEmpty { " " }, selectedLanguage, isDark = isDark)
                            }
                            var layoutResult by remember(lineText) { mutableStateOf<TextLayoutResult?>(null) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(
                                        if (isActive) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                        else Color.Transparent,
                                    )
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isActive) "▶ ${lineNum.toString().padStart(2, '0')}" else "  ${lineNum.toString().padStart(2, '0')}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 20.sp,
                                    color = if (isActive) MaterialTheme.colorScheme.secondary else Color(0xFF4E5D7E),
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.width(42.dp),
                                )
                                Text(
                                    text = annotatedLine,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    onTextLayout = { layoutResult = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState())
                                        .pointerInput(lineText, lineTokens) {
                                            detectTapGestures { offset ->
                                                val lr = layoutResult ?: return@detectTapGestures
                                                val charOffset = lr.getOffsetForPosition(offset)
                                                val hit = CodeSyntaxEngine.findTokenAtOffset(lineTokens, charOffset)
                                                    ?: lineTokens.firstOrNull()
                                                if (hit != null) {
                                                    onSelectToken(hit.copy(lineNumber = lineNum))
                                                }
                                            }
                                        },
                                )
                            }
                        }
                    }

                    // Pinned quick-tap token bar shown ONLY inside Tap Symbols mode
                    val uniqueExploreTokens = remember(tokens) {
                        tokens.filter { it.role != CodeTokenRole.COMMENT && it.text.isNotBlank() }
                            .distinctBy { it.text }
                            .take(12)
                    }
                    if (uniqueExploreTokens.isNotEmpty()) {
                        HorizontalDivider(color = Color(0xFF1E2942))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0C1222))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("coding_token_pills_row"),
                        ) {
                            items(uniqueExploreTokens) { tok ->
                                val tint = CodeSyntaxEngine.roleColor(tok.role, isDark)
                                Surface(
                                    color = Color(0xFF131B30),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .border(1.dp, tint.copy(alpha = 0.5f), MaterialTheme.shapes.small)
                                        .clickable { onSelectToken(tok) }
                                        .testTag("code_token_pill_${tok.text}"),
                                ) {
                                    Text(
                                        text = tok.text,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = tint,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Anchored Editor Options Menu (no PopupWindow / SurfaceSyncGroup overhead)
            if (showOverflowMenu) {
                Surface(
                    color = Color(0xFF131C33),
                    shape = MaterialTheme.shapes.medium,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 8.dp)
                        .width(230.dp)
                        .heightIn(max = 200.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), MaterialTheme.shapes.medium)
                        .testTag("coding_editor_overflow_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text("Load Clean Sample") },
                            onClick = {
                                showOverflowMenu = false
                                onLoadSample()
                            },
                            modifier = Modifier.testTag("coding_load_sample_button"),
                        )
                        DropdownMenuItem(
                            text = { Text("Load Bug Drill") },
                            onClick = {
                                showOverflowMenu = false
                                onLoadBugDrill()
                            },
                            modifier = Modifier.testTag("coding_load_bug_button"),
                        )
                        DropdownMenuItem(
                            text = { Text(if (showLegend) "Hide Colour Key" else "Show Colour Key") },
                            onClick = {
                                showOverflowMenu = false
                                onToggleLegend()
                            },
                            modifier = Modifier.testTag("coding_legend_toggle_item"),
                        )
                        HorizontalDivider()
                        availableModes.forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Text(if (m == selectedMode) "Mode: $m (Active)" else "Mode: $m")
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onSelectMode(m)
                                },
                            )
                        }
                    }
                }
            }

            // Floating Contextual Token Popover at bottom of editor pane
            selectedTokenExplanation?.let { exp ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131C33)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                        .fillMaxWidth()
                        .heightIn(max = 190.dp)
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
                        .testTag("coding_token_inspector_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${exp.tokenText}  •  ${exp.roleLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = onDismissToken, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close element explanation", modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(exp.simpleMeaning, style = MaterialTheme.typography.bodySmall)
                        Surface(
                            color = Color(0xFF090D18),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = exp.example,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.5.sp,
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PredictOutputCard(
    predictionText: String,
    feedback: PredictionFeedback?,
    onPredictionChange: (String) -> Unit,
    onCheckPrediction: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Predict the Output", style = MaterialTheme.typography.titleSmall)
            }
            OutlinedTextField(
                value = predictionText,
                onValueChange = onPredictionChange,
                label = { Text("What do you think will appear on screen?") },
                minLines = 1,
                maxLines = 2,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth().testTag("coding_predict_input"),
            )
            OutlinedButton(
                onClick = onCheckPrediction,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("coding_check_prediction_button"),
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Check My Prediction")
            }

            feedback?.let { fb ->
                val bg = when (fb.kind) {
                    PredictionMatchKind.EXACT_MATCH -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    PredictionMatchKind.CLOSE_MATCH -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                }
                Surface(
                    color = bg,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("coding_prediction_feedback"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(fb.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(fb.explanation, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
internal fun InteractiveTraceAndResultsCard(
    traceResult: CodeTraceResult,
    currentStepIndex: Int,
    isAutoPlaying: Boolean,
    selectedLanguage: String,
    onStepChange: (Int) -> Unit,
    onToggleAutoPlay: () -> Unit,
    onAskKaelAboutError: (String) -> Unit,
) {
    val steps = traceResult.steps
    val safeIdx = if (steps.isEmpty()) 0 else currentStepIndex.coerceIn(0, steps.lastIndex)
    val currentStep = steps.getOrNull(safeIdx)
    val outputSoFar = remember(traceResult, safeIdx) {
        if (steps.isEmpty()) traceResult.finalOutputLines
        else steps.take(safeIdx + 1).mapNotNull { it.emittedOutputLine }
    }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("coding_trace_studio_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Visual Step Debugger", style = MaterialTheme.typography.titleSmall)
            if (steps.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = "Step ${safeIdx + 1}/${steps.size} • Line ${currentStep?.lineNumber ?: 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp).testTag("coding_step_badge"),
                    )
                }
            }
        }

        if (steps.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = { onStepChange(0) },
                    enabled = safeIdx > 0,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("coding_trace_reset_button"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset trace", modifier = Modifier.size(16.dp))
                }
                OutlinedButton(
                    onClick = { onStepChange((safeIdx - 1).coerceAtLeast(0)) },
                    enabled = safeIdx > 0,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("coding_trace_prev_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Prev")
                }
                Button(
                    onClick = onToggleAutoPlay,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("coding_trace_play_button"),
                ) {
                    Icon(
                        imageVector = if (isAutoPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isAutoPlaying) "Pause" else "Play")
                }
                OutlinedButton(
                    onClick = { onStepChange((safeIdx + 1).coerceAtMost(steps.lastIndex)) },
                    enabled = safeIdx < steps.lastIndex,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("coding_trace_next_button"),
                ) {
                    Text("Next")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        currentStep?.let { step ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (step.isError) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth().testTag("coding_active_step_explanation"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Line ${step.lineNumber}: ${step.sourceLine}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(step.explanation, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (step.variablesAfter.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(10.dp)
                        .testTag("coding_variables_table"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Live Variable Watch", style = MaterialTheme.typography.labelLarge)
                    }
                    step.variablesAfter.forEach { (varName, afterVal) ->
                        val beforeVal = step.variablesBefore[varName]
                        val changed = varName in step.changedKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    if (changed) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    else Color.Transparent,
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = varName,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (changed && beforeVal != null) "$beforeVal -> $afterVal (updated)"
                                else if (changed) "$afterVal (new)"
                                else afterVal,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.5.sp,
                                color = if (changed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        TerminalOutputBox(
            title = if (steps.size > 1 && safeIdx < steps.lastIndex) "Output (Step ${safeIdx + 1})" else "Output",
            outputText = outputSoFar.joinToString("\n"),
        )

        traceResult.error?.let { err ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth().testTag("coding_error_guide_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Line ${err.lineNumber}: ${err.errorTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    Text(err.plainExplanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    Text("How to fix: ${err.howToFix}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                    SyntaxHighlightedCodeBox(code = err.exampleFix, language = selectedLanguage, isDark = true)
                    TextButton(onClick = { onAskKaelAboutError("Explain gently how to fix this error on line ${err.lineNumber}: ${err.errorTitle}") }) {
                        Text("Ask Mentor Step by Step", color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BeginnerPracticeExercisesSection(
    exercises: List<CodingPracticeExercise>,
    onLoadExercise: (CodingPracticeExercise) -> Unit,
) {
    if (exercises.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Beginner Practice Exercises", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(exercises, key = { it.id }) { ex ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .width(250.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                        .testTag("coding_practice_card_${ex.id}"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(ex.title, style = MaterialTheme.typography.titleSmall)
                        Text(ex.instruction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        OutlinedButton(
                            onClick = { onLoadExercise(ex) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("coding_load_exercise_${ex.id}"),
                        ) {
                            Text("Load Into Editor")
                        }
                    }
                }
            }
        }
    }
}
