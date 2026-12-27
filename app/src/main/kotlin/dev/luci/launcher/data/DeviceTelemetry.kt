package dev.luci.launcher.data

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.provider.CalendarContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import dev.luci.launcher.model.DeviceVitals
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeviceTelemetry(context: Context) {
  private val appContext = context.applicationContext
  private val batteryManager =
    appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
  private val cameraManager =
    appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
  private val connectivityManager =
    appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
  private var torchCameraId: String? = null
  private var registered = false
  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  @Volatile private var lastCalendarCheckMs: Long = 0L
  @Volatile private var cachedCalendarEvent: Pair<String?, String?> = null to null

  private val _vitals = MutableStateFlow(DeviceVitals())
  val vitals: StateFlow<DeviceVitals> = _vitals.asStateFlow()

  private val torchCallback =
    object : CameraManager.TorchCallback() {
      override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
        if (cameraId == torchCameraId) {
          _vitals.update { it.copy(isTorchOn = enabled) }
        }
      }
    }

  private val batteryReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        intent ?: return
        readBatteryIntent(intent)
        refreshLiveExtras()
      }
    }

  fun start() {
    if (registered) return
    registered = true
    torchCameraId = findTorchCameraId()
    runCatching { cameraManager?.registerTorchCallback(torchCallback, null) }
    val sticky =
      runCatching {
          appContext.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }
        .getOrNull()
    if (sticky != null) readBatteryIntent(sticky)
    refreshLiveExtras()
  }

  fun stop() {
    if (!registered) return
    registered = false
    runCatching { appContext.unregisterReceiver(batteryReceiver) }
    runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
  }

  fun toggleTorch(): Boolean {
    val camId = torchCameraId ?: findTorchCameraId()?.also { torchCameraId = it } ?: return false
    val next = !_vitals.value.isTorchOn
    return runCatching {
        cameraManager?.setTorchMode(camId, next)
        _vitals.update { it.copy(isTorchOn = next) }
        true
      }
      .getOrDefault(false)
  }

  fun refreshLiveExtras() {
    ioScope.launch {
      val net = readNetworkLabel()
      val now = System.currentTimeMillis()
      val calendarPair =
        if (now - lastCalendarCheckMs >= 30_000L) {
          lastCalendarCheckMs = now
          readNextCalendarEvent().also { cachedCalendarEvent = it }
        } else {
          cachedCalendarEvent
        }
      val (eventTitle, eventTime) = calendarPair
      val (ddcCount, ddcLabel) = readVivoDdcGames()
      val gameMode = readIsGameMode()
      val rawCurrentUa =
        runCatching {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
          }
          .getOrDefault(0)
      // Android reports microamps (often negative on discharge or vice-versa per OEM kernel).
      val currentMa = if (abs(rawCurrentUa) > 10_000) rawCurrentUa / 1000 else rawCurrentUa
      val curVitals = _vitals.value
      val volts = (curVitals.voltageMv / 1000f).coerceAtLeast(3.0f)
      val watts = (abs(currentMa) / 1000f) * volts
      val signedMa =
        if (!curVitals.isCharging && currentMa > 0) -currentMa else currentMa
      val bypassActive = curVitals.isPluggedIn && !curVitals.isCharging && gameMode

      _vitals.update {
        it.copy(
          wifiLabel = net,
          currentMa = signedMa,
          watts = watts,
          isGameMode = gameMode,
          isBypassLikely = bypassActive,
          ddcGameCount = ddcCount,
          ddcGameLabel = ddcLabel,
          nextEventTitle = eventTitle,
          nextEventTimeLabel = eventTime,
        )
      }
    }
  }

  private fun readBatteryIntent(intent: Intent) {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
    val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
    val maxCurrentUa = intent.getIntExtra("max_charging_current", 0)
    val maxCurrentMa = if (abs(maxCurrentUa) > 10_000) maxCurrentUa / 1000 else maxCurrentUa

    val pct =
      if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else _vitals.value.batteryPercent
    val isPlugged = plugged > 0
    val charging =
      status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    val gameMode = readIsGameMode()
    val bypassActive =
      isPlugged &&
        (status == BatteryManager.BATTERY_STATUS_DISCHARGING ||
          status == BatteryManager.BATTERY_STATUS_NOT_CHARGING) &&
        gameMode
    val pluggedLabel =
      when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> "AC Power"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB Power"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
        else -> "Battery"
      }
    val statusLabel =
      when {
        bypassActive -> "Bypass Active (Direct-Drive)"
        status == BatteryManager.BATTERY_STATUS_FULL -> "Full"
        charging -> "Charging"
        isPlugged -> "$pluggedLabel · Not Charging"
        else -> "Discharging"
      }

    _vitals.update {
      it.copy(
        batteryPercent = pct,
        isCharging = charging,
        isPluggedIn = isPlugged,
        isGameMode = gameMode,
        isBypassLikely = bypassActive,
        chargeStatusLabel = statusLabel,
        maxChargingCurrentMa = maxCurrentMa,
        voltageMv = voltageMv,
        batteryTempC = tempTenths / 10f,
        pluggedSource = pluggedLabel,
      )
    }
  }

  private fun readIsGameMode(): Boolean =
    runCatching { Settings.System.getInt(appContext.contentResolver, "is_game_mode", 0) == 1 }
      .getOrDefault(false)

  private fun readVivoDdcGames(): Pair<Int, String?> =
    runCatching {
        val raw = Settings.System.getString(appContext.contentResolver, "pem_ddc_open_game_list")
        val pkgs = raw?.split(':')?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
        if (pkgs.isEmpty()) return 0 to null
        val pm = appContext.packageManager
        val firstLabel =
          runCatching {
              pm.getApplicationLabel(pm.getApplicationInfo(pkgs.first(), 0)).toString()
            }
            .getOrElse { pkgs.first().substringAfterLast('.') }
        val summary = if (pkgs.size == 1) firstLabel else "$firstLabel +${pkgs.size - 1}"
        pkgs.size to summary
      }
      .getOrDefault(0 to null)

  private fun findTorchCameraId(): String? =
    runCatching {
        cameraManager?.cameraIdList?.firstOrNull { id ->
          val chars = cameraManager.getCameraCharacteristics(id)
          val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
          val facing = chars.get(CameraCharacteristics.LENS_FACING)
          hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
        }
      }
      .getOrNull()

  private fun readNetworkLabel(): String =
    runCatching {
        val cm = connectivityManager ?: return "Offline"
        val active = cm.activeNetwork ?: return "Offline"
        val caps = cm.getNetworkCapabilities(active) ?: return "Offline"
        when {
          caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
          caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "5G / LTE"
          caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
          else -> "Online"
        }
      }
      .getOrDefault("Network")

  private fun readNextCalendarEvent(): Pair<String?, String?> {
    if (
      ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CALENDAR) !=
        PackageManager.PERMISSION_GRANTED
    ) {
      return null to null
    }
    val now = System.currentTimeMillis()
    val horizon = now + 24 * 60 * 60 * 1000L
    val projection =
      arrayOf(
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.ALL_DAY,
      )
    val uri =
      CalendarContract.Instances.CONTENT_URI.buildUpon()
        .appendPath(now.toString())
        .appendPath(horizon.toString())
        .build()
    return runCatching {
        appContext.contentResolver.query(
          uri,
          projection,
          "${CalendarContract.Instances.BEGIN} >= ?",
          arrayOf(now.toString()),
          "${CalendarContract.Instances.BEGIN} ASC",
        )?.use { cursor ->
          if (cursor.moveToFirst()) {
            val title = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: return null to null
            val begin = cursor.getLong(1)
            val allDay = cursor.getInt(2) == 1
            val timeStr =
              if (allDay) "Today"
              else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(begin))
            title to timeStr
          } else {
            null to null
          }
        } ?: (null to null)
      }
      .getOrDefault(null to null)
  }
}
