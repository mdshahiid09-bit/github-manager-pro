package com.githubmanager.shahid.app.feature.editor.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

object SyntaxHighlighter {
    private val keywordColor = Color(0xFFFF7B72)
    private val stringColor = Color(0xFFA5D6FF)
    private val commentColor = Color(0xFF8B949E)
    private val numberColor = Color(0xFF79C0FF)
    private val yamlKeyColor = Color(0xFF7EE787)
    private val tagColor = Color(0xFFD2A8FF)

    private val kotlinJavaKeywords = setOf(
        "package", "import", "class", "interface", "object", "fun", "val", "var", "return",
        "if", "else", "when", "for", "while", "try", "catch", "finally", "private", "public",
        "protected", "internal", "override", "suspend", "data", "sealed", "enum", "true", "false", "null", "void", "static", "final"
    )
    private val pythonKeywords = setOf(
        "def", "class", "import", "from", "as", "return", "if", "elif", "else", "for", "while",
        "try", "except", "finally", "with", "yield", "lambda", "True", "False", "None", "async", "await", "pass"
    )
    private val jsKeywords = setOf(
        "const", "let", "var", "function", "return", "if", "else", "for", "while", "switch", "case",
        "import", "export", "default", "async", "await", "try", "catch", "class", "extends", "true", "false", "null", "undefined", "interface", "type"
    )

    fun highlight(fileName: String, code: String): AnnotatedString {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val keywords = when (ext) {
            "kt", "kts", "java" -> kotlinJavaKeywords
            "py" -> pythonKeywords
            "js", "ts", "jsx", "tsx" -> jsKeywords
            else -> emptySet()
        }
        return buildAnnotatedString {
            append(code)
            if (ext in listOf("yml", "yaml")) {
                Regex("(?m)^(\\s*[A-Za-z0-9_\\-]+)(?=:)").findAll(code).forEach {
                    addStyle(SpanStyle(color = yamlKeyColor, fontWeight = FontWeight.SemiBold), it.range.first, it.range.last + 1)
                }
            }
            if (ext in listOf("html", "xml", "svg")) {
                Regex("</?[A-Za-z0-9_:\\-]+").findAll(code).forEach {
                    addStyle(SpanStyle(color = tagColor), it.range.first, it.range.last + 1)
                }
            }
            if (ext == "md") {
                Regex("(?m)^#{1,6}\\s+.*$").findAll(code).forEach {
                    addStyle(SpanStyle(color = yamlKeyColor, fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1)
                }
            }
            if (ext == "css") {
                Regex("[a-zA-Z\\-]+(?=\\s*:)").findAll(code).forEach {
                    addStyle(SpanStyle(color = numberColor), it.range.first, it.range.last + 1)
                }
            }
            if (keywords.isNotEmpty()) {
                val pattern = Regex("\\b(${keywords.joinToString("|")})\\b")
                pattern.findAll(code).forEach {
                    addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.Medium), it.range.first, it.range.last + 1)
                }
            }
            Regex("\\b\\d+(\\.\\d+)?\\b").findAll(code).forEach {
                addStyle(SpanStyle(color = numberColor), it.range.first, it.range.last + 1)
            }
            Regex("\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*'").findAll(code).forEach {
                addStyle(SpanStyle(color = stringColor), it.range.first, it.range.last + 1)
            }
            val commentPattern = if (ext in listOf("py", "yml", "yaml", "sh")) Regex("(?m)#.*$") else Regex("(?m)//.*$")
            commentPattern.findAll(code).forEach {
                addStyle(SpanStyle(color = commentColor), it.range.first, it.range.last + 1)
            }
        }
    }
}
