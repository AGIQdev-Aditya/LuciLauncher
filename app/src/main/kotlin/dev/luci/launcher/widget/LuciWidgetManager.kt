package dev.luci.launcher.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.SizeF
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import dev.chrisbanes.haze.HazeState
import dev.luci.launcher.model.GlassFinish
import dev.luci.launcher.model.HostedWidgetMeta
import dev.luci.launcher.ui.components.GlassRole
import dev.luci.launcher.ui.components.luciGlass
import dev.luci.launcher.ui.components.rememberGlassRimBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LuciWidgetManager(context: Context) {
  private val appContext = context.applicationContext
  val manager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
  val host: AppWidgetHost = AppWidgetHost(appContext, HOST_ID)
  private var listening = false

  fun startListening() {
    if (listening) return
    listening = true
    runCatching { host.startListening() }
  }

  fun stopListening() {
    if (!listening) return
    listening = false
    runCatching { host.stopListening() }
  }

  fun allocateId(): Int = host.allocateAppWidgetId()

  fun deleteId(widgetId: Int) {
    runCatching { host.deleteAppWidgetId(widgetId) }
  }

  fun tryBind(widgetId: Int, provider: ComponentName): Boolean =
    runCatching { manager.bindAppWidgetIdIfAllowed(widgetId, provider) }.getOrDefault(false)

  fun buildBindIntent(widgetId: Int, info: AppWidgetProviderInfo): Intent =
    Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
    }

  fun getInfo(widgetId: Int): AppWidgetProviderInfo? =
    runCatching { manager.getAppWidgetInfo(widgetId) }.getOrNull()

  fun getInstalledProviders(): List<AppWidgetProviderInfo> =
    runCatching { manager.installedProviders }.getOrDefault(emptyList())

  fun createView(context: Context, widgetId: Int, heightDp: Int): AppWidgetHostView? {
    val info = getInfo(widgetId) ?: return null
    val view = host.createView(context, widgetId, info)
    view.setAppWidget(widgetId, info)
    val options =
      Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 420)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
      }
    runCatching {
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        view.updateAppWidgetSize(options, listOf(SizeF(320f, heightDp.toFloat())))
      } else {
        @Suppress("DEPRECATION")
        view.updateAppWidgetSize(options, 280, heightDp, 400, heightDp)
      }
    }
    return view
  }

  companion object {
    private const val HOST_ID = 0x4C554349 // "LUCI"
  }
}

@Composable
fun HostedAndroidWidgetCard(
  meta: HostedWidgetMeta,
  widgetManager: LuciWidgetManager,
  accentColor: Color,
  hazeState: HazeState,
  glassFinish: GlassFinish = GlassFinish.CRYSTAL,
  editMode: Boolean,
  onResize: (Int) -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val info = remember(meta.appWidgetId) { widgetManager.getInfo(meta.appWidgetId) }
  val widgetShape = RoundedCornerShape(26.dp)
  val rimBrush = rememberGlassRimBrush(glassFinish)

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .luciGlass(
          hazeState = hazeState,
          shape = widgetShape,
          finish = glassFinish,
          role = GlassRole.CARD,
        )
        .then(
          if (editMode) Modifier.border(1.4.dp, accentColor, widgetShape)
          else Modifier.border(0.75.dp, rimBrush, widgetShape)
        )
        .padding(8.dp)
  ) {
    if (editMode) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          meta.label,
          Modifier.weight(1f),
          color = Color.White,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = { onResize(-35) }, modifier = Modifier.size(30.dp)) {
          Icon(Icons.Rounded.ExpandLess, "Shorter", tint = Color.White)
        }
        IconButton(onClick = { onResize(35) }, modifier = Modifier.size(30.dp)) {
          Icon(Icons.Rounded.ExpandMore, "Taller", tint = Color.White)
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
          Icon(Icons.Rounded.DeleteOutline, "Remove widget", tint = Color(0xFFFF7B72))
        }
      }
    }

    if (info != null) {
      AndroidView(
        factory = { ctx ->
          widgetManager.createView(ctx, meta.appWidgetId, meta.heightDp)
            ?: android.widget.FrameLayout(ctx)
        },
        update = { view ->
          if (view is AppWidgetHostView) {
            runCatching {
              val opts = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, meta.heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, meta.heightDp)
              }
              view.updateAppWidgetOptions(opts)
            }
          }
        },
        modifier = Modifier.fillMaxWidth().height(meta.heightDp.dp),
      )
    } else {
      Box(
        modifier = Modifier.fillMaxWidth().height(90.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text("Widget unavailable (${meta.label})", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
  widgetManager: LuciWidgetManager,
  accentColor: Color,
  onPickProvider: (AppWidgetProviderInfo, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val pm = context.packageManager
  var query by remember { mutableStateOf("") }

  data class ProviderUi(
    val info: AppWidgetProviderInfo,
    val appName: String,
    val widgetLabel: String,
    val sizeText: String,
  )

  val providers by
    produceState<List<ProviderUi>>(emptyList()) {
      value =
        withContext(Dispatchers.IO) {
          widgetManager.getInstalledProviders().map { info ->
            val pkgName = info.provider.packageName
            val appName =
              runCatching {
                  pm.getApplicationLabel(pm.getApplicationInfo(pkgName, 0)).toString()
                }
                .getOrDefault(pkgName)
            val wLabel = runCatching { info.loadLabel(pm) }.getOrNull().orEmpty().ifBlank { appName }
            ProviderUi(info, appName, wLabel, "${info.minWidth}×${info.minHeight}dp")
          }.sortedBy { it.appName.lowercase() }
        }
    }

  val filtered =
    remember(providers, query) {
      val q = query.trim().lowercase()
      if (q.isEmpty()) providers
      else providers.filter { it.appName.lowercase().contains(q) || it.widgetLabel.lowercase().contains(q) }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0C1524),
    contentColor = Color.White,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Widgets, null, tint = accentColor)
        Spacer(Modifier.width(10.dp))
        Text("Add Android Widget", Modifier.weight(1f), fontSize = 21.sp, fontWeight = FontWeight.Bold)
        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        singleLine = true,
        shape = CircleShape,
        placeholder = { Text("Search Clock, Spotify, Calendar, Battery…", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp) },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = accentColor,
            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
          ),
      )

      LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(filtered, key = { it.info.provider.flattenToString() }) { item ->
          val previewBmp by
            produceState<ImageBitmap?>(null, item.info.provider) {
              value =
                withContext(Dispatchers.IO) {
                  runCatching {
                      val d: Drawable? =
                        item.info.loadPreviewImage(context, 0) ?: item.info.loadIcon(context, 0)
                      d?.toBitmap()?.asImageBitmap()
                    }
                    .getOrNull()
                }
            }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .clickable {
                  onPickProvider(item.info, item.widgetLabel)
                  onDismiss()
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (previewBmp != null) {
              Image(
                bitmap = previewBmp!!,
                contentDescription = item.widgetLabel,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
              )
            } else {
              Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.Widgets, null, tint = accentColor)
              }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
              Text(item.widgetLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text("${item.appName} · ${item.sizeText}", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            Icon(Icons.Rounded.Add, null, tint = accentColor)
          }
        }
      }
    }
  }
}
