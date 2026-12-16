#!/usr/bin/env python3
"""
Take a LuCI page's screenshot from the OpenWrt container behind the hotspot, for Recipes and the
README hero.

    python3 scripts/screenshots/luci.py
    python3 scripts/screenshots/luci.py --hide usb
    python3 scripts/screenshots/luci.py --page admin/status/overview --out 01-luci-status.png

Run it on a computer that has joined the hotspot. It asks for LuCI's root password (or takes
LUCI_PASSWORD), logs in, takes the page at 1032x925 and logs out. It changes nothing in OpenWrt:
--hide leaves a table row out of the picture only, by its name, and MAC addresses are blanked.

Writes into Documentation/resources/openwrt, 02-luci-interfaces.png by default. Needs Chromium or
Chrome on PATH (or CHROME_BIN). Run readme_hero.py after taking the interfaces page.
"""

import argparse
import getpass
import http.server
import json
import os
import re
import secrets
import sys
import threading
import urllib.error
import urllib.parse
import urllib.request

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import screenshots as shots  # noqa: E402  die and render are shared with the app's screenshots

OUT = os.path.join(shots.ROOT, "Documentation/resources/openwrt")
LUCI = "/cgi-bin/luci/"

WAIT = 90  # seconds for a page to load, a slow phone included

# Chromium takes the picture at the load event, and LuCI fills the page in after its own. So the
# page gets an image the proxy holds back until the spinners have been gone for two seconds.
# LuCI redraws its tables every few seconds, so the page is cleaned again and again.
CLEAN = """<img src="{door}/wait" style="display:none"><script>
let still = 0;
setInterval(() => {
  for (const sid of {hide}) document.querySelectorAll(`tr[data-sid="${CSS.escape(sid)}"]`).forEach(e => e.remove());
  const texts = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  while (texts.nextNode())
    texts.currentNode.data = texts.currentNode.data.replace(/\\b[0-9a-f]{2}(:[0-9a-f]{2}){5}\\b/gi, '');
  still = document.querySelector('.spinning') || !document.querySelector('#view > *') ? 0 : still + 1;
  if (still == 40) fetch('{door}/ready');
}, 50);
</script>"""


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


ask = urllib.request.build_opener(NoRedirect).open


def login(base, password):
    """The session cookie LuCI sets for a right password."""
    form = urllib.parse.urlencode({"luci_username": "root", "luci_password": password}).encode()
    try:
        r = ask(base + LUCI, form, timeout=15)
    except urllib.error.HTTPError as e:
        r = e
    except OSError as e:
        shots.die(f"no LuCI at {base}: {e}. Has this computer joined the hotspot?")
    cookie = next((c.split(";")[0] for c in r.headers.get_all("Set-Cookie") or []
                   if re.match(r"sysauth\w*=\w", c)), None)
    if not cookie:
        shots.die(f"LuCI did not log in (HTTP {r.status}). Wrong password?")
    return cookie


def proxy(base, cookie, page, hide):
    """
    LuCI on a local port, so Chromium can be handed the session and the page the clean-up script.
    Only a browser that opens the secret first address gets the cookie, nobody else on this machine.
    """
    door = "/" + secrets.token_urlsafe(24)
    clean = CLEAN.replace("{door}", door).replace("{hide}", json.dumps(hide)).encode()
    ready = threading.Event()

    class Handler(http.server.BaseHTTPRequestHandler):
        def log_message(self, *args):
            pass

        def do_GET(self):
            if self.path == door:
                self.send_response(302)
                self.send_header("Set-Cookie", cookie + "; Path=/; HttpOnly")
                self.send_header("Location", LUCI + page)
                self.end_headers()
                return
            if self.path in (door + "/wait", door + "/ready"):
                if self.path.endswith("/ready"):
                    ready.set()
                ready.wait(WAIT)
                self.send_response(204)
                self.end_headers()
                return
            body = self.rfile.read(int(self.headers.get("Content-Length", 0))) or None
            headers = {k: v for k, v in self.headers.items()
                       if k.lower() in ("cookie", "content-type", "accept", "x-requested-with")}
            try:
                r = ask(urllib.request.Request(base + self.path, body, headers, method=self.command), timeout=30)
            except urllib.error.HTTPError as e:
                r = e
            data = r.read()
            kind = r.headers.get("Content-Type", "application/octet-stream")
            if kind.startswith("text/html"):
                data = data.replace(b"</body>", clean + b"</body>")
            self.send_response(r.status)
            self.send_header("Content-Type", kind)
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)

        do_POST = do_GET

    server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Handler)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server, f"http://127.0.0.1:{server.server_port}{door}", ready


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--url", default="http://192.168.42.1", help="the gateway (default: http://192.168.42.1)")
    ap.add_argument("--page", default="admin/network/network", help="the LuCI page (default: the interfaces)")
    ap.add_argument("--out", default="02-luci-interfaces.png", help="the file, in Documentation/resources/openwrt unless it is a path")
    ap.add_argument("--hide", action="append", default=[], metavar="NAME", help="leave this table row out, repeatable")
    a = ap.parse_args()

    base = a.url.rstrip("/")
    cookie = login(base, os.environ.get("LUCI_PASSWORD") or getpass.getpass("LuCI root password: "))
    png = os.path.abspath(a.out if os.path.dirname(a.out) else os.path.join(OUT, a.out))
    server, url, ready = proxy(base, cookie, a.page.strip("/"), a.hide)
    try:
        # LuCI follows the browser's theme, and the docs are dark
        shots.render(url, png, 1032, 925, "--blink-settings=preferredColorScheme=0")
    finally:
        server.shutdown()
        try:
            ask(urllib.request.Request(base + LUCI + "admin/logout", headers={"Cookie": cookie}), timeout=15)
        except OSError:  # its redirect to the login page counts as one
            pass
    if not ready.is_set():
        os.remove(png)
        shots.die(f"LuCI was still loading after {WAIT} seconds")
    print(os.path.relpath(png))


if __name__ == "__main__":
    main()
