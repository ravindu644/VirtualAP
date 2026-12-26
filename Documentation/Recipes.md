# Recipes

Things to do with VirtualAP, one goal per section, with the taps in order. Each recipe assumes the
app is installed and has root, which [Installation](Installation.md) gets you to. What every button
does is in the [Android app guide](Usage-Android-App.md); the commands behind each recipe are in
the [Command line reference](Command-Line.md).

## Run OpenWrt as your hotspot's router

Real OpenWrt becomes the router of your hotspot, the way it runs on a Wi-Fi router: firewall zones,
port forwards, traffic rules, and its web interface, LuCI. VirtualAP calls this managed mode, and
the app calls it the **Container** upstream. OpenWrt runs in a
[Droidspaces](https://github.com/ravindu644/Droidspaces-OSS) container on the phone's own kernel,
no virtual machine in between.

You need root, Droidspaces installed and working, and its OpenWrt container.

**1. Install the OpenWrt container.** In Droidspaces, tap **+**, then **Repository**, and
**Download** "OpenWrt 24.10 - Minimal (iptables-legacy)", then **Install**. The image comes from
the [official rootfs repository](https://github.com/Droidspaces/Droidspaces-rootfs-builder/releases).
Keep **Network Mode** on **NAT (Default)**, give it a name, and finish the wizard.

**2. Start it.** Tap **Start** on its card. The card reads **RUNNING**.

**3. Hand it the hotspot.** In VirtualAP, pull down on the main screen to refresh. The
**Upstream** card now has an **Interface** | **Container** switch: pick **Container**, then your
container in the **Container** list.

**4. Start it.** Fill in **Network Name (SSID)** and **Password (8-63 chars)**, and tap **Start
Access Point**. The card shows **RUNNING**, with **Upstream** reading "Managed by" and your
container's name, and the **Gateway** address.

**5. Open LuCI.** Join the hotspot from a laptop or another phone and open `http://` and the
gateway address, `http://192.168.42.1` unless you chose another. Log in as `root`. Set a
password under **System**, **Administration** if it has none, since every device on the hotspot
can reach this page. Its status page shows OpenWrt running on your phone's own kernel and CPU.

<p align="center"><img src="resources/openwrt/01-luci-status.png" width="80%"></p>

### What VirtualAP sets up inside OpenWrt

On every start, VirtualAP plugs the hotspot into the container as a network port named `vaplan0`
and configures OpenWrt for it:

- an interface named `vaplan` on `vaplan0`, with the gateway address you chose and a /24
- DHCP for it, handing out `.100` to `.249` for 12 hours
- IPv6: a /64 from OpenWrt's own private prefix, numbered after the subnet (`...:42::/64` for
  `192.168.42.1`), with router advertisements and DHCPv6
- a reload of OpenWrt's firewall, so the hotspot's traffic is masqueraded out of the `wan` zone

<p align="center"><img src="resources/openwrt/02-luci-interfaces.png" width="80%"></p>

The image from the repository puts `vaplan` in a firewall zone named `guest`: hotspot devices
reach the internet, and the router itself only for DHCP, DNS and LuCI, never your other
containers. `wan` is Droidspaces' side of the router, eth0. Your edits in LuCI survive restarts;
VirtualAP rewrites only the `vaplan` settings above.

### What you can do from LuCI

- **Firewall zones** (Network, Firewall): as many as you like. A zone is a group of interfaces
  sharing one policy; move `vaplan` to another zone to change what hotspot devices can reach. The
  hotspot is already a guest network, walled off from your containers by its `guest` zone.
- **Port forwards**: send a port on the router to a device or a container behind it. The one
  below makes Jellyfin, in a Droidspaces container at `192.168.41.10`, answer on the router's port
  8096. Set its source zone to `guest` to open it to the hotspot.

  <p align="center"><img src="resources/openwrt/03-luci-port-forwards.png" width="80%"></p>

- **Traffic rules**: open or close the router's own ports per zone. `Allow-WebUI-Guest` below
  lets hotspot devices reach the gateway on ports 80, 443 and 3000.

  <p align="center"><img src="resources/openwrt/04-luci-traffic-rules.png" width="80%"></p>

- **Connected devices** (Status, Overview): every DHCP lease, with **Set Static** to give a device
  a fixed address and a name.

  <p align="center"><img src="resources/openwrt/05-luci-leases.png" width="80%"></p>

- **Ad blocking for every device**: AdGuard Home from OpenWrt's package feed, or Pi-hole in a
  Droidspaces container behind the same router. AdGuard Home serves its page
  on the gateway, port 3000 here, so it needs a traffic rule like the one above. The two
  `Hijack-DNS` port forwards above send every device's DNS to it, even with a server of its own.

  <p align="center"><img src="resources/openwrt/06-adguard-home.png" width="80%"></p>

- **Bandwidth limits** per device, **DNS servers** for the whole network, and anything else
  OpenWrt offers, from **System**, **Software** or `opkg` in the container's terminal.
- **Your containers on the same router**: Droidspaces' gateway mode puts them on the
  `Containers` interface, on its own zone, or in the hotspot's zone if you want them together.

### Switch to a VPN without restarting anything

OpenWrt's internet comes through Droidspaces, which switches between mobile data, Wi-Fi and a VPN
on the fly. In Droidspaces, set the OpenWrt container's **Upstream Interface** to
`tun0,wlan0,rmnet*` and restart the container. With your VPN off, `tun0` does not exist and the
hotspot leaves through Wi-Fi or mobile data. Start the VPN app: Droidspaces sees `tun0` appear and
moves OpenWrt onto it, and every device on the hotspot is behind the VPN a moment later.

### Windows asks about a new network every time

Each start gives the router's hotspot port a new random MAC, and Windows remembers networks by the
gateway's MAC. In the **Advanced** card, tap the refresh button in **Gateway MAC**: the address it
fills in is kept from then on. The field shows only with the **Container** upstream.

If it doesn't work:

- **No Container switch on the Upstream card.** No container is running. Start it in Droidspaces
  and pull down to refresh. With one saved but stopped, the log says `Container '<name>' is not
  running - start it first.`
- **Devices join but get no internet.** Check the container has internet first, in its terminal.
  A container built elsewhere may lack OpenWrt's iptables firewall: the log then says to run
  `opkg update && opkg install iptables-zz-legacy firewall` inside it.
- **LuCI does not load.** Use `http://`, and the address the **Gateway** row shows.

From a root shell, with the container named `OpenWrt`:

```sh
/data/local/virtualap/bin/virtualap start -s MyHotspot -p 'a long password' -K OpenWrt
/data/local/virtualap/bin/virtualap start -K OpenWrt -m 02:1a:2b:3c:4d:5e   # a fixed gateway MAC
```

## Share your phone's VPN with every device

Every device on the hotspot goes through the VPN running on your phone, with nothing to install
on the TV, the console or the laptop.

**1. Start your VPN app.** Its interface, usually `tun0`, now exists.

**2. Pick it.** In the **Upstream** card, pick `tun0` in **Upstream Interface**, after choosing
**Interface** if the card has the **Interface** | **Container** switch. **Auto (recommended)**
never picks a VPN, so it has to be chosen by name.

**3. Start the hotspot.** The running card's **Upstream** row reads `tun0`.

While the VPN is off, hotspot devices get no internet at all, rather than leaking out through
mobile data; they are back online as soon as `tun0` returns. For a VPN that switches itself on and
off with a fallback, use the [OpenWrt recipe](#switch-to-a-vpn-without-restarting-anything).

If it doesn't work: `tun0` is not in the list until the VPN runs. Start the VPN and pull down on
the main screen to refresh.

From a root shell, the VPN first and Wi-Fi when it is down:

```sh
/data/local/virtualap/bin/virtualap start -o tun0,wlan0
```

## Repeat a Wi-Fi network

Stay connected to a Wi-Fi network and rebroadcast it as your own hotspot.

**1. Connect the phone to the Wi-Fi network** as usual.

**2. Leave Upstream on Auto (recommended).** Auto follows the network Android uses, Wi-Fi here.
Pick `wlan0` instead to keep the hotspot off mobile data when the Wi-Fi drops.

**3. Pick the band the Wi-Fi is on, and leave Channel on Auto.** Most phone chips can only
broadcast on the channel they are connected on, so the hotspot follows it.

**4. Start the hotspot.** The **Band** row on the running card shows the band and the channel it
took.

If it doesn't work:

- **The hotspot came up on 2.4 GHz.** The Wi-Fi is on a 5 GHz DFS channel (52 to 144), where a
  phone cannot broadcast, and the log says `Falling back to 2.4GHz`. The
  [radio section](How-It-Works.md#the-radio) explains why.
- **5 GHz will not start while the Wi-Fi is on 2.4 GHz.** Pick **2.4 GHz**.

From a root shell: `/data/local/virtualap/bin/virtualap start -o wlan0 -b 5`

## Keep a fixed gateway address

The gateway is the hotspot's address, the one devices send everything to. It stays the same on
every start, so port forwards, static leases and saved SSH targets keep working. Choose your own
when the default clashes with another network you use.

**1. Type it in Gateway IP** in the **Advanced** card, for example `192.168.100.1`. Blank means
`192.168.42.1`. Devices get addresses in the same /24.

**2. Start the hotspot.** The **Gateway** row on the running card shows it. With the
**Container** upstream, it is also OpenWrt's `vaplan` address.

From a root shell: `/data/local/virtualap/bin/virtualap start -g 192.168.100.1`

## Hide tethering from your operator

Some operators spot tethered devices by their packets' TTL, a counter each router takes one off.
The **TTL fix** sends your devices' traffic out with the same TTL as the phone's own.

**1. Turn on TTL fix** in the **Advanced** card. When it reads "Not supported by this kernel", the
kernel lacks it and the hotspot works the same without it.
[The TTL fix](How-It-Works.md#the-ttl-fix) has the details.

**2. Start the hotspot.** The log shows `TTL fix : forwarded packets leave with TTL 64 (eBPF)`
(or `(iptables)` on kernels using the iptables fallback).

From a root shell, `caps` prints `ttl=1` when the kernel has it:

```sh
/data/local/virtualap/bin/virtualap caps
/data/local/virtualap/bin/virtualap start -T 1
```

## Let only your own devices join

Anyone without the password is already out; this keeps out a device that has it, too.

**1. Find a device's MAC address.** With it connected, tap the **Clients** count, then the device,
to copy its address. Phones use a different random address for each network, so the one that
counts is the one in its Wi-Fi details for this hotspot.

**2. Add it.** Open Settings (the gear), **Allowed devices**, **Add device**, paste the address,
give it a name if you like, and tap **Add**.

**3. Turn on Only allowed devices can join.** It is greyed out until the list has a device. If
others are connected, a dialog lists them: tick yours, and tap **Turn on**. The rest drop off.

If it doesn't work: a phone that changes its random address falls off the list. Add the new one,
or turn off the random address for this network on that phone.

From a root shell:

```sh
/data/local/virtualap/bin/virtualap allow 02:1a:2b:3c:4d:5e laptop
/data/local/virtualap/bin/virtualap allow-only on
```

## Bring the hotspot back after a reboot

**1. Turn on Start access point at boot** in Settings. It starts the hotspot you last saved.

**2. With the Container upstream, start the container at boot too:** turn on **Run at Boot** in
its Droidspaces settings. VirtualAP waits for it for a short while and skips the start if it never
comes up; [On the phone](How-It-Works.md#on-the-phone) has the timings.

**3. Reboot.** The hotspot comes up without unlocking the phone, and the running notification
shows once you unlock it.

If it doesn't work: this needs a root manager with modules, such as Magisk or KernelSU,
whose boot module runs the start. What it did on the
last boot is in `/data/local/virtualap/logs/boot-module.log`.

From a root shell: `echo 1 > /data/local/virtualap/.boot_mode`

---

Previous: [Android app guide](Usage-Android-App.md) | Next: [Command line reference](Command-Line.md)
