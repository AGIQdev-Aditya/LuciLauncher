package dev.luci.launcher.ui.drawer

import android.graphics.Rect
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.model.AppCategory
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.CommandHit
import dev.luci.launcher.model.DrawerMode
import dev.luci.launcher.model.GlassFinish
import dev.luci.launcher.model.StudioSettings
import dev.luci.launcher.search.CommandEngine
import dev.luci.launcher.ui.components.AppIconView
import dev.luci.launcher.ui.components.GlassRole
import dev.luci.launcher.ui.components.luciGlass
import dev.luci.launcher.ui.components.luciPress
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun AppDrawerSheet(
  apps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
  isOpen: Boolean,
  onDragDeltaY: (Float) -> Unit,
  onDragReleaseVelocityY: (Float) -> Unit,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  onExecuteCommand: (String) -> Unit,
  onToggleDrawerMode: (DrawerMode) -> Unit,
  onCopiedToast: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val focusRequester = remember { FocusRequester() }
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val clipboard = LocalClipboardManager.current

  val visibleApps = remember(apps, settings.hiddenKeys) {
    apps.filterNot { it.componentKey in settings.hiddenKeys }
  }
  val topFrequentApps = remember(visibleApps, settings.launchCounts) {
    if (settings.launchCounts.isEmpty()) emptyList()
    else visibleApps
      .filter { (settings.launchCounts[it.componentKey] ?: 0) > 0 }
      .sortedByDescending { settings.launchCounts[it.componentKey] ?: 0 }
      .take(4)
  }
  val filteredApps = remember(visibleApps, query) { CommandEngine.scoreAndFilterApps(visibleApps, query) }
  val commandHits = remember(query) { CommandEngine.evaluateQuery(query) }

  LaunchedEffect(isOpen, settings.autoKeyboardOnSearch) {
    if (isOpen && settings.autoKeyboardOnSearch) {
      runCatching { focusRequester.requestFocus() }
    } else if (!isOpen) {
      focusManager.clearFocus(force = true)
      keyboardController?.hide()
      if (query.isNotEmpty()) query = ""
    }
  }

  // Smooth pull-down-to-dismiss when scrolling down at the top of ANY drawer list!
  val pullDownNestedScroll = remember {
    var draggingDismiss = false
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (draggingDismiss && available.y < 0f) {
          onDragDeltaY(available.y)
          return Offset(0f, available.y)
        }
        return Offset.Zero
      }

      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f && consumed.y == 0f) {
          if (!draggingDismiss) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
          }
          draggingDismiss = true
          onDragDeltaY(available.y)
          return Offset(0f, available.y)
        }
        return Offset.Zero
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        if (draggingDismiss) {
          draggingDismiss = false
          onDragReleaseVelocityY(available.y)
          return available
        }
        return Velocity.Zero
      }
    }
  }

  val sheetShape = remember { RoundedCornerShape(0.dp) }
  Column(
    modifier =
      Modifier.fillMaxSize()
        .drawBackdrop(
          backdrop = backdrop,
          shape = { sheetShape },
          effects = {
            vibrancy()
            blur(56.dp.toPx(), TileMode.Mirror)
          },
          onDrawSurface = {
            drawRect(Color(0x44101C32))
            drawRect(Color(0x22FFFFFF))
          },
        )
        .nestedScroll(pullDownNestedScroll)
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 16.dp)
  ) {
    // Swipe-down header area (always pulls drawer smoothly down to Home!)
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .pointerInput(Unit) {
            var lastVel = 0f
            detectVerticalDragGestures(
              onDragStart = {
                lastVel = 0f
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
              },
              onVerticalDrag = { change, dragAmount ->
                if (dragAmount > 0f || abs(dragAmount) > 1f) {
                  change.consume()
                  lastVel = dragAmount * 45f
                  onDragDeltaY(dragAmount)
                }
              },
              onDragEnd = { onDragReleaseVelocityY(lastVel) },
              onDragCancel = { onDragReleaseVelocityY(0f) },
            )
          }
    ) {
      Spacer(Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close drawer", tint = Color.White)
        }

        Row(
          modifier =
            Modifier.luciGlass(
                backdrop = backdrop,
                shape = CircleShape,
                finish = GlassFinish.CRYSTAL,
                role = GlassRole.LENS,
              )
              .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          DrawerModeChip(
            selected = settings.defaultDrawerMode == DrawerMode.NIAGARA_WAVE,
            label = "Niagara",
            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
            accentColor = accentColor,
            onClick = { onToggleDrawerMode(DrawerMode.NIAGARA_WAVE) },
          )
          DrawerModeChip(
            selected = settings.defaultDrawerMode == DrawerMode.GRID_AZ,
            label = "Grid",
            icon = Icons.Rounded.GridView,
            accentColor = accentColor,
            onClick = { onToggleDrawerMode(DrawerMode.GRID_AZ) },
          )
          DrawerModeChip(
            selected = settings.defaultDrawerMode == DrawerMode.IOS_LIBRARY,
            label = "Library",
            icon = Icons.Rounded.ViewAgenda,
            accentColor = accentColor,
            onClick = { onToggleDrawerMode(DrawerMode.IOS_LIBRARY) },
          )
        }
      }

      Spacer(Modifier.height(6.dp))

      val rootView = LocalView.current
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(50.dp)
            .luciGlass(
              backdrop = backdrop,
              shape = CircleShape,
              finish = GlassFinish.CRYSTAL,
              role = GlassRole.LENS,
            )
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = accentColor, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          if (query.isEmpty()) {
            Text(
              text = "Search apps, =math, /commands",
              color = Color.White.copy(alpha = 0.56f),
              fontSize = 14.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            cursorBrush = SolidColor(accentColor),
            textStyle = TextStyle(color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions =
              KeyboardActions(
                onGo = {
                  val firstCmd = commandHits.filterIsInstance<CommandHit.QuickAction>().firstOrNull()
                  if (firstCmd != null) {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onExecuteCommand(firstCmd.actionId)
                  } else {
                    filteredApps.firstOrNull()?.let { top ->
                      focusManager.clearFocus(force = true)
                      keyboardController?.hide()
                      onLaunchApp(top, rootView, Rect())
                    }
                  }
                }
              ),
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
          )
        }
        if (query.isNotEmpty()) {
          IconButton(onClick = { query = "" }, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
          }
        } else {
          Row(
            modifier =
              Modifier.clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
                .clickable { query = "/" }
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Terminal, null, tint = accentColor, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text("Cmds", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }

    // Most Frequently Used compact chips
    AnimatedVisibility(visible = query.isBlank() && topFrequentApps.isNotEmpty()) {
      LazyRow(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(topFrequentApps, key = { "freq_${it.componentKey}" }) { app ->
          val view = LocalView.current
          val bounds = remember { Rect() }
          Row(
            modifier =
              Modifier.luciGlass(
                  backdrop = backdrop,
                  shape = CircleShape,
                  finish = GlassFinish.CRYSTAL,
                  role = GlassRole.LENS,
                )
                .onGloballyPositioned { coords ->
                  val pos = coords.positionInRoot()
                  bounds.set(pos.x.toInt(), pos.y.toInt(), pos.x.toInt() + coords.size.width, pos.y.toInt() + coords.size.height)
                }
                .luciPress(settings.motion, settings.haptics, onClick = { onLaunchApp(app, view, bounds) }, onLongClick = { onLongPressApp(app) })
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AppIconView(
              app = app,
              appRepo = appRepo,
              iconLook = settings.iconLook,
              iconShape = settings.iconShape,
              accentColor = accentColor,
              badgeCount = badgeCounts[app.packageName] ?: 0,
              size = 26.dp,
              backdrop = backdrop,
              glassFinish = GlassFinish.CRYSTAL,
            )
            Spacer(Modifier.width(7.dp))
            Text(app.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
          }
        }
      }
    }

    // Math / Command hits
    AnimatedVisibility(visible = commandHits.isNotEmpty()) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        commandHits.forEach { hit ->
          when (hit) {
            is CommandHit.MathResult -> {
              val cardShape = RoundedCornerShape(20.dp)
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .luciGlass(
                      backdrop = backdrop,
                      shape = cardShape,
                      finish = GlassFinish.CRYSTAL,
                      role = GlassRole.CARD,
                    )
                    .border(1.dp, accentColor.copy(alpha = 0.45f), cardShape)
                    .clickable {
                      clipboard.setText(AnnotatedString(hit.formatted))
                      onCopiedToast("Copied ${hit.formatted}")
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Rounded.Calculate, null, tint = accentColor)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                  Text(hit.expression, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                  Text("= ${hit.formatted}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Rounded.ContentCopy, "Copy", tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
              }
            }

            is CommandHit.QuickAction -> {
              val cardShape = RoundedCornerShape(20.dp)
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .luciGlass(
                      backdrop = backdrop,
                      shape = cardShape,
                      finish = GlassFinish.CRYSTAL,
                      role = GlassRole.CARD,
                    )
                    .clickable { onExecuteCommand(hit.actionId) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Rounded.Terminal, null, tint = accentColor)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                  Text(hit.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                  Text(hit.subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                }
                Text(hit.command, color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(8.dp))

    when {
      query.isNotBlank() || settings.defaultDrawerMode == DrawerMode.NIAGARA_WAVE ->
        NiagaraWaveList(
          apps = filteredApps,
          badgeCounts = badgeCounts,
          showWaveRail = query.isBlank(),
          settings = settings,
          appRepo = appRepo,
          accentColor = accentColor,
          backdrop = backdrop,
          onLaunchApp = onLaunchApp,
          onLongPressApp = onLongPressApp,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      settings.defaultDrawerMode == DrawerMode.GRID_AZ ->
        AzWaveAppGrid(
          apps = filteredApps,
          badgeCounts = badgeCounts,
          settings = settings,
          appRepo = appRepo,
          accentColor = accentColor,
          backdrop = backdrop,
          onLaunchApp = onLaunchApp,
          onLongPressApp = onLongPressApp,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      else ->
        IosAppLibraryGrid(
          apps = visibleApps,
          badgeCounts = badgeCounts,
          settings = settings,
          appRepo = appRepo,
          accentColor = accentColor,
          backdrop = backdrop,
          onLaunchApp = onLaunchApp,
          onLongPressApp = onLongPressApp,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
  }
}

@Composable
private fun DrawerModeChip(
  selected: Boolean,
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.clip(CircleShape)
        .background(if (selected) accentColor else Color.Transparent)
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (selected) Color(0xFF0A1424) else Color.White.copy(alpha = 0.8f),
      modifier = Modifier.size(14.dp),
    )
    Text(
      text = label,
      color = if (selected) Color(0xFF0A1424) else Color.White.copy(alpha = 0.8f),
      fontSize = 11.5.sp,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun NiagaraWaveList(
  apps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  showWaveRail: Boolean,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current

  val letters = remember(apps) {
    apps.map { ch ->
      val first = ch.label.firstOrNull()?.uppercaseChar() ?: '#'
      if (first in 'A'..'Z') first else '#'
    }.distinct()
  }
  val firstIndexByLetter = remember(apps) {
    val map = mutableMapOf<Char, Int>()
    apps.forEachIndexed { idx, entry ->
      val first = entry.label.firstOrNull()?.uppercaseChar() ?: '#'
      val key = if (first in 'A'..'Z') first else '#'
      map.putIfAbsent(key, idx)
    }
    map
  }

  var activeLetter by remember { mutableStateOf<Char?>(null) }
  var thumbY by remember { mutableFloatStateOf(-1f) }
  var railHeight by remember { mutableFloatStateOf(1f) }

  Box(modifier = modifier) {
    if (apps.isEmpty()) {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No matching apps", color = Color.White.copy(alpha = 0.6f), fontSize = 15.sp)
      }
    } else {
      LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp, end = if (showWaveRail) 36.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        itemsIndexed(apps, key = { _, it -> it.componentKey }) { index, entry ->
          val letter = entry.label.firstOrNull()?.uppercaseChar()?.let { if (it in 'A'..'Z') it else '#' } ?: '#'
          val prevLetter = apps.getOrNull(index - 1)?.label?.firstOrNull()?.uppercaseChar()?.let { if (it in 'A'..'Z') it else '#' }
          val isSectionHead = index == 0 || letter != prevLetter
          val isActiveLetter = activeLetter == letter

          // Signature Niagara wave bulge on matching row when dragging the alphabet rail!
          val rowShift by animateDpAsState(
            targetValue = if (isActiveLetter) 14.dp else 0.dp,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 620f),
            label = "NiagaraRowPop",
          )
          val rowScale by animateFloatAsState(
            targetValue = if (isActiveLetter) 1.04f else 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 600f),
            label = "NiagaraRowScale",
          )

          val view = LocalView.current
          val bounds = remember { Rect() }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .offset(x = rowShift)
                .graphicsLayer {
                  scaleX = rowScale
                  scaleY = rowScale
                }
                .clip(RoundedCornerShape(18.dp))
                .background(if (isActiveLetter) accentColor.copy(alpha = 0.14f) else Color.Transparent)
                .onGloballyPositioned { coords ->
                  val pos = coords.positionInRoot()
                  bounds.set(pos.x.toInt(), pos.y.toInt(), pos.x.toInt() + coords.size.width, pos.y.toInt() + coords.size.height)
                }
                .luciPress(
                  motion = settings.motion,
                  hapticsEnabled = settings.haptics,
                  onClick = { onLaunchApp(entry, view, bounds) },
                  onLongClick = { onLongPressApp(entry) },
                )
                .padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(Modifier.width(24.dp), contentAlignment = Alignment.CenterStart) {
              if (isSectionHead) {
                Text(
                  text = letter.toString(),
                  color = if (isActiveLetter) accentColor else Color.White.copy(alpha = 0.42f),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            AppIconView(
              app = entry,
              appRepo = appRepo,
              iconLook = settings.iconLook,
              iconShape = settings.iconShape,
              accentColor = accentColor,
              badgeCount = badgeCounts[entry.packageName] ?: 0,
              size = 44.dp,
              backdrop = backdrop,
              glassFinish = GlassFinish.CRYSTAL,
            )

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
              Text(
                text = entry.label,
                color = if (isActiveLetter) Color.White else Color.White.copy(alpha = 0.94f),
                fontSize = 16.sp,
                fontWeight = if (isActiveLetter) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val badge = badgeCounts[entry.packageName] ?: 0
              if (badge > 0) {
                Text(
                  text = "$badge new notification${if (badge > 1) "s" else ""}",
                  color = accentColor,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          }
        }
      }
    }

    // Gaussian Smooth Wave A-Z Alphabet Rail
    if (showWaveRail && letters.isNotEmpty()) {
      Box(
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .fillMaxHeight(0.88f)
            .width(34.dp)
            .onSizeChanged { railHeight = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(letters) {
              detectVerticalDragGestures(
                onDragStart = { offset ->
                  thumbY = offset.y.coerceIn(0f, railHeight)
                  val idx = ((thumbY / railHeight) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                  val letter = letters[idx]
                  if (activeLetter != letter) {
                    activeLetter = letter
                    if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    firstIndexByLetter[letter]?.let { target -> scope.launch { listState.scrollToItem(target) } }
                  }
                },
                onVerticalDrag = { change, _ ->
                  change.consume()
                  thumbY = change.position.y.coerceIn(0f, railHeight)
                  val idx = ((thumbY / railHeight) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                  val letter = letters[idx]
                  if (activeLetter != letter) {
                    activeLetter = letter
                    if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    firstIndexByLetter[letter]?.let { target -> scope.launch { listState.scrollToItem(target) } }
                  }
                },
                onDragEnd = {
                  activeLetter = null
                  thumbY = -1f
                },
                onDragCancel = {
                  activeLetter = null
                  thumbY = -1f
                },
              )
            },
        contentAlignment = Alignment.Center,
      ) {
        Column(
          modifier = Modifier.fillMaxHeight(),
          verticalArrangement = Arrangement.SpaceEvenly,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          letters.forEachIndexed { idx, ch ->
            val selected = ch == activeLetter
            val normalizedY = if (thumbY >= 0f) (thumbY / railHeight) * (letters.size - 1) else -10f
            val dist = abs(idx - normalizedY)
            // Continuous Gaussian bell curve out to the left!
            val bell = if (thumbY >= 0f) exp(-(dist * dist) / 3.8f) else 0f
            val shiftDp by animateDpAsState(
              targetValue = (-36f * bell).dp,
              animationSpec = spring(dampingRatio = 0.72f, stiffness = 900f),
              label = "GaussianWaveX",
            )
            val letterScale by animateFloatAsState(
              targetValue = 1f + 0.55f * bell,
              animationSpec = spring(dampingRatio = 0.72f, stiffness = 900f),
              label = "GaussianWaveScale",
            )
            Text(
              text = ch.toString(),
              color = if (selected) accentColor else Color.White.copy(alpha = (0.56f + 0.44f * bell).coerceIn(0f, 1f)),
              fontSize = 11.sp,
              fontWeight = if (selected || bell > 0.35f) FontWeight.Bold else FontWeight.Medium,
              modifier =
                Modifier.offset(x = shiftDp).graphicsLayer {
                  scaleX = letterScale
                  scaleY = letterScale
                },
            )
          }
        }
      }

      // Floating glass Niagara Bubble Indicator
      activeLetter?.let { ch ->
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .offset { IntOffset(-165, (thumbY - 46f).roundToInt().coerceAtLeast(12)) }
              .size(58.dp)
              .clip(CircleShape)
              .background(accentColor),
          contentAlignment = Alignment.Center,
        ) {
          Text(ch.toString(), color = Color(0xFF0A1424), fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
        }
      }
    }
  }
}

@Composable
private fun AzWaveAppGrid(
  apps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val gridState = rememberLazyGridState()
  LazyVerticalGrid(
    state = gridState,
    columns = GridCells.Fixed(4),
    contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier.fillMaxSize(),
  ) {
    items(apps, key = { it.componentKey }) { entry ->
      DrawerAppCell(
        entry = entry,
        badgeCount = badgeCounts[entry.packageName] ?: 0,
        settings = settings,
        appRepo = appRepo,
        accentColor = accentColor,
        backdrop = backdrop,
        onLaunch = onLaunchApp,
        onLongPress = { onLongPressApp(entry) },
      )
    }
  }
}

@Composable
private fun IosAppLibraryGrid(
  apps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val grouped = remember(apps) {
    AppCategory.entries.mapNotNull { cat ->
      val list = apps.filter { it.category == cat }
      if (list.isEmpty()) null else cat to list
    }
  }
  var expandedCategory by remember { mutableStateOf<AppCategory?>(null) }

  if (expandedCategory != null) {
    val activeList = grouped.firstOrNull { it.first == expandedCategory }?.second.orEmpty()
    Column(modifier = modifier) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(vertical = 8.dp)
            .luciGlass(
              backdrop = backdrop,
              shape = RoundedCornerShape(16.dp),
              finish = GlassFinish.CRYSTAL,
              role = GlassRole.LENS,
            )
            .clickable { expandedCategory = null }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "← ${expandedCategory?.title.orEmpty()} (${activeList.size})",
          color = accentColor,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
      LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(activeList, key = { it.componentKey }) { entry ->
          DrawerAppCell(
            entry = entry,
            badgeCount = badgeCounts[entry.packageName] ?: 0,
            settings = settings,
            appRepo = appRepo,
            accentColor = accentColor,
            backdrop = backdrop,
            onLaunch = onLaunchApp,
            onLongPress = { onLongPressApp(entry) },
          )
        }
      }
    }
    return
  }

  LazyColumn(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(bottom = 28.dp),
  ) {
    items(grouped.chunked(2)) { pair ->
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        pair.forEach { (category, catApps) ->
          Column(
            modifier =
              Modifier.weight(1f)
                .luciGlass(
                  backdrop = backdrop,
                  shape = RoundedCornerShape(26.dp),
                  finish = GlassFinish.CRYSTAL,
                  role = GlassRole.CARD,
                )
                .clickable { expandedCategory = category }
                .padding(14.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              val preview = catApps.take(3)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                preview.getOrNull(0)?.let { app ->
                  LibraryMiniIcon(app, badgeCounts[app.packageName] ?: 0, settings, appRepo, accentColor, backdrop, onLaunchApp, onLongPressApp, Modifier.weight(1f))
                }
                preview.getOrNull(1)?.let { app ->
                  LibraryMiniIcon(app, badgeCounts[app.packageName] ?: 0, settings, appRepo, accentColor, backdrop, onLaunchApp, onLongPressApp, Modifier.weight(1f))
                } ?: Spacer(Modifier.weight(1f))
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                preview.getOrNull(2)?.let { app ->
                  LibraryMiniIcon(app, badgeCounts[app.packageName] ?: 0, settings, appRepo, accentColor, backdrop, onLaunchApp, onLongPressApp, Modifier.weight(1f))
                } ?: Spacer(Modifier.weight(1f))
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .height(54.dp)
                      .clip(RoundedCornerShape(16.dp))
                      .background(Color.White.copy(alpha = 0.10f))
                      .clickable { expandedCategory = category },
                  contentAlignment = Alignment.Center,
                ) {
                  Text("+${(catApps.size - 3).coerceAtLeast(1)}", color = accentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
            Spacer(Modifier.height(10.dp))
            Text(category.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        if (pair.size == 1) Spacer(Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun LibraryMiniIcon(
  entry: AppEntry,
  badgeCount: Int,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val bounds = remember { Rect() }
  Box(
    modifier =
      modifier
        .height(54.dp)
        .onGloballyPositioned { coords ->
          val pos = coords.positionInRoot()
          bounds.set(pos.x.toInt(), pos.y.toInt(), pos.x.toInt() + coords.size.width, pos.y.toInt() + coords.size.height)
        }
        .luciPress(settings.motion, settings.haptics, onClick = { onLaunchApp(entry, view, bounds) }, onLongClick = { onLongPressApp(entry) }),
    contentAlignment = Alignment.Center,
  ) {
    AppIconView(entry, appRepo, settings.iconLook, settings.iconShape, accentColor, badgeCount, size = 50.dp, backdrop = backdrop, glassFinish = GlassFinish.CRYSTAL)
  }
}

@Composable
fun DrawerAppCell(
  entry: AppEntry,
  badgeCount: Int,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  backdrop: Backdrop? = null,
  onLaunch: (AppEntry, View, Rect) -> Unit,
  onLongPress: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val bounds = remember { Rect() }
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(18.dp))
        .onGloballyPositioned { coords ->
          val pos = coords.positionInRoot()
          bounds.set(pos.x.toInt(), pos.y.toInt(), pos.x.toInt() + coords.size.width, pos.y.toInt() + coords.size.height)
        }
        .luciPress(settings.motion, settings.haptics, onClick = { onLaunch(entry, view, bounds) }, onLongClick = onLongPress)
        .padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    AppIconView(entry, appRepo, settings.iconLook, settings.iconShape, accentColor, badgeCount, size = 52.dp, backdrop = backdrop, glassFinish = GlassFinish.CRYSTAL)
    Spacer(Modifier.height(6.dp))
    Text(
      text = entry.label,
      color = Color.White.copy(alpha = 0.92f),
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Medium,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
