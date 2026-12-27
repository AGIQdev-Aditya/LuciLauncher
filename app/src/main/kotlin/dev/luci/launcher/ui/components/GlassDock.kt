package dev.luci.launcher.ui.components

import android.graphics.Rect
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.DockSurface
import dev.luci.launcher.model.StudioSettings

private data class DefaultDockSlot(val label: String, val icon: ImageVector)

private val DEFAULT_SLOTS =
  listOf(
    DefaultDockSlot("Phone", Icons.Rounded.Call),
    DefaultDockSlot("Messages", Icons.Rounded.ChatBubbleOutline),
    DefaultDockSlot("Browser", Icons.Rounded.Language),
    DefaultDockSlot("Gallery", Icons.Rounded.PhotoLibrary),
    DefaultDockSlot("Camera", Icons.Rounded.CameraAlt),
  )

@Composable
fun GlassDockAndSearch(
  settings: StudioSettings,
  apps: List<AppEntry>,
  badgeCounts: Map<String, Int>,
  appRepo: AppRepository,
  accentColor: Color,
  hazeState: HazeState,
  triggerReveal: Int,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLaunchFallbackDock: (Int) -> Unit,
  onLongPressDock: (Int) -> Unit,
  onOpenQuickTools: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenStudio: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val appMap = remember(apps) { apps.associateBy { it.componentKey } }

  val glassRimBrush = rememberGlassRimBrush(settings.glassFinish)

  when (settings.dockSurface) {
    DockSurface.LIQUID_GLASS -> {
      // iOS 26 Crystal/Frosted Liquid Glass Dock + Sculpted Bottom Bar (Tools · Search · Studio)
      Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        val trayShape = RoundedCornerShape(28.dp)
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .luciGlass(
                hazeState = hazeState,
                shape = trayShape,
                finish = settings.glassFinish,
                role = GlassRole.LENS,
              )
              .border(0.75.dp, glassRimBrush, trayShape)
              .padding(horizontal = 10.dp, vertical = 9.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DockFiveSlots(
            settings = settings,
            apps = apps,
            appMap = appMap,
            badgeCounts = badgeCounts,
            appRepo = appRepo,
            accentColor = accentColor,
            triggerReveal = triggerReveal,
            onLaunchApp = onLaunchApp,
            onLaunchFallbackDock = onLaunchFallbackDock,
            onLongPressDock = onLongPressDock,
          )
        }

        Spacer(Modifier.height(9.dp))

        Row(
          modifier = Modifier.fillMaxWidth().staggerReveal(6, triggerReveal, settings.motion),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LiquidGlassOrb(
            hazeState = hazeState,
            rimBrush = glassRimBrush,
            settings = settings,
            onClick = onOpenQuickTools,
            modifier = Modifier.size(46.dp),
          ) {
            Icon(
              Icons.Rounded.Apps,
              contentDescription = "Quick tools",
              tint = Color.White.copy(alpha = 0.92f),
              modifier = Modifier.size(20.dp),
            )
          }

          val searchInteraction = remember { MutableInteractionSource() }
          Row(
            modifier =
              Modifier.weight(1f)
                .height(46.dp)
                .luciGlass(
                  hazeState = hazeState,
                  shape = CircleShape,
                  finish = settings.glassFinish,
                  role = GlassRole.LENS,
                  interactionSource = searchInteraction,
                )
                .border(0.75.dp, glassRimBrush, CircleShape)
                .luciPress(
                  motion = settings.motion,
                  hapticsEnabled = settings.haptics,
                  onClick = onOpenSearch,
                  interactionSource = searchInteraction,
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Rounded.Search,
              contentDescription = "Search",
              tint = accentColor,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = "Search apps & tools",
              color = Color.White.copy(alpha = 0.86f),
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
            )
          }

          LiquidGlassOrb(
            hazeState = hazeState,
            rimBrush = glassRimBrush,
            settings = settings,
            onClick = onOpenStudio,
            modifier = Modifier.size(46.dp),
          ) {
            Icon(
              Icons.Rounded.Tune,
              contentDescription = "Luci Studio",
              tint = accentColor,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }

    DockSurface.PIXEL_AIR -> {
      // Trayless floating icons + single slim integrated Pixel capsule right below
      Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DockFiveSlots(
            settings = settings,
            apps = apps,
            appMap = appMap,
            badgeCounts = badgeCounts,
            appRepo = appRepo,
            accentColor = accentColor,
            triggerReveal = triggerReveal,
            onLaunchApp = onLaunchApp,
            onLaunchFallbackDock = onLaunchFallbackDock,
            onLongPressDock = onLongPressDock,
          )
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .staggerReveal(6, triggerReveal, settings.motion)
              .height(44.dp)
              .luciGlass(
                hazeState = hazeState,
                shape = CircleShape,
                finish = settings.glassFinish,
                role = GlassRole.LENS,
              )
              .border(0.75.dp, glassRimBrush, CircleShape)
              .padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier =
              Modifier.weight(1f)
                .luciPress(settings.motion, settings.haptics, onClick = onOpenSearch),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = accentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
              text = "Search phone…",
              color = Color.White.copy(alpha = 0.80f),
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium,
            )
          }

          Row(
            modifier =
              Modifier.size(32.dp)
                .clip(CircleShape)
                .luciPress(settings.motion, settings.haptics, onClick = onOpenQuickTools),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(Icons.Rounded.Apps, contentDescription = "Quick tools", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(18.dp))
          }

          Spacer(Modifier.width(4.dp))

          Row(
            modifier =
              Modifier.size(32.dp)
                .clip(CircleShape)
                .luciPress(settings.motion, settings.haptics, onClick = onOpenStudio),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(Icons.Rounded.Tune, contentDescription = "Luci Studio", tint = accentColor, modifier = Modifier.size(18.dp))
          }
        }
      }
    }

    DockSurface.EDGE_COMPACT -> {
      val trayShape = RoundedCornerShape(28.dp)
      Row(
        modifier =
          modifier
            .fillMaxWidth()
            .luciGlass(
              hazeState = hazeState,
              shape = trayShape,
              finish = settings.glassFinish,
              role = GlassRole.LENS,
            )
            .border(0.75.dp, glassRimBrush, trayShape)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(4) { idx ->
          val pinnedKey = settings.dockPins[idx]
          val entry =
            pinnedKey?.let { appMap[it] } ?: remember(apps, idx) { appRepo.resolveDefaultDockEntry(idx, apps) }

          DockSlotItem(
            slotIndex = idx,
            entry = entry,
            badgeCount = entry?.let { badgeCounts[it.packageName] ?: 0 } ?: 0,
            settings = settings,
            appRepo = appRepo,
            accentColor = accentColor,
            triggerReveal = triggerReveal,
            onClick = { view, bounds ->
              if (entry != null) onLaunchApp(entry, view, bounds) else onLaunchFallbackDock(idx)
            },
            onLongClick = { onLongPressDock(idx) },
            modifier = Modifier.weight(1f),
          )
        }
        Box(
          modifier =
            Modifier.weight(1f)
              .staggerReveal(5, triggerReveal, settings.motion)
              .aspectRatio(1f)
              .luciPress(
                motion = settings.motion,
                hapticsEnabled = settings.haptics,
                onClick = onOpenSearch,
                onLongClick = onOpenStudio,
              ),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(52.dp)
                .clip(settings.iconShape.toComposeShape())
                .background(accentColor.copy(alpha = 0.22f))
                .border(1.dp, accentColor.copy(alpha = 0.55f), settings.iconShape.toComposeShape()),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Search, contentDescription = "Spotlight Search", tint = accentColor, modifier = Modifier.size(24.dp))
          }
        }
      }
    }

    DockSurface.BARE -> {
      Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        DockFiveSlots(
          settings = settings,
          apps = apps,
          appMap = appMap,
          badgeCounts = badgeCounts,
          appRepo = appRepo,
          accentColor = accentColor,
          triggerReveal = triggerReveal,
          onLaunchApp = onLaunchApp,
          onLaunchFallbackDock = onLaunchFallbackDock,
          onLongPressDock = onLongPressDock,
        )
      }
    }
  }
}

@Composable
private fun LiquidGlassOrb(
  hazeState: HazeState,
  rimBrush: Brush,
  settings: StudioSettings,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    modifier =
      modifier
        .luciGlass(
          hazeState = hazeState,
          shape = CircleShape,
          finish = settings.glassFinish,
          role = GlassRole.LENS,
          interactionSource = interactionSource,
        )
        .border(0.75.dp, rimBrush, CircleShape)
        .luciPress(
          motion = settings.motion,
          hapticsEnabled = settings.haptics,
          onClick = onClick,
          interactionSource = interactionSource,
        ),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.DockFiveSlots(
  settings: StudioSettings,
  apps: List<AppEntry>,
  appMap: Map<String, AppEntry>,
  badgeCounts: Map<String, Int>,
  appRepo: AppRepository,
  accentColor: Color,
  triggerReveal: Int,
  onLaunchApp: (AppEntry, View, Rect) -> Unit,
  onLaunchFallbackDock: (Int) -> Unit,
  onLongPressDock: (Int) -> Unit,
) {
  repeat(5) { idx ->
    val pinnedKey = settings.dockPins[idx]
    val entry =
      pinnedKey?.let { appMap[it] } ?: remember(apps, idx) { appRepo.resolveDefaultDockEntry(idx, apps) }

    DockSlotItem(
      slotIndex = idx,
      entry = entry,
      badgeCount = entry?.let { badgeCounts[it.packageName] ?: 0 } ?: 0,
      settings = settings,
      appRepo = appRepo,
      accentColor = accentColor,
      triggerReveal = triggerReveal,
      onClick = { view, bounds ->
        if (entry != null) onLaunchApp(entry, view, bounds) else onLaunchFallbackDock(idx)
      },
      onLongClick = { onLongPressDock(idx) },
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun DockSlotItem(
  slotIndex: Int,
  entry: AppEntry?,
  badgeCount: Int,
  settings: StudioSettings,
  appRepo: AppRepository,
  accentColor: Color,
  triggerReveal: Int,
  onClick: (View, Rect) -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val bounds = remember { Rect() }
  val fallback = DEFAULT_SLOTS[slotIndex]

  Box(
    modifier =
      modifier
        .staggerReveal(slotIndex + 1, triggerReveal, settings.motion)
        .aspectRatio(1f)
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
          onClick = { onClick(view, bounds) },
          onLongClick = onLongClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    if (entry != null) {
      AppIconView(
        app = entry,
        appRepo = appRepo,
        iconLook = settings.iconLook,
        iconShape = settings.iconShape,
        accentColor = accentColor,
        badgeCount = badgeCount,
        size = 54.dp,
      )
    } else {
      Box(
        modifier =
          Modifier.size(52.dp)
            .clip(settings.iconShape.toComposeShape())
            .background(Color.White.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(fallback.icon, contentDescription = fallback.label, tint = Color.White, modifier = Modifier.size(26.dp))
      }
    }
  }
}
