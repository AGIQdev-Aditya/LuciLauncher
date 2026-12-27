package dev.luci.launcher.model

import android.content.ComponentName
import android.os.UserHandle
import kotlinx.serialization.Serializable

@Serializable
enum class BackdropStyle(val label: String) {
  PRISM("Prism"),
  DUSK("Dusk"),
  DOODLE_NOIR("Doodle Noir"),
  DOODLE_FLOW("Doodle Flow"),
  ORBIT("Orbit"),
  DOT_FIELD("Dots"),
  CUSTOM("My Photo"),
  PHONE("System Live"),
}

@Serializable
enum class HomeLayoutMode(val label: String) {
  HYBRID("5-OS Hybrid"),
  NIAGARA("Niagara Wave"),
}

@Serializable
enum class HomeWidgetStyle(val label: String) {
  BENTO("Bento"),
  FOLDERS("Folders"),
  MINIMAL("Clean"),
}

@Serializable
enum class ClockStyle(val label: String) {
  NDOT("NDot"),
  EDITORIAL("Editorial"),
  MODERN("Modern"),
}

@Serializable
enum class AccentPreset(val label: String, val argb: Long) {
  CORAL("Coral", 0xFFFF6B45),
  MINT("Mint", 0xFF6EE7B7),
  IRIS("Iris", 0xFFB8A9FF),
  ICE("Ice", 0xFF8ACAFF),
  MONO("Mono", 0xFFF3F5F8),
}

@Serializable
enum class DockSurface(val label: String) {
  LIQUID_GLASS("Liquid"),
  PIXEL_AIR("Pixel Air"),
  EDGE_COMPACT("Compact"),
  BARE("Bare"),
}

@Serializable
enum class GlassFinish(val label: String) {
  BUBBLE("Bubble"),
  CRYSTAL("Crystal"),
  FROSTED("Frosted"),
  SMOKED("Smoked"),
}

@Serializable
enum class IconLook(val label: String) {
  COLOR("Native"),
  CLEAR_GLASS("Glass"),
  MONOCHROME_NOTHING("Nothing"),
  TINTED("Tinted"),
}

@Serializable
enum class IconShapeStyle(val label: String) {
  SQUIRCLE("One UI"),
  IOS_ROUNDED("iOS"),
  CIRCLE("Pixel"),
}

@Serializable
enum class IconGlyphSize(val label: String, val scaleMultiplier: Float) {
  COMPACT("Compact", 0.86f),
  BALANCED("Balanced", 1.0f),
  LARGE("Large", 1.14f),
}

@Serializable
enum class MotionProfile(val label: String) {
  FLUID_SPRING("Spring"),
  CRISP_REDUCED("Crisp"),
}

@Serializable
enum class DrawerMode(val label: String) {
  NIAGARA_WAVE("Niagara"),
  GRID_AZ("Grid"),
  IOS_LIBRARY("Library"),
}

@Serializable
enum class SwipeDownAction(val label: String) {
  SPLIT_SHADE("Split"),
  NOTIFICATIONS("Notifs"),
  CONTROL_CENTER("Control"),
  SPOTLIGHT("Search"),
  RECENTS("Recents"),
}

@Serializable
data class HomeFolder(
  val id: String,
  val name: String,
  val colorArgb: Long = 0xFF8ACAFF,
  val componentKeys: List<String> = emptyList(),
)

@Serializable
data class HostedWidgetMeta(
  val appWidgetId: Int,
  val providerFlatten: String,
  val label: String,
  val pageIndex: Int = 0, // 0 = Smart Panel (Left), 2 = Focus/Widgets (Right)
  val heightDp: Int = 170,
)

@Serializable
data class StudioSettings(
  val homeLayout: HomeLayoutMode = HomeLayoutMode.HYBRID,
  val homeWidgetStyle: HomeWidgetStyle = HomeWidgetStyle.MINIMAL,
  val backdrop: BackdropStyle = BackdropStyle.PRISM,
  val clockStyle: ClockStyle = ClockStyle.NDOT,
  val accent: AccentPreset = AccentPreset.CORAL,
  val dockSurface: DockSurface = DockSurface.LIQUID_GLASS,
  val glassFinish: GlassFinish = GlassFinish.BUBBLE,
  val iconLook: IconLook = IconLook.COLOR,
  val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
  val iconGlyphSize: IconGlyphSize = IconGlyphSize.LARGE,
  val showHomeLabels: Boolean = true,
  val doubleTapToLock: Boolean = true,
  val customWallpaperVersion: Long = 0L,
  val motion: MotionProfile = MotionProfile.FLUID_SPRING,
  val haptics: Boolean = true,
  val autoKeyboardOnSearch: Boolean = false,
  val defaultDrawerMode: DrawerMode = DrawerMode.NIAGARA_WAVE,
  val swipeDownAction: SwipeDownAction = SwipeDownAction.SPLIT_SHADE,
  val dockPins: Map<Int, String> = emptyMap(),
  val homePinnedKeys: List<String> = emptyList(),
  val homePinnedSlots: Map<Int, String> = emptyMap(),
  val hiddenKeys: Set<String> = emptySet(),
  val quickFolders: List<HomeFolder> = emptyList(),
  val hostedWidgets: List<HostedWidgetMeta> = emptyList(),
  val launchCounts: Map<String, Int> = emptyMap(),
  val focusMinutesTarget: Int = 25,
  val pinnedNote: String = "",
)

enum class AppCategory(val title: String) {
  COMMUNICATION("Social & Comms"),
  PRODUCTIVITY("Study & Work"),
  MEDIA("Media & Camera"),
  GAMES("Games"),
  UTILITIES("Tools & System"),
}

data class AppEntry(
  val label: String,
  val packageName: String,
  val activityName: String,
  val componentKey: String,
  val componentName: ComponentName,
  val userHandle: UserHandle,
  val isWorkProfile: Boolean,
  val category: AppCategory,
)

data class AppShortcutItem(
  val id: String,
  val packageName: String,
  val shortLabel: String,
  val longLabel: String?,
  val userHandle: UserHandle,
)

data class DeviceVitals(
  val batteryPercent: Int = 100,
  val isCharging: Boolean = false,
  val isPluggedIn: Boolean = false,
  val isBypassLikely: Boolean = false,
  val isGameMode: Boolean = false,
  val chargeStatusLabel: String = "Battery",
  val currentMa: Int = 0,
  val maxChargingCurrentMa: Int = 0,
  val voltageMv: Int = 0,
  val watts: Float = 0f,
  val batteryTempC: Float = 0f,
  val pluggedSource: String = "Battery",
  val isTorchOn: Boolean = false,
  val wifiLabel: String = "Wi-Fi",
  val ddcGameCount: Int = 0,
  val ddcGameLabel: String? = null,
  val nextEventTitle: String? = null,
  val nextEventTimeLabel: String? = null,
)

data class LiveNotificationItem(
  val key: String,
  val packageName: String,
  val appName: String,
  val title: String,
  val text: String,
  val postTime: Long,
  val isOngoing: Boolean,
)

sealed interface CommandHit {
  data class MathResult(val expression: String, val formatted: String) : CommandHit
  data class QuickAction(
    val command: String,
    val title: String,
    val subtitle: String,
    val actionId: String,
  ) : CommandHit
}
