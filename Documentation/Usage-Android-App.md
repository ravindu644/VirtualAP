# Android app guide

The app has one main screen, where you set up the hotspot and start it, and a gear icon in the top
right for **Settings**. This page goes through them in that order, then the Quick Settings tile
and the notification. If the app is not installed yet, start with [Installation](Installation.md).
Step-by-step projects are in [Recipes](Recipes.md), and the same controls for scripts are in the
[Command line reference](Command-Line.md).

## The main screen

<p align="center">
  <img src="resources/gallery/01-main.png" width="30%">
  <img src="resources/gallery/02-main-options.png" width="30%">
</p>

The hotspot's settings in three cards, **Access Point**, **Upstream** and **Advanced**, and a
fourth card on top while it runs. Pull down to refresh. Every field is locked while the hotspot
runs: stop it to change a setting. The app saves what you type as soon as it is valid, so there is
no Save button.

- **Start Access Point**: the bar at the bottom. It stays grey until the network name and password
  are valid. While the hotspot runs it reads **Stop Access Point**, and **Starting…** or
  **Stopping…** while either is underway.
- **View Logs**, the page icon in the top bar: opens the [log sheet](#logs) again.

### The running card

What the hotspot is doing right now. The network name is the title, with **Since** and the time it
came up under it, a **RUNNING** pill, and a QR icon that opens the [Wi-Fi QR code](#wi-fi-qr-code).

- **Gateway**, **Security** and **Band**: the router's address, the security mode, and the band,
  channel and width really in use, which can differ from what you picked (see **Channel**).
- **Upstream**: where clients' traffic goes out, an interface such as `rmnet0` or **Auto**. With a
  container it reads **Managed by** and the container's name.
- **Clients**: how many devices are connected. Tap the number to open [Devices](#devices).
- **DNS**: the servers clients ask for names, or the container's name when it answers them.

### Access Point

- **Network Name (SSID)**: what other devices see in their Wi-Fi list. Up to 32 bytes, which is
  fewer letters in some scripts.
- **Security**: who can join, see the table below.
- **Password (8-63 chars)**: gone when **Security** is **Open**. The eye icon shows or hides it.
- **Band**: **2.4 GHz** or **5 GHz**. Changing it sets **Channel** back to **Auto**.
- **Channel**: **Auto**, or 1 to 11 on 2.4 GHz, 36 to 48 and 149 to 165 on 5 GHz. While the phone
  is on Wi-Fi itself, most chips can only use that network's channel, so the hotspot follows it
  whatever you pick. [The radio](How-It-Works.md#the-radio) has the rules.
- **Channel Width**: **Auto**, **20 MHz** or **40 MHz**, and **80 MHz** on 5 GHz. A width the chip
  or channel cannot do is lowered at start.

| Security | What you get | Use it for |
|---|---|---|
| **Open** | No password, anyone in range can join | A quick test |
| **WPA2-Personal** | A password, and the widest range of devices can join | The default, and the safe pick |
| **WPA2/WPA3-Personal** | WPA3 for devices that have it, WPA2 for the rest | Mixed devices, once you know your phone handles WPA3 |
| **WPA3-Personal** | WPA3 only | New devices only, on a phone that handles WPA3 |

With either WPA3 mode picked, the card warns that some phones bring the hotspot up but their
clients never connect or get no address. If that happens, go back to **WPA2-Personal**.

### Upstream

- **Interface** or **Container**: shows only while a
  [Droidspaces](https://github.com/ravindu644/Droidspaces-OSS) container runs, or one is saved.
- **Upstream Interface**: **Auto (recommended)** follows whatever network the phone uses, mobile
  data or Wi-Fi, but never a VPN. Or pick one interface from the list, shown with its address,
  such as `tun0` to [share a VPN](Recipes.md#share-your-phones-vpn-with-every-device). A saved
  interface that is down stays in the list, and the hotspot uses it when it comes back.
- **Container**: the running container that becomes the hotspot's router. A saved container that
  is not running stays picked, and the start says so in the log.

| Upstream | What you get | Use it for |
|---|---|---|
| **Interface** | VirtualAP hands out addresses, answers DNS and shares the connection itself | Sharing the phone's internet, the simple mode ([routed mode](How-It-Works.md#routed-mode-interface-in-the-app)) |
| **Container** | An OpenWrt container is the router: firewall zones, port forwards, traffic rules, AdGuard Home, LuCI | A real router on the phone ([managed mode](How-It-Works.md#managed-mode--k-container)) |

### Advanced

<p align="center">
  <img src="resources/gallery/03-advanced.png" width="30%">
</p>

- **Gateway IP**: the router's address on the hotspot. Blank means `192.168.42.1`. With a
  container it is the address the container's LAN gets.
- **IPv6 gateway**: with a container only, the container's IPv6 address on the hotspot; devices
  get addresses in its /64. Blank lets the container pick, from its own private prefix.
- **DNS Servers**: the servers VirtualAP asks for clients, separated by commas. Blank means
  `1.1.1.1` and `8.8.8.8`. Hidden with a container, which runs its own.
- **Gateway MAC**: with a container only, the hardware address clients see for their router, from
  the table below. **MAC address** under it shows the one in use while the hotspot runs, and takes
  your own for **Random once** and **Static MAC**.
- **Hide SSID**: the network stays out of Wi-Fi lists, and devices join by typing its name.
- **Protected Management Frames**: **WPA2-Personal** only, since WPA3 turns it on itself. Guards
  against fake disconnect messages; leave it off if older devices fail to connect.
- **TTL fix**: sends clients' traffic the way the phone's own leaves, so the carrier cannot tell
  it is tethered. Grey, with **Not supported by this kernel**, on a kernel that cannot do it.
  [The TTL fix](How-It-Works.md#the-ttl-fix) has the details.
- **IPv6**: on by default. Gives clients IPv6 when the upstream has it. Hidden with a container,
  which runs its own.

| Gateway MAC | What you get |
|---|---|
| **Random every start** | The default. A new address on every start, so devices see a new network each time |
| **Random once** | Picked at random once and kept, so devices see the same network every time. You can type your own |
| **Static MAC** | Starts as the phone's own Wi-Fi MAC. You can type your own |

## Devices

<p align="center">
  <img src="resources/gallery/04-devices.png" width="30%">
</p>

Opened by tapping **Clients** on the running card. It refreshes every 3 seconds while open.

- **Connected**: each device with its name (or **Unnamed device**), its address and its MAC. The
  address and name can take a few seconds to show after a device joins. Tap a row to copy the MAC.
- **Block**: drops the device at once and keeps it out. There is no confirmation, because
  **Unblock** sits right below it.
- **Blocked**: the blocked devices, each with **Unblock**. A block holds that MAC only, so a device
  that changes its MAC can join again; a new password stops that.

While **Only allowed devices can join** is on, the sheet says so, the button reads **Remove** and
takes the device off the allowed list, and the **Blocked** section is gone.

## Wi-Fi QR code

<p align="center">
  <img src="resources/gallery/05-qr.png" width="30%">
</p>

Opened from the QR icon on the running card. Point another phone's camera at it to join without
typing. The name and the password are written under it for devices that cannot scan.

## Logs

<p align="center">
  <img src="resources/gallery/06-logs.png" width="30%">
</p>

Opens on its own at every start and stop and shows what the engine prints, live. It cannot be
closed until the command finishes, and its title reads **Running…** until then. It keeps the last
start or stop only; open it again from the top bar. **[WARN]** and **[ERROR]** lines stand out in
colour, and the **[ERROR]** lines say why a start failed. **Clear logs** empties it, and **Copy
Logs** puts it on the clipboard for an issue report.

## Settings

<p align="center">
  <img src="resources/gallery/07-settings.png" width="30%">
</p>

**Hotspot**

- **Blocked devices**: the list from [Devices](#devices), reachable with the hotspot off, with
  **Add device** and **Unblock**. It reads **Not in use** while only allowed devices can join.
- **Allowed devices**: the devices let in while **Only allowed devices can join** is on, with **Add
  device** and **Remove**.
- **Only allowed devices can join**: keeps everyone else out. It stays grey until **Allowed
  devices** has a device in it, and removing the last one turns it off, since nobody could join.
  Turning it on with other devices connected asks **Only allowed devices?** and lists them; tick
  the ones to keep, and the rest drop off at **Turn on**.
- **Start access point at boot**: starts the saved hotspot when the phone boots, before you unlock
  it. It needs the boot module, which the app installs through your root manager.
- **Keep Wi-Fi awake with screen off**: for phones where a device that joins while the screen is
  off gets no IPv6 until you turn it on again, MediaTek ones mostly. It costs a little battery, and
  it can be changed only while the hotspot is stopped. Why:
  [The monitor](How-It-Works.md#the-monitor).

**Add device** asks for a **MAC address** and a **Name (optional)**. The field takes only 0 to 9
and a to f, and the colons add themselves. It refuses all zeros, the broadcast address and group
addresses, none of which is a device. A device on the other list moves over, keeping its name if
you leave the name blank. Phones use a random MAC for each Wi-Fi network by default, so enter the
one in the device's own Wi-Fi details for this hotspot, not its hardware address. The easy way is
to let the device join once and copy its MAC from [Devices](#devices).

**Appearance**

- **Language**: the app's language, or **System Default**.
- **Follow system theme**, **Dark mode** and **AMOLED mode**: light or dark, and pure black for
  OLED screens. **Dark mode** shows only when **Follow system theme** is off.
- **Dynamic color**: Android 12 and newer, colours from your wallpaper. With it off you pick a
  palette under **Color palette**.

**About**: **About VirtualAP** shows the version, the maintainer and a link to the **Source Code**.

## Quick Settings tile and notification

Add the **VirtualAP** tile from the Quick Settings editor. A tap starts the saved hotspot or stops
the running one, and the tile shows **Starting…**, **Stopping…** or the network's name. With no
valid network name and password saved yet, it says so and opens the app.

While the hotspot runs, a notification shows its name and how many devices are connected, with
**Stop Access Point** to turn it off. Tap it to open the app. The count follows the devices within
a few seconds, with the app open or closed.

## Where the data is

Everything is under `/data/local/virtualap`, outside the app's own storage, so clearing the app's
data loses none of it; only the theme, the palette and the language live in the app.
[On the phone](How-It-Works.md#on-the-phone) has the full list.

- `ap.conf`: the settings on the main screen. Readable by root only, since it holds the password.
- `blocklist`, `allowlist` and `allow_only`: the device lists and the switch from Settings.
- `.boot_mode`: **Start access point at boot**.
- `logs/ap.log`: a timestamped copy of everything the log sheet showed, from the last start on.

## If something goes wrong

- **Clear the app's data** in Android's app settings, then open it: it walks through setup again
  and redeploys its binaries, stopping a running hotspot first. Your settings and lists stay.
- **Copy Logs** in the [log sheet](#logs) after a failed start. The **[ERROR]** lines name the
  cause, and `logs/hostapd.log` and `logs/dnsmasq.log` hold what the two daemons said.
- [Troubleshooting](Troubleshooting.md) goes from the error you see to the fix.

---

Previous: [Installation](Installation.md) | Next: [Recipes](Recipes.md)
