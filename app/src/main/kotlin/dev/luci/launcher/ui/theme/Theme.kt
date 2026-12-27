package dev.luci.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LuciColorScheme =
  darkColorScheme(
    primary = Color(0xFFFF6B45),
    onPrimary = Color(0xFF0A1424),
    surface = Color(0xFF0C1524),
    onSurface = Color(0xFFF3F6FC),
    background = Color.Transparent,
    onBackground = Color(0xFFF3F6FC),
  )

@Composable
fun LuciLauncherTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = LuciColorScheme,
    typography = Typography,
    content = content,
  )
}
