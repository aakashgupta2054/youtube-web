package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tubewave_prefs")

enum class AppThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

data class BrowserSettings(
  val keepScreenOn: Boolean = false,
  val adBlockEnabled: Boolean = true,
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
)

class BrowserPreferences(context: Context) {
  private val appContext = context.applicationContext

  private object Keys {
    val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    val AD_BLOCK = booleanPreferencesKey("ad_block_enabled")
    val DARK_MODE = booleanPreferencesKey("dark_mode")
    val THEME_MODE = stringPreferencesKey("theme_mode")
  }

  val settingsFlow: Flow<BrowserSettings> =
    appContext.dataStore.data.map { prefs ->
      val resolvedThemeMode =
        prefs[Keys.THEME_MODE]?.let { raw ->
          runCatching { AppThemeMode.valueOf(raw) }.getOrNull()
        }
          ?: prefs[Keys.DARK_MODE]?.let { legacyDark ->
            if (legacyDark) AppThemeMode.DARK else AppThemeMode.LIGHT
          }
          ?: AppThemeMode.SYSTEM

      BrowserSettings(
        keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
        adBlockEnabled = prefs[Keys.AD_BLOCK] ?: true,
        themeMode = resolvedThemeMode,
      )
    }

  suspend fun setKeepScreenOn(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
  }

  suspend fun setAdBlockEnabled(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.AD_BLOCK] = enabled }
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    appContext.dataStore.edit { prefs ->
      prefs[Keys.THEME_MODE] = mode.name
      prefs.remove(Keys.DARK_MODE)
    }
  }
}
