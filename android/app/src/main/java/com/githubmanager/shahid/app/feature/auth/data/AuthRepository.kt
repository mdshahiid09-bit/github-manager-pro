package com.githubmanager.shahid.app.feature.auth.data

import com.githubmanager.shahid.app.core.network.ApiResult
import com.githubmanager.shahid.app.core.network.GitHubApiService
import com.githubmanager.shahid.app.core.network.GitHubUser
import com.githubmanager.shahid.app.core.security.AccountManager
import com.githubmanager.shahid.app.core.security.StoredAccount
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException

sealed class LoginValidationResult {
    data class Success(val user: GitHubUser, val scopes: List<String>) : LoginValidationResult()
    data class Failure(val reason: String, val missingScopes: List<String> = emptyList()) : LoginValidationResult()
}

class AuthRepository(
    private val api: GitHubApiService,
    private val accountManager: AccountManager
) {
    val accounts: StateFlow<List<StoredAccount>> = accountManager.accounts
    val activeAccount: StateFlow<StoredAccount?> = accountManager.activeAccount
    val sessionExpired: StateFlow<Boolean> = accountManager.sessionExpired

    suspend fun validateAndLogin(rawToken: String): LoginValidationResult {
        val token = rawToken.trim()
        if (token.isBlank()) {
            return LoginValidationResult.Failure("Please paste a valid GitHub Personal Access Token.")
        }
        return try {
            val response = api.getAuthenticatedUser(
                authHeader = "Bearer $token",
                skipExpire = "true"
            )
            when {
                response.isSuccessful -> {
                    val user = response.body() ?: return LoginValidationResult.Failure("Empty user response from GitHub.")
                    val scopesHeader = response.headers()["X-OAuth-Scopes"].orEmpty()
                    val scopes = scopesHeader.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val isFineGrained = token.startsWith("github_pat_")
                    if (!isFineGrained && scopesHeader.isNotBlank()) {
                        val missing = listOf("repo", "workflow").filterNot { req ->
                            scopes.any { it.equals(req, ignoreCase = true) }
                        }
                        if (missing.isNotEmpty()) {
                            return LoginValidationResult.Failure(
                                reason = "Token is missing required scopes: ${missing.joinToString(", ")}.",
                                missingScopes = missing
                            )
                        }
                    }
                    accountManager.saveAccount(
                        id = user.id,
                        username = user.login,
                        displayName = user.name ?: user.login,
                        avatarUrl = user.avatarUrl,
                        email = user.email.orEmpty(),
                        plainToken = token,
                        scopes = if (isFineGrained) listOf("fine-grained") else scopes
                    )
                    LoginValidationResult.Success(user, scopes)
                }
                response.code() == 401 -> LoginValidationResult.Failure("Invalid or expired Personal Access Token (401 Unauthorized).")
                response.code() == 403 -> LoginValidationResult.Failure("Access denied or rate limit reached (403 Forbidden).")
                else -> LoginValidationResult.Failure("GitHub returned HTTP ${response.code()}. Please try again.")
            }
        } catch (e: IOException) {
            LoginValidationResult.Failure("Network error: unable to reach api.github.com.")
        } catch (e: Exception) {
            LoginValidationResult.Failure(e.localizedMessage ?: "Unexpected login error.")
        }
    }

    fun switchAccount(accountId: Long) = accountManager.switchAccount(accountId)

    fun logoutAccount(accountId: Long) = accountManager.logoutAccount(accountId)

    fun clearSessionExpiredFlag() = accountManager.clearSessionExpiredFlag()
}
