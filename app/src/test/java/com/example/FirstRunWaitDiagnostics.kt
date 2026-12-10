package com.example

import android.os.Looper
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import org.robolectric.Shadows.shadowOf

/**
 * Same wait as `compose.waitUntil`, same timeout, same failure: it only adds the evidence needed to
 * find the cause of the rare first-run timeout (semantics tree, main looper, busy worker threads).
 */
internal fun waitUntilDiagnosed(compose: ComposeContentTestRule, timeoutMillis: Long = 30_000, condition: () -> Boolean) {
    try {
        compose.waitUntil(timeoutMillis, condition)
    } catch (timeout: ComposeTimeoutException) {
        val report = buildString {
            appendLine(timeout.message)
            appendLine("main looper idle=" + runCatching { shadowOf(Looper.getMainLooper()).isIdle }.getOrNull())
            appendLine("--- semantics (unmerged) ---")
            appendLine(runCatching { compose.onRoot(useUnmergedTree = true).printToString(40) }.getOrElse { "unavailable: $it" })
            appendLine("--- non-idle threads ---")
            Thread.getAllStackTraces().forEach { (thread, stack) ->
                val relevant = stack.filter { it.className.startsWith("com.repforge") || it.className.startsWith("com.example") ||
                    it.className.startsWith("androidx.datastore") || it.className.startsWith("android.app.SharedPreferences") }
                if (relevant.isNotEmpty() || thread.name.startsWith("DefaultDispatcher"))
                    appendLine("${thread.name} [${thread.state}]: " + stack.take(14).joinToString(" <- ") { "${it.className.substringAfterLast('.')}.${it.methodName}" })
            }
        }
        throw AssertionError(report, timeout)
    }
}
