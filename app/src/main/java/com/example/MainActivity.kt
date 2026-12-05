package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserSessionManager
import com.example.data.AppThemeMode
import com.example.ui.BrowserScreen
import com.example.ui.theme.TubeWaveTheme

class MainActivity : ComponentActivity() {

  private lateinit var browserManager: BrowserSessionManager

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    browserManager = BrowserSessionManager.getInstance(applicationContext)

    setContent {
      val state by browserManager.state.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()

      LaunchedEffect(systemDark, state.themeMode) {
        if (state.themeMode == AppThemeMode.SYSTEM) {
          browserManager.onSystemDarkModeChanged(systemDark)
        }
      }

      LaunchedEffect(state.darkMode) {
        val barStyle =
          if (state.darkMode) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT,
            )
          }
        enableEdgeToEdge(
          statusBarStyle = barStyle,
          navigationBarStyle = barStyle,
        )
      }

      TubeWaveTheme(darkTheme = state.darkMode) {
        BrowserScreen(
          browserManager = browserManager,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }

  override fun onStart() {
    super.onStart()
    browserManager.ensureServiceStarted()
  }
}
