package com.seba.mysqlcli.ui.terminal

import androidx.compose.ui.text.input.TextFieldValue

data class InputChangeDecision(
    val updatedValue: TextFieldValue,
    val shouldSubmit: Boolean
)

/**
 * Guards a multi-line wrapping `BasicTextField` so single-keystroke Enter (`'\n'`)
 * from OEM keyboards (Samsung, Xiaomi, SwiftKey) that ignore `IME_ACTION_SEND`
 * submits immediately while multi-line pastes stay intact and editable.
 */
object TerminalInputEnterHandler {
    fun processValueChange(
        oldValue: TextFieldValue,
        newValue: TextFieldValue
    ): InputChangeDecision {
        // Detect a single-keystroke Enter ('\n') inserted anywhere (end OR middle of a wrapped query)
        if (newValue.text.length == oldValue.text.length + 1) {
            val oldNl = oldValue.text.count { it == '\n' }
            val newNl = newValue.text.count { it == '\n' }
            if (newNl == oldNl + 1) {
                val diffIndex = (0 until oldValue.text.length)
                    .firstOrNull { oldValue.text[it] != newValue.text[it] }
                    ?: oldValue.text.length
                if (newValue.text[diffIndex] == '\n' &&
                    newValue.text.removeRange(diffIndex, diffIndex + 1) == oldValue.text
                ) {
                    // Strip the raw newline and submit the intact command immediately
                    return InputChangeDecision(updatedValue = oldValue, shouldSubmit = true)
                }
            }
        }
        // Normal typing, deletion, cursor move, OR multi-line paste (length delta > 1): keep intact
        return InputChangeDecision(updatedValue = newValue, shouldSubmit = false)
    }
}
