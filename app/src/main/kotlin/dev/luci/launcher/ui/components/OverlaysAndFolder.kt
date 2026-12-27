package dev.luci.launcher.ui.components

import android.graphics.Rect
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.AppShortcutItem
import dev.luci.launcher.model.DeviceVitals
import dev.luci.launcher.model.HomeFolder
import dev.luci.launcher.model.StudioSettings
import dev.luci.launcher.ui.drawer.DrawerAppCell

private data class QuickToolItem(val label: String, val icon: ImageVector, val actionId: String)

private val QUICK_TOOLS =
  listOf(
    QuickToolItem("Alarms", Icons.Rounded.Alarm, "alarms"),
    QuickToolItem("Calculator", Icons.Rounded.Calculate, "calc"),
    QuickToolItem("Calendar", Icons.Rounded.CalendarMonth, "calendar"),
    QuickToolItem("Wi-Fi", Icons.Rounded.Wifi, "wifi"),
    QuickToolItem("Bluetooth", Icons.Rounded.Bluetooth, "bt"),
    QuickToolItem("Sound", Icons.AutoMirrored.Rounded.VolumeUp, "sound"),
    QuickToolItem("Display", Icons.Rounded.Brightness6, "display"),
    QuickToolItem("Bypass/Game", Icons.Rounded.SportsEsports, "gamecube"),
    QuickToolItem("Wallpaper", Icons.Rounded.Wallpaper, "wallpaper"),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickToolsSheet(
  vitals: DeviceVitals,
  recentApps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  appRepo: AppRepository,
  accentColor: Color,
  settings: StudioSettings,
  onToggleTorch: () -> Unit,
  onLaunchRecent: (AppEntry) -> Unit,
  onAction: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0E1828),
    contentColor = Color.White,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Quick Tools", Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
      }
      if (recentApps.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Text("RECENT APPS", color = accentColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(8.dp))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .background(Color.White.copy(alpha = 0.06f))
              .padding(horizontal = 10.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          recentApps.take(5).forEach { entry ->
            Column(
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    onDismiss()
                    onLaunchRecent(entry)
                  }
                  .padding(vertical = 4.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              AppIconView(
                app = entry,
                appRepo = appRepo,
                iconLook = settings.iconLook,
                iconShape = settings.iconShape,
                accentColor = accentColor,
                badgeCount = badgeCounts[entry.packageName] ?: 0,
                size = 44.dp,
              )
              Spacer(Modifier.height(4.dp))
              Text(entry.label, color = Color.White.copy(alpha = 0.9f), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
      Spacer(Modifier.height(12.dp))

      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(18.dp))
              .background(if (vitals.isTorchOn) accentColor else Color.White.copy(alpha = 0.08f))
              .luciPress(settings.motion, settings.haptics, onClick = onToggleTorch)
              .padding(vertical = 14.dp, horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            Icons.Rounded.FlashlightOn,
            null,
            tint = if (vitals.isTorchOn) Color(0xFF0A1424) else accentColor,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (vitals.isTorchOn) "Torch ON" else "Flashlight",
            color = if (vitals.isTorchOn) Color(0xFF0A1424) else Color.White,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Row(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(18.dp))
              .background(Color.White.copy(alpha = 0.08f))
              .luciPress(
                settings.motion,
                settings.haptics,
                onClick = {
                  onDismiss()
                  onAction("recents")
                },
              )
              .padding(vertical = 14.dp, horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(Icons.Rounded.History, null, tint = accentColor)
          Spacer(Modifier.width(8.dp))
          Text("System Recents", color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      Spacer(Modifier.height(14.dp))
      for (row in QUICK_TOOLS.chunked(3)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          row.forEach { tool ->
            Column(
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(20.dp))
                  .background(Color(0xFF17263C))
                  .luciPress(
                    settings.motion,
                    settings.haptics,
                    onClick = {
                      onDismiss()
                      onAction(tool.actionId)
                    },
                  )
                  .padding(vertical = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(tool.icon, null, tint = accentColor)
              Spacer(Modifier.height(8.dp))
              Text(tool.label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
        Spacer(Modifier.height(10.dp))
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DockPickerSheet(
  slotIndex: Int,
  apps: List<AppEntry>,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  onSelectApp: (String?) -> Unit,
  onDismiss: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val filtered = remember(apps, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) apps else apps.filter { it.label.lowercase().contains(q) }
  }
  val currentPin = settings.dockPins[slotIndex]

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0E1828),
    contentColor = Color.White,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp).imePadding()) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Dock Slot ${slotIndex + 1}", Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
      }
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        placeholder = { Text("Pick an app for this dock slot…", color = Color.White.copy(alpha = 0.55f)) },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = accentColor,
            focusedBorderColor = accentColor,
            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
          ),
      )
      TextButton(onClick = { onSelectApp(null); onDismiss() }) {
        Text("Reset to smart OS default", color = accentColor)
      }
      LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
        items(filtered, key = { it.componentKey }) { app ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onSelectApp(app.componentKey)
                  onDismiss()
                }
                .padding(vertical = 10.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AppIconView(app, appRepo, settings.iconLook, settings.iconShape, accentColor, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Text(app.label, Modifier.weight(1f), fontSize = 15.sp, color = Color.White)
            if (currentPin == app.componentKey) {
              Icon(Icons.Rounded.Check, null, tint = accentColor)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextSheet(
  entry: AppEntry,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  onLaunchShortcut: (AppShortcutItem) -> Unit,
  onToggleHomePin: () -> Unit,
  onPinToDock: (Int) -> Unit,
  onToggleFolder: (String) -> Unit,
  onOpenAppInfo: () -> Unit,
  onToggleHide: () -> Unit,
  onUninstall: () -> Unit,
  onDismiss: () -> Unit,
) {
  val shortcuts by
    produceState<List<AppShortcutItem>>(initialValue = emptyList(), key1 = entry.componentKey) {
      value = appRepo.queryShortcuts(entry.packageName, entry.userHandle)
    }
  var showPinMenu by remember { mutableStateOf(false) }
  val isOnHome = settings.homePinnedSlots.containsValue(entry.componentKey) || entry.componentKey in settings.homePinnedKeys

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0E1828),
    contentColor = Color.White,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        AppIconView(entry, appRepo, settings.iconLook, settings.iconShape, accentColor, size = 48.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
          Text(entry.label, fontSize = 20.sp, fontWeight = FontWeight.Bold)
          Text(entry.category.title, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
      }

      if (shortcuts.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        Text("APP SHORTCUTS", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        shortcuts.forEach { sc ->
          ContextActionRow(
            title = sc.longLabel ?: sc.shortLabel,
            icon = Icons.Rounded.PushPin,
            tint = accentColor,
            onClick = {
              onLaunchShortcut(sc)
              onDismiss()
            },
          )
        }
      }

      Spacer(Modifier.height(12.dp))
      ContextActionRow(
        title = if (isOnHome) "Remove from Home Screen" else "Add to Home Screen",
        icon = Icons.Rounded.Home,
        tint = accentColor,
        onClick = {
          onToggleHomePin()
          onDismiss()
        },
      )
      ContextActionRow(
        title = if (showPinMenu) "Choose Dock Slot (1–5)…" else "Pin to Dock",
        icon = Icons.Rounded.PushPin,
        tint = accentColor,
        onClick = { showPinMenu = !showPinMenu },
      )

      if (showPinMenu) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          repeat(5) { idx ->
            Box(
              modifier =
                Modifier.weight(1f)
                  .clip(CircleShape)
                  .background(accentColor.copy(alpha = 0.18f))
                  .clickable {
                    onPinToDock(idx)
                    onDismiss()
                  }
                  .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text("#${idx + 1}", color = accentColor, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      Spacer(Modifier.height(6.dp))
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        settings.quickFolders.forEach { folder ->
          val inside = entry.componentKey in folder.componentKeys
          Row(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (inside) Color(folder.colorArgb).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                .clickable { onToggleFolder(folder.id) }
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              if (inside) Icons.Rounded.Check else Icons.Rounded.Folder,
              null,
              tint = Color(folder.colorArgb),
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(folder.name, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }

      Spacer(Modifier.height(10.dp))
      ContextActionRow("App Info", Icons.Rounded.Info, Color.White) {
        onOpenAppInfo()
        onDismiss()
      }
      ContextActionRow(
        if (entry.componentKey in settings.hiddenKeys) "Unhide from Drawer" else "Hide from Drawer",
        Icons.Rounded.VisibilityOff,
        Color.White,
      ) {
        onToggleHide()
        onDismiss()
      }
      ContextActionRow("Uninstall", Icons.Rounded.DeleteOutline, Color(0xFFFF7B72)) {
        onUninstall()
        onDismiss()
      }
    }
  }
}

@Composable
private fun ContextActionRow(
  title: String,
  icon: ImageVector,
  tint: Color,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 11.dp, horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
    Spacer(Modifier.width(12.dp))
    Text(title, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneUiFolderOverlay(
  folder: HomeFolder,
  allApps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onToggleAppInFolder: (String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var editing by remember { mutableStateOf(false) }
  val appMap = remember(allApps) { allApps.associateBy { it.componentKey } }
  val folderApps = folder.componentKeys.mapNotNull { appMap[it] }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0E1828),
    contentColor = Color.White,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(folder.colorArgb)))
        Spacer(Modifier.width(10.dp))
        Text(folder.name, Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        TextButton(onClick = { editing = !editing }) {
          Text(if (editing) "Done" else "+ Edit Apps", color = accentColor)
        }
        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
      }

      Spacer(Modifier.height(12.dp))

      if (editing) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
          items(allApps, key = { it.componentKey }) { app ->
            val inside = app.componentKey in folder.componentKeys
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onToggleAppInFolder(folder.id, app.componentKey) }
                  .padding(vertical = 8.dp, horizontal = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AppIconView(app, appRepo, settings.iconLook, settings.iconShape, accentColor, size = 36.dp)
              Spacer(Modifier.width(12.dp))
              Text(app.label, Modifier.weight(1f), color = Color.White, fontSize = 15.sp)
              if (inside) Icon(Icons.Rounded.Check, null, tint = Color(folder.colorArgb))
            }
          }
        }
      } else if (folderApps.isEmpty()) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .background(Color.White.copy(alpha = 0.06f))
              .clickable { editing = true }
              .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("Folder is empty — tap '+ Edit Apps' to populate it", color = Color.White.copy(alpha = 0.7f))
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(4),
          contentPadding = PaddingValues(vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
        ) {
          items(folderApps, key = { it.componentKey }) { app ->
            DrawerAppCell(
              entry = app,
              badgeCount = badgeCounts[app.packageName] ?: 0,
              settings = settings,
              appRepo = appRepo,
              accentColor = accentColor,
              onLaunch = { e, v, b ->
                onDismiss()
                onLaunchApp(e, v, b)
              },
              onLongPress = { onToggleAppInFolder(folder.id, app.componentKey) },
            )
          }
        }
      }
    }
  }
}

@Composable
fun EditNoteDialog(
  initialNote: String,
  accentColor: Color,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember { mutableStateOf(initialNote) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0E1828),
    titleContentColor = Color.White,
    textContentColor = Color.White,
    title = { Text("Pin Focus Note") },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(160) },
        placeholder = { Text("e.g. Finish Python Day 2 + Lab", color = Color.White.copy(alpha = 0.5f)) },
        singleLine = false,
        maxLines = 4,
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = accentColor,
            cursorColor = accentColor,
          ),
      )
    },
    confirmButton = {
      TextButton(onClick = { onSave(text.trim()); onDismiss() }) {
        Text("Save", color = accentColor)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = Color.White.copy(alpha = 0.7f)) }
    },
  )
}
