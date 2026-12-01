package com.githubmanager.shahid.app.core.security

object TokenRedactor {
    private val patterns = listOf(
        Regex("ghp_[A-Za-z0-9_]{10,}"),
        Regex("github_pat_[A-Za-z0-9_]{10,}"),
        Regex("gho_[A-Za-z0-9_]{10,}"),
        Regex("ghu_[A-Za-z0-9_]{10,}"),
        Regex("ghs_[A-Za-z0-9_]{10,}"),
        Regex("Bearer\\s+[A-Za-z0-9_\\-.]+", RegexOption.IGNORE_CASE),
        Regex("token\\s+[A-Za-z0-9_\\-.]+", RegexOption.IGNORE_CASE),
        Regex("Authorization:\\s*[^\\r\\n]+", RegexOption.IGNORE_CASE)
    )

    fun redact(input: String): String {
        var sanitized = input
        for (pattern in patterns) {
            sanitized = pattern.replace(sanitized, "[REDACTED_TOKEN]")
        }
        return sanitized
    }
}
