#!/usr/bin/env python3
"""Tune GX6 v1.3.0 screenshot/mock renders.

Original procedural renders drawn from the GX design-system tokens
(same values as ui/GxTheme.kt) — no third-party art, no device
capture. They show the shipped layout: top bar + status pill,
tip card, cards, buttons, bottom nav, light + dark.
Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
"""
import math
import os
from PIL import Image, ImageDraw, ImageFont

OUT = os.path.join(os.path.dirname(__file__), "..", "screenshots-v1.3")
os.makedirs(OUT, exist_ok=True)
W, H = 900, 1950
REG = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

DARK = dict(bg="#070A12", bar="#0D1219", card="#11161F", elev="#1A2230",
            border="#232D3D", text="#F2F5F9", sec="#A8B3C2", mut="#7C8798",
            red="#FF3B30", red_strong="#D81F26", green="#22C55E",
            green_dark="#15803D", warn="#FACC15")
LIGHT = dict(bg="#F7F8FA", bar="#FFFFFF", card="#FFFFFF", elev="#EEF1F5",
             border="#D9DEE7", text="#111827", sec="#475569", mut="#64748B",
             red="#B91C1C", red_strong="#B91C1C", green="#15803D",
             green_dark="#166534", warn="#B45309")


def font(size, bold=False):
    return ImageFont.truetype(BOLD if bold else REG, size)


def rr(d, box, r, fill=None, outline=None, width=2):
    d.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=width)


def wrap(d, text, f, maxw):
    words, lines, cur = text.split(), [], ""
    for w in words:
        t = (cur + " " + w).strip()
        if d.textlength(t, font=f) <= maxw:
            cur = t
        else:
            lines.append(cur); cur = w
    if cur:
        lines.append(cur)
    return lines


def text_block(d, x, y, text, f, color, maxw, lh=1.35):
    for line in wrap(d, text, f, maxw):
        d.text((x, y), line, font=f, fill=color)
        y += int(f.size * lh)
    return y


def header(d, c):
    rr(d, (50, 56, 130, 136), 24, fill=c["red_strong"])
    d.text((90, 96), "6", font=font(52, True), fill="#FFFFFF", anchor="mm")
    d.text((156, 62), "Tune ", font=font(56, True), fill=c["text"])
    x = 156 + d.textlength("Tune ", font=font(56, True))
    d.text((x, 62), "G", font=font(56, True), fill=c["red"])
    x += d.textlength("G", font=font(56, True))
    d.text((x, 62), "X", font=font(56, True), fill=c["green"])
    x += d.textlength("X", font=font(56, True))
    d.text((x, 62), "6", font=font(56, True), fill=c["text"])
    rr(d, (640, 66, 850, 126), 30, fill=c["elev"], outline=c["border"])
    d.ellipse((668, 88, 686, 106), fill=c["green"])
    d.text((698, 82), "GX6 ON", font=font(28, True), fill=c["green"])
    d.text((50, 152), "Premium flagship-style warm tuning — free, unlimited.",
           font=font(29), fill=c["sec"])


def bottom_nav(d, c, active):
    d.rectangle((0, H - 190, W, H), fill=c["bar"])
    d.line((0, H - 190, W, H - 190), fill=c["border"], width=2)
    tabs = [("⌂", "Home"), ("♪", "Presets"), ("≋", "Equaliser"),
            ("◎", "Scan"), ("⚙", "Settings")]
    for i, (sym, name) in enumerate(tabs):
        cx = int((i + 0.5) * W / 5)
        if i == active:
            rr(d, (cx - 78, H - 176, cx + 78, H - 36), 32,
               fill=c["elev"], outline=c["border"])
        col = c["green"] if i == active else c["mut"]
        d.text((cx, H - 150), sym, font=font(44), fill=col, anchor="ma")
        d.text((cx, H - 92), name, font=font(26, True), fill=col, anchor="ma")


def card(d, c, y, h, outline=None):
    rr(d, (50, y, 850, y + h), 32, fill=c["card"],
       outline=outline or c["border"], width=3 if outline else 2)
    return y + 36


def section(d, c, y, title):
    d.text((50, y), title, font=font(28, True), fill=c["sec"])
    return y + 52


def button(d, c, box, label, primary=True):
    if primary:
        rr(d, box, 24, fill=c["red_strong"])
        col = "#FFFFFF"
    else:
        rr(d, box, 24, fill=c["elev"], outline=c["border"])
        col = c["text"]
    d.text(((box[0] + box[2]) / 2, (box[1] + box[3]) / 2), label,
           font=font(32, primary), fill=col, anchor="mm")


def slider(d, c, x, y, w, frac):
    d.rounded_rectangle((x, y - 6, x + w, y + 6), radius=6, fill=c["elev"])
    d.rounded_rectangle((x, y - 6, x + int(w * frac), y + 6), radius=6,
                        fill=c["green"])
    cx = x + int(w * frac)
    d.ellipse((cx - 22, y - 22, cx + 22, y + 22), fill=c["green"])


def base(c, active):
    img = Image.new("RGB", (W, H), c["bg"])
    d = ImageDraw.Draw(img)
    header(d, c)
    bottom_nav(d, c, active)
    return img, d


def home(c, name, tip=True):
    img, d = base(c, 0)
    y = 230
    if tip:
        inner = card(d, c, y, 470, outline=c["green"])
        d.text((86, inner), "Quick tips", font=font(34, True), fill=c["text"])
        d.text((790, inner), "✕", font=font(34), fill=c["sec"], anchor="ma")
        yy = inner + 62
        for b in ["Flip the big A/B switch to hear GX6 tuning vs your original sound.",
                  "Turn off your phone maker's own sound effects so only Tune GX6 is tuning.",
                  "Volume Boost is yours to set — Settings has an optional safety cap."]:
            yy = text_block(d, 86, yy, "•  " + b, font(29), c["sec"], 730)
            yy += 8
        button(d, c, (300, y + 360, 580, y + 436), "Show next time", primary=False)
        button(d, c, (600, y + 360, 814, y + 436), "Got it")
        y += 506
    rr(d, (50, y, 850, y + 150), 32, fill=c["green_dark"], outline=c["green"], width=3)
    d.text((450, y + 75), "●  GX6 ON — tap for original (A/B)",
           font=font(36, True), fill="#FFFFFF", anchor="mm")
    y += 186
    inner = card(d, c, y, 190)
    d.text((86, inner), "NOW PLAYING THROUGH", font=font(26, True), fill=c["sec"])
    d.text((86, inner + 52), "Output: Speaker  ·  Preset: GX Signature Warm",
           font=font(30), fill=c["text"])
    d.text((86, inner + 104), "● Equaliser  ● Bass  ● Width  ● Loudness  ● Limiter",
           font=font(27), fill=c["text"])
    y += 238
    y = section(d, c, y, "VOLUME — YOU DECIDE")
    inner = card(d, c, y, 300)
    d.text((86, inner), "Volume boost  +5.0 dB  ·  Loud", font=font(40, True), fill=c["text"])
    slider(d, c, 100, inner + 130, 700, 5 / 12)
    d.text((86, inner + 176), "0 dB\nNormal", font=font(26), fill=c["mut"])
    d.text((450, inner + 176), "+6 dB\nLoud", font=font(26), fill=c["mut"], anchor="ma")
    d.text((814, inner + 176), "+12 dB\nMax", font=font(26), fill=c["mut"], anchor="ra")
    img.save(os.path.join(OUT, name))
    print(name)


def presets(c, name):
    img, d = base(c, 1)
    y = section(d, c, 240, "ALL PRESETS — FREE, UNLIMITED")
    items = [("GX Signature Warm", "Warm, full, smooth treble — the default", True),
             ("GX Signature Bass", "More low-end weight for music", False),
             ("GX Signature Voice", "Warm but speech-forward", False),
             ("Movie / Cinema", "Dialogue clarity + cinematic low end", False),
             ("Music Live", "Presence, air, wide stage", False),
             ("Podcast / Voice", "Cut rumble, lift speech", False),
             ("Gaming", "Footsteps and detail, controlled rumble", False),
             ("Bass Head", "Maximum bass — headphones recommended", False)]
    for i in range(0, len(items), 2):
        for j in range(2):
            title, desc, active = items[i + j]
            x = 50 + j * 415
            rr(d, (x, y, x + 385, y + 196), 32,
               fill=c["elev"] if active else c["card"],
               outline=c["green"] if active else c["border"],
               width=4 if active else 2)
            yy = text_block(d, x + 28, y + 26, title, font(31, True),
                            c["text"] if active else c["sec"], 330)
            text_block(d, x + 28, yy + 4, desc, font(27), c["sec"], 330)
        y += 224
    y = section(d, c, y + 8, "YOUR PRESETS")
    inner = card(d, c, y, 210)
    d.text((450, inner + 6), "♪", font=font(56), fill=c["mut"], anchor="ma")
    d.text((450, inner + 86), "No saved presets yet", font=font(32, True),
           fill=c["text"], anchor="ma")
    d.text((450, inner + 136), "Tune, name it, tap Save current.",
           font=font(28), fill=c["sec"], anchor="ma")
    img.save(os.path.join(OUT, name))
    print(name)


def equaliser(c, name):
    img, d = base(c, 2)
    y = section(d, c, 240, "EQUALISER")
    inner = card(d, c, y, 470)
    # curve
    gx0, gx1, gy0, gy1 = 110, 800, inner + 20, inner + 300
    for frac in (0.17, 0.5, 0.83):
        yy = gy0 + frac * (gy1 - gy0)
        d.line((gx0, yy, gx1, yy), fill=c["border"], width=2)
    pts = []
    for i in range(101):
        t = i / 100
        db = 3 * math.exp(-((t - 0.08) ** 2) / 0.02) - 2 * math.exp(
            -((t - 0.72) ** 2) / 0.015) + 1 * math.exp(-((t - 0.97) ** 2) / 0.01)
        pts.append((gx0 + t * (gx1 - gx0),
                    gy0 + (1 - (db + 9) / 18) * (gy1 - gy0)))
    d.line(pts, fill=c["green"], width=8, joint="curve")
    for t in (0.05, 0.2, 0.35, 0.5, 0.65, 0.8, 0.95):
        db = 3 * math.exp(-((t - 0.08) ** 2) / 0.02) - 2 * math.exp(
            -((t - 0.72) ** 2) / 0.015) + 1 * math.exp(-((t - 0.97) ** 2) / 0.01)
        px, py = gx0 + t * (gx1 - gx0), gy0 + (1 - (db + 9) / 18) * (gy1 - gy0)
        d.ellipse((px - 11, py - 11, px + 11, py + 11), fill=c["red"])
    for i, lab in enumerate(["63", "125", "250", "500", "1k", "2k", "4k", "8k", "16k"]):
        d.text((gx0 + i * (gx1 - gx0) / 8, gy1 + 14), lab, font=font(24),
               fill=c["mut"], anchor="ma")
    y += 518
    y = section(d, c, y, "ADVANCED")
    inner = card(d, c, y, 430)
    rows = [("Bass boost", 0.55), ("Width (virtualizer)", 0.4),
            ("Balance L ↔ R", 0.5), ("Compressor strength", 0.5)]
    yy = inner + 30
    for label, frac in rows:
        d.text((86, yy - 20), label, font=font(30), fill=c["text"])
        slider(d, c, 470, yy, 330, frac)
        yy += 96
    img.save(os.path.join(OUT, name))
    print(name)


def settings(c, name):
    img, d = base(c, 4)
    y = section(d, c, 240, "APPEARANCE")
    inner = card(d, c, y, 260)
    yy = text_block(d, 86, inner,
                    "Dark is the GX look. System follows your phone's "
                    "light/dark setting; Light and Dark pin it here.",
                    font(29), c["sec"], 730)
    labels = ["System", "Light", "Dark"]
    active = 1 if c is LIGHT else 2
    for i, lab in enumerate(labels):
        x = 86 + i * 248
        if i == active:
            rr(d, (x, yy + 24, x + 228, yy + 116), 46, fill=c["green_dark"],
               outline=c["green"], width=3)
            col = "#FFFFFF"
        else:
            rr(d, (x, yy + 24, x + 228, yy + 116), 46, fill=c["elev"],
               outline=c["border"])
            col = c["sec"]
        d.text((x + 114, yy + 70), lab, font=font(30, i == active),
               fill=col, anchor="mm")
    y += 308
    y = section(d, c, y, "UPDATES")
    inner = card(d, c, y, 330)
    d.text((86, inner), "Tune GX6 v1.3.0", font=font(34, True), fill=c["text"])
    yy = text_block(d, 86, inner + 60,
                    "Checks GitHub Releases in the background. Internet "
                    "is used only for updates — no tracking, no account.",
                    font(29), c["sec"], 730)
    button(d, c, (86, yy + 24, 814, yy + 120), "Check for updates")
    y += 378
    y = section(d, c, y, "ABOUT")
    inner = card(d, c, y, 330)
    d.text((86, inner), "Tune GX6 v1.3.0", font=font(34, True), fill=c["text"])
    yy = text_block(d, 86, inner + 60,
                    "Created by GeniusX6 (Adhip Pandey) — free, unlimited. "
                    "No account, no ads, no subscriptions, no tracking.",
                    font(29), c["sec"], 730)
    button(d, c, (86, yy + 24, 814, yy + 116), "Open-source licences",
           primary=False)
    img.save(os.path.join(OUT, name))
    print(name)


def scan(c, name):
    img, d = base(c, 3)
    y = section(d, c, 240, "YOUR PHONE")
    inner = card(d, c, y, 470)
    d.text((86, inner), "Phone & speaker scan", font=font(34, True), fill=c["text"])
    rr(d, (620, inner - 12, 814, inner + 64), 38, fill=c["elev"],
       outline=c["border"])
    d.text((717, inner + 26), "Rescan", font=font(29), fill=c["sec"], anchor="mm")
    lines = ["Phone: your Android phone", "Android 15 (API 35)",
             "Speakers: stereo", "Outputs: speaker, Bluetooth, USB",
             "Equaliser: 5 bands, -12 to +12 dB",
             "Effects: EQ, bass, width, loudness, limiter"]
    yy = inner + 84
    for line in lines:
        d.text((86, yy), line, font=font(30), fill=c["sec"])
        yy += 56
    y += 518
    y = section(d, c, y, "RECOMMENDATION")
    inner = card(d, c, y, 330)
    yy = text_block(d, 86, inner,
                    "GX Signature Warm suits this phone — stereo speakers "
                    "get the full warm curve with smooth treble.",
                    font(30), c["text"], 730)
    button(d, c, (86, yy + 28, 814, yy + 124), "Apply Recommended")
    y += 378
    y = section(d, c, y, "PRIVACY")
    inner = card(d, c, y, 300)
    text_block(d, 86, inner,
               "Scans only model, Android version, outputs, EQ bands and "
               "effect support. Never messages, contacts, photos, "
               "location or files. No tracking or analytics.",
               font(29), c["sec"], 730)
    img.save(os.path.join(OUT, name))
    print(name)


if __name__ == "__main__":
    home(DARK, "01-home-dark.png")
    presets(DARK, "02-presets-dark.png")
    equaliser(DARK, "03-equaliser-dark.png")
    scan(DARK, "04-scan-dark.png")
    settings(DARK, "05-settings-dark.png")
    home(LIGHT, "06-home-light.png")
    settings(LIGHT, "07-settings-light.png")
