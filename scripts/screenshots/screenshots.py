#!/usr/bin/env python3
"""
Take the app guide's screenshots from a phone over USB ADB, cover what is private, and draw a
plain status bar over the phone's own.

    python3 scripts/screenshots/screenshots.py                  # what the hotspot's state allows
    python3 scripts/screenshots/screenshots.py 01-main 05-qr    # only these
    python3 scripts/screenshots/screenshots.py --out /tmp/shots

Set the phone up first: the app installed, in English and dark, on its default Broccoli palette,
with an OpenWrt container as the upstream. Then run it twice:

  hotspot running, one device joined   01-main to 06-logs
  hotspot stopped                      07-settings, whose Keep Wi-Fi awake is grey while it runs

It only taps inside the app and changes no setting. Every MAC address and the Wi-Fi password are
covered, and the QR code is replaced with noise: blurring it would still let a guessed password be
checked against it. Look at the pictures before committing them all the same.

Writes Documentation/resources/gallery. Needs adb with root on the phone, Chromium or Chrome on
PATH (or CHROME_BIN). The clock's font is the app's own, from res/font. The README hero does not
use these: scripts/readme-hero/screen.html draws the main screen for it.
"""

import argparse
import base64
import os
import re
import shlex
import shutil
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET
from collections import namedtuple

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
FONT = os.path.join(ROOT, "Android/app/src/main/res/font/google_sans_flex_semibold.ttf")
GALLERY = os.path.join(ROOT, "Documentation/resources/gallery")
STRINGS = os.path.join(ROOT, "Android/app/src/main/res/values/strings.xml")
PKG = "com.virtualap.app"
VIRTUALAP = "/data/local/virtualap/bin/virtualap"
DUMP = "/data/local/tmp/virtualap-ui.xml"
MAC = re.compile(r"\b[0-9A-Fa-f]{2}(?::[0-9A-Fa-f]{2}){5}\b")

Node = namedtuple("Node", "text cls x0 y0 x1 y1")


def die(msg):
    sys.exit(f"error: {msg}")


# Chromium, shared with luci.py and readme_hero.py

def chromium():
    for n in (os.environ.get("CHROME_BIN"), "chromium", "chromium-browser", "google-chrome",
              "google-chrome-stable", "chrome"):
        if n and shutil.which(n):
            return shutil.which(n)
    die("needs Chromium or Chrome on PATH, or CHROME_BIN")


def render(url, png, width, height, flag="--virtual-time-budget=10000"):
    """Headless Chromium screenshot. The virtual time budget lets the web fonts arrive first."""
    if os.path.exists(png):
        os.remove(png)
    with tempfile.TemporaryDirectory() as profile:
        subprocess.run([chromium(), "--headless=new", "--hide-scrollbars", f"--window-size={width},{height}",
                        f"--user-data-dir={profile}", "--force-device-scale-factor=1",
                        flag, f"--screenshot={png}", url],
                       check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    if not os.path.exists(png):
        die(f"Chromium wrote no {png}")


# The phone

def adb(*args):
    r = subprocess.run(["adb", *args], capture_output=True)
    if r.returncode:
        die(f"adb {args[0]}: {r.stderr.decode(errors='replace').strip() or 'failed'}")
    return r.stdout


def shell(cmd):
    return adb("shell", cmd).decode(errors="replace")


def string(name):
    """The English text of a label, so a renamed one is still found."""
    for e in ET.parse(STRINGS).getroot().iter("string"):
        if e.get("name") == name:
            return e.text.replace("\\'", "'")
    die(f"strings.xml has no {name}")


def touch(cmd):
    """An input event, only while the app is in front: a tap must never land in another app."""
    if not re.search(r"mCurrentFocus=.*\b" + re.escape(PKG) + "/", shell("dumpsys window")):
        die("VirtualAP is not in front on the phone, so nothing was tapped")
    shell("input " + cmd)


def nodes():
    """Everything on screen that has a text or a description, top to bottom as the app has it."""
    xml = shell(f"rm -f {DUMP}; uiautomator dump {DUMP} >/dev/null 2>&1; cat {DUMP}; rm -f {DUMP}")
    if "<hierarchy" not in xml:
        die("uiautomator gave no dump. Another automation tool may be holding it")
    out = []
    for e in ET.fromstring(xml[xml.index("<"):]).iter("node"):
        text = e.get("text") or e.get("content-desc")
        if text:
            out.append(Node(text, e.get("class").split(".")[-1], *map(int, re.findall(r"\d+", e.get("bounds")))))
    return out


def find(text, screen=None):
    return next((n for n in (nodes() if screen is None else screen) if n.text == text), None)


def tap(name):
    n = find(string(name))
    if not n:
        die(f"no '{string(name)}' on screen")
    touch(f"tap {(n.x0 + n.x1) // 2} {(n.y0 + n.y1) // 2}")
    time.sleep(3)


class Phone:
    def __init__(self):
        self.width, self.height = map(int, re.findall(r"(\d+)x(\d+)", shell("wm size"))[-1])
        self.dp = int(re.findall(r"\d+", shell("wm density"))[-1]) / 160

    def drag(self, dy, ms=1200):
        """Slow enough that the page stops where the finger does. Positive scrolls down the page."""
        x, mid = self.width // 2, self.height * 11 // 20
        touch(f"swipe {x} {mid + dy // 2} {x} {mid - dy // 2} {ms}")
        time.sleep(1.5)

    def fling(self, way):
        for _ in range(3):
            self.drag(way * self.height // 2, 200)


# The shots. Each leaves the screen ready, and says whether Back has to close something after it

def main_top(phone):
    phone.fling(-1)


def main_options(phone):
    phone.fling(-1)
    # In steps: a longer one would start on the Start button, which does not scroll
    for _ in range(3):
        phone.drag(px(phone, 220))
    # Stop above the Gateway MAC field rather than show a slice of it
    while find(string("gateway_mac_label")):
        phone.drag(-px(phone, 44))


def advanced(phone):
    phone.fling(1)


def devices(phone):
    phone.fling(-1)
    tap("clients_title")
    return True


def qr(phone):
    phone.fling(-1)
    tap("qr_title")
    return True


def logs(phone):
    phone.fling(-1)
    tap("view_logs")
    return True


def settings(phone):
    tap("settings_title")
    return True


def px(phone, dp):
    return round(dp * phone.dp)


RUNNING = {"01-main": main_top, "02-main-options": main_options, "03-advanced": advanced,
           "04-devices": devices, "05-qr": qr, "06-logs": logs}
STOPPED = {"07-settings": settings}


# What to cover

def covers(screen, phone):
    """The boxes over private values, as (x, y, width, height), and the QR code's, if it is up."""
    boxes, code = [], None
    pad = phone.dp * 2
    for n in screen:
        m = MAC.search(n.text)
        if not m:
            continue
        if n.cls == "EditText":
            # The node is the whole field. Its text starts 16dp in, on the button's line
            button = find(string("gateway_mac_generate"), screen)
            if not button:
                die("a MAC field is only partly on screen, so it cannot be covered")
            mid = (button.y0 + button.y1) / 2
            boxes.append((n.x0 + 15 * phone.dp, mid - 15 * phone.dp, 172 * phone.dp, 30 * phone.dp))
            continue
        # Monospace. A wrapped line reports the width of its longest part, so the widest letter of
        # the lines beside it is the real one
        letter = max((o.x1 - o.x0) / len(o.text) for o in screen if o.x0 == n.x0 and len(o.text) >= 17)
        # Wrapped, by its width or its height: the MAC can be anywhere in it, so all of it goes
        if n.x1 - n.x0 < 0.97 * len(n.text) * letter or n.y1 - n.y0 > 3 * letter:
            boxes.append((n.x0 - pad, n.y0 - pad / 2, n.x1 - n.x0 + 2 * pad, n.y1 - n.y0 + pad))
            continue
        boxes.append((n.x0 + m.start() * letter - pad, n.y0 - pad / 2,
                      (m.end() - m.start()) * letter + 2 * pad, n.y1 - n.y0 + pad))
    hint = find(string("qr_scan_hint"), screen)
    if hint:
        # The network's name is under the code, and its password under the name
        below = [n for n in screen if n.y0 > hint.y1]
        name, secret = below[0], below[1:]
        side = 220 * phone.dp
        code = ((phone.width - side) / 2, (hint.y1 + name.y0 - side) / 2, side)
        boxes += [(n.x0 - 4 * pad, n.y0 - pad, n.x1 - n.x0 + 8 * pad, n.y1 - n.y0 + 2 * pad) for n in secret]
    return boxes, code


# The bar is the one on Droidspaces' release poster, in the app's dp. The clock is drawn, and so are
# Android 16's own wifi, signal and battery (AOSP SettingsLib and SystemUI, Apache 2.0). The colour
# behind them is the capture's own, which a sheet's scrim dims.
# shortcut: light text, so dark theme captures only. Pick by the sampled colour to take light ones.
FRAME = """<!doctype html><html><head><meta charset="utf-8">
<style>
@font-face{font-family:'Google Sans Flex';font-weight:600;src:url('file://{{font}}')}
body{margin:0;overflow:hidden;position:relative;width:{{width}}px;height:{{height}}px}
img{display:block}
.box{position:absolute;background:#000}
canvas{position:absolute;image-rendering:pixelated}
.status{position:absolute;left:0;top:0;width:{{width_dp}}px;height:42px;transform:scale({{dp}});transform-origin:0 0;
  display:flex;align-items:center;justify-content:space-between;padding:12px 31px 0;box-sizing:border-box;
  font:600 16px 'Google Sans Flex',sans-serif;color:#DFE4DD}
.status svg{width:77.84px;fill:#DFE4DD}
</style></head><body>
<img id="shot" src="data:image/png;base64,{{shot}}">
<div class="status"><span>12:00</span><svg viewBox="0 0 66.71 13">
 <path transform="translate(0 .5)" d="M12.659,7.45C13.199,6.91 13.149,6.01 12.479,5.64C11.179,4.92 9.689,4.51 8.109,4.51C6.529,4.51 5.029,4.92 3.739,5.64C3.069,6.01 3.019,6.91 3.559,7.45C3.999,7.89 4.699,7.94 5.259,7.66C6.119,7.24 7.089,7 8.109,7C9.129,7 10.099,7.24 10.959,7.66C11.519,7.94 12.219,7.89 12.659,7.45Z M15.85,4.26C16.36,3.75 16.34,2.91 15.76,2.49C13.61,0.93 10.97,0 8.11,0C5.25,0 2.61,0.92 0.46,2.49C-0.12,2.91 -0.14,3.75 0.37,4.26C0.84,4.73 1.59,4.75 2.13,4.37C3.83,3.19 5.89,2.5 8.11,2.5C10.33,2.5 12.39,3.19 14.09,4.37C14.63,4.75 15.38,4.73 15.85,4.26Z M8.109,12C8.938,12 9.609,11.328 9.609,10.5C9.609,9.672 8.938,9 8.109,9C7.281,9 6.609,9.672 6.609,10.5C6.609,11.328 7.281,12 8.109,12Z"/>
 <path transform="translate(20.21 .5)" d="M1.249,7C1.939,7 2.499,7.56 2.499,8.25L2.499,10.75C2.499,11.44 1.939,12 1.249,12C0.559,12 -0.001,11.44 -0.001,10.75L-0.001,8.25C-0.001,7.56 0.559,7 1.249,7Z M5.749,4.5C6.439,4.5 6.999,5.06 6.999,5.75L6.999,10.75C6.999,11.44 6.439,12 5.749,12C5.059,12 4.499,11.44 4.499,10.75L4.499,5.75C4.499,5.06 5.059,4.5 5.749,4.5Z M10.249,2C10.939,2 11.499,2.56 11.499,3.25L11.499,10.75C11.499,11.44 10.939,12 10.249,12C9.559,12 8.999,11.44 8.999,10.75L8.999,3.25C8.999,2.56 9.559,2 10.249,2Z M14.749,0C15.439,0 15.999,0.56 15.999,1.25L15.999,10.75C15.999,11.44 15.439,12 14.749,12C14.059,12 13.499,11.44 13.499,10.75L13.499,1.25C13.499,0.56 14.059,0 14.749,0Z"/>
 <path transform="translate(40.21)" d="M4,0H20A4,4 0 0 1 24,4V9A4,4 0 0 1 20,13H4A4,4 0 0 1 0,9V4A4,4 0 0 1 4,0Z"/>
 <path transform="translate(65.21 3.49)" d="M0.3333,-0.0037L0,-0.0037L0,6.0234L0.3333,6.0234C0.9777,6.0234 1.5,5.5011 1.5,4.8567L1.5,1.163C1.5,0.5187 0.9777,-0.0037 0.3333,-0.0037Z"/>
</svg></div>
{{boxes}}
<script>
const shot = document.getElementById('shot');
shot.decode().then(() => {
  const c = document.createElement('canvas').getContext('2d');
  c.drawImage(shot, 0, 0);
  // A canvas is 300x150 unless told otherwise, enough for a pixel left of the clock
  const back = `rgb(${c.getImageData(20, 60, 1, 1).data.slice(0, 3).join()})`;
  document.querySelector('.status').style.background = back;
});
const code = document.getElementById('code');
if (code) {
  const c = code.getContext('2d');
  // Always the same made-up greys, nothing of the real code
  for (let i = 0, r = 7; i < 256; i++) {
    r = r * 16807 % 2147483647;
    c.fillStyle = `hsl(0 0% ${25 + r % 60}%)`;
    c.fillRect(i % 16, i >> 4, 1, 1);
  }
}
</script></body></html>"""


def frame(raw, png, phone, boxes=(), code=None):
    """Write the capture to png with the drawn status bar and the covers on it."""
    html = "".join(f'<div class="box" style="left:{x:.0f}px;top:{y:.0f}px;width:{w:.0f}px;height:{h:.0f}px"></div>'
                   for x, y, w, h in boxes)
    if code:
        x, y, side = code
        html += (f'<canvas id="code" width="16" height="16" '
                 f'style="left:{x:.0f}px;top:{y:.0f}px;width:{side:.0f}px;height:{side:.0f}px"></canvas>')
    page = FRAME
    for k, v in {"width": phone.width, "height": phone.height, "dp": phone.dp, "width_dp": phone.width / phone.dp,
                 "font": FONT, "boxes": html, "shot": base64.b64encode(raw).decode()}.items():
        page = page.replace("{{" + k + "}}", str(v))
    with tempfile.NamedTemporaryFile("w", suffix=".html", encoding="utf-8") as f:
        f.write(page)
        f.flush()
        render("file://" + f.name, png, phone.width, phone.height)


def main():
    shots = {**RUNNING, **STOPPED}
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("shot", nargs="*", help=f"default: what the hotspot's state allows. One of: {', '.join(shots)}")
    ap.add_argument("--out", default=GALLERY, help="default: Documentation/resources/gallery")
    a = ap.parse_args()
    for s in a.shot:
        if s not in shots:
            die(f"no shot '{s}'. Shots: {', '.join(shots)}")

    status = dict(line.split("=", 1) for line in shell("su -c " + shlex.quote(VIRTUALAP + " status")).split("\n")
                  if "=" in line)
    if "running" not in status:
        die("no answer from virtualap on the phone. Is the app set up, and does adb have root?")
    running = status["running"].strip() == "1"
    todo = a.shot or list(RUNNING if running else STOPPED)
    if not running and any(s in RUNNING for s in todo):
        die("start the hotspot first, 01 to 06 show it running")
    if "04-devices" in todo and status.get("clients", "0").strip() == "0":
        die("join a device first, the Devices sheet opens only with one")

    phone = Phone()
    os.makedirs(a.out, exist_ok=True)
    shell(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1")
    time.sleep(4)
    for s in todo:
        opened = shots[s](phone)
        raw = adb("exec-out", "screencap", "-p")
        boxes, code = covers(nodes(), phone)
        if opened:
            touch("keyevent KEYCODE_BACK")
            time.sleep(1.5)
        png = os.path.join(os.path.abspath(a.out), s + ".png")
        frame(raw, png, phone, boxes, code)
        print(f"{os.path.relpath(png)}  {len(boxes)} covered{', QR code replaced' if code else ''}")
    if not a.shot:
        print("Now stop the hotspot and run it again for " + ", ".join(STOPPED) if running
              else "Start the hotspot, join a device and run it again for 01 to 06")


if __name__ == "__main__":
    main()
