package com.virtualap.app.ui.component

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role

/** A setting that is on or off. The whole row is the switch. */
@Composable
fun SwitchItem(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    GroupRow(
        title = title,
        modifier = Modifier
            .groupRow()
            .toggleable(value = checked, role = Role.Switch, enabled = enabled, onValueChange = onCheckedChange),
        leading = { RowIcon(icon) },
        supporting = summary,
        enabled = enabled
    ) {
        // Without its own disabled look: the row is already dimmed as a whole
        Switch(checked = checked, onCheckedChange = null)
    }
}
