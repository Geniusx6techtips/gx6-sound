#!/usr/bin/env python3
"""Generate the OLD (pre-v1.2.0) GX6 Sound launcher icon set.

Superseded in v1.2.0 by the GX6 family icon (equaliser bars + red
"6" chip, drawn procedurally with no fonts). Do not run this to
regenerate the shipped icon; it is kept as provenance for the old
artwork only.

Copyright (c) 2026 GeniusX6 (Adhip Pandey) — MIT licence.

GX family: near-black background, red G / green X. The Sound mark is
bold "GX" over a sound-wave of rounded bars running red -> green,
distinct from GX6 Cam's lens and GX6 Remote's monitor. Readable at 48px.

Outputs: app/src/main/res/mipmap-*/ic_launcher{,_round,_foreground,
_background}.png and demo/icon-sheet.png. Requires Pillow (PIL).
"""
import os

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

GX_BLACK = (7, 10, 18)
SURFACE_2 = (17, 22, 31)
TEXT = (242, 245, 249)
GX_RED = (232, 38, 45)
GX_RED_BRIGHT = (255, 59, 48)
GX_GREEN = (34, 197, 94)
GX_GREEN_BRIGHT = (62, 207, 151)

SS = 4
FONT_CANDIDATES = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
]


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def background(size):
    s = size * SS
    small = 128
    grad = Image.new("RGB", (small, small), GX_BLACK)
    px = grad.load()
    for y in range(small):
        for x in range(small):
            px[x, y] = lerp(GX_BLACK, SURFACE_2, (x + y) / (2 * small))
    img = grad.resize((s, s), Image.BILINEAR)
    glow = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(glow)
    d.ellipse([-s * 0.45, -s * 0.55, s * 0.55, s * 0.45], fill=GX_RED + (44,))
    d.ellipse([s * 0.55, s * 0.60, s * 1.5, s * 1.55], fill=GX_GREEN + (44,))
    glow = glow.filter(ImageFilter.GaussianBlur(s * 0.09))
    img = Image.alpha_composite(img.convert("RGBA"), glow)
    return img.resize((size, size), Image.LANCZOS)


def font(px):
    for path in FONT_CANDIDATES:
        if os.path.exists(path):
            return ImageFont.truetype(path, px)
    return ImageFont.load_default()


def foreground(size):
    """Transparent layer: GX letters + wave bars, inside the safe zone."""
    s = size * SS
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # GX letters, red G / green X, centred in upper half.
    f = font(round(s * 0.34))
    g_box = d.textbbox((0, 0), "G", font=f)
    x_box = d.textbbox((0, 0), "X", font=f)
    gw, xw = g_box[2] - g_box[0], x_box[2] - x_box[0]
    total_w = gw + xw + s * 0.015
    start_x = (s - total_w) / 2
    top_y = s * 0.16
    d.text((start_x - g_box[0], top_y - g_box[1]), "G",
           font=f, fill=GX_RED_BRIGHT + (255,))
    d.text((start_x + gw + s * 0.015 - x_box[0], top_y - x_box[1]), "X",
           font=f, fill=GX_GREEN_BRIGHT + (255,))
    # Sound-wave bars below, red -> green.
    heights = [0.10, 0.18, 0.27, 0.36, 0.27, 0.18, 0.10]
    bar_w = s * 0.052
    gap = s * 0.034
    wave_w = len(heights) * bar_w + (len(heights) - 1) * gap
    x = (s - wave_w) / 2
    cy = s * 0.68
    for i, h in enumerate(heights):
        colour = lerp(GX_RED_BRIGHT, GX_GREEN_BRIGHT, i / (len(heights) - 1))
        bh = s * h
        d.rounded_rectangle(
            [x, cy - bh / 2, x + bar_w, cy + bh / 2],
            radius=bar_w / 2, fill=colour + (255,))
        x += bar_w + gap
    return img.resize((size, size), Image.LANCZOS)


def full_icon(size, round_mask=False):
    img = background(size)
    img.alpha_composite(foreground(size))
    if round_mask:
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, size, size], fill=255)
        out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        out.paste(img, (0, 0), mask)
        return out
    return img


def main():
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96,
                 "xxhdpi": 144, "xxxhdpi": 192}
    for name, px in densities.items():
        folder = os.path.join(ROOT, "app/src/main/res", f"mipmap-{name}")
        os.makedirs(folder, exist_ok=True)
        full_icon(px).save(os.path.join(folder, "ic_launcher.png"))
        full_icon(px, round_mask=True).save(
            os.path.join(folder, "ic_launcher_round.png"))
        # Adaptive layers are 108dp: scale by 108/48.
        layer = round(px * 108 / 48)
        background(layer).save(os.path.join(folder, "ic_launcher_background.png"))
        foreground(layer).save(os.path.join(folder, "ic_launcher_foreground.png"))
    demo = os.path.join(ROOT, "demo")
    os.makedirs(demo, exist_ok=True)
    sheet = Image.new("RGBA", (1024, 512), GX_BLACK + (255,))
    sheet.alpha_composite(full_icon(512), (0, 0))
    sheet.alpha_composite(full_icon(512, round_mask=True), (512, 0))
    sheet.convert("RGB").save(os.path.join(demo, "icon-sheet.png"))
    print("icons written")


if __name__ == "__main__":
    main()
