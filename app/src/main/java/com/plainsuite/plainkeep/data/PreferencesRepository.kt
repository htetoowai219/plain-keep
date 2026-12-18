package com.plainsuite.plainkeep.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.plainsuite.plainkeep.domain.AutoLockTimer
import com.plainsuite.plainkeep.domain.ClipboardTimeout
import com.plainsuite.plainkeep.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "plainkeep_settings")

class PreferencesRepository(private val context: Context) {

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_THEME_MODE] ?: ThemeMode.DARK.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.DARK)
    }

    val biometricEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BIOMETRIC_ENABLED] ?: false
    }

    val autoLockTimer: Flow<AutoLockTimer> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_AUTO_LOCK] ?: AutoLockTimer.ONE_MINUTE.name
        runCatching { AutoLockTimer.valueOf(raw) }.getOrDefault(AutoLockTimer.ONE_MINUTE)
    }

    val clipboardTimeout: Flow<ClipboardTimeout> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_CLIPBOARD_TIMEOUT] ?: ClipboardTimeout.THIRTY_SECONDS.name
        runCatching { ClipboardTimeout.valueOf(raw) }.getOrDefault(ClipboardTimeout.THIRTY_SECONDS)
    }

    val blockScreenshots: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BLOCK_SCREENSHOTS] ?: true
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAutoLockTimer(timer: AutoLockTimer) {
        context.dataStore.edit { it[KEY_AUTO_LOCK] = timer.name }
    }

    suspend fun setClipboardTimeout(timeout: ClipboardTimeout) {
        context.dataStore.edit { it[KEY_CLIPBOARD_TIMEOUT] = timeout.name }
    }

    suspend fun setBlockScreenshots(block: Boolean) {
        context.dataStore.edit { it[KEY_BLOCK_SCREENSHOTS] = block }
    }

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        private val KEY_AUTO_LOCK = stringPreferencesKey("auto_lock_timer")
        private val KEY_CLIPBOARD_TIMEOUT = stringPreferencesKey("clipboard_timeout")
        private val KEY_BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
    }
}
