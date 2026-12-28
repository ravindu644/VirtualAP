<img src="Documentation/resources/readme/hero.png" alt="Your phone, a real router. VirtualAP turns your phone's Wi-Fi into an access point and hands it to OpenWrt, running in Droidspaces on the phone's own kernel." width="100%">

[![Latest release](https://img.shields.io/github/v/release/ravindu644/VirtualAP?label=Release&style=for-the-badge)](https://github.com/ravindu644/VirtualAP/releases/latest)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge)](./LICENSE)

# VirtualAP

VirtualAP turns a rooted Android phone into a real Wi-Fi router. It runs an access point on the
phone's own Wi-Fi chip, and you choose the network name, the band, the gateway address and where
your devices' traffic goes. There is nothing to flash and no reboot, and stopping it takes back
everything it changed.

- **Real OpenWrt runs your hotspot.** Hand it to an OpenWrt container in
  [Droidspaces](https://github.com/ravindu644/Droidspaces-OSS) and manage it from LuCI: firewall
  zones, port forwards, traffic rules, AdGuard Home or Pi-hole.
- **Share your VPN** with every device on the hotspot. Nothing to install on the TV or the console.
- **Repeat Wi-Fi.** Stay on a Wi-Fi network and rebroadcast it as your own.
- **Tune it like a router.** 2.4 or 5 GHz, channel and width, WPA2 or WPA3, a hidden name, a fixed
  gateway, blocked devices, and a TTL fix that hides tethering from your operator.
- **It keeps going.** The hotspot follows your phone from Wi-Fi to mobile data without a restart,
  and comes back after a reboot.

## Get started

1. You need a rooted ARM phone on Android 8.0 or newer. The [installation guide](Documentation/Installation.md) has the rest.
2. Install the APK from the [latest release](https://github.com/ravindu644/VirtualAP/releases/latest), open it and grant root. It sets itself up.
3. Enter a network name and a password, pick an upstream and tap **Start access point**.

For OpenWrt in charge, follow [Run OpenWrt as your hotspot's router](Documentation/Recipes.md#run-openwrt-as-your-hotspots-router).
For scripts, see the [command line reference](Documentation/Command-Line.md).

## Screenshots

<table>
  <tr>
    <td width="25%" align="center"><img src="Documentation/resources/gallery/01-main.png" width="100%"><br>Main screen</td>
    <td width="25%" align="center"><img src="Documentation/resources/gallery/02-main-options.png" width="100%"><br>Upstream</td>
    <td width="25%" align="center"><img src="Documentation/resources/gallery/04-devices.png" width="100%"><br>Devices</td>
    <td width="25%" align="center"><img src="Documentation/resources/gallery/07-settings.png" width="100%"><br>Settings</td>
  </tr>
</table>

<table>
  <tr>
    <td width="33%" align="center"><img src="Documentation/resources/openwrt/02-luci-interfaces.png" width="100%"><br>The hotspot in LuCI</td>
    <td width="33%" align="center"><img src="Documentation/resources/openwrt/03-luci-port-forwards.png" width="100%"><br>Port forwards</td>
    <td width="33%" align="center"><img src="Documentation/resources/openwrt/06-adguard-home.png" width="100%"><br>AdGuard Home</td>
  </tr>
</table>

> [!WARNING]
> VirtualAP runs as root and changes your phone's routing and firewall while the hotspot is on.
> The TTL fix hides tethering from your operator, which your mobile plan's terms may not allow.

## Documentation

| Page | What it covers |
|------|----------------|
| [Installation](Documentation/Installation.md) | What you need, installing, the boot module, updating and uninstalling. |
| [Android app guide](Documentation/Usage-Android-App.md) | Every screen and control in the app. |
| [Recipes](Documentation/Recipes.md) | OpenWrt as your router, sharing a VPN, repeating Wi-Fi and more, step by step. |
| [Command line reference](Documentation/Command-Line.md) | Every `virtualap` command and option, for scripts and a root shell. |
| [Troubleshooting](Documentation/Troubleshooting.md) | From the error you see to the fix. |
| [How it works](Documentation/How-It-Works.md) | The routing, IPv6, the bridge, the radio, the files on the phone and the build. |

Developers: [CONTRIBUTING.md](CONTRIBUTING.md) and [DESIGN.md](DESIGN.md).

## Credits

- [hostapd](https://w1.fi/hostapd/), the access point daemon, under the BSD license ([our fork](https://github.com/Droidspaces/hostapd-vap)).
- [dnsmasq](https://thekelleys.org.uk/dnsmasq/doc.html), DHCP and DNS for the hotspot, under the GPL ([our fork](https://github.com/Droidspaces/dnsmasq-vap)).
- [Google Sans Flex](https://fonts.google.com/specimen/Google+Sans+Flex), the typeface of the app, under the [SIL Open Font License](https://openfontlicense.org).
- [JetBrains Mono](https://www.jetbrains.com/lp/mono/), the monospace typeface in the app, under the [SIL Open Font License 1.1](https://scripts.sil.org/OFL).

## License

[GNU General Public License v3.0](./LICENSE). Copyright (C) 2026 [ravindu644](https://github.com/ravindu644) and contributors.
The app is written with the help of an AI assistant.
