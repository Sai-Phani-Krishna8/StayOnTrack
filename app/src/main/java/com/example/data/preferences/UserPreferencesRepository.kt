package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.stayOnTrackDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stayontrack_prefs"
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val masterRemindersEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMINDERS_ENABLED = booleanPreferencesKey("master_reminders_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val preferencesFlow: Flow<AppPreferences> = context.stayOnTrackDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            masterRemindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun getPreferencesOnce(): AppPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.stayOnTrackDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setMasterRemindersEnabled(enabled: Boolean) {
        context.stayOnTrackDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.stayOnTrackDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun applyPreferences(prefs: AppPreferences) {
        context.stayOnTrackDataStore.edit {
            it[Keys.THEME_MODE] = prefs.themeMode.key
            it[Keys.REMINDERS_ENABLED] = prefs.masterRemindersEnabled
            it[Keys.HAPTICS_ENABLED] = prefs.hapticsEnabled
        }
    }
}
