# Contributing to VirtualAP

A feature that does not exist is better than a broken one. VirtualAP runs as root on
rooted phones, on Wi-Fi chips whose drivers disagree about basic things, so a patch that
works on your phone and breaks on someone else's is a regression, not a contribution. And
ten lines that do the job beat a hundred that do the same job: delete before you add, reuse
before you write.

## What must hold

The rules for anyone changing this repository, agents included, are in
[AGENTS.md](./AGENTS.md): the style, the commit format, the choke points and the hard
constraints. In short: Android only, the engine is single-threaded C on musl that talks to
the kernel itself, split one concern per module, the app runs on Android 8, and the binaries
come only from `scripts/build-static.sh` and, for `virtualap`, the root `Makefile`.

VirtualAP runs on Qualcomm, Broadcom FullMAC (Samsung) and MediaTek chips. A fix for one
chip's quirk is accepted only when the backend adapts to it at runtime, by detection, a
conditional path or a fallback, without changing behaviour on the others;
`nl80211_sta_freq` reading the associated BSS's frequency because Samsung omits the channel,
and `ensure_5g_ir` firing only when the phy reports NO-IR, are the pattern. If the fix cannot be gated that way, it
belongs in a fork. Test on a real phone, there is no emulator for a Wi-Fi chip, and say in
your PR which devices, drivers, bands and upstreams you tested on; an untested claim counts
as untested.

## Building

```
./scripts/build-static.sh    # from the repository root: both arches, needs Docker
./build.sh [release]         # from Android/: the APK, needs JDK 17 or newer, ANDROID_HOME and musl-cross gcc
```

What the scripts do, and what CI does, is in the Building section of
[How-It-Works.md](./Documentation/How-It-Works.md). A release is a tag: `make bump NEW=x.y.z`,
commit it as `VirtualAP: bump vX.Y.Z`, then push `main` and the tag `vX.Y.Z`.

## Code style

The four rules are in AGENTS.md, Style. On top of them:

- Engine: output is `vap_log`, `vap_warn`, `vap_error`. Commands are `cmd_*`, Droidspaces
  helpers `ds_*`. Teardown mirrors setup step for step and every step tolerates absence. Each
  daemon logs to its own file under `logs/`.
- App: state lives in a ViewModel, not in a stateful composable and not in a `util`
  singleton. Lists render with `LazyColumn` and stable keys. Colours come from
  `MaterialTheme.colorScheme`, type from `MaterialTheme.typography`, timings from
  `MaterialTheme.motionScheme`, every other visual value from [DESIGN.md](./DESIGN.md). Any value that
  reaches a root shell goes through `Backend.quote()` or an allow-list validator.

Commits are signed off and prefixed as AGENTS.md, Commits, says.

## Translations

Translators work on Weblate, which commits to the `values-<lang>/` folders; a pull request
touches only the English in `res/values/`. How the components are set up is in the
Translations section of [How-It-Works.md](./Documentation/How-It-Works.md).

Adding a string:

- Put it in `strings.xml` under the comment for its screen, or in `plurals.xml` if a count
  changes its wording. Kotlin reads it with `stringResource`, or `getString` outside
  composition.
- Placeholders are positional, `%1$s`, so a translation can reorder them. Say what each one
  is in a comment directly above the string, which Weblate shows to the translator; do the
  same for a short word that could mean two things.
- One whole phrase per string. Never glue translated pieces together.
- Paths, commands, preference keys and what the engine prints stay in code, in English. A
  value in the file that no language changes, a product name or an example address, is
  `translatable="false"`.

## Reuse inventory

Grep this list before you write anything new. If something close exists, extend it rather
than adding a sibling. Android paths are relative to
`Android/app/src/main/java/com/virtualap/app/`; engine modules are paths under `src/`, each
folder's header under `src/include/<folder>/`.
This list answers "what do I call"; DESIGN.md answers "what should it look like" when
nothing here fits. The shared components were ported from Droidspaces; when a caller for one
of its other components appears, copy the upstream file rather than writing a new one.

Groups and rows:

- `GroupHeader(text)`, `GroupIntro(text)`, `SettingsGroup { }` and `RowGroup { }` in
  `ui/component/SettingsGroup.kt`: the label over a group, a line under that label, the group on a
  page, and the group in a dialog or a sheet, which has no margins of its own.
- `NavRow(title, onClick, icon, value, mono, external)`, `RadioRow(title, selected, onClick)`, both
  there too, and `SwitchItem(icon, title, summary, checked, enabled, onCheckedChange)` in
  `ui/component/SwitchItem.kt`: a row that opens something, one option of a list, a row that is on
  or off.
- `GroupField(top) { }`, `GroupBlock { }` and `FactLine(label, value, mono)`, same file as
  `SettingsGroup`: a field in a group, a solid block of facts, one line of it.
- `GroupRow(title, modifier, leading, supporting, trailing, ...)`, `RowIcon(icon)`,
  `Modifier.groupRow()` and `GroupGap`, same file: what the rows above are made of, for a row none of
  them covers.
- `screenGutter()`, `rowInset()`, `iconButtonInset()`, `isCompactWidth()`, `isShortHeight()`, same
  file: the margins and the two small-window checks. Never a literal 16 at a screen's edge or in a
  row.
- `Eased(visible, gap) { }` in `ui/component/Eased.kt`: whatever is only sometimes there. It shares a
  plain `Column` with the row above it.
- `DeviceRow(client, icon) { action }` with `DeviceTextAction(label, description, onClick)` or
  `DeviceRemoveAction(description, onClick)` in it, and `EmptyRow(text)`, in
  `ui/component/DeviceRow.kt`: a device with its action, and the line for a list with nobody on it.
- `WarningBlock(meaning, text, title, shape)` with `BlockMeaning` in
  `ui/component/WarningBlock.kt`: the colored box for what people must not miss.

Forms and inputs:

- `DsDropdown(label, selected, options, displayName, onSelect, ...)` in
  `ui/component/DsDropdown.kt`: any select field. Never hand-roll `ExposedDropdownMenuBox`.
- `ConnectedButtons(options, selected, label, onSelect, enabled)` in
  `ui/component/ConnectedButtons.kt`: one of a few short words.
- `MonoField(value, onValueChange, label, supporting, isError, ...)` in
  `ui/component/MonoField.kt`: a value the engine reads as it is. `MonoFieldText` and
  `errorIcon(isError)`, same file, are its text style and its error sign, for a field that has to be
  built on `OutlinedTextField`.
- `rememberClearFocus()` and `clearFocusKeyboardActions()` in `ui/util/FocusUtils.kt`: drop the
  keyboard, from code and from its Done key. `MainActivity`, `DsDialog` and `DsBottomSheet` already
  do it for a tap outside a field.

Dialogs and sheets:

- `DsDialog(onDismiss, footer) { }` in `ui/component/DsDialog.kt`: every dialog. Never set a width,
  padding or scroll.
- `DsBottomSheet(onDismiss, title, footer, subtitle, titleAction, fillFraction) { }` in
  `ui/component/DsBottomSheet.kt`: every sheet. A button in `footer` or `titleAction` that ends it
  goes through `SheetCloser.close`, so the sheet slides away first.
- `DialogFooterRow(dismissLabel, confirmLabel, onDismiss, onConfirm, dismissEnabled,
  confirmEnabled)` in `ui/component/DialogFooterRow.kt`: the two actions at the end of either, in the
  `footer` slot.
- `DialogCloseButton(onClick, enabled)` in `ui/component/DialogCloseButton.kt`: the cross beside a
  title, for content that closes from the top.
- `LogSheet(logs, subtitle, busy, onDismiss, onClear)` in `ui/component/LogSheet.kt`: the log of the
  last start or stop. `TerminalConsole(logs, modifier)` in `ui/component/TerminalConsole.kt` is the
  log view in it, and `modifier` has to bound its height.
- `BlockedDevicesSheet` and `AllowedDevicesSheet` in `ui/component/SavedDevicesSheet.kt`: the two
  saved lists, each with Add device. The lists and what is done to them belong to the caller.
- `AddDeviceDialog` and `AllowOnlyDialog` in `ui/component/AddDeviceDialog.kt`: the MAC field
  that takes only hex digits, and who drops off when only allowed devices can join.
- `QrSheet` in `ui/screen/QrSheet.kt` and `DevicesSheet` in `ui/screen/DevicesSheet.kt` belong to the
  main screen, the About dialog and the language picker are private to
  `ui/screen/SettingsScreen.kt`. Do not copy them.

Bars, buttons, setup, feedback:

- `DsTopBar(title, onBack, actions)` in `ui/component/DsTopBar.kt`: the top bar of a page.
- `PrimaryActionBottomBar(onClick, containerColor, contentColor, ...) { }` in
  `ui/component/PrimaryActionBottomBar.kt`: the one button at the foot of a page, with a `ButtonLabel`
  in it. Its colours fade when a state changes them, as Start and Stop does.
- `DsTonalButton(label, onClick, modifier, icon)` and `ButtonLabel(label, icon)` in
  `ui/component/DsButton.kt`: the second-best action, and what stands inside any button.
- `StatusIcon(icon, state)` with `ApState` in `ui/component/StatusIcon.kt`: the access point's icon,
  which is its status. The word for the state stands beside it.
- `LogButton(busy, unread, onClick)` in `ui/component/LogButton.kt`: opens the log, blinks while
  there is something to watch, stays red until a failure was read.
- `SetupPage`, `SetupFrame`, `SetupHero`, `SetupActionBar` in `ui/component/SetupHero.kt`:
  every screen of the setup flow, the welcome pager, the root check and the installer. See
  DESIGN.md, "Setup flow".
- `rememberPermissionRequest(permission, title, rationale, settingsIntent)` in
  `ui/component/PermissionRequest.kt`: asking for an Android permission, with the reason after a no.
  `rememberOperationNotificationGate()` there is the one before the hotspot is started or set to start
  at boot, and nothing goes on without it.
- `PullToRefreshWrapper(onRefresh, modifier) { }` in `ui/component/PullToRefreshWrapper.kt`: any pull
  to refresh screen body.
- `LoadingIndicator(size, modifier, color)` with `LoadingSize`, and `FullScreenLoading()`, in
  `ui/util/LoadingIndicator.kt`: every sign of waiting, and the one of a whole page.
  `withMinLoading { }` there keeps one up for `MIN_LOADING_MILLIS` at least.
- `DsSnackbarHost(hostState)` in `ui/component/DsSnackbarHost.kt`: a page's snackbars. Over a sheet it
  is a toast instead.

Theme:

- `VirtualAPTheme(darkTheme, dynamicColor, amoledMode, themePalette, systemFont)` in
  `ui/theme/Theme.kt`: the one theme root, applied in `MainActivity`.
- `rememberThemeState()` and `ThemeState` in `ui/theme/ThemeStateHolder.kt`: the live theme
  preferences, `useSystemFont` included.
- `ThemePalette` in `ui/theme/Color.kt`: adding an accent palette, here and nowhere else.
  `warningContainer`, `onWarningContainer` and `warning` there are the amber that Material has no
  role for.
- `MaterialTheme.typography.*`, and `MonoMedium` and `MonoSmall` in `ui/theme/Type.kt`: all text
  styles, the last two for what a machine wrote. The weight is part of the style.
- `MaterialTheme.motionScheme`: every animation's timing. Never a literal `tween(300)`; the log
  button's blink is the one exception, as the scheme has nothing that repeats.
- `AccentColorPicker` and `ColorPaletteSwatch` in `ui/component/`: the palette picker.
- There is no spacing or shape token object; the numbers live in DESIGN.md. Spacing is written as
  literal dp, a shape comes from `MaterialTheme.shapes`.

Navigation:

- `Screen` and the `when` over it in `MainActivity.kt`: the one place a top-level screen is
  chosen, the welcome flag first, then root and install state, then the Settings flag. A new
  screen goes there.

Shell, root and the backend:

- `Backend.quote(value)` and `Backend.startAp` in `util/Backend.kt`: every dynamic value that
  reaches a root command, and the engine's command prefix (with its fallback to the script an
  older release extracted, until the setup flow replaces it).
- `APManager.getStatus/start/stop/getInterfaces/getCaps/isInstalled` in `util/APManager.kt`:
  driving `virtualap`, and `getContainers`/`parseContainers`, which ask Droidspaces for its
  running containers directly. Never assemble one of these commands by hand.
- `Hotspot.start(cfg)/stop()/refresh()`, `phase`, `status`, `actionLogs`, `last` and
  `markLogRead()` in `util/Hotspot.kt`: starting or stopping the AP from anywhere and reading the
  session state; also posts the running notification and wakes the tile. `last` is the last start or
  stop once it is over, whether it failed and whether that failure's log was opened, which
  `markLogRead()` records.
- `APConfig` with `isValid()`, `isValidIpv4`, `isValidDnsList`, `channelsForBand` in
  `util/APConfig.kt`: the saved hotspot config, the one start validation, and the address
  checks the fields share with it.
- `BackendLogger` and `classifyLine(line)` in `util/BackendLogger.kt`: the log sink the AP
  calls take, and the `[ERROR]`/`[WARN]` level tagging.
- `PreferencesManager` in `util/PreferencesManager.kt`: the app's own settings.
  `APManager.loadConfig/saveConfig`: the hotspot config, read and written whole in `ap.conf`.
  `Constants` in `util/Constants.kt`: every path and preference key.
- `RootChecker.checkRootAccess(reprompt)`, `restartApp(context)` after a no, and `RootStatus` in `util/RootChecker.kt`;
  `VirtualAPInstaller.deviceArch/bundledPayloadVersion/payloadUpdateAvailable/install` in
  `util/VirtualAPInstaller.kt`; `ModuleInstaller.install` in `util/ModuleInstaller.kt`, the boot
  module; `QrCodeGenerator.wifiPayload/encode` in
  `util/QrCodeGenerator.kt`, the only zxing caller.
- `Context.openUrl(url)`, `copyText(label, text)` and `copyLog(lines)` in `util/ContextUtils.kt`: a
  link that leaves the app, the clipboard, and the whole log on it with a toast.
- `HotspotTileService`, `HotspotStopReceiver` and `HotspotBootReceiver`: the Quick Settings
  toggle, the notification's Stop action, and the word of the boot module and the engine's
  monitor that the hotspot started or changed.
  None hold state of their own.
- `LocaleHelper.availableLanguages/currentLanguage/changeLanguage` in `util/LocaleHelper.kt`:
  the app's language, the only caller of `AppCompatDelegate.setApplicationLocales`.
- `AppViewModel` owns the welcome flag, root status and install state; `APViewModel` owns the editable config,
  the interface and container lists and the tailed log, and forwards start and stop to
  `Hotspot`. The 3 s status poll lives in `MainScreen`, bound to its lifecycle.
- The global libsu configuration lives in `VirtualAPApplication.kt`, and only there.

Engine (`src/`):

- `core/`: `proc` (every program run, the pid files, and the lock that lets one start or
  stop run at a time), `io` (the log: `vap_log`, `vap_warn`, `vap_error`, `log_stamp`;
  `read_file`, `write_file`, `write_atomic`; the parsers `valid_ip4`, `prefix_parse`,
  `subnet_from_gw`, and `csv_each` for the comma lists of `-d`).
- `cli/`: `options` (the `vap_keys` table, `opt_set`, `opts_parse`, `print_usage`), `conf`
  (`ap.conf` and `run.state`).
- `net/`: `nl` (the rtnetlink transport, `nl_dump`, and the namespace helpers `netns_open`,
  `in_netns`), `link` (links, addresses and neighbours), `route` (routes, policy rules, and
  netd's tables: `upstream_resolve`, `upstream_v6_iface`), `ttl` (the TTL fix: eBPF TC ingress
  program emitter/loader and fallback dispatch, and the upstream filter for TTL 1 networks), `ipt/`, kept apart because on
  musl the kernel's netfilter headers and libc's networking headers cannot meet in one file:
  `ipt` (the `ip_tables` engine), `ipt_rules` (FORWARD, MASQUERADE, the presence check, the
  NAT probe, `ipt_bin`, the iptables TTL fallback).
- `radio/`: `driver` (nl80211 over genetlink: create and delete ap0, the phy, the station's
  frequency, the width; the wpa control socket; `wifi_mac`, the factory MAC), `channel`
  (band, channel and width policy, and `ensure_5g_ir`).
- `mode/`: `ap` (ap0, the daemons, radio planning, the signal hold both modes share, and
  `hostapd` and `dnsmasq`: their configs and starts, the client count), `routed` (with the
  pinned policy rules both families use), `ipv6` (`ipv6_decide`, setup, teardown, NAT66 and
  the shared /64 with its client discovery), `managed` (the Droidspaces container: its pid,
  the OpenWrt provisioning, the RPS masks), `maclist` (the blocked and allowed devices'
  files, which are `hostapd`'s `deny_mac_file` and `accept_mac_file`, and telling a running
  `hostapd`).
- `monitor/`: `monitor` (the daemon's loop), `upstream` (`reprobe`).
- `cmd/`: the commands the app calls, dispatched from `main.c`: `start` (`start` and
  `stop`), `status` (the read-only ones: `status`, `clients`, `interfaces`, `caps`) and
  `block` (`block`, `unblock`, `blocked`, `allow`, `disallow`, `allowed`, `allow-only`).

## Opening a PR

Fork, work in a branch, open the PR against `main`, and stay responsive: an unanswered PR is
closed, and feedback is addressed in the same PR, not a new one. There is no CLA; by
submitting you agree that your contribution may be distributed under the project's licence.

Every PR says:

1. What real-world problem it solves. "I wanted this" is not one; say what breaks, fails or
   is missing for real users on real hardware.
2. Screenshots or terminal output showing it working.
3. The tested environments: for the app, device, Android version and root provider; for the
   backend, device, SoC and Wi-Fi chip, driver, band and width, upstream (mobile data,
   Wi-Fi, VPN), and whether managed mode was exercised.
4. For UI changes, the DESIGN.md rules you followed, and which one you deviated from and
   why. A radius or a colour that disagrees with DESIGN.md without a reason is sent back.

What is merged: fixes with a reproduction and a verified resolution, features validated
across devices, security hardening, measured performance improvements, deletions, and
documentation corrections. What is rejected: an engine change that spawns a tool for what
netlink or the kernel's own files can do, or that grows a module past its one concern; a
prebuilt or dynamically linked binary;
a feature no real user has reported or that only works on one hardware configuration; code
its author cannot explain; an app change that breaks Android 8; a second copy of something
in the inventory; any dynamic value reaching a root shell unquoted; anything that regresses
what worked, however useful the new behaviour.

A merged feature is yours going forward: when a new Android version or driver breaks it, you
are expected to fix it, and a feature whose author is unreachable is removed. A contributor
whose PRs keep being rejected for the same reasons, no real problem, untested, or padding
the codebase, is blocked; there is no strike count, the decision is the maintainer's.

## Security

Anything that lets a hotspot client, or a value typed into the app, reach the root shell
unquoted is a vulnerability. Do not open a public issue; report it privately to
droidcasts@protonmail.com or [t.me/ravindu](https://t.me/ravindu) with a reproduction, the
affected configurations and the device or driver, and hold public disclosure until a fix is
out. Hardening patches are reviewed first.
