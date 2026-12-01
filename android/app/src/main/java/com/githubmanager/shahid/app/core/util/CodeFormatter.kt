package com.githubmanager.shahid.app.core.util

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

object CodeFormatter {
    private val prettyJson = Json { prettyPrint = true; ignoreUnknownKeys = true }

    fun format(fileName: String, content: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "json" -> runCatching {
                val parsed = prettyJson.decodeFromString(JsonElement.serializer(), content)
                prettyJson.encodeToString(JsonElement.serializer(), parsed)
            }.getOrDefault(content)
            "yml", "yaml" -> content.lines().joinToString("\n") { it.replace("\t", "  ").trimEnd() }
            else -> formatBracedCode(content)
        }
    }

    private fun formatBracedCode(content: String): String {
        var indent = 0
        val out = StringBuilder()
        content.lines().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("}") || trimmed.startsWith(")") || trimmed.startsWith("]")) {
                indent = (indent - 1).coerceAtLeast(0)
            }
            if (trimmed.isNotEmpty()) {
                out.append("    ".repeat(indent)).append(trimmed)
            }
            out.append('\n')
            if (trimmed.endsWith("{") || trimmed.endsWith("(") || trimmed.endsWith("[")) {
                indent++
            }
        }
        return out.toString().trimEnd() + "\n"
    }
}
