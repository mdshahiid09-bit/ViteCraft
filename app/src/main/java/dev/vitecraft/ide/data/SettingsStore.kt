package dev.vitecraft.ide.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "vitecraft_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_preset")
        val FONT_SIZE = intPreferencesKey("font_size_sp")
        val TAB_SIZE = intPreferencesKey("tab_size")
        val WORD_WRAP = booleanPreferencesKey("word_wrap")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val PORT = intPreferencesKey("localhost_port")
    }

    val settingsFlow: Flow<IdeSettings> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME] ?: ThemePreset.VSCODE_DARK.name
        val theme = runCatching { ThemePreset.valueOf(themeName) }.getOrDefault(ThemePreset.VSCODE_DARK)
        IdeSettings(
            themePreset = theme,
            fontSizeSp = (prefs[Keys.FONT_SIZE] ?: 14).coerceIn(11, 22),
            tabSize = prefs[Keys.TAB_SIZE] ?: 2,
            wordWrap = prefs[Keys.WORD_WRAP] ?: false,
            autoSave = prefs[Keys.AUTO_SAVE] ?: true,
            localhostPort = (prefs[Keys.PORT] ?: 8080).coerceIn(1024, 65535)
        )
    }

    suspend fun update(settings: IdeSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME] = settings.themePreset.name
            prefs[Keys.FONT_SIZE] = settings.fontSizeSp.coerceIn(11, 22)
            prefs[Keys.TAB_SIZE] = settings.tabSize
            prefs[Keys.WORD_WRAP] = settings.wordWrap
            prefs[Keys.AUTO_SAVE] = settings.autoSave
            prefs[Keys.PORT] = settings.localhostPort.coerceIn(1024, 65535)
        }
    }
}
