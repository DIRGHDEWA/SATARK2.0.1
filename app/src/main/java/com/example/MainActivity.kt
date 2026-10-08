package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.ui.SatarkApp
import com.example.ui.SatarkViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

  private val viewModel: SatarkViewModel by viewModels()
  private val authViewModel: com.example.ui.AuthViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    try {
      org.maplibre.android.MapLibre.getInstance(this)
    } catch (_: Throwable) {
      // Gracefully handle environments or device architectures where MapLibre native libs are unavailable
    }
    enableEdgeToEdge()
    setContent {
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      val darkTheme = when (themeMode) {
          com.example.data.repository.ThemeMode.LIGHT -> false
          com.example.data.repository.ThemeMode.DARK -> true
          com.example.data.repository.ThemeMode.SYSTEM_DEFAULT -> androidx.compose.foundation.isSystemInDarkTheme()
      }
      MyApplicationTheme(darkTheme = darkTheme) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          SatarkApp(viewModel = viewModel, authViewModel = authViewModel)
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.startShakeDetection()
  }

  override fun onPause() {
    super.onPause()
    viewModel.stopShakeDetection()
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
      val consumed = viewModel.onVolumeUpKeyPressed()
      if (consumed) return true
    }
    return super.onKeyDown(keyCode, event)
  }
}


