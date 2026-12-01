package com.githubmanager.shahid.app.core.network

import com.githubmanager.shahid.app.core.security.AccountManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.Response

data class RateLimitState(
    val limit: Int = 5000,
    val remaining: Int = 5000,
    val resetEpochSec: Long = 0L
)

class GitHubApiInterceptor(
    private val accountManager: AccountManager
) : Interceptor {
    private val _rateLimit = MutableStateFlow(RateLimitState())
    val rateLimit: StateFlow<RateLimitState> = _rateLimit.asStateFlow()

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()
            .header("Accept", original.header("Accept") ?: "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "GitHubManagerPro-Android/1.0")

        if (original.header("Authorization") == null) {
            val token = accountManager.getActiveToken()
            if (!token.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $token")
            }
        }

        val response = chain.proceed(builder.build())
        val limit = response.header("X-RateLimit-Limit")?.toIntOrNull()
        val remaining = response.header("X-RateLimit-Remaining")?.toIntOrNull()
        val reset = response.header("X-RateLimit-Reset")?.toLongOrNull()
        if (limit != null && remaining != null && reset != null) {
            _rateLimit.value = RateLimitState(limit, remaining, reset)
        }
        if (response.code == 401 && original.header("X-Skip-Session-Expire") == null) {
            accountManager.markSessionExpired()
        }
        return response
    }
}
