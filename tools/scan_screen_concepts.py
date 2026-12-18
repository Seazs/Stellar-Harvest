"""Mockups of the Targeting Array scan screen (design exploration, nothing goes into the mod).

Usage: python tools/scan_screen_concepts.py <project root>
Writes build/previews/scan_screen/<concept>.png and .gif, and build/previews/scan_screen_sheet.png.
Each GUI is drawn at Minecraft GUI scale (1 px = 1 GUI pixel), then upscaled x3.
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).parent))
import texture_concepts as tc  # noqa: E402
import gui_textures  # noqa: E402

ROOT = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(".")
OUT = ROOT / "build/previews"
SCALE = 3
FONT = ImageFont.load_default_imagefont()
try:
    BIG = ImageFont.truetype("arialbd.ttf", 26)
    MID = ImageFont.truetype("arial.ttf", 18)
except OSError:
    BIG = MID = FONT

W, H = 210, 200          # GUI size
TOP_H = 104              # machine area height, player inventory below

BASE = (198, 198, 198)
LIGHT = (255, 255, 255)
DARK = (85, 85, 85)
EDGE = (0, 0, 0)
SLOT = (139, 139, 139)
SCREEN = (9, 13, 24)
SCREEN_LINE = (30, 52, 70)
TEXT = (64, 64, 64)
CYAN = (79, 216, 255)
GREEN = (95, 230, 140)

ORE = (226, 176, 140)    # the example resource (iron ore spots)
ORE_NAME = "Fer"
ORE_TIER = 3

CLASSES = {  # name, frame color, capacity, richness
    "fragment": ("Fragment", (150, 150, 150), 32, "x0.5"),
    "standard": ("Standard", (232, 236, 242), 64, "x1"),
    "rich": ("Riche", (95, 230, 120), 96, "x2"),
    "motherlode": ("Filon-mere", (80, 170, 255), 128, "x4"),
    "legendary": ("Legendaire", (255, 196, 40), 192, "x10"),
}


# ------------------------------------------------------------------ GUI primitives
def panel(d, x, y, w, h):
    d.rectangle((x + 1, y, x + w - 2, y + h - 1), fill=EDGE)
    d.rectangle((x, y + 1, x + w - 1, y + h - 2), fill=EDGE)
    d.rectangle((x + 1, y + 1, x + w - 2, y + h - 2), fill=BASE)
    d.line((x + 2, y + 1, x + w - 3, y + 1), fill=LIGHT)
    d.line((x + 1, y + 2, x + 1, y + h - 3), fill=LIGHT)
    d.line((x + 2, y + h - 2, x + w - 3, y + h - 2), fill=DARK)
    d.line((x + w - 2, y + 2, x + w - 2, y + h - 3), fill=DARK)


def inset(d, x, y, w, h, fill=SLOT):
    d.rectangle((x, y, x + w - 1, y + h - 1), fill=fill)
    d.line((x, y, x + w - 2, y), fill=(55, 55, 55))
    d.line((x, y, x, y + h - 2), fill=(55, 55, 55))
    d.line((x + 1, y + h - 1, x + w - 1, y + h - 1), fill=LIGHT)
    d.line((x + w - 1, y + 1, x + w - 1, y + h - 1), fill=LIGHT)


def slot(img, d, x, y, item=None):
    inset(d, x, y, 18, 18)
    if item is not None:
        img.alpha_composite(item, (x + 1, y + 1))


def text(d, x, y, s, col=TEXT, shadow=False):
    if shadow:
        d.text((x + 1, y + 1), s, font=FONT, fill=tuple(int(v * 0.25) for v in col[:3]))
    d.text((x, y), s, font=FONT, fill=col)


def text_w(s):
    return int(FONT.getlength(s))


def energy_bar(d, x, y, w, h, frac):
    inset(d, x, y, w, h, fill=(40, 20, 20))
    fill_h = int((h - 2) * frac)
    for i in range(fill_h):
        yy = y + h - 2 - i
        f = i / max(1, h - 2)
        d.line((x + 1, yy, x + w - 2, yy), fill=(int(200 + 55 * f), int(40 + 60 * f), 30))


def bar(d, x, y, w, h, frac, col):
    inset(d, x, y, w, h, fill=(30, 34, 44))
    if frac > 0:
        d.rectangle((x + 1, y + 1, x + 1 + int((w - 3) * frac), y + h - 2), fill=col)


def inventory(img, d, y):
    text(d, 8, y, "Inventaire")
    for r in range(3):
        for c in range(9):
            slot(img, d, 7 + c * 18, y + 11 + r * 18)
    for c in range(9):
        slot(img, d, 7 + c * 18, y + 11 + 58)


def beacon_icon():
    frame, layer = tc.beacon_cell("ingot")
    icon = frame.copy()
    icon.alpha_composite(tc.tint(layer, ORE + (255,)))
    return icon


# ------------------------------------------------------------------ asteroid sprite
def asteroid(n, ore, seed):
    return gui_textures.tinted_asteroid(n, ore, seed)


def glow(n, col, strength=1.0):
    """Soft colored halo behind a found asteroid."""
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    px = img.load()
    c = (n - 1) / 2
    for y in range(n):
        for x in range(n):
            f = 1 - math.hypot(x - c, y - c) / (n / 2)
            if f > 0:
                px[x, y] = col + (int(150 * strength * f * f),)
    return img


def rays(n, col, phase):
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = n / 2
    for k in range(10):
        a = phase + k * math.pi / 5
        d.polygon([(c, c), (c + n * math.cos(a - 0.12), c + n * math.sin(a - 0.12)),
                   (c + n * math.cos(a + 0.12), c + n * math.sin(a + 0.12))], fill=col + (70,))
    return img


# ------------------------------------------------------------------ screen helpers
def stars(layer, x0, y0, w, h, seed, shift=0.0, t=0.0):
    rnd = random.Random(seed)
    px = layer.load()
    for i in range(int(w * h / 40)):
        sx, sy = rnd.uniform(0, w), rnd.uniform(0, h)
        depth = rnd.choice((0.3, 0.6, 1.0))
        x = int((sx - shift * depth * 20) % w)
        tw = 0.6 + 0.4 * math.sin(t * 9 + i)
        v = int((90 + 165 * depth) * tw)
        px[x0 + x, y0 + int(sy)] = (v, v, min(255, v + 25), 255)


def screen_layer(img, x, y, w, h):
    d = ImageDraw.Draw(img)
    inset(d, x - 1, y - 1, w + 2, h + 2, fill=SCREEN)
    return Image.new("RGBA", img.size, (0, 0, 0, 0))


def masked(img, layer, box, mask=None):
    """Composite layer onto img, clipped to box (and to an optional L mask of the box size)."""
    x, y, w, h = box
    crop = layer.crop((x, y, x + w, y + h))
    if mask is not None:
        a = crop.getchannel("A")
        crop.putalpha(Image.composite(a, Image.new("L", a.size, 0), mask))
    img.alpha_composite(crop, (x, y))


def class_banner(d, cx, y, cls):
    name, col, cap, rich = CLASSES[cls]
    s = f"{name} {cap} {rich}"
    w = text_w(s) + 8
    d.rectangle((cx - w // 2, y, cx + w // 2, y + 11), fill=(10, 14, 22), outline=col)
    text(d, cx - w // 2 + 4, y + 1, s, col)


def left_column(img, d, t, found, x=8, y=18, energy=None):
    slot(img, d, x, y, beacon_icon())
    energy_bar(d, x + 22, y, 8, 18, (1 - t) if energy is None else energy)
    text(d, x, y + 22, ORE_NAME)
    text(d, x, y + 33, f"Tier {ORE_TIER}")
    status = "Trouve !" if found else f"{int(t * 100)} %"
    text(d, x, y + 44, status, (30, 120, 60) if found else TEXT)


# ------------------------------------------------------------------ concept A: radar
def concept_radar(t, found=None, frame=0):
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    panel(d, 0, 0, W, H)
    text(d, 8, 4, "Baie de ciblage")
    left_column(img, d, t, found)
    sx, sy, sw, sh = 52, 18, 150, 84
    layer = screen_layer(img, sx, sy, sw, sh)
    ld = ImageDraw.Draw(layer)
    cx, cy, r = sx + sw // 2, sy + sh // 2, 38
    stars(layer, sx, sy, sw, sh, 3, t=frame * 0.1)
    for rr in (13, 26, 38):
        ld.ellipse((cx - rr, cy - rr, cx + rr, cy + rr), outline=SCREEN_LINE + (255,))
    ld.line((cx - r, cy, cx + r, cy), fill=SCREEN_LINE + (255,))
    ld.line((cx, cy - r, cx, cy + r), fill=SCREEN_LINE + (255,))
    target = (cx + 17, cy - 12)
    if found is None:
        sweep = t * 6 * math.pi
        for k in range(36):
            a0 = math.degrees(sweep) - k * 2.2
            ld.pieslice((cx - r, cy - r, cx + r, cy + r), a0 - 2.2, a0, fill=GREEN + (int(150 * (1 - k / 36) ** 2),))
        rnd = random.Random(int(t * 7))
        for _ in range(4):
            a, dd = rnd.uniform(0, 6.28), rnd.uniform(8, 34)
            bx, by = cx + dd * math.cos(a), cy + dd * math.sin(a)
            ld.point([(bx, by), (bx + 1, by)], fill=GREEN + (160,))
        if t > 0.45:  # the signal locks in
            pulse = 3 + int(4 * ((frame % 6) / 6))
            ld.ellipse((target[0] - pulse, target[1] - pulse, target[0] + pulse, target[1] + pulse),
                       outline=(255, 230, 120, 255))
            ld.rectangle((target[0] - 1, target[1] - 1, target[0] + 1, target[1] + 1), fill=(255, 230, 120, 255))
        mask = Image.new("L", (sw, sh), 0)
        ImageDraw.Draw(mask).ellipse((cx - sx - r, cy - sy - r, cx - sx + r, cy - sy + r), fill=255)
        masked(img, layer, (sx, sy, sw, sh))
        bar(d, sx, sy + sh + 2, sw, 4, t, GREEN)
    else:
        col = CLASSES[found][1]
        g = glow(80, col, 1.0 if found in ("motherlode", "legendary") else 0.5)
        layer.alpha_composite(g, (cx - 40, cy - 40))
        if found == "legendary":
            layer.alpha_composite(rays(90, col, frame * 0.08), (cx - 45, cy - 45))
        layer.alpha_composite(asteroid(44, ORE, 7), (cx - 22, cy - 26))
        masked(img, layer, (sx, sy, sw, sh))
        class_banner(d, cx, sy + sh - 14, found)
        bar(d, sx, sy + sh + 2, sw, 4, 1, col)
    inventory(img, d, TOP_H + 8)
    return img


# ------------------------------------------------------------------ concept B: telescope
def concept_telescope(t, found=None, frame=0):
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    panel(d, 0, 0, W, H)
    text(d, 8, 4, "Baie de ciblage")
    left_column(img, d, t, found)
    sx, sy, sw, sh = 52, 18, 150, 62
    layer = screen_layer(img, sx, sy, sw, sh)
    ld = ImageDraw.Draw(layer)
    stars(layer, sx, sy, sw, sh, 11, shift=(t if found is None else 1.0) * 4, t=frame * 0.1)
    cx, cy = sx + sw // 2, sy + sh // 2
    if found is None:
        # a faint asteroid drifts into the center as the scan converges
        ax = int(cx + (1 - t) * 60)
        ghost = asteroid(26, ORE, 7)
        ghost.putalpha(ghost.getchannel("A").point(lambda a: int(a * (0.25 + 0.6 * t))))
        layer.alpha_composite(ghost, (ax - 13, cy - 13))
        gap = int(8 + 22 * (1 - t))  # reticle closes in
        col = (255, 230, 120, 255) if t > 0.8 else CYAN + (255,)
    else:
        name_col = CLASSES[found][1]
        layer.alpha_composite(glow(70, name_col, 0.8), (cx - 35, cy - 35))
        if found == "legendary":
            layer.alpha_composite(rays(80, name_col, frame * 0.08), (cx - 40, cy - 40))
        layer.alpha_composite(asteroid(40, ORE, 7), (cx - 20, cy - 21))
        gap = 22
        col = name_col + (255,)
    for sxn, syn in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        x0, y0 = cx + sxn * gap, cy + syn * gap
        ld.line((x0, y0, x0 - sxn * 5, y0), fill=col)
        ld.line((x0, y0, x0, y0 - syn * 5), fill=col)
    masked(img, layer, (sx, sy, sw, sh))
    # signal panel: noise -> clean wave
    wy = sy + sh + 3
    inset(d, sx - 1, wy, 104, 22, fill=SCREEN)
    rnd = random.Random(frame)
    clean = 1.0 if found else t
    pts = []
    for i in range(100):
        v = math.sin(i / 5 + frame * 0.6) * 6 * clean + rnd.uniform(-6, 6) * (1 - clean)
        pts.append((sx + 1 + i, wy + 11 + v))
    d.line(pts, fill=CYAN if not found else CLASSES[found][1])
    text(d, sx + 108, wy, "Signal")
    for i in range(5):  # signal strength bars
        on = (i + 1) / 5 <= (1.0 if found else t) + 0.01
        d.rectangle((sx + 108 + i * 7, wy + 20 - 3 * i, sx + 112 + i * 7, wy + 21),
                    fill=(GREEN if on else (60, 60, 60)))
    if found:
        class_banner(d, cx, sy + sh - 13, found)
    inventory(img, d, TOP_H + 8)
    return img


# ------------------------------------------------------------------ concept C: multi-channel
def concept_channels(t, found=None, frame=0):
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    panel(d, 0, 0, W, H)
    text(d, 8, 4, "Baie de ciblage - 3 canaux")
    chans = [  # (progress, found class, resource color, name)
        (1.0, found or "rich", ORE, "Fer"),
        (min(1.0, t * 1.6 % 1.0 + 0.05), None, (255, 216, 61), "Or"),
        (0.0, None, None, "-"),
    ]
    for i, (p, fc, col, name) in enumerate(chans):
        y = 20 + i * 27
        icon = None
        if col is not None:
            frame_, layer = tc.beacon_cell("ingot" if name != "-" else "rock")
            icon = frame_.copy(); icon.alpha_composite(tc.tint(layer, col + (255,)))
        slot(img, d, 8, y, icon)
        text(d, 30, y, name)
        if fc:
            text(d, 30, y + 10, CLASSES[fc][0], tuple(int(v * 0.6) for v in CLASSES[fc][1]))
        else:
            bar(d, 30, y + 11, 40, 5, p, CYAN if col else (60, 60, 60))
        if i == 0:
            d.rectangle((6, y - 2, 73, y + 19), outline=(255, 255, 255))
    energy_bar(d, 8, 98 - 14, 64, 8, 0.7) if False else None
    sx, sy, sw, sh = 80, 18, 122, 84
    layer = screen_layer(img, sx, sy, sw, sh)
    stars(layer, sx, sy, sw, sh, 5, t=frame * 0.1)
    cx, cy = sx + sw // 2, sy + sh // 2
    fc = chans[0][1]
    colc = CLASSES[fc][1]
    layer.alpha_composite(glow(70, colc, 0.7), (cx - 35, cy - 38))
    if fc == "legendary":
        layer.alpha_composite(rays(80, colc, frame * 0.08), (cx - 40, cy - 43))
    layer.alpha_composite(asteroid(40, ORE, 7), (cx - 20, cy - 24))
    masked(img, layer, (sx, sy, sw, sh))
    class_banner(d, cx, sy + sh - 14, fc)
    inventory(img, d, TOP_H + 8)
    return img


# ------------------------------------------------------------------ concept D: orbit map
def concept_orbit(t, found=None, frame=0):
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    panel(d, 0, 0, W, H)
    text(d, 8, 4, "Baie de ciblage")
    left_column(img, d, t, found)
    sx, sy, sw, sh = 52, 18, 150, 84
    layer = screen_layer(img, sx, sy, sw, sh)
    ld = ImageDraw.Draw(layer)
    stars(layer, sx, sy, sw, sh, 21, t=frame * 0.1)
    # planet in the bottom-left corner
    px0, py0, pr = sx - 10, sy + sh + 14, 40
    ld.ellipse((px0 - pr, py0 - pr, px0 + pr, py0 + pr), fill=(40, 90, 160, 255))
    ld.ellipse((px0 - pr + 6, py0 - pr + 4, px0 + pr - 10, py0 + pr - 14), fill=(60, 130, 200, 255))
    # orbit and the asteroid belt
    ox, oy, a, b = px0, py0, 120, 78
    ld.ellipse((ox - a, oy - b, ox + a, oy + b), outline=SCREEN_LINE + (255,))
    rnd = random.Random(4)
    belt = []
    for i in range(70):
        ang = rnd.uniform(-math.pi / 2 - 0.1, 0.1)
        k = rnd.uniform(0.9, 1.1)
        belt.append((ang, ox + a * k * math.cos(ang), oy + b * k * math.sin(ang)))
    sweep = -math.pi / 2 + (t if found is None else 0.55) * (math.pi / 2)
    for ang, bx, by in belt:
        close = abs(ang - sweep) < 0.12 and found is None
        ld.point((bx, by), fill=(255, 230, 120, 255) if close else (120, 120, 130, 255))
    if found is None:
        ld.line((ox, oy, ox + 160 * math.cos(sweep), oy + 160 * math.sin(sweep)), fill=CYAN + (120,))
    hit = (ox + a * math.cos(-0.7), oy + b * math.sin(-0.7))
    if found is not None:
        col = CLASSES[found][1]
        layer.alpha_composite(glow(36, col, 0.9), (int(hit[0]) - 18, int(hit[1]) - 18))
        layer.alpha_composite(asteroid(20, ORE, 7), (int(hit[0]) - 10, int(hit[1]) - 10))
        # info card
        cxr, cyr = sx + 100, sy + 6
        ld.line((hit[0] + 8, hit[1] - 6, cxr, cyr + 20), fill=col + (255,))
    masked(img, layer, (sx, sy, sw, sh))
    if found is not None:
        name, col, cap, rich = CLASSES[found]
        x0, y0 = sx + sw - 66, sy + 3
        d.rectangle((x0, y0, x0 + 63, y0 + 36), fill=(10, 14, 22), outline=col)
        text(d, x0 + 3, y0 + 1, f"{ORE_NAME} #2", (230, 230, 230))
        text(d, x0 + 3, y0 + 12, name, col)
        text(d, x0 + 3, y0 + 23, f"{cap}  {rich}", (200, 200, 200))
    bar(d, sx, sy + sh + 2, sw, 4, 1 if found else t, CLASSES[found][1] if found else CYAN)
    inventory(img, d, TOP_H + 8)
    return img


# ------------------------------------------------------------------ class reveal strip
def class_strip():
    cell = 64
    img = Image.new("RGBA", (cell * 5 + 4 * 6 + 12, cell + 30), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    panel(d, 0, 0, img.width, img.height)
    for i, key in enumerate(CLASSES):
        name, col, cap, rich = CLASSES[key]
        x = 6 + i * (cell + 6)
        layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
        inset(d, x - 1, 5, cell + 2, cell + 2, fill=SCREEN)
        stars(layer, x, 6, cell, cell, 30 + i)
        if key != "fragment":
            layer.alpha_composite(glow(cell, col, (0.3, 0.5, 0.8, 1.0)[i - 1]), (x, 6))
        if key == "legendary":
            layer.alpha_composite(rays(cell, col, 0.3), (x, 6))
        size = (24, 34, 40, 46, 54)[i]
        layer.alpha_composite(asteroid(size, ORE, 7), (x + (cell - size) // 2, 6 + (cell - size) // 2))
        masked(img, layer, (x, 6, cell, cell))
        d.rectangle((x - 1, 5, x + cell, 6 + cell), outline=col)
        text(d, x + (cell - text_w(name)) // 2, cell + 8, name, tuple(int(v * 0.55) for v in col))
        s = f"{cap} {rich}"
        text(d, x + (cell - text_w(s)) // 2, cell + 18, s)
    return img


CONCEPTS = {
    "A_radar": (concept_radar, "A - Radar", "balayage circulaire, le signal se verrouille"),
    "B_telescope": (concept_telescope, "B - Telescope", "viseur qui se resserre + courbe de signal"),
    "C_canaux": (concept_channels, "C - 3 canaux", "3 recherches en parallele dans une baie"),
    "D_orbite": (concept_orbit, "D - Carte orbitale", "ceinture d'asteroides, fiche de l'asteroide"),
}


def up(img, s=SCALE):
    return img.resize((img.width * s, img.height * s), Image.NEAREST)


def gif(fn, found, path):
    frames = []
    for i in range(30):
        frames.append(up(fn(i / 30, None, i), 2))
    for i in range(18):
        frames.append(up(fn(1.0, found, 30 + i), 2))
    bg = []
    for f in frames:
        b = Image.new("RGBA", f.size, (40, 44, 52, 255)); b.alpha_composite(f); bg.append(b.convert("P", palette=Image.ADAPTIVE))
    bg[0].save(path, save_all=True, append_images=bg[1:], duration=[80] * 30 + [120] * 18, loop=0)


def main():
    out = OUT / "scan_screen"
    out.mkdir(parents=True, exist_ok=True)
    found_for = {"A_radar": "motherlode", "B_telescope": "legendary", "C_canaux": "rich", "D_orbite": "legendary"}
    rows = []
    for key, (fn, title, desc) in CONCEPTS.items():
        scan = up(fn(0.62, None, 5))
        done = up(fn(1.0, found_for[key], 40))
        pair = Image.new("RGBA", (scan.width * 2 + 30, scan.height), (0, 0, 0, 0))
        pair.alpha_composite(scan, (0, 0)); pair.alpha_composite(done, (scan.width + 30, 0))
        pair.save(out / f"{key}.png")
        gif(fn, found_for[key], out / f"{key}.gif")
        rows.append((title, desc, pair))
    strip = up(class_strip())
    sheet_w = max(r[2].width for r in rows) + 60
    sheet_h = sum(r[2].height + 70 for r in rows) + strip.height + 110
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (34, 37, 44, 255))
    sd = ImageDraw.Draw(sheet)
    y = 20
    for title, desc, pair in rows:
        sd.text((30, y), title, font=BIG, fill=(240, 240, 240))
        sd.text((30 + BIG.getlength(title) + 20, y + 6), desc + "   (gauche : recherche, droite : trouve)",
                font=MID, fill=(170, 176, 190))
        sheet.alpha_composite(pair, (30, y + 40))
        y += pair.height + 70
    sd.text((30, y), "Classes d'asteroides (taille de l'asteroide, halo et rayons selon la rarete)", font=BIG,
            fill=(240, 240, 240))
    sheet.alpha_composite(strip, (30, y + 40))
    sheet.save(OUT / "scan_screen_sheet.png")
    print("wrote", OUT / "scan_screen_sheet.png")


if __name__ == "__main__":
    main()
