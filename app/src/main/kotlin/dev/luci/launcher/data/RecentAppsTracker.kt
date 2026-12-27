package dev.luci.launcher.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import dev.luci.launcher.model.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object RecentAppsTracker {

  fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode =
      runCatching {
          @Suppress("DEPRECATION")
          appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
          )
        }
        .getOrDefault(AppOpsManager.MODE_DEFAULT)
    return mode == AppOpsManager.MODE_ALLOWED
  }

  suspend fun loadRecentApps(
    context: Context,
    installedApps: List<AppEntry>,
    fallbackFrequentKeys: Map<String, Int>,
    limit: Int = 6,
  ): List<AppEntry> =
    withContext(Dispatchers.IO) {
      val byPackage = installedApps.associateBy { it.packageName }
      val selfPkg = context.packageName

      if (hasUsageAccess(context)) {
        val usm =
          context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        if (usm != null) {
          val now = System.currentTimeMillis()
          // Query fast 4-hour window first, widen to 24h only if fewer than requested apps found
          val windows = listOf(4 * 60 * 60 * 1000L, 24 * 60 * 60 * 1000L)
          for (windowMs in windows) {
            val events = runCatching { usm.queryEvents(now - windowMs, now) }.getOrNull() ?: continue
            val latestTimeByPkg = mutableMapOf<String, Long>()
            val ev = UsageEvents.Event()
            while (events.hasNextEvent()) {
              events.getNextEvent(ev)
              val isForeground =
                ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                  @Suppress("DEPRECATION")
                  (ev.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
              if (isForeground) {
                val pkg = ev.packageName ?: continue
                if (pkg == selfPkg) continue
                if (byPackage.containsKey(pkg)) {
                  val prev = latestTimeByPkg[pkg] ?: 0L
                  if (ev.timeStamp > prev) latestTimeByPkg[pkg] = ev.timeStamp
                }
              }
            }
            val ordered =
              latestTimeByPkg.entries
                .sortedByDescending { it.value }
                .mapNotNull { byPackage[it.key] }
                .take(limit)
            if (ordered.size >= limit || (ordered.isNotEmpty() && windowMs == windows.last())) {
              return@withContext ordered
            }
          }
        }
      }

      // Graceful fallback using in-launcher launch history + sensible installed essentials
      val byKey = installedApps.associateBy { it.componentKey }
      val fromHistory =
        fallbackFrequentKeys.entries
          .sortedByDescending { it.value }
          .mapNotNull { byKey[it.key] }
      val combined = (fromHistory + installedApps).distinctBy { it.componentKey }
      combined.take(limit)
    }
}
