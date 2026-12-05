package com.inventtrack.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "inventtrack_preferences")

class DataStorePreferencesRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher
) : PreferencesRepository {

    private object PreferencesKeys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val HAS_THEME_PREF = booleanPreferencesKey("has_theme_pref")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val LOCAL_SAVE_ENABLED = booleanPreferencesKey("local_save_enabled")
    }

    override val darkTheme: StateFlow<Boolean?> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            val hasPref = preferences[PreferencesKeys.HAS_THEME_PREF] ?: false
            if (hasPref) {
                preferences[PreferencesKeys.DARK_THEME] ?: false
            } else {
                null
            }
        }
        .stateIn(
            scope = kotlinx.coroutines.CoroutineScope(ioDispatcher + kotlinx.coroutines.SupervisorJob()),
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    override val notificationsEnabled: StateFlow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[PreferencesKeys.NOTIFICATIONS_ENABLED] ?: true
        }
        .stateIn(
            scope = kotlinx.coroutines.CoroutineScope(ioDispatcher + kotlinx.coroutines.SupervisorJob()),
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    override val localSaveEnabled: StateFlow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[PreferencesKeys.LOCAL_SAVE_ENABLED] ?: true
        }
        .stateIn(
            scope = kotlinx.coroutines.CoroutineScope(ioDispatcher + kotlinx.coroutines.SupervisorJob()),
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    override suspend fun setDarkTheme(enabled: Boolean) {
        withContext(ioDispatcher) {
            context.dataStore.edit { preferences ->
                preferences[PreferencesKeys.HAS_THEME_PREF] = true
                preferences[PreferencesKeys.DARK_THEME] = enabled
            }
        }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        withContext(ioDispatcher) {
            context.dataStore.edit { preferences ->
                preferences[PreferencesKeys.NOTIFICATIONS_ENABLED] = enabled
            }
        }
    }

    override suspend fun setLocalSaveEnabled(enabled: Boolean) {
        withContext(ioDispatcher) {
            context.dataStore.edit { preferences ->
                preferences[PreferencesKeys.LOCAL_SAVE_ENABLED] = enabled
            }
        }
    }
}
