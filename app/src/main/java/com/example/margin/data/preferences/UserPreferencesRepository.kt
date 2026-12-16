package com.example.margin.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.margin.domain.model.CurrencyOption
import com.example.margin.domain.model.DateFormatOption
import com.example.margin.domain.model.ThemeMode
import com.example.margin.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "margin_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val NAME_PROMPT_DISMISSED = booleanPreferencesKey("name_prompt_dismissed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val HIDE_BALANCES = booleanPreferencesKey("hide_balances")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_NOTIF_HOUR = intPreferencesKey("default_notif_hour")
        val DEFAULT_NOTIF_MINUTE = intPreferencesKey("default_notif_minute")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("biometric_unlock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val LOCK_PROMPT_DISMISSED = booleanPreferencesKey("lock_prompt_dismissed")
        val DISMISSED_MAJOR_TAG = stringPreferencesKey("dismissed_major_tag")
        val DISMISSED_MAJOR_AT_MS = longPreferencesKey("dismissed_major_at_ms")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        val storedPinHash = prefs[Keys.PIN_HASH]
        UserPreferences(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            namePromptDismissed = prefs[Keys.NAME_PROMPT_DISMISSED] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: CurrencyOption.MWK.code,
            dateFormat = prefs[Keys.DATE_FORMAT]?.let { runCatching { DateFormatOption.valueOf(it) }.getOrNull() }
                ?: DateFormatOption.DMY_SHORT,
            hideBalances = prefs[Keys.HIDE_BALANCES] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            defaultNotificationHour = prefs[Keys.DEFAULT_NOTIF_HOUR] ?: 9,
            defaultNotificationMinute = prefs[Keys.DEFAULT_NOTIF_MINUTE] ?: 0,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: false,
            hasPinSet = !storedPinHash.isNullOrBlank(),
            pinHash = storedPinHash,
            lockPromptDismissed = prefs[Keys.LOCK_PROMPT_DISMISSED] ?: false,
            dismissedMajorTag = prefs[Keys.DISMISSED_MAJOR_TAG].orEmpty(),
            dismissedMajorAtMs = prefs[Keys.DISMISSED_MAJOR_AT_MS] ?: 0L,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCurrencyCode(code: String) {
        context.userPreferencesDataStore.edit { it[Keys.CURRENCY_CODE] = code }
    }

    suspend fun setDateFormat(format: DateFormatOption) {
        context.userPreferencesDataStore.edit { it[Keys.DATE_FORMAT] = format.name }
    }

    suspend fun setHideBalances(hide: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.HIDE_BALANCES] = hide }
    }

    suspend fun toggleHideBalances() {
        context.userPreferencesDataStore.edit { prefs ->
            val current = prefs[Keys.HIDE_BALANCES] ?: false
            prefs[Keys.HIDE_BALANCES] = !current
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDefaultNotificationTime(hour: Int, minute: Int) {
        context.userPreferencesDataStore.edit {
            it[Keys.DEFAULT_NOTIF_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DEFAULT_NOTIF_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun enablePinLock(pinHash: String, enableBiometrics: Boolean) {
        context.userPreferencesDataStore.edit {
            it[Keys.PIN_HASH] = pinHash
            it[Keys.APP_LOCK_ENABLED] = true
            it[Keys.BIOMETRIC_UNLOCK_ENABLED] = enableBiometrics
            it[Keys.LOCK_PROMPT_DISMISSED] = true
        }
    }

    suspend fun enableBiometricOnlyLock() {
        context.userPreferencesDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = true
            it[Keys.BIOMETRIC_UNLOCK_ENABLED] = true
            it[Keys.LOCK_PROMPT_DISMISSED] = true
        }
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit {
            it[Keys.BIOMETRIC_UNLOCK_ENABLED] = enabled
        }
    }

    suspend fun disableAppLock() {
        context.userPreferencesDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = false
            it[Keys.BIOMETRIC_UNLOCK_ENABLED] = false
            it.remove(Keys.PIN_HASH)
        }
    }

    suspend fun dismissLockPrompt() {
        context.userPreferencesDataStore.edit {
            it[Keys.LOCK_PROMPT_DISMISSED] = true
        }
    }

    suspend fun setUserName(name: String) {
        val trimmed = name.trim()
        context.userPreferencesDataStore.edit {
            it[Keys.USER_NAME] = trimmed
            it[Keys.NAME_PROMPT_DISMISSED] = true
        }
    }

    suspend fun dismissNamePrompt() {
        context.userPreferencesDataStore.edit {
            it[Keys.NAME_PROMPT_DISMISSED] = true
        }
    }

    suspend fun dismissMajorUpdate(tagName: String, dismissedAtMs: Long = System.currentTimeMillis()) {
        context.userPreferencesDataStore.edit {
            it[Keys.DISMISSED_MAJOR_TAG] = tagName
            it[Keys.DISMISSED_MAJOR_AT_MS] = dismissedAtMs
        }
    }
}
