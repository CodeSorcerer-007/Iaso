package com.iaso.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iaso.app.core.backup.BackupManager
import com.iaso.app.core.datastore.UserPreferences
import com.iaso.app.core.datastore.UserPreferencesRepository
import com.iaso.app.core.repository.IasoRepository
import com.iaso.app.core.security.AppLockCrypto
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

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

    fun toggle24HourFormat(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUse24HourFormat(enabled)
        }
    }

    fun toggleHaptics(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHapticsEnabled(enabled)
        }
    }

    fun setQuietHours(enabled: Boolean, start: LocalTime, end: LocalTime) {
        viewModelScope.launch {
            preferencesRepository.setQuietHours(enabled, start, end)
        }
    }

    fun enableAppLockWithPin(pin: String, biometricEnabled: Boolean) {
        viewModelScope.launch {
            val hash = AppLockCrypto.hashPin(pin)
            preferencesRepository.setAppLock(enabled = true, pinHash = hash, biometricEnabled = biometricEnabled)
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            preferencesRepository.setAppLock(enabled = false, pinHash = null, biometricEnabled = false)
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricLockEnabled(enabled)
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
                onComplete(true, "Restored ${result.getOrNull()} medicines.")
            } else {
                onComplete(false, result.exceptionOrNull()?.message ?: "Could not read backup file.")
            }
        }
    }

    fun clearAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.clearAllLocalData()
            preferencesRepository.setAppLock(enabled = false, pinHash = null, biometricEnabled = false)
            onComplete()
        }
    }
}
