package dev.vitecraft.ide.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

class CodeSyntaxTransformation(private val extension: String) : VisualTransformation {

    private val keywordColor = Color(0xFFC084FC)   // Violet
    private val stringColor = Color(0xFF34D399)    // Emerald
    private val tagColor = Color(0xFF00E5FF)       // Electric Cyan
    private val numberColor = Color(0xFFFB923C)    // Amber
    private val commentColor = Color(0xFF6B7280)   // Muted Slate
    private val propColor = Color(0xFF60A5FA)      // Sky Blue

    private val jsKeywords = Regex(
        "\b(import|export|default|from|const|let|var|function|return|if|else|for|while|switch|case|break|async|await|try|catch|new|class|extends|interface|type|true|false|null|undefined)\b"
    )
    private val stringRegex = Regex("("([^"\\]|\\.)*"|'([^'\\]|\\.)*'|`([^`\\]|\\.)*`)")
    private val commentRegex = Regex("(//[^\n]*|/\*[\s\S]*?\*/)")
    private val tagRegex = Regex("(</?[A-Za-z][A-Za-z0-9._-]*)")
    private val numberRegex = Regex("\b\d+(\.\d+)?\b")
    private val jsonKeyRegex = Regex(""([^"]+)"\s*:")

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val highlighted = buildAnnotatedString {
            append(raw)
            when (extension.lowercase()) {
                "json" -> {
                    stringRegex.findAll(raw).forEach {
                        addStyle(SpanStyle(color = stringColor), it.range.first, it.range.last + 1)
                    }
                    jsonKeyRegex.findAll(raw).forEach {
                        addStyle(SpanStyle(color = tagColor), it.range.first, it.range.last)
                    }
                    numberRegex.findAll(raw).forEach {
                        addStyle(SpanStyle(color = numberColor), it.range.first, it.range.last + 1)
                    }
                }
                "css" -> {
                    numberRegex.findAll(raw).forEach {
                        addStyle(SpanStyle(color = numberColor), it.range.first, it.range.last + 1)
                    }
                    Regex("([a-z-]+)\s*:").findAll(raw).forEach {
                        addStyle(SpanStyle(color = propColor), it.range.first, it.range.last)
                    }
                    commentRegex.findAll(raw).forEach {
                        addStyle(SpanStyle(color = commentColor), it.range.first, it.range.last + 1)
                    }
                }
                else -> {
                    jsKeywords.findAll(raw).forEach {
                        addStyle(SpanStyle(color = keywordColor), it.range.first, it.range.last + 1)
                    }
                    tagRegex.findAll(raw).forEach {
                        addStyle(SpanStyle(color = tagColor), it.range.first, it.range.last + 1)
                    }
                    numberRegex.findAll(raw).forEach {
                        addStyle(SpanStyle(color = numberColor), it.range.first, it.range.last + 1)
                    }
                    stringRegex.findAll(raw).forEach {
                        addStyle(SpanStyle(color = stringColor), it.range.first, it.range.last + 1)
                    }
                    commentRegex.findAll(raw).forEach {
                        addStyle(SpanStyle(color = commentColor), it.range.first, it.range.last + 1)
                    }
                }
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}
