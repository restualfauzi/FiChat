package com.visentastudio.fichat.ui.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant

private sealed interface MarkdownBlock {
    data class TextBlock(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
}

private fun splitMarkdownBlocks(raw: String): List<MarkdownBlock> {
    val result = mutableListOf<MarkdownBlock>()
    val lines = raw.replace("\r\n", "\n").split("\n")
    val textBuffer = StringBuilder()
    val codeBuffer = StringBuilder()
    var inCodeBlock = false
    var codeLang = ""

    fun flushText() {
        val content = textBuffer.toString().trimEnd()
        if (content.isNotBlank()) {
            result.add(MarkdownBlock.TextBlock(content))
        }
        textBuffer.clear()
    }

    for (line in lines) {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCodeBlock) {
                flushText()
                inCodeBlock = true
                codeLang = trimmed.removePrefix("```").trim()
                codeBuffer.clear()
            } else {
                result.add(MarkdownBlock.CodeBlock(codeLang, codeBuffer.toString().trimEnd()))
                codeBuffer.clear()
                inCodeBlock = false
                codeLang = ""
            }
        } else if (inCodeBlock) {
            if (codeBuffer.isNotEmpty()) codeBuffer.append("\n")
            codeBuffer.append(line)
        } else {
            if (textBuffer.isNotEmpty()) textBuffer.append("\n")
            textBuffer.append(line)
        }
    }

    if (inCodeBlock && codeBuffer.isNotEmpty()) {
        result.add(MarkdownBlock.CodeBlock(codeLang, codeBuffer.toString().trimEnd()))
    } else {
        flushText()
    }
    return result
}

internal fun buildMarkdownAnnotatedString(
    raw: String,
    primaryColor: Color,
    codeBgColor: Color
): AnnotatedString {
    val lines = raw.split("\n")
    return buildAnnotatedString {
        lines.forEachIndexed { lineIdx, originalLine ->
            if (lineIdx > 0) append("\n")
            val trimmed = originalLine.trimStart()
            when {
                trimmed.startsWith("### ") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = primaryColor)) {
                        appendInlineMarkdown(trimmed.removePrefix("### "), codeBgColor)
                    }
                }
                trimmed.startsWith("## ") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 16.5.sp, color = primaryColor)) {
                        appendInlineMarkdown(trimmed.removePrefix("## "), codeBgColor)
                    }
                }
                trimmed.startsWith("# ") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 17.5.sp, color = primaryColor)) {
                        appendInlineMarkdown(trimmed.removePrefix("# "), codeBgColor)
                    }
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    val indent = if (originalLine.length - trimmed.length >= 2) "    " else "  "
                    append("$indent• ")
                    appendInlineMarkdown(trimmed.substring(2), codeBgColor)
                }
                else -> {
                    val numberedMatch = Regex("^(\\d+\\.)\\s+(.*)$").find(trimmed)
                    if (numberedMatch != null) {
                        val numberPrefix = numberedMatch.groupValues[1]
                        val body = numberedMatch.groupValues[2]
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = primaryColor)) {
                            append("$numberPrefix ")
                        }
                        appendInlineMarkdown(body, codeBgColor)
                    } else {
                        appendInlineMarkdown(originalLine, codeBgColor)
                    }
                }
            }
        }
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    text: String,
    codeBgColor: Color
) {
    var i = 0
    val len = text.length
    while (i < len) {
        // Inline code: `code`
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i + 1) {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.5.sp,
                        background = codeBgColor
                    )
                ) {
                    append(" ${text.substring(i + 1, end)} ")
                }
                i = end + 1
                continue
            }
        }
        // Bold: **text**
        if (i + 1 < len && text[i] == '*' && text[i + 1] == '*') {
            val end = text.indexOf("**", i + 2)
            if (end > i + 2) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(text.substring(i + 2, end))
                }
                i = end + 2
                continue
            }
        }
        // Italic: *text* (avoid stray spaces right after *)
        if (text[i] == '*' && (i + 1 < len && text[i + 1] != ' ' && text[i + 1] != '*')) {
            val end = text.indexOf('*', i + 1)
            if (end > i + 1 && text[end - 1] != ' ') {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(text.substring(i + 1, end))
                }
                i = end + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}

@Composable
fun OfflineAiMarkdownText(
    text: String,
    copyLabel: String,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = FiPrimary
    val codeBgColor = FiSurfaceVariant.copy(alpha = 0.72f)
    val blocks = remember(text) { splitMarkdownBlocks(text) }

    SelectionContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            blocks.forEach { block ->
                when (block) {
                    is MarkdownBlock.TextBlock -> {
                        val styled = remember(block.text, primaryColor, codeBgColor) {
                            buildMarkdownAnnotatedString(block.text, primaryColor, codeBgColor)
                        }
                        Text(
                            text = styled,
                            color = primaryColor,
                            fontSize = 15.sp,
                            lineHeight = 23.sp
                        )
                    }
                    is MarkdownBlock.CodeBlock -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = FiSurface,
                            border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.7f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = block.language.ifBlank { "code" },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FiSecondaryText
                                    )
                                    IconButton(onClick = { onCopyCode(block.code) }) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = copyLabel,
                                            tint = FiSecondaryText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = block.code,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = primaryColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
