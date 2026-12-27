package dev.luci.launcher.search

import dev.luci.launcher.model.AppEntry
import dev.luci.launcher.model.CommandHit
import java.text.DecimalFormat
import kotlin.math.abs
import kotlin.math.pow

object CommandEngine {

  private val availableCommands =
    listOf(
      CommandHit.QuickAction("/torch", "Toggle Flashlight", "Instant hardware torch", "torch"),
      CommandHit.QuickAction("/bypass", "Vivo Bypass / GameCube", "Open Direct-Drive Charging apps", "gamecube"),
      CommandHit.QuickAction("/recents", "System Recents", "Open Android task switcher", "recents"),
      CommandHit.QuickAction("/lock", "Lock Screen", "Sleep device via Accessibility", "lock"),
      CommandHit.QuickAction("/badges", "Live Badges Access", "Enable notification dots & feed", "notif_access"),
      CommandHit.QuickAction("/wifi", "Wi-Fi Settings", "Open network panel", "wifi"),
      CommandHit.QuickAction("/bt", "Bluetooth Settings", "Manage paired audio & devices", "bt"),
      CommandHit.QuickAction("/display", "Display Settings", "Brightness, refresh rate & theme", "display"),
      CommandHit.QuickAction("/sound", "Sound & Vibration", "Media, ring & haptics", "sound"),
      CommandHit.QuickAction("/battery", "Battery Settings", "Power usage & saver", "battery"),
      CommandHit.QuickAction("/studio", "Open Luci Studio", "Customize glass, clock & motion", "studio"),
      CommandHit.QuickAction("/home", "Default Home App", "Switch launcher on Vivo", "default_home"),
    )

  fun evaluateQuery(rawQuery: String): List<CommandHit> {
    val q = rawQuery.trim()
    if (q.isEmpty()) return emptyList()
    val hits = mutableListOf<CommandHit>()

    if (q.startsWith("/")) {
      val needle = q.lowercase()
      availableCommands
        .filter { it.command.startsWith(needle) || it.title.lowercase().contains(needle.drop(1)) }
        .forEach { hits += it }
      if (hits.isNotEmpty()) return hits
    }

    val mathExpr = q.removePrefix("=").trim()
    evaluateExpression(mathExpr)?.let { formatted ->
      hits += CommandHit.MathResult(mathExpr, formatted)
    }

    return hits
  }

  fun scoreAndFilterApps(apps: List<AppEntry>, rawQuery: String): List<AppEntry> {
    val q = rawQuery.trim().lowercase()
    if (q.isEmpty()) return apps
    if (q.startsWith("/")) return emptyList()

    return apps
      .mapNotNull { app ->
        val score = matchScore(app.label, app.packageName, q)
        if (score > 0) app to score else null
      }
      .sortedWith(compareByDescending<Pair<AppEntry, Int>> { it.second }.thenBy { it.first.label.lowercase() })
      .map { it.first }
  }

  private fun matchScore(label: String, packageName: String, q: String): Int {
    val lower = label.lowercase()
    if (lower == q) return 1000
    if (lower.startsWith(q)) return 800 - (lower.length - q.length).coerceAtMost(200)

    val words = lower.split(' ', '-', '_', '.')
    if (words.any { it.startsWith(q) }) return 620

    // Acronym match: e.g. "ws" -> "WhatsApp", "ytm" -> "YT Music"
    if (q.length >= 2) {
      val initials = words.mapNotNull { it.firstOrNull() }.joinToString("")
      if (initials.startsWith(q)) return 540
    }

    val containsIdx = lower.indexOf(q)
    if (containsIdx >= 0) return 420 - containsIdx.coerceAtMost(100)

    // Subsequence fuzzy match (e.g. "inst" / "sptf" -> "Spotify")
    var qi = 0
    for (ch in lower) {
      if (qi < q.length && ch == q[qi]) qi++
    }
    if (qi == q.length) return 220

    if (packageName.lowercase().contains(q)) return 140
    return 0
  }

  private fun evaluateExpression(input: String): String? {
    if (input.isBlank() || input.none { it.isDigit() }) return null
    val hasOperator = input.any { it in charArrayOf('+', '-', '*', '/', '%', '^', '(') }
    if (!hasOperator) return null
    val sanitized = input.replace("×", "*").replace("÷", "/").replace(" ", "")
    if (sanitized.any { it !in "0123456789.+-*/%^()" }) return null
    return runCatching {
        val result = RecursiveParser(sanitized).parse()
        if (result.isNaN() || result.isInfinite()) return null
        if (abs(result - result.toLong()) < 1e-9) {
          result.toLong().toString()
        } else {
          DecimalFormat("#,##0.######").format(result)
        }
      }
      .getOrNull()
  }

  private class RecursiveParser(private val s: String) {
    private var pos = -1
    private var ch = 0

    private fun nextChar() {
      pos++
      ch = if (pos < s.length) s[pos].code else -1
    }

    private fun eat(target: Int): Boolean {
      while (ch == ' '.code) nextChar()
      if (ch == target) {
        nextChar()
        return true
      }
      return false
    }

    fun parse(): Double {
      nextChar()
      val x = parseExpression()
      if (pos < s.length) error("Unexpected char")
      return x
    }

    private fun parseExpression(): Double {
      var x = parseTerm()
      while (true) {
        x =
          when {
            eat('+'.code) -> x + parseTerm()
            eat('-'.code) -> x - parseTerm()
            else -> return x
          }
      }
    }

    private fun parseTerm(): Double {
      var x = parseFactor()
      while (true) {
        x =
          when {
            eat('*'.code) -> x * parseFactor()
            eat('/'.code) -> x / parseFactor()
            eat('%'.code) -> x % parseFactor()
            else -> return x
          }
      }
    }

    private fun parseFactor(): Double {
      if (eat('+'.code)) return parseFactor()
      if (eat('-'.code)) return -parseFactor()
      val start = pos
      var x: Double
      if (eat('('.code)) {
        x = parseExpression()
        if (!eat(')'.code)) error("Missing closing paren")
      } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
        while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
        x = s.substring(start, pos).toDouble()
      } else {
        error("Unexpected token")
      }
      if (eat('^'.code)) x = x.pow(parseFactor())
      return x
    }
  }
}
