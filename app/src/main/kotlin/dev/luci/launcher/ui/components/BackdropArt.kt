package dev.luci.launcher.ui.components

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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

@Composable
fun BackdropArt(
  style: BackdropStyle,
  accentColor: Color,
  motion: MotionProfile,
  backdrop: LayerBackdrop,
  customWallpaperVersion: Long = 0L,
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
        val bitmap by produceState<ImageBitmap?>(null, resources) {
          value =
            withContext(Dispatchers.IO) {
              BitmapFactory.decodeResource(resources, R.drawable.luci_prism)?.asImageBitmap()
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
        val bitmap by produceState<ImageBitmap?>(null, resources) {
          value =
            withContext(Dispatchers.IO) {
              BitmapFactory.decodeResource(resources, R.drawable.luci_dusk)?.asImageBitmap()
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
        val customBitmap by
          produceState<ImageBitmap?>(null, customWallpaperVersion) {
            value =
              withContext(Dispatchers.IO) {
                runCatching {
                  val file = File(context.filesDir, "custom_wallpaper.jpg")
                  if (!file.exists()) return@runCatching null
                  val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                  BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
                  val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                  var sample = 1
                  while (maxDim / sample > 2400) sample *= 2
                  val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                  BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.asImageBitmap()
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
              modifier = Modifier.fillMaxSize(),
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
