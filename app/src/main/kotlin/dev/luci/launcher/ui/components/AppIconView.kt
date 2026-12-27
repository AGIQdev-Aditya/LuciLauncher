package dev.luci.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.luci.launcher.data.AppRepository
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.IconLook
import dev.luci.launcher.model.IconShapeStyle

fun IconShapeStyle.toComposeShape(): Shape =
  when (this) {
    IconShapeStyle.SQUIRCLE -> RoundedCornerShape(30)
    IconShapeStyle.IOS_ROUNDED -> RoundedCornerShape(23)
    IconShapeStyle.CIRCLE -> CircleShape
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
  modifier: Modifier = Modifier,
) {
  val isClearGlass = iconLook == IconLook.CLEAR_GLASS
  val bitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = app.componentKey, key2 = isClearGlass) {
      value = if (!isClearGlass) appRepo.loadIcon(app) else null
    }
  val glassAsset by
    produceState<AppRepository.GlassIconAsset?>(initialValue = null, key1 = app.componentKey, key2 = isClearGlass) {
      value = if (isClearGlass) appRepo.loadGlassIcon(app) else null
    }

  val colorFilter =
    remember(iconLook, accentColor, glassAsset) {
      when (iconLook) {
        IconLook.COLOR -> null
        IconLook.CLEAR_GLASS -> {
          val asset = glassAsset
          when {
            asset?.isMonochrome == true ->
              ColorFilter.tint(Color.White.copy(alpha = 0.96f), BlendMode.SrcIn)
            else -> {
              // Embossed bright frosted silver-white lift for foreground-extracted icons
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
          .clip(shape)
          .then(
            if (isClearGlass) {
              // Crisp translucent iOS 26 Clear Glass tile — clear see-through body, never cloudy gray
              Modifier.background(
                Brush.linearGradient(
                  listOf(Color(0x22FFFFFF), Color(0x0BFFFFFF), Color(0x16FFFFFF))
                )
              )
            } else {
              Modifier
            }
          ),
      contentAlignment = Alignment.Center,
    ) {
      val activeBmp = if (isClearGlass) glassAsset?.bitmap else bitmap
      if (activeBmp != null) {
        val extractedLayer = isClearGlass && (glassAsset?.isLayerExtracted == true)
        Image(
          bitmap = activeBmp,
          contentDescription = app.label,
          modifier =
            if (extractedLayer) Modifier.fillMaxSize().padding(size * 0.05f)
            else Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
          alpha =
            when {
              !isClearGlass -> 1f
              glassAsset?.isMonochrome == true -> 0.96f
              extractedLayer -> 0.92f
              else -> 0.80f
            },
          colorFilter = colorFilter,
        )
        if (isClearGlass) {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.linearGradient(
                    listOf(Color(0x16FFFFFF), Color.Transparent, Color(0x0CFFFFFF))
                  )
                )
                .border(
                  width = 1.dp,
                  brush =
                    Brush.linearGradient(
                      listOf(
                        Color.White.copy(alpha = 0.74f),
                        Color.White.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.40f),
                      )
                    ),
                  shape = shape,
                )
          )
        }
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
            .padding(2.dp)
            .size(16.dp)
            .clip(CircleShape)
            .background(accentColor),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.WorkOutline,
          contentDescription = "Work profile",
          tint = Color(0xFF0A1424),
          modifier = Modifier.size(10.dp),
        )
      }
    }
  }
}
