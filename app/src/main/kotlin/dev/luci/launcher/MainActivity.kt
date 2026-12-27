package dev.luci.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.data.DeviceTelemetry
import dev.luci.launcher.data.LauncherPrefs
import dev.luci.launcher.ui.LuciHomeRoot
import dev.luci.launcher.ui.theme.LuciLauncherTheme

class MainActivity : ComponentActivity() {
  private lateinit var prefs: LauncherPrefs
  private lateinit var appRepo: AppRepository
  private lateinit var telemetry: DeviceTelemetry
  private var homeIntentTrigger by mutableIntStateOf(0)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    dev.chrisbanes.haze.HazeFeatureFlags.isPlatformBackdropEnabled = true
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    prefs = LauncherPrefs(this)
    appRepo = AppRepository(this)
    telemetry = DeviceTelemetry(this)

    setContent {
      LuciLauncherTheme {
        LuciHomeRoot(
          prefs = prefs,
          appRepo = appRepo,
          telemetry = telemetry,
          homeTrigger = homeIntentTrigger,
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    if (intent.action == Intent.ACTION_MAIN) {
      homeIntentTrigger++
    }
  }
}
