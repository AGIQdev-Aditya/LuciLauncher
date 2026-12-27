package dev.luci.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyant.backdrop.Backdrop
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.GlassFinish
import dev.luci.launcher.model.IconLook
import dev.luci.launcher.model.IconShapeStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun IconShapeStyle.toComposeShape(): CornerBasedShape =
  when (this) {
    IconShapeStyle.SQUIRCLE -> RoundedCornerShape(30)
    IconShapeStyle.IOS_ROUNDED -> RoundedCornerShape(23)
    IconShapeStyle.CIRCLE -> CircleShape
  }

val LocalIconGlyphScale = compositionLocalOf { 1.14f }

private sealed interface SculptedGlassGlyph {
  data object CameraLens : SculptedGlassGlyph
  data object LiveCalendar : SculptedGlassGlyph
  data class VectorIcon(val icon: ImageVector) : SculptedGlassGlyph
}

private fun resolveSculptedGlassGlyph(app: AppEntry): SculptedGlassGlyph? {
  val pkg = app.packageName.lowercase(Locale.US)
  val lbl = app.label.lowercase(Locale.US)
  return when {
    pkg.contains("camera") || lbl == "camera" -> SculptedGlassGlyph.CameraLens
    pkg.contains("calendar") || lbl == "calendar" -> SculptedGlassGlyph.LiveCalendar
    pkg.contains("clock") || pkg.contains("deskclock") || pkg.contains("alarm") || lbl == "clock" ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.Schedule)
    pkg == "com.android.settings" || lbl == "settings" ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.Settings)
    pkg.contains("bbkmusic") || pkg.contains("music") || lbl == "music" ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.MusicNote)
    pkg.contains("accubattery") || lbl.contains("battery") ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.BatteryChargingFull)
    pkg.contains("dialer") || lbl == "phone" ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.Call)
    pkg.contains("contacts") || lbl == "contacts" ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.Person)
    pkg.contains("messaging") || pkg.contains("mms") || lbl == "messages" ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.ChatBubble)
    pkg.contains("gallery") || pkg.contains("albums") || lbl == "albums" || lbl == "gallery" ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.PhotoLibrary)
    pkg.contains("calculator") || lbl == "calculator" ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.Calculate)
    pkg.contains("filemanager") || pkg.contains("documentsui") || lbl == "files" ->
      SculptedGlassGlyph.VectorIcon(Icons.Rounded.Folder)
    else -> null
  }
}

@Composable
fun AppIconView(
  app: AppEntry,
  appRepo: AppRepository,
  iconLook: IconLook,
  iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
  accentColor: Color,
  badgeCount: Int = 0,
  size: Dp = 52.dp,
  backdrop: Backdrop? = null,
  glassFinish: GlassFinish = GlassFinish.CRYSTAL,
  modifier: Modifier = Modifier,
) {
  val isClearGlass = iconLook == IconLook.CLEAR_GLASS
  val glyphScale = LocalIconGlyphScale.current
  val sculptedGlyph = remember(app.componentKey, isClearGlass) {
    if (isClearGlass) resolveSculptedGlassGlyph(app) else null
  }
  val cachedBitmap = remember(app.componentKey, isClearGlass, sculptedGlyph) {
    if (!isClearGlass) appRepo.peekIcon(app) else null
  }
  val cachedGlassAsset = remember(app.componentKey, isClearGlass, sculptedGlyph) {
    if (isClearGlass && sculptedGlyph == null) appRepo.peekGlassIcon(app) else null
  }
  val bitmap by
    produceState(initialValue = cachedBitmap, key1 = app.componentKey, key2 = isClearGlass, key3 = sculptedGlyph) {
      value = if (!isClearGlass) cachedBitmap ?: appRepo.loadIcon(app) else null
    }
  val glassAsset by
    produceState(initialValue = cachedGlassAsset, key1 = app.componentKey, key2 = isClearGlass, key3 = sculptedGlyph) {
      value = if (isClearGlass && sculptedGlyph == null) cachedGlassAsset ?: appRepo.loadGlassIcon(app) else null
    }

  val colorFilter =
    remember(iconLook, accentColor, glassAsset) {
      when (iconLook) {
        IconLook.COLOR -> null
        IconLook.CLEAR_GLASS -> {
          val asset = glassAsset
          when {
            asset?.isMonochrome == true ->
              ColorFilter.tint(Color.White.copy(alpha = 0.94f), BlendMode.SrcIn)
            else -> {
              val m = ColorMatrix().apply { setToSaturation(0f) }
              val lift =
                ColorMatrix(
                  floatArrayOf(
                    1.05f, 0f, 0f, 0f, 92f,
                    0f, 1.05f, 0f, 0f, 92f,
                    0f, 0f, 1.05f, 0f, 92f,
                    0f, 0f, 0f, 1f, 0f,
                  )
                )
              m.timesAssign(lift)
              ColorFilter.colorMatrix(m)
            }
          }
        }
        IconLook.MONOCHROME_NOTHING -> {
          val matrix = ColorMatrix().apply { setToSaturation(0f) }
          ColorFilter.colorMatrix(matrix)
        }
        IconLook.TINTED -> {
          ColorFilter.tint(accentColor.copy(alpha = 0.72f), BlendMode.Modulate)
        }
      }
    }

  val shape = remember(iconShape) { iconShape.toComposeShape() }

  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .then(
            when {
              isClearGlass && backdrop != null ->
                Modifier.luciGlass(
                  backdrop = backdrop,
                  shape = shape,
                  finish = glassFinish,
                  role = GlassRole.ICON,
                )
              isClearGlass ->
                Modifier.clip(shape).background(
                  Brush.linearGradient(
                    listOf(Color(0x30122038), Color(0x1C08101E), Color(0x28101C30))
                  )
                )
              else -> Modifier.clip(shape)
            }
          ),
      contentAlignment = Alignment.Center,
    ) {
      if (isClearGlass && sculptedGlyph != null) {
        when (sculptedGlyph) {
          SculptedGlassGlyph.CameraLens -> {
            // Layered 3D glass camera lens matching iOS 26 Camera icon
            val lensOuter = (0.64f * glyphScale).coerceIn(0.56f, 0.76f)
            val lensInner = (0.34f * glyphScale).coerceIn(0.28f, 0.42f)
            Box(
              modifier =
                Modifier.size(size * lensOuter)
                  .clip(CircleShape)
                  .background(
                    Brush.radialGradient(
                      listOf(Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.16f))
                    )
                  )
                  .border(1.2.dp, Color.White.copy(alpha = 0.72f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier =
                  Modifier.size(size * lensInner)
                    .clip(CircleShape)
                    .background(
                      Brush.linearGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.38f)))
                    )
              )
            }
          }
          SculptedGlassGlyph.LiveCalendar -> {
            val weekday = remember { SimpleDateFormat("EEE", Locale.getDefault()).format(Date()) }
            val day = remember { SimpleDateFormat("d", Locale.getDefault()).format(Date()) }
            val textScale = glyphScale.coerceIn(0.86f, 1.15f)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(weekday, color = Color.White.copy(alpha = 0.78f), fontSize = (size.value * 0.19f * textScale).sp, fontWeight = FontWeight.SemiBold)
              Text(day, color = Color.White.copy(alpha = 0.96f), fontSize = (size.value * 0.36f * textScale).sp, fontWeight = FontWeight.Medium)
            }
          }
          is SculptedGlassGlyph.VectorIcon -> {
            val vectorFraction = (0.58f * glyphScale).coerceIn(0.48f, 0.70f)
            Icon(
              imageVector = sculptedGlyph.icon,
              contentDescription = app.label,
              tint = Color.White.copy(alpha = 0.93f),
              modifier = Modifier.size(size * vectorFraction),
            )
          }
        }
        if (backdrop == null) GlassIconOverlayBevel(shape)
      } else {
        val activeBmp = if (isClearGlass) glassAsset?.bitmap else bitmap
        if (activeBmp != null) {
          val extractedLayer = isClearGlass && (glassAsset?.isLayerExtracted == true)
          val imgScale = if (extractedLayer) glyphScale.coerceIn(0.86f, 1.14f) else 1f
          Image(
            bitmap = activeBmp,
            contentDescription = app.label,
            modifier =
              Modifier.fillMaxSize().graphicsLayer {
                scaleX = imgScale
                scaleY = imgScale
              },
            contentScale = ContentScale.Crop,
            alpha =
              when {
                !isClearGlass -> 1f
                glassAsset?.isMonochrome == true -> 0.95f
                extractedLayer -> 0.92f
                else -> 0.80f
              },
            colorFilter = colorFilter,
          )
          if (isClearGlass && backdrop == null) GlassIconOverlayBevel(shape)
        } else {
          Box(
            modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = app.label.take(1).uppercase(),
              color = Color.White,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
            )
          }
          if (isClearGlass && backdrop == null) GlassIconOverlayBevel(shape)
        }
      }
    }

    if (badgeCount > 0) {
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .offset(x = 3.dp, y = (-3).dp)
            .size(if (badgeCount > 9) 20.dp else 17.dp)
            .clip(CircleShape)
            .background(accentColor)
            .border(1.5.dp, Color(0xFF0A1424), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (badgeCount > 99) "99+" else badgeCount.toString(),
          color = Color(0xFF0A1424),
          fontSize = 9.sp,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    }

    if (app.isWorkProfile) {
      Box(
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .size(16.dp)
            .clip(CircleShape)
            .background(Color(0xFF0E1626))
            .border(1.dp, accentColor, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.WorkOutline, contentDescription = "Work", tint = accentColor, modifier = Modifier.size(10.dp))
      }
    }
  }
}

@Composable
private fun GlassIconOverlayBevel(shape: Shape) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.linearGradient(
            listOf(Color(0x20FFFFFF), Color.Transparent, Color(0x0DFFFFFF))
          )
        )
        .border(
          width = 0.85.dp,
          brush =
            Brush.linearGradient(
              listOf(
                Color.White.copy(alpha = 0.56f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.28f),
              )
            ),
          shape = shape,
        )
  )
}
