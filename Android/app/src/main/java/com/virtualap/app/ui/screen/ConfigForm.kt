package com.virtualap.app.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.virtualap.app.R
import com.virtualap.app.ui.component.BlockMeaning
import com.virtualap.app.ui.component.ConnectedButtons
import com.virtualap.app.ui.component.DsDropdown
import com.virtualap.app.ui.component.Eased
import com.virtualap.app.ui.component.GroupField
import com.virtualap.app.ui.component.GroupGap
import com.virtualap.app.ui.component.GroupHeader
import com.virtualap.app.ui.component.GroupIntro
import com.virtualap.app.ui.component.MonoField
import com.virtualap.app.ui.component.SettingsGroup
import com.virtualap.app.ui.component.SwitchItem
import com.virtualap.app.ui.component.WarningBlock
import com.virtualap.app.ui.component.errorIcon
import com.virtualap.app.ui.util.rememberClearFocus
import com.virtualap.app.ui.viewmodel.APViewModel
import com.virtualap.app.util.APConfig
import com.virtualap.app.util.Hotspot

/** Between two fields of one block. A field has 8 of its own above its outline, for the label. */
private val FieldGap = 12.dp

@Composable
internal fun ConfigForm(vm: APViewModel) {
    // From the start until the stop is over, as the engine reads them once
    val editable = !vm.status.running && vm.phase == Hotspot.Phase.IDLE
    GroupHeader(stringResource(R.string.access_point_title))
    Eased(vm.status.running, gap = 0.dp) { GroupIntro(stringResource(R.string.config_locked)) }
    AccessPointGroup(vm, editable)
    GroupHeader(stringResource(R.string.upstream_card_title))
    UpstreamGroup(vm, editable)
    GroupHeader(stringResource(R.string.advanced_settings_title))
    AdvancedGroup(vm, editable)
}

/** What a pick does, on a switch or a button: it also takes the keyboard away. */
@Composable
private fun rememberPick(vm: APViewModel): (APConfig) -> Unit {
    val clearFocus = rememberClearFocus()
    return {
        clearFocus()
        vm.config = it
    }
}

@Composable
internal fun securityNames(): Map<String, String> = mapOf(
    "open" to stringResource(R.string.security_open),
    "wpa2" to stringResource(R.string.security_wpa2),
    "wpa2wpa3" to stringResource(R.string.security_wpa2_wpa3),
    "wpa3" to stringResource(R.string.security_wpa3)
)

@Composable
private fun AccessPointGroup(vm: APViewModel, editable: Boolean) {
    val config = vm.config
    val clearFocus = rememberClearFocus()
    val auto = stringResource(R.string.auto_label)

    SettingsGroup {
        Column {
            GroupField(top = FieldGap) {
                Column(verticalArrangement = Arrangement.spacedBy(FieldGap)) {
                    val ssidError = !config.ssidFits()
                    OutlinedTextField(
                        value = config.ssid,
                        onValueChange = { vm.config = vm.config.copy(ssid = it) },
                        label = { Text(stringResource(R.string.ssid_label)) },
                        isError = ssidError,
                        supportingText = when {
                            ssidError -> R.string.ssid_length_error
                            config.ssid.isBlank() && editable -> R.string.enter_ssid_prompt
                            else -> null
                        }?.let { { Text(stringResource(it)) } },
                        trailingIcon = errorIcon(ssidError),
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        singleLine = true,
                        enabled = editable
                    )
                    val names = securityNames()
                    DsDropdown(
                        label = stringResource(R.string.security_label),
                        selected = config.security,
                        options = names.keys.toList(),
                        displayName = { names[it] ?: it },
                        onSelect = { vm.config = vm.config.copy(security = it) },
                        enabled = editable
                    )
                }
                // Open networks have no passphrase, so the field goes away with them.
                Eased(config.security != "open", gap = FieldGap) {
                    PasswordField(config.password, { vm.config = vm.config.copy(password = it) }, editable)
                }
            }
            // WPA3 (incl. the transition mode) can be rejected by older client
            // devices; warn so users know to fall back to WPA2.
            Eased(config.security == "wpa2wpa3" || config.security == "wpa3") {
                WarningBlock(
                    BlockMeaning.Caution,
                    stringResource(R.string.security_wpa3_hint),
                    title = stringResource(R.string.security_wpa3_title),
                    shape = MaterialTheme.shapes.extraSmall
                )
            }
        }
        GroupField(top = FieldGap) {
            Column(verticalArrangement = Arrangement.spacedBy(FieldGap)) {
                val bandNames = mapOf("2" to stringResource(R.string.band_2ghz), "5" to stringResource(R.string.band_5ghz))
                LabelledButtons(
                    label = stringResource(R.string.band_label),
                    options = bandNames.keys.toList(),
                    selected = config.band,
                    name = { bandNames[it] ?: it },
                    // Resets the channel, because the valid ones differ per band
                    onSelect = {
                        clearFocus()
                        vm.selectBand(it)
                    },
                    enabled = editable
                )
                DsDropdown(
                    label = stringResource(R.string.channel_label),
                    selected = config.channel,
                    options = listOf("") + APConfig.channelsForBand(config.band),
                    displayName = { it.ifEmpty { auto } },
                    onSelect = { vm.config = vm.config.copy(channel = it) },
                    enabled = editable
                )
                // Only the widths the band can carry are offered. The backend still
                // downgrades one the chip or channel cannot do.
                LabelledButtons(
                    label = stringResource(R.string.width_label),
                    options = APConfig.widthsForBand(config.band),
                    selected = config.width,
                    name = { if (it == "auto") auto else it },
                    onSelect = {
                        clearFocus()
                        vm.config = vm.config.copy(width = it)
                    },
                    enabled = editable
                )
            }
        }
    }
}

@Composable
private fun PasswordField(password: String, onValueChange: (String) -> Unit, editable: Boolean) {
    var visible by remember { mutableStateOf(false) }
    // A WPA-PSK/SAE passphrase is 8 to 63 bytes. An empty one is not wrong yet, only not there.
    val length = password.toByteArray().size
    val error = length in 1..7 || length > 63
    OutlinedTextField(
        value = password,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.password_label)) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        singleLine = true,
        isError = error,
        supportingText = when {
            error -> R.string.password_length_error
            length == 0 -> R.string.password_length_hint
            else -> null
        }?.let { { Text(stringResource(it)) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            // Works on a locked field too, and looks it: people read the password off it while the access point runs
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = stringResource(if (visible) R.string.hide_password_desc else R.string.show_password_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        enabled = editable
    )
}

/** Connected buttons under a label of their own, which stands where a field has its. */
@Composable
private fun LabelledButtons(
    label: String,
    options: List<String>,
    selected: String,
    name: (String) -> String,
    onSelect: (String) -> Unit,
    enabled: Boolean,
) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp).alpha(if (enabled) 1f else 0.38f)
        )
        ConnectedButtons(options, selected, name, onSelect, enabled = enabled)
    }
}

@Composable
private fun UpstreamGroup(vm: APViewModel, editable: Boolean) {
    val config = vm.config
    val pick = rememberPick(vm)
    // A saved container that is not running keeps its place: the start says so, and the
    // selector stays as the way to leave managed mode.
    val hasContainers = vm.containers.isNotEmpty() || config.containerMode

    SettingsGroup {
        Column {
            // Shown when there is a container to pick or one saved
            Eased(hasContainers, gap = 0.dp) {
                GroupField {
                    val ifaceLabel = stringResource(R.string.interface_label)
                    val containerLabel = stringResource(R.string.container_label)
                    ConnectedButtons(
                        options = listOf(false, true),
                        selected = config.containerMode,
                        label = { if (it) containerLabel else ifaceLabel },
                        onSelect = { container ->
                            val name = vm.config.containerName.ifBlank { vm.containers.firstOrNull().orEmpty() }
                            // No name only while the selector closes, because the last container has just gone
                            if (!container || name.isNotEmpty()) {
                                pick(vm.config.copy(containerMode = container, containerName = if (container) name else vm.config.containerName))
                            }
                        },
                        enabled = editable
                    )
                }
                Spacer(Modifier.height(GroupGap))
            }
            GroupField(top = FieldGap) {
                if (config.containerMode) {
                    // The container owns DHCP/NAT.
                    DsDropdown(
                        label = stringResource(R.string.container_label),
                        selected = config.containerName,
                        options = (vm.containers + config.containerName).distinct(),
                        displayName = { it },
                        onSelect = { vm.config = vm.config.copy(containerName = it) },
                        leadingIcon = ImageVector.vectorResource(R.drawable.ic_droidspaces),
                        supportingText = stringResource(R.string.container_upstream_desc),
                        enabled = editable
                    )
                } else {
                    val autoLabel = stringResource(R.string.upstream_auto)
                    val ifaces = vm.interfaces
                    DsDropdown(
                        label = stringResource(R.string.upstream_interface_label),
                        selected = config.upstream,
                        // The saved name stays listed while it is down: the engine wires it
                        // when it comes back.
                        options = (listOf("auto", config.upstream) + ifaces.map { it.name }).distinct(),
                        displayName = { name ->
                            if (name == "auto") autoLabel
                            else ifaces.find { it.name == name }?.ip?.let { "$name ($it)" } ?: name
                        },
                        onSelect = { vm.config = vm.config.copy(upstream = it) },
                        supportingText = stringResource(R.string.interface_upstream_desc),
                        enabled = editable,
                        mono = { it != "auto" }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdvancedGroup(vm: APViewModel, editable: Boolean) {
    val config = vm.config
    val pick = rememberPick(vm)

    SettingsGroup {
        GroupField(top = FieldGap) {
            // The AP subnet gateway in routed mode and the LAN gateway provisioned inside the
            // container in managed mode, so it's shown in both. Blank uses the default.
            AddressField(
                value = config.gateway,
                valid = config.gateway.isBlank() || APConfig.isValidIpv4(config.gateway),
                onValueChange = { vm.config = vm.config.copy(gateway = it) },
                label = stringResource(R.string.gateway_ip_label),
                placeholder = stringResource(R.string.gateway_ip_placeholder),
                hint = stringResource(R.string.gateway_ip_desc),
                error = stringResource(R.string.gateway_ip_error),
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
                enabled = editable
            )
            // The IPv6 side of the gateway above, managed mode only: in routed mode the
            // engine numbers ap0's IPv6 itself. Blank leaves it to the container.
            Eased(config.containerMode, gap = FieldGap) {
                AddressField(
                    value = config.ip6Gateway,
                    valid = config.ip6Gateway.isBlank() || APConfig.isValidIp6Gateway(config.ip6Gateway),
                    onValueChange = { vm.config = vm.config.copy(ip6Gateway = it) },
                    label = stringResource(R.string.gateway_ip6_label),
                    placeholder = stringResource(R.string.gateway_ip6_placeholder),
                    hint = stringResource(R.string.gateway_ip6_desc),
                    error = stringResource(R.string.gateway_ip6_error),
                    imeAction = ImeAction.Next,
                    enabled = editable
                )
                GatewayMacField(vm, editable)
            }
            // DNS is VirtualAP's own L3, irrelevant when a container owns the LAN
            // (it runs its own resolver), so hide it in managed mode.
            Eased(!config.containerMode, gap = FieldGap) {
                AddressField(
                    value = config.dnsServers,
                    valid = APConfig.isValidDnsList(config.dnsServers),
                    onValueChange = { vm.config = vm.config.copy(dnsServers = it) },
                    label = stringResource(R.string.dns_servers_label),
                    placeholder = stringResource(R.string.dns_servers_placeholder),
                    hint = stringResource(R.string.dns_servers_desc),
                    error = stringResource(R.string.dns_servers_error),
                    enabled = editable
                )
            }
        }
        Column {
            SwitchItem(
                icon = Icons.Outlined.VisibilityOff,
                title = stringResource(R.string.hidden_ssid_label),
                summary = stringResource(R.string.hidden_ssid_desc),
                checked = config.hidden,
                enabled = editable,
                onCheckedChange = { pick(vm.config.copy(hidden = it)) }
            )
            // Protected Management Frames is only a real choice in WPA2. WPA2/WPA3
            // and WPA3 set it automatically per the standard, so the toggle is
            // hidden for those modes.
            Eased(config.security == "wpa2") {
                SwitchItem(
                    icon = Icons.Outlined.Shield,
                    title = stringResource(R.string.pmf_label),
                    summary = stringResource(R.string.pmf_desc),
                    checked = config.pmf,
                    enabled = editable,
                    onCheckedChange = { pick(vm.config.copy(pmf = it)) }
                )
            }
        }
        Column {
            // After the two above, because they are radio settings and this one is about
            // routing. It needs kernel support, so it is greyed out without it.
            SwitchItem(
                icon = Icons.Outlined.SwapVert,
                title = stringResource(R.string.ttl_fix_label),
                summary = stringResource(if (vm.ttlFixSupported) R.string.ttl_fix_desc else R.string.ttl_fix_unsupported),
                checked = config.ttlFix,
                enabled = editable && vm.ttlFixSupported,
                onCheckedChange = { pick(vm.config.copy(ttlFix = it)) }
            )
            // Routed mode only: in managed mode the container serves IPv6 itself, on the gateway above.
            Eased(!config.containerMode) {
                SwitchItem(
                    icon = Icons.Outlined.Public,
                    title = stringResource(R.string.ipv6_label),
                    summary = stringResource(R.string.ipv6_desc),
                    checked = config.ipv6,
                    enabled = editable,
                    onCheckedChange = { pick(vm.config.copy(ipv6 = it)) }
                )
            }
        }
    }
}

/** One of the engine's addresses. A wrong one goes into the config too, so Start stays off until it is fixed. */
@Composable
private fun AddressField(
    value: String,
    valid: Boolean,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    hint: String,
    error: String,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Ascii,
    imeAction: ImeAction = ImeAction.Done,
) = MonoField(
    value = value,
    onValueChange = onValueChange,
    label = label,
    placeholder = placeholder,
    supporting = if (valid) hint else error,
    isError = !valid,
    keyboardType = keyboardType,
    imeAction = imeAction,
    enabled = enabled
)

/**
 * Managed mode only: there the gateway is a veth made fresh on every start. In routed mode it is
 * ap0, whose MAC belongs to the driver. Blank is a random MAC on every start. While running the
 * field shows the live one, which is also a random one if the backend refused the saved MAC. A bad
 * one goes into the config too, so Start stays off until it is fixed.
 */
@Composable
private fun GatewayMacField(vm: APViewModel, editable: Boolean) {
    val mac = vm.config.gatewayMac
    val wrong = editable && mac.isNotBlank() && !APConfig.isValidMac(mac)
    MonoField(
        value = vm.status.gatewayMac?.takeIf { !editable } ?: mac,
        onValueChange = { vm.config = vm.config.copy(gatewayMac = it.trim()) },
        label = stringResource(R.string.gateway_mac_label),
        supporting = stringResource(if (wrong) R.string.mac_error else R.string.gateway_mac_desc),
        isError = wrong,
        enabled = editable,
        trailing = {
            IconButton(onClick = { vm.config = vm.config.copy(gatewayMac = APConfig.randomMac()) }, enabled = editable) {
                Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.gateway_mac_generate))
            }
        }
    )
}
