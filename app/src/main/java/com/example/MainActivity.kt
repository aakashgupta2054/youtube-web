package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.browser.BrowserSessionManager
import com.example.ui.BrowserScreen
import com.example.ui.theme.TubeWaveTheme

class MainActivity : ComponentActivity() {

  private lateinit var browserManager: BrowserSessionManager

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    browserManager = BrowserSessionManager.getInstance(applicationContext)

    setContent {
      TubeWaveTheme(darkTheme = true) {
        BrowserScreen(
          browserManager = browserManager,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }

  override fun onStart() {
    super.onStart()
    if (browserManager.state.value.backgroundPlayEnabled) {
      browserManager.ensureServiceStarted()
    }
  }
}
