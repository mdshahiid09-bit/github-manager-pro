package com.githubmanager.shahid.app.core.util

data class WorkflowInputSpec(
    val name: String,
    val description: String = "",
    val defaultValue: String = "",
    val required: Boolean = false,
    val options: List<String> = emptyList()
)

object WorkflowInputsParser {
    fun parseDispatchInputs(yaml: String): List<WorkflowInputSpec> {
        val lines = yaml.lines()
        val startIdx = lines.indexOfFirst { it.trim().startsWith("workflow_dispatch:") }
        if (startIdx == -1) return emptyList()
        val inputsIdx = ((startIdx + 1) until lines.size).firstOrNull {
            lines[it].trim() == "inputs:"
        } ?: return emptyList()

        val baseIndent = lines[inputsIdx].takeWhile { it == ' ' }.length
        val result = mutableListOf<WorkflowInputSpec>()
        var currentName: String? = null
        var desc = ""
        var def = ""
        var req = false
        val opts = mutableListOf<String>()
        var inOptions = false

        fun flush() {
            currentName?.let {
                result.add(WorkflowInputSpec(it, desc, def, req, opts.toList()))
            }
            currentName = null
            desc = ""
            def = ""
            req = false
            opts.clear()
            inOptions = false
        }

        for (i in (inputsIdx + 1) until lines.size) {
            val line = lines[i]
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val indent = line.takeWhile { it == ' ' }.length
            if (indent <= baseIndent) break

            if (indent == baseIndent + 2 && trimmed.endsWith(":")) {
                flush()
                currentName = trimmed.removeSuffix(":")
            } else if (currentName != null) {
                when {
                    trimmed.startsWith("description:") -> {
                        inOptions = false
                        desc = trimmed.removePrefix("description:").trim().trim('\'', '"')
                    }
                    trimmed.startsWith("default:") -> {
                        inOptions = false
                        def = trimmed.removePrefix("default:").trim().trim('\'', '"')
                    }
                    trimmed.startsWith("required:") -> {
                        inOptions = false
                        req = trimmed.removePrefix("required:").trim().equals("true", ignoreCase = true)
                    }
                    trimmed == "options:" -> inOptions = true
                    inOptions && trimmed.startsWith("-") -> opts.add(trimmed.removePrefix("-").trim().trim('\'', '"'))
                    else -> inOptions = false
                }
            }
        }
        flush()
        return result
    }
}
