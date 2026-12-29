#!/usr/bin/env python3
"""
Render the README hero.

    python3 scripts/readme-hero/readme_hero.py

Writes Documentation/resources/readme/hero.png (1920x1080). hero.html holds the words and the
layout, screen.html draws the app's main screen on the phone, so it needs no capture: change it by
hand when that screen changes. The LuCI window is the docs' own 02-luci-interfaces.png, so run it
again after scripts/screenshots/luci.py has taken that. Needs Chromium or Chrome on PATH (or
CHROME_BIN). The fonts are the app's own, from res/font.
"""

import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "screenshots"))
import screenshots as shots  # noqa: E402  render is shared with the screenshots

if __name__ == "__main__":
    png = os.path.join(shots.ROOT, "Documentation/resources/readme/hero.png")
    shots.render("file://" + os.path.join(HERE, "hero.html"), png, 1920, 1080)
    print(os.path.relpath(png))
