package dev.luci.launcher.ui.studio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import dev.luci.launcher.model.IconGlyphSize
import dev.luci.launcher.model.IconLook
import dev.luci.launcher.model.IconShapeStyle
import dev.luci.launcher.model.MotionProfile
import dev.luci.launcher.model.StudioSettings
import dev.luci.launcher.model.SwipeDownAction
import dev.luci.launcher.ui.components.AppIconView
import dev.luci.launcher.ui.components.GlassRole
import dev.luci.launcher.ui.components.LocalLiveSystemWallpaper
import dev.luci.launcher.ui.components.luciGlass
import dev.luci.launcher.ui.components.luciLiquidGlass
import dev.luci.launcher.ui.components.luciPress

private enum class SettingsCategory(
  val title: String,
  val icon: ImageVector,
  val badgeTint: Color,
  val keywords: String,
) {
  WALLPAPER(
    title = "Wallpaper & Live Backdrop",
    icon = Icons.Rounded.Wallpaper,
    badgeTint = Color(0xFF38BDF8),
    keywords = "wallpaper photo gallery doodle live system prism dusk orbit dots sync",
  ),
  GLASS_THEME(
    title = "Glass, Colors & Clock",
    icon = Icons.Rounded.Palette,
    badgeTint = Color(0xFFF472B6),
    keywords = "glass bubble crystal frosted smoked liquid accent color clock typography ndot editorial",
  ),
  ICONS(
    title = "Icons & Clear Glass Pack",
    icon = Icons.Rounded.Apps,
    badgeTint = Color(0xFF818CF8),
    keywords = "icon pack size scale bigger glyph clear glass adaptive tinted nothing shape squircle ios pixel",
  ),
  HOME_DOCK(
    title = "Home Screen & Dock",
    icon = Icons.Rounded.Home,
    badgeTint = Color(0xFF34D399),
    keywords = "home layout dock bar pixel air compact bare labels hide show grid 4x5",
  ),
  DRAWER_FOLDERS(
    title = "App Drawer & Smart Folders",
    icon = Icons.Rounded.FolderOpen,
    badgeTint = Color(0xFFFBBF24),
    keywords = "drawer niagara grid library keyboard folder rename create edit hidden apps",
  ),
  GESTURES(
    title = "Gestures & Motions",
    icon = Icons.Rounded.TouchApp,
    badgeTint = Color(0xFFA78BFA),
    keywords = "gesture swipe down notifications control center double tap lock haptic motion spring crisp",
  ),
  PERMISSIONS_POWER(
    title = "Permissions & Vivo Power",
    icon = Icons.Rounded.SportsEsports,
    badgeTint = Color(0xFF6EE7B7),
    keywords = "permissions accessibility usage notification default home gamecube bypass battery",
  ),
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
  onPickCustomWallpaper: () -> Unit,
  onOpenDoodleOrLiveWallpaper: () -> Unit,
  onOpenSystemWallpaperPicker: () -> Unit,
  onSyncSystemWallpaper: () -> Unit,
  onOpenDefaultHome: () -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onOpenUsageAccess: () -> Unit,
  onOpenAccessibility: () -> Unit,
  onOpenGameCube: () -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedCategory by remember { mutableStateOf<SettingsCategory?>(null) }
  var searchQuery by remember { mutableStateOf("") }

  BackHandler(enabled = selectedCategory != null || searchQuery.isNotEmpty()) {
    when {
      selectedCategory != null -> selectedCategory = null
      searchQuery.isNotEmpty() -> searchQuery = ""
    }
  }

  val overLiveSystem = LocalLiveSystemWallpaper.current
  val sheetShape = remember { RoundedCornerShape(0.dp) }
  val headerShape = remember { RoundedCornerShape(28.dp) }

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
            drawRect(if (overLiveSystem) Color(0x980A1220) else Color(0x5A0C1628))
            drawRect(Color(0x16FFFFFF))
          },
        )
        .pointerInput(Unit) {}
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 14.dp, vertical = 6.dp),
  ) {
    // One UI Large Header + Back Navigation & Search Pill
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .luciLiquidGlass(
            backdrop = backdrop,
            shape = headerShape,
            tintColor = if (overLiveSystem) Color(0x460C1524) else Color(0x28FFFFFF),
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
        if (selectedCategory != null) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .luciGlass(backdrop = backdrop, shape = CircleShape, finish = GlassFinish.CRYSTAL, role = GlassRole.LENS)
                .clickable { selectedCategory = null },
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(19.dp))
          }
          Spacer(Modifier.width(12.dp))
        } else {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accentColor.copy(alpha = 0.22f))
                .border(0.8.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Tune, null, tint = accentColor, modifier = Modifier.size(20.dp))
          }
          Spacer(Modifier.width(12.dp))
        }

        Column(Modifier.weight(1f)) {
          Text(
            text = selectedCategory?.title ?: "Settings",
            color = Color.White,
            fontSize = if (selectedCategory == null) 22.sp else 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              if (selectedCategory == null) {
                val activePerms = listOf(hasAccessibility, hasNotifAccess, hasUsageAccess).count { it }
                "Luci OS · ${settings.backdrop.label} · $activePerms/3 permissions"
              } else {
                "Luci OS Settings"
              },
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

      if (selectedCategory == null) {
        Spacer(Modifier.height(12.dp))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.24f))
              .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
              .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(8.dp))
          Box(Modifier.weight(1f)) {
            if (searchQuery.isEmpty()) {
              Text(
                "Search wallpaper, Doodle, icon size, gestures…",
                color = Color.White.copy(alpha = 0.50f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            BasicTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              singleLine = true,
              cursorBrush = SolidColor(accentColor),
              textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
              modifier = Modifier.fillMaxWidth(),
            )
          }
          if (searchQuery.isNotEmpty()) {
            Icon(
              Icons.Rounded.Close,
              "Clear search",
              tint = Color.White.copy(alpha = 0.72f),
              modifier = Modifier.size(16.dp).clickable { searchQuery = "" },
            )
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    Box(Modifier.weight(1f).fillMaxWidth()) {
      AnimatedContent(
        targetState = selectedCategory,
        transitionSpec = {
          if (targetState != null) {
            (slideInHorizontally(tween(210)) { it / 5 } + fadeIn(tween(180))) togetherWith
              (slideOutHorizontally(tween(180)) { -it / 6 } + fadeOut(tween(140)))
          } else {
            (slideInHorizontally(tween(210)) { -it / 5 } + fadeIn(tween(180))) togetherWith
              (slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(140)))
          }
        },
        label = "OneUiSettingsNav",
      ) { category ->
        when (category) {
          null ->
            SettingsMainMenu(
              settings = settings,
              prefs = prefs,
              searchQuery = searchQuery,
              accentColor = accentColor,
              backdrop = backdrop,
              hasUsageAccess = hasUsageAccess,
              hasAccessibility = hasAccessibility,
              hasNotifAccess = hasNotifAccess,
              onSelectCategory = { cat -> selectedCategory = cat },
              onPickCustomWallpaper = onPickCustomWallpaper,
              onOpenDoodleOrLiveWallpaper = onOpenDoodleOrLiveWallpaper,
            )

          SettingsCategory.WALLPAPER ->
            WallpaperCategoryPage(
              settings = settings,
              prefs = prefs,
              accentColor = accentColor,
              backdrop = backdrop,
              onPickCustomWallpaper = onPickCustomWallpaper,
              onOpenDoodleOrLiveWallpaper = onOpenDoodleOrLiveWallpaper,
              onOpenSystemWallpaperPicker = onOpenSystemWallpaperPicker,
              onSyncSystemWallpaper = onSyncSystemWallpaper,
            )

          SettingsCategory.GLASS_THEME ->
            GlassAndThemeCategoryPage(
              settings = settings,
              prefs = prefs,
              accentColor = accentColor,
              backdrop = backdrop,
            )

          SettingsCategory.ICONS ->
            IconsCategoryPage(
              settings = settings,
              apps = apps,
              prefs = prefs,
              appRepo = appRepo,
              accentColor = accentColor,
              backdrop = backdrop,
            )

          SettingsCategory.HOME_DOCK ->
            HomeAndDockCategoryPage(
              settings = settings,
              prefs = prefs,
              accentColor = accentColor,
              backdrop = backdrop,
            )

          SettingsCategory.DRAWER_FOLDERS ->
            FoldersAndAppsTabBody(
              settings = settings,
              apps = apps,
              prefs = prefs,
              appRepo = appRepo,
              accentColor = accentColor,
              backdrop = backdrop,
            )

          SettingsCategory.GESTURES ->
            GesturesCategoryPage(
              settings = settings,
              prefs = prefs,
              accentColor = accentColor,
              backdrop = backdrop,
            )

          SettingsCategory.PERMISSIONS_POWER ->
            PermissionsCategoryPage(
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
private fun SettingsMainMenu(
  settings: StudioSettings,
  prefs: LauncherPrefs,
  searchQuery: String,
  accentColor: Color,
  backdrop: Backdrop,
  hasUsageAccess: Boolean,
  hasAccessibility: Boolean,
  hasNotifAccess: Boolean,
  onSelectCategory: (SettingsCategory) -> Unit,
  onPickCustomWallpaper: () -> Unit,
  onOpenDoodleOrLiveWallpaper: () -> Unit,
) {
  val q = searchQuery.trim()
  val activePerms = listOf(hasAccessibility, hasNotifAccess, hasUsageAccess).count { it }

  val categorySummaries =
    mapOf(
      SettingsCategory.WALLPAPER to
        when (settings.backdrop) {
          BackdropStyle.CUSTOM -> "My Photo · 100% Liquid Glass"
          BackdropStyle.DOODLE_NOIR -> "Doodle Noir · 100% Liquid Glass + Parallax"
          BackdropStyle.DOODLE_FLOW -> "Doodle Flow · 100% Liquid Glass + Parallax"
          BackdropStyle.PHONE -> "System Live (External app · no pixel refraction)"
          else -> "${settings.backdrop.label} · Tap for Doodle or My Photo"
        },
      SettingsCategory.GLASS_THEME to
        "${settings.glassFinish.label} Glass · ${settings.accent.label} · ${settings.clockStyle.label} Clock",
      SettingsCategory.ICONS to
        "${settings.iconLook.label} · ${settings.iconGlyphSize.label} Size · ${settings.iconShape.label}",
      SettingsCategory.HOME_DOCK to
        "${settings.homeLayout.label} · ${settings.dockSurface.label} Dock · Labels ${if (settings.showHomeLabels) "On" else "Off"}",
      SettingsCategory.DRAWER_FOLDERS to
        "${settings.defaultDrawerMode.label} Drawer · ${settings.quickFolders.size} folders",
      SettingsCategory.GESTURES to
        "${settings.motion.label} · Swipe ${settings.swipeDownAction.label} · Lock ${if (settings.doubleTapToLock) "On" else "Off"}",
      SettingsCategory.PERMISSIONS_POWER to
        "$activePerms/3 permissions active · GameCube Bypass",
    )

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (q.isNotEmpty()) {
      val hits = SettingsCategory.entries.filter {
        it.title.contains(q, ignoreCase = true) ||
          it.keywords.contains(q, ignoreCase = true) ||
          (categorySummaries[it]?.contains(q, ignoreCase = true) == true)
      }
      GlassSettingGroupCard(backdrop = backdrop, title = "MATCHING SECTIONS", accentColor = accentColor) {
        if (hits.isEmpty()) {
          Text("No settings matched \"$q\"", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            hits.forEachIndexed { idx, cat ->
              OneUiCategoryRow(
                icon = cat.icon,
                iconTint = cat.badgeTint,
                title = cat.title,
                subtitle = categorySummaries[cat].orEmpty(),
                showDivider = idx < hits.lastIndex,
                onClick = { onSelectCategory(cat) },
              )
            }
          }
        }
      }
      if ("doodle".contains(q, true) || "wallpaper".contains(q, true) || "photo".contains(q, true)) {
        GlassSettingGroupCard(backdrop = backdrop, title = "QUICK ACTIONS", accentColor = accentColor) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioActionCard(
              icon = Icons.Rounded.PhotoLibrary,
              title = "Pick My Photo from Gallery",
              subtitle = "Applies full 2D Liquid Glass refraction to your image",
              badgeText = "Browse",
              accentColor = accentColor,
              backdrop = backdrop,
              onClick = onPickCustomWallpaper,
            )
            StudioActionCard(
              icon = Icons.Rounded.Animation,
              title = "Use Doodle / Live Wallpaper",
              subtitle = "Switch backdrop transparent & open Doodle picker",
              badgeText = "Open",
              accentColor = Color(0xFF38BDF8),
              backdrop = backdrop,
              onClick = {
                prefs.setBackdrop(BackdropStyle.PHONE)
                onOpenDoodleOrLiveWallpaper()
              },
            )
          }
        }
      }
    } else {
      // Group 1: Look & Personalization
      GlassSettingGroupCard(backdrop = backdrop, title = "WALLPAPER & STYLE", accentColor = accentColor) {
        listOf(SettingsCategory.WALLPAPER, SettingsCategory.GLASS_THEME, SettingsCategory.ICONS).forEachIndexed { idx, cat ->
          OneUiCategoryRow(
            icon = cat.icon,
            iconTint = cat.badgeTint,
            title = cat.title,
            subtitle = categorySummaries[cat].orEmpty(),
            showDivider = idx < 2,
            onClick = { onSelectCategory(cat) },
          )
        }
      }

      // Group 2: Workspace & Interactions
      GlassSettingGroupCard(backdrop = backdrop, title = "HOME, DRAWER & GESTURES", accentColor = accentColor) {
        listOf(SettingsCategory.HOME_DOCK, SettingsCategory.DRAWER_FOLDERS, SettingsCategory.GESTURES).forEachIndexed { idx, cat ->
          OneUiCategoryRow(
            icon = cat.icon,
            iconTint = cat.badgeTint,
            title = cat.title,
            subtitle = categorySummaries[cat].orEmpty(),
            showDivider = idx < 2,
            onClick = { onSelectCategory(cat) },
          )
        }
      }

      // Group 3: Permissions & Vivo Hardware
      GlassSettingGroupCard(backdrop = backdrop, title = "SYSTEM & BYPASS", accentColor = accentColor) {
        val cat = SettingsCategory.PERMISSIONS_POWER
        OneUiCategoryRow(
          icon = cat.icon,
          iconTint = cat.badgeTint,
          title = cat.title,
          subtitle = categorySummaries[cat].orEmpty(),
          showDivider = false,
          onClick = { onSelectCategory(cat) },
        )
      }
    }
  }
}

@Composable
private fun OneUiCategoryRow(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
  showDivider: Boolean,
  onClick: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(iconTint.copy(alpha = 0.22f))
            .border(0.75.dp, iconTint.copy(alpha = 0.50f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
      }
      Spacer(Modifier.width(12.dp))
      Column(Modifier.weight(1f)) {
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Spacer(Modifier.width(6.dp))
      Icon(
        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.45f),
        modifier = Modifier.size(20.dp),
      )
    }
    if (showDivider) {
      Box(
        Modifier.fillMaxWidth()
          .padding(start = 56.dp, end = 6.dp)
          .height(0.6.dp)
          .background(Color.White.copy(alpha = 0.12f))
      )
    }
  }
}

@Composable
private fun WallpaperCategoryPage(
  settings: StudioSettings,
  prefs: LauncherPrefs,
  accentColor: Color,
  backdrop: Backdrop,
  onPickCustomWallpaper: () -> Unit,
  onOpenDoodleOrLiveWallpaper: () -> Unit,
  onOpenSystemWallpaperPicker: () -> Unit,
  onSyncSystemWallpaper: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "YOUR OWN WALLPAPERS", accentColor = accentColor) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioActionCard(
          icon = Icons.Rounded.PhotoLibrary,
          title = "My Photo (Gallery / Files)",
          subtitle =
            if (settings.backdrop == BackdropStyle.CUSTOM) "Active now — 100% Liquid Glass light refraction enabled"
            else "Pick any image from Gallery with full Liquid Glass refraction",
          badgeText = if (settings.backdrop == BackdropStyle.CUSTOM) "Change Photo" else "Pick Photo",
          badgePositive = settings.backdrop == BackdropStyle.CUSTOM,
          accentColor = accentColor,
          backdrop = backdrop,
          onClick = onPickCustomWallpaper,
        )

        StudioActionCard(
          icon = Icons.Rounded.Animation,
          title = "External Live Wallpaper App (Doodle)",
          subtitle =
            if (settings.backdrop == BackdropStyle.PHONE) "Active — external live apps render behind Android, so shaders cannot refract their pixels. Use Doodle Noir / Flow below for full Liquid Glass."
            else "Runs external live wallpaper app (note: Android isolates live wallpaper pixels from Liquid Glass bending)",
          badgeText = if (settings.backdrop == BackdropStyle.PHONE) "Active" else "Activate",
          badgePositive = settings.backdrop == BackdropStyle.PHONE,
          accentColor = Color(0xFF38BDF8),
          backdrop = backdrop,
          onClick = { prefs.setBackdrop(BackdropStyle.PHONE) },
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x2838BDF8))
                .border(0.8.dp, Color(0x6638BDF8), RoundedCornerShape(16.dp))
                .clickable {
                  prefs.setBackdrop(BackdropStyle.PHONE)
                  onOpenDoodleOrLiveWallpaper()
                }
                .padding(vertical = 11.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text("Open Doodle / Live", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
          }
          Box(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .border(0.7.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                .clickable {
                  prefs.setBackdrop(BackdropStyle.PHONE)
                  onOpenSystemWallpaperPicker()
                }
                .padding(vertical = 11.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text("System Wallpaper", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
          }
        }
      }
    }

    GlassSettingGroupCard(backdrop = backdrop, title = "BUILT-IN GLASS BACKDROPS", accentColor = accentColor) {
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
              BackdropStyle.DOODLE_NOIR -> listOf(Color(0xFF16161A), Color(0xFFFF7A52), Color(0xFFA7D7B8))
              BackdropStyle.DOODLE_FLOW -> listOf(Color(0xFFE5BA53), Color(0xFF285594), Color(0xFFA8574A))
              BackdropStyle.ORBIT -> listOf(Color(0xFF1F1C36), Color(0xFF8ACAFF))
              BackdropStyle.DOT_FIELD -> listOf(Color(0xFF111318), Color(0xFF6EE7B7))
              BackdropStyle.CUSTOM -> listOf(Color(0xFF0EA5E9), Color(0xFFEC4899))
              BackdropStyle.PHONE -> listOf(Color(0xFF334155), Color(0xFF94A3B8))
            }
          Column(
            modifier =
              Modifier.width(78.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (active) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
                .border(if (active) 1.5.dp else 0.7.dp, if (active) accentColor else Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                .clickable {
                  if (style == BackdropStyle.CUSTOM && settings.customWallpaperVersion == 0L) {
                    onPickCustomWallpaper()
                  } else {
                    prefs.setBackdrop(style)
                  }
                }
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(swatchColors))
                  .border(0.8.dp, Color.White.copy(alpha = 0.45f), CircleShape)
            )
            Spacer(Modifier.height(5.dp))
            Text(
              text = style.label,
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (settings.backdrop != BackdropStyle.PHONE) {
        Spacer(Modifier.height(12.dp))
        StudioActionCard(
          icon = Icons.Rounded.Wallpaper,
          title = "Sync Current Backdrop to Phone",
          subtitle = "Applies Prism, Dusk, or My Photo to Recents & System background",
          badgeText = "Sync Now",
          accentColor = accentColor,
          backdrop = backdrop,
          onClick = onSyncSystemWallpaper,
        )
      }
    }
  }
}

@Composable
private fun GlassAndThemeCategoryPage(
  settings: StudioSettings,
  prefs: LauncherPrefs,
  accentColor: Color,
  backdrop: Backdrop,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "LIQUID GLASS FINISH", accentColor = accentColor) {
      SegmentedStudioRow(
        title = "Optical Refraction Mode",
        badge = if (settings.glassFinish == GlassFinish.BUBBLE) "2D Bubble" else settings.glassFinish.label,
        options = GlassFinish.entries.map { it.label },
        selectedIndex = GlassFinish.entries.indexOf(settings.glassFinish),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setGlassFinish(GlassFinish.entries[it]) },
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
private fun IconsCategoryPage(
  settings: StudioSettings,
  apps: List<AppEntry>,
  prefs: LauncherPrefs,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
) {
  val previewApps = remember(apps) {
    val preferred = listOf("chatgpt", "chrome", "clock", "youtube", "brave", "settings")
    val picked = preferred.mapNotNull { key ->
      apps.firstOrNull { it.packageName.contains(key, true) || it.label.contains(key, true) }
    }
    (picked + apps).distinctBy { it.componentKey }.take(4)
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "LIVE ICON PREVIEW", accentColor = accentColor) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.20f))
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        previewApps.forEach { entry ->
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppIconView(
              app = entry,
              appRepo = appRepo,
              iconLook = settings.iconLook,
              iconShape = settings.iconShape,
              accentColor = accentColor,
              size = 54.dp,
              backdrop = backdrop,
              glassFinish = settings.glassFinish,
            )
            Spacer(Modifier.height(5.dp))
            Text(entry.label, color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }

    GlassSettingGroupCard(backdrop = backdrop, title = "ICON PACK & GLYPH TUNING", accentColor = accentColor) {
      SegmentedStudioRow(
        title = "Icon Pack Look",
        options = IconLook.entries.map { it.label },
        selectedIndex = IconLook.entries.indexOf(settings.iconLook),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setIconLook(IconLook.entries[it]) },
      )
      SegmentedStudioRow(
        title = "Inner Glyph Size (Glass Pack)",
        badge = settings.iconGlyphSize.label,
        options = IconGlyphSize.entries.map { it.label },
        selectedIndex = IconGlyphSize.entries.indexOf(settings.iconGlyphSize),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setIconGlyphSize(IconGlyphSize.entries[it]) },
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
private fun HomeAndDockCategoryPage(
  settings: StudioSettings,
  prefs: LauncherPrefs,
  accentColor: Color,
  backdrop: Backdrop,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "HOME WORKSPACE & DOCK", accentColor = accentColor) {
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
        title = "Dock Surface Style",
        options = DockSurface.entries.map { it.label },
        selectedIndex = DockSurface.entries.indexOf(settings.dockSurface),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setDockSurface(DockSurface.entries[it]) },
      )
      StudioToggleRow(
        title = "Show Home App Labels",
        subtitle = "Turn off for a clean iOS / minimal icon-only grid",
        checked = settings.showHomeLabels,
        accentColor = accentColor,
        onCheckedChange = { prefs.setShowHomeLabels(it) },
      )
    }

    GlassSettingGroupCard(backdrop = backdrop, title = "FREE 4 × 5 HOME PLACEMENT", accentColor = accentColor) {
      Text(
        "Hold any app on Home to drag it freely into any of the 20 grid slots, or hold and drag an app straight out of the App Drawer to place it onto Home.",
        color = Color.White.copy(alpha = 0.74f),
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
      )
    }
  }
}

@Composable
private fun GesturesCategoryPage(
  settings: StudioSettings,
  prefs: LauncherPrefs,
  accentColor: Color,
  backdrop: Backdrop,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "GESTURES & ANIMATIONS", accentColor = accentColor) {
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
      StudioToggleRow(
        title = "Double-Tap Empty Home to Lock",
        subtitle = "Locks the screen cleanly (uses Luci Accessibility)",
        checked = settings.doubleTapToLock,
        accentColor = accentColor,
        onCheckedChange = { prefs.setDoubleTapToLock(it) },
      )
      StudioToggleRow(
        title = "Haptic Ticks",
        subtitle = "Crisp spring & A–Z Niagara scrubber feedback",
        checked = settings.haptics,
        accentColor = accentColor,
        onCheckedChange = { prefs.setHaptics(it) },
      )
    }
  }
}

@Composable
private fun PermissionsCategoryPage(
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
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "SYSTEM PERMISSIONS & VIVO POWER", accentColor = accentColor) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioActionCard(
          icon = Icons.Rounded.AccessibilityNew,
          title = "Split Swipe-Down, Recents & Lock",
          subtitle = "Enables Left=Notifications, Right=Control Center, /recents & double-tap lock",
          badgeText = if (hasAccessibility) "Active" else "Enable",
          badgePositive = hasAccessibility,
          accentColor = accentColor,
          backdrop = backdrop,
          onClick = onOpenAccessibility,
        )
        StudioActionCard(
          icon = Icons.Rounded.NotificationsActive,
          title = "Live Notification Badges & Feed",
          subtitle = "Swipe-right-to-dismiss inbox on Left page & app badges",
          badgeText = if (hasNotifAccess) "Active" else "Enable",
          badgePositive = hasNotifAccess,
          accentColor = accentColor,
          backdrop = backdrop,
          onClick = onOpenNotificationAccess,
        )
        StudioActionCard(
          icon = Icons.Rounded.SwapHoriz,
          title = "Dock Recent Apps Switcher (Usage Access)",
          subtitle = "Swipe left/right on Luci’s Dock or Search bar to switch recent apps",
          badgeText = if (hasUsageAccess) "Active" else "Enable",
          badgePositive = hasUsageAccess,
          accentColor = accentColor,
          backdrop = backdrop,
          onClick = onOpenUsageAccess,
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
        StudioActionCard(
          icon = Icons.Rounded.Tune,
          title = "Fix Vivo Recents After Reboot",
          subtitle = "If Vivo bottom Recents stops responding after restart: pick System Launcher once, open Recents, then switch back to Luci",
          badgeText = "Home App",
          accentColor = Color(0xFFFBBF24),
          backdrop = backdrop,
          onClick = onOpenDefaultHome,
        )
      }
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
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    GlassSettingGroupCard(backdrop = backdrop, title = "DRAWER BEHAVIOR", accentColor = accentColor) {
      SegmentedStudioRow(
        title = "Default Drawer Mode",
        options = DrawerMode.entries.map { it.label },
        selectedIndex = DrawerMode.entries.indexOf(settings.defaultDrawerMode),
        accentColor = accentColor,
        settings = settings,
        onSelect = { prefs.setDrawerMode(DrawerMode.entries[it]) },
      )
      StudioToggleRow(
        title = "Auto-Open Keyboard",
        subtitle = "Pop keyboard immediately when opening App Drawer",
        checked = settings.autoKeyboardOnSearch,
        accentColor = accentColor,
        onCheckedChange = { prefs.setAutoKeyboard(it) },
      )
    }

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
          shape = RoundedCornerShape(24.dp),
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
