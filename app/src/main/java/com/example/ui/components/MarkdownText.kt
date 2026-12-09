package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GeneratedFileAttachment
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoxszAmber
import com.example.ui.theme.NoxszEmerald
import kotlinx.coroutines.delay

private sealed interface MarkdownBlock {
    data class Prose(val text: String) : MarkdownBlock
    data class Code(val language: String, val code: String) : MarkdownBlock
}

@Composable
fun MarkdownMessageContent(
    text: String,
    modifier: Modifier = Modifier,
    onSaveCodeAsFile: ((GeneratedFileAttachment) -> Unit)? = null
) {
    val blocks = remember(text) { parseMarkdownBlocks(text) }

    SelectionContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            blocks.forEach { block ->
                when (block) {
                    is MarkdownBlock.Prose -> ProseBlock(block.text)
                    is MarkdownBlock.Code -> CodeBlockCard(
                        language = block.language,
                        code = block.code,
                        onSaveAsFile = onSaveCodeAsFile
                    )
                }
            }
        }
    }
}

@Composable
private fun ProseBlock(text: String) {
    val lines = remember(text) { text.lines() }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        lines.forEach { rawLine ->
            val trimmed = rawLine.trim()
            when {
                trimmed.isEmpty() -> Spacer(modifier = Modifier.height(2.dp))
                trimmed.startsWith("### ") -> Text(
                    text = formatInlineMarkdown(trimmed.removePrefix("### ").trim()),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                trimmed.startsWith("## ") -> Text(
                    text = formatInlineMarkdown(trimmed.removePrefix("## ").trim()),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                trimmed.startsWith("# ") -> Text(
                    text = formatInlineMarkdown(trimmed.removePrefix("# ").trim()),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = formatInlineMarkdown(trimmed.drop(2).trim()),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                else -> Text(
                    text = formatInlineMarkdown(rawLine),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onSaveAsFile: ((GeneratedFileAttachment) -> Unit)?
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    val displayLang = language.ifBlank { "código" }.uppercase()
    val ext = when (language.lowercase()) {
        "lua", "luau" -> "luau"
        "kotlin", "kt" -> "kt"
        "python", "py" -> "py"
        "javascript", "js" -> "js"
        "typescript", "ts" -> "ts"
        "json" -> "json"
        "html" -> "html"
        "css" -> "css"
        "xml" -> "xml"
        else -> "txt"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = displayLang,
                style = MaterialTheme.typography.labelSmall,
                color = if (ext == "luau") NoxszAmber else MaterialTheme.colorScheme.primary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onSaveAsFile != null) {
                    IconButton(
                        onClick = {
                            onSaveAsFile(
                                GeneratedFileAttachment(
                                    fileName = "noxsz_script.$ext",
                                    extension = ext,
                                    content = code
                                )
                            )
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("save_code_block_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Guardar código como archivo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("copy_code_block_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = "Copiar código",
                            tint = if (copied) NoxszEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (copied) "Copiado" else "Copiar",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (copied) NoxszEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Text(
            text = code,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        )
    }
}

private fun parseMarkdownBlocks(text: String): List<MarkdownBlock> {
    if (!text.contains("```")) {
        return listOf(MarkdownBlock.Prose(text))
    }
    val result = mutableListOf<MarkdownBlock>()
    val lines = text.lines()
    val proseBuffer = StringBuilder()
    val codeBuffer = StringBuilder()
    var inCode = false
    var currentLang = ""

    for (line in lines) {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCode) {
                if (proseBuffer.isNotBlank()) {
                    result.add(MarkdownBlock.Prose(proseBuffer.toString().trimEnd()))
                    proseBuffer.clear()
                }
                currentLang = trimmed.removePrefix("```").trim()
                inCode = true
            } else {
                result.add(MarkdownBlock.Code(currentLang, codeBuffer.toString().trimEnd()))
                codeBuffer.clear()
                currentLang = ""
                inCode = false
            }
        } else if (inCode) {
            if (codeBuffer.isNotEmpty()) codeBuffer.append('\n')
            codeBuffer.append(line)
        } else {
            if (proseBuffer.isNotEmpty()) proseBuffer.append('\n')
            proseBuffer.append(line)
        }
    }

    if (inCode && codeBuffer.isNotEmpty()) {
        result.add(MarkdownBlock.Code(currentLang, codeBuffer.toString().trimEnd()))
    } else if (proseBuffer.isNotEmpty()) {
        result.add(MarkdownBlock.Prose(proseBuffer.toString().trimEnd()))
    }

    return result
}

@Composable
private fun formatInlineMarkdown(input: String): AnnotatedString {
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val primaryColor = MaterialTheme.colorScheme.primary
    return buildAnnotatedString {
        var i = 0
        while (i < input.length) {
            when {
                input.startsWith("**", i) -> {
                    val end = input.indexOf("**", i + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(input.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append(input[i])
                        i++
                    }
                }
                input[i] == '`' -> {
                    val end = input.indexOf('`', i + 1)
                    if (end != -1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                background = codeBg,
                                color = primaryColor,
                                fontSize = 13.sp
                            )
                        ) {
                            append(" ${input.substring(i + 1, end)} ")
                        }
                        i = end + 1
                    } else {
                        append(input[i])
                        i++
                    }
                }
                input[i] == '*' && !input.startsWith("**", i) -> {
                    val end = input.indexOf('*', i + 1)
                    if (end != -1 && end > i + 1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(input.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append(input[i])
                        i++
                    }
                }
                else -> {
                    append(input[i])
                    i++
                }
            }
        }
    }
}
