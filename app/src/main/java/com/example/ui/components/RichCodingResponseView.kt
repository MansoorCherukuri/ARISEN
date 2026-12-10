package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CodeSyntaxEngine
import com.example.ui.theme.JetBrainsMonoFontFamily

private sealed class ResponseBlock {
    data class Heading(val text: String) : ResponseBlock()
    data class CodeFence(val language: String, val code: String, val isTerminalOutput: Boolean) : ResponseBlock()
    data class NumberedStep(val number: String, val body: String) : ResponseBlock()
    data class BulletLine(val body: String) : ResponseBlock()
    data class Paragraph(val text: String) : ResponseBlock()
}

@Composable
fun RichCodingResponseView(
    markdownText: String,
    defaultLanguage: String = "Python",
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val blocks = remember(markdownText) { parseStructuredBlocks(markdownText) }
    var currentSectionKind by remember(markdownText) { mutableStateOf("GENERAL") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is ResponseBlock.Heading -> {
                    val lower = block.text.lowercase()
                    currentSectionKind = when {
                        lower.contains("output") || lower.contains("result") -> "OUTPUT"
                        lower.contains("error") || lower.contains("bug") || lower.contains("fix") -> "ERROR"
                        lower.contains("summary") || lower.contains("takeaway") || lower.contains("remember") -> "SUMMARY"
                        lower.contains("analogy") || lower.contains("word") || lower.contains("practice") -> "TIP"
                        else -> "GENERAL"
                    }
                    SectionHeadingRow(title = block.text, kind = currentSectionKind)
                }

                is ResponseBlock.CodeFence -> {
                    if (block.isTerminalOutput) {
                        TerminalOutputBox(outputText = block.code)
                    } else {
                        SyntaxHighlightedCodeBox(
                            code = block.code,
                            language = block.language.ifBlank { defaultLanguage },
                            isDark = isDark,
                        )
                    }
                }

                is ResponseBlock.NumberedStep -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = block.number,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatInlineMarkdown(block.body, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.surfaceVariant),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is ResponseBlock.BulletLine -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatInlineMarkdown(block.body, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.surfaceVariant),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is ResponseBlock.Paragraph -> {
                    val textColor = when (currentSectionKind) {
                        "ERROR" -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    if (currentSectionKind == "OUTPUT" && !block.text.contains(" ")) {
                        TerminalOutputBox(outputText = block.text)
                    } else {
                        val containerBg = when (currentSectionKind) {
                            "SUMMARY", "TIP" -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f)
                            "ERROR" -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        }
                        if (containerBg != Color.Transparent) {
                            Surface(
                                color = containerBg,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = formatInlineMarkdown(block.text, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.surfaceVariant),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = textColor,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        } else {
                            Text(
                                text = formatInlineMarkdown(block.text, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.surfaceVariant),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeadingRow(title: String, kind: String) {
    val accent = when (kind) {
        "OUTPUT" -> MaterialTheme.colorScheme.secondary
        "ERROR" -> MaterialTheme.colorScheme.error
        "SUMMARY" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val icon = when (kind) {
        "OUTPUT" -> Icons.Default.Terminal
        "ERROR" -> Icons.Default.BugReport
        "TIP", "SUMMARY" -> Icons.Default.Lightbulb
        else -> Icons.Default.Code
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

@Composable
fun SyntaxHighlightedCodeBox(
    code: String,
    language: String,
    isDark: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var copied by remember(code) { mutableStateOf(false) }
    val lines = remember(code) { code.replace("\r\n", "\n").lines() }
    val highlighted = remember(code, language, isDark) {
        CodeSyntaxEngine.highlightCode(code, language = language, isDark = isDark)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1020)),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), MaterialTheme.shapes.small),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF131B30))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = language.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("ARISEN Code", code))
                        copied = true
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = "Copy code snippet",
                        tint = if (copied) Color(0xFF34D399) else Color(0xFF94A3B8),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp),
            ) {
                Column(modifier = Modifier.padding(end = 10.dp)) {
                    lines.forEachIndexed { idx, _ ->
                        Text(
                            text = (idx + 1).toString().padStart(2, '0'),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = Color(0xFF64748B),
                        )
                    }
                }
                Text(
                    text = highlighted,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }
        }
    }
}

@Composable
fun TerminalOutputBox(
    outputText: String,
    title: String = "Execution Output",
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF07151A)),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.6f), MaterialTheme.shapes.small)
            .testTag("terminal_output_box"),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = null,
                    tint = Color(0xFF34D399),
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF34D399),
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = outputText.ifBlank { "(No output printed)" },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = Color(0xFFECFDF5),
            )
        }
    }
}

private fun parseStructuredBlocks(raw: String): List<ResponseBlock> {
    val lines = raw.replace("\r\n", "\n").lines()
    val result = mutableListOf<ResponseBlock>()
    var i = 0
    val paragraphBuf = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuf.isNotEmpty()) {
            result.add(ResponseBlock.Paragraph(paragraphBuf.joinToString("\n")))
            paragraphBuf.clear()
        }
    }

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // Code fence start
        if (trimmed.startsWith("```")) {
            flushParagraph()
            val fenceTag = trimmed.removePrefix("```").trim()
            val codeBuf = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeBuf.add(lines[i])
                i++
            }
            if (i < lines.size && lines[i].trim().startsWith("```")) i++
            val isTerm = fenceTag.lowercase() in setOf("output", "terminal", "console", "stdout")
            result.add(ResponseBlock.CodeFence(fenceTag, codeBuf.joinToString("\n"), isTerm))
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            i++
            continue
        }

        // Markdown Heading (#, ##, ###)
        val headingMatch = Regex("""^#{1,4}\s+(.+)$""").find(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            result.add(ResponseBlock.Heading(headingMatch.groupValues[1].trim().trimEnd(':')))
            i++
            continue
        }

        // Bold standalone heading line like **Expected Output:**
        val boldHeading = Regex("""^\*\*([^*]+)\*\*:?$""").find(trimmed)
        if (boldHeading != null && trimmed.length < 70) {
            flushParagraph()
            result.add(ResponseBlock.Heading(boldHeading.groupValues[1].trim().trimEnd(':')))
            i++
            continue
        }

        // Numbered list item: 1. Foo
        val numMatch = Regex("""^(\d{1,2})[.)]\s+(.+)$""").find(trimmed)
        if (numMatch != null) {
            flushParagraph()
            result.add(ResponseBlock.NumberedStep(numMatch.groupValues[1], numMatch.groupValues[2]))
            i++
            continue
        }

        // Bullet item: - Foo or * Foo
        if ((trimmed.startsWith("- ") || trimmed.startsWith("* ")) && trimmed.length > 2) {
            flushParagraph()
            result.add(ResponseBlock.BulletLine(trimmed.drop(2).trim()))
            i++
            continue
        }

        paragraphBuf.add(trimmed)
        i++
    }
    flushParagraph()
    return result
}

private fun formatInlineMarkdown(
    text: String,
    codeAccent: Color,
    codeBg: Color,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        if (text.startsWith("**", i)) {
            val end = text.indexOf("**", i + 2)
            if (end > i + 2) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(text.substring(i + 2, end))
                }
                i = end + 2
                continue
            }
        }
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i + 1) {
                withStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = codeAccent,
                        background = codeBg.copy(alpha = 0.55f),
                    ),
                ) {
                    append(" ${text.substring(i + 1, end)} ")
                }
                i = end + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}
