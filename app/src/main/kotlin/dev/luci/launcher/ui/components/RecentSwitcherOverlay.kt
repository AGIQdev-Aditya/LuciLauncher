package dev.luci.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.StudioSettings

@Composable
fun RecentSwitcherOverlay(
  visible: Boolean,
  recentApps: List<AppEntry>,
  selectedIndex: Int,
  hasUsageAccess: Boolean,
  settings: StudioSettings,
  badgeCounts: Map<String, Int>,
  appRepo: AppRepository,
  accentColor: Color,
  hazeState: HazeState,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible && recentApps.isNotEmpty(),
    enter =
      fadeIn(tween(130)) +
        scaleIn(spring(0.75f, 650f), initialScale = 0.88f) +
        slideInVertically(spring(0.75f, 620f)) { it / 2 },
    exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.90f) + slideOutVertically { it / 3 },
    modifier = modifier.fillMaxWidth(),
  ) {
    val focusedApp = recentApps.getOrNull(selectedIndex.coerceIn(0, (recentApps.size - 1).coerceAtLeast(0)))
    val rim = rememberGlassRimBrush(settings.glassFinish)
    val cardShape = RoundedCornerShape(28.dp)

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 4.dp)
          .luciGlass(
            hazeState = hazeState,
            shape = cardShape,
            finish = settings.glassFinish,
            role = GlassRole.OVERLAY,
          )
          .border(0.75.dp, rim, cardShape)
          .padding(horizontal = 14.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(Icons.Rounded.SwapHoriz, null, tint = accentColor, modifier = Modifier.size(16.dp))
        Text(
          text = focusedApp?.label ?: "Quick Switch",
          color = Color.White,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (hasUsageAccess) "· Release to switch" else "· In-Luci recents",
          color = Color.White.copy(alpha = 0.62f),
          fontSize = 11.5.sp,
        )
      }

      Spacer(Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        recentApps.forEachIndexed { idx, app ->
          val active = idx == selectedIndex
          val scale by animateFloatAsState(
            targetValue = if (active) 1.24f else 0.90f,
            animationSpec = spring(dampingRatio = 0.64f, stiffness = 700f),
            label = "RecentIconMag",
          )
          val liftY by animateFloatAsState(
            targetValue = if (active) -14f else 0f,
            animationSpec = spring(dampingRatio = 0.64f, stiffness = 700f),
            label = "RecentIconLift",
          )

          Box(
            modifier =
              Modifier.graphicsLayer {
                  scaleX = scale
                  scaleY = scale
                  translationY = liftY
                }
                .clip(RoundedCornerShape(32))
                .then(
                  if (active) Modifier.border(2.dp, accentColor, settings.iconShape.toComposeShape())
                  else Modifier
                )
                .padding(2.dp),
            contentAlignment = Alignment.Center,
          ) {
            AppIconView(
              app = app,
              appRepo = appRepo,
              iconLook = settings.iconLook,
              iconShape = settings.iconShape,
              accentColor = accentColor,
              badgeCount = badgeCounts[app.packageName] ?: 0,
              size = 46.dp,
            )
          }
        }
      }
    }
  }
}
