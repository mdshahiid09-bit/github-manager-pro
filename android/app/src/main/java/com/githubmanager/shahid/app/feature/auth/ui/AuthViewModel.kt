package com.githubmanager.shahid.app.feature.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.githubmanager.shahid.app.core.security.StoredAccount
import com.githubmanager.shahid.app.core.storage.SettingsDataStore
import com.githubmanager.shahid.app.feature.auth.data.AuthRepository
import com.githubmanager.shahid.app.feature.auth.data.LoginValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val tokenInput: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val loggedInUsername: String? = null,
    val loggedInAvatarUrl: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val accounts: StateFlow<List<StoredAccount>> = authRepository.accounts
    val activeAccount: StateFlow<StoredAccount?> = authRepository.activeAccount
    val sessionExpired: StateFlow<Boolean> = authRepository.sessionExpired

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onTokenChanged(value: String) {
        _uiState.value = _uiState.value.copy(tokenInput = value, errorMessage = null)
    }

    fun login(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val res = authRepository.validateAndLogin(_uiState.value.tokenInput)) {
                is LoginValidationResult.Success -> {
                    settingsDataStore.setOnboardingCompleted(true)
                    _uiState.value = LoginUiState(
                        loggedInUsername = res.user.login,
                        loggedInAvatarUrl = res.user.avatarUrl
                    )
                    onSuccess()
                }
                is LoginValidationResult.Failure -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = res.reason)
                }
            }
        }
    }

    fun switchAccount(accountId: Long) {
        authRepository.switchAccount(accountId)
    }

    fun logoutAccount(accountId: Long) {
        authRepository.logoutAccount(accountId)
    }

    fun acknowledgeSessionExpired() {
        authRepository.clearSessionExpiredFlag()
    }
}
