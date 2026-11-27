package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "beacon_session")

data class UserSession(
    val userId: String = "local-scholar",
    val email: String = "",
    val fullName: String = "Scholar",
    val role: String = "Student",
    val accessToken: String = "",
    val isSupabaseAuthenticated: Boolean = false,
    val dailyMinutesGoal: Int = 30,
    val streakDays: Int = 1,
    val readingFontScale: Float = 1.0f,
    val serifReaderEnabled: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.WHITE_BROWN
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val FULL_NAME = stringPreferencesKey("full_name")
        val ROLE = stringPreferencesKey("role")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val SUPABASE_AUTH = booleanPreferencesKey("supabase_auth")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val SERIF_READER = booleanPreferencesKey("serif_reader")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val sessionFlow: Flow<UserSession> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.WHITE_BROWN.name
        val parsedMode = AppThemeMode.entries.firstOrNull { it.name == modeName }
            ?: AppThemeMode.WHITE_BROWN
        UserSession(
            userId = prefs[Keys.USER_ID] ?: "local-scholar",
            email = prefs[Keys.EMAIL] ?: "",
            fullName = prefs[Keys.FULL_NAME] ?: "Scholar",
            role = prefs[Keys.ROLE] ?: "Student",
            accessToken = prefs[Keys.ACCESS_TOKEN] ?: "",
            isSupabaseAuthenticated = prefs[Keys.SUPABASE_AUTH] ?: false,
            dailyMinutesGoal = prefs[Keys.DAILY_GOAL] ?: 30,
            streakDays = prefs[Keys.STREAK_DAYS] ?: 3,
            serifReaderEnabled = prefs[Keys.SERIF_READER] ?: true,
            themeMode = parsedMode
        )
    }

    suspend fun saveSupabaseSession(
        userId: String,
        email: String,
        fullName: String,
        role: String,
        accessToken: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.EMAIL] = email
            prefs[Keys.FULL_NAME] = fullName
            prefs[Keys.ROLE] = role
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.SUPABASE_AUTH] = true
        }
    }

    suspend fun updateLocalProfile(fullName: String, role: String, dailyGoal: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FULL_NAME] = fullName
            prefs[Keys.ROLE] = role
            prefs[Keys.DAILY_GOAL] = dailyGoal
        }
    }

    suspend fun toggleSerifReader(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SERIF_READER] = enabled
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun signOutSupabase() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = ""
            prefs[Keys.SUPABASE_AUTH] = false
            prefs[Keys.EMAIL] = ""
            prefs[Keys.USER_ID] = "local-scholar"
        }
    }
}
