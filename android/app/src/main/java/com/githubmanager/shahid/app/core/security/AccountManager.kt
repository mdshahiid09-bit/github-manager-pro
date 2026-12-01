package com.githubmanager.shahid.app.core.security

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class StoredAccount(
    val id: Long,
    val username: String,
    val displayName: String,
    val avatarUrl: String,
    val email: String = "",
    val encryptedToken: String = "",
    val scopes: List<String> = emptyList()
)

class AccountManager(
    context: Context,
    private val crypto: TokenCryptoManager,
    private val json: Json
) {
    private val prefs = context.getSharedPreferences("ghmp_secure_accounts", Context.MODE_PRIVATE)
    private val _accounts = MutableStateFlow<List<StoredAccount>>(emptyList())
    val accounts: StateFlow<List<StoredAccount>> = _accounts.asStateFlow()

    private val _activeAccount = MutableStateFlow<StoredAccount?>(null)
    val activeAccount: StateFlow<StoredAccount?> = _activeAccount.asStateFlow()

    private val _sessionExpired = MutableStateFlow(false)
    val sessionExpired: StateFlow<Boolean> = _sessionExpired.asStateFlow()

    init {
        reload()
    }

    private fun reload() {
        val raw = prefs.getString(KEY_ACCOUNTS, null)
        val list = if (!raw.isNullOrBlank()) {
            runCatching { json.decodeFromString<List<StoredAccount>>(raw) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val activeId = prefs.getLong(KEY_ACTIVE_ID, -1L)
        _accounts.value = list
        _activeAccount.value = list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
    }

    fun saveAccount(
        id: Long,
        username: String,
        displayName: String,
        avatarUrl: String,
        email: String,
        plainToken: String,
        scopes: List<String>
    ) {
        val encrypted = crypto.encrypt(plainToken.trim())
        val updated = StoredAccount(
            id = id,
            username = username,
            displayName = displayName.ifBlank { username },
            avatarUrl = avatarUrl,
            email = email,
            encryptedToken = encrypted,
            scopes = scopes
        )
        val current = _accounts.value.filterNot { it.id == id } + updated
        persist(current, id)
        _sessionExpired.value = false
    }

    fun switchAccount(accountId: Long) {
        if (_accounts.value.any { it.id == accountId }) {
            persist(_accounts.value, accountId)
            _sessionExpired.value = false
        }
    }

    fun logoutAccount(accountId: Long) {
        val remaining = _accounts.value.filterNot { it.id == accountId }
        val nextActive = if (_activeAccount.value?.id == accountId) {
            remaining.firstOrNull()?.id ?: -1L
        } else {
            _activeAccount.value?.id ?: -1L
        }
        persist(remaining, nextActive)
    }

    fun getActiveToken(): String? {
        val account = _activeAccount.value ?: return null
        if (account.encryptedToken.isBlank()) return null
        return runCatching { crypto.decrypt(account.encryptedToken) }.getOrNull()
    }

    fun markSessionExpired() {
        _sessionExpired.value = true
    }

    fun clearSessionExpiredFlag() {
        _sessionExpired.value = false
    }

    fun exportAccountsWithoutTokens(): List<StoredAccount> =
        _accounts.value.map { it.copy(encryptedToken = "") }

    private fun persist(list: List<StoredAccount>, activeId: Long) {
        prefs.edit()
            .putString(KEY_ACCOUNTS, json.encodeToString(list))
            .putLong(KEY_ACTIVE_ID, activeId)
            .apply()
        _accounts.value = list
        _activeAccount.value = list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
    }

    companion object {
        private const val KEY_ACCOUNTS = "accounts_json"
        private const val KEY_ACTIVE_ID = "active_account_id"
    }
}
