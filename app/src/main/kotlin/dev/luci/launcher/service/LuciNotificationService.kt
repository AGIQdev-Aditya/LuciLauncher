package dev.luci.launcher.service

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.luci.launcher.model.LiveNotificationItem
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory privacy-first notification & media signal reader.
 * Stores nothing on disk and clears cleanly if notification access is disabled.
 */
class LuciNotificationService : NotificationListenerService() {

  override fun onListenerConnected() {
    instance = this
    refreshSnapshot()
  }

  override fun onListenerDisconnected() {
    if (instance === this) instance = null
    _notifications.value = emptyList()
    _badgeCounts.value = emptyMap()
    contentIntents.clear()
  }

  override fun onDestroy() {
    if (instance === this) instance = null
    super.onDestroy()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    if (sbn != null) {
      val dismissedAt = dismissedPostTimes[sbn.key]
      if (dismissedAt != null && sbn.postTime > dismissedAt) {
        dismissedPostTimes.remove(sbn.key)
      }
    }
    refreshSnapshot()
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    if (sbn != null) {
      contentIntents.remove(sbn.key)
      dismissedPostTimes.remove(sbn.key)
    }
    refreshSnapshot()
  }

  private fun refreshSnapshot() {
    val active = runCatching { activeNotifications }.getOrNull().orEmpty()
    val pm = packageManager
    val items = mutableListOf<LiveNotificationItem>()
    val counts = mutableMapOf<String, Int>()
    val nextIntents = ConcurrentHashMap<String, PendingIntent>()

    for (sbn in active) {
      val pkg = sbn.packageName ?: continue
      if (pkg == packageName || pkg == "android" || pkg == "com.android.systemui") continue
      val extras = sbn.notification?.extras
      val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
      val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
      if (title.isBlank() && text.isBlank()) continue

      val isGroupSummary = (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
      val dismissedAt = dismissedPostTimes[sbn.key]
      val hiddenLocally = dismissedAt != null && sbn.postTime <= dismissedAt

      if (!isGroupSummary && !hiddenLocally) {
        counts[pkg] = (counts[pkg] ?: 0) + 1
      }
      if (hiddenLocally) continue

      sbn.notification?.contentIntent?.let { nextIntents[sbn.key] = it }

      val appLabel =
        runCatching {
            val appInfo = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(appInfo).toString()
          }
          .getOrDefault(pkg.substringAfterLast('.'))

      items +=
        LiveNotificationItem(
          key = sbn.key,
          packageName = pkg,
          appName = appLabel,
          title = title.ifBlank { appLabel },
          text = text,
          postTime = sbn.postTime,
          isOngoing = sbn.isOngoing,
        )
    }

    contentIntents.clear()
    contentIntents.putAll(nextIntents)
    _badgeCounts.value = counts
    _notifications.value = items.sortedByDescending { it.postTime }.take(20)
  }

  companion object {
    @Volatile private var instance: LuciNotificationService? = null
    private val contentIntents = ConcurrentHashMap<String, PendingIntent>()
    private val dismissedPostTimes = ConcurrentHashMap<String, Long>()

    private val _notifications = MutableStateFlow<List<LiveNotificationItem>>(emptyList())
    val notifications: StateFlow<List<LiveNotificationItem>> = _notifications.asStateFlow()

    private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()

    fun dismissNotification(item: LiveNotificationItem) {
      dismissedPostTimes[item.key] = item.postTime
      _notifications.value = _notifications.value.filterNot { it.key == item.key }
      if (!item.isOngoing) {
        runCatching { instance?.cancelNotification(item.key) }
      }
      instance?.refreshSnapshot()
    }

    fun clearDismissible() {
      val current = _notifications.value
      val clearable = current.filterNot { it.isOngoing }
      clearable.forEach { item ->
        dismissedPostTimes[item.key] = item.postTime
        runCatching { instance?.cancelNotification(item.key) }
      }
      _notifications.value = current.filter { it.isOngoing }
      instance?.refreshSnapshot()
    }

    fun openNotification(item: LiveNotificationItem): Boolean {
      val pi = contentIntents[item.key] ?: return false
      return runCatching {
          pi.send()
          true
        }
        .getOrDefault(false)
    }

    fun isEnabled(context: Context): Boolean {
      val flat =
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
          ?: return false
      val target = ComponentName(context, LuciNotificationService::class.java).flattenToString()
      return flat.split(':').any { it.equals(target, ignoreCase = true) }
    }
  }
}
