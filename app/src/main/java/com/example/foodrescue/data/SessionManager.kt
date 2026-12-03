package com.example.foodrescue.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_session")

/**
 * SessionManager saves and reads the logged-in userId using Jetpack DataStore (Preferences).
 * Exposes the userId as a Flow<Long?> plus suspend functions saveUser(id) and clear().
 */
class SessionManager(private val context: Context) {

    companion object {
        private val USER_ID_KEY = longPreferencesKey("logged_in_user_id")
    }

    /**
     * Flow exposing the currently logged-in user ID, or null if no user is logged in.
     */
    val userId: Flow<Long?> = context.dataStore.data.map { preferences ->
        preferences[USER_ID_KEY]
    }

    /**
     * Saves the logged-in user ID into DataStore Preferences.
     */
    suspend fun saveUser(id: Long) {
        context.dataStore.edit { preferences ->
            preferences[USER_ID_KEY] = id
        }
    }

    /**
     * Clears the saved user session from DataStore Preferences.
     */
    suspend fun clear() {
        context.dataStore.edit { preferences ->
            preferences.remove(USER_ID_KEY)
        }
    }
}
