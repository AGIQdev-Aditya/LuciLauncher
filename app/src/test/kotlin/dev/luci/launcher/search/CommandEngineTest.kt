package dev.luci.launcher.search

import dev.luci.launcher.model.CommandHit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandEngineTest {

  @Test
  fun evaluatesInlineMathAndPrefixes() {
    val hits = CommandEngine.evaluateQuery("=(12 + 8) * 3")
    assertEquals(1, hits.size)
    val math = hits.first() as CommandHit.MathResult
    assertEquals("60", math.formatted)
  }

  @Test
  fun evaluatesSlashCommands() {
    val hits = CommandEngine.evaluateQuery("/tor")
    assertTrue(hits.any { it is CommandHit.QuickAction && it.actionId == "torch" })
  }
}
