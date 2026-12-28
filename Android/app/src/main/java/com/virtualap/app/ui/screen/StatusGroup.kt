package com.virtualap.app.ui.screen

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.virtualap.app.R
import com.virtualap.app.ui.component.ApState
import com.virtualap.app.ui.component.Eased
import com.virtualap.app.ui.component.FactLine
import com.virtualap.app.ui.component.GroupBlock
import com.virtualap.app.ui.component.GroupRow
import com.virtualap.app.ui.component.LogButton
import com.virtualap.app.ui.component.LogSheet
import com.virtualap.app.ui.component.SettingsGroup
import com.virtualap.app.ui.component.StatusIcon
import com.virtualap.app.ui.component.groupRow
import com.virtualap.app.ui.component.iconButtonInset
import com.virtualap.app.ui.viewmodel.APViewModel
import com.virtualap.app.util.APStatus
import com.virtualap.app.util.Hotspot
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** What the access point is doing. The first row is always there, so nothing moves when it starts or stops but what opens under it. */
@Composable
internal fun StatusGroup(vm: APViewModel) {
    val status = vm.status
    val phase = vm.phase
    // The last status it ran with. The rows below show it while they close, and through a stop,
    // when the poll can already find nothing running.
    val held = remember { mutableListOf(status) }
    if (status.running) held[0] = status
    val up = when (phase) {
        Hotspot.Phase.IDLE -> status.running
        Hotspot.Phase.STARTING -> false
        Hotspot.Phase.STOPPING -> held[0].running
    }

    var showLog by rememberSaveable { mutableStateOf(false) }
    // Both are about a running access point, so they go away with it and stay away. The key does not
    // see a process that died in between, so they ask again where they are shown
    var showQr by rememberSaveable(status.running) { mutableStateOf(false) }
    var showDevices by rememberSaveable(status.running) { mutableStateOf(false) }

    SettingsGroup {
        Column {
            StateRow(
                vm = vm,
                name = held[0].ssid.takeIf { up } ?: vm.config.ssid,
                up = up,
                onShowQr = { showQr = true },
                onShowLog = { showLog = true }
            )
            Eased(up) {
                DevicesRow(held[0].clients) { showDevices = true }
                Facts(held[0])
            }
        }
    }

    if (showQr && status.running) QrSheet(vm, onDismiss = { showQr = false })
    if (showDevices && status.running) DevicesSheet(vm, onDismiss = { showDevices = false })
    if (showLog) {
        // Also for a failure that ends while the sheet is open
        LaunchedEffect(vm.lastAction) { Hotspot.markLogRead() }
        LogSheet(
            logs = vm.actionLogs,
            subtitle = logLine(LocalContext.current, phase, vm.lastAction),
            busy = phase != Hotspot.Phase.IDLE,
            onDismiss = { showLog = false },
            onClear = vm::clearLog
        )
    }
}

@Composable
private fun StateRow(vm: APViewModel, name: String, up: Boolean, onShowQr: () -> Unit, onShowLog: () -> Unit) {
    val last = vm.lastAction
    val running = vm.status.running
    val busy = vm.phase != Hotspot.Phase.IDLE
    // A failed start says nothing any more once it has run, however it got there, and a failed stop once it has not
    val failed = last != null && last.failed && !last.reached
    val seconds = if (!busy && !failed && running) secondsUp(vm.status.started) else null
    val word = stringResource(
        when {
            vm.phase == Hotspot.Phase.STARTING -> R.string.status_starting
            vm.phase == Hotspot.Phase.STOPPING -> R.string.status_stopping
            failed -> if (last.start) R.string.start_failed else R.string.stop_failed
            running -> R.string.status_running
            else -> R.string.status_stopped
        }
    )
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    GroupRow(
        title = name.ifBlank { stringResource(R.string.ap_unnamed) },
        modifier = Modifier.groupRow().semantics(mergeDescendants = true) {},
        leading = {
            StatusIcon(
                painterResource(R.drawable.ic_wifi_tethering),
                when {
                    busy -> ApState.Changing
                    running -> ApState.Running
                    failed -> ApState.Failed
                    else -> ApState.Stopped
                }
            )
        },
        supporting = if (seconds == null) word else stringResource(R.string.running_for, duration(seconds)),
        // TalkBack reads each change once. It gets the bare word while the seconds count, or it
        // would read every one of them, and after that the text is no longer live.
        supportingModifier = if (seconds != null && seconds >= 60) Modifier else Modifier.clearAndSetSemantics {
            liveRegion = LiveRegionMode.Polite
            text = AnnotatedString(word)
        },
        endPadding = iconButtonInset()
    ) {
        // Left of the log button, which so keeps its place. Only a fade: growing from nothing, it would push.
        AnimatedVisibility(up && !busy, enter = fadeIn(fade), exit = fadeOut(fade)) {
            IconButton(onClick = onShowQr) {
                Icon(
                    Icons.Outlined.QrCode2,
                    contentDescription = stringResource(R.string.qr_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        LogButton(busy, unread = last?.unread == true, onClick = onShowLog)
    }
}

/** With nobody connected there is nothing to open, so then the row only states it. */
@Composable
private fun DevicesRow(clients: Int, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    GroupRow(
        title = stringResource(R.string.clients_title),
        modifier = Modifier.groupRow().then(
            if (clients > 0) Modifier.clickable(onClickLabel = stringResource(R.string.clients_show), role = Role.Button, onClick = onOpen)
            else Modifier.semantics(mergeDescendants = true) {}
        ),
        leading = { Icon(Icons.Outlined.Devices, contentDescription = null, tint = colors.onSurfaceVariant) },
        supporting = if (clients > 0) pluralStringResource(R.plurals.clients_connected, clients, clients)
            else stringResource(R.string.clients_nobody)
    ) {
        if (clients > 0) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun Facts(status: APStatus) {
    val unknown = stringResource(R.string.unknown)
    // The container runs the network then, its DNS included
    val container = if (status.mode == "bridged") status.container ?: unknown else null
    val iface = status.upstream?.takeIf { it != "auto" }
    GroupBlock {
        if (container != null) FactLine(stringResource(R.string.upstream_label), stringResource(R.string.upstream_managed_by, container))
        else FactLine(stringResource(R.string.upstream_label), iface ?: stringResource(R.string.auto_label), mono = iface != null)
        FactLine(
            stringResource(R.string.band_label),
            listOfNotNull(
                when (status.band) {
                    "2", "2.4" -> stringResource(R.string.band_2ghz)
                    "5" -> stringResource(R.string.band_5ghz)
                    else -> status.band ?: unknown
                },
                status.channel?.let { stringResource(R.string.channel_short, it) },
                status.width?.let { stringResource(R.string.width_mhz, it) }
            ).joinToString()
        )
        FactLine(stringResource(R.string.security_label), status.security?.let { securityNames()[it] } ?: unknown)
        FactLine(stringResource(R.string.gateway_label), status.gateway, mono = true)
        FactLine(
            stringResource(R.string.dns_label),
            container ?: status.dnsServers?.split(",")?.joinToString { it.trim() } ?: unknown,
            mono = container == null && status.dnsServers != null
        )
    }
}

/**
 * How long it has run, counting on by itself: every second for the first minute, then with each
 * minute. Null when [started] says nothing to count from. The engine writes it in UTC: its libc
 * looks for the time zone in /etc/localtime, which Android does not have.
 */
@Composable
private fun secondsUp(started: String?): Long? {
    val since = remember(started) {
        started?.let { runCatching { stampFormat().parse(it)?.time }.getOrNull() }
    } ?: return null
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(since, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                val step = if (now - since < 60_000) 1000L else 60_000L
                delay(step - (now - since).mod(step))
            }
        }
    }
    return ((now - since) / 1000).takeIf { now >= since }
}

private fun stampFormat() =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

/** The two largest units, and seconds only while there is nothing larger. */
@Composable
private fun duration(seconds: Long): String {
    val minutes = (seconds / 60).toInt()
    val hours = minutes / 60
    return when {
        hours >= 24 -> stringResource(R.string.duration_days_hours, hours / 24, hours % 24)
        hours > 0 -> stringResource(R.string.duration_hours_minutes, hours, minutes % 60)
        minutes > 0 -> stringResource(R.string.duration_minutes, minutes)
        else -> stringResource(R.string.duration_seconds, seconds.toInt())
    }
}

private fun logLine(context: Context, phase: Hotspot.Phase, last: Hotspot.LastAction?): String = when {
    phase == Hotspot.Phase.STARTING -> context.getString(R.string.log_starting_now)
    phase == Hotspot.Phase.STOPPING -> context.getString(R.string.log_stopping_now)
    last == null -> context.getString(R.string.log_nothing_yet)
    else -> context.getString(
        when {
            last.failed -> if (last.start) R.string.log_start_failed_at else R.string.log_stop_failed_at
            else -> if (last.start) R.string.log_started_at else R.string.log_stopped_at
        },
        DateFormat.getTimeFormat(context).format(Date(last.endedAt))
    )
}
