package com.ams.attendance.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ams.attendance.core.common.toFriendlyMessage
import com.ams.attendance.domain.models.User
import com.ams.attendance.domain.repositories.AuthRepository
import com.ams.attendance.domain.repositories.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val rememberMe: Boolean = true,
    val rememberedEmail: String = "",
    val lastResetEmail: String = ""
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.currentUser
    val onboardingCompleted: StateFlow<Boolean> = preferencesRepository.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.rememberedEmail.collect { saved ->
                if (saved.isNotBlank()) {
                    _uiState.update { it.copy(rememberedEmail = saved, rememberMe = true) }
                }
            }
        }
    }

    fun setRememberMe(enabled: Boolean) {
        _uiState.update { it.copy(rememberMe = enabled) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun login(emailOrId: String, password: String, onSuccess: (User) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            authRepository.login(emailOrId, password)
                .onSuccess { user ->
                    if (_uiState.value.rememberMe) {
                        preferencesRepository.setRememberedEmail(user.email)
                    } else {
                        preferencesRepository.setRememberedEmail("")
                    }
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(user)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.toFriendlyMessage("Invalid credentials. Please try again.")
                        )
                    }
                }
        }
    }

    fun requestPasswordReset(email: String, onSent: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            authRepository.requestPasswordReset(email)
                .onSuccess { msg ->
                    _uiState.update {
                        it.copy(isLoading = false, statusMessage = msg, lastResetEmail = email.trim())
                    }
                    onSent()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.toFriendlyMessage())
                    }
                }
        }
    }

    fun resetPassword(code: String, newPassword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            authRepository.resetPassword(code, newPassword)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, statusMessage = msg) }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.toFriendlyMessage())
                    }
                }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            authRepository.changePassword(currentPassword, newPassword)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, statusMessage = msg) }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.toFriendlyMessage())
                    }
                }
        }
    }

    fun updateProfile(fullName: String, phone: String, avatarUrl: String?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            authRepository.updateProfile(fullName, phone, avatarUrl)
                .onSuccess {
                    _uiState.update {
                        it.copy(isLoading = false, statusMessage = "Profile updated successfully.")
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.toFriendlyMessage())
                    }
                }
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
            onLoggedOut()
        }
    }
}
