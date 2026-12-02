"""Builds the public privacy page (privacy.html) from docs/privacy.md, for GitHub Pages.

Usage: python tools/make_privacy_page.py docs/privacy.md site/
Publishes this page and a short home page (index.html); nothing else from the repository.
"""
import html
import pathlib
import sys

import markdown

src, out = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
from markdown.extensions.toc import TocExtension, slugify_unicode

# Headings get ids (Thai kept), so the "ภาษาไทยอยู่ด้านล่าง" link at the top finds the Thai half.
body = markdown.markdown(src.read_text(encoding="utf-8"),
                         extensions=["tables", "sane_lists", TocExtension(slugify=slugify_unicode, permalink=False)])
page = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Ana · Privacy policy</title>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link href="https://fonts.googleapis.com/css2?family=IBM+Plex+Sans+Thai:wght@400;500&display=swap" rel="stylesheet">
<style>
  :root {{ --ground:#F5F2EA; --card:#FFFFFF; --line:#E2DCCD; --text:#1F1D18; --muted:#6B665B; --gold:#8F6A22; }}
  @media (prefers-color-scheme: dark) {{ :root {{ --ground:#0F1115; --card:#1A1D23; --line:#2A2E36; --text:#E8E6E1; --muted:#9AA0A6; --gold:#E0B872; }} }}
  html {{ background: var(--ground); }}
  body {{ margin: 0; padding: 32px 16px 64px; color: var(--text); background: var(--ground);
         font: 17px/1.65 'IBM Plex Sans Thai', system-ui, sans-serif; }}
  main {{ max-width: 680px; margin: 0 auto; background: var(--card); border: 1.5px solid var(--line); border-radius: 20px; padding: 8px 28px 28px; }}
  h1 {{ font-size: 26px; font-weight: 500; margin: 24px 0 8px; }}
  h2 {{ font-size: 20px; font-weight: 500; color: var(--gold); margin: 32px 0 8px; }}
  h3 {{ font-size: 17px; font-weight: 500; margin: 24px 0 6px; }}
  a {{ color: var(--gold); }}
  hr {{ border: 0; border-top: 1.5px solid var(--line); margin: 36px 0; }}
  code {{ font-size: 15px; }}
  table {{ border-collapse: collapse; width: 100%; }} td, th {{ border: 1px solid var(--line); padding: 6px 10px; text-align: left; }}
  footer {{ max-width: 680px; margin: 16px auto 0; color: var(--muted); font-size: 14px; text-align: center; }}
  @media (max-width: 480px) {{ main {{ padding: 4px 18px 20px; }} }}
</style>
</head>
<body>
<main>
{body}
</main>
<footer>Ana · Meditation Timer · Canny Grind Studio</footer>
</body>
</html>
"""
out.mkdir(parents=True, exist_ok=True)
(out / "privacy.html").write_text(page, encoding="utf-8")
# The home page (Google's OAuth consent screen and the Play listing link to it): what Ana is, and where to find more.
home = """<h1>Ana · Meditation Timer</h1>
<p>A quiet meditation timer. Tap a number, sit, and a bell rings when time is up.</p>
<p lang="th">ตัวจับเวลานั่งสมาธิที่เรียบง่าย แตะตัวเลข นั่ง แล้วกริ่งจะบอกเมื่อครบเวลา</p>
<ul>
<li>Free. No ads, no purchases, no account, no tracking.</li>
<li>Your sits stay on your phone. Optional: keep them in your own Google Drive.</li>
<li>Open source under GPL-3.0.</li>
</ul>
<h2>Links</h2>
<ul>
<li><a href="https://play.google.com/store/apps/details?id=com.cannygrind.ana">Google Play</a></li>
<li><a href="privacy.html">Privacy policy · นโยบายความเป็นส่วนตัว</a></li>
<li><a href="https://github.com/trinsitw/ana-meditation-timer">Source code</a></li>
<li>Contact: <a href="mailto:cannygrind@gmail.com">cannygrind@gmail.com</a></li>
</ul>"""
(out / "index.html").write_text(page.replace("<title>Ana · Privacy policy</title>", "<title>Ana · Meditation Timer</title>")
                                .replace(body, home), encoding="utf-8")
print("wrote", out / "privacy.html", html.escape(src.name))
