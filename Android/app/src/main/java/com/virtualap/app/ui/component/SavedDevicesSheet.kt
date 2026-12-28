package com.virtualap.app.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.virtualap.app.R
import com.virtualap.app.util.ApClient

/**
 * One list on its own for Settings, where it can be reached with the hotspot off. The list and
 * its actions are the caller's, so a row showing its count follows a change, even one still
 * running when the sheet closes. A null list is one that could not be read.
 */
@Composable
private fun SavedDevicesSheet(
    title: String,
    idleNote: String?,
    list: List<ApClient>?,
    empty: String,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
    note: String? = null,
    row: @Composable (device: ApClient, name: String) -> Unit
) {
    DsBottomSheet(onDismiss = onDismiss, title = title, subtitle = idleNote, footer = null) {
        if (list == null) {
            WarningBlock(BlockMeaning.Danger, stringResource(R.string.lists_unreadable))
        } else {
            RowGroup {
                if (list.isEmpty()) EmptyRow(empty)
                list.forEach { row(it, it.name ?: stringResource(R.string.client_unnamed)) }
            }
            DsTonalButton(stringResource(R.string.device_add), onAdd, Modifier.fillMaxWidth(), Icons.Outlined.Add)
            if (note != null && list.isNotEmpty()) {
                Text(
                    note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = rowInset())
                )
            }
        }
    }
}

/** The blocked devices with an Unblock each, and what a block does not do. */
@Composable
fun BlockedDevicesSheet(
    blocked: List<ApClient>?,
    allowOnly: Boolean,
    onAdd: () -> Unit,
    onUnblock: (ApClient) -> Unit,
    onDismiss: () -> Unit
) = SavedDevicesSheet(
    title = stringResource(R.string.blocked_title),
    idleNote = if (allowOnly) stringResource(R.string.blocked_idle) else null,
    list = blocked,
    empty = stringResource(R.string.blocked_empty),
    onAdd = onAdd,
    onDismiss = onDismiss,
    note = stringResource(R.string.blocked_note)
) { device, name ->
    DeviceRow(device, Icons.Outlined.Block) {
        DeviceTextAction(stringResource(R.string.device_unblock), stringResource(R.string.device_unblock_named, name)) { onUnblock(device) }
    }
}

/** The allowed devices with a bin each. */
@Composable
fun AllowedDevicesSheet(
    allowed: List<ApClient>?,
    allowOnly: Boolean,
    onAdd: () -> Unit,
    onRemove: (ApClient) -> Unit,
    onDismiss: () -> Unit
) = SavedDevicesSheet(
    title = stringResource(R.string.allowed_title),
    idleNote = if (allowOnly) null else stringResource(R.string.allowed_idle),
    list = allowed,
    empty = stringResource(R.string.allowed_empty),
    onAdd = onAdd,
    onDismiss = onDismiss
) { device, name ->
    DeviceRow(device, Icons.Outlined.CheckCircle) {
        DeviceRemoveAction(stringResource(R.string.device_remove_named, name)) { onRemove(device) }
    }
}
