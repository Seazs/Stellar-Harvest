"""Design exploration, round 2: AE2 / Refined Storage-like look (light gray casings, colored accents).

Usage: python tools/texture_concepts.py <project root>
Writes build/previews/concept_*/ and build/previews/sheet_concepts.png. Nothing goes into the mod assets.
Sprites are hand-made pixel grids (one char = one pixel) with a small shared palette.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(".")
OUT = ROOT / "build/previews"


def rgb(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


CASING = {
    "o": rgb("#3b4048"),  # outline (dark gray, not black)
    "h": rgb("#f2f4f7"),  # highlight
    "b": rgb("#c9ced6"),  # base
    "s": rgb("#9097a2"),  # shade
    "d": rgb("#6b7280"),  # dark
    "k": rgb("#262a31"),  # window recess
    "c": rgb("#4fd8ff"),  # cyan LED
    "w": rgb("#e8fbff"),  # glass glint
    "g": rgb("#e8b830"),  # gold contacts
    "y": rgb("#ffd23f"),  # flame
    "f": rgb("#ff8a2e"),  # flame
    "m": rgb("#8a929e"),  # metal dark (drill)
    "n": rgb("#d0d5dc"),  # metal light (drill)
}


def sprite(rows, palette, extra=None):
    assert len(rows) == 16, len(rows)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    pal = dict(palette)
    pal.update(extra or {})
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row, len(row))
        for x, ch in enumerate(row):
            if ch != ".":
                px[x, y] = pal[ch]
    return img


def tint(img, color):
    img = img.copy(); px = img.load()
    r, g, b = color[:3]
    for y in range(16):
        for x in range(16):
            p = px[x, y]
            if p[3]:
                px[x, y] = (p[0] * r // 255, p[1] * g // 255, p[2] * b // 255, p[3])
    return img


# ---------------------------------------------------------------- resource icon shapes (grayscale, tinted)
# '#' bright, '+' mid, '-' contour (darker than the window), placed in a window by each beacon design.
SHAPES6 = {
    "ingot": ["......", ".####.", "#####+", "++++++", "------", "......"],
    "gem":   [".####.", "######", "+####+", ".+##+.", "..++..", "......"],
    "dust":  ["..#...", "....#.", "..##..", ".####.", "######", "++++++"],
    "rock":  ["......", "..###.", ".####+", "#####+", "+++++.", "......"],
    "mob":   [".####.", "######", "#-##-#", "######", ".#-#-.", "......"],
    "star":  ["..##..", "..##..", "######", "######", "..##..", "..##.."],
}
SHAPES8 = {
    "ingot": ["........", "..#####.", ".######+", "#######+", "++++++++", "+++++++.", "--------", "........"],
    "gem":   ["..####..", ".######.", "########", "+######+", ".+####+.", "..+##+..", "...++...", "........"],
    "dust":  ["...#....", "......#.", ".#......", "...##...", "..####..", ".######.", "########", "++++++++"],
    "rock":  ["........", "...###..", "..#####.", ".######+", "#######+", "+######+", ".++++++.", "........"],
    "mob":   [".######.", "########", "##--##--", "##--##--", "########", ".#-##-#.", ".######.", "........"],
    "star":  ["...##...", "...##...", "..####..", "########", "########", "..####..", "...##...", "...##..."],
}
TONES = {"#": 1.0, "+": 0.78, "-": 0.32}


def icon_layer(shape, size, x0, y0, bg_rows=None, bg=0.5):
    """Grayscale layer1: window background (optional) + shape. Returns RGBA 16x16."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); px = img.load()
    if bg_rows:
        for (x, y) in bg_rows:
            t = bg + 0.12 - 0.03 * (y - y0)
            px[x, y] = shade((255, 255, 255, 255), t)
    grid = (SHAPES6 if size == 6 else SHAPES8)[shape]
    for j, row in enumerate(grid):
        for i, ch in enumerate(row):
            if ch in TONES:
                px[x0 + i, y0 + j] = shade((255, 255, 255, 255), TONES[ch])
    return img


# ---------------------------------------------------------------- beacons
CELL = [  # AE2-like storage cell housing with a big window (cols 4..11, rows 3..10)
    "................",
    "..oooooooooooo..",
    "..ohhhhhhhhhso..",
    "..ohkkkkkkkkso..",
    "..ohkkkkkkkkso..",
    "..ohkkkkkkkkso..",
    "..ohkkkkkkkkso..",
    "..ohkkkkkkkkso..",
    "..ohkkkkkkkkso..",
    "..ohkkkkkkkkso..",
    "..ohkkkkkkkkso..",
    "..ohbbbbbbbbso..",
    "..ohbcbbbgggso..",
    "..osssssssssso..",
    "..oooooooooooo..",
    "................",
]
ORB = [  # round glass orb held by a gray clamp
    "................",
    ".....oooooo.....",
    "....okkkkkko....",
    "...okkkkkkkko...",
    "..okkkkkkkkkko..",
    "..okkkkkkkkkko..",
    "..okkkkkkkkkko..",
    "..okkkkkkkkkko..",
    "..okkkkkkkkkko..",
    "...okkkkkkkko...",
    "..oohkkkkkkhoo..",
    ".ohhbbbbbbbbsso.",
    ".ohbbbcbbgbbbso.",
    ".osssssssssssso.",
    "..oooooooooooo..",
    "................",
]
CLIP = [  # the resource itself, big, with a small antenna clip in the corner
    "...........oo...",
    "..........ocwo..",
    "...........oo...",
    "...........os...",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
]


def window_cells(rows):
    return [(x, y) for y, r in enumerate(rows) for x, ch in enumerate(r) if ch == "k"]


def beacon_cell(shape):
    frame = sprite(CELL, CASING)
    layer = icon_layer(shape, 8, 4, 3, bg_rows=window_cells(CELL), bg=0.42)
    return frame, layer


def beacon_orb(shape):
    frame = sprite(ORB, CASING)
    cells = window_cells(ORB)
    layer = icon_layer(shape, 8, 4, 2, bg_rows=cells, bg=0.45)
    px = layer.load()
    for x, y in ((5, 3), (4, 4), (4, 5)):  # glass glint stays white after tinting? (kept light)
        px[x, y] = (255, 255, 255, 255)
    return frame, layer


def beacon_clip(shape):
    """Big 12x12 resource silhouette (scaled 8x8 grid is too small: use 8x8 drawn 1.5x via nearest)."""
    frame = sprite(CLIP, CASING)
    small = icon_layer(shape, 8, 0, 0)
    big = small.crop((0, 0, 8, 8)).resize((12, 12), Image.NEAREST)
    layer = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    layer.alpha_composite(big, (1, 3))
    # contour around the silhouette (tinted dark)
    src = layer.copy().load(); px = layer.load()
    for y in range(16):
        for x in range(16):
            if src[x, y][3] == 0 and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and src[x + dx, y + dy][3]
                                         for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = shade((255, 255, 255, 255), 0.28)
    return frame, layer


BEACONS = {"1 - cellule": beacon_cell, "2 - orbe": beacon_orb, "3 - ressource": beacon_clip}
SAMPLES = [("ingot", "#d8d8d8"), ("ingot", "#ffd83d"), ("gem", "#5ce1e6"), ("dust", "#ff2a2a"),
           ("gem", "#2ed66b"), ("rock", "#9a9a9a"), ("mob", "#7fb85a"), ("star", "#f5f0c0"), ("ingot", "#d65cf0")]

# ---------------------------------------------------------------- drones
QUAD = [
    "................",
    ".oooooo..oooooo.",
    "...oo......oo...",
    "..obo......obo..",
    "..obbooooooobo..",
    "...oohhhhhhoo...",
    "...ohbbbbbbso...",
    "...oAAAAAAAAo...",
    "...oaPaPaPaao...",
    "...ohbcbbcbso...",
    "...osssssssso...",
    "....oodddoo.....",
    ".....omnmno.....",
    "......onmo......",
    ".......oo.......",
    "................",
]
POD = [
    "................",
    ".....oooooo.....",
    "....ocwccccoo...",
    "...ocwccccccco..",
    "..oohhhhhhhhhoo.",
    ".oAohbbbbbbbsoAo",
    ".oaAAAAAAAAAAAao",
    ".oaaPaPaPaPaPaao",
    "..ohbbbbbbbbbso.",
    "..osssssssssso..",
    "...oomnmnmnmoo..",
    "....onmnmnmno...",
    ".....omnmnmo....",
    "......onmno.....",
    ".......oo.......",
    "................",
]
ROCKET = [
    ".......oo.......",
    "......onmo......",
    ".....omnmno.....",
    "....onmnmnmo....",
    "....oohhhhoo....",
    "....ohbbbbso....",
    "....ohbwcbso....",
    "....ohbccbso....",
    "....oAAAAAAo....",
    "...ooaPaPaaoo...",
    "..oAohbbbbsoAo..",
    "..oaohbbbbsoao..",
    "..ooosssssssooo.",
    ".....ofyyfo.....",
    "......oyyo......",
    "................",
]
DRONES = {"1 - quadri": QUAD, "2 - capsule": POD, "3 - fusee": ROCKET}
TIERS = ["#a5adb8", "#ffc928", "#3fe0e8", "#5a4a50", "#ff9f1c", "#c84bff"]


def drone(rows, tier):
    accent = rgb(TIERS[tier - 1])
    light = shade(accent, 1.25)
    pip = rgb("#ffffff") if tier != 2 else rgb("#fff6c8")
    grid = []
    pips_left = tier
    for row in rows:
        out = ""
        for ch in row:
            if ch == "P":
                if pips_left > 0:
                    out += "P"; pips_left -= 1
                else:
                    out += "a"
            else:
                out += ch
        grid.append(out)
    return sprite(grid, CASING, {"A": light, "a": accent, "P": pip})


# ---------------------------------------------------------------- chosen designs -> mod assets
def write_assets(item_dir):
    """Chosen designs (2026-12-13): beacon = storage cell, drone = drill rocket."""
    beacon_cell("rock")[0].save(item_dir / "targeting_beacon.png")
    for shape in SHAPES8:
        beacon_cell(shape)[1].save(item_dir / f"beacon_icon_{shape}.png")
    for t in range(1, 7):
        drone(ROCKET, t).save(item_dir / f"mining_drone_t{t}.png")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    # ---------------------------------------------------------------- outputs and sheet
    rows = {}
    for name, fn in BEACONS.items():
        imgs = []
        for shape, color in SAMPLES:
            frame, layer = fn(shape)
            img = frame.copy(); img.alpha_composite(tint(layer, rgb(color)))
            imgs.append(img)
        d = OUT / f"concept_beacon_{name.split(' ')[0]}"
        d.mkdir(exist_ok=True)
        fn("ingot")[0].save(d / "targeting_beacon.png")
        rows["Balise " + name] = imgs
    for name, grid in DRONES.items():
        imgs = [drone(grid, t) for t in range(1, 7)]
        d = OUT / f"concept_drone_{name.split(' ')[0]}"
        d.mkdir(exist_ok=True)
        for t, img in enumerate(imgs, start=1):
            img.save(d / f"mining_drone_t{t}.png")
        rows["Drone " + name] = imgs


    def slot_strip(imgs, scale):
        """Items in Minecraft inventory slots at a given GUI scale."""
        s = 18 * scale
        strip = Image.new("RGBA", (len(imgs) * s, s), (198, 198, 198, 255))
        d = ImageDraw.Draw(strip)
        for i, img in enumerate(imgs):
            x = i * s
            d.rectangle([x, 0, x + s - 1, s - 1], fill=(55, 55, 55, 255))
            d.rectangle([x + scale, scale, x + s - 1, s - 1], fill=(255, 255, 255, 255))
            d.rectangle([x + scale, scale, x + s - scale - 1, s - scale - 1], fill=(139, 139, 139, 255))
            strip.alpha_composite(img.resize((16 * scale, 16 * scale), Image.NEAREST), (x + scale, scale))
        return strip


    label_w, gap = 150, 14
    strips_real = {k: slot_strip(v, 3) for k, v in rows.items()}
    strips_big = {k: slot_strip(v, 7) for k, v in rows.items()}
    w = label_w + max(s.width for s in strips_big.values()) + 20
    h = 40 + sum(s.height + gap for s in strips_real.values()) + 40 + sum(s.height + gap for s in strips_big.values())
    sheet = Image.new("RGBA", (w, h), (198, 198, 198, 255))
    dr = ImageDraw.Draw(sheet)
    y = 10
    dr.text((10, y), "Taille reelle (interface x3)", fill=(30, 30, 30, 255)); y += 26
    for k, s in strips_real.items():
        dr.text((10, y + s.height // 2 - 6), k, fill=(20, 20, 20, 255))
        sheet.alpha_composite(s, (label_w, y)); y += s.height + gap
    y += 10
    dr.text((10, y), "Agrandi", fill=(30, 30, 30, 255)); y += 26
    for k, s in strips_big.items():
        dr.text((10, y + s.height // 2 - 6), k, fill=(20, 20, 20, 255))
        sheet.alpha_composite(s, (label_w, y)); y += s.height + gap
    sheet.save(OUT / "sheet_concepts.png")
    print("written", OUT / "sheet_concepts.png")


if __name__ == "__main__":
    main()
