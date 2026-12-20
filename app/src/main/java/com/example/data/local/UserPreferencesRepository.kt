package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPreset
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sevenMusePrefs by preferencesDataStore(name = "sevenmuse_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DYNAMIC,
    val accentPreset: AccentPreset = AccentPreset.CYAN,
    val autoPlayNext: Boolean = true,
    val saveListeningHistory: Boolean = true,
    val highContrastGlass: Boolean = false,
    val showPreviewNotice: Boolean = true,
    val preferredLanguages: Set<String> = setOf("English", "Hindi", "Korean"),
    val listenerName: String = "Listener"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val SAVE_HISTORY = booleanPreferencesKey("save_listening_history")
        val HIGH_CONTRAST_GLASS = booleanPreferencesKey("high_contrast_glass")
        val SHOW_PREVIEW_NOTICE = booleanPreferencesKey("show_preview_notice")
        val PREFERRED_LANGUAGES = stringSetPreferencesKey("preferred_languages")
        val LISTENER_NAME = stringPreferencesKey("listener_name")
    }

    val preferencesFlow: Flow<UserPreferences> = context.sevenMusePrefs.data.map { prefs ->
        val theme = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
            ?: ThemeMode.DYNAMIC
        val accent = AccentPreset.entries.firstOrNull { it.name == prefs[Keys.ACCENT_PRESET] }
            ?: AccentPreset.CYAN
        UserPreferences(
            themeMode = theme,
            accentPreset = accent,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            saveListeningHistory = prefs[Keys.SAVE_HISTORY] ?: true,
            highContrastGlass = prefs[Keys.HIGH_CONTRAST_GLASS] ?: false,
            showPreviewNotice = prefs[Keys.SHOW_PREVIEW_NOTICE] ?: true,
            preferredLanguages = prefs[Keys.PREFERRED_LANGUAGES]
                ?: setOf("English", "Hindi", "Korean"),
            listenerName = prefs[Keys.LISTENER_NAME]?.takeIf { it.isNotBlank() } ?: "Listener"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sevenMusePrefs.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.sevenMusePrefs.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.sevenMusePrefs.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setSaveListeningHistory(enabled: Boolean) {
        context.sevenMusePrefs.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    suspend fun setHighContrastGlass(enabled: Boolean) {
        context.sevenMusePrefs.edit { it[Keys.HIGH_CONTRAST_GLASS] = enabled }
    }

    suspend fun setShowPreviewNotice(enabled: Boolean) {
        context.sevenMusePrefs.edit { it[Keys.SHOW_PREVIEW_NOTICE] = enabled }
    }

    suspend fun toggleLanguage(language: String) {
        context.sevenMusePrefs.edit { prefs ->
            val current = prefs[Keys.PREFERRED_LANGUAGES] ?: setOf("English", "Hindi", "Korean")
            val next = if (language in current && current.size > 1) {
                current - language
            } else {
                current + language
            }
            prefs[Keys.PREFERRED_LANGUAGES] = next
        }
    }

    suspend fun setListenerName(name: String) {
        val clean = name.trim().take(32)
        context.sevenMusePrefs.edit {
            it[Keys.LISTENER_NAME] = clean.ifBlank { "Listener" }
        }
    }
}
