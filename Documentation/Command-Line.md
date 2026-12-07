# Command line reference

This page is for running the hotspot from a root shell, a script, or Termux with `su`. The app
drives the same binary with the same commands, so anything here matches what the app does. For
the screens, read the [Android app guide](Usage-Android-App.md); for complete projects, see the
[recipes](Recipes.md).

The app installs the engine at `/data/local/virtualap/bin/virtualap` on first launch. It is not on
`PATH`, so call it by its full path. Every command except `help` needs root: from `adb shell` or
Termux, pass the command to `su -c`, or run `su` first and type the rest in that root shell:
`su -c '/data/local/virtualap/bin/virtualap status'`.

```
virtualap <start|stop|status|clients|interfaces|caps> [options]
virtualap <block|allow> <mac> [name]
virtualap <unblock|disallow> <mac>
virtualap <blocked|allowed>
virtualap allow-only [on|off]
virtualap help
```

The command comes first, then the options, then any argument: `virtualap start -s Home -p
secret123`. `-h`, `--help`, `help` and no arguments at all print the usage and need no root.

## Commands

| Command | What it does |
|---------|--------------|
| [`start`](#start) | Starts the hotspot, or restarts it when one is running. |
| [`stop`](#stop) | Stops the hotspot. |
| [`status`](#status) | Says whether the hotspot is up, with its settings, as `key=value` lines. |
| [`clients`](#clients) | Lists the connected devices. |
| [`interfaces`](#interfaces) | Lists the connections the hotspot can share. |
| [`caps`](#caps) | Says what the Wi-Fi chip and kernel can do. |
| [`block`, `unblock`, `blocked`](#block-unblock-blocked) | Keeps devices off the hotspot. |
| [`allow`, `disallow`, `allowed`](#allow-disallow-allowed) | Keeps the list of allowed devices. |
| [`allow-only`](#allow-only) | Lets only the allowed devices join. |

## How it works

- **`ap.conf` comes first.** Every command reads the saved settings in
  `/data/local/virtualap/ap.conf`, the ones the app shows. See [ap.conf](#apconf).
- **Flags win for one run.** A flag overrides its `ap.conf` key for that command only and is
  never written back, so the app and the next plain `start` still use the saved value.
- **Two modes.** Routed mode, **Interface** in the app, is the default: VirtualAP gives out
  addresses and shares the upstream itself. Managed mode, **Container** in the app, starts with
  `-K` and hands the hotspot's network to a Droidspaces container, usually OpenWrt, which
  becomes the router.
- **The monitor stays.** `start` returns once the hotspot is up and leaves a `virtualap` process
  behind that follows upstream changes and repairs what Android flushes, until `stop`. See
  [The monitor](How-It-Works.md#the-monitor).

## start

```
virtualap start                          # with the saved settings
virtualap start -s Home -p secret123     # override the name and password for this run
virtualap start -K OpenWrt               # managed mode, with a running container
```

Checks the settings, stops any hotspot already running, and brings up a new one. Its progress
prints as it happens and goes to `logs/ap.log`, which each start empties first.

| Flag | `ap.conf` key | Default | Value |
|------|---------------|---------|-------|
| `-s` | `SSID` | none, required | The network name. |
| `-p` | `PASSWORD` | none | 8 to 63 characters. Not needed with `-A open`. |
| `-o` | `UPSTREAM` | `auto` | Interfaces to share, comma-separated, first choice first. Routed mode only. |
| `-b` | `BAND` | `2` | `2` for 2.4 GHz, `5` for 5 GHz. |
| `-c` | `CHANNEL` | empty, auto | A channel number: 1 to 14 on 2.4 GHz, 36 and up on 5 GHz. |
| `-W` | `WIDTH` | `auto` | `auto`, `20`, `40` or `80` MHz. |
| `-g` | `IP_GW` | `192.168.42.1` | The gateway address; the hotspot's network is its /24. Empty means the default. |
| `-d` | `DNS_SERVERS` | empty, `1.1.1.1,8.8.8.8` | IPv4 DNS servers, comma-separated. Routed mode only. |
| `-w` | `PHY_IFACE` | `wlan0` | The phone's own Wi-Fi interface. |
| `-H` | `HIDDEN` | `0` | `1` hides the network name. |
| `-A` | `SECURITY` | `wpa2` | `open`, `wpa2`, `wpa2wpa3` or `wpa3`. |
| `-M` | `PMF` | `0` | `1` turns on Protected Management Frames for `wpa2`. |
| `-K` | `CONTAINER` | empty, routed | A running Droidspaces container's name: managed mode. |
| `-u` | `USB_TETHER` | `0` | `1` puts the phone's USB port on the managed LAN, so a connected computer is a client of the container. |
| `-m` | `GW_MAC` | empty, random | Managed mode: the MAC of the container's hotspot port. |
| `-T` | `TTL_FIX` | `0` | `1` turns on the TTL fix. |
| `-6` | `IPV6` | `1` | `0` turns off IPv6 for the clients. Routed mode only. |

A value holds up to 255 bytes and no line breaks. `start` refuses a missing SSID, a password of
the wrong length, a gateway that is not an IPv4 address or ends in `.0` or `.255`, and a DNS entry
that is not an IPv4 address. A channel that does not fit the band is dropped with a warning and
picked automatically.

### Choosing the upstream

With `-o auto`, VirtualAP shares whatever network the phone is using right now, and moves to the
next one when that changes, Wi-Fi to mobile data included. `-o rmnet_data1,wlan0` shares only
those, the first one that is up and has a route winning, and cuts the clients off rather than use
anything else. [`interfaces`](#interfaces) lists the names it accepts. A hotspot with no upstream
still comes up and picks one when it appears. Details: [Routed
mode](How-It-Works.md#routed-mode-interface-in-the-app).

### Managed mode with -K

`-K <container>` gives the hotspot's network to a Droidspaces container that is already running.
VirtualAP serves no addresses and does no NAT; the container is the router. An OpenWrt container
is set up for you: it gets a `vaplan` interface on `vaplan0` at the `-g` address, with DHCP, and
then its firewall zones, port forwards and LuCI apply to the hotspot. Any other container gets
the `vaplan0` interface and configures it itself. `-o`, `-d` and `-6` do nothing here.

The container's port gets a new random MAC on every start unless `-m` pins one. Pin it when a
client, Windows for one, keys its network profile on the gateway's MAC. `stop` leaves the
container running. Details: [Managed mode](How-It-Works.md#managed-mode--k-container).

With `-u 1`, the phone's USB port joins the same LAN: the USB gadget gets an NCM function (RNDIS
where Samsung's 4.x `f_ncm` cannot take a second instance), its `ncm0` or `rndis0` interface is
added to `vap-br0`, and a computer connected by USB gets its address from the container just
like a Wi-Fi client. The kernel and the host both need NCM or RNDIS; `caps` prints `usb=1` when
the phone side can do it, and the app greys the option out otherwise. Turn
Android's own **USB tethering** off: the two would otherwise put separate DHCP servers and
subnets on the same USB interface.

### Security and PMF

`wpa2` is WPA2-Personal, and `-M 1` adds Protected Management Frames to it. `wpa2wpa3` lets WPA2
and WPA3 devices join side by side and turns PMF on whatever `-M` says. `wpa3` is WPA3 only and
requires PMF. `open` needs no password and has no encryption.

### Band, channel and width

Most phone chips can broadcast only on the channel the phone's own Wi-Fi is connected to, so a
hotspot on the same band follows that channel, and a `-c` that disagrees is replaced with a
warning. With no Wi-Fi connection and no `-c`, 2.4 GHz starts on channel 6 and 5 GHz on 36.
When the phone's Wi-Fi sits on a DFS channel (52 to 144), a 5 GHz hotspot falls back to 2.4 GHz.

`-W auto` takes the widest the chip and channel allow on 5 GHz, up to 80 MHz, and 20 MHz on
2.4 GHz, where 40 is used only when you ask for `-W 40`. A width the chip cannot do is lowered
with a warning; [`caps`](#caps) shows what it can. Details: [The
radio](How-It-Works.md#the-radio).

### IPv6

With `-6 1`, clients get IPv6 when the upstream has a global IPv6 address: NAT66 on a private
prefix when the kernel supports it, the upstream's own /64 otherwise. When neither works, the
hotspot stays IPv4-only and the log says why. In managed mode the container hands out IPv6
instead. Details: [IPv6](How-It-Works.md#ipv6).

### TTL fix

`-T 1` makes the clients' packets leave with TTL 64, the way the phone's own do, for carriers that
count hotspot devices by TTL. It needs the kernel's TTL target; [`caps`](#caps) prints `ttl=1`
when it is there, and a start without it carries on without the fix. Details: [The TTL
fix](How-It-Works.md#the-ttl-fix).

## stop

```
virtualap stop
```

Stops the monitor, `hostapd` and `dnsmasq`, and removes everything the start added. It succeeds
when nothing was running too.

## status

```
virtualap status
```

One `key=value` per line. The first four are always there:

- `running`: `1` when the hotspot is up, `0` otherwise.
- `mode`: `routed`, or `bridged` for managed mode.
- `dnsmasq`: `running` or `dead` in routed mode, `container` in managed mode.
- `clients`: how many devices are connected, counting only those that got past the password.
  In managed mode a USB client is counted too.

In managed mode two more keys follow `clients`: `usb` is `1` when the USB port is set up on the
LAN, and `usb_native` is `1` while Android's own USB tethering still holds `ncm0`.

While the hotspot runs, `width` (the MHz the radio really uses) and `security` (`open`, `wpa2`,
`wpa2wpa3` or `wpa3`) follow, then the running hotspot's own record: `ssid`, `band`, `channel`,
`gateway` and `started` (when it came up) in both modes; `upstream` (what `-o` asked for),
`upstream_iface` (the interface in use, empty while there is none), `upstream_table` (its routing
table, `0` while there is none) and `dns_servers` in routed mode; `container` and `gw_mac` in
managed mode. With no hotspot, the output ends with the configured `gateway`.

```
running=1
mode=bridged
dnsmasq=container
clients=1
width=80
security=wpa2
container=OpenWrt
gw_mac=02:11:22:33:44:55
band=5
channel=36
ssid=Home
gateway=192.168.100.1
started=2026-12-03 17:30:55
```

## clients

```
virtualap clients    # one line per device: mac ip name
```

`-` stands for what is not known: a device that sent no hostname, or one that has not used the
network yet. Prints nothing when the hotspot is off. A line looks like
`aa:bb:cc:dd:ee:01 192.168.42.23 laptop`. In managed mode a USB client is listed beside the
Wi-Fi clients, from the container's ARP table and DHCP leases.

## interfaces

```
virtualap interfaces    # one line per interface: name:address
```

The interfaces with a route to the internet, sorted by name: what `-o` accepts. One with no IPv4
address prints `no-ip`, for example `rmnet2:no-ip` beside `wlan0:192.168.1.20`. The hotspot's,
Droidspaces' and USB Arsenal's own interfaces are left out.

## caps

```
virtualap caps    # reads the -w interface, wlan0 by default
```

- `ht40`: `1` when the chip can use 40 MHz on 5 GHz.
- `vht`: `1` when it can use 80 MHz on 5 GHz.
- `ttl`: `1` when the kernel has the TTL target that `-T` needs.
- `usb`: `1` when the USB gadget can carry an NCM or RNDIS client port for `-u`.
- `mac`: the phone's factory Wi-Fi MAC, which the app offers for `-m`. Empty when it cannot be
  read.

## block, unblock, blocked

```
virtualap block aa:bb:cc:dd:ee:01 laptop    # keep a device off, with an optional name
virtualap unblock aa:bb:cc:dd:ee:01         # let it back on
virtualap blocked                           # one line per device: mac name
```

A MAC is six colon-separated pairs of hex digits, in either case; all zeros and group addresses
are refused. A name is one word of up to 63 printable characters, otherwise it is left out, and
`blocked` prints `-` in its place. A blocked device that is connected is dropped at once. The
list keeps across restarts and works with the hotspot off: the next start reads it. Blocking a
device takes it off the allowed list.

Phones use a random MAC for each network by default, so block the one shown in
[`clients`](#clients) or in the device's Wi-Fi details for this hotspot. How the lists work:
[The radio](How-It-Works.md#the-radio).

## allow, disallow, allowed

```
virtualap allow aa:bb:cc:dd:ee:02 phone    # add a device to the allowed list
virtualap disallow aa:bb:cc:dd:ee:02       # take it off
virtualap allowed                          # one line per device: mac name
```

The same rules as the blocked list. The allowed list does nothing on its own; [`allow-only
on`](#allow-only) puts it to work. Allowing a device takes it off the blocked list.

## allow-only

```
virtualap allow-only        # prints on or off
virtualap allow-only on     # only the allowed devices can join; others are dropped
virtualap allow-only off    # every device not blocked can join again
```

`on` is refused while the allowed list is empty, and taking the last device off the list turns
it `off`, since nobody could join otherwise.

## ap.conf

`/data/local/virtualap/ap.conf` holds one `KEY='value'` line per setting, with the keys from the
[start](#start) table. The app writes it whenever its form is valid and before each start; the
engine only reads it. It holds the Wi-Fi password, so only root can read it. A line looks like
`SSID='Home'`; a `'` inside a value is written `'\''`, as in a shell. Unknown keys are skipped.
Edit it by hand only with the app closed, since the app's next save replaces it.

## Examples

```bash
# A 5 GHz hotspot on the saved settings, sharing mobile data only
virtualap start -b 5 -o rmnet_data1

# An open guest network for this run, IPv6 off
virtualap start -s Guest -A open -6 0

# Hand the hotspot to a running OpenWrt container, gateway 192.168.100.1,
# with the USB port on the same LAN
virtualap start -K OpenWrt -g 192.168.100.1 -u 1

# Keep one device out, then let only two in, and see who is on it
virtualap block aa:bb:cc:dd:ee:01 tv
virtualap allow aa:bb:cc:dd:ee:02 phone
virtualap allow aa:bb:cc:dd:ee:03 laptop
virtualap allow-only on
virtualap clients

virtualap stop
```

## Where things are

Everything lives under `/data/local/virtualap`: the binaries, `ap.conf`, the device lists, the
running hotspot's state and the logs. The full list is in [On the
phone](How-It-Works.md#on-the-phone). The log to read after a failed start is `logs/ap.log`,
with `logs/hostapd.log` and `logs/dnsmasq.log` beside it.

## Exit codes

| Code | Meaning |
|------|---------|
| `0` | Success. `stop` with nothing running, and `status`, `clients` and `caps`, always exit `0`. |
| `1` | Not root, an unknown command or option, a refused setting, a start that failed, a bad MAC, `allow-only on` with an empty list, a list file that could not be read or written, `interfaces` with no netlink socket, or another start or stop that held on for 30 seconds. |

A block or allow that the running hotspot did not accept also exits `1`, but the list file is
changed, so the next start applies it. Errors print with an `[ERROR]` tag and warnings with
`[WARN]`, on standard output.

---

Previous: [Recipes](Recipes.md) | Next: [Troubleshooting](Troubleshooting.md)
