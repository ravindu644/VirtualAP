package com.virtualap.app.ui.util

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/** What Done on the keyboard does in a field: drops focus and the keyboard with it. */
@Composable
fun clearFocusKeyboardActions(): KeyboardActions {
    val clearFocus = rememberClearFocus()
    return KeyboardActions(onDone = { clearFocus() })
}

/** Drops focus and the keyboard with it. */
@Composable
fun rememberClearFocus(): () -> Unit {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    return {
        focusManager.clearFocus()
        keyboardController?.hide()
    }
}
