package com.virtualap.app.ui.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> DsDropdown(
    label: String,
    selected: T,
    options: List<T>,
    displayName: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    // Which options are a machine's words, like an interface, and not the app's
    mono: (T) -> Boolean = { false }
) {
    // A form that locks closes the menu, and it stays closed when the form unlocks
    var expanded by remember(enabled) { mutableStateOf(false) }
    // The menu fades out after a pick, and moving the check during that fade shifts two rows
    // at once. The open menu shows the selection it opened with, the field shows the new one.
    var menuSelected by remember { mutableStateOf(selected) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            if (!enabled) return@ExposedDropdownMenuBox
            if (it) menuSelected = selected
            expanded = it
        },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = displayName(selected),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            textStyle = if (mono(selected)) MonoFieldText else LocalTextStyle.current,
            label = { Text(label) },
            supportingText = supportingText?.let { { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            leadingIcon = leadingIcon?.let { icon -> { Icon(icon, contentDescription = null) } },
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                // The text field takes focus from a tap only after the double-tap timeout, so a
                // tap that closes the menu would re-focus it and leave it outlined. Tying focus
                // to the menu drops it on close and refuses that late request.
                .focusProperties { canFocus = expanded }
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            options.forEach { option ->
                PickMenuItem(displayName(option), option == menuSelected, mono(option)) {
                    onSelect(option)
                    expanded = false
                }
            }
        }
    }
}

/**
 * One value of a menu that picks one, the current one filled, with a tick. Material's selectable item,
 * because TalkBack reads it as selected or not.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PickMenuItem(label: String, selected: Boolean, mono: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    DropdownMenuItem(
        selected = selected,
        onClick = onClick,
        text = { Text(label, style = if (mono) MonoFieldText else MaterialTheme.typography.bodyLarge) },
        shapes = MenuDefaults.itemShapes(MaterialTheme.shapes.medium, MaterialTheme.shapes.medium),
        // Holds the tick's place, so every label starts on one line
        leadingIcon = { Spacer(Modifier.size(24.dp)) },
        selectedLeadingIcon = { Icon(Icons.Outlined.Check, contentDescription = null) },
        colors = MenuDefaults.selectableItemColors(
            textColor = colors.onSurface,
            containerColor = Color.Transparent,
            selectedContainerColor = colors.secondaryContainer,
            selectedTextColor = colors.onSecondaryContainer,
            selectedLeadingIconColor = colors.onSecondaryContainer
        )
    )
}
