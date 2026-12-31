#!/usr/bin/env python3
"""
Generate razor-sharp 16:9 social showcase banners (3-tablet layout, 2560x1440, 2x supersampled).

Usage:
    python3 scripts/social-banners/generate_tablet_social_banners.py
"""

from __future__ import annotations

import html
import importlib.util
import json
import sys
import tempfile
from pathlib import Path

from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[2]
TAB_CAPTURES = REPO_ROOT / "project-resources/screenshots/tablet-2026.12.31-v2.2.0"
OUT_DIR = REPO_ROOT / "project-resources/social-banners/v2.2.0"

SCRIPT_PATH = REPO_ROOT / "scripts/play-store/generate_listing_assets.py"
spec = importlib.util.spec_from_file_location("listing_assets", SCRIPT_PATH)
assert spec and spec.loader
la = importlib.util.module_from_spec(spec)
sys.modules["listing_assets"] = la
spec.loader.exec_module(la)

WIDTH, HEIGHT = 2560, 1440


def build_social_banner_html(
    theme: dict[str, str],
    brand: dict,
    head_links: str,
    font_face_css: str,
    icon_uri: str,
    shot_home_uri: str,
    shot_gallery_uri: str,
    shot_essay_uri: str,
    is_dark: bool,
) -> str:
    css = la.base_css(theme, brand, font_face_css, WIDTH, HEIGHT)
    grid_color = "rgba(243,236,225,0.04)" if is_dark else "rgba(28,25,22,0.055)"
    pill_bg = "rgba(243,236,225,0.08)" if is_dark else "rgba(28,25,22,0.06)"
    pill_border = "rgba(243,236,225,0.20)" if is_dark else "rgba(28,25,22,0.16)"
    footer_ink = "rgba(243,236,225,0.52)" if is_dark else "rgba(28,25,22,0.56)"
    bezel_grad = (
        "linear-gradient(145deg, #322E2A 0%, #171513 100%)"
        if is_dark
        else "linear-gradient(145deg, #2B2723 0%, #151311 100%)"
    )
    bezel_border = "rgba(255,255,255,0.20)" if is_dark else "rgba(255,255,255,0.28)"
    shadow = (
        "0 54px 120px rgba(0, 0, 0, 0.58), 0 18px 40px rgba(0, 0, 0, 0.36)"
        if is_dark
        else "0 38px 80px rgba(28, 25, 22, 0.24), 0 12px 28px rgba(28, 25, 22, 0.14)"
    )
    ambient_glow = (
        "radial-gradient(ellipse at 68% 48%, rgba(214, 122, 68, 0.24), transparent 58%),"
        "radial-gradient(ellipse at 92% 16%, rgba(152, 208, 248, 0.12), transparent 46%),"
        "radial-gradient(ellipse at 12% 88%, rgba(214, 122, 68, 0.10), transparent 48%)"
        if is_dark
        else "radial-gradient(ellipse at 72% 45%, rgba(214, 122, 68, 0.16), transparent 56%),"
        "radial-gradient(ellipse at 90% 14%, rgba(152, 208, 248, 0.18), transparent 44%)"
    )

    pills = ["EXHIBITIONS", "GALLERY", "JOURNAL", "MUZEI"]
    pills_html = "".join(f'<span class="social-pill">{html.escape(p)}</span>' for p in pills)

    return f"""<!doctype html>
<html>
<head>
<meta charset="utf-8">
{head_links}
<style>
{css}
.canvas {{
  position: relative; width: {WIDTH}px; height: {HEIGHT}px; overflow: hidden; z-index: 2;
}}
.ambient {{ position: absolute; inset: 0; background: {ambient_glow}; pointer-events: none; }}
.grid-lines {{
  position: absolute; inset: 0;
  background-image:
    linear-gradient(to right, {grid_color} 1px, transparent 1px),
    linear-gradient(to bottom, {grid_color} 1px, transparent 1px);
  background-size: 96px 96px;
  mask-image: radial-gradient(ellipse at 64% 50%, black 22%, transparent 82%);
}}
.left {{
  position: absolute; left: 112px; top: 0; bottom: 0; width: 960px;
  display: flex; flex-direction: column; justify-content: center; z-index: 6;
}}
.brand-row {{ display: flex; align-items: center; gap: 30px; margin-bottom: 48px; }}
.app-icon {{ width: 124px; height: 124px; border-radius: 30px; box-shadow: 0 18px 44px rgba(0, 0, 0, 0.36); }}
.eyebrow {{ font-size: 23px; padding: 13px 28px; gap: 14px; letter-spacing: 0.14em; }}
.eyebrow-dot {{ width: 11px; height: 11px; }}
.title {{
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 156px; font-weight: 600; line-height: 0.96; letter-spacing: -0.025em; margin-bottom: 26px;
}}
.tagline {{
  font-family: 'Playfair Display', Georgia, serif;
  font-size: 56px; font-weight: 500; font-style: italic; line-height: 1.2; color: #D67A44; margin-bottom: 36px;
}}
.subtitle {{
  font-size: 37px; font-weight: 400; line-height: 1.42; color: {theme['ink_sub']};
  max-width: 880px; margin-bottom: 52px;
}}
.pills {{ display: flex; flex-wrap: wrap; gap: 18px; margin-bottom: 64px; }}
.social-pill {{
  padding: 14px 30px; border-radius: 999px; background: {pill_bg};
  border: 1.5px solid {pill_border}; color: {theme['ink']};
  font-size: 22px; font-weight: 540; letter-spacing: 0.08em;
}}
.footer {{ font-size: 26px; font-weight: 430; letter-spacing: 0.02em; color: {footer_ink}; }}
.footer .sep {{ margin: 0 16px; opacity: 0.55; }}
.tablet {{
  position: absolute; padding: 18px; border-radius: 36px;
  background: {bezel_grad}; border: 1.5px solid {bezel_border}; box-shadow: {shadow};
}}
.tablet-screen {{ width: 100%; border-radius: 20px; overflow: hidden; background: #141311; }}
.tablet-screen img {{ display: block; width: 100%; height: auto; }}
.tablet-essay-back {{ left: 1580px; top: 72px; width: 1060px; transform: rotate(3.4deg); z-index: 2; opacity: 0.96; }}
.tablet-gallery-front {{ left: 1735px; top: 840px; width: 900px; transform: rotate(2.4deg); z-index: 4; }}
.tablet-home {{
  left: 1125px; top: 296px; width: 1210px; padding: 20px; border-radius: 40px;
  transform: rotate(-2.2deg); z-index: 3;
}}
.tablet-home .tablet-screen {{ border-radius: 22px; }}
</style>
</head>
<body>
  <div class="grain"></div>
  <div class="canvas">
    <div class="ambient"></div>
    <div class="grid-lines"></div>
    <div class="left">
      <div class="brand-row">
        <img class="app-icon" src="{icon_uri}" alt="H.K. Vision icon" />
        <div class="eyebrow"><span class="eyebrow-dot"></span>PHOTOGRAPHY • ANDROID • EDGE API</div>
      </div>
      <h1 class="title">H.K. Vision</h1>
      <p class="tagline">A living gallery for photography.</p>
      <p class="subtitle">Curated exhibitions, EXIF stories, palettes, and essays - powered by a Cloudflare Workers API, Material 3 Expressive, and Muzei.</p>
      <div class="pills">{pills_html}</div>
      <div class="footer">vision.hossainkhan.com<span class="sep">•</span>Available on Google Play</div>
    </div>
    <div class="tablet tablet-essay-back"><div class="tablet-screen"><img src="{shot_essay_uri}" alt="Journal essay reader" /></div></div>
    <div class="tablet tablet-home"><div class="tablet-screen"><img src="{shot_home_uri}" alt="Exhibitions home" /></div></div>
    <div class="tablet tablet-gallery-front"><div class="tablet-screen"><img src="{shot_gallery_uri}" alt="Gallery masonry grid" /></div></div>
  </div>
</body>
</html>
"""


def main() -> None:
    cfg = json.loads((REPO_ROOT / "scripts/play-store/config.v2.0.0.json").read_text(encoding="utf-8"))
    brand = cfg["brand"]
    themes = cfg["themes"]
    chrome = la.find_chrome()
    head_links, font_face_css = la.build_font_head(brand, REPO_ROOT)
    icon_uri = (REPO_ROOT / cfg["app_icon"]).resolve().as_uri()

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        tmp_dir = Path(tmp)
        home_uri = la.crop_screenshot(TAB_CAPTURES / "01_exhibitions_home.png", tmp_dir / "home.png", 0.032, 0.024).as_uri()
        essay_uri = la.crop_screenshot(TAB_CAPTURES / "02_journal_endless_love.png", tmp_dir / "essay.png", 0.032, 0.024).as_uri()
        gallery_uri = la.crop_screenshot(TAB_CAPTURES / "03_gallery_grid.png", tmp_dir / "gallery.png", 0.032, 0.024).as_uri()

        for theme_name in ("dark", "light"):
            out_png = OUT_DIR / f"hk-vision-social-banner-{theme_name}-16x9.png"
            markup = build_social_banner_html(
                theme=themes[theme_name],
                brand=brand,
                head_links=head_links,
                font_face_css=font_face_css,
                icon_uri=icon_uri,
                shot_home_uri=home_uri,
                shot_gallery_uri=gallery_uri,
                shot_essay_uri=essay_uri,
                is_dark=(theme_name == "dark"),
            )
            la.render_html_to_png(chrome, markup, WIDTH, HEIGHT, out_png, tmp_dir, scale=2)
            im = Image.open(out_png)
            print(f"Generated {out_png.name} ({im.size[0]}x{im.size[1]}, {out_png.stat().st_size / 1024:.0f} KB)")


if __name__ == "__main__":
    main()
