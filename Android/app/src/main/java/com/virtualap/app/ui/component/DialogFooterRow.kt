package com.virtualap.app.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The two actions a dialog or a sheet ends with: text buttons at the end edge,
 * the one that goes on last. When both labels do not fit on one line, the second wraps under the
 * first, still at the end.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogFooterRow(
    dismissLabel: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    dismissEnabled: Boolean = true,
    confirmEnabled: Boolean = true,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
    ) {
        TextButton(onClick = onDismiss, enabled = dismissEnabled) { Text(dismissLabel) }
        TextButton(onClick = onConfirm, enabled = confirmEnabled) { Text(confirmLabel) }
    }
}
