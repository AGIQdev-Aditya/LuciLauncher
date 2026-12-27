package dev.luci.launcher.ui.components

import android.graphics.Rect
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.toSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.ClockStyle
import dev.luci.launcher.model.DeviceVitals
import dev.luci.launcher.model.HomeFolder
import dev.luci.launcher.model.HomeLayoutMode
import dev.luci.launcher.model.HomeWidgetStyle
import dev.luci.launcher.model.HostedWidgetMeta
import dev.luci.launcher.model.LiveNotificationItem
import dev.luci.launcher.model.StudioSettings
import dev.luci.launcher.service.LuciNotificationService
import dev.luci.launcher.widget.HostedAndroidWidgetCard
import dev.luci.launcher.widget.LuciWidgetManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.launch

private val NDOT_DIGITS =
  listOf(
      "0E11111111110E",
      "040C040404040E",
      "0E11010204081F",
      "1E01010E01011E",
      "02060A121F0202",
      "1F10101E01011E",
      "0E10101E11110E",
      "1F010204080808",
      "0E11110E11110E",
      "0E11110F01010E",
    )
    .map { hex -> hex.chunked(2).map { it.toInt(16) } }

@Composable
fun HeroClockBlock(
  clockStyle: ClockStyle,
  vitals: DeviceVitals,
  accentColor: Color,
  settings: StudioSettings,
  onClockTap: () -> Unit,
  onGlanceTap: () -> Unit,
  compact: Boolean = false,
) {
  var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      delay((60_000L - (nowMillis % 60_000L)).coerceAtLeast(1_000L))
    }
  }
  val is24h = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
  val stamp =
    remember(nowMillis / 60_000L, is24h) {
      SimpleDateFormat(if (is24h) "HH:mm" else "hh:mm", Locale.US).format(Date(nowMillis))
    }
  val dateStr =
    remember(nowMillis / 60_000L, is24h) {
      SimpleDateFormat(if (is24h) "EEE, d MMM" else "EEE, d MMM · a", Locale.getDefault())
        .format(Date(nowMillis))
    }

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = if (compact) Alignment.Start else Alignment.CenterHorizontally,
  ) {
    Box(modifier = Modifier.luciPress(settings.motion, settings.haptics, onClick = onClockTap)) {
      AnimatedContent(
        targetState = stamp to clockStyle,
        transitionSpec = {
          (fadeIn(tween(180)) + slideInVertically { it / 6 }) togetherWith
            (fadeOut(tween(120)) + slideOutVertically { -it / 6 })
        },
        label = "ClockModeSwap",
      ) { (text, style) ->
        when (style) {
          ClockStyle.NDOT -> {
            val w = if (compact) 186.dp else 244.dp
            val h = if (compact) 58.dp else 76.dp
            Box(Modifier.width(w).height(h), contentAlignment = Alignment.Center) {
              Canvas(Modifier.fillMaxSize().semantics { contentDescription = text }) {
                val d = minOf(size.width / 25f, size.height / 7f)
                val x0 = (size.width - 24 * d) / 2f
                val y0 = (size.height - 6 * d) / 2f
                for (i in 0..4) {
                  if (i == 2) {
                    for (y in listOf(2, 4)) drawCircle(accentColor, 0.44f * d, Offset(x0 + 12 * d, y0 + y * d))
                  } else {
                    val digit = (text[i] - '0').coerceIn(0, 9)
                    val rows = NDOT_DIGITS[digit]
                    val base = intArrayOf(0, 6, 0, 14, 20)[i]
                    for (r in 0..6) for (x in 0..4) {
                      if ((rows[r] and (16 shr x)) != 0) {
                        drawCircle(Color(0xFFF3F7FD), d * 0.39f, Offset(x0 + (base + x) * d, y0 + r * d))
                      }
                    }
                  }
                }
              }
            }
          }

          ClockStyle.EDITORIAL ->
            Text(
              text = text,
              color = Color(0xFFF5F8FF),
              fontSize = if (compact) 50.sp else 62.sp,
              fontFamily = FontFamily.Serif,
              fontWeight = FontWeight.Light,
              letterSpacing = (-2).sp,
            )

          ClockStyle.MODERN ->
            Text(
              text = text,
              color = Color(0xFFF5F8FF),
              fontSize = if (compact) 50.sp else 64.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-2.5).sp,
            )
        }
      }
    }

    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.clickable(onClick = onGlanceTap),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = dateStr,
        color = Color.White.copy(alpha = 0.88f),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
      )
      if (vitals.nextEventTitle != null) {
        Icon(Icons.Rounded.CalendarToday, null, tint = accentColor, modifier = Modifier.size(13.dp))
        Text(
          text = "${vitals.nextEventTitle} · ${vitals.nextEventTimeLabel.orEmpty()}",
          color = accentColor,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun CenterHomePage(
  settings: StudioSettings,
  vitals: DeviceVitals,
  apps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
  triggerReveal: Int,
  draggingComponentKey: String? = null,
  hoveredSlot: Int? = null,
  onHomeGridBounds: (ComposeRect) -> Unit = {},
  onStartHomeDrag: (AppEntry, Int, Offset) -> Unit = { _, _, _ -> },
  onHomeDragMove: (Offset) -> Unit = {},
  onHomeDragEnd: (Offset) -> Unit = {},
  onHomeDragCancel: () -> Unit = {},
  onClockTap: () -> Unit,
  onGlanceTap: () -> Unit,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  onOpenFolder: (HomeFolder) -> Unit,
  onOpenNoteEditor: () -> Unit,
  onOpenLeftPanel: () -> Unit,
  onOpenDrawer: () -> Unit,
) {
  val appMap = remember(apps) { apps.associateBy { it.componentKey } }

  if (settings.homeLayout == HomeLayoutMode.NIAGARA) {
    NiagaraHomePage(
      settings = settings,
      vitals = vitals,
      apps = apps,
      badgeCounts = badgeCounts,
      appRepo = appRepo,
      accentColor = accentColor,
      onClockTap = onClockTap,
      onGlanceTap = onGlanceTap,
      onLaunchApp = onLaunchApp,
      onLongPressApp = onLongPressApp,
    )
    return
  }

  // Concise Clean Home: Hero Clock + Full 4x5 Free-Placement Grid (transparent empty cells, live drag targets)
  Column(
    modifier = Modifier.fillMaxSize().padding(top = 10.dp, bottom = 22.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(modifier = Modifier.staggerReveal(0, triggerReveal, settings.motion)) {
      HeroClockBlock(
        clockStyle = settings.clockStyle,
        vitals = vitals,
        accentColor = accentColor,
        settings = settings,
        onClockTap = onClockTap,
        onGlanceTap = onGlanceTap,
      )
    }

    when (settings.homeWidgetStyle) {
      HomeWidgetStyle.BENTO -> {
        BentoGlassRow(
          settings = settings,
          vitals = vitals,
          accentColor = accentColor,
          backdrop = backdrop,
          modifier = Modifier.staggerReveal(1, triggerReveal, settings.motion),
          onLeftTap = onOpenNoteEditor,
          onRightTap = onOpenLeftPanel,
        )
      }
      HomeWidgetStyle.FOLDERS -> {
        QuickFoldersRow(
          folders = settings.quickFolders,
          appMap = appMap,
          settings = settings,
          appRepo = appRepo,
          accentColor = accentColor,
          backdrop = backdrop,
          onOpenFolder = onOpenFolder,
          modifier = Modifier.staggerReveal(1, triggerReveal, settings.motion),
        )
      }
      HomeWidgetStyle.MINIMAL -> Unit
    }

    // Free-placement 4x5 Home Grid spanning remaining canvas so apps can be dragged anywhere!
    val slotMap =
      remember(settings.homePinnedSlots, settings.homePinnedKeys, appMap) {
        if (settings.homePinnedSlots.isNotEmpty()) {
          settings.homePinnedSlots.mapNotNull { (slot, key) -> appMap[key]?.let { slot to it } }.toMap()
        } else {
          val order = listOf(16, 17, 18, 19, 12, 13, 14, 15)
          settings.homePinnedKeys.mapNotNull { appMap[it] }.take(order.size).mapIndexed { i, e -> order[i] to e }.toMap()
        }
      }

    if (slotMap.isEmpty() && draggingComponentKey == null) {
      Spacer(Modifier.weight(1f))
      val hintShape = RoundedCornerShape(22.dp)
      val hintInteraction = remember { MutableInteractionSource() }
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .luciGlass(
              backdrop = backdrop,
              shape = hintShape,
              finish = settings.glassFinish,
              role = GlassRole.LENS,
              interactionSource = hintInteraction,
            )
            .clickable(interactionSource = hintInteraction, indication = null, onClick = onOpenDrawer)
            .padding(18.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text("Hold & drag any app from Drawer onto Home", color = Color.White.copy(alpha = 0.84f), fontSize = 13.sp)
      }
    } else {
      Column(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
              onHomeGridBounds(ComposeRect(coords.positionInRoot(), coords.size.toSize()))
            }
            .staggerReveal(2, triggerReveal, settings.motion),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        for (row in 0 until 5) {
          Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            for (col in 0 until 4) {
              val slotIdx = row * 4 + col
              val entry = slotMap[slotIdx]
              val isBeingDragged = entry != null && entry.componentKey == draggingComponentKey
              val isDropTarget = draggingComponentKey != null && hoveredSlot == slotIdx
              Box(
                modifier =
                  Modifier.weight(1f)
                    .fillMaxHeight()
                    .then(
                      when {
                        isDropTarget ->
                          Modifier.clip(RoundedCornerShape(20.dp))
                            .background(accentColor.copy(alpha = 0.24f))
                            .border(1.6.dp, accentColor, RoundedCornerShape(20.dp))
                        draggingComponentKey != null ->
                          Modifier.clip(RoundedCornerShape(20.dp))
                            .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                        else -> Modifier
                      }
                    ),
                contentAlignment = Alignment.Center,
              ) {
                if (entry != null) {
                  HomeGridAppTile(
                    entry = entry,
                    slotIndex = slotIdx,
                    isBeingDragged = isBeingDragged,
                    badgeCount = badgeCounts[entry.packageName] ?: 0,
                    settings = settings,
                    appRepo = appRepo,
                    accentColor = accentColor,
                    backdrop = backdrop,
                    onStartDrag = onStartHomeDrag,
                    onDragMove = onHomeDragMove,
                    onDragEnd = onHomeDragEnd,
                    onDragCancel = onHomeDragCancel,
                    onLaunch = onLaunchApp,
                    onLongPress = { onLongPressApp(entry) },
                    modifier = Modifier.fillMaxSize(),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickFoldersRow(
  folders: List<HomeFolder>,
  appMap: Map<String, AppEntry>,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
  onOpenFolder: (HomeFolder) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    folders.take(3).forEach { folder ->
      val folderApps = folder.componentKeys.mapNotNull { appMap[it] }
      val folderShape = RoundedCornerShape(24.dp)
      val folderInteraction = remember(folder.id) { MutableInteractionSource() }
      Column(
        modifier =
          Modifier.weight(1f)
            .luciGlass(
              backdrop = backdrop,
              shape = folderShape,
              finish = settings.glassFinish,
              role = GlassRole.LENS,
              interactionSource = folderInteraction,
            )
            .luciPress(
              motion = settings.motion,
              hapticsEnabled = settings.haptics,
              onClick = { onOpenFolder(folder) },
              interactionSource = folderInteraction,
            )
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).padding(2.dp),
          contentAlignment = Alignment.Center,
        ) {
          if (folderApps.isEmpty()) {
            Icon(Icons.Rounded.FolderOpen, null, tint = Color(folder.colorArgb), modifier = Modifier.size(28.dp))
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              for (row in folderApps.take(4).chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  for (entry in row) {
                    AppIconView(
                      app = entry,
                      appRepo = appRepo,
                      iconLook = settings.iconLook,
                      iconShape = settings.iconShape,
                      accentColor = accentColor,
                      size = 27.dp,
                      backdrop = backdrop,
                      glassFinish = settings.glassFinish,
                    )
                  }
                }
              }
            }
          }
        }
        Spacer(Modifier.height(6.dp))
        Text(
          text = folder.name,
          color = Color.White,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun BentoGlassRow(
  settings: StudioSettings,
  vitals: DeviceVitals,
  accentColor: Color,
  backdrop: Backdrop,
  modifier: Modifier = Modifier,
  onLeftTap: () -> Unit,
  onRightTap: () -> Unit,
) {
  val cardShape = RoundedCornerShape(26.dp)
  val leftInteraction = remember { MutableInteractionSource() }
  val rightInteraction = remember { MutableInteractionSource() }

  val taskLines =
    remember(settings.pinnedNote, settings.focusMinutesTarget, vitals.nextEventTitle) {
      val custom =
        settings.pinnedNote
          .split('\n')
          .map { it.trim() }
          .filter { it.isNotBlank() }
          .take(3)
      custom.ifEmpty {
        listOf(
          "Focus block · ${settings.focusMinutesTarget}m",
          vitals.nextEventTitle ?: "Tap to add study note",
          "Swipe right → Widgets",
        )
      }
    }

  val weekday = remember { SimpleDateFormat("EEEE", Locale.getDefault()).format(Date()).uppercase(Locale.US) }
  val dayNum = remember { SimpleDateFormat("d", Locale.getDefault()).format(Date()) }

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Left Frosted Bento Card (Reminders / Focus style)
    Column(
      modifier =
        Modifier.weight(1f)
          .height(144.dp)
          .luciGlass(
            backdrop = backdrop,
            shape = cardShape,
            finish = settings.glassFinish,
            role = GlassRole.CARD,
            interactionSource = leftInteraction,
          )
          .luciPress(
            motion = settings.motion,
            hapticsEnabled = settings.haptics,
            onClick = onLeftTap,
            interactionSource = leftInteraction,
          )
          .padding(14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Reminders", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        Text("${taskLines.size}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
      }

      Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        taskLines.take(3).forEach { line ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Box(
              modifier =
                Modifier.size(13.dp)
                  .border(1.1.dp, Color.White.copy(alpha = 0.44f), CircleShape)
            )
            Text(
              text = line,
              color = Color.White.copy(alpha = 0.88f),
              fontSize = 11.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // Right Frosted Bento Card (Calendar + Live Vitals pill)
    Column(
      modifier =
        Modifier.weight(1f)
          .height(144.dp)
          .luciGlass(
            backdrop = backdrop,
            shape = cardShape,
            finish = settings.glassFinish,
            role = GlassRole.CARD,
            interactionSource = rightInteraction,
          )
          .luciPress(
            motion = settings.motion,
            hapticsEnabled = settings.haptics,
            onClick = onRightTap,
            interactionSource = rightInteraction,
          )
          .padding(14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = weekday,
          color = Color.White.copy(alpha = 0.72f),
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 0.8.sp,
        )
        Text(
          text = dayNum,
          color = Color.White,
          fontSize = 30.sp,
          fontWeight = FontWeight.Normal,
          lineHeight = 32.sp,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.88f)))
        Text(
          text = vitals.nextEventTitle ?: "${vitals.wifiLabel} · ${vitals.batteryTempC.toInt()}°C",
          color = Color.White.copy(alpha = 0.86f),
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      val statusChip =
        when {
          vitals.isBypassLikely -> "${vitals.batteryPercent}% · Bypass ON"
          vitals.isCharging -> "${vitals.batteryPercent}% · +${String.format(Locale.US, "%.1f", vitals.watts)}W"
          vitals.isPluggedIn -> "${vitals.batteryPercent}% · ${vitals.pluggedSource}"
          else -> "${vitals.batteryPercent}% · ${vitals.currentMa}mA"
        }
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.width(2.5.dp)
              .height(14.dp)
              .clip(CircleShape)
              .background(if (vitals.isBypassLikely) Color(0xFF6EE7B7) else accentColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = statusChip,
          color = Color.White,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun HomeGridAppTile(
  entry: AppEntry,
  slotIndex: Int = -1,
  isBeingDragged: Boolean = false,
  badgeCount: Int,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
  onStartDrag: ((AppEntry, Int, Offset) -> Unit)? = null,
  onDragMove: ((Offset) -> Unit)? = null,
  onDragEnd: ((Offset) -> Unit)? = null,
  onDragCancel: (() -> Unit)? = null,
  onLaunch: (AppEntry, View, Rect) -> Unit,
  onLongPress: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val haptic = LocalHapticFeedback.current
  val bounds = remember { Rect() }
  var cellCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
  var isPressed by remember { mutableStateOf(false) }
  val pressScale by animateFloatAsState(
    targetValue = if (isPressed) 0.90f else 1f,
    animationSpec = spring(dampingRatio = 0.65f, stiffness = 560f),
    label = "HomeTilePress",
  )

  Column(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = if (isBeingDragged) 0.85f else pressScale
          scaleY = if (isBeingDragged) 0.85f else pressScale
          alpha = if (isBeingDragged) 0f else 1f
        }
        .onGloballyPositioned { coords ->
          cellCoords = coords
          val pos = coords.positionInRoot()
          bounds.set(
            pos.x.toInt(),
            pos.y.toInt(),
            pos.x.toInt() + coords.size.width,
            pos.y.toInt() + coords.size.height,
          )
        }
        .pointerInput(entry.componentKey, slotIndex, settings.haptics) {
          val slop = viewConfiguration.touchSlop
          val holdMs = (viewConfiguration.longPressTimeoutMillis - 20L).coerceAtLeast(340L)
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            isPressed = true
            var movedBeforeHold = false
            var holdingDrag = false
            var movedAfterHold = false
            var endedCleanly = false
            var holdAnchor = down.position
            val startAt = System.currentTimeMillis()
            try {
              while (true) {
                if (!holdingDrag) {
                  val remaining = (holdMs - (System.currentTimeMillis() - startAt)).coerceAtLeast(1L)
                  val ev = withTimeoutOrNull(remaining) { awaitPointerEvent() }
                  if (ev == null) {
                    if (!movedBeforeHold) {
                      holdingDrag = true
                      if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      if (slotIndex >= 0 && onStartDrag != null) {
                        val rootStart = cellCoords?.localToRoot(holdAnchor) ?: holdAnchor
                        onStartDrag(entry, slotIndex, rootStart)
                      }
                    }
                    continue
                  }
                  val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                  holdAnchor = ch.position
                  val delta = ch.position - down.position
                  if (abs(delta.x) > slop || abs(delta.y) > slop) {
                    movedBeforeHold = true
                    isPressed = false
                    break
                  }
                  if (!ch.pressed) {
                    isPressed = false
                    endedCleanly = true
                    if (!movedBeforeHold) {
                      if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onLaunch(entry, view, bounds)
                    }
                    break
                  }
                } else {
                  val ev = awaitPointerEvent()
                  val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                  val rootPos = cellCoords?.localToRoot(ch.position) ?: ch.position
                  if (!ch.pressed) {
                    ch.consume()
                    isPressed = false
                    endedCleanly = true
                    if (movedAfterHold && onDragEnd != null) {
                      onDragEnd(rootPos)
                    } else {
                      onDragCancel?.invoke()
                      onLongPress()
                    }
                    break
                  }
                  ch.consume()
                  if (!movedAfterHold && (ch.position - holdAnchor).getDistance() > slop * 0.7f) {
                    movedAfterHold = true
                  }
                  onDragMove?.invoke(rootPos)
                }
              }
            } finally {
              isPressed = false
              if (holdingDrag && !endedCleanly) {
                onDragCancel?.invoke()
              }
            }
          }
        },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    AppIconView(
      app = entry,
      appRepo = appRepo,
      iconLook = settings.iconLook,
      iconShape = settings.iconShape,
      accentColor = accentColor,
      badgeCount = badgeCount,
      size = 54.dp,
      backdrop = backdrop,
      glassFinish = settings.glassFinish,
    )
    if (settings.showHomeLabels) {
      Spacer(Modifier.height(5.dp))
      Text(
        text = entry.label,
        color = Color.White.copy(alpha = 0.94f),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun NiagaraHomePage(
  settings: StudioSettings,
  vitals: DeviceVitals,
  apps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  appRepo: AppRepository,
  accentColor: Color,
  onClockTap: () -> Unit,
  onGlanceTap: () -> Unit,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
) {
  val appMap = remember(apps) { apps.associateBy { it.componentKey } }
  val visibleApps = remember(apps, settings.hiddenKeys) { apps.filterNot { it.componentKey in settings.hiddenKeys } }
  val pinnedApps = remember(settings.homePinnedKeys, appMap, visibleApps) {
    val pinned = settings.homePinnedKeys.mapNotNull { appMap[it] }
    if (pinned.isNotEmpty()) pinned else visibleApps.take(8)
  }

  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val letters = remember(visibleApps) {
    visibleApps.map { ch ->
      val first = ch.label.firstOrNull()?.uppercaseChar() ?: '#'
      if (first in 'A'..'Z') first else '#'
    }.distinct()
  }
  var activeLetter by remember { mutableStateOf<Char?>(null) }
  var railHeight by remember { mutableFloatStateOf(1f) }
  val shownList = remember(activeLetter, pinnedApps, visibleApps) {
    if (activeLetter == null) pinnedApps
    else visibleApps.filter {
      val first = it.label.firstOrNull()?.uppercaseChar() ?: '#'
      val key = if (first in 'A'..'Z') first else '#'
      key == activeLetter
    }
  }

  Box(Modifier.fillMaxSize().padding(top = 8.dp)) {
    Column(Modifier.fillMaxSize().padding(end = 30.dp)) {
      HeroClockBlock(
        clockStyle = settings.clockStyle,
        vitals = vitals,
        accentColor = accentColor,
        settings = settings,
        onClockTap = onClockTap,
        onGlanceTap = onGlanceTap,
        compact = true,
      )
      Spacer(Modifier.height(14.dp))
      if (activeLetter != null) {
        Text(
          text = "Index · ${activeLetter}",
          color = accentColor,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(bottom = 6.dp),
        )
      }
      LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
      ) {
        items(shownList, key = { it.componentKey }) { app ->
          val view = LocalView.current
          val bounds = remember { Rect() }
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .onGloballyPositioned { coords ->
                  val pos = coords.positionInRoot()
                  bounds.set(
                    pos.x.toInt(),
                    pos.y.toInt(),
                    pos.x.toInt() + coords.size.width,
                    pos.y.toInt() + coords.size.height,
                  )
                }
                .luciPress(
                  motion = settings.motion,
                  hapticsEnabled = settings.haptics,
                  onClick = { onLaunchApp(app, view, bounds) },
                  onLongClick = { onLongPressApp(app) },
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AppIconView(
              app = app,
              appRepo = appRepo,
              iconLook = settings.iconLook,
              iconShape = settings.iconShape,
              accentColor = accentColor,
              badgeCount = badgeCounts[app.packageName] ?: 0,
              size = 40.dp,
            )
            Spacer(Modifier.width(14.dp))
            Text(
              text = app.label,
              color = Color.White,
              fontSize = 16.sp,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // Right-side Niagara Wave A-Z rail directly on Home!
    if (letters.isNotEmpty()) {
      Column(
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .fillMaxHeight(0.84f)
            .width(26.dp)
            .onSizeChanged { railHeight = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(letters) {
              detectVerticalDragGestures(
                onDragStart = { off ->
                  val idx = ((off.y / railHeight) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                  val letter = letters[idx]
                  if (activeLetter != letter) {
                    activeLetter = letter
                    if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { listState.scrollToItem(0) }
                  }
                },
                onVerticalDrag = { change, _ ->
                  change.consume()
                  val idx = ((change.position.y.coerceIn(0f, railHeight) / railHeight) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                  val letter = letters[idx]
                  if (activeLetter != letter) {
                    activeLetter = letter
                    if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  }
                },
                onDragEnd = { activeLetter = null },
                onDragCancel = { activeLetter = null },
              )
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        letters.forEach { ch ->
          val selected = ch == activeLetter
          val shift by animateDpAsState(if (selected) (-14).dp else 0.dp, spring(0.65f, 700f), label = "NiagaraShift")
          Text(
            text = ch.toString(),
            color = if (selected) accentColor else Color.White.copy(alpha = 0.65f),
            fontSize = if (selected) 15.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.offset(x = shift),
          )
        }
      }
    }
  }
}

@Composable
fun SmartDashboardLeftPage(
  settings: StudioSettings,
  vitals: DeviceVitals,
  notifications: List<LiveNotificationItem>,
  apps: List<AppEntry>,
  widgetManager: LuciWidgetManager,
  accentColor: Color,
  backdrop: Backdrop,
  appRepo: AppRepository,
  onToggleTorch: () -> Unit,
  onSystemAction: (String) -> Unit,
  onOpenNotification: (LiveNotificationItem) -> Unit,
  onDismissNotification: (LiveNotificationItem) -> Unit,
  onClearNotifications: () -> Unit,
  onAddWidget: (Int) -> Unit,
  onResizeWidget: (Int, Int) -> Unit,
  onRemoveWidget: (Int) -> Unit,
) {
  val context = LocalContext.current
  val notifEnabled = remember(notifications) { LuciNotificationService.isEnabled(context) }
  var editWidgets by remember { mutableStateOf(false) }
  val pageWidgets = settings.hostedWidgets.filter { it.pageIndex == 0 }
  val appByPackage = remember(apps) { apps.associateBy { it.packageName } }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Power & Bypass Charging Monitor Card
    val powerShape = RoundedCornerShape(26.dp)
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .luciGlass(
            backdrop = backdrop,
            shape = powerShape,
            finish = settings.glassFinish,
            role = GlassRole.CARD,
          )
          .padding(16.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
          modifier = Modifier.size(82.dp).clickable { onSystemAction("battery") },
          contentAlignment = Alignment.Center,
        ) {
          Canvas(Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            val pad = stroke / 2f
            drawArc(Color.White.copy(alpha = 0.14f), -90f, 360f, false, Offset(pad, pad), Size(size.width - stroke, size.height - stroke), style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(
              if (vitals.isBypassLikely) Color(0xFF6EE7B7) else accentColor,
              -90f,
              (vitals.batteryPercent / 100f) * 360f,
              false,
              Offset(pad, pad),
              Size(size.width - stroke, size.height - stroke),
              style = Stroke(stroke, cap = StrokeCap.Round),
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${vitals.batteryPercent}%", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("${vitals.batteryTempC.toInt()}°C", color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
          }
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          val signedWatts =
            if (vitals.isCharging) "+${String.format(Locale.US, "%.1f", vitals.watts)}W"
            else "-${String.format(Locale.US, "%.1f", vitals.watts)}W"
          Text(
            text =
              when {
                vitals.isBypassLikely -> "Direct-Drive Bypass Active"
                vitals.isCharging -> "Charging · $signedWatts"
                vitals.isPluggedIn -> "${vitals.pluggedSource} · 0W Input"
                else -> "Battery Drain · $signedWatts"
              },
            color =
              when {
                vitals.isBypassLikely -> Color(0xFF6EE7B7)
                vitals.isPluggedIn && !vitals.isCharging -> Color(0xFFFCD34D)
                else -> Color.White
              },
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
          )
          val maSign = if (vitals.currentMa > 0) "+" else ""
          Text(
            text = "${maSign}${vitals.currentMa} mA ($signedWatts) · ${String.format(Locale.US, "%.2f", vitals.voltageMv / 1000f)}V",
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 12.sp,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val gmText = if (vitals.isGameMode) "Game Mode ON" else "Game Mode OFF"
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .background(
                    if (vitals.isGameMode) Color(0x336EE7B7) else Color.White.copy(alpha = 0.08f)
                  )
                  .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                gmText,
                color = if (vitals.isGameMode) Color(0xFF6EE7B7) else Color.White.copy(alpha = 0.72f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
            val ddcLabel = vitals.ddcGameLabel?.let { "DDC: $it" } ?: "DDC: 0 apps"
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.08f))
                  .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                ddcLabel,
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(Modifier.height(2.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier =
                Modifier.clip(CircleShape)
                  .background(Color(0x96060C18))
                  .border(0.7.dp, accentColor.copy(alpha = 0.65f), CircleShape)
                  .clickable { onSystemAction("gamecube") }
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.SportsEsports, null, tint = accentColor, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(5.dp))
              Text("Bypass App", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
            Row(
              modifier =
                Modifier.clip(CircleShape)
                  .background(Color(0x88060C18))
                  .border(0.6.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                  .clickable { onSystemAction("battery") }
                  .padding(horizontal = 11.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.BatteryStd, null, tint = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text("Battery", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
            }
          }
        }
      }
    }

    // 2. Liquid Glass Swipeable Notification Feed (2 crisp unclipped cards at rest, expandable to all)
    val clearableCount = remember(notifications) { notifications.count { !it.isOngoing } }
    var showAllNotifs by remember { mutableStateOf(false) }
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      ) {
        Icon(Icons.Rounded.NotificationsActive, null, tint = accentColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Live Notifications", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (notifications.isNotEmpty()) {
          Spacer(Modifier.width(6.dp))
          Box(
            modifier =
              Modifier.clip(CircleShape)
                .background(Color(0x8C060C18))
                .border(0.6.dp, accentColor.copy(alpha = 0.6f), CircleShape)
                .padding(horizontal = 7.dp, vertical = 2.dp),
          ) {
            Text("${notifications.size}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }
        Spacer(Modifier.weight(1f))
        if (notifEnabled && notifications.size > 2) {
          Text(
            text = if (showAllNotifs) "Less" else "All (${notifications.size})",
            color = accentColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier =
              Modifier.padding(end = 8.dp)
                .clip(CircleShape)
                .background(Color(0x70060C18))
                .clickable { showAllNotifs = !showAllNotifs }
                .padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
        if (!notifEnabled) {
          Text(
            "Enable",
            color = accentColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { onSystemAction("notif_access") }.padding(4.dp),
          )
        } else if (clearableCount > 0) {
          Row(
            modifier =
              Modifier.luciGlass(
                  backdrop = backdrop,
                  shape = CircleShape,
                  finish = settings.glassFinish,
                  role = GlassRole.LENS,
                )
                .clickable(onClick = onClearNotifications)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.ClearAll, null, tint = Color.White.copy(alpha = 0.86f), modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Clear", color = Color.White.copy(alpha = 0.90f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }

      if (!notifEnabled) {
        val emptyShape = RoundedCornerShape(22.dp)
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .luciGlass(
                backdrop = backdrop,
                shape = emptyShape,
                finish = settings.glassFinish,
                role = GlassRole.CARD,
              )
              .clickable { onSystemAction("notif_access") }
              .padding(16.dp),
        ) {
          Text(
            "Tap to grant notification access for iOS/Nothing badges & swipe-to-dismiss Liquid Glass inbox (100% private in-memory).",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
          )
        }
      } else if (notifications.isEmpty()) {
        val emptyShape = RoundedCornerShape(22.dp)
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .luciGlass(
                backdrop = backdrop,
                shape = emptyShape,
                finish = settings.glassFinish,
                role = GlassRole.CARD,
              )
              .padding(16.dp),
          contentAlignment = Alignment.CenterStart,
        ) {
          Text("All caught up — zero unread notifications.", color = Color.White.copy(alpha = 0.68f), fontSize = 12.5.sp)
        }
      } else {
        val visibleNotifs = if (showAllNotifs) notifications.take(8) else notifications.take(2)
        visibleNotifs.forEach { n ->
          key(n.key) {
            SwipeableLiquidNotificationCard(
              item = n,
              appEntry = appByPackage[n.packageName],
              appRepo = appRepo,
              settings = settings,
              accentColor = accentColor,
              backdrop = backdrop,
              onClick = { onOpenNotification(n) },
              onDismiss = { onDismissNotification(n) },
            )
          }
        }
      }
    }

    // 3. Real Android Widgets Host Section
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
      Text("Android Widgets", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
      if (pageWidgets.isNotEmpty()) {
        Text(
          text = if (editWidgets) "Done" else "Edit",
          color = accentColor,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.clickable { editWidgets = !editWidgets }.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
      Row(
        modifier =
          Modifier.clip(CircleShape)
            .background(accentColor.copy(alpha = 0.2f))
            .clickable { onAddWidget(0) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.Add, null, tint = accentColor, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Widget", color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
      }
    }

    pageWidgets.forEach { widget ->
      HostedAndroidWidgetCard(
        meta = widget,
        widgetManager = widgetManager,
        accentColor = accentColor,
        backdrop = backdrop,
        glassFinish = settings.glassFinish,
        editMode = editWidgets,
        onResize = { delta -> onResizeWidget(widget.appWidgetId, delta) },
        onRemove = { onRemoveWidget(widget.appWidgetId) },
      )
    }

    Spacer(Modifier.height(6.dp))
  }
}

@Composable
private fun SwipeableLiquidNotificationCard(
  item: LiveNotificationItem,
  appEntry: AppEntry?,
  appRepo: AppRepository,
  settings: StudioSettings,
  accentColor: Color,
  backdrop: Backdrop,
  onClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val offsetX = remember { Animatable(0f) }
  var cardWidthPx by remember { mutableFloatStateOf(1f) }
  var dismissed by remember { mutableStateOf(false) }

  val cardShape = RoundedCornerShape(20.dp)
  val progress = (abs(offsetX.value) / (cardWidthPx * 0.45f)).coerceIn(0f, 1f)
  val relativeTime = remember(item.postTime) { formatRelativeTime(item.postTime) }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .onSizeChanged { cardWidthPx = it.width.toFloat().coerceAtLeast(1f) },
  ) {
    if (abs(offsetX.value) > 12f) {
      Row(
        modifier =
          Modifier.matchParentSize()
            .clip(cardShape)
            .background(Color(0x55FF4D4D))
            .padding(horizontal = 20.dp),
        horizontalArrangement = if (offsetX.value >= 0f) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          Icons.Rounded.DeleteSweep,
          contentDescription = "Remove notification",
          tint = Color.White.copy(alpha = (0.4f + progress * 0.6f).coerceIn(0f, 1f)),
          modifier = Modifier.size(22.dp),
        )
      }
    }

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .offset { IntOffset(offsetX.value.roundToInt(), 0) }
          .graphicsLayer {
            alpha = 1f - progress * 0.55f
            val s = 1f - progress * 0.03f
            scaleX = s
            scaleY = s
          }
          .luciGlass(
            backdrop = backdrop,
            shape = cardShape,
            finish = settings.glassFinish,
            role = GlassRole.CARD,
          )
          .pointerInput(item.key) {
            val slop = viewConfiguration.touchSlop
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              var totalDx = 0f
              var totalDy = 0f
              var draggingRight = false
              while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                  if (draggingRight) {
                    change.consume()
                    val threshold = cardWidthPx * 0.30f
                    if (offsetX.value >= threshold && !dismissed) {
                      dismissed = true
                      if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      val exitTarget = cardWidthPx * 1.15f
                      scope.launch {
                        offsetX.animateTo(exitTarget, tween(150))
                        onDismiss()
                      }
                    } else if (!dismissed) {
                      scope.launch { offsetX.animateTo(0f, spring(0.75f, 650f)) }
                    }
                  }
                  break
                }
                val dx = change.positionChange().x
                val dy = change.positionChange().y
                if (!draggingRight) {
                  totalDx += dx
                  totalDy += dy
                  if (abs(totalDy) > slop && abs(totalDy) > abs(totalDx)) {
                    break
                  }
                  if (totalDx < -slop) {
                    // Leave left swipes unconsumed so HorizontalPager returns smoothly to Home
                    break
                  }
                  if (totalDx > slop * 1.4f && totalDx > abs(totalDy) * 1.4f) {
                    draggingRight = true
                  }
                }
                if (draggingRight && !dismissed) {
                  change.consume()
                  val next = (offsetX.value + dx).coerceIn(0f, cardWidthPx * 1.2f)
                  scope.launch { offsetX.snapTo(next) }
                }
              }
              if (!dismissed && offsetX.value != 0f) {
                scope.launch { offsetX.animateTo(0f, spring(0.75f, 650f)) }
              }
            }
          }
          .clickable(onClick = onClick)
          .padding(horizontal = 13.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
      if (appEntry != null) {
        AppIconView(
          app = appEntry,
          appRepo = appRepo,
          iconLook = settings.iconLook,
          iconShape = settings.iconShape,
          accentColor = accentColor,
          size = 38.dp,
          backdrop = backdrop,
          glassFinish = settings.glassFinish,
        )
      } else {
        Box(
          modifier =
            Modifier.size(38.dp)
              .clip(settings.iconShape.toComposeShape())
              .background(accentColor.copy(alpha = 0.20f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.NotificationsActive, null, tint = accentColor, modifier = Modifier.size(19.dp))
        }
      }

      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = item.appName,
            color = Color.White.copy(alpha = 0.82f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text("· $relativeTime", color = Color.White.copy(alpha = 0.50f), fontSize = 10.5.sp)
          if (item.isOngoing) {
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.10f))
                  .padding(horizontal = 6.dp, vertical = 1.dp),
            ) {
              Text("Live", color = Color.White.copy(alpha = 0.78f), fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
        Text(
          text = item.title,
          color = Color.White,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (item.text.isNotBlank()) {
          Text(
            text = item.text,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

private fun formatRelativeTime(postTimeMs: Long): String {
  val diff = (System.currentTimeMillis() - postTimeMs).coerceAtLeast(0L)
  val mins = diff / 60_000L
  return when {
    mins < 1 -> "now"
    mins < 60 -> "${mins}m"
    mins < 1_440 -> "${mins / 60}h"
    else -> "${mins / 1_440}d"
  }
}

@Composable
fun FocusAndWidgetsRightPage(
  settings: StudioSettings,
  vitals: DeviceVitals,
  apps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  appRepo: AppRepository,
  widgetManager: LuciWidgetManager,
  accentColor: Color,
  backdrop: Backdrop,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  onOpenFolder: (HomeFolder) -> Unit,
  onOpenLeftPanel: () -> Unit,
  onSetFocusMinutes: (Int) -> Unit,
  onEditNote: () -> Unit,
  onAddWidget: (Int) -> Unit,
  onResizeWidget: (Int, Int) -> Unit,
  onRemoveWidget: (Int) -> Unit,
) {
  var secondsLeft by remember(settings.focusMinutesTarget) { mutableIntStateOf(settings.focusMinutesTarget * 60) }
  var running by remember { mutableStateOf(false) }
  var editWidgets by remember { mutableStateOf(false) }
  val pageWidgets = settings.hostedWidgets.filter { it.pageIndex == 2 }
  val appMap = remember(apps) { apps.associateBy { it.componentKey } }
  val overflowApps =
    remember(settings.homePinnedKeys, appMap) {
      settings.homePinnedKeys.mapNotNull { appMap[it] }.drop(4).take(8)
    }

  LaunchedEffect(running) {
    while (running && secondsLeft > 0) {
      delay(1_000L)
      secondsLeft--
    }
    if (secondsLeft == 0) running = false
  }

  val mins = secondsLeft / 60
  val secs = secondsLeft % 60
  val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Bento Reminders + Calendar moved cleanly off Center Home
    if (settings.homeWidgetStyle != HomeWidgetStyle.BENTO) {
      BentoGlassRow(
        settings = settings,
        vitals = vitals,
        accentColor = accentColor,
        backdrop = backdrop,
        onLeftTap = onEditNote,
        onRightTap = onOpenLeftPanel,
      )
    }

    // 2. Quick Folders (Study & AI · Connect · Play) moved to Right Workspace
    if (settings.homeWidgetStyle != HomeWidgetStyle.FOLDERS && settings.quickFolders.isNotEmpty()) {
      QuickFoldersRow(
        folders = settings.quickFolders,
        appMap = appMap,
        settings = settings,
        appRepo = appRepo,
        accentColor = accentColor,
        backdrop = backdrop,
        onOpenFolder = onOpenFolder,
      )
    }

    // 3. Overflow Pinned Favorites (keeps Center Home uncluttered at 1 concise row)
    if (settings.homeWidgetStyle == HomeWidgetStyle.MINIMAL && overflowApps.isNotEmpty()) {
      val favShape = RoundedCornerShape(24.dp)
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .luciGlass(
              backdrop = backdrop,
              shape = favShape,
              finish = settings.glassFinish,
              role = GlassRole.CARD,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "PINNED WORKSPACE",
          color = accentColor,
          fontSize = 10.5.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.8.sp,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
        overflowApps.chunked(4).forEach { rowApps ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            rowApps.forEach { app ->
              HomeGridAppTile(
                entry = app,
                badgeCount = badgeCounts[app.packageName] ?: 0,
                settings = settings,
                appRepo = appRepo,
                accentColor = accentColor,
                backdrop = backdrop,
                onLaunch = onLaunchApp,
                onLongPress = { onLongPressApp(app) },
                modifier = Modifier.weight(1f),
              )
            }
            repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
          }
        }
      }
    }

    // 4. Pomodoro Focus Card
    val focusShape = RoundedCornerShape(26.dp)
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .luciGlass(
            backdrop = backdrop,
            shape = focusShape,
            finish = settings.glassFinish,
            role = GlassRole.CARD,
          )
          .padding(16.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Timer, null, tint = accentColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Focus Station", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        listOf(15, 25, 50).forEach { m ->
          val active = settings.focusMinutesTarget == m
          Box(
            modifier =
              Modifier.padding(start = 6.dp)
                .clip(CircleShape)
                .background(if (active) accentColor else Color.White.copy(alpha = 0.08f))
                .clickable {
                  running = false
                  onSetFocusMinutes(m)
                  secondsLeft = m * 60
                }
                .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text("${m}m", color = if (active) Color(0xFF0A1424) else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
      Spacer(Modifier.height(14.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(formatted, color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Box(
          modifier =
            Modifier.size(46.dp)
              .clip(CircleShape)
              .background(accentColor)
              .luciPress(settings.motion, settings.haptics, onClick = { running = !running }),
          contentAlignment = Alignment.Center,
        ) {
          Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color(0xFF0A1424))
        }
        Spacer(Modifier.width(10.dp))
        Box(
          modifier =
            Modifier.size(46.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.12f))
              .luciPress(settings.motion, settings.haptics, onClick = {
                running = false
                secondsLeft = settings.focusMinutesTarget * 60
              }),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Refresh, null, tint = Color.White)
        }
      }
    }

    // Pinned Scratch Note
    val noteShape = RoundedCornerShape(22.dp)
    val noteInteraction = remember { MutableInteractionSource() }
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .luciGlass(
            backdrop = backdrop,
            shape = noteShape,
            finish = settings.glassFinish,
            role = GlassRole.CARD,
            interactionSource = noteInteraction,
          )
          .clickable(interactionSource = noteInteraction, indication = null, onClick = onEditNote)
          .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f)) {
        Text("Pinned Note", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
          text = settings.pinnedNote.ifBlank { "Tap to pin today’s study task, reminder, or code goal…" },
          color = if (settings.pinnedNote.isBlank()) Color.White.copy(alpha = 0.6f) else Color.White,
          fontSize = 14.sp,
        )
      }
      Icon(Icons.Rounded.Edit, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
    }

    // Page +1 Extra Android Widgets
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
      Text("Workspace Widgets", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
      if (pageWidgets.isNotEmpty()) {
        Text(
          text = if (editWidgets) "Done" else "Edit",
          color = accentColor,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.clickable { editWidgets = !editWidgets }.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
      Row(
        modifier =
          Modifier.clip(CircleShape)
            .background(accentColor.copy(alpha = 0.2f))
            .clickable { onAddWidget(2) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.Widgets, null, tint = accentColor, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text("+ Widget", color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
      }
    }

    pageWidgets.forEach { widget ->
      HostedAndroidWidgetCard(
        meta = widget,
        widgetManager = widgetManager,
        accentColor = accentColor,
        backdrop = backdrop,
        glassFinish = settings.glassFinish,
        editMode = editWidgets,
        onResize = { delta -> onResizeWidget(widget.appWidgetId, delta) },
        onRemove = { onRemoveWidget(widget.appWidgetId) },
      )
    }
  }
}
