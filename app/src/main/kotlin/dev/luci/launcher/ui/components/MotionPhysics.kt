package dev.luci.launcher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.luci.launcher.model.MotionProfile
import kotlinx.coroutines.delay

object LuciMotion {
  fun cardSpring(fluid: Boolean) =
    spring<Float>(
      dampingRatio = if (fluid) 0.72f else 1.0f,
      stiffness = if (fluid) 480f else 900f,
    )

  fun pressSpring(pressed: Boolean) =
    spring<Float>(
      dampingRatio = if (pressed) 0.92f else 0.56f,
      stiffness = if (pressed) 2200f else 620f,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.luciPress(
  motion: MotionProfile,
  hapticsEnabled: Boolean,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  interactionSource: MutableInteractionSource? = null,
): Modifier {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val isPressed by source.collectIsPressedAsState()
  val haptic = LocalHapticFeedback.current
  val targetScale =
    if (isPressed) {
      if (motion == MotionProfile.FLUID_SPRING) 0.88f else 0.95f
    } else {
      1f
    }
  val scale by animateFloatAsState(
    targetValue = targetScale,
    animationSpec = LuciMotion.pressSpring(isPressed),
    label = "LuciPressScale",
  )

  return this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .combinedClickable(
      interactionSource = source,
      indication = null,
      role = Role.Button,
      onClick = {
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
      },
      onLongClick = onLongClick?.let { longAction ->
        {
          if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          longAction()
        }
      },
    )
}

@Composable
fun Modifier.staggerReveal(
  index: Int,
  triggerKey: Int,
  motion: MotionProfile,
): Modifier {
  val anim = remember { Animatable(1f) }
  LaunchedEffect(triggerKey, motion) {
    if (motion != MotionProfile.FLUID_SPRING) {
      anim.snapTo(1f)
      return@LaunchedEffect
    }
    anim.snapTo(0f)
    delay((index * 22L).coerceAtMost(140L))
    anim.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 520f))
  }
  return this.graphicsLayer {
    val p = anim.value
    scaleX = 0.93f + 0.07f * p
    scaleY = scaleX
    translationY = (1f - p) * 16.dp.toPx()
    alpha = (0.55f + 0.45f * p).coerceIn(0f, 1f)
  }
}
