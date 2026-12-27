package dev.luci.launcher.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.luci.launcher.model.DeviceVitals
import dev.luci.launcher.model.StudioSettings
import java.util.Locale
import kotlin.math.abs

@Composable
fun DynamicPill(
  vitals: DeviceVitals,
  unreadCount: Int,
  settings: StudioSettings,
  accentColor: Color,
  hazeState: HazeState,
  onToggleTorch: () -> Unit,
  onAction: (String) -> Unit,
  onOpenStudio: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }

  val statusText =
    remember(vitals, unreadCount) {
      when {
        vitals.isTorchOn -> "Torch On · ${vitals.batteryPercent}%"
        vitals.isBypassLikely -> "Bypass Active · ${vitals.batteryPercent}% · ${vitals.batteryTempC.toInt()}°C"
        vitals.isCharging -> {
          val w = String.format(Locale.US, "%.1fW", vitals.watts)
          "Charging ${vitals.batteryPercent}% · $w"
        }
        vitals.isPluggedIn -> "${vitals.pluggedSource} (0W) · ${vitals.batteryPercent}%"
        unreadCount > 0 -> "$unreadCount unread · ${vitals.batteryPercent}% · ${vitals.wifiLabel}"
        else -> "${vitals.batteryPercent}% · ${vitals.batteryTempC.toInt()}°C · ${vitals.wifiLabel}"
      }
    }

  val shape = RoundedCornerShape(if (expanded) 26.dp else 999.dp)
  val pillInteraction = remember { MutableInteractionSource() }
  val rimBrush = rememberGlassRimBrush(settings.glassFinish)

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = if (expanded) 2.dp else 44.dp)
        .animateContentSize(spring(dampingRatio = 0.76f, stiffness = 440f)),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.then(if (expanded) Modifier.fillMaxWidth() else Modifier)
          .luciGlass(
            hazeState = hazeState,
            shape = shape,
            finish = settings.glassFinish,
            role = if (expanded) GlassRole.OVERLAY else GlassRole.LENS,
            pressedScale = 0.97f,
            interactionSource = pillInteraction,
          )
          .then(
            if (vitals.isTorchOn || vitals.isBypassLikely) {
              Modifier.border(0.85.dp, accentColor.copy(alpha = 0.75f), shape)
            } else {
              Modifier.border(0.75.dp, rimBrush, shape)
            }
          )
          .clickable(interactionSource = pillInteraction, indication = null) { expanded = !expanded }
          .padding(horizontal = 14.dp, vertical = if (expanded) 13.dp else 7.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector =
            when {
              vitals.isTorchOn -> Icons.Rounded.FlashlightOn
              vitals.isBypassLikely -> Icons.Rounded.Bolt
              vitals.isCharging -> Icons.Rounded.BatteryChargingFull
              unreadCount > 0 -> Icons.Rounded.NotificationsActive
              else -> Icons.Rounded.BatteryStd
            },
          contentDescription = null,
          tint =
            if (vitals.isBypassLikely) Color(0xFF6EE7B7)
            else accentColor,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = statusText,
          color = Color.White,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (expanded) {
          Spacer(Modifier.weight(1f))
          Icon(
            Icons.Rounded.KeyboardArrowUp,
            contentDescription = "Collapse",
            tint = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
          )
        }
      }

      if (expanded) {
        Spacer(Modifier.height(12.dp))

        // Live Power Telemetry bar
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(Color.White.copy(alpha = 0.07f))
              .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text =
                when {
                  vitals.isBypassLikely -> "Direct-Drive Bypass Active"
                  vitals.isCharging -> "${vitals.pluggedSource} · +${abs(vitals.currentMa)} mA"
                  vitals.isPluggedIn -> "${vitals.pluggedSource} (0W) · ${vitals.currentMa} mA"
                  else -> "Battery Drain · ${vitals.currentMa} mA"
                },
              color = if (vitals.isBypassLikely) Color(0xFF6EE7B7) else Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            val ddcText =
              vitals.ddcGameLabel?.let { "DDC: $it" }
                ?: "${vitals.ddcGameCount} Direct-Drive app(s)"
            Text(
              text =
                "${String.format(Locale.US, "%.2f", vitals.voltageMv / 1000f)}V · ${vitals.batteryTempC}°C · Game ${if (vitals.isGameMode) "ON" else "OFF"} · $ddcText",
              color = Color.White.copy(alpha = 0.68f),
              fontSize = 11.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            modifier =
              Modifier.clip(CircleShape)
                .background(Color(0x88060C18))
                .border(0.7.dp, accentColor.copy(alpha = 0.55f), CircleShape)
                .clickable {
                  expanded = false
                  onAction("gamecube")
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.SportsEsports, null, tint = accentColor, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Bypass", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }

        Spacer(Modifier.height(10.dp))

        // Quick Pill Actions
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PillControlBtn(
            label = if (vitals.isTorchOn) "Torch ON" else "Torch",
            icon = if (vitals.isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            active = vitals.isTorchOn,
            accentColor = accentColor,
            settings = settings,
            onClick = onToggleTorch,
            modifier = Modifier.weight(1f),
          )
          PillControlBtn(
            label = "Wi-Fi",
            icon = Icons.Rounded.Wifi,
            active = vitals.wifiLabel == "Wi-Fi",
            accentColor = accentColor,
            settings = settings,
            onClick = {
              expanded = false
              onAction("wifi")
            },
            modifier = Modifier.weight(1f),
          )
          PillControlBtn(
            label = "BT",
            icon = Icons.Rounded.Bluetooth,
            active = false,
            accentColor = accentColor,
            settings = settings,
            onClick = {
              expanded = false
              onAction("bt")
            },
            modifier = Modifier.weight(1f),
          )
          PillControlBtn(
            label = "Sound",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            active = false,
            accentColor = accentColor,
            settings = settings,
            onClick = {
              expanded = false
              onAction("sound")
            },
            modifier = Modifier.weight(1f),
          )
          PillControlBtn(
            label = "Studio",
            icon = Icons.Rounded.Tune,
            active = false,
            accentColor = accentColor,
            settings = settings,
            onClick = {
              expanded = false
              onOpenStudio()
            },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun PillControlBtn(
  label: String,
  icon: ImageVector,
  active: Boolean,
  accentColor: Color,
  settings: StudioSettings,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .background(if (active) accentColor else Color.White.copy(alpha = 0.08f))
        .luciPress(settings.motion, settings.haptics, onClick = onClick)
        .padding(vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (active) Color(0xFF0A1424) else Color.White,
      modifier = Modifier.size(18.dp),
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = label,
      color = if (active) Color(0xFF0A1424) else Color.White.copy(alpha = 0.85f),
      fontSize = 10.5.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
    )
  }
}
