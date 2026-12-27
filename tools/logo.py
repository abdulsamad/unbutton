#!/usr/bin/env python3
"""Builds the logo files in docs/images and site/public from the Android icon.

Shape comes from ic_launcher_foreground.xml and colors from colors.xml, so edit
those and run `python3 tools/logo.py` again. SVGs need only Python. PNGs also
need Google Chrome; set CHROME to its path if it is not found.
"""
import os
import re
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
OUT = ROOT / "docs/images"
SITE = ROOT / "site/public"
ANDROID = "{http://schemas.android.com/apk/res/android}"
MAC_CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

COLORS = {c.get("name"): c.text for c in ET.parse(RES / "values/colors.xml").getroot()}
YELLOW, INK, WHITE = (COLORS[f"brand_{n}"] for n in ("yellow", "ink", "white"))

# The icon canvas is 108 units wide, and launchers show the middle 72.
ICON_VIEW = "18 18 72 72"
MARK_VIEW = "25.5 24 60 60"
MASKS = {
    "circle": '<circle cx="54" cy="54" r="36"/>',
    "squircle": '<path d="M18 54C18 24 24 18 54 18S90 24 90 54 84 90 54 90 18 84 18 54"/>',
    "rounded": '<rect x="18" y="18" width="72" height="72" rx="14"/>',
    "full": '<rect x="18" y="18" width="72" height="72"/>',
}


def artwork(drawable, recolor=None):
    """Converts an Android vector drawable to SVG elements."""
    recolor = recolor or {}

    def color(value):
        if not value:
            return "none"
        name = value.removeprefix("@color/")
        value = COLORS.get(name, "#" + value[-6:])
        return recolor.get(name, recolor.get("*", value))

    def convert(node):
        get = lambda key, default="0": node.get(ANDROID + key, default)
        if node.tag == "group":
            turn = f'rotate({get("rotation")} {get("pivotX")} {get("pivotY")})'
            return f'<g transform="{turn}">{"".join(map(convert, node))}</g>'
        rule = ' fill-rule="evenodd"' if get("fillType") == "evenOdd" else ""
        stroke = ""
        if get("strokeColor", ""):
            stroke = (f' stroke="{color(get("strokeColor"))}" stroke-width="{get("strokeWidth")}"'
                      ' stroke-linecap="round"')
        return f'<path d="{get("pathData")}" fill="{color(get("fillColor", ""))}"{rule}{stroke}/>'

    return "".join(map(convert, ET.parse(RES / "drawable" / drawable).getroot()))


def svg(view, content, size=512):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{view}" width="{size}" height="{size}"'
            f' role="img" aria-label="Unbutton logo">{content}</svg>\n')


def png(chrome, content, name, width, height):
    with tempfile.TemporaryDirectory() as folder:
        page = Path(folder, "page.html")
        page.write_text(f'<!DOCTYPE html><meta charset="utf-8"><style>*{{margin:0}}svg{{display:block}}</style>{content}')
        subprocess.run(
            [chrome, "--headless=new", "--disable-gpu", f"--user-data-dir={folder}/profile",
             "--hide-scrollbars", "--default-background-color=00000000",
             f"--window-size={width},{height}", f"--screenshot={OUT / name}", page.as_uri()],
            check=True, capture_output=True, timeout=60,
        )


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    art = artwork("ic_launcher_foreground.xml")
    icons = {name: f'<g fill="{YELLOW}">{mask}</g>{art}' for name, mask in MASKS.items()}
    files = {f"logo-{name}.svg": svg(ICON_VIEW, content) for name, content in icons.items()}
    files["logo-mark.svg"] = svg(MARK_VIEW, art)
    # On dark backgrounds the phone body turns yellow and the screen dark.
    files["logo-mark-dark.svg"] = svg(MARK_VIEW, artwork(
        "ic_launcher_foreground.xml", {"brand_ink": YELLOW, "brand_white": INK}))
    files["logo-black.svg"] = svg(MARK_VIEW, artwork("ic_launcher_monochrome.xml", {"*": "#000000"}))
    files["logo-white.svg"] = svg(MARK_VIEW, artwork("ic_launcher_monochrome.xml", {"*": "#FFFFFF"}))
    for name, content in files.items():
        (OUT / name).write_text(content)
    (SITE / "favicon.svg").write_text(files["logo-squircle.svg"])

    chrome = os.environ.get("CHROME") or shutil.which("google-chrome") or shutil.which("chromium") or MAC_CHROME
    if not Path(chrome).exists():
        print("Chrome not found, so only the SVGs were updated.")
        return
    png(chrome, svg(ICON_VIEW, icons["full"], 512), "icon-512.png", 512, 512)
    png(chrome, svg(ICON_VIEW, icons["squircle"], 1024), "logo-squircle-1024.png", 1024, 1024)
    png(chrome, svg(MARK_VIEW, art, 1024), "logo-mark-1024.png", 1024, 1024)
    png(chrome, f'<div style="width:1280px;height:640px;background:{YELLOW};color:{INK};display:flex;'
        'align-items:center;justify-content:center;gap:56px;font-family:system-ui,sans-serif">'
        f'{svg(MARK_VIEW, art, 380)}<div><div style="font-size:112px;font-weight:800;letter-spacing:-.03em">'
        'Unbutton</div><div style="font-size:38px;font-weight:500">Volume &amp; lock controls for<br>phones with '
        'broken buttons</div></div></div>', "social-preview.png", 1280, 640)
    # iOS rounds the corners itself.
    png(chrome, svg(ICON_VIEW, icons["full"], 180), SITE / "apple-touch-icon.png", 180, 180)
    shutil.copyfile(OUT / "social-preview.png", SITE / "og.png")


if __name__ == "__main__":
    main()
