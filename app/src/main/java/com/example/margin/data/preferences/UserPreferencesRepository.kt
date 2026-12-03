package com.example.margin.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val HIDE_BALANCES = booleanPreferencesKey("hide_balances")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_NOTIF_HOUR = intPreferencesKey("default_notif_hour")
        val DEFAULT_NOTIF_MINUTE = intPreferencesKey("default_notif_minute")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: CurrencyOption.MWK.code,
            dateFormat = prefs[Keys.DATE_FORMAT]?.let { runCatching { DateFormatOption.valueOf(it) }.getOrNull() }
                ?: DateFormatOption.DMY_SHORT,
            hideBalances = prefs[Keys.HIDE_BALANCES] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            defaultNotificationHour = prefs[Keys.DEFAULT_NOTIF_HOUR] ?: 9,
            defaultNotificationMinute = prefs[Keys.DEFAULT_NOTIF_MINUTE] ?: 0,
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
}
