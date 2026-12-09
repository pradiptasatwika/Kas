package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "inout_flow_prefs")

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Ikuti Sistem"),
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_BOOK_ID = longPreferencesKey("active_book_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val INITIAL_SEEDED = booleanPreferencesKey("initial_seeded")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
    }

    val activeBookId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_BOOK_ID]
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        ThemeMode.fromKey(prefs[Keys.THEME_MODE])
    }

    val initialSeeded: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.INITIAL_SEEDED] ?: false
    }

    val githubRepo: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.GITHUB_REPO] ?: ""
    }

    val tutorialCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.TUTORIAL_COMPLETED] ?: false
    }

    suspend fun setActiveBookId(bookId: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_BOOK_ID] = bookId
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setInitialSeeded(seeded: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INITIAL_SEEDED] = seeded
        }
    }

    suspend fun setGithubRepo(repo: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GITHUB_REPO] = repo.trim()
        }
    }

    suspend fun setTutorialCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TUTORIAL_COMPLETED] = completed
        }
    }
}
