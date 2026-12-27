package dev.luci.launcher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.runtimeShaderEffect
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.Shadow
import dev.luci.launcher.model.GlassFinish
import kotlin.math.min

/**
 * Optical presets tuned per launcher element:
 * - [GlassFinish.BUBBLE]: True 2D semicircular plano-convex dome shader that bends & magnifies
 *   light across the entire glass body with rim caustics and spectral chromatic dispersion.
 * - [GlassFinish.CRYSTAL]: Preserved v1.3 frosted-prism optical glass (`blur` + rim `lens`).
 * - [GlassFinish.FROSTED] / [GlassFinish.SMOKED]: Deeper diffused frosted and smoked obsidian.
 */
enum class GlassRole {
  LENS,
  CARD,
  OVERLAY,
  ICON,
}

val LocalLiveSystemWallpaper = compositionLocalOf { false }

private const val BUBBLE_DOME_SHADER = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float maxDomeRadius;
uniform float refractionStrength;
uniform float domeBulge;
uniform float chromaticAberration;
uniform float causticBoost;

float radiusAt(float2 p, float4 radii) {
    if (p.x >= 0.0) {
        return (p.y <= 0.0) ? radii.y : radii.z;
    } else {
        return (p.y <= 0.0) ? radii.x : radii.w;
    }
}

float sdRoundedRect(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - (halfSize - float2(radius));
    float outside = length(max(q, 0.0)) - radius;
    float inside = min(max(q.x, q.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - (halfSize - float2(radius));
    if (q.x >= 0.0 || q.y >= 0.0) {
        return sign(p) * normalize(max(q, float2(0.0001)));
    } else {
        float gx = step(q.y, q.x);
        return sign(p) * float2(gx, 1.0 - gx);
    }
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 p = (coord + offset) - halfSize;
    float radius = radiusAt(p, cornerRadii);

    float sd = sdRoundedRect(p, halfSize, radius);
    if (sd > 0.0) {
        return content.eval(coord);
    }

    float minHalf = max(min(halfSize.x, halfSize.y), 1.0);
    float domeThickness = min(minHalf, maxDomeRadius);
    float u = clamp(1.0 - (-sd / max(domeThickness, 1.0)), 0.0, 1.0);

    // True 2D semicircular curvature z = sqrt(1 - u^2): bends steeply around shoulder
    float semiCurve = 1.0 - sqrt(max(1.0 - u * u, 0.035));

    // Continuous interior dome magnification (zero dead flat zone inside the bubble)
    float2 normP = p / max(halfSize, float2(1.0));
    float rSq = clamp(dot(normP, normP), 0.0, 1.0);
    float2 radialDir = (length(p) > 0.001) ? normalize(p) : float2(0.0);
    float2 sdfDir = gradSdRoundedRect(p, halfSize, min(radius * 1.4, minHalf));
    float2 bendDir = normalize(mix(radialDir, sdfDir, 0.42 + 0.58 * u));

    float edgeShift = semiCurve * refractionStrength;
    float interiorShift = (1.0 - rSq * 0.45) * domeBulge;
    float2 refracted = coord - bendDir * edgeShift - normP * interiorShift;

    // Chromatic spectral dispersion along curved optical shoulder
    float dispScale = chromaticAberration * (0.10 * semiCurve + 0.04) * edgeShift;
    float2 dispOffset = bendDir * dispScale;

    half4 cR = content.eval(refracted + dispOffset);
    half4 cG = content.eval(refracted);
    half4 cB = content.eval(refracted - dispOffset);
    half4 col = half4(cR.r, cG.g, cB.b, cG.a);

    // Top-left external Fresnel specular reflection + opposite bottom-right concentrated caustic
    float2 lightDir = normalize(float2(-0.68, -0.73));
    float topLeftLit = max(dot(bendDir, lightDir), 0.0);
    float bottomRightCaustic = max(dot(bendDir, -lightDir), 0.0);
    float specularGlow = pow(topLeftLit, 2.2) * pow(u, 1.5) * causticBoost;
    float focusedCaustic = pow(bottomRightCaustic, 2.4) * smoothstep(0.32, 0.92, u) * (causticBoost * 0.85);

    col.rgb += half3(specularGlow + focusedCaustic * 0.85);
    return clamp(col, half4(0.0), half4(1.0));
}
"""

private fun BackdropEffectScope.cornerRadiiPx(shape: CornerBasedShape): FloatArray {
  val minHalf = min(size.width, size.height) * 0.5f
  val topStart = shape.topStart.toPx(size, this).coerceAtMost(minHalf)
  val topEnd = shape.topEnd.toPx(size, this).coerceAtMost(minHalf)
  val bottomEnd = shape.bottomEnd.toPx(size, this).coerceAtMost(minHalf)
  val bottomStart = shape.bottomStart.toPx(size, this).coerceAtMost(minHalf)
  return if (layoutDirection == LayoutDirection.Ltr) {
    floatArrayOf(topStart, topEnd, bottomEnd, bottomStart)
  } else {
    floatArrayOf(topEnd, topStart, bottomStart, bottomEnd)
  }
}

fun rememberGlassRimBrush(finish: GlassFinish): Brush =
  when (finish) {
    GlassFinish.BUBBLE ->
      Brush.linearGradient(
        listOf(
          Color.White.copy(alpha = 0.62f),
          Color.White.copy(alpha = 0.10f),
          Color.White.copy(alpha = 0.34f),
        )
      )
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
  val isBubble = finish == GlassFinish.BUBBLE
  val blurDp: Dp
  val refractionHeightDp: Dp
  val refractionAmountDp: Dp
  val domeBulgeDp: Dp
  val maxDomeRadiusDp: Dp
  val causticBoost: Float
  val depthEffect: Boolean
  val chromaticAberration: Boolean
  val highlightWidth: Dp
  val highlightAlpha: Float
  val shadowRadius: Dp
  val shadowAlpha: Float
  val tintColor: Color

  when (finish) {
    GlassFinish.BUBBLE ->
      when (role) {
        GlassRole.LENS -> {
          blurDp = 0.dp
          refractionHeightDp = 24.dp
          refractionAmountDp = 28.dp
          domeBulgeDp = 12.dp
          maxDomeRadiusDp = 36.dp
          causticBoost = 0.16f
          depthEffect = true
          chromaticAberration = true
          highlightWidth = 0.75.dp
          highlightAlpha = 0.96f
          shadowRadius = 16.dp
          shadowAlpha = 0.20f
          tintColor = Color(0x140A1424)
        }
        GlassRole.CARD -> {
          blurDp = 3.5.dp
          refractionHeightDp = 42.dp
          refractionAmountDp = 34.dp
          domeBulgeDp = 14.dp
          maxDomeRadiusDp = 64.dp
          causticBoost = 0.14f
          depthEffect = true
          chromaticAberration = true
          highlightWidth = 0.7.dp
          highlightAlpha = 0.90f
          shadowRadius = 18.dp
          shadowAlpha = 0.22f
          tintColor = Color(0x2807101E)
        }
        GlassRole.OVERLAY -> {
          blurDp = 8.dp
          refractionHeightDp = 46.dp
          refractionAmountDp = 36.dp
          domeBulgeDp = 16.dp
          maxDomeRadiusDp = 72.dp
          causticBoost = 0.14f
          depthEffect = true
          chromaticAberration = true
          highlightWidth = 0.75.dp
          highlightAlpha = 0.92f
          shadowRadius = 22.dp
          shadowAlpha = 0.26f
          tintColor = Color(0x4007101E)
        }
        GlassRole.ICON -> {
          blurDp = 0.dp
          refractionHeightDp = 27.dp
          refractionAmountDp = 24.dp
          domeBulgeDp = 11.dp
          maxDomeRadiusDp = 30.dp
          causticBoost = 0.18f
          depthEffect = true
          chromaticAberration = true
          highlightWidth = 0.65.dp
          highlightAlpha = 0.95f
          shadowRadius = 12.dp
          shadowAlpha = 0.18f
          tintColor = Color(0x100A1424)
        }
      }

    GlassFinish.CRYSTAL ->
      when (role) {
        GlassRole.LENS -> {
          blurDp = 6.dp
          refractionHeightDp = 12.dp
          refractionAmountDp = 26.dp
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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
          domeBulgeDp = 0.dp
          maxDomeRadiusDp = 24.dp
          causticBoost = 0f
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

  val overLiveSystem = LocalLiveSystemWallpaper.current
  val effectiveTint =
    if (!overLiveSystem) tintColor
    else
      when (role) {
        GlassRole.ICON -> Color(0x26FFFFFF)
        GlassRole.LENS -> Color(0x24FFFFFF)
        GlassRole.CARD -> Color(0x2C111B2E)
        GlassRole.OVERLAY -> Color(0x520B1324)
      }

  return luciLiquidGlass(
    backdrop = backdrop,
    shape = shape,
    tintColor = effectiveTint,
    useBubbleDome = isBubble,
    useExternalGloss = overLiveSystem,
    blurRadius = if (overLiveSystem) 0.dp else blurDp,
    refractionHeight = refractionHeightDp,
    refractionAmount = refractionAmountDp,
    domeBulge = domeBulgeDp,
    maxDomeRadius = maxDomeRadiusDp,
    causticBoost = causticBoost,
    depthEffect = depthEffect,
    chromaticAberration = chromaticAberration,
    highlightWidth = if (overLiveSystem) (highlightWidth + 0.3.dp) else highlightWidth,
    highlightAlpha = if (overLiveSystem) 0.98f else highlightAlpha,
    shadowRadius = shadowRadius,
    shadowAlpha = shadowAlpha,
    pressedScale = pressedScale,
    interactionSource = interactionSource,
  )
}

/**
 * Optical Liquid Glass surface supporting both full-surface 2D semicircular dome refraction
 * ([useBubbleDome] = true) and Kyant0's perimeter SDF lens (`AndroidLiquidGlass`).
 */
@Composable
fun Modifier.luciLiquidGlass(
  backdrop: Backdrop,
  shape: CornerBasedShape = RoundedCornerShape(24.dp),
  tintColor: Color = Color(0x200D1626),
  useBubbleDome: Boolean = false,
  useExternalGloss: Boolean = false,
  blurRadius: Dp = 10.dp,
  refractionHeight: Dp = 12.dp,
  refractionAmount: Dp = 26.dp,
  domeBulge: Dp = 12.dp,
  maxDomeRadius: Dp = 48.dp,
  causticBoost: Float = 0.14f,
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
        if (useBubbleDome) {
          val radii = cornerRadiiPx(shape)
          runtimeShaderEffect(
            key = "BubbleDomeLens",
            shaderString = BUBBLE_DOME_SHADER,
            uniformShaderName = "content",
          ) {
            setFloatUniform("size", size.width, size.height)
            setFloatUniform("offset", -padding, -padding)
            setFloatUniform("cornerRadii", radii)
            setFloatUniform("maxDomeRadius", maxDomeRadius.toPx())
            setFloatUniform("refractionStrength", refractionAmount.toPx())
            setFloatUniform("domeBulge", domeBulge.toPx())
            setFloatUniform("chromaticAberration", if (chromaticAberration) 1f else 0f)
            setFloatUniform("causticBoost", causticBoost)
          }
          if (blurRadius > 0.dp) {
            blur(blurRadius.toPx())
          }
        } else {
          if (blurRadius > 0.dp) {
            blur(blurRadius.toPx())
          }
          lens(
            refractionHeight = refractionHeight.toPx(),
            refractionAmount = refractionAmount.toPx(),
            depthEffect = depthEffect,
            chromaticAberration = chromaticAberration,
          )
        }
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
      onDrawSurface = {
        drawRect(tintColor)
        if (useExternalGloss) {
          // Optical glass dome sheen over external OS Live Wallpaper (where shader cannot sample external pixels)
          drawRect(
            Brush.linearGradient(
              colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.03f),
                Color.White.copy(alpha = 0.16f),
              ),
              start = androidx.compose.ui.geometry.Offset.Zero,
              end = androidx.compose.ui.geometry.Offset(size.width, size.height),
            )
          )
        }
      },
    )
}
