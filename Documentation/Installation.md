# Installation

This page takes you from a rooted phone to the VirtualAP main screen, then covers updating and
removing it. What every screen does is in the [Android app guide](Usage-Android-App.md).

## What you need

- **Root.** VirtualAP creates the access point's interface and runs it as root.
- **Android 8.0 or newer.**
- **An ARM phone, 64-bit or 32-bit.** One APK covers both.
- **For Start access point at boot: a root manager with modules,** such as Magisk or KernelSU.
  Any one that runs modules from `/data/adb/modules` gets the boot module. Without one the hotspot works the same,
  you start it yourself after a reboot.
- **For managed mode:** [Droidspaces](https://github.com/ravindu644/Droidspaces-OSS) installed
  and working, and the OpenWrt container from the
  [Droidspaces rootfs releases](https://github.com/Droidspaces/Droidspaces-rootfs-builder/releases)
  installed and running. Setting it up is in the [Recipes](Recipes.md).
- **For the TTL fix:** a kernel with eBPF TC support (built into stock Android GKI kernels)
  or `CONFIG_NETFILTER_XT_TARGET_HL`. The app tests for both and greys the option out when
  neither is available, and the hotspot works the same without it. The
  [full list of options](Troubleshooting.md#ttl-fix-is-greyed-out) is in Troubleshooting.

## Install the app

1. Download the APK from the [latest release](https://github.com/ravindu644/VirtualAP/releases/latest)
   and install it.
2. Open VirtualAP and tap **Get started**. Swipe through the three pages, or skip them, and tap
   **Next**.
3. Tap **Grant root access** and allow VirtualAP when your root manager asks. KernelSU may not
   ask: allow VirtualAP in its superuser list, go back to the app and tap
   **Check again**.
4. The app sets itself up on the "Setting Up VirtualAP" screen. It copies `virtualap`, `hostapd`
   and `dnsmasq` for your phone's arch to `/data/local/virtualap/bin` and installs the boot
   module. When it says "Installation Complete", tap **Done**. There is nothing to flash and no
   reboot.
5. On Android 13 and newer, allow notifications when asked. The running hotspot shows one, with
   a **Stop Access Point** button.

If the setup screen says "Installation Failed", the error is under the title. Tap **Retry**.

You are on the main screen. Enter a network name and a password, pick the upstream and start
the hotspot: the [Android app guide](Usage-Android-App.md) walks through it.

## The boot module

The boot module is what brings the hotspot back after a reboot. Turn on **Start access point
at boot** in Settings, and at every boot the module starts the access point you last saved, the
same way the app would. It shows up in your root manager as "VirtualAP: Boot Service", and its
description there says how the last boot went. The app installs and updates it for you; you never
flash it yourself. The details are in [On the phone](How-It-Works.md#on-the-phone).

## Updating

Install the new APK over the old one. Your settings stay.

When the new version ships different binaries or a new boot module, the app opens the setup
screen again the next time you launch it. It stops a running hotspot first, since a binary that
is running cannot be replaced, then deploys the new ones. Start the hotspot again afterwards.

## Uninstalling

Uninstalling the app removes only the app. The engine, your saved hotspot and its logs stay in
`/data/local/virtualap`, and the boot module stays in `/data/adb/modules/virtualap`. With
**Start access point at boot** on, that module keeps starting the hotspot at every boot, app or
no app. To remove everything:

1. In a root shell, Termux with `su` or `adb shell` then `su`, stop the hotspot and delete
   VirtualAP's files and the boot module:

   ```sh
   /data/local/virtualap/bin/virtualap stop
   rm -rf /data/local/virtualap /data/adb/modules/virtualap
   ```

   Removing "VirtualAP: Boot Service" in your root manager does the same as the second path.
2. Uninstall the app.

---

Next: [Android app guide](Usage-Android-App.md)
