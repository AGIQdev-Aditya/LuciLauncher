package dev.luci.launcher.data

import android.app.ActivityOptions
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.LruCache
import android.view.View
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import dev.luci.launcher.model.AppCategory
import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.AppShortcutItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppRepository(context: Context) {
  private val appContext = context.applicationContext
  private val pm = appContext.packageManager
  private val launcherApps =
    appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
  private val userManager = appContext.getSystemService(Context.USER_SERVICE) as UserManager
  private val myUser = Process.myUserHandle()
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val iconCache = object : LruCache<String, ImageBitmap>(400) {}
  private val glassIconCache = object : LruCache<String, GlassIconAsset>(400) {}
  private val activityLookup = mutableMapOf<String, LauncherActivityInfo>()
  @Volatile private var arcticonsMap: Map<String, String>? = null
  @Volatile private var arcticonsPackageMap: Map<String, String>? = null

  data class GlassIconAsset(
    val bitmap: ImageBitmap,
    val isMonochrome: Boolean,
    val isLayerExtracted: Boolean,
  )

  private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
  val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

  private var callbackRegistered = false

  private val callback =
    object : LauncherApps.Callback() {
      override fun onPackageRemoved(packageName: String?, user: UserHandle?) = reload()

      override fun onPackageAdded(packageName: String?, user: UserHandle?) = reload()

      override fun onPackageChanged(packageName: String?, user: UserHandle?) = reload()

      override fun onPackagesAvailable(
        packageNames: Array<out String>?,
        user: UserHandle?,
        replacing: Boolean,
      ) = reload()

      override fun onPackagesUnavailable(
        packageNames: Array<out String>?,
        user: UserHandle?,
        replacing: Boolean,
      ) = reload()
    }

  fun start() {
    if (!callbackRegistered) {
      callbackRegistered = true
      runCatching { launcherApps.registerCallback(callback) }
    }
    reload()
  }

  fun stop() {
    if (callbackRegistered) {
      callbackRegistered = false
      runCatching { launcherApps.unregisterCallback(callback) }
    }
  }

  fun reload() {
    scope.launch {
      val collected = mutableListOf<AppEntry>()
      val newLookup = mutableMapOf<String, LauncherActivityInfo>()
      val selfPkg = appContext.packageName

      val profiles = runCatching { launcherApps.profiles }.getOrNull() ?: listOf(myUser)
      for (profile in profiles) {
        val serial = userManager.getSerialNumberForUser(profile)
        val isWork = profile != myUser
        val list = runCatching { launcherApps.getActivityList(null, profile) }.getOrNull().orEmpty()
        for (info in list) {
          val comp = info.componentName
          if (comp.packageName == selfPkg) continue
          val key = "${comp.flattenToString()}#$serial"
          val label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: comp.packageName
          val cat = classifyApp(info.applicationInfo, comp.packageName)
          newLookup[key] = info
          collected +=
            AppEntry(
              label = label,
              packageName = comp.packageName,
              activityName = comp.className,
              componentKey = key,
              componentName = comp,
              userHandle = profile,
              isWorkProfile = isWork,
              category = cat,
            )
        }
      }

      val sorted = collected.sortedBy { it.label.lowercase() }
      synchronized(activityLookup) {
        activityLookup.clear()
        activityLookup.putAll(newLookup)
      }
      _apps.value = sorted
      // Pre-warm icon pack index and top app icons in background so Drawer & Home have 0ms visual pop-in
      ensureArcticonsIndex()
      sorted.take(30).forEach { entry ->
        if (glassIconCache.get(entry.componentKey) == null) loadGlassIcon(entry)
        if (iconCache.get(entry.componentKey) == null) loadIcon(entry)
      }
    }
  }

  fun peekIcon(entry: AppEntry): ImageBitmap? = iconCache.get(entry.componentKey)

  fun peekGlassIcon(entry: AppEntry): GlassIconAsset? = glassIconCache.get(entry.componentKey)

  suspend fun loadIcon(entry: AppEntry): ImageBitmap? {
    iconCache.get(entry.componentKey)?.let { return it }
    return withContext(Dispatchers.IO) {
      val info = synchronized(activityLookup) { activityLookup[entry.componentKey] }
      val drawable =
        runCatching {
            info?.getBadgedIcon(0) ?: pm.getActivityIcon(entry.componentName)
          }
          .getOrNull() ?: return@withContext null
      val bmp = drawable.toBitmap(144, 144).asImageBitmap()
      iconCache.put(entry.componentKey, bmp)
      bmp
    }
  }

  suspend fun loadGlassIcon(entry: AppEntry): GlassIconAsset? {
    glassIconCache.get(entry.componentKey)?.let { return it }
    return withContext(Dispatchers.IO) {
      val info = synchronized(activityLookup) { activityLookup[entry.componentKey] }
      val rawDrawable =
        runCatching {
            info?.getIcon(0) ?: pm.getActivityIcon(entry.componentName)
          }
          .getOrNull() ?: return@withContext null

      val asset =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && rawDrawable is AdaptiveIconDrawable) {
          val mono =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) rawDrawable.monochrome
            else null
          if (mono != null) {
            GlassIconAsset(
              bitmap = normalizeGlassGlyph(mono.toBitmap(144, 144, Bitmap.Config.ARGB_8888)).asImageBitmap(),
              isMonochrome = true,
              isLayerExtracted = true,
            )
          } else {
            val fg = rawDrawable.foreground
            val fgBmp = fg?.toBitmap(144, 144, Bitmap.Config.ARGB_8888)
            val cornersOpaque = fgBmp != null && hasUniformCornerPlate(fgBmp)
            val packBmp =
              if (cornersOpaque || fgBmp == null) loadFromInstalledMonochromePack(entry) else null
            if (packBmp != null) {
              GlassIconAsset(
                bitmap = normalizeGlassGlyph(packBmp).asImageBitmap(),
                isMonochrome = true,
                isLayerExtracted = true,
              )
            } else if (fgBmp != null) {
              val cleaned = normalizeGlassGlyph(stripUniformCornerPlate(fgBmp))
              GlassIconAsset(
                bitmap = cleaned.asImageBitmap(),
                isMonochrome = false,
                isLayerExtracted = true,
              )
            } else {
              val rawBmp = rawDrawable.toBitmap(144, 144, Bitmap.Config.ARGB_8888)
              val cleaned = stripUniformCornerPlate(rawBmp)
              GlassIconAsset(
                bitmap = cleaned.asImageBitmap(),
                isMonochrome = false,
                isLayerExtracted = false,
              )
            }
          }
        } else {
          val packBmp = loadFromInstalledMonochromePack(entry)
          if (packBmp != null) {
            GlassIconAsset(
              bitmap = normalizeGlassGlyph(packBmp).asImageBitmap(),
              isMonochrome = true,
              isLayerExtracted = true,
            )
          } else {
            val rawBmp = rawDrawable.toBitmap(144, 144, Bitmap.Config.ARGB_8888)
            val cleaned = stripUniformCornerPlate(rawBmp)
            GlassIconAsset(
              bitmap = cleaned.asImageBitmap(),
              isMonochrome = false,
              isLayerExtracted = false,
            )
          }
        }
      glassIconCache.put(entry.componentKey, asset)
      asset
    }
  }

  private fun ensureArcticonsIndex() {
    if (arcticonsMap != null) return
    synchronized(this) {
      if (arcticonsMap != null) return
      val byComp = HashMap<String, String>(2048)
      val byPkg = HashMap<String, String>(1500)
      runCatching {
        val packPkg = "com.donnnno.arcticons.you"
        val res = pm.getResourcesForApplication(packPkg)
        val xmlId = res.getIdentifier("appfilter", "xml", packPkg)
        val parser: XmlPullParser? =
          when {
            xmlId != 0 -> res.getXml(xmlId)
            else ->
              runCatching {
                  res.assets.open("appfilter.xml").use { stream ->
                    XmlPullParserFactory.newInstance().newPullParser().apply {
                      setInput(stream, "UTF-8")
                    }
                  }
                }
                .getOrNull()
          }
        if (parser != null) {
          var event = parser.eventType
          while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
              val comp = parser.getAttributeValue(null, "component")
              val drawableName = parser.getAttributeValue(null, "drawable")
              if (!comp.isNullOrBlank() && !drawableName.isNullOrBlank()) {
                val inner = comp.removePrefix("ComponentInfo{").removeSuffix("}")
                byComp[inner] = drawableName
                val pkg = inner.substringBefore('/')
                if (pkg.isNotBlank() && !byPkg.containsKey(pkg)) {
                  byPkg[pkg] = drawableName
                }
              }
            }
            event = parser.next()
          }
        }
      }
      arcticonsMap = byComp
      arcticonsPackageMap = byPkg
    }
  }

  private fun loadFromInstalledMonochromePack(entry: AppEntry): Bitmap? {
    ensureArcticonsIndex()
    val packPkg = "com.donnnno.arcticons.you"
    val res = runCatching { pm.getResourcesForApplication(packPkg) }.getOrNull() ?: return null
    val fullComp = "${entry.packageName}/${entry.activityName}"
    val shortComp =
      if (entry.activityName.startsWith(entry.packageName)) {
        "${entry.packageName}/${entry.activityName.removePrefix(entry.packageName)}"
      } else {
        fullComp
      }
    val drawableName =
      arcticonsMap?.get(fullComp)
        ?: arcticonsMap?.get(shortComp)
        ?: arcticonsPackageMap?.get(entry.packageName)
        ?: return null
    val resId = res.getIdentifier(drawableName, "drawable", packPkg)
    if (resId == 0) return null
    val d = runCatching { res.getDrawable(resId, null) }.getOrNull() ?: return null
    val glyphDrawable =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && d is AdaptiveIconDrawable) {
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) d.monochrome else null)
          ?: d.foreground
          ?: d
      } else {
        d
      }
    return glyphDrawable.toBitmap(144, 144, Bitmap.Config.ARGB_8888)
  }

  private fun hasUniformCornerPlate(source: Bitmap): Boolean {
    val w = source.width
    val h = source.height
    if (w < 64 || h < 64) return false
    val inset = (w * 0.19f).toInt().coerceIn(8, w / 3)
    val corners =
      listOf(
        source.getPixel(inset, inset),
        source.getPixel(w - 1 - inset, inset),
        source.getPixel(inset, h - 1 - inset),
        source.getPixel(w - 1 - inset, h - 1 - inset),
      )
    if (corners.any { AndroidColor.alpha(it) < 230 }) return false
    val baseR = corners.sumOf { AndroidColor.red(it) } / 4
    val baseG = corners.sumOf { AndroidColor.green(it) } / 4
    val baseB = corners.sumOf { AndroidColor.blue(it) } / 4
    return corners.all { c ->
      kotlin.math.abs(AndroidColor.red(c) - baseR) <= 28 &&
        kotlin.math.abs(AndroidColor.green(c) - baseG) <= 28 &&
        kotlin.math.abs(AndroidColor.blue(c) - baseB) <= 28
    }
  }

  /**
   * Some OEM/third-party foregrounds bake a solid white or colored plate inside the foreground drawable.
   * Key out that uniform plate and lift remaining glyph details cleanly into luminous white/silver.
   */
  private fun stripUniformCornerPlate(source: Bitmap): Bitmap {
    val w = source.width
    val h = source.height
    if (w < 64 || h < 64) return source
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)

    val inset = (w * 0.19f).toInt().coerceIn(8, w / 3)
    val corners =
      listOf(
        pixels[inset * w + inset],
        pixels[inset * w + (w - 1 - inset)],
        pixels[(h - 1 - inset) * w + inset],
        pixels[(h - 1 - inset) * w + (w - 1 - inset)],
      )
    if (corners.any { AndroidColor.alpha(it) < 230 }) return source

    val baseR = corners.sumOf { AndroidColor.red(it) } / 4
    val baseG = corners.sumOf { AndroidColor.green(it) } / 4
    val baseB = corners.sumOf { AndroidColor.blue(it) } / 4
    val uniform =
      corners.all { c ->
        kotlin.math.abs(AndroidColor.red(c) - baseR) <= 28 &&
          kotlin.math.abs(AndroidColor.green(c) - baseG) <= 28 &&
          kotlin.math.abs(AndroidColor.blue(c) - baseB) <= 28
      }
    if (!uniform) return source

    for (i in pixels.indices) {
      val px = pixels[i]
      val a = AndroidColor.alpha(px)
      if (a == 0) continue
      val r = AndroidColor.red(px)
      val g = AndroidColor.green(px)
      val b = AndroidColor.blue(px)
      val dr = r - baseR
      val dg = g - baseG
      val db = b - baseB
      val dist = kotlin.math.sqrt((dr * dr + dg * dg + db * db).toFloat())
      val keepRatio = ((dist - 20f) / 30f).coerceIn(0f, 1f)
      val outAlpha = (a * keepRatio).toInt()
      if (outAlpha <= 4) {
        pixels[i] = 0
      } else {
        pixels[i] = AndroidColor.argb(outAlpha, 248, 250, 255)
      }
    }

    return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
      setPixels(pixels, 0, w, 0, 0, w, h)
    }
  }

  /**
   * Trims excess transparent margin baked into adaptive foregrounds / Arcticons packs so
   * glyphs fill ~68% consistently inside Clear Glass tiles instead of looking tiny.
   */
  private fun normalizeGlassGlyph(source: Bitmap, targetFillFraction: Float = 0.68f): Bitmap {
    val w = source.width
    val h = source.height
    if (w < 32 || h < 32) return source
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)
    var minX = w
    var minY = h
    var maxX = -1
    var maxY = -1
    for (y in 0 until h) {
      val rowOffset = y * w
      for (x in 0 until w) {
        if (AndroidColor.alpha(pixels[rowOffset + x]) > 20) {
          if (x < minX) minX = x
          if (x > maxX) maxX = x
          if (y < minY) minY = y
          if (y > maxY) maxY = y
        }
      }
    }
    if (maxX < minX || maxY < minY) return source
    val boxW = maxX - minX + 1
    val boxH = maxY - minY + 1
    val span = maxOf(boxW, boxH)
    val dim = minOf(w, h)
    if (span >= (dim * 0.66f).toInt()) return source

    val targetSpan = (dim * targetFillFraction).coerceAtLeast(1f)
    val scale = targetSpan / span.toFloat()
    val dstW = boxW * scale
    val dstH = boxH * scale
    val left = (w - dstW) * 0.5f
    val top = (h - dstH) * 0.5f

    return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { out ->
      val canvas = Canvas(out)
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      val srcRect = Rect(minX, minY, maxX + 1, maxY + 1)
      val dstRect = android.graphics.RectF(left, top, left + dstW, top + dstH)
      canvas.drawBitmap(source, srcRect, dstRect, paint)
    }
  }

  suspend fun queryShortcuts(packageName: String, userHandle: UserHandle): List<AppShortcutItem> =
    withContext(Dispatchers.IO) {
      if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
      val query =
        LauncherApps.ShortcutQuery().apply {
          setPackage(packageName)
          setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
              LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
              LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
          )
        }
      runCatching {
          launcherApps.getShortcuts(query, userHandle)?.take(4)?.map { s ->
            AppShortcutItem(
              id = s.id,
              packageName = s.`package`,
              shortLabel = s.shortLabel?.toString() ?: s.longLabel?.toString() ?: "Shortcut",
              longLabel = s.longLabel?.toString(),
              userHandle = userHandle,
            )
          }
        }
        .getOrNull()
        .orEmpty()
    }

  fun launchApp(entry: AppEntry, view: View?, bounds: Rect?, animateSpring: Boolean): Boolean {
    val opts: Bundle? =
      if (animateSpring && view != null && bounds != null && !bounds.isEmpty) {
        ActivityOptions.makeScaleUpAnimation(
            view,
            bounds.left,
            bounds.top,
            bounds.width(),
            bounds.height(),
          )
          .toBundle()
      } else {
        null
      }
    return runCatching {
        launcherApps.startMainActivity(entry.componentName, entry.userHandle, bounds, opts)
        true
      }
      .getOrElse {
        runCatching {
            val intent =
              Intent.makeMainActivity(entry.componentName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent, opts)
            true
          }
          .getOrDefault(false)
      }
  }

  fun launchShortcut(shortcut: AppShortcutItem): Boolean =
    runCatching {
        launcherApps.startShortcut(
          shortcut.packageName,
          shortcut.id,
          null,
          null,
          shortcut.userHandle,
        )
        true
      }
      .getOrDefault(false)

  fun openAppInfo(entry: AppEntry) {
    runCatching {
      launcherApps.startAppDetailsActivity(entry.componentName, entry.userHandle, null, null)
    }
  }

  fun requestUninstall(entry: AppEntry) {
    runCatching {
      val intent =
        Intent(Intent.ACTION_DELETE, Uri.parse("package:${entry.packageName}"))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      appContext.startActivity(intent)
    }
  }

  fun resolveDefaultDockEntry(slot: Int, allApps: List<AppEntry>): AppEntry? {
    val intent =
      when (slot) {
        0 -> Intent(Intent.ACTION_DIAL)
        1 -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
        2 -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
        3 -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)
        else -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
      }
    val resolved = pm.resolveActivity(intent, 0)?.activityInfo
    if (resolved != null) {
      allApps.firstOrNull {
        it.packageName == resolved.packageName && it.activityName == resolved.name
      }?.let { return it }
      allApps.firstOrNull { it.packageName == resolved.packageName }?.let { return it }
    }
    return when (slot) {
      0 -> allApps.firstOrNull { it.label.equals("Phone", true) || it.packageName.contains("dialer") }
      3 -> allApps.firstOrNull { it.label.equals("Albums", true) || it.label.equals("Gallery", true) || it.label.equals("Photos", true) }
      4 -> allApps.firstOrNull { it.label.equals("Camera", true) || it.packageName.contains("camera") }
      else -> null
    }
  }

  fun launchFallbackDockIntent(slot: Int): Boolean {
    val intent =
      when (slot) {
        0 -> Intent(Intent.ACTION_DIAL)
        1 -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
        2 -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
        3 -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)
        else -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
      }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        appContext.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun launchSystemAction(actionId: String): Boolean {
    if (actionId == "gamecube") {
      val gc = Intent().setClassName("com.vivo.gamecube", "com.vivo.gamecube.GameCubeMainActivity")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (runCatching { appContext.startActivity(gc); true }.getOrDefault(false)) return true
      val addGame = Intent().setClassName("com.vivo.gamecube", "com.vivo.gamecube.GameCubeSettings\$AddGameActivity")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (runCatching { appContext.startActivity(addGame); true }.getOrDefault(false)) return true
    }
    if (actionId == "notif_access") {
      val ni = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      return runCatching { appContext.startActivity(ni); true }.getOrDefault(false)
    }
    if (actionId == "usage_access") {
      val ui = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      return runCatching { appContext.startActivity(ui); true }.getOrDefault(false)
    }
    if (actionId == "accessibility") {
      val ai = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      return runCatching { appContext.startActivity(ai); true }.getOrDefault(false)
    }
    if (actionId == "doodle_wallpaper") {
      val doodleIntent =
        pm.getLaunchIntentForPackage("xyz.zedler.patrick.doodle")?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (doodleIntent != null && runCatching { appContext.startActivity(doodleIntent); true }.getOrDefault(false)) {
        return true
      }
      val livePicker = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (runCatching { appContext.startActivity(livePicker); true }.getOrDefault(false)) return true
      val wallPicker = Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      return runCatching { appContext.startActivity(wallPicker); true }.getOrDefault(false)
    }
    if (actionId == "live_wallpaper") {
      val livePicker = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (runCatching { appContext.startActivity(livePicker); true }.getOrDefault(false)) return true
    }
    if (actionId == "recents") {
      return dev.luci.launcher.service.LuciAccessibilityService.openRecents()
    }
    if (actionId == "lock") {
      return dev.luci.launcher.service.LuciAccessibilityService.lockScreen()
    }
    val intent =
      when (actionId) {
        "alarms" -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
        "wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
        "bt" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
        "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
        "sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
        "battery" -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
        "calendar" -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
        "calc" -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
        "default_home" -> Intent(Settings.ACTION_HOME_SETTINGS)
        "wallpaper" -> Intent(Intent.ACTION_SET_WALLPAPER)
        else -> return false
      }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        appContext.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun expandStatusBarShade() = expandNotificationPanel()

  fun expandNotificationPanel(): Boolean {
    if (dev.luci.launcher.service.LuciAccessibilityService.openNotifications()) return true
    val reflected =
      runCatching {
          @Suppress("WrongConstant")
          val service = appContext.getSystemService("statusbar")
          val statusBarManager = Class.forName("android.app.StatusBarManager")
          val method = statusBarManager.getMethod("expandNotificationsPanel")
          method.invoke(service)
          true
        }
        .onFailure { err ->
          android.util.Log.w("LuciShade", "expandNotificationsPanel failed: ${err.cause ?: err}")
        }
        .getOrDefault(false)
    return reflected
  }

  fun expandControlPanel(): Boolean {
    if (dev.luci.launcher.service.LuciAccessibilityService.openQuickSettings()) return true
    val reflected =
      runCatching {
          @Suppress("WrongConstant")
          val service = appContext.getSystemService("statusbar")
          val statusBarManager = Class.forName("android.app.StatusBarManager")
          runCatching {
              statusBarManager.getMethod("expandSettingsPanel").invoke(service)
            }
            .recoverCatching {
              statusBarManager.getMethod("expandSettingsPanel", String::class.java).invoke(service, null)
            }
            .getOrThrow()
          true
        }
        .onFailure { err ->
          android.util.Log.w("LuciShade", "expandSettingsPanel failed: ${err.cause ?: err}")
        }
        .getOrDefault(false)
    return reflected
  }

  private fun classifyApp(info: ApplicationInfo, pkg: String): AppCategory {
    val p = pkg.lowercase()
    // Keep camera, gallery/albums, and hardware benchmarks out of Games/Media folders.
    if (listOf("camera", "gallery", "album", "photos", "antutu", "benchmark", "cpuz", "geekbench").any { p.contains(it) }) {
      return AppCategory.UTILITIES
    }
    if (listOf("game", "epic", "roblox", "minecraft", "pubg", "bgmi", "codm", "activision", "chess", "supercell", "unity")
        .any { p.contains(it) }
    ) {
      return AppCategory.GAMES
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      when (info.category) {
        ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
        ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.COMMUNICATION
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
        ApplicationInfo.CATEGORY_AUDIO,
        ApplicationInfo.CATEGORY_VIDEO -> return AppCategory.MEDIA
      }
    }
    return when {
      listOf("whatsapp", "telegram", "discord", "instagram", "snapchat", "dialer", "messaging", "contacts", "mail", "gmail", "x.android", "twitter")
        .any { p.contains(it) } -> AppCategory.COMMUNICATION
      listOf("docs", "sheets", "drive", "notion", "obsidian", "calendar", "notes", "office", "pdf", "chatgpt", "openai", "claude", "gemini", "perplexity", "github", "termux", "code")
        .any { p.contains(it) } -> AppCategory.PRODUCTIVITY
      listOf("youtube", "spotify", "music", "vlc", "netflix", "prime", "hotstar", "jiosaavn", "mxtech")
        .any { p.contains(it) } -> AppCategory.MEDIA
      else -> AppCategory.UTILITIES
    }
  }

  companion object {
    /** Builds curated, non-random starter folders from installed apps (AI/Study, Comms, Games). */
    fun buildSuggestedFolders(apps: List<AppEntry>): Map<String, List<String>> {
      fun scoreStudy(app: AppEntry): Int {
        val p = app.packageName.lowercase()
        val l = app.label.lowercase()
        return when {
          listOf("openai", "chatgpt", "gemini", "claude", "perplexity", "antigravity").any { p.contains(it) || l.contains(it) } -> 0
          listOf("docs", "sheets", "drive", "notion", "obsidian", "github", "termux", "classroom", "nxtwave", "ccbp").any { p.contains(it) || l.contains(it) } -> 1
          app.category == AppCategory.PRODUCTIVITY -> 2
          else -> 99
        }
      }

      fun scoreSocial(app: AppEntry): Int {
        val p = app.packageName.lowercase()
        val l = app.label.lowercase()
        return when {
          listOf("whatsapp", "telegram", "discord", "instagram", "twitter", "x.android", "snapchat").any { p.contains(it) || l.contains(it) } -> 0
          listOf("dialer", "messaging", "mms", "contacts", "gmail", "mail", "meet").any { p.contains(it) || l == "phone" || l == "messages" } -> 1
          app.category == AppCategory.COMMUNICATION -> 2
          else -> 99
        }
      }

      fun scorePlay(app: AppEntry): Int {
        val p = app.packageName.lowercase()
        val l = app.label.lowercase()
        if (listOf("camera", "gallery", "album", "photos", "antutu", "benchmark", "settings", "compass").any { p.contains(it) || l.contains(it) }) {
          return 99
        }
        return when {
          app.category == AppCategory.GAMES || listOf("codm", "activision", "pubg", "bgmi", "chess", "roblox", "minecraft", "gamecenter").any { p.contains(it) } -> 0
          listOf("youtube", "spotify", "music", "netflix", "hotstar", "jiosaavn").any { p.contains(it) } -> 1
          app.category == AppCategory.MEDIA -> 2
          else -> 99
        }
      }

      val study = apps.filter { scoreStudy(it) < 99 }.sortedBy(::scoreStudy).map { it.componentKey }.take(6)
      val social = apps.filter { scoreSocial(it) < 99 }.sortedBy(::scoreSocial).map { it.componentKey }.take(6)
      val play = apps.filter { scorePlay(it) < 99 }.sortedBy(::scorePlay).map { it.componentKey }.take(6)
      return mapOf("study" to study, "social" to social, "media" to play)
    }
  }
}
