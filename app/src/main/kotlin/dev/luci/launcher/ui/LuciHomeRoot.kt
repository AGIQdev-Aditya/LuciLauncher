package dev.luci.launcher.ui

import android.Manifest
import android.app.Activity
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.luci.launcher.R
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.data.DeviceTelemetry
import dev.luci.launcher.data.LauncherPrefs
import dev.luci.launcher.data.RecentAppsTracker
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.BackdropStyle
import dev.luci.launcher.model.ClockStyle
import dev.luci.launcher.model.GlassFinish
import dev.luci.launcher.model.HomeFolder
import dev.luci.launcher.model.HostedWidgetMeta
import dev.luci.launcher.model.IconLook
import dev.luci.launcher.model.IconShapeStyle
import dev.luci.launcher.model.MotionProfile
import dev.luci.launcher.model.SwipeDownAction
import dev.luci.launcher.service.LuciAccessibilityService
import dev.luci.launcher.service.LuciNotificationService
import dev.luci.launcher.ui.components.AppContextSheet
import dev.luci.launcher.ui.components.AppIconView
import dev.luci.launcher.ui.components.BackdropArt
import dev.luci.launcher.ui.components.CenterHomePage
import dev.luci.launcher.ui.components.DockPickerSheet
import dev.luci.launcher.ui.components.DynamicPill
import dev.luci.launcher.ui.components.EditNoteDialog
import dev.luci.launcher.ui.components.FocusAndWidgetsRightPage
import dev.luci.launcher.ui.components.GlassDockAndSearch
import dev.luci.launcher.ui.components.GlassRole
import dev.luci.launcher.ui.components.LocalIconGlyphScale
import dev.luci.launcher.ui.components.LocalLiveSystemWallpaper
import dev.luci.launcher.ui.components.OneUiFolderOverlay
import dev.luci.launcher.ui.components.QuickToolsSheet
import dev.luci.launcher.ui.components.RecentSwitcherOverlay
import dev.luci.launcher.ui.components.SmartDashboardLeftPage
import dev.luci.launcher.ui.components.luciGlass
import dev.luci.launcher.ui.drawer.AppDrawerSheet
import dev.luci.launcher.ui.studio.LuciStudioSheet
import dev.luci.launcher.widget.LuciWidgetManager
import dev.luci.launcher.widget.WidgetPickerSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun LuciHomeRoot(
  prefs: LauncherPrefs,
  appRepo: AppRepository,
  telemetry: DeviceTelemetry,
  homeTrigger: Int,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val localView = LocalView.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scope = rememberCoroutineScope()

  val settings by prefs.settings.collectAsState()
  val apps by appRepo.apps.collectAsState()
  val vitals by telemetry.vitals.collectAsState()
  val notifications by LuciNotificationService.notifications.collectAsState()
  val badgeCounts by LuciNotificationService.badgeCounts.collectAsState()

  var recentApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
  var hasUsageAccess by remember { mutableStateOf(RecentAppsTracker.hasUsageAccess(context)) }
  var switcherActive by remember { mutableStateOf(false) }
  var selectedRecentIdx by remember { mutableIntStateOf(0) }
  var dockWidthPx by remember { mutableIntStateOf(1) }
  var revealCounter by remember { mutableIntStateOf(0) }

  LaunchedEffect(apps, settings.launchCounts, revealCounter) {
    if (apps.isNotEmpty()) {
      hasUsageAccess = RecentAppsTracker.hasUsageAccess(context)
      recentApps = RecentAppsTracker.loadRecentApps(context, apps, settings.launchCounts, limit = 6)
    }
  }

  val widgetManager = remember { LuciWidgetManager(context) }
  val backdrop = rememberLayerBackdrop()
  val accentColor = remember(settings.accent) { Color(settings.accent.argb) }

  // 3-page Home Workspace: 0 = Left Smart Panel, 1 = Center Hero (Default), 2 = Right Focus/Widgets
  val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })

  // 1:1 finger-tracked Drawer progress (0f = closed, 1f = open)
  val drawerProgress = remember { Animatable(0f) }

  var studioOpen by remember { mutableStateOf(false) }
  var homeEditMode by remember { mutableStateOf(false) }
  var activeDrag by remember { mutableStateOf<ActiveAppDrag?>(null) }
  var homeGridBounds by remember { mutableStateOf<ComposeRect?>(null) }
  var removePillBounds by remember { mutableStateOf<ComposeRect?>(null) }
  val isOverRemovePill =
    remember(activeDrag, removePillBounds) {
      val drag = activeDrag ?: return@remember false
      val pill = removePillBounds ?: return@remember false
      ComposeRect(pill.left - 24f, pill.top - 24f, pill.right + 24f, pill.bottom + 24f).contains(drag.pointerPos)
    }
  val hoveredSlot =
    remember(activeDrag, homeGridBounds, isOverRemovePill) {
      val drag = activeDrag
      if (drag == null || isOverRemovePill) null
      else computeGridSlot(drag.pointerPos, homeGridBounds, allowSoftVerticalSnap = drag.fromSlot == null)
    }
  var quickToolsOpen by remember { mutableStateOf(false) }
  var dockPickerSlot by remember { mutableIntStateOf(-1) }
  var contextApp by remember { mutableStateOf<AppEntry?>(null) }
  var openFolder by remember { mutableStateOf<HomeFolder?>(null) }
  var editingNote by remember { mutableStateOf(false) }
  var widgetPickerPage by remember { mutableIntStateOf(-1) }
  var pendingWidgetBind by remember { mutableStateOf<Triple<Int, AppWidgetProviderInfo, Pair<String, Int>>?>(null) }

  val openDrawer: () -> Unit = {
    scope.launch {
      val spec =
        if (settings.motion == MotionProfile.FLUID_SPRING) spring<Float>(0.84f, 520f)
        else tween(180)
      drawerProgress.animateTo(1f, spec)
    }
  }
  val closeDrawer: () -> Unit = {
    focusManager.clearFocus(force = true)
    keyboardController?.hide()
    scope.launch {
      val spec =
        if (settings.motion == MotionProfile.FLUID_SPRING) spring<Float>(0.90f, 580f)
        else tween(160)
      drawerProgress.animateTo(0f, spec)
    }
  }

  // First-boot intelligent Home & Folder seeding from actual installed Vivo T4x apps
  LaunchedEffect(apps) {
    if (apps.isNotEmpty()) {
      val suggestedHome =
        apps
          .sortedBy {
            when {
              it.packageName.contains("whatsapp") -> 0
              it.packageName.contains("youtube") -> 1
              it.packageName.contains("openai") || it.packageName.contains("chatgpt") -> 2
              it.packageName.contains("spotify") || it.packageName.contains("music") -> 3
              it.packageName.contains("chrome") || it.packageName.contains("brave") -> 4
              it.packageName.contains("clock") || it.packageName.contains("deskclock") -> 5
              it.packageName.contains("settings") -> 6
              else -> 50
            }
          }
          .map { it.componentKey }
          .take(8)

      prefs.seedInitialHomeAndFoldersIfNeeded(
        suggestedHomeKeys = suggestedHome,
        suggestedFolders = AppRepository.buildSuggestedFolders(apps),
      )
    }
  }

  val calendarPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) telemetry.refreshLiveExtras()
    }

  val customWallpaperLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
      if (uri != null) {
        scope.launch {
          val saved =
            withContext(Dispatchers.IO) {
              runCatching {
                val outFile = File(context.filesDir, "custom_wallpaper.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                  outFile.outputStream().use { output -> input.copyTo(output) }
                  true
                } ?: false
              }.getOrDefault(false)
            }
          if (saved) {
            prefs.setCustomWallpaperVersion(System.currentTimeMillis())
            Toast.makeText(context, "Custom photo wallpaper applied!", Toast.LENGTH_SHORT).show()
          } else {
            Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
          }
        }
      }
    }

  val widgetConfigLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val pending = pendingWidgetBind
      pendingWidgetBind = null
      if (pending != null) {
        val (widgetId, info, labelPage) = pending
        if (result.resultCode == Activity.RESULT_OK) {
          prefs.addHostedWidget(
            HostedWidgetMeta(
              appWidgetId = widgetId,
              providerFlatten = info.provider.flattenToString(),
              label = labelPage.first,
              pageIndex = labelPage.second,
              heightDp = info.minHeight.coerceIn(130, 260),
            )
          )
        } else {
          widgetManager.deleteId(widgetId)
        }
      }
    }

  val widgetBindLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val pending = pendingWidgetBind
      if (pending != null && result.resultCode == Activity.RESULT_OK) {
        val (widgetId, info, labelPage) = pending
        if (info.configure != null) {
          runCatching {
            val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
              component = info.configure
              putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            widgetConfigLauncher.launch(cfgIntent)
          }.onFailure {
            pendingWidgetBind = null
            prefs.addHostedWidget(
              HostedWidgetMeta(
                appWidgetId = widgetId,
                providerFlatten = info.provider.flattenToString(),
                label = labelPage.first,
                pageIndex = labelPage.second,
                heightDp = info.minHeight.coerceIn(130, 260),
              )
            )
          }
        } else {
          pendingWidgetBind = null
          prefs.addHostedWidget(
            HostedWidgetMeta(
              appWidgetId = widgetId,
              providerFlatten = info.provider.flattenToString(),
              label = labelPage.first,
              pageIndex = labelPage.second,
              heightDp = info.minHeight.coerceIn(130, 260),
            )
          )
        }
      } else {
        pending?.let { widgetManager.deleteId(it.first) }
        pendingWidgetBind = null
      }
    }

  val attachWidget: (AppWidgetProviderInfo, String, Int) -> Unit = { info, label, targetPage ->
    val id = widgetManager.allocateId()
    val allowed = widgetManager.tryBind(id, info.provider)
    if (allowed) {
      if (info.configure != null) {
        pendingWidgetBind = Triple(id, info, label to targetPage)
        runCatching {
          val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = info.configure
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
          }
          widgetConfigLauncher.launch(cfgIntent)
        }.onFailure {
          pendingWidgetBind = null
          prefs.addHostedWidget(
            HostedWidgetMeta(
              appWidgetId = id,
              providerFlatten = info.provider.flattenToString(),
              label = label,
              pageIndex = targetPage,
              heightDp = info.minHeight.coerceIn(130, 260),
            )
          )
        }
      } else {
        prefs.addHostedWidget(
          HostedWidgetMeta(
            appWidgetId = id,
            providerFlatten = info.provider.flattenToString(),
            label = label,
            pageIndex = targetPage,
            heightDp = info.minHeight.coerceIn(130, 260),
          )
        )
      }
    } else {
      pendingWidgetBind = Triple(id, info, label to targetPage)
      widgetBindLauncher.launch(widgetManager.buildBindIntent(id, info))
    }
  }

  LaunchedEffect(homeTrigger) {
    if (homeTrigger > 0) {
      closeDrawer()
      studioOpen = false
      homeEditMode = false
      quickToolsOpen = false
      dockPickerSlot = -1
      contextApp = null
      openFolder = null
      widgetPickerPage = -1
      if (pagerState.currentPage != 1) {
        scope.launch { pagerState.animateScrollToPage(1) }
      }
      revealCounter++
    }
  }

  LaunchedEffect(Unit) {
    while (true) {
      delay(2_500L)
      telemetry.refreshLiveExtras()
    }
  }

  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> {
          appRepo.start()
          telemetry.start()
          widgetManager.startListening()
        }
        Lifecycle.Event.ON_RESUME -> {
          revealCounter++
          telemetry.refreshLiveExtras()
        }
        Lifecycle.Event.ON_STOP -> {
          telemetry.stop()
          widgetManager.stopListening()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(obs)
      appRepo.stop()
      telemetry.stop()
      widgetManager.stopListening()
    }
  }

  val isDrawerVisible by remember { derivedStateOf { drawerProgress.value > 0.01f } }
  val isDrawerSettledOpen by remember { derivedStateOf { drawerProgress.value > 0.92f } }

  LaunchedEffect(isDrawerSettledOpen) {
    if (!isDrawerSettledOpen) {
      focusManager.clearFocus(force = true)
      keyboardController?.hide()
    }
  }

  BackHandler(enabled = true) {
    when {
      contextApp != null -> contextApp = null
      openFolder != null -> openFolder = null
      dockPickerSlot >= 0 -> dockPickerSlot = -1
      widgetPickerPage >= 0 -> widgetPickerPage = -1
      quickToolsOpen -> quickToolsOpen = false
      homeEditMode -> homeEditMode = false
      studioOpen -> studioOpen = false
      isDrawerVisible -> closeDrawer()
      pagerState.currentPage != 1 -> scope.launch { pagerState.animateScrollToPage(1) }
      else -> Unit
    }
  }

  val executeAction: (String) -> Unit = { actionId ->
    when (actionId) {
      "torch" -> {
        if (!telemetry.toggleTorch()) {
          Toast.makeText(context, "Flashlight unavailable", Toast.LENGTH_SHORT).show()
        }
      }
      "studio" -> {
        closeDrawer()
        studioOpen = true
      }
      "recents" -> {
        if (!LuciAccessibilityService.openRecents()) {
          Toast.makeText(
            context,
            "Enable Luci Notifications, Control & Lock in Accessibility for System Recents",
            Toast.LENGTH_SHORT,
          ).show()
          appRepo.launchSystemAction("accessibility")
        }
      }
      "calendar" -> {
        if (
          ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) !=
            PackageManager.PERMISSION_GRANTED
        ) {
          calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
        if (!appRepo.launchSystemAction("calendar")) {
          Toast.makeText(context, "No calendar app found", Toast.LENGTH_SHORT).show()
        }
      }
      else -> {
        if (!appRepo.launchSystemAction(actionId)) {
          Toast.makeText(context, "Action unavailable on this device", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  // Sync Android system / live wallpaper parallax (e.g. Doodle) with horizontal page swipes
  LaunchedEffect(pagerState.currentPage, pagerState.currentPageOffsetFraction, settings.backdrop) {
    if (settings.backdrop == BackdropStyle.PHONE) {
      val token = localView.windowToken
      if (token != null) {
        runCatching {
          val wm = WallpaperManager.getInstance(context)
          wm.setWallpaperOffsetSteps(0.5f, 1f)
          val xFraction = ((pagerState.currentPage + pagerState.currentPageOffsetFraction) / 2f).coerceIn(0f, 1f)
          wm.setWallpaperOffsets(token, xFraction, 0.5f)
        }
      }
    }
  }

  CompositionLocalProvider(
    LocalIconGlyphScale provides settings.iconGlyphSize.scaleMultiplier,
    LocalLiveSystemWallpaper provides (settings.backdrop == BackdropStyle.PHONE),
  ) {
  BoxWithConstraints(Modifier.fillMaxSize()) {
    val screenHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

    val pageProgress = ((pagerState.currentPage + pagerState.currentPageOffsetFraction) / 2f).coerceIn(0f, 1f)

    BackdropArt(
      style = settings.backdrop,
      accentColor = accentColor,
      motion = settings.motion,
      backdrop = backdrop,
      customWallpaperVersion = settings.customWallpaperVersion,
      pageProgress = pageProgress,
    )

    // Interactive 1:1 Home Surface — zero recomposition during finger drag!
    var lastTapMs by remember { mutableLongStateOf(0L) }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            val p = drawerProgress.value
            val scale = 1f - (p * 0.11f)
            scaleX = scale
            scaleY = scale
            alpha = (1f - p * 0.72f).coerceIn(0.15f, 1f)
          }
          .pointerInput(homeEditMode, settings.haptics) {
            val slop = viewConfiguration.touchSlop
            val holdTimeoutMs = viewConfiguration.longPressTimeoutMillis + 60L
            val doubleTapMs = viewConfiguration.doubleTapTimeoutMillis
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              var moved = false
              var triggeredLong = false
              val downTime = System.currentTimeMillis()
              while (true) {
                val elapsed = System.currentTimeMillis() - downTime
                val remaining = (holdTimeoutMs - elapsed).coerceAtLeast(1L)
                val event = withTimeoutOrNull(remaining) { awaitPointerEvent() }
                if (event == null) {
                  // Held past extended longPressTimeout + 60ms without moving -> toggle Home Edit Mode
                  if (!moved && activeDrag == null && contextApp == null && !studioOpen && openFolder == null && drawerProgress.value < 0.05f) {
                    triggeredLong = true
                    if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    homeEditMode = !homeEditMode
                  }
                  break
                }
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val delta = change.position - down.position
                if (abs(delta.x) > slop || abs(delta.y) > slop) {
                  moved = true
                  break
                }
                if (!change.pressed) {
                  if (!moved && !triggeredLong) {
                    val now = System.currentTimeMillis()
                    if (now - lastTapMs <= doubleTapMs) {
                      lastTapMs = 0L
                      if (!homeEditMode && settings.doubleTapToLock) {
                        if (!LuciAccessibilityService.lockScreen()) {
                          Toast.makeText(context, "Enable Luci Accessibility in Settings for double-tap lock", Toast.LENGTH_SHORT).show()
                        }
                      }
                    } else {
                      lastTapMs = now
                    }
                  }
                  break
                }
              }
            }
          }
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      Column(
        modifier = Modifier.widthIn(max = 468.dp).fillMaxSize().align(Alignment.BottomCenter),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // 1. iOS Dynamic Pill + Pixel Live Hardware Status
        DynamicPill(
          vitals = vitals,
          unreadCount = badgeCounts.values.sum(),
          settings = settings,
          accentColor = accentColor,
          backdrop = backdrop,
          onToggleTorch = { executeAction("torch") },
          onAction = executeAction,
          onOpenStudio = { studioOpen = true },
        )

        Spacer(Modifier.height(10.dp))

        // 2. 3-Page Flagship Home Pager (full-height right down to Dock so bottom gap & dots always swipe!)
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .pointerInput(settings.swipeDownAction) {
                val tracker = VelocityTracker()
                var draggingDrawer = false
                var swipeDownDone = false
                var totalDy = 0f
                var startX = size.width * 0.5f
                detectVerticalDragGestures(
                  onDragStart = { offset ->
                    tracker.resetTracking()
                    draggingDrawer = false
                    swipeDownDone = false
                    totalDy = 0f
                    startX = offset.x
                  },
                  onVerticalDrag = { change, dragAmount ->
                    if (activeDrag != null) {
                      draggingDrawer = false
                      swipeDownDone = true
                      return@detectVerticalDragGestures
                    }
                    tracker.addPosition(change.uptimeMillis, change.position)
                    totalDy += dragAmount
                    if (totalDy < -18f || draggingDrawer) {
                      draggingDrawer = true
                      change.consume()
                      val next = (drawerProgress.value - (dragAmount / (screenHeightPx * 0.72f))).coerceIn(0f, 1f)
                      scope.launch { drawerProgress.snapTo(next) }
                    } else if (totalDy > 72f && !swipeDownDone) {
                      swipeDownDone = true
                      if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      val isLeft = startX < size.width * 0.5f
                      val opened =
                        when (settings.swipeDownAction) {
                          SwipeDownAction.SPLIT_SHADE ->
                            if (isLeft) appRepo.expandNotificationPanel() else appRepo.expandControlPanel()
                          SwipeDownAction.NOTIFICATIONS -> appRepo.expandNotificationPanel()
                          SwipeDownAction.CONTROL_CENTER -> appRepo.expandControlPanel()
                          SwipeDownAction.SPOTLIGHT -> {
                            openDrawer()
                            true
                          }
                          SwipeDownAction.RECENTS -> appRepo.launchSystemAction("recents")
                        }
                      if (!opened) {
                        Toast.makeText(
                          context,
                          "Enable Luci Accessibility once for Notifications & Control Center gestures",
                          Toast.LENGTH_SHORT,
                        ).show()
                        executeAction("accessibility")
                      }
                    }
                  },
                  onDragEnd = {
                    if (draggingDrawer) {
                      val vy = tracker.calculateVelocity().y
                      if (vy < -650f || drawerProgress.value > 0.28f) openDrawer()
                      else closeDrawer()
                    }
                  },
                  onDragCancel = {
                    if (draggingDrawer) closeDrawer()
                  },
                )
              },
        ) {
          HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
          ) { page ->
          when (page) {
            0 ->
              SmartDashboardLeftPage(
                settings = settings,
                vitals = vitals,
                notifications = notifications,
                apps = apps,
                widgetManager = widgetManager,
                accentColor = accentColor,
                backdrop = backdrop,
                onToggleTorch = { executeAction("torch") },
                onSystemAction = executeAction,
                appRepo = appRepo,
                onOpenNotification = { item ->
                  if (!LuciNotificationService.openNotification(item)) {
                    val target = apps.firstOrNull { it.packageName == item.packageName }
                    if (target != null) {
                      prefs.recordLaunch(target.componentKey)
                      appRepo.launchApp(target, null, null, false)
                    }
                  }
                },
                onDismissNotification = { item ->
                  LuciNotificationService.dismissNotification(item)
                },
                onClearNotifications = {
                  LuciNotificationService.clearDismissible()
                },
                onAddWidget = { p -> widgetPickerPage = p },
                onResizeWidget = { id, d -> prefs.resizeHostedWidget(id, d) },
                onRemoveWidget = { id ->
                  widgetManager.deleteId(id)
                  prefs.removeHostedWidget(id)
                },
              )

            1 ->
              CenterHomePage(
                settings = settings,
                vitals = vitals,
                apps = apps,
                badgeCounts = badgeCounts,
                appRepo = appRepo,
                accentColor = accentColor,
                backdrop = backdrop,
                triggerReveal = revealCounter,
                draggingComponentKey = activeDrag?.entry?.componentKey,
                hoveredSlot = hoveredSlot,
                onHomeGridBounds = { rect -> homeGridBounds = rect },
                onStartHomeDrag = { entry, fromSlot, pos ->
                  if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  homeEditMode = false
                  activeDrag = ActiveAppDrag(entry = entry, fromSlot = fromSlot, pointerPos = pos)
                },
                onHomeDragMove = { pos ->
                  activeDrag = activeDrag?.copy(pointerPos = pos)
                },
                onHomeDragEnd = { pos ->
                  val drag = activeDrag
                  activeDrag = null
                  if (drag != null) {
                    val overRemove =
                      removePillBounds?.let { pill ->
                        ComposeRect(pill.left - 24f, pill.top - 24f, pill.right + 24f, pill.bottom + 24f).contains(pos)
                      } == true
                    if (overRemove) {
                      if (drag.fromSlot != null) {
                        prefs.removeHomeApp(drag.entry.componentKey)
                        Toast.makeText(context, "Removed ${drag.entry.label} from Home", Toast.LENGTH_SHORT).show()
                      }
                    } else {
                      val slot = computeGridSlot(pos, homeGridBounds, allowSoftVerticalSnap = true)
                      if (slot != null) {
                        prefs.placeHomeAppAtSlot(drag.entry.componentKey, slot)
                      }
                    }
                  }
                },
                onHomeDragCancel = { activeDrag = null },
                onClockTap = { executeAction("alarms") },
                onGlanceTap = {
                  if (vitals.nextEventTitle != null) executeAction("calendar")
                  else scope.launch { pagerState.animateScrollToPage(0) }
                },
                onLaunchApp = { entry, view, bounds ->
                  prefs.recordLaunch(entry.componentKey)
                  if (!appRepo.launchApp(entry, view, bounds, settings.motion == MotionProfile.FLUID_SPRING)) {
                    Toast.makeText(context, "Unable to launch ${entry.label}", Toast.LENGTH_SHORT).show()
                  }
                },
                onLongPressApp = { entry -> contextApp = entry },
                onOpenFolder = { folder -> openFolder = folder },
                onOpenNoteEditor = { editingNote = true },
                onOpenLeftPanel = { scope.launch { pagerState.animateScrollToPage(0) } },
                onOpenDrawer = openDrawer,
              )

            else ->
              FocusAndWidgetsRightPage(
                settings = settings,
                vitals = vitals,
                apps = apps,
                badgeCounts = badgeCounts,
                appRepo = appRepo,
                widgetManager = widgetManager,
                accentColor = accentColor,
                backdrop = backdrop,
                onLaunchApp = { entry, view, bounds ->
                  prefs.recordLaunch(entry.componentKey)
                  if (!appRepo.launchApp(entry, view, bounds, settings.motion == MotionProfile.FLUID_SPRING)) {
                    Toast.makeText(context, "Unable to launch ${entry.label}", Toast.LENGTH_SHORT).show()
                  }
                },
                onLongPressApp = { entry -> contextApp = entry },
                onOpenFolder = { folder -> openFolder = folder },
                onOpenLeftPanel = { scope.launch { pagerState.animateScrollToPage(0) } },
                onSetFocusMinutes = { prefs.setFocusMinutes(it) },
                onEditNote = { editingNote = true },
                onAddWidget = { p -> widgetPickerPage = p },
                onResizeWidget = { id, d -> prefs.resizeHostedWidget(id, d) },
                onRemoveWidget = { id ->
                  widgetManager.deleteId(id)
                  prefs.removeHostedWidget(id)
                },
              )
          }
          }

          // Crisp 3-Page Dots Indicator overlaid at bottom edge of Pager so every touch stays swipeable
          Row(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            repeat(3) { idx ->
              val active = pagerState.currentPage == idx
              Box(
                modifier =
                  Modifier.height(5.dp)
                    .width(if (active) 18.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (active) accentColor else Color.White.copy(alpha = 0.28f))
              )
            }
          }
        }

        // 3. Recent Apps Carousel (pops cleanly above Dock when swiping left/right across bottom bar!)
        RecentSwitcherOverlay(
          visible = switcherActive,
          recentApps = recentApps,
          selectedIndex = selectedRecentIdx,
          hasUsageAccess = hasUsageAccess,
          settings = settings,
          badgeCounts = badgeCounts,
          appRepo = appRepo,
          accentColor = accentColor,
          backdrop = backdrop,
          modifier = Modifier.padding(bottom = 10.dp),
        )

        // 4. Home Customize Tray (when Long-Press Edit Mode active) OR Normal Dock + Search
        if (homeEditMode) {
          val panelShape = RoundedCornerShape(26.dp)
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .luciGlass(backdrop = backdrop, shape = panelShape, finish = GlassFinish.CRYSTAL, role = GlassRole.OVERLAY)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
              Column(Modifier.weight(1f)) {
                Text("Customize Home", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Text("Hold & drag any app on Home · Tap chips below to style", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
              }
              Text(
                text = "Settings",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier =
                  Modifier.clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable {
                      homeEditMode = false
                      studioOpen = true
                    }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Done",
                color = Color(0xFF0A1424),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier =
                  Modifier.clip(CircleShape)
                    .background(accentColor)
                    .clickable { homeEditMode = false }
                    .padding(horizontal = 13.dp, vertical = 6.dp),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(7.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              GlassFinish.entries.forEach { finish ->
                val selected = settings.glassFinish == finish
                Text(
                  text = finish.label,
                  color = if (selected) Color(0xFF0A1424) else Color.White,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  modifier =
                    Modifier.clip(CircleShape)
                      .background(if (selected) accentColor else Color.White.copy(alpha = 0.12f))
                      .clickable { prefs.setGlassFinish(finish) }
                      .padding(horizontal = 11.dp, vertical = 6.dp),
                )
              }
              IconLook.entries.forEach { look ->
                val selected = settings.iconLook == look
                Text(
                  text = look.label,
                  color = if (selected) Color(0xFF0A1424) else Color.White.copy(alpha = 0.88f),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium,
                  modifier =
                    Modifier.clip(CircleShape)
                      .background(if (selected) accentColor.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.08f))
                      .clickable { prefs.setIconLook(look) }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(7.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconShapeStyle.entries.forEach { shape ->
                val selected = settings.iconShape == shape
                Text(
                  text = shape.label,
                  color = if (selected) Color(0xFF0A1424) else Color.White.copy(alpha = 0.88f),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium,
                  modifier =
                    Modifier.clip(CircleShape)
                      .background(if (selected) accentColor else Color.White.copy(alpha = 0.09f))
                      .clickable { prefs.setIconShape(shape) }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
              ClockStyle.entries.forEach { clk ->
                val selected = settings.clockStyle == clk
                Text(
                  text = clk.label,
                  color = if (selected) Color(0xFF0A1424) else Color.White.copy(alpha = 0.88f),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium,
                  modifier =
                    Modifier.clip(CircleShape)
                      .background(if (selected) accentColor else Color.White.copy(alpha = 0.09f))
                      .clickable { prefs.setClockStyle(clk) }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
              BackdropStyle.entries.forEach { bg ->
                val selected = settings.backdrop == bg
                Text(
                  text = bg.label,
                  color = if (selected) Color(0xFF0A1424) else Color.White.copy(alpha = 0.88f),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium,
                  modifier =
                    Modifier.clip(CircleShape)
                      .background(if (selected) accentColor else Color.White.copy(alpha = 0.09f))
                      .clickable { prefs.setBackdrop(bg) }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        } else {
        // Normal Dock + Universal Search (swipe up = Drawer, swipe left/right = Quick Switch Recent Apps!)
        val dockTracker = remember { VelocityTracker() }
        var dockDragging = remember { false }
        GlassDockAndSearch(
          settings = settings,
          apps = apps,
          badgeCounts = badgeCounts,
          appRepo = appRepo,
          accentColor = accentColor,
          backdrop = backdrop,
          triggerReveal = revealCounter,
          onLaunchApp = { entry, view, bounds ->
            prefs.recordLaunch(entry.componentKey)
            if (!appRepo.launchApp(entry, view, bounds, settings.motion == MotionProfile.FLUID_SPRING)) {
              Toast.makeText(context, "Unable to launch ${entry.label}", Toast.LENGTH_SHORT).show()
            }
          },
          onLaunchFallbackDock = { slot ->
            if (!appRepo.launchFallbackDockIntent(slot)) dockPickerSlot = slot
          },
          onLongPressDock = { slot -> dockPickerSlot = slot },
          onOpenQuickTools = { quickToolsOpen = true },
          onOpenSearch = openDrawer,
          onOpenStudio = { studioOpen = true },
          modifier =
            Modifier.onSizeChanged { dockWidthPx = it.width.coerceAtLeast(1) }
              .pointerInput(recentApps, settings.haptics) {
                val stepPx = with(density) { 48.dp.toPx() }.coerceAtLeast(1f)
                var totalDx = 0f
                detectHorizontalDragGestures(
                  onDragStart = {
                    if (recentApps.isNotEmpty()) {
                      switcherActive = true
                      totalDx = 0f
                      selectedRecentIdx = 0
                      if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                  },
                  onHorizontalDrag = { change, dragAmount ->
                    if (switcherActive && recentApps.isNotEmpty()) {
                      change.consume()
                      totalDx += dragAmount
                      val idx = (abs(totalDx) / stepPx).toInt().coerceIn(0, recentApps.lastIndex)
                      if (idx != selectedRecentIdx) {
                        selectedRecentIdx = idx
                        if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      }
                    }
                  },
                  onDragEnd = {
                    val chosen = if (switcherActive) recentApps.getOrNull(selectedRecentIdx) else null
                    switcherActive = false
                    if (chosen != null) {
                      prefs.recordLaunch(chosen.componentKey)
                      appRepo.launchApp(chosen, null, null, false)
                    }
                  },
                  onDragCancel = { switcherActive = false },
                )
              }
              .pointerInput(Unit) {
              var totalDy = 0f
              detectVerticalDragGestures(
                onDragStart = {
                  dockTracker.resetTracking()
                  dockDragging = false
                  totalDy = 0f
                },
                onVerticalDrag = { change, dragAmount ->
                  dockTracker.addPosition(change.uptimeMillis, change.position)
                  totalDy += dragAmount
                  if (totalDy < -14f || dockDragging) {
                    dockDragging = true
                    change.consume()
                    val next = (drawerProgress.value - (dragAmount / (screenHeightPx * 0.72f))).coerceIn(0f, 1f)
                    scope.launch { drawerProgress.snapTo(next) }
                  }
                },
                onDragEnd = {
                  if (dockDragging) {
                    val vy = dockTracker.calculateVelocity().y
                    if (vy < -600f || drawerProgress.value > 0.25f) openDrawer()
                    else closeDrawer()
                  }
                },
                onDragCancel = { if (dockDragging) closeDrawer() },
              )
            },
        )
        }
      }
    }

    // Pre-warmed 120fps Finger-tracked Niagara Drawer Overlay (zero composition jank on drag!)
    Box(
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            val p = drawerProgress.value
            translationY = (1f - p) * screenHeightPx
            alpha = (p * 1.25f).coerceIn(0f, 1f)
            val s = 0.96f + 0.04f * p
            scaleX = s
            scaleY = s
          }
    ) {
      AppDrawerSheet(
        apps = apps,
        badgeCounts = badgeCounts,
        settings = settings,
        appRepo = appRepo,
        accentColor = accentColor,
        backdrop = backdrop,
        isOpen = isDrawerSettledOpen,
        onDragDeltaY = { dy ->
          val next = (drawerProgress.value - (dy / (screenHeightPx * 0.72f))).coerceIn(0f, 1f)
          scope.launch { drawerProgress.snapTo(next) }
        },
        onDragReleaseVelocityY = { vy ->
          if (vy > 600f || drawerProgress.value < 0.72f) closeDrawer()
          else openDrawer()
        },
        onLaunchApp = { entry, view, bounds ->
          prefs.recordLaunch(entry.componentKey)
          if (appRepo.launchApp(entry, view, bounds, settings.motion == MotionProfile.FLUID_SPRING)) {
            closeDrawer()
          } else {
            Toast.makeText(context, "Unable to launch ${entry.label}", Toast.LENGTH_SHORT).show()
          }
        },
        onLongPressApp = { entry -> contextApp = entry },
        onStartDrawerDrag = { entry, pos ->
          if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          activeDrag = ActiveAppDrag(entry = entry, fromSlot = null, pointerPos = pos)
          closeDrawer()
          if (pagerState.currentPage != 1) {
            scope.launch { pagerState.animateScrollToPage(1) }
          }
        },
        onDrawerDragMove = { pos ->
          activeDrag = activeDrag?.copy(pointerPos = pos)
        },
        onDrawerDragEnd = { pos ->
          val drag = activeDrag
          activeDrag = null
          if (drag != null) {
            val overRemove =
              removePillBounds?.let { pill ->
                ComposeRect(pill.left - 24f, pill.top - 24f, pill.right + 24f, pill.bottom + 24f).contains(pos)
              } == true
            if (!overRemove) {
              val slot = computeGridSlot(pos, homeGridBounds, allowSoftVerticalSnap = true)
              if (slot != null) {
                prefs.placeHomeAppAtSlot(drag.entry.componentKey, slot)
                Toast.makeText(context, "Added ${drag.entry.label} to Home", Toast.LENGTH_SHORT).show()
              }
            }
          }
        },
        onDrawerDragCancel = { activeDrag = null },
        onExecuteCommand = executeAction,
        onToggleDrawerMode = { prefs.setDrawerMode(it) },
        onCopiedToast = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
        onDismiss = closeDrawer,
      )
    }

    // Full-Screen Liquid Glass Settings Space
    AnimatedVisibility(
      visible = studioOpen,
      enter = fadeIn(tween(170)) + slideInVertically(spring(0.86f, 540f)) { it / 6 },
      exit = fadeOut(tween(130)) + slideOutVertically(tween(130)) { it / 6 },
    ) {
      LuciStudioSheet(
        settings = settings,
        apps = apps,
        prefs = prefs,
        appRepo = appRepo,
        accentColor = accentColor,
        backdrop = backdrop,
        hasUsageAccess = hasUsageAccess,
        hasAccessibility = LuciAccessibilityService.isConnected(),
        hasNotifAccess = LuciNotificationService.isEnabled(context),
        onPickCustomWallpaper = { customWallpaperLauncher.launch("image/*") },
        onOpenDoodleOrLiveWallpaper = { executeAction("doodle_wallpaper") },
        onOpenSystemWallpaperPicker = { executeAction("wallpaper") },
        onSyncSystemWallpaper = {
          scope.launch {
            val ok =
              withContext(Dispatchers.IO) {
                runCatching {
                  val bmp =
                    if (settings.backdrop == BackdropStyle.CUSTOM) {
                      val file = File(context.filesDir, "custom_wallpaper.jpg")
                      if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                    } else {
                      val resId =
                        if (settings.backdrop == BackdropStyle.DUSK) R.drawable.luci_dusk
                        else R.drawable.luci_prism
                      BitmapFactory.decodeResource(context.resources, resId)
                    } ?: return@runCatching false
                  WallpaperManager.getInstance(context).setBitmap(bmp)
                  true
                }.getOrDefault(false)
              }
            Toast.makeText(
              context,
              if (ok) "Synced to Phone & Recents wallpaper!" else "Unable to update system wallpaper",
              Toast.LENGTH_SHORT,
            ).show()
          }
        },
        onOpenDefaultHome = { executeAction("default_home") },
        onOpenNotificationAccess = { executeAction("notif_access") },
        onOpenUsageAccess = { executeAction("usage_access") },
        onOpenAccessibility = { executeAction("accessibility") },
        onOpenGameCube = { executeAction("gamecube") },
        onDismiss = { studioOpen = false },
      )
    }

    val currentDrag = activeDrag
    if (currentDrag != null) {
      val pillShape = CircleShape
      Box(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 64.dp)
            .zIndex(50f)
            .onGloballyPositioned { coords -> removePillBounds = coords.boundsInRoot() }
            .clip(pillShape)
            .luciGlass(
              backdrop = backdrop,
              shape = pillShape,
              finish = settings.glassFinish,
              role = GlassRole.OVERLAY,
            )
            .background(
              if (isOverRemovePill) Color(0xFFE53935).copy(alpha = 0.55f)
              else Color.White.copy(alpha = 0.08f)
            )
            .border(
              width = if (isOverRemovePill) 1.5.dp else 1.dp,
              color = if (isOverRemovePill) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.32f),
              shape = pillShape,
            )
            .padding(horizontal = 18.dp, vertical = 9.dp),
      ) {
        Text(
          text = if (currentDrag.fromSlot != null) "Remove from Home" else "Drop here to Cancel",
          color = Color.White,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Box(
        modifier =
          Modifier.zIndex(60f)
            .offset {
              val halfPx = 31.dp.roundToPx()
              val liftPx = 42.dp.roundToPx()
              IntOffset(
                x = currentDrag.pointerPos.x.roundToInt() - halfPx,
                y = currentDrag.pointerPos.y.roundToInt() - liftPx,
              )
            }
            .graphicsLayer {
              scaleX = 1.14f
              scaleY = 1.14f
              alpha = if (isOverRemovePill) 0.65f else 0.96f
            },
      ) {
        AppIconView(
          app = currentDrag.entry,
          appRepo = appRepo,
          iconLook = settings.iconLook,
          iconShape = settings.iconShape,
          accentColor = accentColor,
          badgeCount = badgeCounts[currentDrag.entry.packageName] ?: 0,
          size = 62.dp,
          backdrop = backdrop,
          glassFinish = settings.glassFinish,
        )
      }
    } else if (removePillBounds != null) {
      removePillBounds = null
    }
  }

  // Sheets & Modals
  if (quickToolsOpen) {
    QuickToolsSheet(
      vitals = vitals,
      recentApps = recentApps,
      badgeCounts = badgeCounts,
      appRepo = appRepo,
      accentColor = accentColor,
      settings = settings,
      onToggleTorch = { executeAction("torch") },
      onLaunchRecent = { entry ->
        prefs.recordLaunch(entry.componentKey)
        appRepo.launchApp(entry, null, null, false)
      },
      onAction = executeAction,
      onDismiss = { quickToolsOpen = false },
    )
  }

  if (dockPickerSlot >= 0) {
    DockPickerSheet(
      slotIndex = dockPickerSlot,
      apps = apps,
      settings = settings,
      appRepo = appRepo,
      accentColor = accentColor,
      onSelectApp = { key -> prefs.setDockPin(dockPickerSlot, key) },
      onDismiss = { dockPickerSlot = -1 },
    )
  }

  if (widgetPickerPage >= 0) {
    val targetPage = widgetPickerPage
    WidgetPickerSheet(
      widgetManager = widgetManager,
      accentColor = accentColor,
      onPickProvider = { info, label -> attachWidget(info, label, targetPage) },
      onDismiss = { widgetPickerPage = -1 },
    )
  }

  contextApp?.let { target ->
    AppContextSheet(
      entry = target,
      settings = settings,
      appRepo = appRepo,
      accentColor = accentColor,
      onLaunchShortcut = { sc ->
        if (!appRepo.launchShortcut(sc)) {
          Toast.makeText(context, "Shortcut failed", Toast.LENGTH_SHORT).show()
        }
      },
      onToggleHomePin = { prefs.toggleHomePin(target.componentKey) },
      onPinToDock = { slot -> prefs.setDockPin(slot, target.componentKey) },
      onToggleFolder = { folderId -> prefs.toggleAppInFolder(folderId, target.componentKey) },
      onOpenAppInfo = { appRepo.openAppInfo(target) },
      onToggleHide = { prefs.toggleHidden(target.componentKey) },
      onUninstall = { appRepo.requestUninstall(target) },
      onDismiss = { contextApp = null },
    )
  }

  openFolder?.let { folder ->
    val liveFolder = settings.quickFolders.firstOrNull { it.id == folder.id } ?: folder
    OneUiFolderOverlay(
      folder = liveFolder,
      allApps = apps,
      badgeCounts = badgeCounts,
      settings = settings,
      appRepo = appRepo,
      accentColor = accentColor,
      onLaunchApp = { entry, view, bounds ->
        prefs.recordLaunch(entry.componentKey)
        appRepo.launchApp(entry, view, bounds, settings.motion == MotionProfile.FLUID_SPRING)
      },
      onToggleAppInFolder = { fid, key -> prefs.toggleAppInFolder(fid, key) },
      onDismiss = { openFolder = null },
    )
  }

  if (editingNote) {
    EditNoteDialog(
      initialNote = settings.pinnedNote,
      accentColor = accentColor,
      onSave = { prefs.setPinnedNote(it) },
      onDismiss = { editingNote = false },
    )
  }
  }
}

private data class ActiveAppDrag(
  val entry: AppEntry,
  val fromSlot: Int?,
  val pointerPos: Offset,
)

private fun computeGridSlot(
  pos: Offset,
  rect: ComposeRect?,
  allowSoftVerticalSnap: Boolean = false,
): Int? {
  if (rect == null || rect.width <= 1f || rect.height <= 1f) return null
  val inX = pos.x in (rect.left - 36f)..(rect.right + 36f)
  val inY =
    if (allowSoftVerticalSnap) pos.y in (rect.top - 96f)..(rect.bottom + 140f)
    else pos.y in (rect.top - 24f)..(rect.bottom + 48f)
  if (!inX || !inY) return null
  val col = (((pos.x - rect.left) / rect.width) * 4f).toInt().coerceIn(0, 3)
  val row = (((pos.y - rect.top) / rect.height) * 5f).toInt().coerceIn(0, 4)
  return row * 4 + col
}
