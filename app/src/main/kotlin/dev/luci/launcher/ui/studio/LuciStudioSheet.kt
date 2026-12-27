package dev.luci.launcher.ui.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.data.LauncherPrefs
import dev.luci.launcher.model.AccentPreset
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.BackdropStyle
import dev.luci.launcher.model.ClockStyle
import dev.luci.launcher.model.DockSurface
import dev.luci.launcher.model.DrawerMode
import dev.luci.launcher.model.GlassFinish
import dev.luci.launcher.model.HomeFolder
import dev.luci.launcher.model.HomeLayoutMode
import dev.luci.launcher.model.HomeWidgetStyle
import dev.luci.launcher.model.IconLook
import dev.luci.launcher.model.IconShapeStyle
import dev.luci.launcher.model.MotionProfile
import dev.luci.launcher.model.StudioSettings
import dev.luci.launcher.model.SwipeDownAction
import dev.luci.launcher.ui.components.AppIconView
import dev.luci.launcher.ui.components.GlassRole
import dev.luci.launcher.ui.components.luciGlass
import dev.luci.launcher.ui.components.luciLiquidGlass
import dev.luci.launcher.ui.components.luciPress

private enum class StudioTab(val title: String, val icon: ImageVector) {
  APPEARANCE("Look", Icons.Rounded.Palette),
  HOME("Home", Icons.Rounded.Home),
  FOLDERS("Folders", Icons.Rounded.FolderOpen),
  CONTROLS("OS", Icons.Rounded.TouchApp),
}

@Composable
fun LuciStudioSheet(
  settings: StudioSettings,
  apps: List<AppEntry>,
  prefs: LauncherPrefs,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
  hasUsageAccess: Boolean,
  hasAccessibility: Boolean,
  hasNotifAccess: Boolean,
  onSyncSystemWallpaper: () -> Unit,
  onOpenDefaultHome: () -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onOpenUsageAccess: () -> Unit,
  onOpenAccessibility: () -> Unit,
  onOpenGameCube: () -> Unit,
  onDismiss: () -> Unit,
) {
  var activeTab by remember { mutableIntStateOf(0) }
  val sheetShape = remember { RoundedCornerShape(0.dp) }
  val plateauShape = remember { RoundedCornerShape(28.dp) }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .drawBackdrop(
          backdrop = backdrop,
          shape = { sheetShape },
          effects = {
            vibrancy()
            blur(44.dp.toPx(), TileMode.Mirror)
          },
          onDrawSurface = {
            drawRect(Color(0x520C1628))
            drawRect(Color(0x18FFFFFF))
          },
        )
        .pointerInput(Unit) {}
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 12.dp, vertical = 6.dp),
  ) {
    // Top Frosted Settings Header + Tab Bar
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .luciLiquidGlass(
            backdrop = backdrop,
            shape = plateauShape,
            tintColor = Color(0x28FFFFFF),
            useBubbleDome = false,
            blurRadius = 24.dp,
            refractionHeight = 14.dp,
            refractionAmount = 22.dp,
            chromaticAberration = true,
            highlightWidth = 0.7.dp,
            highlightAlpha = 0.56f,
            shadowRadius = 14.dp,
            shadowAlpha = 0.14f,
          )
          .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Tune, null, tint = accentColor, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
          Text("Luci OS Settings", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
          Text(
            "Glass · Workspace · Self-Editable Folders · OS Controls",
            color = Color.White.copy(alpha = 0.68f),
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Box(
          modifier =
            Modifier.size(38.dp)
              .luciGlass(backdrop = backdrop, shape = CircleShape, finish = GlassFinish.CRYSTAL, role = GlassRole.LENS)
              .clickable(onClick = onDismiss),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Close, "Close Settings", tint = Color.White, modifier = Modifier.size(18.dp))
        }
      }

      Spacer(Modifier.height(12.dp))

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .luciGlass(backdrop = backdrop, shape = CircleShape, finish = GlassFinish.CRYSTAL, role = GlassRole.LENS)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        StudioTab.entries.forEachIndexed { idx, tab ->
          val selected = idx == activeTab
          val pillBg by animateColorAsState(if (selected) accentColor else Color.Transparent, label = tab.title)
          Row(
            modifier =
              Modifier.weight(1f)
                .height(38.dp)
                .clip(CircleShape)
                .background(pillBg)
                .luciPress(settings.motion, settings.haptics, onClick = { activeTab = idx }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              tab.icon,
              contentDescription = null,
              tint = if (selected) Color(0xFF0A1424) else Color.White.copy(alpha = 0.86f),
              modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
              text = tab.title,
              color = if (selected) Color(0xFF0A1424) else Color.White.copy(alpha = 0.88f),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    // Clean Single-Layer Content Area (eliminates nested quadruple glass borders!)
    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .padding(top = 8.dp)
    ) {
      AnimatedContent(
        targetState = StudioTab.entries[activeTab],
        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
        label = "StudioTabBody",
      ) { tab ->
        when (tab) {
          StudioTab.APPEARANCE ->
            AppearanceTabBody(
              settings = settings,
              prefs = prefs,
              accentColor = accentColor,
              backdrop = backdrop,
              onSyncSystemWallpaper = onSyncSystemWallpaper,
            )

          StudioTab.HOME ->
            HomeAndIconsTabBody(
              settings = settings,
              prefs = prefs,
              accentColor = accentColor,
              backdrop = backdrop,
            )

          StudioTab.FOLDERS ->
            FoldersAndAppsTabBody(
              settings = settings,
              apps = apps,
              prefs = prefs,
              appRepo = appRepo,
              accentColor = accentColor,
              backdrop = backdrop,
            )

          StudioTab.CONTROLS ->
            ControlsAndOsTabBody(
              settings = settings,
              prefs = prefs,
              accentColor = accentColor,
              backdrop = backdrop,
              hasUsageAccess = hasUsageAccess,
              hasAccessibility = hasAccessibility,
              hasNotifAccess = hasNotifAccess,
              onOpenDefaultHome = {
                onDismiss()
                onOpenDefaultHome()
              },
              onOpenNotificationAccess = {
                onDismiss()
                onOpenNotificationAccess()
              },
              onOpenUsageAccess = {
                onDismiss()
                onOpenUsageAccess()
              },
              onOpenAccessibility = {
                onDismiss()
                onOpenAccessibility()
              },
              onOpenGameCube = {
                onDismiss()
                onOpenGameCube()
              },
            )
        }
      }
    }
  }
}

@Composable
private fun AppearanceTabBody(
  settings: StudioSettings,
  prefs: LauncherPrefs,
  accentColor: Color,
  backdrop: Backdrop,
  onSyncSystemWallpaper: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "LIQUID GLASS & BACKDROP", accentColor = accentColor) {
      SegmentedStudioRow(
        title = "Glass Finish",
        badge = if (settings.glassFinish == GlassFinish.BUBBLE) "2D Bubble" else settings.glassFinish.label,
        options = GlassFinish.entries.map { it.label },
        selectedIndex = GlassFinish.entries.indexOf(settings.glassFinish),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setGlassFinish(GlassFinish.entries[it]) },
      )

      Text("Backdrop Style", color = Color.White.copy(alpha = 0.80f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        BackdropStyle.entries.forEach { style ->
          val active = style == settings.backdrop
          val swatchColors =
            when (style) {
              BackdropStyle.PRISM -> listOf(Color(0xFF4F46E5), Color(0xFFEC4899), Color(0xFFF59E0B))
              BackdropStyle.DUSK -> listOf(Color(0xFF1E3A5F), Color(0xFFFF6B45))
              BackdropStyle.ORBIT -> listOf(Color(0xFF1F1C36), Color(0xFF8ACAFF))
              BackdropStyle.DOT_FIELD -> listOf(Color(0xFF111318), Color(0xFF6EE7B7))
              BackdropStyle.PHONE -> listOf(Color(0xFF334155), Color(0xFF94A3B8))
            }
          Column(
            modifier =
              Modifier.width(74.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (active) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
                .border(if (active) 1.5.dp else 0.7.dp, if (active) accentColor else Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                .clickable { prefs.setBackdrop(style) }
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(androidx.compose.ui.graphics.Brush.linearGradient(swatchColors))
                  .border(0.8.dp, Color.White.copy(alpha = 0.45f), CircleShape)
            )
            Spacer(Modifier.height(5.dp))
            Text(
              text = style.label,
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
            )
          }
        }
      }
      Spacer(Modifier.height(12.dp))
      StudioActionCard(
        icon = Icons.Rounded.Wallpaper,
        title = "Sync Wallpaper to System",
        subtitle = "Fixes Recents & Lock screen showing Vivo’s default wallpaper",
        badgeText = "Sync Now",
        accentColor = accentColor,
        backdrop = backdrop,
        onClick = onSyncSystemWallpaper,
      )
    }

    GlassSettingGroupCard(backdrop = backdrop, title = "CLOCK & ACCENT COLOR", accentColor = accentColor) {
      SegmentedStudioRow(
        title = "Clock Typography",
        options = ClockStyle.entries.map { it.label },
        selectedIndex = ClockStyle.entries.indexOf(settings.clockStyle),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setClockStyle(ClockStyle.entries[it]) },
      )
      Text("Accent Tone", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
      Spacer(Modifier.height(8.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AccentPreset.entries.forEach { preset ->
          val on = preset == settings.accent
          Box(
            modifier =
              Modifier.weight(1f)
                .height(40.dp)
                .clip(CircleShape)
                .background(Color(preset.argb))
                .border(
                  width = if (on) 2.5.dp else 1.dp,
                  color = if (on) Color.White else Color.White.copy(alpha = 0.22f),
                  shape = CircleShape,
                )
                .luciPress(settings.motion, settings.haptics, onClick = { prefs.setAccent(preset) }),
            contentAlignment = Alignment.Center,
          ) {
            Text(preset.label, color = Color(0xFF0A1424), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun HomeAndIconsTabBody(
  settings: StudioSettings,
  prefs: LauncherPrefs,
  accentColor: Color,
  backdrop: Backdrop,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "HOME & DOCK ARCHITECTURE", accentColor = accentColor) {
      SegmentedStudioRow(
        title = "Home Layout Style",
        options = HomeLayoutMode.entries.map { it.label },
        selectedIndex = HomeLayoutMode.entries.indexOf(settings.homeLayout),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setHomeLayout(HomeLayoutMode.entries[it]) },
      )
      SegmentedStudioRow(
        title = "Center Home Mode",
        badge = if (settings.homeWidgetStyle == HomeWidgetStyle.MINIMAL) "Clean" else settings.homeWidgetStyle.label,
        options = HomeWidgetStyle.entries.map { it.label },
        selectedIndex = HomeWidgetStyle.entries.indexOf(settings.homeWidgetStyle),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setHomeWidgetStyle(HomeWidgetStyle.entries[it]) },
      )
      SegmentedStudioRow(
        title = "Dock Bar Style",
        options = DockSurface.entries.map { it.label },
        selectedIndex = DockSurface.entries.indexOf(settings.dockSurface),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setDockSurface(DockSurface.entries[it]) },
      )
    }

    GlassSettingGroupCard(backdrop = backdrop, title = "ICON RENDERING", accentColor = accentColor) {
      SegmentedStudioRow(
        title = "Icon Look",
        options = IconLook.entries.map { it.label },
        selectedIndex = IconLook.entries.indexOf(settings.iconLook),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setIconLook(IconLook.entries[it]) },
      )
      SegmentedStudioRow(
        title = "Icon Shape Geometry",
        options = IconShapeStyle.entries.map { it.label },
        selectedIndex = IconShapeStyle.entries.indexOf(settings.iconShape),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setIconShape(IconShapeStyle.entries[it]) },
      )
    }
  }
}

@Composable
private fun FoldersAndAppsTabBody(
  settings: StudioSettings,
  apps: List<AppEntry>,
  prefs: LauncherPrefs,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
) {
  val appMap = remember(apps) { apps.associateBy { it.componentKey } }
  var editingFolderId by remember { mutableStateOf<String?>(null) }
  var renamingFolderId by remember { mutableStateOf<String?>(null) }
  var renameText by remember { mutableStateOf("") }
  var creatingFolder by remember { mutableStateOf(false) }
  var newFolderName by remember { mutableStateOf("") }
  var appSearch by remember { mutableStateOf("") }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier =
          Modifier.weight(1f)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.24f))
            .border(1.dp, accentColor.copy(alpha = 0.55f), CircleShape)
            .clickable { creatingFolder = !creatingFolder }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(Icons.Rounded.Add, null, tint = accentColor, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("New Folder", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
      }
      Row(
        modifier =
          Modifier.weight(1f)
            .luciGlass(backdrop = backdrop, shape = CircleShape, finish = GlassFinish.CRYSTAL, role = GlassRole.LENS)
            .clickable { prefs.applySuggestedFolders(AppRepository.buildSuggestedFolders(apps)) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = accentColor, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Clean Auto-Sort", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
      }
    }

    AnimatedVisibility(visible = creatingFolder) {
      GlassSettingGroupCard(backdrop = backdrop, title = "CREATE FOLDER", accentColor = accentColor) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier =
              Modifier.weight(1f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            if (newFolderName.isEmpty()) {
              Text("Folder name (e.g. Coding, Banking)…", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp)
            }
            BasicTextField(
              value = newFolderName,
              onValueChange = { newFolderName = it },
              singleLine = true,
              cursorBrush = SolidColor(accentColor),
              textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
              modifier = Modifier.fillMaxWidth(),
            )
          }
          Box(
            modifier =
              Modifier.clip(CircleShape)
                .background(accentColor)
                .clickable {
                  prefs.createFolder(newFolderName, AccentPreset.entries.random().argb)
                  newFolderName = ""
                  creatingFolder = false
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
          ) {
            Text("Create", color = Color(0xFF0A1424), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    settings.quickFolders.forEach { folder ->
      val folderApps = folder.componentKeys.mapNotNull { appMap[it] }
      val isEditingApps = editingFolderId == folder.id
      val isRenaming = renamingFolderId == folder.id

      GlassSettingGroupCard(
        backdrop = backdrop,
        title = "${folder.name.uppercase()} · ${folderApps.size} APPS",
        accentColor = Color(folder.colorArgb),
      ) {
        if (isRenaming) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
              modifier =
                Modifier.weight(1f)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.14f))
                  .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              BasicTextField(
                value = renameText,
                onValueChange = { renameText = it },
                singleLine = true,
                cursorBrush = SolidColor(accentColor),
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                modifier = Modifier.fillMaxWidth(),
              )
            }
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .background(accentColor)
                  .clickable {
                    prefs.renameFolder(folder.id, renameText)
                    renamingFolderId = null
                  }
                  .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Text("Save", color = Color(0xFF0A1424), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
          Spacer(Modifier.height(10.dp))
        }

        // Mini preview icons + folder color dots + Rename / Edit / Delete actions
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (folderApps.isEmpty()) {
              Text("Empty folder", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
            } else {
              folderApps.take(4).forEach { entry ->
                AppIconView(
                  app = entry,
                  appRepo = appRepo,
                  iconLook = settings.iconLook,
                  iconShape = settings.iconShape,
                  accentColor = Color(folder.colorArgb),
                  size = 30.dp,
                )
              }
            }
          }
          Icon(
            Icons.Rounded.Edit,
            contentDescription = "Rename",
            tint = Color.White.copy(alpha = 0.85f),
            modifier =
              Modifier.size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
                .clickable {
                  renamingFolderId = if (isRenaming) null else folder.id
                  renameText = folder.name
                }
                .padding(6.dp),
          )
          Text(
            text = if (isEditingApps) "Done" else "Edit Apps",
            color = if (isEditingApps) Color(0xFF0A1424) else Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier =
              Modifier.clip(CircleShape)
                .background(if (isEditingApps) accentColor else Color.White.copy(alpha = 0.14f))
                .clickable {
                  editingFolderId = if (isEditingApps) null else folder.id
                  appSearch = ""
                }
                .padding(horizontal = 12.dp, vertical = 6.dp),
          )
          if (settings.quickFolders.size > 1) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "Delete Folder",
              tint = Color(0xFFFF8A8A),
              modifier =
                Modifier.size(30.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.08f))
                  .clickable { prefs.deleteFolder(folder.id) }
                  .padding(6.dp),
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Text("Color:", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
          AccentPreset.entries.forEach { preset ->
            val selectedColor = folder.colorArgb == preset.argb
            Box(
              modifier =
                Modifier.size(20.dp)
                  .clip(CircleShape)
                  .background(Color(preset.argb))
                  .border(if (selectedColor) 2.dp else 0.5.dp, Color.White, CircleShape)
                  .clickable { prefs.setFolderColor(folder.id, preset.argb) }
            )
          }
        }

        AnimatedVisibility(visible = isEditingApps) {
          Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.10f))
                  .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              if (appSearch.isEmpty()) {
                Text("Filter apps to add/remove…", color = Color.White.copy(alpha = 0.52f), fontSize = 12.5.sp)
              }
              BasicTextField(
                value = appSearch,
                onValueChange = { appSearch = it },
                singleLine = true,
                cursorBrush = SolidColor(accentColor),
                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth(),
              )
            }
            val matching = remember(apps, appSearch) {
              val q = appSearch.trim()
              if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
              items(matching, key = { "${folder.id}_${it.componentKey}" }) { entry ->
                val picked = entry.componentKey in folder.componentKeys
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .clickable { prefs.toggleAppInFolder(folder.id, entry.componentKey) }
                      .padding(horizontal = 6.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  AppIconView(entry, appRepo, settings.iconLook, settings.iconShape, accentColor, size = 30.dp)
                  Spacer(Modifier.width(10.dp))
                  Text(entry.label, Modifier.weight(1f), color = Color.White, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Box(
                    modifier =
                      Modifier.size(22.dp)
                        .clip(CircleShape)
                        .background(if (picked) accentColor else Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (picked) Icon(Icons.Rounded.Check, null, tint = Color(0xFF0A1424), modifier = Modifier.size(14.dp))
                  }
                }
              }
            }
          }
        }
      }
    }

    if (settings.hiddenKeys.isNotEmpty()) {
      GlassSettingGroupCard(backdrop = backdrop, title = "HIDDEN APPS (${settings.hiddenKeys.size})", accentColor = accentColor) {
        val map = remember(apps) { apps.associateBy { it.componentKey } }
        settings.hiddenKeys.forEach { key ->
          val label = map[key]?.label ?: key
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { prefs.toggleHidden(key) }
                .padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(label, Modifier.weight(1f), color = Color.White, fontSize = 14.sp)
            Icon(Icons.Rounded.Visibility, "Unhide", tint = accentColor, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun ControlsAndOsTabBody(
  settings: StudioSettings,
  prefs: LauncherPrefs,
  accentColor: Color,
  backdrop: Backdrop,
  hasUsageAccess: Boolean,
  hasAccessibility: Boolean,
  hasNotifAccess: Boolean,
  onOpenDefaultHome: () -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onOpenUsageAccess: () -> Unit,
  onOpenAccessibility: () -> Unit,
  onOpenGameCube: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "DRAWER & GESTURE FEEL", accentColor = accentColor) {
      SegmentedStudioRow(
        title = "Default Drawer Mode",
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
      SegmentedStudioRow(
        title = "Home Swipe Down (Left = Notifs · Right = Control)",
        options = SwipeDownAction.entries.map { it.label },
        selectedIndex = SwipeDownAction.entries.indexOf(settings.swipeDownAction),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setSwipeDownAction(SwipeDownAction.entries[it]) },
      )
      StudioToggleRow("Haptic Ticks", "Crisp spring & A–Z wave ticks", settings.haptics, accentColor) {
        prefs.setHaptics(it)
      }
      StudioToggleRow("Auto-Open Keyboard", "Pop keyboard immediately when opening drawer", settings.autoKeyboardOnSearch, accentColor) {
        prefs.setAutoKeyboard(it)
      }
    }

    GlassSettingGroupCard(backdrop = backdrop, title = "SYSTEM PERMISSIONS & VIVO POWER", accentColor = accentColor) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioActionCard(
          icon = Icons.Rounded.SwapHoriz,
          title = "Bottom Dock Quick-Switch (Usage Access)",
          subtitle = "Swipe left/right on Luci’s Dock or Search bar for real recent apps (OS bottom bar inside other apps stays controlled by Vivo Quickstep)",
          badgeText = if (hasUsageAccess) "Active" else "Enable",
          badgePositive = hasUsageAccess,
          accentColor = accentColor,
          backdrop = backdrop,
          onClick = onOpenUsageAccess,
        )
        StudioActionCard(
          icon = Icons.Rounded.AccessibilityNew,
          title = "Split Swipe-Down, Recents & Lock",
          subtitle = "Enables Left=Notifications, Right=Control Center, /recents & lock gestures",
          badgeText = if (hasAccessibility) "Active" else "Enable",
          badgePositive = hasAccessibility,
          accentColor = accentColor,
          backdrop = backdrop,
          onClick = onOpenAccessibility,
        )
        StudioActionCard(
          icon = Icons.Rounded.NotificationsActive,
          title = "Live Notification Badges & Feed",
          subtitle = "Swipe-right-to-dismiss inbox on Left page & app icon badges",
          badgeText = if (hasNotifAccess) "Active" else "Enable",
          badgePositive = hasNotifAccess,
          accentColor = accentColor,
          backdrop = backdrop,
          onClick = onOpenNotificationAccess,
        )
        StudioActionCard(
          icon = Icons.Rounded.SportsEsports,
          title = "Vivo Direct-Drive / Bypass (GameCube)",
          subtitle = "Global bypass locks to Vivo Ultra Game Mode; add apps here",
          badgeText = "Open",
          accentColor = Color(0xFF6EE7B7),
          backdrop = backdrop,
          onClick = onOpenGameCube,
        )
        StudioActionCard(
          icon = Icons.Rounded.Home,
          title = "Default Home & Battery Auto-Start",
          subtitle = "Pin Luci Launcher as default Home on Vivo T4x",
          badgeText = "Settings",
          accentColor = accentColor,
          backdrop = backdrop,
          onClick = onOpenDefaultHome,
        )
      }
    }
  }
}

@Composable
private fun GlassSettingGroupCard(
  backdrop: Backdrop,
  title: String,
  accentColor: Color,
  content: @Composable () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .luciGlass(
          backdrop = backdrop,
          shape = RoundedCornerShape(22.dp),
          finish = GlassFinish.CRYSTAL,
          role = GlassRole.CARD,
        )
        .padding(14.dp),
  ) {
    Text(
      text = title,
      color = accentColor,
      fontSize = 10.5.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.8.sp,
    )
    Spacer(Modifier.height(10.dp))
    content()
  }
}

@Composable
private fun StudioActionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  badgeText: String,
  accentColor: Color,
  backdrop: Backdrop,
  badgePositive: Boolean = false,
  onClick: () -> Unit,
) {
  val cardShape = RoundedCornerShape(18.dp)
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .luciGlass(backdrop = backdrop, shape = cardShape, finish = GlassFinish.CRYSTAL, role = GlassRole.LENS)
        .clickable(onClick = onClick)
        .padding(12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(icon, null, tint = accentColor, modifier = Modifier.size(20.dp))
    Column(Modifier.weight(1f)) {
      Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
      Text(subtitle, color = Color.White.copy(alpha = 0.68f), fontSize = 11.5.sp)
    }
    Box(
      modifier =
        Modifier.clip(CircleShape)
          .background(if (badgePositive) Color(0x336EE7B7) else accentColor.copy(alpha = 0.22f))
          .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
      Text(
        text = badgeText,
        color = if (badgePositive) Color(0xFF6EE7B7) else Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
      )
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
  badge: String? = null,
  onSelect: (Int) -> Unit,
) {
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
    Text(title, color = Color.White.copy(alpha = 0.80f), fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
    if (badge != null) {
      Text(badge, color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
  }
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .padding(top = 6.dp, bottom = 12.dp)
        .clip(CircleShape)
        .background(Color.Black.copy(alpha = 0.24f))
        .padding(4.dp),
  ) {
    options.forEachIndexed { idx, caption ->
      val on = idx == selectedIndex
      val bg by animateColorAsState(if (on) accentColor else Color.Transparent, label = caption)
      Box(
        modifier =
          Modifier.weight(1f)
            .height(38.dp)
            .clip(CircleShape)
            .background(bg)
            .luciPress(settings.motion, settings.haptics, onClick = { onSelect(idx) }),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = caption,
          color = if (on) Color(0xFF0A1424) else Color.White.copy(alpha = 0.88f),
          fontSize = 11.5.sp,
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
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f)) {
      Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
      Text(subtitle, color = Color.White.copy(alpha = 0.62f), fontSize = 11.5.sp)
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
