package com.ams.attendance.presentation.shared

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ams.attendance.core.design.theme.ThemeMode
import com.ams.attendance.domain.models.NotificationItem
import com.ams.attendance.domain.repositories.AuthRepository
import com.ams.attendance.domain.repositories.NotificationRepository
import com.ams.attendance.domain.repositories.PreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModel(
    private val authRepository: AuthRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    val notifications: StateFlow<List<NotificationItem>> = authRepository.currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else notificationRepository.observeNotificationsFor(user)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun markAsRead(id: String) = viewModelScope.launch {
        notificationRepository.markAsRead(id)
    }

    fun markAllAsRead() = viewModelScope.launch {
        val user = authRepository.currentUser.value ?: return@launch
        notificationRepository.markAllAsRead(user)
    }
}

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val notificationsEnabled: StateFlow<Boolean> = preferencesRepository.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val language: StateFlow<String> = preferencesRepository.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "English")

    val biometricLockEnabled: StateFlow<Boolean> = preferencesRepository.biometricLockEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val classReminderCourseIds: StateFlow<Set<String>> = preferencesRepository.classReminderCourseIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        preferencesRepository.setThemeMode(mode)
    }

    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setNotificationsEnabled(enabled)
    }

    fun setLanguage(language: String) = viewModelScope.launch {
        preferencesRepository.setLanguage(language)
    }

    fun setBiometricLockEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setBiometricLockEnabled(enabled)
    }

    fun toggleClassReminder(courseId: String) = viewModelScope.launch {
        preferencesRepository.toggleClassReminder(courseId)
    }
}
