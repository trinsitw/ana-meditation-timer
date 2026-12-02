"""Turns the StoreShots pictures into Google Play's phone screenshots (1080 x 1920) in docs/store/en and docs/store/th.

First:  ./gradlew :app:testDebugUnitTest --tests '*StoreShots*' -Dana.shots=SHOTS_DIR
Then:   python3 tools/make_store_screens.py SHOTS_DIR
The Sitting picture's test-only button is covered (Play builds never show it); two Stats pictures are cut from the
tall page: Time sat by week to Time sat, all of it, and When you sit to How long you sit.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw

SHOTS, OUT, W, H = Path(sys.argv[1]), Path("docs/store"), 1080, 1920


def cards(img):
    """The cards down the page: where a column inside the cards differs from the ground at the edge."""
    spans, start = [], None
    for y in range(img.size[1]):
        card = img.getpixel((90, y)) != img.getpixel((10, y))
        if card and start is None: start = y
        if not card and start is not None:
            if y - start > 60: spans.append((start, y))
            start = None
    return spans


for lang in ["en", "th"]:
    src = lambda f: Image.open(SHOTS / lang / f"{f}.png").convert("RGB")
    out = OUT / lang; out.mkdir(parents=True, exist_ok=True)
    save = lambda im, name: im.resize((W, H), Image.LANCZOS).save(out / f"{name}.png", optimize=True)
    for a, b in [("01-timer", "01-timer"), ("02-countdown", "02-countdown"), ("04-complete", "04-complete"),
                 ("05-stats", "05-stats"), ("07-history", "08-history")]:
        save(src(a), b)
    sit = src("03-sitting")
    ImageDraw.Draw(sit).rectangle((int(sit.size[0] * 0.35), 0, sit.size[0], 300), fill=sit.getpixel((20, 20)))
    save(sit, "03-sitting")
    tall = src("06-stats-tall"); w = tall.size[0]; c = cards(tall)
    # c: two tile rows, calendar, History, Time sat (by week), Year, Time sat, When you sit, How long you sit, Records
    for (a, b), name in [((4, 6), "06-charts"), ((7, 8), "07-when")]:
        part = tall.crop((0, c[a][0] - 26, w, c[b][1] + 26))
        # A 9:16 canvas at least as tall as the part: a taller part widens it, the sides in the ground colour.
        ch = max(2193, part.size[1]); cw = max(w, round(ch * 9 / 16)); pad = (ch - part.size[1]) // 2
        canvas = Image.new("RGB", (cw, ch), part.getpixel((10, part.size[1] - 1)))
        ImageDraw.Draw(canvas).rectangle((0, 0, cw, pad), fill=part.getpixel((10, 0)))
        canvas.paste(part, ((cw - w) // 2, pad)); save(canvas, name)
print("wrote", sorted(str(p) for p in OUT.glob("*/*.png")))
