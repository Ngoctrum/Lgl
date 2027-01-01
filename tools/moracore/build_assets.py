#!/usr/bin/env python3
"""Build the MoraCore menu assets.

Outputs
  app/src/main/jni/Menu/MoraAssets.hpp      images embedded in the native library
  app/src/main/java/com/mora/moramenu/MoraSpec.java   layout constants
  Docs/MoraCore-preview.png                 Pillow mock of the full menu

Inputs
  tools/moracore/art/chibi.png, tools/moracore/art/portrait.png
  tools/moracore/icons.json (Material Design Icons paths, Apache-2.0)
  tools/moracore/fonts/*.ttf (OFL / Apache fonts, downloaded by fetch_fonts())

Run: uv run --with pillow --with cairosvg python tools/moracore/build_assets.py
"""
from __future__ import annotations

import io
import json
import math
import sys
import urllib.request
from pathlib import Path

import cairosvg
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(HERE))
import spec  # noqa: E402

S = 2.4          # output pixels per design unit
SS = 2           # supersampling factor while drawing shapes
R = S * SS       # working pixels per design unit

FONT_DIR = HERE / "fonts"
FONTS = {
    "Bangers-Regular.ttf": "ofl/bangers/Bangers-Regular.ttf",
    "BeVietnamPro-Bold.ttf": "ofl/bevietnampro/BeVietnamPro-Bold.ttf",
    "BeVietnamPro-ExtraBoldItalic.ttf": "ofl/bevietnampro/BeVietnamPro-ExtraBoldItalic.ttf",
    "BeVietnamPro-Regular.ttf": "ofl/bevietnampro/BeVietnamPro-Regular.ttf",
    "BeVietnamPro-SemiBold.ttf": "ofl/bevietnampro/BeVietnamPro-SemiBold.ttf",
}

PURPLE = (168, 85, 247)
PURPLE_DEEP = (109, 40, 217)
PURPLE_SOFT = (216, 180, 254)
GOLD = (248, 212, 119)


# ----------------------------------------------------------------------------- helpers
def fetch_fonts() -> None:
    FONT_DIR.mkdir(exist_ok=True)
    for name, path in FONTS.items():
        target = FONT_DIR / name
        if not target.exists():
            url = f"https://raw.githubusercontent.com/google/fonts/main/{path}"
            urllib.request.urlretrieve(url, target)


def font(name: str, size_units: float, scale: float = R) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONT_DIR / name), max(1, int(round(size_units * scale))))


def p(v: float, scale: float = R) -> int:
    return int(round(v * scale))


def box(rect, scale: float = R):
    return tuple(p(v, scale) for v in rect)


def blank(size) -> Image.Image:
    return Image.new("RGBA", size, (0, 0, 0, 0))


def vgradient(size, top, bottom) -> Image.Image:
    w, h = size
    column = Image.new("RGBA", (1, h))
    for y in range(h):
        t = y / max(1, h - 1)
        column.putpixel((0, y), tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(4)))
    return column.resize((w, h))


def hgradient(size, left, right) -> Image.Image:
    w, h = size
    row = Image.new("RGBA", (w, 1))
    for x in range(w):
        t = x / max(1, w - 1)
        row.putpixel((x, 0), tuple(int(left[i] + (right[i] - left[i]) * t) for i in range(4)))
    return row.resize((w, h))


def radial(size, center, radius, color, max_alpha) -> Image.Image:
    w, h = size
    layer = Image.new("L", (w, h), 0)
    small = 4
    sw, sh = max(1, w // small), max(1, h // small)
    mask = Image.new("L", (sw, sh), 0)
    cx, cy = center[0] / small, center[1] / small
    rad = radius / small
    pix = mask.load()
    for y in range(sh):
        for x in range(sw):
            d = math.hypot(x - cx, y - cy) / rad
            if d < 1:
                pix[x, y] = int(max_alpha * (1 - d) ** 2)
    layer = mask.resize((w, h), Image.BILINEAR)
    out = Image.new("RGBA", (w, h), color + (0,))
    out.putalpha(layer)
    return out


def rounded_mask(size, rect, radius) -> Image.Image:
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle(rect, radius=radius, fill=255)
    return mask


def paste_masked(canvas: Image.Image, layer: Image.Image, mask: Image.Image) -> None:
    alpha = ImageChops.multiply(layer.getchannel("A"), mask)
    layer = layer.copy()
    layer.putalpha(alpha)
    canvas.alpha_composite(layer)


def glow_outline(canvas, rect, radius, color, width, blur, alpha) -> None:
    layer = blank(canvas.size)
    ImageDraw.Draw(layer).rounded_rectangle(rect, radius=radius, outline=color + (alpha,), width=width)
    canvas.alpha_composite(layer.filter(ImageFilter.GaussianBlur(blur)))


def svg_icon(path_d: str, size_px: int, fill="#FFFFFF", stroke=None, stroke_width=0.0) -> Image.Image:
    attrs = f'fill="{fill}"'
    if stroke:
        attrs = f'fill="none" stroke="{stroke}" stroke-width="{stroke_width}" stroke-linejoin="round" stroke-linecap="round"'
    svg = (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="{size_px}" height="{size_px}">'
        f'<path d="{path_d}" {attrs}/></svg>'
    )
    return Image.open(io.BytesIO(cairosvg.svg2png(bytestring=svg.encode()))).convert("RGBA")


def tint(image: Image.Image, color) -> Image.Image:
    solid = Image.new("RGBA", image.size, color + (255,))
    solid.putalpha(image.getchannel("A"))
    return solid


def with_glow(image: Image.Image, color, blur, strength=1.0, pad=0) -> Image.Image:
    if pad:
        padded = blank((image.width + pad * 2, image.height + pad * 2))
        padded.alpha_composite(image, (pad, pad))
        image = padded
    glow = tint(image, color).filter(ImageFilter.GaussianBlur(blur))
    if strength != 1.0:
        glow.putalpha(glow.getchannel("A").point(lambda a: min(255, int(a * strength))))
    out = blank(image.size)
    out.alpha_composite(glow)
    out.alpha_composite(glow)
    out.alpha_composite(image)
    return out


def skew(image: Image.Image, amount: float) -> Image.Image:
    w, h = image.size
    extra = int(abs(amount) * h)
    out = image.transform((w + extra, h), Image.AFFINE, (1, amount, -extra if amount > 0 else 0, 0, 1, 0),
                          resample=Image.BICUBIC)
    return out


def text_layer(text_runs, font_obj, spacing=0) -> Image.Image:
    """text_runs: list of (text, rgba). Returns a tight RGBA image."""
    probe = ImageDraw.Draw(blank((1, 1)))
    widths = [probe.textlength(t, font=font_obj) + spacing * len(t) for t, _ in text_runs]
    ascent, descent = font_obj.getmetrics()
    img = blank((int(sum(widths)) + 8, ascent + descent + 8))
    draw = ImageDraw.Draw(img)
    x = 4
    for (text, color), width in zip(text_runs, widths):
        if spacing:
            for ch in text:
                draw.text((x, 4), ch, font=font_obj, fill=color)
                x += probe.textlength(ch, font=font_obj) + spacing
        else:
            draw.text((x, 4), text, font=font_obj, fill=color)
            x += width
    return img.crop(img.getbbox()) if img.getbbox() else img


def cover(image: Image.Image, size, focus=(0.5, 0.35)) -> Image.Image:
    tw, th = size
    scale = max(tw / image.width, th / image.height)
    resized = image.resize((max(tw, int(image.width * scale + 0.5)), max(th, int(image.height * scale + 0.5))),
                           Image.LANCZOS)
    left = int((resized.width - tw) * focus[0])
    top = int((resized.height - th) * focus[1])
    return resized.crop((left, top, left + tw, top + th))


def purple_lift(image: Image.Image) -> Image.Image:
    """Screen-blends a dark violet gradient so black art backgrounds match the panel colours."""
    rgb = image.convert("RGB")
    lift = vgradient(rgb.size, (52, 18, 96, 255), (24, 9, 46, 255)).convert("RGB")
    out = ImageChops.screen(rgb, lift).convert("RGBA")
    out.putalpha(image.getchannel("A") if image.mode == "RGBA" else 255)
    return out


def png_bytes(image: Image.Image) -> bytes:
    buf = io.BytesIO()
    image.save(buf, "PNG", optimize=True)
    return buf.getvalue()


def webp_bytes(image: Image.Image, quality=90) -> bytes:
    buf = io.BytesIO()
    image.save(buf, "WEBP", quality=quality, method=6, alpha_quality=95)
    return buf.getvalue()


# ----------------------------------------------------------------------------- drawing
def tab_mask(size, tab, card, radius) -> Image.Image:
    x0, y0, x1t, x1b, y1 = tab
    poly = Image.new("L", size, 0)
    ImageDraw.Draw(poly).polygon([(p(x0), p(y0)), (p(x1t), p(y0)), (p(x1b), p(y1)), (p(x0), p(y1))], fill=255)
    return ImageChops.multiply(poly, rounded_mask(size, box(card), p(radius)))


def draw_panel(canvas, rect, radius, top, bottom, border, glow_alpha=150) -> Image.Image:
    rect_px = box(rect)
    glow_outline(canvas, rect_px, p(radius), PURPLE, p(3), p(5), glow_alpha)
    mask = rounded_mask(canvas.size, rect_px, p(radius))
    paste_masked(canvas, vgradient(canvas.size, top, bottom), mask)
    return mask


def finish_border(canvas, rect, radius, color, width, highlight=True) -> None:
    rect_px = box(rect)
    draw = ImageDraw.Draw(canvas)
    draw.rounded_rectangle(rect_px, radius=p(radius), outline=color + (255,), width=p(width))
    if highlight:
        inset = p(width + 0.8)
        inner = (rect_px[0] + inset, rect_px[1] + inset, rect_px[2] - inset, rect_px[3] - inset)
        draw.rounded_rectangle(inner, radius=max(1, p(radius) - inset), outline=PURPLE_SOFT + (34,), width=p(0.8))


def streaks(canvas, mask, rect, count, alpha, seed=3) -> None:
    import random

    rng = random.Random(seed)
    layer = blank(canvas.size)
    draw = ImageDraw.Draw(layer)
    x0, y0, x1, y1 = rect
    for _ in range(count):
        cx = rng.uniform(x0, x1)
        width = rng.uniform(6, 22)
        a = int(alpha * rng.uniform(0.4, 1.0))
        top = (p(cx), p(y0 - 20))
        poly = [top, (p(cx + width), p(y0 - 20)), (p(cx + width - 140), p(y1 + 20)), (p(cx - 140), p(y1 + 20))]
        draw.polygon(poly, fill=PURPLE + (a,))
    paste_masked(canvas, layer.filter(ImageFilter.GaussianBlur(p(1.2))), mask)


def neon_stroke(canvas, svg_paths, rect, color=PURPLE_SOFT, glow=PURPLE, stroke=1.6, blur=6, view=24) -> None:
    x0, y0, x1, y1 = box(rect)
    w, h = x1 - x0, y1 - y0
    body = "".join(
        f'<path d="{d}" fill="none" stroke="#FFFFFF" stroke-width="{stroke}" '
        f'stroke-linecap="round" stroke-linejoin="round"/>'
        for d in svg_paths
    )
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {view} {view}" width="{w}" height="{h}">{body}</svg>'
    img = Image.open(io.BytesIO(cairosvg.svg2png(bytestring=svg.encode()))).convert("RGBA")
    pad = p(blur * 0.9)
    lit = with_glow(tint(img, color), glow, p(blur) / 3, strength=1.4, pad=pad)
    canvas.alpha_composite(lit, (x0 - pad, y0 - pad))


def sparkle(canvas, icons, center, size, color=(255, 255, 255), glow=PURPLE) -> None:
    px_size = p(size)
    img = tint(svg_icon(icons["sparkle"], px_size), color)
    pad = p(size * 0.5)
    lit = with_glow(img, glow, p(size) / 5, strength=1.2, pad=pad)
    canvas.alpha_composite(lit, (p(center[0]) - px_size // 2 - pad, p(center[1]) - px_size // 2 - pad))


def draw_logo(canvas, icons) -> None:
    x0, y0, x1, y1 = spec.RECTS["LOGO"]
    cx = (x0 + x1) / 2
    # Swoosh behind the word mark.
    swoosh = blank(canvas.size)
    sd = ImageDraw.Draw(swoosh)
    sd.arc(box((x0 - 6, y0 + 26, x1 + 10, y0 + 92)), start=192, end=300, fill=PURPLE + (220,), width=p(5))
    canvas.alpha_composite(swoosh.filter(ImageFilter.GaussianBlur(p(2.2))))
    canvas.alpha_composite(swoosh.filter(ImageFilter.GaussianBlur(p(0.6))))

    crown = tint(svg_icon(icons["crown"], p(30)), GOLD)
    crown = with_glow(crown, (250, 204, 21), p(3), strength=0.9, pad=p(6))
    canvas.alpha_composite(crown, (p(cx) - crown.width // 2, p(y0 - 1)))

    word = text_layer([("MORA", (255, 255, 255, 255)), ("CORE", (192, 120, 255, 255))],
                      font("Bangers-Regular.ttf", 42), spacing=p(1.2))
    word = skew(word, -0.16)
    word = with_glow(word, PURPLE, p(4), strength=1.3, pad=p(8))
    canvas.alpha_composite(word, (p(cx) - word.width // 2, p(y0 + 22)))

    sub = text_layer([("MOD MENU", (226, 205, 255, 255))], font("Bangers-Regular.ttf", 19), spacing=p(2.2))
    sub = skew(sub, -0.16)
    sub = with_glow(sub, PURPLE, p(3), strength=1.0, pad=p(6))
    canvas.alpha_composite(sub, (p(cx + 26) - sub.width // 2, p(y0 + 64)))

    sparkle(canvas, icons, (x0 + 22, y0 + 26), 10, PURPLE_SOFT)
    sparkle(canvas, icons, (x1 - 20, y0 + 16), 12, GOLD, (250, 180, 40))
    sparkle(canvas, icons, (x0 + 10, y0 + 56), 6, PURPLE_SOFT)


def draw_avatar(canvas, chibi, icons, sidebar_mask) -> None:
    rect = spec.RECTS["AVATAR"]
    x0, y0, x1, y1 = box(rect)
    w, h = x1 - x0, y1 - y0
    art = cover(chibi, (w, h), focus=(0.5, 0.18))
    # Soft oval vignette so the artwork melts into the sidebar instead of showing a box.
    fade = Image.new("L", (w, h), 0)
    fd = ImageDraw.Draw(fade)
    fd.ellipse((w * 0.08, h * 0.02, w * 0.92, h * 1.02), fill=255)
    fade = fade.filter(ImageFilter.GaussianBlur(p(13)))
    bottom = vgradient((w, h), (0, 0, 0, 255), (0, 0, 0, 255))
    bottom_alpha = Image.new("L", (w, h), 255)
    bd = ImageDraw.Draw(bottom_alpha)
    for y in range(h):
        t = (y - h * 0.72) / (h * 0.28)
        if t > 0:
            bd.line([(0, y), (w, y)], fill=int(255 * max(0.0, 1 - t)))
    fade = ImageChops.multiply(fade, bottom_alpha)
    art.putalpha(ImageChops.multiply(art.getchannel("A"), fade))
    layer = blank(canvas.size)
    layer.alpha_composite(art, (x0, y0))
    paste_masked(canvas, layer, sidebar_mask)
    heart = icons["heart"]
    neon_stroke(canvas, [heart], (rect[2] - 40, rect[1] + 56, rect[2] - 14, rect[1] + 82), stroke=1.8, blur=5)
    sparkle(canvas, icons, (rect[2] - 30, rect[1] + 16), 9)
    sparkle(canvas, icons, (rect[0] + 12, rect[1] + 96), 7, PURPLE_SOFT)


CAT_DOODLE = [
    "M4 19c0-5 3-8 8-8s8 3 8 8z",
    "M6.4 12.6 5.6 7.2l4 3",
    "M17.6 12.6l.8-5.4-4 3",
    "M9.3 15.2q.7-.8 1.4 0",
    "M13.3 15.2q.7-.8 1.4 0",
    "M11.4 17.1q.6.5 1.2 0",
    "M3 15.8h3.2",
    "M17.8 15.8H21",
]


def draw_portrait(canvas, portrait, icons) -> None:
    rect = spec.RECTS["PORTRAIT"]
    rect_px = box(rect)
    radius = p(spec.VALUES["CARD_RADIUS"])
    glow_outline(canvas, rect_px, radius, PURPLE, p(3), p(6), 190)
    w, h = rect_px[2] - rect_px[0], rect_px[3] - rect_px[1]
    # The artwork already has its own neon doodles, so it is shown whole: scaled to the card height,
    # anchored left. The space on the right continues the artwork's edge as a soft blur.
    figure_w = int(round(portrait.width * h / portrait.height))
    figure = portrait.resize((figure_w, h), Image.LANCZOS)
    art = vgradient((w, h), (34, 14, 64, 255), (16, 7, 32, 255))
    if figure_w < w:
        strip = portrait.crop((int(portrait.width * 0.82), 0, portrait.width, portrait.height))
        strip = strip.resize((w - figure_w + p(40), h), Image.BICUBIC).filter(ImageFilter.GaussianBlur(p(14)))
        strip = ImageChops.multiply(strip.convert("RGB"), Image.new("RGB", strip.size, (200, 190, 220))).convert("RGBA")
        art.alpha_composite(strip, (figure_w - p(40), 0))
    art.alpha_composite(radial((w, h), (w * 0.86, h * 0.62), w * 0.38, (150, 70, 240), 70))
    ramp = Image.new("L", figure.size, 255)
    rd = ImageDraw.Draw(ramp)
    edge = p(14)
    for x in range(edge):
        rd.line([(figure_w - edge + x, 0), (figure_w - edge + x, h)], fill=int(255 * (1 - x / edge)))
    figure.putalpha(ImageChops.multiply(figure.getchannel("A"), ramp))
    art.alpha_composite(figure, (0, 0))
    # Darken the lower right so the lettering stays readable.
    shade = radial((w, h), (w * 0.84, h * 0.84), w * 0.34, (12, 5, 24), 150)
    art.alpha_composite(shade)
    layer = blank(canvas.size)
    layer.alpha_composite(art, rect_px[:2])
    paste_masked(canvas, layer, rounded_mask(canvas.size, rect_px, radius))

    x0, y0, x1, y1 = rect
    brand = text_layer([("MORA", (255, 255, 255, 255)), ("CORE", (192, 120, 255, 255))],
                       font("Bangers-Regular.ttf", 38), spacing=p(1.1))
    brand = skew(brand, -0.18)
    brand = with_glow(brand, PURPLE, p(5), strength=1.4, pad=p(10))
    canvas.alpha_composite(brand, (p(x1 - 12) - brand.width + p(10), p(y1 - 86)))
    sub = text_layer([("MOD MENU", (205, 165, 255, 255))], font("Bangers-Regular.ttf", 19), spacing=p(2.2))
    sub = skew(sub, -0.18)
    sub = with_glow(sub, PURPLE, p(3), strength=1.1, pad=p(6))
    canvas.alpha_composite(sub, (p(x1 - 20) - sub.width + p(6), p(y1 - 44)))
    ImageDraw.Draw(canvas).rounded_rectangle(rect_px, radius=radius, outline=(139, 92, 246, 255), width=p(1.8))


def draw_card(canvas, rect, tab=None, tab_line=True) -> None:
    radius = spec.VALUES["CARD_RADIUS"]
    rect_px = box(rect)
    glow_outline(canvas, rect_px, p(radius), PURPLE_DEEP, p(2.5), p(4), 120)
    mask = rounded_mask(canvas.size, rect_px, p(radius))
    paste_masked(canvas, vgradient(canvas.size, (24, 13, 44, 246), (14, 8, 27, 246)), mask)
    if tab:
        tmask = tab_mask(canvas.size, tab, rect, radius)
        grad = hgradient(canvas.size, (0, 0, 0, 0), (0, 0, 0, 0))
        x0, y0, x1t, x1b, y1 = tab
        band = hgradient((p(x1b - x0), p(y1 - y0)), (176, 92, 255, 245), (110, 42, 214, 235))
        grad.alpha_composite(band, (p(x0), p(y0)))
        sheen = vgradient((p(x1b - x0), p(y1 - y0)), (255, 255, 255, 46), (255, 255, 255, 0))
        grad.alpha_composite(sheen, (p(x0), p(y0)))
        paste_masked(canvas, grad, tmask)
        if tab_line:
            line = blank(canvas.size)
            ImageDraw.Draw(line).line([(p(x1b), p(y1)), (p(rect[2] - radius * 0.4), p(y1))],
                                      fill=PURPLE + (120,), width=p(1))
            canvas.alpha_composite(line)
    finish_border(canvas, rect, radius, PURPLE_DEEP, 1.3)


def draw_chip(canvas, rect) -> None:
    rect_px = box(rect)
    h = rect_px[3] - rect_px[1]
    draw = ImageDraw.Draw(canvas)
    draw.rounded_rectangle(rect_px, radius=h // 2, fill=(17, 10, 31, 255), outline=(46, 31, 74, 255), width=p(1))


def build_background(chibi, portrait, icons) -> Image.Image:
    size = (p(spec.CANVAS_W), p(spec.CANVAS_H))
    canvas = blank(size)
    radius = spec.VALUES["PANEL_RADIUS"]

    side_mask = draw_panel(canvas, spec.RECTS["SIDEBAR"], radius, (27, 13, 48, 252), (12, 7, 22, 252), PURPLE)
    ax0, ay0, ax1, ay1 = box(spec.RECTS["AVATAR"])
    paste_masked(canvas, radial(size, ((ax0 + ax1) / 2, (ay0 + ay1) / 2), p(120), PURPLE_DEEP, 120), side_mask)
    streaks(canvas, side_mask, spec.RECTS["SIDEBAR"], 10, 12, seed=8)

    main_mask = draw_panel(canvas, spec.RECTS["MAIN"], radius, (20, 11, 37, 252), (10, 6, 19, 252), PURPLE)
    streaks(canvas, main_mask, (520, 4, 996, 60), 14, 26, seed=5)
    streaks(canvas, main_mask, spec.RECTS["MAIN"], 12, 8, seed=13)

    draw_avatar(canvas, chibi, icons, side_mask)
    draw_logo(canvas, icons)

    footer = box(spec.RECTS["SIDE_FOOTER"])
    ImageDraw.Draw(canvas).rounded_rectangle(footer, radius=p(10), fill=(31, 18, 54, 235),
                                             outline=(80, 44, 128, 255), width=p(1))
    crown = tint(svg_icon(icons["crown"], p(20)), GOLD)
    canvas.alpha_composite(with_glow(crown, (250, 180, 40), p(2), 0.7, pad=p(4)),
                           (p(spec.RECTS["SIDE_FOOTER_ICON"][0]) - p(4), p(spec.RECTS["SIDE_FOOTER_ICON"][1]) - p(4)))

    draw_chip(canvas, spec.RECTS["FPS_CHIP"])
    draw_chip(canvas, spec.RECTS["PING_CHIP"])
    ImageDraw.Draw(canvas).line([(p(812), p(21)), (p(812), p(43))], fill=(76, 58, 107, 255), width=p(1))

    draw_card(canvas, spec.RECTS["FEATURES"], spec.TABS["FEATURES_TAB"])
    draw_card(canvas, spec.RECTS["ADVANCED"], spec.TABS["ADV_TAB"])
    draw_card(canvas, spec.RECTS["INFO"], spec.TABS["INFO_TAB"])
    draw_portrait(canvas, portrait, icons)

    # Footer ornaments in the info card.
    fx0, fy0, fx1, fy1 = spec.RECTS["INFO_FOOTER"]
    cy = (fy0 + fy1) / 2
    ornament = blank(size)
    od = ImageDraw.Draw(ornament)
    od.line([(p(fx0 + 18), p(cy)), (p(fx0 + 70), p(cy))], fill=PURPLE + (200,), width=p(1.2))
    od.line([(p(fx1 - 70), p(cy)), (p(fx1 - 18), p(cy))], fill=PURPLE + (200,), width=p(1.2))
    canvas.alpha_composite(ornament)

    finish_border(canvas, spec.RECTS["SIDEBAR"], radius, (124, 58, 237), 1.6)
    finish_border(canvas, spec.RECTS["MAIN"], radius, (124, 58, 237), 1.6)
    return canvas.resize((p(spec.CANVAS_W, S), p(spec.CANVAS_H, S)), Image.LANCZOS)


def build_login_bg(portrait, icons) -> Image.Image:
    size = (p(spec.CANVAS_W), p(spec.CANVAS_H))
    canvas = blank(size)
    radius = spec.VALUES["PANEL_RADIUS"]
    full = (4, 4, 996, 476)
    mask = draw_panel(canvas, full, radius, (26, 12, 47, 252), (11, 6, 20, 252), PURPLE)
    streaks(canvas, mask, (500, 4, 996, 130), 16, 22, seed=9)
    streaks(canvas, mask, full, 10, 8, seed=21)

    # Portrait hero on the left, right edge melted into the panel.
    hero = spec.RECTS["LOGIN_HERO"]
    hx0, hy0, hx1, hy1 = box(hero)
    hw, hh = hx1 - hx0, hy1 - hy0
    art = cover(portrait, (hw, hh), focus=(0.5, 0.14))
    ramp = Image.new("L", (hw, hh), 255)
    rd = ImageDraw.Draw(ramp)
    edge = int(hw * 0.3)
    for x in range(edge):
        rd.line([(hw - edge + x, 0), (hw - edge + x, hh)], fill=int(255 * (1 - x / edge) ** 1.3))
    art.putalpha(ImageChops.multiply(art.getchannel("A"), ramp))
    layer = blank(size)
    layer.alpha_composite(art, (hx0, hy0))
    paste_masked(canvas, layer, rounded_mask(size, (hx0, hy0, hx1, hy1), p(radius - 2)))
    shade = blank(size)
    sd = ImageDraw.Draw(shade)
    sd.rectangle((hx0, p(hero[3] - 150), hx1, hy1), fill=(10, 5, 22, 150))
    paste_masked(canvas, shade.filter(ImageFilter.GaussianBlur(p(20))),
                 rounded_mask(size, (hx0, hy0, hx1, hy1), p(radius - 2)))

    brand = text_layer([("MORA", (255, 255, 255, 255)), ("CORE", (192, 120, 255, 255))],
                       font("Bangers-Regular.ttf", 40), spacing=p(1.2))
    brand = skew(brand, -0.16)
    brand = with_glow(brand, PURPLE, p(5), strength=1.4, pad=p(10))
    canvas.alpha_composite(brand, (p(hero[0] + 26), p(hero[3] - 96)))
    sub = text_layer([("MOD MENU", (205, 165, 255, 255))], font("Bangers-Regular.ttf", 20), spacing=p(2.2))
    sub = skew(sub, -0.16)
    sub = with_glow(sub, PURPLE, p(3), strength=1.1, pad=p(6))
    canvas.alpha_composite(sub, (p(hero[0] + 30), p(hero[3] - 58)))
    neon_stroke(canvas, [icons["crown"]], (hero[0] + 24, hero[1] + 18, hero[0] + 70, hero[1] + 64), stroke=1.3, blur=7)
    sparkle(canvas, icons, (hero[2] - 40, hero[1] + 40), 12)
    sparkle(canvas, icons, (hero[0] + 30, hero[1] + 150), 8, PURPLE_SOFT)

    # Form card on the right.
    card = spec.RECTS["LOGIN_CARD"]
    card_px = box(card)
    glow_outline(canvas, card_px, p(spec.VALUES["CARD_RADIUS"]), PURPLE, p(3), p(6), 150)
    cmask = rounded_mask(size, card_px, p(spec.VALUES["CARD_RADIUS"]))
    paste_masked(canvas, vgradient(size, (30, 16, 54, 250), (17, 9, 32, 250)), cmask)
    paste_masked(canvas, radial(size, ((card_px[0] + card_px[2]) / 2, card_px[1] + p(40)), p(260), PURPLE_DEEP, 90), cmask)
    finish_border(canvas, card, spec.VALUES["CARD_RADIUS"], PURPLE_DEEP, 1.4)

    # Field slots and a pill button base so the views sit in obvious wells.
    for key in ("LOGIN_USER", "LOGIN_KEY"):
        fx = box(spec.RECTS[key])
        draw = ImageDraw.Draw(canvas)
        draw.rounded_rectangle(fx, radius=p(12), fill=(13, 8, 24, 235), outline=(74, 52, 120, 255), width=p(1))
    bx = box(spec.RECTS["LOGIN_BUTTON"])
    bh = bx[3] - bx[1]
    bmask = rounded_mask(size, bx, bh // 2)
    paste_masked(canvas, hgradient(size, (186, 104, 255, 255), (110, 42, 214, 255)), bmask)
    glow_outline(canvas, bx, bh // 2, PURPLE, p(3), p(5), 150)
    finish_border(canvas, spec.RECTS["LOGIN_BUTTON"], bh / 2 / R, PURPLE_SOFT, 1.2, highlight=False)

    finish_border(canvas, full, radius, (124, 58, 237), 1.6)
    return canvas.resize((p(spec.CANVAS_W, S), p(spec.CANVAS_H, S)), Image.LANCZOS)


def build_nav_glow() -> Image.Image:
    v = spec.VALUES
    pad = v["NAV_GLOW_PAD"]
    w_u, h_u = v["NAV_X1"] - v["NAV_X0"] + pad * 2, v["NAV_H"] + pad * 2
    size = (p(w_u), p(h_u))
    img = blank(size)
    pill = (p(pad), p(pad), p(w_u - pad), p(h_u - pad))
    radius = p(v["NAV_H"] / 2 - 3)
    glow_outline(img, pill, radius, (182, 110, 255), p(4), p(5), 230)
    mask = rounded_mask(size, pill, radius)
    paste_masked(img, hgradient(size, (178, 96, 255, 255), (118, 46, 226, 255)), mask)
    paste_masked(img, vgradient(size, (255, 255, 255, 50), (255, 255, 255, 0)), mask)
    ImageDraw.Draw(img).rounded_rectangle(pill, radius=radius, outline=(240, 222, 255, 235), width=p(1.4))
    return img.resize((p(w_u, S), p(h_u, S)), Image.LANCZOS)


def build_orb(source, center=(0.47, 0.46), size=0.58) -> Image.Image:
    """Round floating icon cut from the face of the portrait artwork."""
    n = 192
    big = n * 2
    img = blank((big, big))
    side = int(min(source.width, source.height) * size)
    cx, cy = int(source.width * center[0]), int(source.height * center[1])
    left = max(0, min(source.width - side, cx - side // 2))
    top = max(0, min(source.height - side, cy - side // 2))
    face = source.crop((left, top, left + side, top + side)).resize((big, big), Image.LANCZOS)
    ring = Image.new("L", (big, big), 0)
    ImageDraw.Draw(ring).ellipse((14, 14, big - 14, big - 14), fill=255)
    paste_masked(img, face, ring)
    glow = blank((big, big))
    ImageDraw.Draw(glow).ellipse((10, 10, big - 10, big - 10), outline=PURPLE + (255,), width=10)
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(6)))
    ImageDraw.Draw(img).ellipse((12, 12, big - 12, big - 12), outline=(224, 196, 255, 255), width=6)
    return img.resize((n, n), Image.LANCZOS)


ICON_NAMES = ["crown", "bolt", "crosshair", "eyeoff", "star", "rocket", "tune", "palette", "sun", "shield",
              "version", "author", "status", "home", "settings", "info", "exit", "chevron", "heart", "sparkle"]


def build_icons(icons) -> dict[str, bytes]:
    return {f"icon_{name}": png_bytes(svg_icon(icons[name], 72)) for name in ICON_NAMES}


# ----------------------------------------------------------------------------- outputs
def write_assets_header(assets: dict[str, bytes]) -> None:
    lines = [
        "// Generated by tools/moracore/build_assets.py. Do not edit by hand.",
        "#pragma once",
        "#include <cstddef>",
        "",
        "struct MoraAsset {",
        "    const char *name;",
        "    const unsigned char *data;",
        "    size_t size;",
        "};",
        "",
    ]
    entries = []
    for index, (name, data) in enumerate(sorted(assets.items())):
        symbol = f"kMoraAsset{index}"
        lines.append(f"// {name}: {len(data)} bytes")
        lines.append(f"static const unsigned char {symbol}[] = {{")
        for start in range(0, len(data), 40):
            lines.append("    " + ",".join(str(b) for b in data[start:start + 40]) + ",")
        lines.append("};")
        entries.append(f'    {{"{name}", {symbol}, sizeof({symbol})}},')
    lines.append("")
    lines.append("static const MoraAsset kMoraAssets[] = {")
    lines.extend(entries)
    lines.append("};")
    lines.append("")
    target = ROOT / "app/src/main/jni/Menu/MoraAssets.hpp"
    target.write_text("\n".join(lines))


def write_spec_java() -> None:
    out = [
        "package com.mora.moramenu;",
        "",
        "// Generated by tools/moracore/build_assets.py from tools/moracore/spec.py. Do not edit by hand.",
        "// Values are design units on a " + f"{spec.CANVAS_W} x {spec.CANVAS_H} canvas.",
        "final class MoraSpec {",
        "    private MoraSpec() {",
        "    }",
        "",
    ]
    for name, rect in spec.RECTS.items():
        out.append(f"    static final float[] {name} = {{{', '.join(f'{v}f' for v in rect)}}};")
    for name, tab in spec.TABS.items():
        out.append(f"    static final float[] {name} = {{{', '.join(f'{v}f' for v in tab)}}};")
    out.append("")
    for name, value in spec.VALUES.items():
        out.append(f"    static final float {name} = {value}f;")
    out.append("")
    labels = ", ".join(f'"{label}"' for label in spec.NAV_ITEMS)
    out.append(f"    static final String[] NAV_ITEMS = {{{labels}}};")
    out.append("}")
    out.append("")
    (ROOT / "app/src/main/java/com/mora/moramenu/MoraSpec.java").write_text("\n".join(out))


# ----------------------------------------------------------------------------- preview mock
def build_preview(background: Image.Image, icon_images: dict[str, Image.Image], features) -> Image.Image:
    """Approximate the native layer with Pillow so the composition can be reviewed quickly."""
    scale = S
    canvas = background.copy()
    draw = ImageDraw.Draw(canvas)
    v = spec.VALUES
    rx = spec.RECTS

    def put_icon(name, rect, color):
        x0, y0, x1, y1 = box(rect, scale)
        icon = tint(icon_images[name].resize((x1 - x0, y1 - y0), Image.LANCZOS), color)
        canvas.alpha_composite(icon, (x0, y0))

    def put_text(text, rect, size, color, weight="SemiBold", align="left", italic=False):
        name = {"Regular": "BeVietnamPro-Regular.ttf", "SemiBold": "BeVietnamPro-SemiBold.ttf",
                "Bold": "BeVietnamPro-Bold.ttf"}[weight]
        if italic:
            name = "BeVietnamPro-ExtraBoldItalic.ttf"
        f = font(name, size, scale)
        x0, y0, x1, y1 = box(rect, scale)
        tw = draw.textlength(text, font=f)
        bbox = f.getbbox("Ag")
        th = bbox[3] - bbox[1]
        ty = y0 + (y1 - y0 - th) / 2 - bbox[1]
        tx = x0 if align == "left" else (x1 - tw if align == "right" else x0 + (x1 - x0 - tw) / 2)
        draw.text((tx, ty), text, font=f, fill=color)

    # Navigation.
    glow = build_nav_glow()
    pad = v["NAV_GLOW_PAD"]
    for i, label in enumerate(spec.NAV_ITEMS):
        y0 = v["NAV_Y0"] + i * (v["NAV_H"] + v["NAV_GAP"])
        selected = i == 0
        if selected:
            canvas.alpha_composite(glow, (p(v["NAV_X0"] - pad, scale), p(y0 - pad, scale)))
        icon = ["home", "settings", "palette", "info", "exit"][i]
        iy = y0 + (v["NAV_H"] - v["NAV_ICON_SIZE"]) / 2
        put_icon(icon, (v["NAV_ICON_X0"], iy, v["NAV_ICON_X0"] + v["NAV_ICON_SIZE"], iy + v["NAV_ICON_SIZE"]),
                 (255, 255, 255) if selected else (200, 168, 255))
        put_text(label, (v["NAV_LABEL_X0"], y0, v["NAV_CHEVRON_X0"], y0 + v["NAV_H"]), v["TEXT_NAV"],
                 (255, 255, 255) if selected else (205, 180, 255), "SemiBold")
        if selected:
            put_icon("chevron", (v["NAV_CHEVRON_X0"], y0 + 9, v["NAV_CHEVRON_X0"] + 18, y0 + 27), (255, 255, 255))

    put_text("MoraCore Menu", rx["SIDE_FOOTER_TITLE"], v["TEXT_SIDE_TITLE"], (255, 255, 255), "Bold")
    put_text("Enjoy your game! ♡", rx["SIDE_FOOTER_SUB"], v["TEXT_SIDE_SUB"], (170, 156, 196), "Regular")

    put_icon("star", rx["HEADER_STAR"], PURPLE)
    put_text("MoraCore Mod Menu v1.5.0", rx["HEADER_TITLE"], v["TEXT_HEADER"], (255, 255, 255), "Bold")
    x0, y0, x1, y1 = box(rx["FPS_DOT"], scale)
    draw.ellipse((x0, y0, x1, y1), fill=(66, 232, 154))
    put_text("FPS: 60", rx["FPS_TEXT"], v["TEXT_CHIP"], (232, 222, 250), "SemiBold")
    put_icon("bolt", rx["PING_ICON"], PURPLE)
    put_text("Ping: 32ms", rx["PING_TEXT"], v["TEXT_CHIP"], (232, 222, 250), "SemiBold")
    put_icon("settings", rx["GEAR"], (200, 168, 255))

    put_icon("rocket", rx["FEATURES_TAB_ICON"], (255, 255, 255))
    put_text("Tính Năng Chính", rx["FEATURES_TAB_TEXT"], v["TEXT_TAB"], (255, 255, 255), "Bold")
    lx0, ly0, lx1, ly1 = rx["FEATURES_LIST"]
    for i, (title, desc, icon, color) in enumerate(features):
        ry = ly0 + i * v["ROW_H"]
        iy = ry + (v["ROW_H"] - v["ROW_ICON_SIZE"]) / 2
        put_icon(icon, (lx0 + v["ROW_ICON_X0"], iy, lx0 + v["ROW_ICON_X0"] + v["ROW_ICON_SIZE"],
                        iy + v["ROW_ICON_SIZE"]), color)
        put_text(title, (lx0 + v["ROW_TEXT_X0"], ry + v["ROW_TITLE_Y0"], lx0 + v["ROW_TEXT_X1"],
                         ry + v["ROW_TITLE_Y1"]), v["TEXT_ROW_TITLE"], (255, 255, 255), "SemiBold")
        put_text(desc, (lx0 + v["ROW_TEXT_X0"], ry + v["ROW_DESC_Y0"], lx0 + v["ROW_TEXT_X1"],
                        ry + v["ROW_DESC_Y1"]), v["TEXT_ROW_DESC"], (160, 146, 186), "Regular")
        tx0 = lx0 + v["ROW_TOGGLE_X0"]
        ty0 = ry + (v["ROW_H"] - v["ROW_TOGGLE_H"]) / 2
        t = box((tx0, ty0, tx0 + v["ROW_TOGGLE_W"], ty0 + v["ROW_TOGGLE_H"]), scale)
        draw.rounded_rectangle(t, radius=(t[3] - t[1]) // 2, fill=(139, 61, 247))
        r = (t[3] - t[1]) // 2 - p(3, scale)
        cx, cy = t[2] - (t[3] - t[1]) // 2, (t[1] + t[3]) // 2
        draw.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 255, 255))
        if i < len(features) - 1:
            yline = p(ry + v["ROW_H"], scale)
            draw.line([(p(lx0 + v["ROW_DIVIDER_X0"], scale), yline), (p(lx0 + v["ROW_DIVIDER_X1"], scale), yline)],
                      fill=(43, 30, 69), width=max(1, p(1, scale)))

    put_icon("tune", rx["ADV_TAB_ICON"], (255, 255, 255))
    put_text("Tùy Chỉnh Nâng Cao", rx["ADV_TAB_TEXT"], v["TEXT_TAB"], (255, 255, 255), "Bold")
    put_icon("palette", rx["ADV_ROW1_ICON"], PURPLE_SOFT)
    put_text("Chỉnh Màu UI", rx["ADV_ROW1_TITLE"], v["TEXT_ADV_TITLE"], (255, 255, 255), "SemiBold")
    put_text("Thay đổi màu sắc giao diện", rx["ADV_ROW1_DESC"], v["TEXT_ADV_DESC"], (160, 146, 186), "Regular")
    put_icon("chevron", rx["ADV_CHEVRON"], PURPLE_SOFT)
    put_icon("sun", rx["ADV_ROW2_ICON"], PURPLE_SOFT)
    put_text("Độ Trong Suốt", rx["ADV_ROW2_TITLE"], v["TEXT_ADV_TITLE"], (255, 255, 255), "SemiBold")
    put_text("Điều chỉnh độ trong suốt", rx["ADV_ROW2_DESC"], v["TEXT_ADV_DESC"], (160, 146, 186), "Regular")
    sx0, sy0, sx1, sy1 = rx["ADV_SLIDER"]
    cy = (sy0 + sy1) / 2
    draw.rounded_rectangle(box((sx0 + 6, cy - 2, sx1 - 6, cy + 2), scale), radius=p(2, scale), fill=(74, 58, 99))
    draw.rounded_rectangle(box((sx0 + 6, cy - 2, sx1 - 6, cy + 2), scale), radius=p(2, scale), fill=PURPLE)
    k = box((sx1 - 6 - 8, cy - 8, sx1 - 6 + 8, cy + 8), scale)
    draw.ellipse(k, fill=(196, 140, 255))
    put_text("100%", rx["ADV_PERCENT"], v["TEXT_INFO"], PURPLE_SOFT, "SemiBold", "right")

    put_icon("shield", rx["INFO_TAB_ICON"], (255, 255, 255))
    put_text("Thông Tin", rx["INFO_TAB_TEXT"], v["TEXT_TAB"], (255, 255, 255), "Bold")
    rows = [("version", "Phiên bản:", "v1.5.0"), ("author", "Tác giả:", "MoraCore Team"),
            ("status", "Trạng thái:", "● Đã sẵn sàng")]
    for i, (icon, label, value) in enumerate(rows):
        ry = v["INFO_ROW_Y0"] + i * v["INFO_ROW_H"]
        iy = ry + (v["INFO_ROW_H"] - v["INFO_ICON_SIZE"]) / 2
        put_icon(icon, (v["INFO_ICON_X0"], iy, v["INFO_ICON_X0"] + v["INFO_ICON_SIZE"], iy + v["INFO_ICON_SIZE"]),
                 PURPLE)
        put_text(label, (v["INFO_LABEL_X0"], ry, 820, ry + v["INFO_ROW_H"]), v["TEXT_INFO"], (170, 156, 196),
                 "Regular")
        put_text(value, (800, ry, v["INFO_VALUE_X1"], ry + v["INFO_ROW_H"]), v["TEXT_INFO"],
                 (66, 232, 154) if icon == "status" else (255, 255, 255), "SemiBold", "right")
    put_text("MoraCore - Stronger Together ♡", rx["INFO_FOOTER"], v["TEXT_FOOTER"], (181, 124, 255), "Bold",
             "center", italic=True)
    return canvas


DEMO_FEATURES = [
    ("Bất Tử", "Không bị chết trong game", "crown", GOLD),
    ("Siêu Tốc", "Di chuyển nhanh hơn", "bolt", GOLD),
    ("Aim Trợ Lực", "Hỗ trợ ngắm chuẩn hơn", "crosshair", (192, 120, 255)),
    ("Ẩn Người Chơi", "Ẩn người chơi khác", "eyeoff", (192, 120, 255)),
    ("Tăng Damage", "Gây nhiều sát thương hơn", "star", (192, 120, 255)),
]


def main() -> None:
    fetch_fonts()
    icons = json.loads((HERE / "icons.json").read_text())
    chibi = purple_lift(Image.open(HERE / "art/chibi.png").convert("RGBA"))
    portrait = Image.open(HERE / "art/portrait.png").convert("RGBA")

    background = build_background(chibi, portrait, icons)
    login_bg = build_login_bg(portrait, icons)
    nav_glow = build_nav_glow()
    orb = build_orb(portrait)
    icon_pngs = build_icons(icons)

    assets = {
        "background": webp_bytes(background, 90),
        "login_bg": webp_bytes(login_bg, 90),
        "nav_glow": png_bytes(nav_glow),
        "orb": png_bytes(orb),
    }
    assets.update(icon_pngs)
    write_assets_header(assets)
    write_spec_java()

    icon_images = {name: Image.open(io.BytesIO(icon_pngs[f"icon_{name}"])).convert("RGBA") for name in ICON_NAMES}
    preview = build_preview(background, icon_images, DEMO_FEATURES)
    preview.convert("RGB").save(ROOT / "Docs/MoraCore-preview.png", optimize=True)
    out_dir = HERE / "out"
    (out_dir / "assets").mkdir(parents=True, exist_ok=True)
    for name, data in assets.items():
        ext = "webp" if data[:4] == b"RIFF" else "png"
        (out_dir / "assets" / f"{name}.{ext}").write_bytes(data)
    background.save(out_dir / "background.png")
    nav_glow.save(out_dir / "nav_glow.png")
    orb.save(out_dir / "orb.png")
    total = sum(len(b) for b in assets.values())
    print(f"assets: {len(assets)} files, {total / 1024:.0f} KiB embedded; background {len(assets['background']) / 1024:.0f} KiB")


if __name__ == "__main__":
    main()
