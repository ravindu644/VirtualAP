# Troubleshooting

Each entry starts with what you see, in the app or in its log (the page icon on the first
card of the main screen), then the cause and the fix. If yours is not here, see
[Getting help](#getting-help).

## "Root access denied" or "Installation failed"

Your root manager refused VirtualAP: allow it there, tap **Restart the app**, then **Grant root
access**. On **Installation failed**, the line under the title is what the root shell printed while
copying the binaries to `/data/local/virtualap`. Tap **Try again**, and open an issue with that line
if it comes back.

## The hotspot is not on the band or channel you picked

**Symptom.** You picked **5 GHz**, the hotspot comes up on 2.4 GHz, and the log shows
`STA is on 5GHz DFS channel 100 - AP cannot beacon there. Falling back to 2.4GHz.` or
`Channel still NO-IR after setting country - falling back to 2.4GHz channel 6.` Or the channel
you picked is ignored: `Requested channel 11 but STA is on 1 - using 1 (same-channel concurrency).`

**Cause.** Most phone chips run the hotspot only on the channel the phone's own Wi-Fi is
connected to, and a network on a DFS channel (52 to 144) rules 5 GHz out. Samsung's Broadcom
firmware sometimes stays in a world region that forbids 5 GHz; VirtualAP sets the country
first, and falls back when that did not help. Details in [The radio](How-It-Works.md#the-radio).

**Fix.** Connect the phone to a 2.4 GHz network, or a 5 GHz one on channel 36 to 48 or 149 and
above, or turn its Wi-Fi off and share mobile data. With no Wi-Fi connection the channel is
yours to choose.

## The hotspot does not start with the phone's Wi-Fi off

**Symptom.** `Failed to create ap0: wlan0 is down, the Wi-Fi chip is off.`

**Cause.** VirtualAP does not power the Wi-Fi chip, Android does. With Wi-Fi off Android keeps
the chip on only while **Wi-Fi scanning** is on, and that needs **Location**. Details in
[The radio](How-It-Works.md#the-radio).

**Fix.** In the phone's Settings, under **Location**, turn on **Location** and, in **Location
services**, **Wi-Fi scanning**. Or turn Wi-Fi on. Then start the hotspot again.

## "hostapd failed to start", or the hotspot stops seconds after starting

**Cause.** The Wi-Fi chip refused the band, channel or width. `hostapd`, the program that runs
the access point, writes the reason to `/data/local/virtualap/logs/hostapd.log`, also when the
firmware refuses late and kills it after the start said it was running.

**Fix.** Set **Band** to **2.4 GHz**, **Channel** and **Channel width in MHz** to **Auto**.
`STA is on 2.4GHz (channel 6) - 5GHz AP would need different-band concurrency` means the chip
may not run 5 GHz while its Wi-Fi is on 2.4 GHz. `Failed to create ap0 - chip/driver may not
support AP mode.` means the driver refused the hotspot interface itself, which VirtualAP cannot
work around.

## Devices connect but have no internet

**Symptom.** `No upstream network. Clients have no internet until one appears` or
`No upstream: none of 'tun0' is up with a route.`

**Cause.** The phone has no network to share yet. On **Auto (recommended)** VirtualAP takes the
first one that comes up and logs `Upstream: <interface>`. With an interface picked under
**Upstream interface**, it waits for that one and never sends the traffic anywhere else.

**Fix.** Wait, connect the phone to a network, or pick **Auto (recommended)**.

**The phone has internet and the devices do not?** Some networks, often public Wi-Fi that lets
devices in by MAC address, send everything with TTL 1, which the phone takes for itself but
cannot pass on. Turn on **TTL fix** under **Advanced** and start the hotspot again. It
works in routed mode on kernels where the TTL fix uses eBPF, the log's `TTL fix : ... (eBPF)`.
[The TTL fix](How-It-Works.md#the-ttl-fix) has the details.

**Not through your VPN?** Auto never picks a VPN. Pick its interface, usually `tun0`, under
**Upstream interface**; it is listed only while the VPN is connected. In managed mode the
container's upstream is set in Droidspaces.

## Devices that join with the screen off get no IPv6

**Symptom.** A device that connects while the phone's screen is off has IPv4 only, and gets its
IPv6 address the moment you turn the screen on. Seen on MediaTek phones.

**Cause.** At screen off Android puts the Wi-Fi driver into a power saving mode, and on these
phones the hotspot is put there with it and stops hearing what a new device sends to ask for
IPv6.

**Fix.** Stop the hotspot, turn on **Keep Wi-Fi awake with screen off** in
[Settings](Usage-Android-App.md#settings), and start it again.

## Managed mode: devices get an address but no internet

**Symptom.** `OpenWrt is using nftables/fw4 - make sure 'vaplan0' sits in a masqueraded
firewall zone.` or `OpenWrt has no iptables-legacy and no working nftables.`

**Cause.** VirtualAP gives OpenWrt the hotspot's LAN as the interface `vaplan` on `vaplan0`,
and OpenWrt's firewall has to send it out. Most Android kernels cannot run the newer nftables
firewall.

**Fix.** For the first, add `vaplan` in LuCI, **Network**, **Firewall**, to a zone that forwards
to `wan` with masquerading. For the second, run what the log prints, inside the container:

```sh
opkg update && opkg install iptables-zz-legacy firewall
```

## Managed mode: your container is not in the list

The **Container** option lists only containers Droidspaces reports running. Start it in
Droidspaces, then pull down on VirtualAP's main screen. A start can also stop with:

- `Container '<name>' is not running - start it first.` Start it in Droidspaces.
- `Container '<name>' shares the host's network - it has no LAN port to give.` Switch it to
  NAT mode in Droidspaces.

## Managed mode: LuCI does not open

From a device on the hotspot, open `http://` and the **Gateway IP** from **Advanced**,
`192.168.42.1` when it is blank. The log should show
`Provisioning OpenWrt LAN (<gateway>) on vaplan0...`. Without it, the container is not OpenWrt,
and it has to set `vaplan0` up itself. `OpenWrt provisioning hit issues - check the container.`
means the setup stopped partway: restart the hotspot, and open an issue if it repeats.

## Windows sees a new network every start

In managed mode a blank **Gateway MAC** means a new random one on every start, and Windows
remembers a network by its gateway's MAC. Tap the refresh button in that field, under
**Advanced**, to keep one. `Could not set the gateway MAC to ..., keeping a random one.` or `... is the
hotspot radio's own` means that address was refused: type another.

## Devices fail to connect with WPA3

Some phones bring the hotspot up with WPA3 but clients fail to connect or get no address, seen
on Samsung's Broadcom firmware, and older devices may not join at all. Set **Security** to
**WPA2-Personal**. If an older device still cannot connect, turn **Protected Management
Frames** off.

## "TTL fix" is greyed out

It reads **Not supported by this kernel**, or the log shows `TTL fix is not available: the
kernel lacks both eBPF TC and the iptables TTL target.` The kernel supports neither eBPF TC
ingress filtering nor the iptables TTL target ([The TTL fix](How-It-Works.md#the-ttl-fix));
`TTL fix: no IPv6 hop limit target` means the iptables fallback is active without IPv6
mangle support. There is no fix in the app, and the hotspot works the same without it.

Stock Android GKI kernels work out of the box through eBPF TC, which needs:

```
CONFIG_BPF_SYSCALL=y
CONFIG_NET_CLS_ACT=y
CONFIG_NET_SCH_INGRESS=y
CONFIG_NET_CLS_BPF=y
```

On older kernels without eBPF TC, the iptables fallback needs:

```
CONFIG_IP_NF_MANGLE=y
CONFIG_IP6_NF_MANGLE=y
CONFIG_NETFILTER_XT_TARGET_HL=y
```

`CONFIG_NETFILTER_XT_TARGET_HL` adds both targets, `TTL` for IPv4 and `HL` for IPv6. An older
config may set `CONFIG_IP_NF_TARGET_TTL` instead, a compatibility alias that selects it.
Without `CONFIG_IP6_NF_MANGLE` the iptables fallback works for IPv4 only.

## The hotspot did not come back after a reboot

**Start access point at boot** needs the boot module, which only a root manager with modules
(Magisk or KernelSU) runs. It waits up to 25 seconds for the Wi-Fi interface and, in managed
mode, 25 more for the container, and skips the start if either is missing. Its description in
the root manager says what happened (`Start skipped, <what> did not come up`, or `Access point
did not start at boot, see boot-module.log`), and `logs/boot-module.log` has the steps. If the
container takes longer than that to boot, start the hotspot from the app.

## A blocked device still joins

A block holds one MAC address, and phones use a random one for each Wi-Fi network by default,
so a device that changes it gets past the block, and off **Allowed devices** the same way. Add
the address in the device's Wi-Fi details for this hotspot, not its hardware address. To keep
it out for good, change the password.

## Getting help

1. Open the log sheet and tap **Copy** right after the problem.
2. Collect `/data/local/virtualap/logs/`: `ap.log` (what the app showed, reset on each start),
   `hostapd.log`, `dnsmasq.log` and `boot-module.log`. Each is described in
   [On the phone](How-It-Works.md#on-the-phone).
3. Open a [GitHub issue](https://github.com/ravindu644/VirtualAP/issues) with them attached,
   your Android version, the mode (interface or container) and the settings you changed.

A security problem goes to the maintainer privately, see [Security](../CONTRIBUTING.md#security).

---

Previous: [Command line reference](Command-Line.md)
