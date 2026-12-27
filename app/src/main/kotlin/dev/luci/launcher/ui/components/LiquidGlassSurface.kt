package dev.luci.launcher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.Shadow
import dev.luci.launcher.model.GlassFinish

/**
 * Optical presets tuned per launcher element so floating pills/docks act like high-refraction
 * SDF lenses, cards hold legible Bento blur, and Clear Glass icon tiles refract cleanly.
 */
enum class GlassRole {
  LENS,
  CARD,
  OVERLAY,
  ICON,
}

fun rememberGlassRimBrush(finish: GlassFinish): Brush =
  when (finish) {
    GlassFinish.CRYSTAL ->
      Brush.linearGradient(
        listOf(
          Color.White.copy(alpha = 0.48f),
          Color.White.copy(alpha = 0.08f),
          Color.White.copy(alpha = 0.24f),
        )
      )
    GlassFinish.FROSTED ->
      Brush.linearGradient(
        listOf(
          Color.White.copy(alpha = 0.36f),
          Color.White.copy(alpha = 0.06f),
          Color.White.copy(alpha = 0.18f),
        )
      )
    GlassFinish.SMOKED ->
      Brush.linearGradient(
        listOf(
          Color.White.copy(alpha = 0.22f),
          Color.White.copy(alpha = 0.04f),
          Color.White.copy(alpha = 0.12f),
        )
      )
  }

@Composable
fun Modifier.luciGlass(
  backdrop: Backdrop,
  shape: CornerBasedShape,
  finish: GlassFinish,
  role: GlassRole = GlassRole.CARD,
  pressedScale: Float = 0.985f,
  interactionSource: MutableInteractionSource? = null,
): Modifier {
  val blurDp: Dp
  val refractionHeightDp: Dp
  val refractionAmountDp: Dp
  val depthEffect: Boolean
  val chromaticAberration: Boolean
  val highlightWidth: Dp
  val highlightAlpha: Float
  val shadowRadius: Dp
  val shadowAlpha: Float
  val tintColor: Color

  when (finish) {
    GlassFinish.CRYSTAL ->
      when (role) {
        GlassRole.LENS -> {
          blurDp = 6.dp
          refractionHeightDp = 12.dp
          refractionAmountDp = 26.dp
          depthEffect = true
          chromaticAberration = true
          highlightWidth = 0.65.dp
          highlightAlpha = 0.92f
          shadowRadius = 14.dp
          shadowAlpha = 0.16f
          tintColor = Color(0x1E0D1626)
        }
        GlassRole.CARD -> {
          blurDp = 14.dp
          refractionHeightDp = 14.dp
          refractionAmountDp = 28.dp
          depthEffect = true
          chromaticAberration = true
          highlightWidth = 0.6.dp
          highlightAlpha = 0.84f
          shadowRadius = 18.dp
          shadowAlpha = 0.18f
          tintColor = Color(0x280A1220)
        }
        GlassRole.OVERLAY -> {
          blurDp = 20.dp
          refractionHeightDp = 16.dp
          refractionAmountDp = 32.dp
          depthEffect = true
          chromaticAberration = true
          highlightWidth = 0.65.dp
          highlightAlpha = 0.86f
          shadowRadius = 22.dp
          shadowAlpha = 0.24f
          tintColor = Color(0x4609111E)
        }
        GlassRole.ICON -> {
          blurDp = 4.dp
          refractionHeightDp = 9.dp
          refractionAmountDp = 20.dp
          depthEffect = true
          chromaticAberration = true
          highlightWidth = 0.55.dp
          highlightAlpha = 0.88f
          shadowRadius = 10.dp
          shadowAlpha = 0.14f
          tintColor = Color(0x160C1628)
        }
      }

    GlassFinish.FROSTED ->
      when (role) {
        GlassRole.LENS -> {
          blurDp = 14.dp
          refractionHeightDp = 10.dp
          refractionAmountDp = 20.dp
          depthEffect = true
          chromaticAberration = false
          highlightWidth = 0.55.dp
          highlightAlpha = 0.72f
          shadowRadius = 14.dp
          shadowAlpha = 0.16f
          tintColor = Color(0x2C162236)
        }
        GlassRole.CARD -> {
          blurDp = 22.dp
          refractionHeightDp = 10.dp
          refractionAmountDp = 20.dp
          depthEffect = true
          chromaticAberration = false
          highlightWidth = 0.55.dp
          highlightAlpha = 0.68f
          shadowRadius = 16.dp
          shadowAlpha = 0.18f
          tintColor = Color(0x36121C2E)
        }
        GlassRole.OVERLAY -> {
          blurDp = 28.dp
          refractionHeightDp = 12.dp
          refractionAmountDp = 24.dp
          depthEffect = true
          chromaticAberration = false
          highlightWidth = 0.55.dp
          highlightAlpha = 0.70f
          shadowRadius = 20.dp
          shadowAlpha = 0.22f
          tintColor = Color(0x520D1626)
        }
        GlassRole.ICON -> {
          blurDp = 8.dp
          refractionHeightDp = 8.dp
          refractionAmountDp = 16.dp
          depthEffect = true
          chromaticAberration = false
          highlightWidth = 0.5.dp
          highlightAlpha = 0.74f
          shadowRadius = 8.dp
          shadowAlpha = 0.14f
          tintColor = Color(0x24142034)
        }
      }

    GlassFinish.SMOKED ->
      when (role) {
        GlassRole.LENS -> {
          blurDp = 16.dp
          refractionHeightDp = 10.dp
          refractionAmountDp = 20.dp
          depthEffect = true
          chromaticAberration = false
          highlightWidth = 0.5.dp
          highlightAlpha = 0.45f
          shadowRadius = 16.dp
          shadowAlpha = 0.22f
          tintColor = Color(0x6409101C)
        }
        GlassRole.CARD -> {
          blurDp = 22.dp
          refractionHeightDp = 10.dp
          refractionAmountDp = 18.dp
          depthEffect = true
          chromaticAberration = false
          highlightWidth = 0.5.dp
          highlightAlpha = 0.40f
          shadowRadius = 18.dp
          shadowAlpha = 0.24f
          tintColor = Color(0x74080E19)
        }
        GlassRole.OVERLAY -> {
          blurDp = 26.dp
          refractionHeightDp = 12.dp
          refractionAmountDp = 22.dp
          depthEffect = true
          chromaticAberration = false
          highlightWidth = 0.5.dp
          highlightAlpha = 0.44f
          shadowRadius = 22.dp
          shadowAlpha = 0.28f
          tintColor = Color(0x8A070D17)
        }
        GlassRole.ICON -> {
          blurDp = 10.dp
          refractionHeightDp = 8.dp
          refractionAmountDp = 16.dp
          depthEffect = true
          chromaticAberration = false
          highlightWidth = 0.45.dp
          highlightAlpha = 0.46f
          shadowRadius = 10.dp
          shadowAlpha = 0.18f
          tintColor = Color(0x4E09101C)
        }
      }
  }

  return luciLiquidGlass(
    backdrop = backdrop,
    shape = shape,
    tintColor = tintColor,
    blurRadius = blurDp,
    refractionHeight = refractionHeightDp,
    refractionAmount = refractionAmountDp,
    depthEffect = depthEffect,
    chromaticAberration = chromaticAberration,
    highlightWidth = highlightWidth,
    highlightAlpha = highlightAlpha,
    shadowRadius = shadowRadius,
    shadowAlpha = shadowAlpha,
    pressedScale = pressedScale,
    interactionSource = interactionSource,
  )
}

/**
 * Authentic iOS 26 optical Liquid Glass surface built on Kyant0's `AndroidLiquidGlass` (`backdrop`):
 * live `vibrancy()` + GPU `blur()` + real SDF `lens()` refraction & dispersion + diagonal `Highlight`.
 */
@Composable
fun Modifier.luciLiquidGlass(
  backdrop: Backdrop,
  shape: CornerBasedShape = RoundedCornerShape(24.dp),
  tintColor: Color = Color(0x200D1626),
  blurRadius: Dp = 10.dp,
  refractionHeight: Dp = 12.dp,
  refractionAmount: Dp = 26.dp,
  depthEffect: Boolean = true,
  chromaticAberration: Boolean = true,
  highlightWidth: Dp = 0.65.dp,
  highlightAlpha: Float = 0.88f,
  shadowRadius: Dp = 16.dp,
  shadowAlpha: Float = 0.18f,
  pressedScale: Float = 0.985f,
  interactionSource: MutableInteractionSource? = null,
): Modifier {
  val isPressed by
    if (interactionSource != null) {
      interactionSource.collectIsPressedAsState()
    } else {
      remember { androidx.compose.runtime.mutableStateOf(false) }
    }
  val animScale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec = spring(dampingRatio = 0.65f, stiffness = 550f),
      label = "glassPressScale",
    )

  return this.graphicsLayer {
      if (interactionSource != null && animScale != 1f) {
        scaleX = animScale
        scaleY = animScale
      }
    }
    .drawBackdrop(
      backdrop = backdrop,
      shape = { shape },
      effects = {
        vibrancy()
        blur(blurRadius.toPx())
        lens(
          refractionHeight = refractionHeight.toPx(),
          refractionAmount = refractionAmount.toPx(),
          depthEffect = depthEffect,
          chromaticAberration = chromaticAberration,
        )
      },
      highlight = {
        Highlight(
          width = highlightWidth,
          alpha = highlightAlpha,
          style = HighlightStyle.Default(angle = 45f, falloff = 1.6f),
        )
      },
      shadow = {
        Shadow(
          radius = shadowRadius,
          color = Color.Black.copy(alpha = shadowAlpha),
        )
      },
      onDrawSurface = { drawRect(tintColor) },
    )
}
