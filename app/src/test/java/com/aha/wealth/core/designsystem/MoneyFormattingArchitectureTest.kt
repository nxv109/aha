package com.aha.wealth.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * F-009 H7: every amount on screen goes through `MoneyText` or the formatters of `core/designsystem`, which follow the
 * hide setting. A screen that formatted an amount itself would show it while amounts are hidden.
 */
class MoneyFormattingArchitectureTest {
    private val sourceRoot: File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, SOURCE_ROOT) }
            .firstOrNull { it.isDirectory }
            ?: error("$SOURCE_ROOT not found above ${File("").absolutePath}")

    @Test
    fun onlyTheDesignSystemCallsFormatVnd() {
        val sources = sourceRoot.walk().filter { it.extension == "kt" }.toList()
        assertTrue("No Kotlin source found under $sourceRoot", sources.isNotEmpty())

        val offenders =
            sources
                .filter { "formatVnd" in it.readText() }
                .map { it.relativeTo(sourceRoot).invariantSeparatorsPath }
                .filterNot { it.startsWith(DESIGN_SYSTEM) }

        assertEquals(emptyList<String>(), offenders)
    }

    private companion object {
        const val SOURCE_ROOT = "app/src/main/java/com/aha/wealth"
        const val DESIGN_SYSTEM = "core/designsystem/"
    }
}
