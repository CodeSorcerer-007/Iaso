package com.iaso.app.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "iaso_user_preferences")

data class UserPreferences(
    val lockScreenPrivacyEnabled: Boolean = true,
    val defaultSnoozeMinutes: Int = 15,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStart: LocalTime = LocalTime.of(22, 0),
    val quietHoursEnd: LocalTime = LocalTime.of(7, 0),
    val use24HourFormat: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String? = null,
    val biometricLockEnabled: Boolean = false,
    val hasCompletedOnboarding: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LOCK_SCREEN_PRIVACY = booleanPreferencesKey("lock_screen_privacy")
        val DEFAULT_SNOOZE_MINUTES = intPreferencesKey("default_snooze_minutes")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_START = stringPreferencesKey("quiet_hours_start")
        val QUIET_HOURS_END = stringPreferencesKey("quiet_hours_end")
        val USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val LEGACY_APP_LOCK_PIN = stringPreferencesKey("app_lock_pin")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val validPinHash = prefs[Keys.APP_LOCK_PIN_HASH]
        val lockEnabled = (prefs[Keys.APP_LOCK_ENABLED] ?: false) && !validPinHash.isNullOrBlank()
        UserPreferences(
            lockScreenPrivacyEnabled = prefs[Keys.LOCK_SCREEN_PRIVACY] ?: true,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE_MINUTES] ?: 15,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
            quietHoursStart = prefs[Keys.QUIET_HOURS_START]?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                ?: LocalTime.of(22, 0),
            quietHoursEnd = prefs[Keys.QUIET_HOURS_END]?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                ?: LocalTime.of(7, 0),
            use24HourFormat = prefs[Keys.USE_24_HOUR_FORMAT] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            appLockEnabled = lockEnabled,
            appLockPinHash = validPinHash,
            biometricLockEnabled = (prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false) && lockEnabled,
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false
        )
    }

    suspend fun setLockScreenPrivacy(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_SCREEN_PRIVACY] = enabled }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_SNOOZE_MINUTES] = minutes }
    }

    suspend fun setQuietHours(enabled: Boolean, start: LocalTime, end: LocalTime) {
        context.dataStore.edit {
            it[Keys.QUIET_HOURS_ENABLED] = enabled
            it[Keys.QUIET_HOURS_START] = start.toString()
            it[Keys.QUIET_HOURS_END] = end.toString()
        }
    }

    suspend fun setUse24HourFormat(use24Hour: Boolean) {
        context.dataStore.edit { it[Keys.USE_24_HOUR_FORMAT] = use24Hour }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAppLock(enabled: Boolean, pinHash: String?, biometricEnabled: Boolean = false) {
        context.dataStore.edit {
            it.remove(Keys.LEGACY_APP_LOCK_PIN)
            it[Keys.APP_LOCK_ENABLED] = enabled && !pinHash.isNullOrBlank()
            if (pinHash != null) {
                it[Keys.APP_LOCK_PIN_HASH] = pinHash
                it[Keys.BIOMETRIC_LOCK_ENABLED] = biometricEnabled && enabled
            } else {
                it.remove(Keys.APP_LOCK_PIN_HASH)
                it[Keys.BIOMETRIC_LOCK_ENABLED] = false
            }
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }

    suspend fun setCompletedOnboarding(completed: Boolean) {
        context.dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }
}
