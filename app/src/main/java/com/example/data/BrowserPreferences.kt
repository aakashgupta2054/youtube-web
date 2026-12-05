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
  val backgroundPlayEnabled: Boolean = true,
  val desktopMode: Boolean = false,
  val keepScreenOn: Boolean = false,
  val adBlockEnabled: Boolean = true,
)

class BrowserPreferences(context: Context) {
  private val appContext = context.applicationContext

  private object Keys {
    val BACKGROUND_PLAY = booleanPreferencesKey("background_play_enabled")
    val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
    val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    val AD_BLOCK = booleanPreferencesKey("ad_block_enabled")
  }

  val settingsFlow: Flow<BrowserSettings> =
    appContext.dataStore.data.map { prefs ->
      BrowserSettings(
        backgroundPlayEnabled = prefs[Keys.BACKGROUND_PLAY] ?: true,
        desktopMode = prefs[Keys.DESKTOP_MODE] ?: false,
        keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
        adBlockEnabled = prefs[Keys.AD_BLOCK] ?: true,
      )
    }

  suspend fun setBackgroundPlayEnabled(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.BACKGROUND_PLAY] = enabled }
  }

  suspend fun setDesktopMode(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.DESKTOP_MODE] = enabled }
  }

  suspend fun setKeepScreenOn(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
  }

  suspend fun setAdBlockEnabled(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.AD_BLOCK] = enabled }
  }
}
