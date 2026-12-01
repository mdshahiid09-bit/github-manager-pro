package com.githubmanager.shahid.app.core.network

import kotlinx.coroutines.delay
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T, val pagination: PaginationInfo = PaginationInfo()) : ApiResult<T>()
    data class Error(
        val code: Int,
        val message: String,
        val isRateLimited: Boolean = false,
        val rateLimitResetEpochSec: Long? = null,
        val isUnauthorized: Boolean = false,
        val isConflict: Boolean = false,
        val isNetworkError: Boolean = false
    ) : ApiResult<Nothing>()
}

suspend fun <T> safeApiCall(
    onUnauthorized: (() -> Unit)? = null,
    autoRetryRateLimitMaxWaitSec: Long = 15L,
    call: suspend () -> Response<T>
): ApiResult<T> {
    return try {
        var response = call()
        if (response.code() == 403 && response.headers()["X-RateLimit-Remaining"] == "0") {
            val resetSec = response.headers()["X-RateLimit-Reset"]?.toLongOrNull()
            val nowSec = System.currentTimeMillis() / 1000L
            val waitSec = if (resetSec != null) (resetSec - nowSec).coerceAtLeast(1L) else 0L
            if (waitSec in 1L..autoRetryRateLimitMaxWaitSec) {
                delay(waitSec * 1000L)
                response = call()
            } else {
                return ApiResult.Error(
                    code = 403,
                    message = "GitHub API rate limit exceeded. Resets in ${waitSec}s.",
                    isRateLimited = true,
                    rateLimitResetEpochSec = resetSec
                )
            }
        }

        if (response.isSuccessful) {
            val body = response.body()
            val pagination = LinkHeaderParser.parse(response.headers()["Link"])
            @Suppress("UNCHECKED_CAST")
            ApiResult.Success(body as T, pagination)
        } else {
            val errBody = response.errorBody()?.string().orEmpty()
            when (response.code()) {
                401 -> {
                    onUnauthorized?.invoke()
                    ApiResult.Error(401, "Token expired or revoked. Please sign in again.", isUnauthorized = true)
                }
                403 -> {
                    val remaining = response.headers()["X-RateLimit-Remaining"]
                    val reset = response.headers()["X-RateLimit-Reset"]?.toLongOrNull()
                    if (remaining == "0") {
                        ApiResult.Error(403, "GitHub API rate limit reached.", isRateLimited = true, rateLimitResetEpochSec = reset)
                    } else {
                        ApiResult.Error(403, "Access denied or missing required PAT scope (repo, workflow). $errBody".take(220))
                    }
                }
                404 -> ApiResult.Error(404, "Resource not found or you do not have access.")
                409 -> ApiResult.Error(409, "Conflict detected (non-fast-forward or stale SHA). Pull latest changes before pushing.", isConflict = true)
                422 -> ApiResult.Error(422, "Validation failed: ${extractGitHubMessage(errBody)}")
                in 500..599 -> ApiResult.Error(response.code(), "GitHub server error (${response.code()}). Please retry.")
                else -> ApiResult.Error(response.code(), "Request failed (${response.code()}): ${extractGitHubMessage(errBody)}")
            }
        }
    } catch (e: IOException) {
        ApiResult.Error(-1, "Network error. Check your internet connection.", isNetworkError = true)
    } catch (e: HttpException) {
        ApiResult.Error(e.code(), e.message())
    } catch (e: Exception) {
        ApiResult.Error(-2, e.localizedMessage ?: "Unexpected error")
    }
}

private fun extractGitHubMessage(raw: String): String {
    val msgRegex = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"")
    return msgRegex.find(raw)?.groupValues?.get(1) ?: raw.take(160).ifBlank { "Invalid request" }
}
