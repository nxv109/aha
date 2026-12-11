package com.aha.wealth.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every input field takes its radius from the design tokens: a search field from `AhaRadius.search`, any other field
 * from `AhaRadius.input`. Material 3 draws an outlined field with 4dp corners unless the caller passes a `shape`, so
 * each `OutlinedTextField(` call must pass one.
 */
class InputShapeArchitectureTest {
    private val sourceRoot: File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, SOURCE_ROOT) }
            .firstOrNull { it.isDirectory }
            ?: error("$SOURCE_ROOT not found above ${File("").absolutePath}")

    @Test
    fun formFieldsKeepTheirRadiusAndSearchFieldsHaveTheirOwn() {
        assertEquals(AhaRadius.md, AhaRadius.input)
        assertEquals(AhaRadius.lg, AhaRadius.search)
    }

    @Test
    fun everyOutlinedTextFieldTakesItsShapeFromTheRightRadius() {
        val sources = sourceRoot.walk().filter { it.extension == "kt" }.toList()
        assertTrue("No Kotlin source found under $sourceRoot", sources.isNotEmpty())

        val offenders =
            sources.flatMap { file ->
                val text = file.readText()
                CALL.findAll(text).mapNotNull { call ->
                    val body = text.substring(call.range.last, closingParenthesis(text, call.range.last))
                    val shape = if (SEARCH_ICON in body) SEARCH_SHAPE else INPUT_SHAPE
                    if (shape in
                        body
                    ) {
                        null
                    } else {
                        "${file.relativeTo(sourceRoot).invariantSeparatorsPath}: ${line(text, call.range.first)}"
                    }
                }
            }

        assertEquals(emptyList<String>(), offenders)
    }

    /** The index of the `)` that closes the `(` at [open]. */
    private fun closingParenthesis(
        text: String,
        open: Int,
    ): Int {
        var depth = 0
        for (i in open until text.length) {
            when (text[i]) {
                '(' -> depth++
                ')' -> if (--depth == 0) return i
            }
        }
        error("Unbalanced parenthesis at $open")
    }

    private fun line(
        text: String,
        index: Int,
    ) = text.substring(0, index).count { it == '\n' } + 1

    private companion object {
        const val SOURCE_ROOT = "app/src/main/java/com/aha/wealth"
        const val INPUT_SHAPE = "shape = RoundedCornerShape(AhaRadius.input)"
        const val SEARCH_SHAPE = "shape = RoundedCornerShape(AhaRadius.search)"
        const val SEARCH_ICON = "R.drawable.ic_search"
        val CALL = Regex("""(?<![A-Za-z])OutlinedTextField\(""")
    }
}
