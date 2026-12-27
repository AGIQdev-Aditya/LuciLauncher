package dev.luci.launcher.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.luci.launcher.data.LauncherPrefs
import dev.luci.launcher.model.AccentPreset
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.BackdropStyle
import dev.luci.launcher.model.ClockStyle
import dev.luci.launcher.model.DockSurface
import dev.luci.launcher.model.DrawerMode
import dev.luci.launcher.model.GlassFinish
import dev.luci.launcher.model.HomeLayoutMode
import dev.luci.launcher.model.HomeWidgetStyle
import dev.luci.launcher.model.IconLook
import dev.luci.launcher.model.IconShapeStyle
import dev.luci.launcher.model.MotionProfile
import dev.luci.launcher.model.StudioSettings
import dev.luci.launcher.model.SwipeDownAction
import dev.luci.launcher.ui.components.luciPress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LuciStudioSheet(
  settings: StudioSettings,
  apps: List<AppEntry>,
  prefs: LauncherPrefs,
  accentColor: Color,
  onOpenDefaultHome: () -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onOpenUsageAccess: () -> Unit,
  onOpenAccessibility: () -> Unit,
  onOpenGameCube: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0C1524),
    contentColor = Color.White,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
          Text("Luci OS Studio", fontSize = 24.sp, fontWeight = FontWeight.Bold)
          Text(
            "Nothing × Pixel × One UI × iOS × Niagara",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
          )
        }
        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
      }

      Spacer(Modifier.height(16.dp))

      SegmentedStudioRow(
        title = "Home Mode",
        options = HomeLayoutMode.entries.map { it.label },
        selectedIndex = HomeLayoutMode.entries.indexOf(settings.homeLayout),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setHomeLayout(HomeLayoutMode.entries[it]) },
      )

      SegmentedStudioRow(
        title = "Home Widgets",
        options = HomeWidgetStyle.entries.map { it.label },
        selectedIndex = HomeWidgetStyle.entries.indexOf(settings.homeWidgetStyle),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setHomeWidgetStyle(HomeWidgetStyle.entries[it]) },
      )

      SegmentedStudioRow(
        title = "Backdrop",
        options = BackdropStyle.entries.map { it.label },
        selectedIndex = BackdropStyle.entries.indexOf(settings.backdrop),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setBackdrop(BackdropStyle.entries[it]) },
      )

      SegmentedStudioRow(
        title = "Clock Style",
        options = ClockStyle.entries.map { it.label },
        selectedIndex = ClockStyle.entries.indexOf(settings.clockStyle),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setClockStyle(ClockStyle.entries[it]) },
      )

      Text("Accent Tone", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AccentPreset.entries.forEach { preset ->
          val on = preset == settings.accent
          Box(
            modifier =
              Modifier.weight(1f)
                .height(42.dp)
                .clip(CircleShape)
                .background(Color(preset.argb))
                .border(
                  width = if (on) 3.dp else 1.dp,
                  color = if (on) Color.White else Color.White.copy(alpha = 0.2f),
                  shape = CircleShape,
                )
                .luciPress(settings.motion, settings.haptics, onClick = { prefs.setAccent(preset) }),
            contentAlignment = Alignment.Center,
          ) {
            Text(preset.label, color = Color(0xFF0A1424), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      SegmentedStudioRow(
        title = "Icon Shape",
        options = IconShapeStyle.entries.map { it.label },
        selectedIndex = IconShapeStyle.entries.indexOf(settings.iconShape),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setIconShape(IconShapeStyle.entries[it]) },
      )

      SegmentedStudioRow(
        title = "Icon Style",
        options = IconLook.entries.map { it.label },
        selectedIndex = IconLook.entries.indexOf(settings.iconLook),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setIconLook(IconLook.entries[it]) },
      )

      SegmentedStudioRow(
        title = "Dock Surface",
        options = DockSurface.entries.map { it.label },
        selectedIndex = DockSurface.entries.indexOf(settings.dockSurface),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setDockSurface(DockSurface.entries[it]) },
      )

      SegmentedStudioRow(
        title = "Glass Finish",
        options = GlassFinish.entries.map { it.label },
        selectedIndex = GlassFinish.entries.indexOf(settings.glassFinish),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setGlassFinish(GlassFinish.entries[it]) },
      )

      SegmentedStudioRow(
        title = "Default Drawer",
        options = DrawerMode.entries.map { it.label },
        selectedIndex = DrawerMode.entries.indexOf(settings.defaultDrawerMode),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setDrawerMode(DrawerMode.entries[it]) },
      )

      SegmentedStudioRow(
        title = "Motion Feel",
        options = MotionProfile.entries.map { it.label },
        selectedIndex = MotionProfile.entries.indexOf(settings.motion),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setMotion(MotionProfile.entries[it]) },
      )

      StudioToggleRow("Haptic Ticks", "Crisp spring & A–Z wave ticks", settings.haptics, accentColor) {
        prefs.setHaptics(it)
      }
      SegmentedStudioRow(
        title = "Swipe Down on Home (Left = Notifs · Right = Control)",
        options = SwipeDownAction.entries.map { it.label },
        selectedIndex = SwipeDownAction.entries.indexOf(settings.swipeDownAction),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setSwipeDownAction(SwipeDownAction.entries[it]) },
      )
      StudioToggleRow("Auto-Open Keyboard", "Pop keyboard immediately in drawer", settings.autoKeyboardOnSearch, accentColor) {
        prefs.setAutoKeyboard(it)
      }

      if (settings.hiddenKeys.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Text("HIDDEN APPS (${settings.hiddenKeys.size})", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        val map = apps.associateBy { it.componentKey }
        settings.hiddenKeys.forEach { key ->
          val label = map[key]?.label ?: key
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { prefs.toggleHidden(key) }
                .padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(label, Modifier.weight(1f), fontSize = 14.sp)
            Icon(Icons.Rounded.Visibility, "Unhide", tint = accentColor, modifier = Modifier.size(18.dp))
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Live Badges + Vivo Bypass GameCube + Default Home setup cards
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioActionCard(
          icon = Icons.Rounded.SwapHoriz,
          title = "Enable Bottom Quick-Switch (Usage Access)",
          subtitle = "Swipe left/right on the dock bar to flip between real recent apps",
          accentColor = accentColor,
          onClick = {
            onDismiss()
            onOpenUsageAccess()
          },
        )
        StudioActionCard(
          icon = Icons.Rounded.AccessibilityNew,
          title = "Enable Split Swipe-Down, Recents & Lock",
          subtitle = "Accessibility for Left=Notifications, Right=Control Center, /recents & lock",
          accentColor = accentColor,
          onClick = {
            onDismiss()
            onOpenAccessibility()
          },
        )
        StudioActionCard(
          icon = Icons.Rounded.NotificationsActive,
          title = "Enable Live Notification Dots & Inbox",
          subtitle = "Optional privacy-first permission for icon badges & Page -1 feed",
          accentColor = accentColor,
          onClick = {
            onDismiss()
            onOpenNotificationAccess()
          },
        )
        StudioActionCard(
          icon = Icons.Rounded.SportsEsports,
          title = "Vivo Direct-Drive / Bypass Charging (GameCube)",
          subtitle = "Kernel locks global bypass to Vivo PEM/Ultra Game Mode; add apps here",
          accentColor = Color(0xFF6EE7B7),
          onClick = {
            onDismiss()
            onOpenGameCube()
          },
        )
        StudioActionCard(
          icon = Icons.Rounded.Home,
          title = "Set Luci as Default Home (Vivo T4x)",
          subtitle = "Allow Background Power/Auto-start in Vivo Battery settings so it stays pinned",
          accentColor = accentColor,
          onClick = {
            onDismiss()
            onOpenDefaultHome()
          },
        )
      }
    }
  }
}

@Composable
private fun StudioActionCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  accentColor: Color,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(Color(0xFF15243A))
        .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(icon, null, tint = accentColor)
    Column(Modifier.weight(1f)) {
      Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
      Text(subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 11.5.sp)
    }
  }
}

@Composable
private fun SegmentedStudioRow(
  title: String,
  options: List<String>,
  selectedIndex: Int,
  accentColor: Color,
  settings: StudioSettings,
  onSelect: (Int) -> Unit,
) {
  Text(title, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .padding(top = 6.dp, bottom = 14.dp)
        .clip(CircleShape)
        .background(Color(0xFF070C15))
        .padding(4.dp),
  ) {
    options.forEachIndexed { idx, caption ->
      val on = idx == selectedIndex
      val bg by animateColorAsState(if (on) accentColor else Color.Transparent, label = caption)
      Box(
        modifier =
          Modifier.weight(1f)
            .height(40.dp)
            .clip(CircleShape)
            .background(bg)
            .luciPress(settings.motion, settings.haptics, onClick = { onSelect(idx) }),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = caption,
          color = if (on) Color(0xFF0A1424) else Color.White.copy(alpha = 0.85f),
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun StudioToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  accentColor: Color,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f)) {
      Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
      Text(subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color(0xFF0A1424),
          checkedTrackColor = accentColor,
        ),
    )
  }
}
