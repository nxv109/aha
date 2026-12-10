package com.aha.wealth.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.aha.wealth.domain.amount.AmountKey

/** A money field as the amount keypad (F-027) sees it. */
interface AmountFieldHandle {
    /** "Xong" or "Tiếp" on the wide key. */
    val action: KeypadAction

    fun onKey(key: AmountKey)

    /** "=": replaces the expression with its result; the keypad stays open. */
    fun onEquals()

    /** "Xong" / "Tiếp": commits, then closes the keypad or moves to the next field. */
    fun onAction()

    /** Replaces the expression with its result; false when it cannot be worked out (K7). */
    fun commit(): Boolean
}

/** Which money field the keypad types into, and every money field of one screen or sheet. */
class AmountKeypadState {
    private val fields = mutableListOf<AmountFieldHandle>()

    var active: AmountFieldHandle? by mutableStateOf(null)
        private set

    fun register(field: AmountFieldHandle) {
        fields += field
    }

    fun unregister(field: AmountFieldHandle) {
        fields -= field
        close(field)
    }

    fun open(field: AmountFieldHandle) {
        active = field
    }

    fun close(field: AmountFieldHandle) {
        if (active === field) active = null
    }

    /** Commits every field before a save (K6); false when any of them holds an error. */
    fun commitAll(): Boolean = fields.map { it.commit() }.all { it }
}

/** The keypad of the nearest [AmountKeypadHost]; null outside one. */
val LocalAmountKeypad = staticCompositionLocalOf<AmountKeypadState?> { null }

/** K6: a save action that runs only once every money field of the enclosing [AmountKeypadHost] is committed. */
@Composable
fun commitAmountsThen(action: () -> Unit): () -> Unit {
    val keypad = LocalAmountKeypad.current
    return { if (keypad?.commitAll() != false) action() }
}
