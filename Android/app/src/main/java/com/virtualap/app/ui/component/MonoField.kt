package com.virtualap.app.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import com.virtualap.app.ui.theme.JetBrainsMono
import com.virtualap.app.ui.util.clearFocusKeyboardActions

/** What stands at the end of a wrong value's field. The line under the field says it in words, so it stays silent. */
fun errorIcon(isError: Boolean): (@Composable () -> Unit)? =
    if (isError) ({ Icon(Icons.Outlined.ErrorOutline, contentDescription = null) }) else null

/** A machine's value at the size of a field's text. It reads from left to right in every language. */
val MonoFieldText: TextStyle
    @Composable get() = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono, textDirection = TextDirection.Ltr)

/**
 * The single-line field for a value the engine reads verbatim: an address, a list of them, a MAC.
 * Monospace so the user sees exactly what will land in ap.conf, an ASCII keyboard with autocorrect
 * off for the same reason, and Done clears focus.
 */
@Composable
fun MonoField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supporting: String? = null,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Ascii,
    imeAction: ImeAction = ImeAction.Done,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = errorIcon(isError),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = placeholder?.let { { Text(it, fontFamily = JetBrainsMono, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        supportingText = supporting?.let { { Text(it) } },
        isError = isError,
        trailingIcon = trailing,
        singleLine = true,
        enabled = enabled,
        textStyle = MonoFieldText,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction, autoCorrectEnabled = false),
        keyboardActions = if (imeAction == ImeAction.Done) clearFocusKeyboardActions() else KeyboardActions.Default,
        modifier = modifier.fillMaxWidth()
    )
}
