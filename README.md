# Luci Launcher (`dev.luci.launcher`)

A custom **5-OS Hybrid Android Home Launcher** combining the strongest UX elements from **Nothing OS**, **Google Pixel**, **Samsung One UI**, **iOS 26 Liquid Glass**, and **Niagara Launcher** — built with Jetpack Compose, Haze `2.2.0` (`hazeGlass`), Android `AppWidgetHost`, and privacy-first in-memory system telemetry.

## Highlights

- **Optical Liquid Glass (`Crystal`, `Frosted`, `Smoked`):** Real refractive `hazeGlass` lenses (`GlassOptics`, chromatic aberration, edge softness, pointer press spotlight) across the Dock, Search capsule, Dynamic Pill, One UI Folders, Smart Panel cards, and Android Widgets.
- **iOS 26 Clear Glass Icons (`Native`, `Glass`, `Nothing`, `Tinted`):** Extracts Android 13+ `AdaptiveIconDrawable.monochrome`, `AdaptiveIconDrawable.foreground`, or installed monochrome packs (`Arcticons You`), strips uniform OEM background plates, and composites bright glyphs onto translucent frosted squircles.
- **Nothing × Pixel Dynamic Pill:** Live compact & expanded status capsule with torch control, Wi-Fi/Bluetooth/Sound shortcuts, signed current/wattage telemetry (`mA` / `W`), Vivo Direct-Drive (`GameCube`) Bypass status, and calendar next-up.
- **5-OS 3-Page Home Workspace:**
  - **Left Smart Panel:** Power & Bypass monitor, live Android widgets (`AppWidgetHost`), and **swipe-to-dismiss Liquid Glass Notifications** (`NotificationListenerService` with `Clear`, app icons, relative timestamps, and tap-to-open).
  - **Center Home:** NDot / Editorial / Modern clock, One UI pop-up Glass Folders, 4×2 customizable grid, and bottom 5-slot Dock + `[Quick Tools] [Search] [Luci Studio]` bar.
  - **Right Workspace:** Focus timer station, pinned scratch note, and workspace widgets.
- **120fps Niagara Wave Drawer & Quick-Switch:**
  - Pre-warmed A–Z Wave list, Alphabet Grid, and iOS Category Library modes.
  - Single-line frosted spotlight search supporting fuzzy/acronym matching, inline math (`=24*365`), and `/commands` (`/torch`, `/bypass`, `/recents`, `/lock`, `/studio`, etc.).
  - Horizontal drag on the bottom Dock bar opens the Recent Apps Quick-Switch carousel (`UsageStatsManager`).
  - Split Home swipe-down: left half opens Android **Notifications**, right half opens **Control Center** (`EXPAND_STATUS_BAR` + Accessibility fallback).

## Tech Stack

- **Kotlin + Jetpack Compose** (Material 3, edge-to-edge, spring physics)
- **Haze `2.2.0`** (`haze-glass`, platform backdrop refraction)
- **Kotlinx Serialization** (`SharedPreferences` JSON state)
- **Android APIs:** `LauncherApps`, `AppWidgetHost`, `NotificationListenerService`, `AccessibilityService`, `UsageStatsManager`, `BatteryManager`, `CameraManager`

## Build & Run

```bash
./gradlew testDebugUnitTest assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```
