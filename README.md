# Luci Launcher (`dev.luci.launcher`)

A fast, **5-OS Hybrid Android Home Launcher** fusing **iOS 26 Liquid Glass optics**, **Nothing OS typography**, **Google Pixel gestures & At-a-Glance telemetry**, **Samsung One UI customization & pop-up folders**, and **Niagara Launcher's A–Z Wave Drawer** — built in Kotlin & Jetpack Compose.

---

## Screenshots

| Center Home (`Prism` + Bubble Glass) | `Doodle Flow` + Swipe Parallax | Left Smart Panel (Power & Notifs) | Niagara Wave Drawer | One UI-Style Settings |
| :---: | :---: | :---: | :---: | :---: |
| ![Center Home](docs/screenshots/home_prism.jpg) | ![Doodle Flow](docs/screenshots/home_doodle_flow.jpg) | ![Left Smart Panel](docs/screenshots/left_smart_panel.jpg) | ![Niagara Drawer](docs/screenshots/niagara_drawer.jpg) | ![One UI Settings](docs/screenshots/oneui_settings.jpg) |

---

## Install (APK Download — No Android Studio Needed)

1. Open the **[Releases](https://github.com/AGIQdev-Aditya/LuciLauncher/releases/latest)** page on your Android phone.
2. Download **`LuciLauncher-v2.4.0-arm64.apk`** and tap it to install *(allow "Install unknown apps" for your browser/Files app if prompted)*.
3. Open **Luci Launcher**, or set it as default in **Android Settings → Apps → Default apps → Home app → Luci Launcher** (also accessible inside **Luci Settings → Permissions & Vivo Power**).

> **Note on signing:** Release APKs on GitHub are currently signed with the project's standard debug/sideload keystore so anyone can install directly, and updates from the same release line install cleanly over earlier builds (`adb install -r`).

---

## Android Requirements

| Requirement | Details |
| :--- | :--- |
| **Minimum Android Version** | **Android 10 (API 29)** (`minSdk = 29`, `targetSdk = 35`) |
| **Recommended for Full Liquid Glass** | **Android 13+ (API 33+)** — required for AGSL `RuntimeShader` 2D **Bubble** lens refraction, chromatic dispersion, and live hardware `RenderEffect` blur |
| **CPU Architecture** | **64-bit `arm64-v8a`** *(modern phones since ~2018)* |
| **System Navigation Limitation** | Stock Android restricts the system bottom gesture pill inside *other open apps* to OEM Quickstep launchers (`MANAGE_ACTIVITY_TASKS`). On Home, swipe **left/right on Luci's Dock / Search bar** for instant Recent App Quick-Switching or run `/recents`. |

### Optional Permissions (All User-Controlled)
- **Accessibility Service** *(Recommended)*: Enables split swipe-down (**Left = Notifications**, **Right = Control Center**), **Double-Tap Empty Home to Lock**, and `/recents`.
- **Notification Access**: Enables live swipe-to-dismiss notification cards on the Left Smart Panel and icon unread badges.
- **Usage Access**: Enables real system recent-app ordering when swiping across the bottom Dock / Search bar *(gracefully falls back to Luci launch history if skipped)*.
- **Calendar (Read)**: Displays your next upcoming event in the top Dynamic Pill.

---

## Key Features (`v2.4.0`)

- **True 2D Optical Liquid Glass (`Bubble`, `Crystal`, `Frosted`, `Smoked`):** Custom AGSL plano-convex `BUBBLE_DOME_SHADER` with edge magnification, chromatic dispersion, and specular caustics powered by `io.github.kyant0:backdrop`.
- **Wallpapers & Native Doodle Parallax:**
  - Built-in **`Prism`**, **`Dusk`**, **`Doodle Noir`**, **`Doodle Flow`**, **`Orbit`**, and **`Dots`** (with smooth 3-page swipe parallax and full Liquid Glass light bending).
  - **`My Photo`**: Pick any custom image from your phone's Gallery with full Liquid Glass refraction.
  - **`System Live`**: Transparent window mode with `FLAG_SHOW_WALLPAPER` + parallax offset syncing for external live wallpaper apps (like *Doodle*). *(Note: Android isolates third-party Live Wallpaper surfaces from app shaders, so external live apps receive glossy optical edge highlights rather than pixel bending.)*
- **Clear Glass Icon Pack (`Native`, `Glass`, `Nothing`, `Tinted`):** Extracts Android 13+ monochrome layers, adaptive foregrounds, or installed icon packs (e.g. *Arcticons You*), normalizes transparent icon margins (`Compact` / `Balanced` / **`Large`**), and shapes icons (`One UI` / `iOS` / `Pixel`).
- **Free `4 × 5` Home Grid + Drawer-to-Home Drag:** Hold & drag any Home icon to any of the 20 grid slots (empty slots stay transparent), drag to the top **Remove from Home** pill, or hold & drag any app straight out of the App Drawer onto Home.
- **3-Page Workspace:**
  - **Left Smart Panel:** Live hardware/charging telemetry (`mA`, `W`, Vivo GameCube Direct-Drive Bypass status), Android AppWidgets, and swipe-right-to-dismiss Glass notifications.
  - **Center Home:** NDot / Editorial / Modern clock, Free `4 × 5` grid, 5-slot customizable Dock, and Quick Tools / Universal Search / Settings bar.
  - **Right Workspace:** Focus Timer (`15m / 25m / 50m`), pinned study note, and workspace widgets.
- **Niagara Wave / A–Z Grid / iOS Library Drawer:** Instant pre-cached icons, live Spotlight search with inline math (`=24*365`) and commands (`/torch`, `/recents`, `/lock`, `/wifi`, `/studio`).
- **One UI-Style Settings:** Collapsible search header, categorized cards with live previews, and full self-editable Folders (`New`, `Rename`, `Color`, `Edit Apps`, `Clean Auto-Sort`).

---

## Build From Source

Requires JDK 17 and Android SDK (`compileSdk = 37`):

```bash
git clone https://github.com/AGIQdev-Aditya/LuciLauncher.git
cd LuciLauncher
./gradlew testDebugUnitTest assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

---

## License

Licensed under the [MIT License](LICENSE).
