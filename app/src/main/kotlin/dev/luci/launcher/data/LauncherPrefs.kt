package dev.luci.launcher.data

import android.content.Context
import dev.luci.launcher.model.AccentPreset
import dev.luci.launcher.model.BackdropStyle
import dev.luci.launcher.model.ClockStyle
import dev.luci.launcher.model.DockSurface
import dev.luci.launcher.model.DrawerMode
import dev.luci.launcher.model.GlassFinish
import dev.luci.launcher.model.HomeFolder
import dev.luci.launcher.model.HomeLayoutMode
import dev.luci.launcher.model.HomeWidgetStyle
import dev.luci.launcher.model.HostedWidgetMeta
import dev.luci.launcher.model.IconGlyphSize
import dev.luci.launcher.model.IconLook
import dev.luci.launcher.model.IconShapeStyle
import dev.luci.launcher.model.MotionProfile
import dev.luci.launcher.model.StudioSettings
import dev.luci.launcher.model.SwipeDownAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

class LauncherPrefs(context: Context) {
  private val prefs =
    context.applicationContext.getSharedPreferences("luci_launcher_v2", Context.MODE_PRIVATE)
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val _settings = MutableStateFlow(loadInitial())
  val settings: StateFlow<StudioSettings> = _settings.asStateFlow()

  private fun loadInitial(): StudioSettings {
    val raw = prefs.getString(KEY_SETTINGS, null) ?: return defaultSettings()
    val decoded =
      runCatching { json.decodeFromString<StudioSettings>(raw) }
        .getOrElse { defaultSettings() }
    var current =
      if (!prefs.getBoolean(KEY_V13_CONCISE_HOME, false)) {
        val upgraded =
          decoded.copy(
            homeWidgetStyle = HomeWidgetStyle.MINIMAL,
            backdrop = BackdropStyle.PRISM,
          )
        prefs.edit()
          .putString(KEY_SETTINGS, json.encodeToString(upgraded))
          .putBoolean(KEY_V13_CONCISE_HOME, true)
          .apply()
        upgraded
      } else {
        decoded
      }
    if (!prefs.getBoolean(KEY_V14_BUBBLE_GLASS, false)) {
      current = current.copy(glassFinish = GlassFinish.BUBBLE)
      prefs.edit()
        .putString(KEY_SETTINGS, json.encodeToString(current))
        .putBoolean(KEY_V14_BUBBLE_GLASS, true)
        .apply()
    }
    if (!prefs.getBoolean(KEY_V21_FREE_SLOTS, false)) {
      if (current.homePinnedSlots.isEmpty() && current.homePinnedKeys.isNotEmpty()) {
        // Seed first 4 cleanly along bottom row (slots 16..19), additional pins in row above (12..15)
        val seededSlots = mutableMapOf<Int, String>()
        val bottomFirstOrder = listOf(16, 17, 18, 19, 12, 13, 14, 15, 8, 9, 10, 11)
        current.homePinnedKeys.take(bottomFirstOrder.size).forEachIndexed { idx, key ->
          seededSlots[bottomFirstOrder[idx]] = key
        }
        current = current.copy(homePinnedSlots = seededSlots)
      }
      prefs.edit()
        .putString(KEY_SETTINGS, json.encodeToString(current))
        .putBoolean(KEY_V21_FREE_SLOTS, true)
        .apply()
    }
    return current
  }

  private fun defaultSettings(): StudioSettings =
    StudioSettings(
      quickFolders =
        listOf(
          HomeFolder(id = "study", name = "Study & AI", colorArgb = 0xFF8ACAFF),
          HomeFolder(id = "social", name = "Connect", colorArgb = 0xFF6EE7B7),
          HomeFolder(id = "media", name = "Play", colorArgb = 0xFFFF6B45),
        )
    )

  fun update(transform: (StudioSettings) -> StudioSettings) {
    _settings.update { current ->
      val next = transform(current)
      prefs.edit().putString(KEY_SETTINGS, json.encodeToString(next)).apply()
      next
    }
  }

  fun setHomeLayout(mode: HomeLayoutMode) = update { it.copy(homeLayout = mode) }

  fun setHomeWidgetStyle(style: HomeWidgetStyle) = update { it.copy(homeWidgetStyle = style) }

  fun setBackdrop(style: BackdropStyle) = update { it.copy(backdrop = style) }

  fun setClockStyle(style: ClockStyle) = update { it.copy(clockStyle = style) }

  fun setAccent(preset: AccentPreset) = update { it.copy(accent = preset) }

  fun setDockSurface(surface: DockSurface) = update { it.copy(dockSurface = surface) }

  fun setGlassFinish(finish: GlassFinish) = update { it.copy(glassFinish = finish) }

  fun setIconLook(look: IconLook) = update { it.copy(iconLook = look) }

  fun setIconShape(shape: IconShapeStyle) = update { it.copy(iconShape = shape) }

  fun setIconGlyphSize(glyphSize: IconGlyphSize) = update { it.copy(iconGlyphSize = glyphSize) }

  fun setShowHomeLabels(show: Boolean) = update { it.copy(showHomeLabels = show) }

  fun setDoubleTapToLock(enabled: Boolean) = update { it.copy(doubleTapToLock = enabled) }

  fun setCustomWallpaperVersion(version: Long) = update {
    it.copy(customWallpaperVersion = version, backdrop = BackdropStyle.CUSTOM)
  }

  fun setMotion(profile: MotionProfile) = update { it.copy(motion = profile) }

  fun setHaptics(enabled: Boolean) = update { it.copy(haptics = enabled) }

  fun setAutoKeyboard(enabled: Boolean) = update { it.copy(autoKeyboardOnSearch = enabled) }

  fun setDrawerMode(mode: DrawerMode) = update { it.copy(defaultDrawerMode = mode) }

  fun setSwipeDownAction(action: SwipeDownAction) = update { it.copy(swipeDownAction = action) }

  fun setDockPin(slot: Int, componentKey: String?) = update { current ->
    val nextPins = current.dockPins.toMutableMap()
    if (componentKey.isNullOrBlank()) nextPins.remove(slot) else nextPins[slot] = componentKey
    current.copy(dockPins = nextPins)
  }

  fun toggleHomePin(componentKey: String) = update { current ->
    val existingSlot = current.homePinnedSlots.entries.firstOrNull { it.value == componentKey }?.key
    if (existingSlot != null) {
      val nextSlots = current.homePinnedSlots.toMutableMap().apply { remove(existingSlot) }
      current.copy(
        homePinnedSlots = nextSlots,
        homePinnedKeys = current.homePinnedKeys - componentKey,
      )
    } else {
      val preferredOrder = (16..19) + (12..15) + (8..11) + (4..7) + (0..3)
      val freeSlot = preferredOrder.firstOrNull { it !in current.homePinnedSlots } ?: return@update current
      val nextSlots = current.homePinnedSlots.toMutableMap().apply { put(freeSlot, componentKey) }
      val nextKeys = (current.homePinnedKeys + componentKey).distinct()
      current.copy(homePinnedSlots = nextSlots, homePinnedKeys = nextKeys)
    }
  }

  fun placeHomeAppAtSlot(componentKey: String, targetSlot: Int) = update { current ->
    val slot = targetSlot.coerceIn(0, 19)
    val nextSlots = current.homePinnedSlots.toMutableMap()
    val oldSlot = nextSlots.entries.firstOrNull { it.value == componentKey }?.key
    val displaced = nextSlots[slot]
    if (oldSlot == slot) return@update current
    if (oldSlot != null) {
      nextSlots.remove(oldSlot)
      if (displaced != null) {
        nextSlots[oldSlot] = displaced
      }
    } else if (displaced != null) {
      val preferredOrder = (16..19) + (12..15) + (8..11) + (4..7) + (0..3)
      val freeSlot = preferredOrder.firstOrNull { it != slot && it !in nextSlots }
      if (freeSlot != null) nextSlots[freeSlot] = displaced
    }
    nextSlots[slot] = componentKey
    val orderedKeys =
      nextSlots.entries.sortedBy {
        // Keep bottom row first so concise workspace ordering remains sensible
        val r = it.key / 4
        val c = it.key % 4
        (4 - r) * 4 + c
      }.map { it.value }.distinct()
    current.copy(homePinnedSlots = nextSlots, homePinnedKeys = orderedKeys)
  }

  fun removeHomeApp(componentKey: String) = update { current ->
    val nextSlots = current.homePinnedSlots.filterValues { it != componentKey }
    current.copy(
      homePinnedSlots = nextSlots,
      homePinnedKeys = current.homePinnedKeys - componentKey,
    )
  }

  fun seedInitialHomeAndFoldersIfNeeded(
    suggestedHomeKeys: List<String>,
    suggestedFolders: Map<String, List<String>>,
  ) {
    val alreadySeeded = prefs.getBoolean(KEY_SEEDED, false)
    val cleanedFoldersV19 = prefs.getBoolean(KEY_V19_CLEAN_FOLDERS, false)
    if (alreadySeeded && cleanedFoldersV19) return
    update { current ->
      val nextFolders =
        current.quickFolders.map { folder ->
          val seed = suggestedFolders[folder.id].orEmpty()
          val renamed =
            if (!cleanedFoldersV19 && folder.id == "media" && folder.name == "Play") "Games & Play"
            else folder.name
          if ((!alreadySeeded || !cleanedFoldersV19) && seed.isNotEmpty()) {
            folder.copy(name = renamed, componentKeys = seed)
          } else {
            folder
          }
        }
      val nextHome =
        if (!alreadySeeded && current.homePinnedKeys.isEmpty()) suggestedHomeKeys.take(8) else current.homePinnedKeys
      val nextSlots =
        if (current.homePinnedSlots.isEmpty() && nextHome.isNotEmpty()) {
          val map = mutableMapOf<Int, String>()
          val order = listOf(16, 17, 18, 19, 12, 13, 14, 15)
          nextHome.take(order.size).forEachIndexed { idx, key -> map[order[idx]] = key }
          map
        } else {
          current.homePinnedSlots
        }
      current.copy(homePinnedKeys = nextHome, homePinnedSlots = nextSlots, quickFolders = nextFolders)
    }
    prefs.edit()
      .putBoolean(KEY_SEEDED, true)
      .putBoolean(KEY_V19_CLEAN_FOLDERS, true)
      .apply()
  }

  fun recordLaunch(componentKey: String) = update { current ->
    val counts = current.launchCounts.toMutableMap()
    counts[componentKey] = (counts[componentKey] ?: 0) + 1
    current.copy(launchCounts = counts)
  }

  fun toggleHidden(componentKey: String) = update { current ->
    val next = current.hiddenKeys.toMutableSet()
    if (!next.add(componentKey)) next.remove(componentKey)
    current.copy(hiddenKeys = next)
  }

  fun toggleAppInFolder(folderId: String, componentKey: String) = update { current ->
    val nextFolders =
      current.quickFolders.map { folder ->
        if (folder.id != folderId) {
          folder
        } else {
          val nextItems =
            if (componentKey in folder.componentKeys) folder.componentKeys - componentKey
            else folder.componentKeys + componentKey
          folder.copy(componentKeys = nextItems)
        }
      }
    current.copy(quickFolders = nextFolders)
  }

  fun renameFolder(folderId: String, newName: String) = update { current ->
    val trimmed = newName.trim().take(24)
    if (trimmed.isEmpty()) return@update current
    current.copy(
      quickFolders = current.quickFolders.map { if (it.id == folderId) it.copy(name = trimmed) else it }
    )
  }

  fun setFolderColor(folderId: String, colorArgb: Long) = update { current ->
    current.copy(
      quickFolders = current.quickFolders.map { if (it.id == folderId) it.copy(colorArgb = colorArgb) else it }
    )
  }

  fun createFolder(name: String, colorArgb: Long) = update { current ->
    val trimmed = name.trim().take(24)
    if (trimmed.isEmpty()) return@update current
    val id = "custom_${System.currentTimeMillis()}"
    current.copy(quickFolders = current.quickFolders + HomeFolder(id = id, name = trimmed, colorArgb = colorArgb))
  }

  fun deleteFolder(folderId: String) = update { current ->
    current.copy(quickFolders = current.quickFolders.filterNot { it.id == folderId })
  }

  fun applySuggestedFolders(suggestedFolders: Map<String, List<String>>) = update { current ->
    val next =
      current.quickFolders.map { folder ->
        val seed = suggestedFolders[folder.id]
        if (seed != null) folder.copy(componentKeys = seed) else folder
      }
    current.copy(quickFolders = next)
  }

  fun addHostedWidget(meta: HostedWidgetMeta) = update { current ->
    current.copy(hostedWidgets = current.hostedWidgets + meta)
  }

  fun removeHostedWidget(appWidgetId: Int) = update { current ->
    current.copy(hostedWidgets = current.hostedWidgets.filterNot { it.appWidgetId == appWidgetId })
  }

  fun resizeHostedWidget(appWidgetId: Int, deltaDp: Int) = update { current ->
    current.copy(
      hostedWidgets =
        current.hostedWidgets.map { w ->
          if (w.appWidgetId == appWidgetId) w.copy(heightDp = (w.heightDp + deltaDp).coerceIn(110, 420))
          else w
        }
    )
  }

  fun setFocusMinutes(minutes: Int) = update { it.copy(focusMinutesTarget = minutes.coerceIn(5, 90)) }

  fun setPinnedNote(note: String) = update { it.copy(pinnedNote = note.take(160)) }

  companion object {
    private const val KEY_SETTINGS = "studio_settings_v2_json"
    private const val KEY_SEEDED = "v2_seeded_once"
    private const val KEY_V13_CONCISE_HOME = "v13_concise_home_migrated"
    private const val KEY_V14_BUBBLE_GLASS = "v14_bubble_glass_migrated"
    private const val KEY_V19_CLEAN_FOLDERS = "v19_clean_folders_fixed"
    private const val KEY_V21_FREE_SLOTS = "v21_free_home_slots_migrated"
  }
}
