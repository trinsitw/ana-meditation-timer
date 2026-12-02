"""Makes Ana's Google Play graphics from the logo of tools/make_icon.py: the 512 x 512 app icon and the 1024 x 500
feature graphic, in docs/store/. Uses Playwright's Chromium to draw them.
Run from the repository root:  python3 tools/make_store_graphics.py
"""
import pathlib
import subprocess
import tempfile

# The logo's shapes, from make_icon.py (its first part only: the functions, not the files it writes).
src = pathlib.Path("tools/make_icon.py").read_text()
exec(src[: src.index("GOLD, GROUND")])

GOLD, GROUND = "#E0B872", "#0F1115"
FONT = pathlib.Path("app/src/main/res/font").resolve()
OUT = pathlib.Path("docs/store"); OUT.mkdir(parents=True, exist_ok=True)


def logo(size, x=0, y=0):
    s = size / 120
    return (f'<g transform="translate({x},{y}) scale({s})">'
            f'<path d="{ring_path(60, 60, 44)}" fill="none" stroke="{GOLD}" stroke-width="5"/>'
            f'<path d="{text_path("ana", 21.33, 2.13, 61.07, 65.5)}" fill="{GOLD}"/></g>')


icon = f'''<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
<rect width="512" height="512" fill="{GROUND}"/>{logo(338, 87, 87)}</svg>'''

feature = f'''<!doctype html><html><head><meta charset="utf-8"><style>
@font-face {{ font-family: Plex; src: url("file://{FONT}/plex_thai_light.ttf"); font-weight: 300; }}
@font-face {{ font-family: Plex; src: url("file://{FONT}/plex_thai_regular.ttf"); font-weight: 400; }}
html, body {{ margin: 0; }}
.f {{ width: 1024px; height: 500px; display: flex; align-items: center; gap: 48px; padding: 0 72px; box-sizing: border-box;
      background: radial-gradient(120% 140% at 22% 50%, #1F1B13 0%, {GROUND} 62%); font-family: Plex; color: #E8E6E1; }}
h1 {{ font-weight: 300; font-size: 54px; line-height: 1.12; margin: 0 0 18px; }}
p {{ font-weight: 400; font-size: 23px; color: #9AA0A6; margin: 0; line-height: 1.5; white-space: nowrap; }}
</style></head><body><div class="f">
<svg width="300" height="300" viewBox="0 0 300 300">{logo(300)}</svg>
<div><h1>A quiet<br>meditation timer</h1><p>Tap a number. Sit. A bell rings when time is up.</p>
<p style="margin-top: 6px">แอปจับเวลานั่งสมาธิที่เรียบง่าย</p></div>
</div></body></html>'''

with tempfile.TemporaryDirectory() as d:
    (pathlib.Path(d) / "icon.svg").write_text(icon)
    (pathlib.Path(d) / "feature.html").write_text(feature)
    js = f'''const {{ chromium }} = require("playwright");
(async () => {{
  const b = await chromium.launch();
  let p = await b.newPage({{ viewport: {{ width: 512, height: 512 }} }});
  await p.goto("file://{d}/icon.svg"); await p.screenshot({{ path: "{OUT.resolve()}/icon-512.png" }});
  p = await b.newPage({{ viewport: {{ width: 1024, height: 500 }} }});
  await p.goto("file://{d}/feature.html"); await p.waitForTimeout(400);
  await p.screenshot({{ path: "{OUT.resolve()}/feature-1024x500.png" }});
  await b.close();
}})();'''
    (pathlib.Path(d) / "shot.js").write_text(js)
    subprocess.run(["node", f"{d}/shot.js"], check=True)
print("wrote", OUT / "icon-512.png", OUT / "feature-1024x500.png")
