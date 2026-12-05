package com.aha.wealth.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.io.File

internal class DesignTokenFile private constructor(
    private val root: JSONObject,
) {
    fun keys(group: String): List<String> =
        node(group)
            .keys()
            .asSequence()
            .filterNot { it.startsWith("$") }
            .toList()

    fun color(path: String): Color = parseHexColor(resolve(path) as String)

    fun number(path: String): Float = (resolve(path) as Number).toFloat()

    fun dp(path: String): Dp = (resolve(path) as String).removeSuffix("dp").toFloat().dp

    fun textStyleField(
        path: String,
        field: String,
    ): Any = (resolve(path) as JSONObject).get(field)

    fun sp(
        path: String,
        field: String,
    ): TextUnit = (textStyleField(path, field) as String).removeSuffix("sp").toFloat().sp

    private fun resolve(
        path: String,
        seen: Set<String> = emptySet(),
    ): Any {
        check(path !in seen) { "Circular token reference at $path" }
        val value = node(path).get("\$value")
        return if (value is String && value.startsWith("{")) {
            resolve(value.removeSurrounding("{", "}"), seen + path)
        } else {
            value
        }
    }

    private fun node(path: String): JSONObject =
        path.split('.').fold(root) { parent, key ->
            parent.optJSONObject(key) ?: error("Token not found: $path")
        }

    companion object {
        private const val RELATIVE_PATH = "docs/design/aha-design-tokens.json"

        fun load(): DesignTokenFile {
            val file =
                generateSequence(File("").absoluteFile) { it.parentFile }
                    .map { File(it, RELATIVE_PATH) }
                    .firstOrNull { it.isFile }
                    ?: error("$RELATIVE_PATH not found above ${File("").absolutePath}")
            return DesignTokenFile(JSONObject(file.readText()))
        }

        fun parseHexColor(hex: String): Color {
            require(hex.matches(Regex("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?"))) { "Not a #RRGGBB[AA] colour: $hex" }
            val channel = { start: Int -> hex.substring(start, start + 2).toInt(16) }
            val alpha = if (hex.length == 9) channel(7) else 0xFF
            return Color(red = channel(1), green = channel(3), blue = channel(5), alpha = alpha)
        }
    }
}
