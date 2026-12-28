package com.virtualap.app.ui.screen

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.virtualap.app.BuildConfig
import com.virtualap.app.R
import com.virtualap.app.ui.component.AccentColorPicker
import com.virtualap.app.ui.component.AddDeviceDialog
import com.virtualap.app.ui.component.AllowOnlyDialog
import com.virtualap.app.ui.component.AllowedDevicesSheet
import com.virtualap.app.ui.component.BlockedDevicesSheet
import com.virtualap.app.ui.component.DialogCloseButton
import com.virtualap.app.ui.component.DialogFooterRow
import com.virtualap.app.ui.component.DsDialog
import com.virtualap.app.ui.component.DsSnackbarHost
import com.virtualap.app.ui.component.DsTopBar
import com.virtualap.app.ui.component.GroupHeader
import com.virtualap.app.ui.component.NavRow
import com.virtualap.app.ui.component.RadioRow
import com.virtualap.app.ui.component.RowGroup
import com.virtualap.app.ui.component.SettingsGroup
import com.virtualap.app.ui.component.SwitchItem
import com.virtualap.app.ui.component.rememberOperationNotificationGate
import com.virtualap.app.ui.theme.rememberThemeState
import com.virtualap.app.ui.viewmodel.APViewModel
import com.virtualap.app.util.APManager
import com.virtualap.app.util.ApClient
import com.virtualap.app.util.Hotspot
import com.virtualap.app.util.LocaleHelper
import com.virtualap.app.util.PreferencesManager
import com.virtualap.app.util.openUrl
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: APViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    // Writes go straight to prefs; the SharedPreferences listener behind
    // rememberThemeState() feeds them back into the theme, no restart needed.
    val prefs = PreferencesManager
    val themeState = rememberThemeState()
    val snackbar = remember { SnackbarHostState() }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var chosenLanguage by remember { mutableStateOf<String?>(null) }
    val languages = remember { LocaleHelper.availableLanguages(context) }

    Scaffold(
        topBar = { DsTopBar(stringResource(R.string.settings_title), onBack = onBack) },
        snackbarHost = { DsSnackbarHost(snackbar) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            GroupHeader(stringResource(R.string.hotspot_header))
            HotspotAccessGroup(vm, snackbar)

            GroupHeader(stringResource(R.string.appearance_header))
            SettingsGroup {
                val currentLanguage = LocaleHelper.currentLanguage()
                NavRow(
                    icon = Icons.Outlined.Translate,
                    title = stringResource(R.string.language),
                    value = languages.find { it.first == currentLanguage }?.second ?: stringResource(R.string.system_default),
                    onClick = { showLanguageDialog = true }
                )
                SwitchItem(
                    icon = Icons.Outlined.BrightnessAuto,
                    title = stringResource(R.string.follow_system_theme_label),
                    checked = themeState.followSystemTheme,
                    onCheckedChange = { prefs.followSystemTheme = it }
                )
                if (!themeState.followSystemTheme) {
                    SwitchItem(
                        icon = Icons.Outlined.DarkMode,
                        title = stringResource(R.string.dark_mode_label),
                        checked = themeState.darkTheme,
                        onCheckedChange = { prefs.darkTheme = it }
                    )
                }
                if (themeState.followSystemTheme || themeState.darkTheme) {
                    SwitchItem(
                        icon = Icons.Outlined.Contrast,
                        title = stringResource(R.string.amoled_mode_label),
                        summary = stringResource(R.string.amoled_mode_desc),
                        checked = themeState.amoledMode,
                        onCheckedChange = { prefs.amoledMode = it }
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SwitchItem(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.dynamic_color_label),
                        summary = stringResource(R.string.dynamic_color_desc),
                        checked = themeState.useDynamicColor,
                        onCheckedChange = { prefs.useDynamicColor = it }
                    )
                }
                if (!themeState.useDynamicColor) {
                    AccentColorPicker(
                        selectedPalette = themeState.themePalette,
                        onPaletteSelected = { prefs.themePalette = it.name }
                    )
                }
                SwitchItem(
                    icon = Icons.Outlined.FontDownload,
                    title = stringResource(R.string.system_font_label),
                    summary = stringResource(R.string.system_font_desc),
                    checked = themeState.useSystemFont,
                    onCheckedChange = { prefs.useSystemFont = it }
                )
            }

            GroupHeader(stringResource(R.string.about_header))
            SettingsGroup {
                NavRow(
                    icon = Icons.Outlined.Info,
                    title = stringResource(R.string.about_virtualap),
                    value = stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.GIT_REV),
                    mono = true,
                    onClick = { showAboutDialog = true }
                )
            }
        }
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(
            languages,
            onDismiss = { showLanguageDialog = false },
            onConfirm = { tag ->
                showLanguageDialog = false
                chosenLanguage = tag
            }
        )
    }
    // Not from the OK button: below Android 13 the change recreates the activity at once. On Android
    // 12 a dialog removed during that relaunch stays on screen for 2 s and keeps the window manager's
    // focus, so the next Back is an ANR. An effect runs after the frame that removed the dialog.
    LaunchedEffect(chosenLanguage) {
        chosenLanguage?.let { LocaleHelper.changeLanguage(it) }
    }
}

private enum class DeviceListKind { BLOCKED, ALLOWED }

@Composable
private fun deviceCount(list: List<ApClient>?): String = when {
    list == null -> ""
    list.isEmpty() -> stringResource(R.string.blocked_none)
    else -> pluralStringResource(R.plurals.blocked_count, list.size, list.size)
}

/**
 * Who can join: the two lists and the switch that picks which is in use. The state sits in [vm]
 * and not in the sheets, so the rows follow every change, even one still running when a sheet closes.
 */
@Composable
private fun HotspotAccessGroup(vm: APViewModel, snackbar: SnackbarHostState) {
    var sheet by rememberSaveable { mutableStateOf<DeviceListKind?>(null) }
    var adding by rememberSaveable { mutableStateOf<DeviceListKind?>(null) }
    var unlisted by remember { mutableStateOf<List<ApClient>?>(null) }
    val blocked = vm.blocked
    val allowed = vm.allowed
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.block_failed)
    val operationGate = rememberOperationNotificationGate()
    // Runs a change, says so if it failed, and reloads what the page shows either way.
    fun act(action: suspend () -> Boolean) {
        scope.launch {
            if (!action()) {
                // A sheet is a window above the page and would hide the snackbar.
                if (sheet != null) Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                else scope.launch { snackbar.showSnackbar(failed, duration = SnackbarDuration.Long) }
            }
            vm.refreshDeviceLists()
        }
    }
    // Each time a sheet opens too, so one that could not read its list can try again.
    LaunchedEffect(sheet) { vm.refreshDeviceLists() }
    val on = vm.allowOnly == true
    // Null is a list that could not be read, which says nothing about what is on it.
    val noneAllowed = allowed?.isEmpty() == true

    SettingsGroup {
        NavRow(
            icon = Icons.Outlined.Block,
            title = stringResource(R.string.blocked_title),
            value = if (on) stringResource(R.string.not_in_use) else deviceCount(blocked),
            onClick = { sheet = DeviceListKind.BLOCKED }
        )
        NavRow(
            icon = Icons.Outlined.CheckCircle,
            title = stringResource(R.string.allowed_title),
            value = deviceCount(allowed),
            onClick = { sheet = DeviceListKind.ALLOWED }
        )
        SwitchItem(
            icon = Icons.Outlined.VerifiedUser,
            title = stringResource(R.string.allow_only_title),
            summary = stringResource(
                when {
                    on -> R.string.allow_only_on
                    noneAllowed -> R.string.allow_only_needs_device
                    else -> R.string.allow_only_off
                }
            ),
            checked = on,
            onCheckedChange = { turnOn ->
                act {
                    if (!turnOn) return@act APManager.setAllowOnly(false)
                    // Empty with the hotspot off: nobody is here to drop.
                    val here = APManager.getClients() ?: return@act false
                    val strangers = here.filter { c -> allowed.orEmpty().none { it.mac == c.mac } }
                    if (strangers.isEmpty()) return@act APManager.setAllowOnly(true)
                    unlisted = strangers
                    true
                }
            },
            // Grey only while off: on with an empty list means a hotspot refused to turn it
            // off when the last device left, and this is the way to try again.
            enabled = on || !allowed.isNullOrEmpty()
        )
        // In ap.conf with the main screen's settings, so a boot start has it too. The
        // engine reads it at the start, so it is locked from then until the stop is over.
        val locked = vm.status.running || vm.phase != Hotspot.Phase.IDLE
        SwitchItem(
            icon = Icons.Outlined.ScreenLockPortrait,
            title = stringResource(R.string.wifi_awake_label),
            summary = stringResource(if (locked) R.string.wifi_awake_running else R.string.wifi_awake_desc),
            checked = vm.config.wifiAwake,
            onCheckedChange = { vm.config = vm.config.copy(wifiAwake = it) },
            enabled = !locked
        )
        SwitchItem(
            icon = Icons.Outlined.PowerSettingsNew,
            title = stringResource(R.string.start_at_boot_label),
            summary = stringResource(R.string.start_at_boot_desc),
            checked = vm.startAtBoot,
            onCheckedChange = { enabled ->
                // The boot itself has nobody to ask
                if (enabled) operationGate { act { vm.updateStartAtBoot(true) } }
                else act { vm.updateStartAtBoot(false) }
            }
        )
    }

    when (sheet) {
        DeviceListKind.BLOCKED -> BlockedDevicesSheet(
            blocked,
            allowOnly = on,
            onAdd = { adding = DeviceListKind.BLOCKED },
            onUnblock = { device -> act { APManager.unblock(device.mac) } },
            onDismiss = { sheet = null }
        )
        DeviceListKind.ALLOWED -> AllowedDevicesSheet(
            allowed,
            allowOnly = on,
            onAdd = { adding = DeviceListKind.ALLOWED },
            onRemove = { device -> act { APManager.disallow(device.mac) } },
            onDismiss = { sheet = null }
        )
        null -> {}
    }
    adding?.let { kind ->
        val blocking = kind == DeviceListKind.BLOCKED
        AddDeviceDialog(
            title = if (blocking) R.string.device_add_blocked else R.string.device_add_allowed,
            list = (if (blocking) blocked else allowed).orEmpty(),
            other = (if (blocking) allowed else blocked).orEmpty(),
            onOtherNote = if (blocking) R.string.mac_on_allowed else R.string.mac_on_blocked,
            onDismiss = { adding = null },
            onAdd = { mac, name ->
                adding = null
                act { if (blocking) APManager.block(mac, name) else APManager.allow(mac, name) }
            }
        )
    }
    unlisted?.let { devices ->
        AllowOnlyDialog(
            devices,
            onDismiss = { unlisted = null },
            onConfirm = { kept ->
                unlisted = null
                act { APManager.allowAndTurnOn(kept) }
            }
        )
    }
}

@Composable
private fun LanguagePickerDialog(languages: List<Pair<String, String>>, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val options = listOf(LocaleHelper.SYSTEM to stringResource(R.string.system_default)) + languages
    val current = LocaleHelper.currentLanguage()
    var selected by rememberSaveable { mutableStateOf(if (options.any { it.first == current }) current else LocaleHelper.SYSTEM) }

    DsDialog(
        onDismiss = onDismiss,
        footer = {
            DialogFooterRow(
                dismissLabel = stringResource(R.string.cancel),
                confirmLabel = stringResource(R.string.ok),
                onDismiss = onDismiss,
                onConfirm = { onConfirm(selected) }
            )
        }
    ) {
        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleLarge)
        RowGroup(Modifier.selectableGroup()) {
            options.forEach { (tag, name) ->
                RadioRow(title = name, selected = tag == selected, onClick = { selected = tag })
            }
        }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    // About is an info page, not a decision, so it closes from the header like the log sheet.
    DsDialog(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DialogCloseButton(onClick = onDismiss)
        }
        Text(
            stringResource(R.string.about_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        RowGroup {
            NavRow(
                icon = Icons.Outlined.Person,
                title = stringResource(R.string.maintainer_name),
                value = stringResource(R.string.maintainer_role),
                external = true,
                onClick = { context.openUrl("https://github.com/ravindu644") }
            )
            NavRow(
                icon = Icons.Outlined.Code,
                title = stringResource(R.string.source_code),
                external = true,
                onClick = { context.openUrl("https://github.com/ravindu644/VirtualAP") }
            )
        }
    }
}
