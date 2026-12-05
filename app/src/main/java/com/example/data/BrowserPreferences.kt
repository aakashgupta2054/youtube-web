package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tubewave_prefs")

data class BrowserSettings(
  val keepScreenOn: Boolean = false,
  val adBlockEnabled: Boolean = true,
  val darkMode: Boolean = true,
)

class BrowserPreferences(context: Context) {
  private val appContext = context.applicationContext

  private object Keys {
    val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    val AD_BLOCK = booleanPreferencesKey("ad_block_enabled")
    val DARK_MODE = booleanPreferencesKey("dark_mode")
  }

  val settingsFlow: Flow<BrowserSettings> =
    appContext.dataStore.data.map { prefs ->
      BrowserSettings(
        keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
        adBlockEnabled = prefs[Keys.AD_BLOCK] ?: true,
        darkMode = prefs[Keys.DARK_MODE] ?: true,
      )
    }

  suspend fun setKeepScreenOn(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
  }

  suspend fun setAdBlockEnabled(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.AD_BLOCK] = enabled }
  }

  suspend fun setDarkMode(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.DARK_MODE] = enabled }
  }
}
