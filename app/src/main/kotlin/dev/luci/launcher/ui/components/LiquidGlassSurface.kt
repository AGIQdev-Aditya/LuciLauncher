package dev.luci.launcher.ui.components

import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import dev.chrisbanes.haze.glass.SurfaceProfile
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
              Color.White.copy(alpha = 0.40f),
              Color.White.copy(alpha = 0.05f),
              Color.White.copy(alpha = 0.18f),
            )
        )
      GlassFinish.FROSTED ->
        Brush.linearGradient(
          colors =
            listOf(
              Color.White.copy(alpha = 0.34f),
              Color.White.copy(alpha = 0.06f),
              Color.White.copy(alpha = 0.16f),
            )
        )
      GlassFinish.SMOKED ->
        Brush.linearGradient(
          colors =
            listOf(
              Color.White.copy(alpha = 0.18f),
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
  val useClearOptics: Boolean
  val refraction: Float
  val depth: Float
  val blurDp: Dp
  val chromatic: Float
  val specular: Float
  val ambient: Float
  val softness: Dp

  when (finish) {
    GlassFinish.CRYSTAL ->
      when (role) {
        GlassRole.LENS -> {
          tintColor = Color(0x28070F1C)
          useClearOptics = true
          refraction = 0.62f
          depth = 0.22f
          blurDp = 6.dp
          chromatic = 0.16f
          specular = 0.22f
          ambient = 0.03f
          softness = 1.dp
        }
        GlassRole.CARD -> {
          tintColor = Color(0x34070F1D)
          useClearOptics = false
          refraction = 0.54f
          depth = 0.32f
          blurDp = 22.dp
          chromatic = 0.12f
          specular = 0.24f
          ambient = 0.04f
          softness = 1.dp
        }
        GlassRole.OVERLAY -> {
          tintColor = Color(0x52060C18)
          useClearOptics = false
          refraction = 0.58f
          depth = 0.34f
          blurDp = 24.dp
          chromatic = 0.14f
          specular = 0.24f
          ambient = 0.04f
          softness = 1.5.dp
        }
      }
    GlassFinish.FROSTED ->
      when (role) {
        GlassRole.LENS -> {
          tintColor = Color(0x2C0A1424)
          useClearOptics = false
          refraction = 0.52f
          depth = 0.30f
          blurDp = 20.dp
          chromatic = 0.12f
          specular = 0.22f
          ambient = 0.05f
          softness = 1.dp
        }
        GlassRole.CARD -> {
          tintColor = Color(0x38091322)
          useClearOptics = false
          refraction = 0.50f
          depth = 0.34f
          blurDp = 24.dp
          chromatic = 0.10f
          specular = 0.22f
          ambient = 0.05f
          softness = 1.dp
        }
        GlassRole.OVERLAY -> {
          tintColor = Color(0x56070F1D)
          useClearOptics = false
          refraction = 0.54f
          depth = 0.36f
          blurDp = 26.dp
          chromatic = 0.12f
          specular = 0.24f
          ambient = 0.04f
          softness = 1.5.dp
        }
      }
    GlassFinish.SMOKED ->
      when (role) {
        GlassRole.LENS -> {
          tintColor = Color(0x4C050A14)
          useClearOptics = true
          refraction = 0.58f
          depth = 0.24f
          blurDp = 8.dp
          chromatic = 0.14f
          specular = 0.18f
          ambient = 0.02f
          softness = 1.dp
        }
        GlassRole.CARD -> {
          tintColor = Color(0x5C050A14)
          useClearOptics = false
          refraction = 0.50f
          depth = 0.28f
          blurDp = 20.dp
          chromatic = 0.12f
          specular = 0.18f
          ambient = 0.02f
          softness = 1.dp
        }
        GlassRole.OVERLAY -> {
          tintColor = Color(0x74050A14)
          useClearOptics = false
          refraction = 0.54f
          depth = 0.30f
          blurDp = 24.dp
          chromatic = 0.12f
          specular = 0.20f
          ambient = 0.02f
          softness = 1.5.dp
        }
      }
  }

  return luciLiquidGlass(
    hazeState = hazeState,
    shape = shape,
    tintColor = tintColor,
    useClearOptics = useClearOptics,
    refractionStrength = refraction,
    opticalDepth = depth,
    blurRadius = blurDp,
    chromaticAberration = chromatic,
    specularIntensity = specular,
    ambientResponse = ambient,
    edgeSoftness = softness,
    pressedScale = pressedScale,
    interactionSource = interactionSource,
  )
}

/**
 * Shared optical Liquid Glass surface built on Haze 2.2 `hazeGlass` with crisp TopStart light,
 * squircle bevels, low ambient wash (zero chalky fog), and razor-thin edge softness.
 */
@Composable
fun Modifier.luciLiquidGlass(
  hazeState: HazeState,
  shape: RoundedCornerShape,
  tintColor: Color = Color(0x2A070F1C),
  useClearOptics: Boolean = true,
  refractionStrength: Float = 0.60f,
  opticalDepth: Float = 0.26f,
  blurRadius: Dp = 14.dp,
  chromaticAberration: Float = 0.14f,
  specularIntensity: Float = 0.22f,
  ambientResponse: Float = 0.03f,
  edgeSoftness: Dp = 1.dp,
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
      useClearOptics,
      refractionStrength,
      opticalDepth,
      blurRadius,
      chromaticAberration,
      specularIntensity,
      ambientResponse,
      edgeSoftness,
      pressedScale,
      lightRadiusFraction,
    ) {
      val baseOptics = if (useClearOptics) GlassOptics.clear else GlassOptics.regular
      GlassStyle {
        shape(shape)
        surfaceProfile(SurfaceProfile.Squircle)
        lightPosition(Alignment.TopStart)
        tint(tintColor)
        optics(
          baseOptics.copy(
            refractionStrength = refractionStrength,
            depth = OpticalSizeValue.Fixed(opticalDepth),
            blurRadius = OpticalSizeValue.Fixed(blurRadius),
          ),
        )
        chromaticAberrationStrength(chromaticAberration)
        specularIntensity(specularIntensity)
        ambientResponse(ambientResponse)
        edgeShadow(Color.Black.copy(alpha = 0.24f))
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
