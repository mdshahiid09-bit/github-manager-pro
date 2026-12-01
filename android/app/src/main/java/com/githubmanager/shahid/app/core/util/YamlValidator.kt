package com.githubmanager.shahid.app.core.util

data class YamlValidationIssue(val line: Int, val message: String)

object YamlValidator {
    fun validate(content: String): List<YamlValidationIssue> {
        val issues = mutableListOf<YamlValidationIssue>()
        val lines = content.lines()
        lines.forEachIndexed { idx, line ->
            val lineNum = idx + 1
            if (line.contains('	')) {
                issues.add(YamlValidationIssue(lineNum, "Tabs are not allowed for YAML indentation; use spaces."))
            }
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                val leadingSpaces = line.takeWhile { it == ' ' }.length
                if (leadingSpaces % 2 != 0 && !trimmed.startsWith("-")) {
                    issues.add(YamlValidationIssue(lineNum, "Odd indentation ($leadingSpaces spaces); prefer 2-space increments."))
                }
                val openQuotes = trimmed.count { it == '"' }
                if (openQuotes % 2 != 0) {
                    issues.add(YamlValidationIssue(lineNum, "Unclosed double quote."))
                }
            }
        }
        if (content.contains("workflow_dispatch") && !content.contains("jobs:")) {
            issues.add(YamlValidationIssue(1, "GitHub Actions workflow is missing a 'jobs:' section."))
        }
        return issues
    }
}
