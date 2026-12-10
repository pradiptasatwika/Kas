package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.local.AppLanguage

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.INDONESIAN }

/**
 * Lightweight instant-switch localization helper for KasFlo (Bahasa Indonesia <-> English).
 * Reads [LocalAppLanguage] so switching language in Settings immediately re-renders every
 * screen without recreating the Activity or losing scroll state.
 */
@Composable
fun tr(id: String, en: String): String =
    if (LocalAppLanguage.current == AppLanguage.ENGLISH) en else id

/**
 * Non-composable overload for ViewModels, formatters, and callbacks.
 */
fun tr(language: AppLanguage, id: String, en: String): String =
    if (language == AppLanguage.ENGLISH) en else id
