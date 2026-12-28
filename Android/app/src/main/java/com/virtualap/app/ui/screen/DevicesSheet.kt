package com.virtualap.app.ui.screen

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.virtualap.app.R
import com.virtualap.app.ui.component.DeviceRemoveAction
import com.virtualap.app.ui.component.DeviceRow
import com.virtualap.app.ui.component.DeviceTextAction
import com.virtualap.app.ui.component.DsBottomSheet
import com.virtualap.app.ui.component.EmptyRow
import com.virtualap.app.ui.component.RowGroup
import com.virtualap.app.ui.component.rowInset
import com.virtualap.app.ui.util.LoadingIndicator
import com.virtualap.app.ui.util.LoadingSize
import com.virtualap.app.ui.viewmodel.APViewModel
import com.virtualap.app.util.APManager
import com.virtualap.app.util.ApClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Who is connected, and who is blocked unless only allowed devices can join: that list is not in use then. */
@Composable
internal fun DevicesSheet(vm: APViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var clients by remember { mutableStateOf<List<ApClient>?>(null) }
    val allowOnly = vm.allowOnly == true
    // A failed call keeps the rows it has rather than blanking them.
    val reloadClients: suspend () -> Unit = { APManager.getClients()?.let { clients = it } }
    // Reloads either way, so the sheet shows what is true also after a failure
    fun act(action: suspend () -> Boolean) {
        scope.launch {
            // A toast, because the sheet is a window of its own over the page's snackbars
            if (!action()) Toast.makeText(context, R.string.block_failed, Toast.LENGTH_SHORT).show()
            reloadClients()
            vm.refreshDeviceLists()
        }
    }
    LaunchedEffect(Unit) { vm.refreshDeviceLists() }
    // Asked again while open, not only when the count moves: a client is counted
    // at its handshake, and its address and name come with the DHCP lease after.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                reloadClients()
                delay(3000)
            }
        }
    }

    DsBottomSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.clients_title),
        subtitle = if (allowOnly) stringResource(R.string.allow_only_title) else null,
        footer = null
    ) {
        val connected = clients
        if (connected == null) {
            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                LoadingIndicator(LoadingSize.Large)
            }
        } else {
            // Blocking the last one leaves the sheet open with nobody here
            DeviceList(stringResource(R.string.devices_connected, connected.size), connected, stringResource(R.string.clients_empty)) { client ->
                val name = client.name ?: stringResource(R.string.client_unnamed)
                DeviceRow(client, Icons.Outlined.Devices) {
                    if (allowOnly) DeviceRemoveAction(stringResource(R.string.device_remove_named, name)) {
                        act { APManager.disallow(client.mac) }
                    }
                    else DeviceTextAction(stringResource(R.string.device_block), stringResource(R.string.device_block_named, name)) {
                        act { APManager.block(client.mac, vm.allowed?.find { it.mac == client.mac }?.name ?: client.name) }
                    }
                }
            }
            val blocked = vm.blocked
            if (!allowOnly && blocked != null) {
                DeviceList(stringResource(R.string.devices_blocked, blocked.size), blocked, stringResource(R.string.blocked_empty)) { device ->
                    val name = device.name ?: stringResource(R.string.client_unnamed)
                    DeviceRow(device, Icons.Outlined.Block) {
                        DeviceTextAction(stringResource(R.string.device_unblock), stringResource(R.string.device_unblock_named, name)) {
                            act { APManager.unblock(device.mac) }
                        }
                    }
                }
                if (blocked.isNotEmpty()) Text(
                    stringResource(R.string.blocked_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = rowInset())
                )
            }
        }
    }
}

/** A group under its label. Not a GroupHeader, which adds the page's margin to the one a sheet already has. */
@Composable
private fun DeviceList(label: String, devices: List<ApClient>, empty: String, row: @Composable (ApClient) -> Unit) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = rowInset(), vertical = 8.dp).semantics { heading() }
        )
        RowGroup {
            if (devices.isEmpty()) EmptyRow(empty)
            devices.forEach { row(it) }
        }
    }
}
