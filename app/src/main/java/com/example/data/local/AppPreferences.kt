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

enum class AppLanguage(val code: String, val nativeLabel: String, val badge: String) {
    INDONESIAN("id", "Bahasa Indonesia", "ID"),
    ENGLISH("en", "English", "EN");

    companion object {
        fun fromCode(code: String?): AppLanguage = entries.firstOrNull { it.code == code } ?: INDONESIAN
    }
}

enum class ThemeMode(val key: String, val label: String, val labelEn: String) {
    SYSTEM("system", "Ikuti Sistem", "System"),
    LIGHT("light", "Terang", "Light"),
    DARK("dark", "Gelap", "Dark");

    fun displayLabel(language: AppLanguage): String = if (language == AppLanguage.ENGLISH) labelEn else label

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class ThemePreset(
    val key: String,
    val label: String,
    val labelEn: String,
    val lightAccentHex: Long,
    val darkAccentHex: Long
) {
    OCEAN_TEAL("ocean_teal", "Teal Laut", "Ocean Teal", 0xFF0F3D3EL, 0xFF2DD4BFL),
    ROYAL_INDIGO("royal_indigo", "Indigo", "Royal Indigo", 0xFF312E81L, 0xFF818CF8L),
    EMERALD_FOREST("emerald_forest", "Zamrud", "Emerald", 0xFF065F46L, 0xFF34D399L),
    SUNSET_AMBER("sunset_amber", "Amber", "Sunset Amber", 0xFFB45309L, 0xFFFBBF24L),
    ROSE_BERRY("rose_berry", "Mawar", "Rose Berry", 0xFF9F1239L, 0xFFFB7185L),
    SLATE_MONO("slate_mono", "Monokrom", "Monochrome", 0xFF1E293BL, 0xFFCBD5E1L);

    fun displayLabel(language: AppLanguage): String = if (language == AppLanguage.ENGLISH) labelEn else label

    companion object {
        fun fromKey(key: String?): ThemePreset = entries.firstOrNull { it.key == key } ?: OCEAN_TEAL
    }
}

enum class AppFontOption(val key: String, val label: String, val tagline: String, val taglineEn: String) {
    PLUS_JAKARTA("plus_jakarta", "Plus Jakarta", "Default modern", "Modern default"),
    INTER("inter", "Inter", "Bersih & tajam", "Clean & crisp"),
    OUTFIT("outfit", "Outfit", "Geometris halus", "Soft geometric"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk", "Tegas & unik", "Bold & distinctive"),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", "Gaya monospace", "Monospace style");

    fun displayTagline(language: AppLanguage): String = if (language == AppLanguage.ENGLISH) taglineEn else tagline

    companion object {
        fun fromKey(key: String?): AppFontOption = entries.firstOrNull { it.key == key } ?: PLUS_JAKARTA
    }
}

enum class FontSizeOption(val key: String, val label: String, val labelEn: String, val scale: Float) {
    SMALL("small", "Kecil", "Small", 0.88f),
    NORMAL("normal", "Normal", "Normal", 1.00f),
    LARGE("large", "Besar", "Large", 1.12f),
    EXTRA_LARGE("extra_large", "Ekstra", "Extra", 1.24f);

    fun displayLabel(language: AppLanguage): String = if (language == AppLanguage.ENGLISH) labelEn else label

    companion object {
        fun fromKey(key: String?): FontSizeOption = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

data class AppearanceConfig(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePreset: ThemePreset = ThemePreset.OCEAN_TEAL,
    val fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA,
    val fontSize: FontSizeOption = FontSizeOption.NORMAL,
    val language: AppLanguage = AppLanguage.INDONESIAN
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_BOOK_ID = longPreferencesKey("active_book_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val FONT_OPTION = stringPreferencesKey("font_option")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val INITIAL_SEEDED = booleanPreferencesKey("initial_seeded")
        val CATEGORIES_V2_BACKFILLED = booleanPreferencesKey("categories_v2_backfilled")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
        val INPUT_TUTORIAL_COMPLETED = booleanPreferencesKey("input_tutorial_completed")
        val SETTINGS_TUTORIAL_COMPLETED = booleanPreferencesKey("settings_tutorial_completed")
        val WIDGET_BALANCE_SCOPE = stringPreferencesKey("widget_balance_scope")
        val HIDE_BALANCE = booleanPreferencesKey("hide_balance")
    }

    val activeBookId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_BOOK_ID]
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        ThemeMode.fromKey(prefs[Keys.THEME_MODE])
    }

    val appearanceConfig: Flow<AppearanceConfig> = context.dataStore.data.map { prefs ->
        AppearanceConfig(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            themePreset = ThemePreset.fromKey(prefs[Keys.THEME_PRESET]),
            fontOption = AppFontOption.fromKey(prefs[Keys.FONT_OPTION]),
            fontSize = FontSizeOption.fromKey(prefs[Keys.FONT_SIZE]),
            language = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
        )
    }

    val initialSeeded: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.INITIAL_SEEDED] ?: false
    }

    val categoriesV2Backfilled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.CATEGORIES_V2_BACKFILLED] ?: false
    }

    val githubRepo: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.GITHUB_REPO] ?: ""
    }

    val tutorialCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.TUTORIAL_COMPLETED] ?: false
    }

    val inputTutorialCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.INPUT_TUTORIAL_COMPLETED] ?: false
    }

    val settingsTutorialCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SETTINGS_TUTORIAL_COMPLETED] ?: false
    }

    val widgetBalanceScope: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.WIDGET_BALANCE_SCOPE] ?: SCOPE_ACTIVE_BOOK
    }

    val hideBalance: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.HIDE_BALANCE] ?: false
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

    suspend fun setThemePreset(preset: ThemePreset) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = preset.key
        }
    }

    suspend fun setFontOption(font: AppFontOption) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FONT_OPTION] = font.key
        }
    }

    suspend fun setFontSize(size: FontSizeOption) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FONT_SIZE] = size.key
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
        }
    }

    suspend fun setInitialSeeded(seeded: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INITIAL_SEEDED] = seeded
        }
    }

    suspend fun setCategoriesV2Backfilled(backfilled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CATEGORIES_V2_BACKFILLED] = backfilled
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

    suspend fun setInputTutorialCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INPUT_TUTORIAL_COMPLETED] = completed
        }
    }

    suspend fun setSettingsTutorialCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SETTINGS_TUTORIAL_COMPLETED] = completed
        }
    }

    suspend fun setWidgetBalanceScope(scope: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_BALANCE_SCOPE] = scope
        }
    }

    suspend fun setHideBalance(hidden: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIDE_BALANCE] = hidden
        }
    }

    companion object {
        const val SCOPE_ACTIVE_BOOK = "active"
        const val SCOPE_ALL_BOOKS = "all"
        const val SCOPE_BOOK_PREFIX = "book:"

        fun bookScope(bookId: Long): String = "$SCOPE_BOOK_PREFIX$bookId"
        fun parseBookId(scope: String): Long? =
            scope.removePrefix(SCOPE_BOOK_PREFIX).takeIf { scope.startsWith(SCOPE_BOOK_PREFIX) }?.toLongOrNull()
    }
}
