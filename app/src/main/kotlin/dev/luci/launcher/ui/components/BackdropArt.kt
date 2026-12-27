package dev.luci.launcher.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import dev.luci.launcher.R
import dev.luci.launcher.model.BackdropStyle
import dev.luci.launcher.model.MotionProfile
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object BackdropBitmapCache {
  var prism: ImageBitmap? = null
  var dusk: ImageBitmap? = null
  var customVersion: Long = -1L
  var custom: ImageBitmap? = null
}

@Composable
fun BackdropArt(
  style: BackdropStyle,
  accentColor: Color,
  motion: MotionProfile,
  backdrop: LayerBackdrop,
  customWallpaperVersion: Long = 0L,
  pageProgress: Float = 0.5f,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val resources = context.resources

  Crossfade(
    targetState = style,
    animationSpec = tween(360),
    modifier = modifier.fillMaxSize().layerBackdrop(backdrop),
    label = "BackdropCrossfade",
  ) { active ->
    when (active) {
      BackdropStyle.PRISM -> {
        val bitmap by produceState<ImageBitmap?>(BackdropBitmapCache.prism, resources) {
          value =
            BackdropBitmapCache.prism ?: withContext(Dispatchers.IO) {
              val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
              BitmapFactory.decodeResource(resources, R.drawable.luci_prism, opts)?.asImageBitmap()?.also {
                BackdropBitmapCache.prism = it
              }
            }
        }
        Box(
          Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1632), Color(0xFF1A1030), Color(0xFF091224))))
        ) {
          bitmap?.let {
            Image(
              bitmap = it,
              contentDescription = null,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
            )
          }
          Box(
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0f to Color.Black.copy(alpha = 0.12f),
                  0.18f to Color.Transparent,
                  0.82f to Color.Transparent,
                  1f to Color.Black.copy(alpha = 0.18f),
                )
              )
          )
        }
      }

      BackdropStyle.DUSK -> {
        val bitmap by produceState<ImageBitmap?>(BackdropBitmapCache.dusk, resources) {
          value =
            BackdropBitmapCache.dusk ?: withContext(Dispatchers.IO) {
              val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
              BitmapFactory.decodeResource(resources, R.drawable.luci_dusk, opts)?.asImageBitmap()?.also {
                BackdropBitmapCache.dusk = it
              }
            }
        }
        Box(
          Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF264969), Color(0xFF0A1628))))
        ) {
          bitmap?.let {
            Image(
              bitmap = it,
              contentDescription = null,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
            )
          }
          Box(
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0f to Color.Black.copy(alpha = 0.14f),
                  0.45f to Color.Transparent,
                  1f to Color(0x88030A16),
                )
              )
          )
        }
      }

      BackdropStyle.DOODLE_NOIR -> {
        val shift = (pageProgress - 0.5f) * 2f // -1f..1f across the 3 Home pages
        Canvas(Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val px = shift * w * 0.14f

          drawRect(Color(0xFF16161A))

          // Deep charcoal sweeping pill outline (tilted) with parallax
          rotate(degrees = -24f + shift * 6f, pivot = Offset(w * 0.62f + px * 0.5f, h * 0.22f)) {
            drawRoundRect(
              color = Color(0xFF282830),
              topLeft = Offset(w * 0.44f + px * 0.5f, h * 0.10f),
              size = Size(w * 0.34f, h * 0.17f),
              cornerRadius = CornerRadius(42.dp.toPx(), 42.dp.toPx()),
              style = Stroke(width = 3.dp.toPx()),
            )
          }

          // Top-left chunky dark arch with coral terminal cap (classic Doodle Noir cue)
          drawArc(
            color = Color(0xFF0A0A0D),
            startAngle = 110f,
            sweepAngle = 135f,
            useCenter = false,
            topLeft = Offset(-w * 0.16f + px * 0.8f, h * 0.16f),
            size = Size(w * 0.46f, h * 0.24f),
            style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round),
          )
          drawCircle(
            color = Color(0xFFFF7A52),
            radius = 12.dp.toPx(),
            center = Offset(w * 0.23f + px * 0.8f, h * 0.235f),
          )

          // Mint target dot upper right
          drawCircle(
            color = Color(0xFFA7D7B8),
            radius = 16.dp.toPx(),
            center = Offset(w * 0.72f - px * 0.6f, h * 0.15f),
          )
          drawCircle(
            color = Color(0xFF121216),
            radius = 4.5.dp.toPx(),
            center = Offset(w * 0.72f - px * 0.6f, h * 0.15f),
          )

          // Central orbital ring + dual-tone moon (moves with swipe parallax)
          val ringCenter = Offset(w * 0.58f + px * 1.15f, h * 0.49f)
          val ringR = w * 0.15f
          drawCircle(
            color = Color(0xFF0A0A0D),
            radius = ringR,
            center = ringCenter,
            style = Stroke(width = 4.dp.toPx()),
          )
          val moonCenter = Offset(ringCenter.x + ringR * 0.72f, ringCenter.y + ringR * 0.68f)
          drawCircle(color = Color(0xFF9F96E8), radius = 24.dp.toPx(), center = moonCenter)
          drawArc(
            color = Color(0xFF0D0D10),
            startAngle = 145f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = moonCenter - Offset(24.dp.toPx(), 24.dp.toPx()),
            size = Size(48.dp.toPx(), 48.dp.toPx()),
          )

          // Lower bold geometric strokes behind Dock & icons for crisp Liquid Glass bending
          drawLine(
            color = Color(0xFF09090C),
            start = Offset(w * 0.08f + px * 0.9f, h * 0.77f),
            end = Offset(w * 0.36f + px * 0.9f, h * 0.64f),
            strokeWidth = 26.dp.toPx(),
            cap = StrokeCap.Round,
          )
          drawCircle(
            color = accentColor,
            radius = 12.dp.toPx(),
            center = Offset(w * 0.18f + px * 0.9f, h * 0.785f),
          )
          drawLine(
            color = Color(0xFFE7C7BE),
            start = Offset(w * 0.46f - px * 0.7f, h * 0.76f),
            end = Offset(w * 0.62f - px * 0.7f, h * 0.87f),
            strokeWidth = 24.dp.toPx(),
            cap = StrokeCap.Butt,
          )
          drawLine(
            color = Color(0xFF09090C),
            start = Offset(w * 0.62f - px * 0.7f, h * 0.87f),
            end = Offset(w * 0.76f - px * 0.7f, h * 0.96f),
            strokeWidth = 24.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }

      BackdropStyle.DOODLE_FLOW -> {
        val shift = (pageProgress - 0.5f) * 2f
        Canvas(Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val px = shift * w * 0.18f

          // Rich Material You layered geometric curves inspired by Doodle
          drawRect(Color(0xFF1E2B48))

          drawCircle(
            color = Color(0xFFE5BA53),
            radius = w * 0.68f,
            center = Offset(w * 0.12f + px * 0.7f, h * 0.24f),
          )
          drawCircle(
            color = Color(0xFF285594),
            radius = w * 0.58f,
            center = Offset(w * 0.92f - px * 0.9f, h * 0.34f),
          )

          val swoop =
            Path().apply {
              moveTo(-w * 0.2f, h * 0.36f)
              cubicTo(w * 0.35f + px, h * 0.28f, w * 0.55f + px, h * 0.58f, w * 1.25f, h * 0.48f)
              lineTo(w * 1.25f, h * 1.1f)
              lineTo(-w * 0.2f, h * 1.1f)
              close()
            }
          drawPath(swoop, color = Color(0xFFA8574A))

          drawCircle(
            color = Color(0xFF7D5D49),
            radius = w * 0.62f,
            center = Offset(w * 0.26f + px * 1.1f, h * 0.66f),
          )

          drawArc(
            color = Color(0xFF0A0D14),
            startAngle = 195f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(w * 0.18f - px * 0.6f, h * 0.08f),
            size = Size(w * 0.95f, h * 0.55f),
            style = Stroke(width = 36.dp.toPx(), cap = StrokeCap.Round),
          )

          drawCircle(
            color = Color(0xFFB38677),
            radius = w * 0.48f,
            center = Offset(w * 0.76f - px * 0.8f, h * 0.88f),
          )
        }
      }

      BackdropStyle.ORBIT -> {
        val infinite = rememberInfiniteTransition(label = "OrbitBreath")
        val phase by
          infinite.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec =
              infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
              ),
            label = "OrbitPhase",
          )
        val drift = if (motion == MotionProfile.FLUID_SPRING) phase else 0f

        Canvas(Modifier.fillMaxSize()) {
          drawRect(
            Brush.verticalGradient(
              listOf(Color(0xFF1F1C36), Color(0xFF101320), Color(0xFF070A12))
            )
          )
          val center = Offset(size.width * 0.54f, size.height * 0.30f)
          val unit = size.minDimension
          for (i in 0..9) {
            val radius = unit * (0.21f + i * 0.036f)
            drawCircle(
              color = Color.White.copy(alpha = (0.14f - i * 0.01f).coerceAtLeast(0.03f)),
              radius = radius,
              center = center,
              style = Stroke(width = 1.dp.toPx()),
            )
          }
          // Orbiting moon dot
          val moonRadius = unit * 0.354f
          val moonPos =
            Offset(
              center.x + cos(drift) * moonRadius,
              center.y + sin(drift) * moonRadius,
            )
          drawCircle(
            color = accentColor.copy(alpha = 0.9f),
            radius = 5.dp.toPx(),
            center = moonPos,
          )
          // Primary glowing sun core
          drawCircle(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFFFFB28A), accentColor),
                start = center - Offset(0f, unit * 0.19f),
                end = center + Offset(0f, unit * 0.19f),
              ),
            radius = unit * 0.19f,
            center = center,
          )
        }
      }

      BackdropStyle.DOT_FIELD -> {
        val infinite = rememberInfiniteTransition(label = "DotField")
        val wave by
          infinite.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec =
              infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
              ),
            label = "DotWave",
          )
        val t = if (motion == MotionProfile.FLUID_SPRING) wave else 0f

        Canvas(Modifier.fillMaxSize()) {
          drawRect(Color(0xFF0A0B0E))
          val step = 22.dp.toPx()
          val cols = (size.width / step).toInt() + 1
          val rows = (size.height / step).toInt() + 1
          val baseRadius = 1.4.dp.toPx()
          for (r in 0..rows) {
            for (c in 0..cols) {
              val x = c * step
              val y = r * step
              val pulse = 0.5f + 0.5f * sin(t + (c * 0.32f) + (r * 0.24f))
              val isHighlight = (c + r) % 13 == 0 && pulse > 0.72f
              drawCircle(
                color =
                  if (isHighlight) accentColor.copy(alpha = 0.38f * pulse)
                  else Color.White.copy(alpha = 0.045f + 0.055f * pulse),
                radius = baseRadius * (0.85f + 0.35f * pulse),
                center = Offset(x, y),
              )
            }
          }
        }
      }

      BackdropStyle.CUSTOM -> {
        val cachedCustom =
          if (BackdropBitmapCache.customVersion == customWallpaperVersion) BackdropBitmapCache.custom else null
        val customBitmap by
          produceState<ImageBitmap?>(cachedCustom, customWallpaperVersion) {
            value =
              cachedCustom ?: withContext(Dispatchers.IO) {
                runCatching {
                  val file = File(context.filesDir, "custom_wallpaper.jpg")
                  if (!file.exists()) return@runCatching null
                  val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                  BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
                  val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                  var sample = 1
                  while (maxDim / sample > 2400) sample *= 2
                  val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                  }
                  BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.asImageBitmap()?.also {
                    BackdropBitmapCache.customVersion = customWallpaperVersion
                    BackdropBitmapCache.custom = it
                  }
                }.getOrNull()
              }
          }
        Box(
          Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF10192E), Color(0xFF0A1120))))
        ) {
          customBitmap?.let {
            Image(
              bitmap = it,
              contentDescription = "Custom Wallpaper",
              modifier =
                Modifier.fillMaxSize().graphicsLayer {
                  scaleX = 1.08f
                  scaleY = 1.08f
                  translationX = (0.5f - pageProgress) * size.width * 0.06f
                },
              contentScale = ContentScale.Crop,
            )
            Box(
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.14f),
                    0.22f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.18f),
                  )
                )
            )
          }
        }
      }

      BackdropStyle.PHONE -> {
        // Pure transparent window layer so Doodle & Android live/system wallpapers composite natively behind Luci.
        Box(Modifier.fillMaxSize().background(Color.Transparent))
      }
    }
  }
}
