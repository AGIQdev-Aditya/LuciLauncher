package dev.luci.launcher.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Optional zero-content Accessibility helper used strictly for global OS actions
 * (System Recents overview and Double-Tap Lock Screen).
 */
class LuciAccessibilityService : AccessibilityService() {

  override fun onServiceConnected() {
    instance = this
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

  override fun onInterrupt() = Unit

  override fun onDestroy() {
    if (instance === this) instance = null
    super.onDestroy()
  }

  companion object {
    @Volatile
    private var instance: LuciAccessibilityService? = null

    fun isConnected(): Boolean = instance != null

    fun openRecents(): Boolean =
      instance?.performGlobalAction(GLOBAL_ACTION_RECENTS) ?: false

    fun openNotifications(): Boolean =
      instance?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) ?: false

    fun openQuickSettings(): Boolean =
      instance?.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS) ?: false

    fun lockScreen(): Boolean =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
      } else {
        false
      }
  }
}
