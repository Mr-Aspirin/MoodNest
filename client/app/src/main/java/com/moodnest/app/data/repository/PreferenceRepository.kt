package com.moodnest.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moodnest.app.model.AuthUser
import com.moodnest.app.model.ReminderConfig
import com.moodnest.app.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val STORE_NAME = "moodnest_preferences"
private val Context.dataStore by preferencesDataStore(name = STORE_NAME)

class PreferenceRepository(private val context: Context) {
    private object Keys {
        val trendDays = intPreferencesKey("trend_days")
        val accessToken = stringPreferencesKey("access_token")
        val userId = intPreferencesKey("user_id")
        val userEmail = stringPreferencesKey("user_email")
        val userDisplayName = stringPreferencesKey("user_display_name")
        val userCreatedAt = stringPreferencesKey("user_created_at")
        val reminderHour = intPreferencesKey("reminder_hour")
        val reminderMinute = intPreferencesKey("reminder_minute")
        val reminderEnabled = booleanPreferencesKey("reminder_enabled")
        val reminderLabel = stringPreferencesKey("reminder_label")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { preferences ->
        val userId = preferences[Keys.userId]
        val userEmail = preferences[Keys.userEmail]
        val userDisplayName = preferences[Keys.userDisplayName]
        val userCreatedAt = preferences[Keys.userCreatedAt]
        UserPreferences(
            trendDays = preferences[Keys.trendDays] ?: 7,
            accessToken = preferences[Keys.accessToken],
            currentUser = if (userId != null && userEmail != null && userDisplayName != null && userCreatedAt != null) {
                AuthUser(
                    id = userId,
                    email = userEmail,
                    displayName = userDisplayName,
                    createdAt = userCreatedAt,
                )
            } else {
                null
            },
            reminder = ReminderConfig(
                hour = preferences[Keys.reminderHour] ?: 21,
                minute = preferences[Keys.reminderMinute] ?: 0,
                enabled = preferences[Keys.reminderEnabled] ?: true,
                label = preferences[Keys.reminderLabel] ?: "记录今天的心情",
            ),
        )
    }

    suspend fun updateTrendDays(days: Int) {
        context.dataStore.edit { preferences ->
            preferences[Keys.trendDays] = days
        }
    }

    suspend fun saveSession(accessToken: String, user: AuthUser) {
        context.dataStore.edit { preferences ->
            preferences[Keys.accessToken] = accessToken
            preferences[Keys.userId] = user.id
            preferences[Keys.userEmail] = user.email
            preferences[Keys.userDisplayName] = user.displayName
            preferences[Keys.userCreatedAt] = user.createdAt
        }
    }

    suspend fun updateCurrentUser(user: AuthUser) {
        context.dataStore.edit { preferences ->
            preferences[Keys.userId] = user.id
            preferences[Keys.userEmail] = user.email
            preferences[Keys.userDisplayName] = user.displayName
            preferences[Keys.userCreatedAt] = user.createdAt
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { preferences ->
            preferences.remove(Keys.accessToken)
            preferences.remove(Keys.userId)
            preferences.remove(Keys.userEmail)
            preferences.remove(Keys.userDisplayName)
            preferences.remove(Keys.userCreatedAt)
        }
    }

    suspend fun updateReminder(reminder: ReminderConfig) {
        context.dataStore.edit { preferences ->
            preferences[Keys.reminderHour] = reminder.hour
            preferences[Keys.reminderMinute] = reminder.minute
            preferences[Keys.reminderEnabled] = reminder.enabled
            preferences[Keys.reminderLabel] = reminder.label
        }
    }
}
