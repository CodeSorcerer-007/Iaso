package com.iaso.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iaso.app.core.backup.BackupManager
import com.iaso.app.core.datastore.UserPreferences
import com.iaso.app.core.datastore.UserPreferencesRepository
import com.iaso.app.core.repository.IasoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val backupManager: BackupManager,
    private val repository: IasoRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    fun toggleLockScreenPrivacy(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setLockScreenPrivacy(enabled)
        }
    }

    fun setSnoozeMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setDefaultSnoozeMinutes(minutes)
        }
    }

    fun toggleAppLock(enabled: Boolean, pin: String?) {
        viewModelScope.launch {
            preferencesRepository.setAppLock(enabled, pin)
        }
    }

    fun exportBackup(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val json = backupManager.exportToJson()
            onResult(json)
        }
    }

    fun restoreBackup(json: String, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = backupManager.restoreFromJson(json)
            if (result.isSuccess) {
                repository.reconcileAlarmsAndInstances()
                onComplete(true, "Restored ${result.getOrNull()} medicines successfully.")
            } else {
                onComplete(false, result.exceptionOrNull()?.message ?: "Unknown error")
            }
        }
    }

    fun clearAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            backupManager.clearAllData()
            repository.reconcileAlarmsAndInstances()
            onComplete()
        }
    }
}
