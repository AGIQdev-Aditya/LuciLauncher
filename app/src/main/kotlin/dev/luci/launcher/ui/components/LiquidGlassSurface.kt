package dev.luci.launcher.ui.components

import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassReducedMotionPolicy
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import dev.luci.launcher.model.GlassFinish

enum class GlassRole {
  LENS,
  CARD,
  OVERLAY,
}

@Composable
fun rememberGlassRimBrush(finish: GlassFinish): Brush =
  remember(finish) {
    when (finish) {
      GlassFinish.CRYSTAL ->
        Brush.linearGradient(
          colors =
            listOf(
              Color.White.copy(alpha = 0.44f),
              Color.White.copy(alpha = 0.06f),
              Color.White.copy(alpha = 0.24f),
            )
        )
      GlassFinish.FROSTED ->
        Brush.linearGradient(
          colors =
            listOf(
              Color.White.copy(alpha = 0.36f),
              Color.White.copy(alpha = 0.08f),
              Color.White.copy(alpha = 0.20f),
            )
        )
      GlassFinish.SMOKED ->
        Brush.linearGradient(
          colors =
            listOf(
              Color.White.copy(alpha = 0.16f),
              Color.White.copy(alpha = 0.03f),
              Color.White.copy(alpha = 0.10f),
            )
        )
    }
  }

@Composable
fun Modifier.luciGlass(
  hazeState: HazeState,
  shape: RoundedCornerShape,
  finish: GlassFinish,
  role: GlassRole = GlassRole.LENS,
  pressedScale: Float = 0.985f,
  interactionSource: MutableInteractionSource? = null,
): Modifier {
  val tintColor: Color
  val refraction: Float
  val depth: Float
  val chromatic: Float
  val specular: Float
  val softness: Dp

  when (finish) {
    GlassFinish.CRYSTAL ->
      when (role) {
        GlassRole.LENS -> {
          tintColor = Color(0x0EFFFFFF)
          refraction = 0.95f
          depth = 0.09f
          chromatic = 0.44f
          specular = 0.62f
          softness = 8.dp
        }
        GlassRole.CARD -> {
          tintColor = Color(0x18091220)
          refraction = 0.86f
          depth = 0.36f
          chromatic = 0.36f
          specular = 0.54f
          softness = 7.dp
        }
        GlassRole.OVERLAY -> {
          tintColor = Color(0x42070E1C)
          refraction = 0.90f
          depth = 0.42f
          chromatic = 0.40f
          specular = 0.58f
          softness = 8.dp
        }
      }
    GlassFinish.FROSTED ->
      when (role) {
        GlassRole.LENS -> {
          tintColor = Color(0x1AFFFFFF)
          refraction = 0.86f
          depth = 0.40f
          chromatic = 0.36f
          specular = 0.56f
          softness = 7.dp
        }
        GlassRole.CARD -> {
          tintColor = Color(0x20FFFFFF)
          refraction = 0.84f
          depth = 0.48f
          chromatic = 0.34f
          specular = 0.52f
          softness = 7.dp
        }
        GlassRole.OVERLAY -> {
          tintColor = Color(0x3C08111E)
          refraction = 0.86f
          depth = 0.50f
          chromatic = 0.36f
          specular = 0.55f
          softness = 8.dp
        }
      }
    GlassFinish.SMOKED ->
      when (role) {
        GlassRole.LENS -> {
          tintColor = Color(0x46060C18)
          refraction = 0.80f
          depth = 0.28f
          chromatic = 0.36f
          specular = 0.42f
          softness = 5.dp
        }
        GlassRole.CARD -> {
          tintColor = Color(0x56060C18)
          refraction = 0.78f
          depth = 0.32f
          chromatic = 0.34f
          specular = 0.40f
          softness = 5.dp
        }
        GlassRole.OVERLAY -> {
          tintColor = Color(0x6E060C18)
          refraction = 0.82f
          depth = 0.34f
          chromatic = 0.38f
          specular = 0.44f
          softness = 6.dp
        }
      }
  }

  return luciLiquidGlass(
    hazeState = hazeState,
    shape = shape,
    tintColor = tintColor,
    refractionStrength = refraction,
    opticalDepth = depth,
    chromaticAberration = chromatic,
    specularIntensity = specular,
    edgeSoftness = softness,
    pressedScale = pressedScale,
    interactionSource = interactionSource,
  )
}

/**
 * Shared optical Liquid Glass surface built on Haze 2.2 `hazeGlass` refraction + specular rims.
 * Avoid stacking flat semi-opaque `.background(...)` washes over this modifier so refraction stays crisp.
 */
@Composable
fun Modifier.luciLiquidGlass(
  hazeState: HazeState,
  shape: RoundedCornerShape,
  tintColor: Color = Color(0x10FFFFFF),
  refractionStrength: Float = 0.92f,
  opticalDepth: Float = 0.12f,
  chromaticAberration: Float = 0.42f,
  specularIntensity: Float = 0.60f,
  edgeSoftness: Dp = 8.dp,
  pressedScale: Float = 0.985f,
  lightRadiusFraction: Float = 0.85f,
  interactionSource: MutableInteractionSource? = null,
  transformTarget: GlassTransformTarget = GlassTransformTarget.MaterialOnly,
  expandLayerBounds: Boolean = true,
): Modifier {
  val resolvedInteraction = interactionSource ?: remember { MutableInteractionSource() }
  val glassStyle =
    remember(
      shape,
      tintColor,
      refractionStrength,
      opticalDepth,
      chromaticAberration,
      specularIntensity,
      edgeSoftness,
      pressedScale,
      lightRadiusFraction,
    ) {
      GlassStyle {
        shape(shape)
        tint(tintColor)
        optics(
          GlassOptics.regular.copy(
            refractionStrength = refractionStrength,
            depth = OpticalSizeValue.Fixed(opticalDepth),
          ),
        )
        chromaticAberrationStrength(chromaticAberration)
        specularIntensity(specularIntensity)
        edgeSoftness(edgeSoftness)
        pressed { scale(pressedScale) }
        interactionLightRadiusFraction(lightRadiusFraction)
        interactionPositionAnimationSpec(spring())
      }
    }

  return this.hazeGlass(
    input = HazeInput.Backdrop(hazeState),
    style = glassStyle,
    performanceMode = HazePerformanceMode.Default,
    expandLayerBounds = expandLayerBounds,
    interactionSource = resolvedInteraction,
    interactionTransformTarget = transformTarget,
    interactionTransformPivot = GlassTransformPivot.Pointer,
    interactionReducedMotionPolicy = GlassReducedMotionPolicy.System,
  )
}
