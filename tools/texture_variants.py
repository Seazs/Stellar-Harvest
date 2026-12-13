"""Design exploration: alternative targeting beacon and mining drone textures.

Usage: python tools/texture_variants.py <project root>
Writes every variant to build/previews/<kind>_<variant>/... and a comparison sheet build/previews/sheet_*.png.
Nothing is written into the mod assets; apply the chosen variant in gen_textures.py.
"""
import math
import sys
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(sys.argv[1])
OUT = ROOT / "build/previews"
OUT.mkdir(parents=True, exist_ok=True)
ICONS = ROOT / "src/main/resources/assets/stellarharvest/textures/item"


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


def mix(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3)) + (255,)


def noise(x, y, seed=0):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFF) / 255.0


def new():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def outline(img, color=(20, 22, 30, 255)):
    src = img.copy().load()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if src[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and src[nx, ny][3] > 0:
                        px[x, y] = color
                        break
    return img


def put(px, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        px[x, y] = c


STEEL = hexc("#5b6474")
LIGHT = hexc("#9aa3b5")
DARK = hexc("#2b303b")
CYAN = hexc("#4fd8ff")
ORANGE = hexc("#ff9a2e")
YELLOW = hexc("#ffd23f")
GLASS = hexc("#7fe6ff")

# ============================================================================ beacons
# Each beacon variant = frame (layer0) + where the tinted icon goes (offset, scale 1 or "small").


def beacon_ring():
    img = new(); px = img.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.0)
            if d <= 5.2:
                px[x, y] = shade(DARK, 0.75 + 0.1 * noise(x, y, 9))
            elif d <= 6.6:
                px[x, y] = shade(STEEL, 1.35 - 0.12 * (x + y) / 8)
    px[7, 0] = CYAN; px[8, 0] = CYAN
    for x in range(5, 11):
        px[x, 14] = shade(STEEL, 1.1); px[x, 15] = shade(DARK, 1.1)
    px[7, 13] = shade(STEEL, 0.9); px[8, 13] = shade(STEEL, 0.9)
    return outline(img), (0, 0), None


def beacon_dish():
    """Satellite dish projecting the resource as a hologram."""
    img = new(); px = img.load()
    for x in range(1, 15):  # dish bowl
        depth = int(round(((x - 7.5) / 6.5) ** 2 * 3))
        for y in range(10 + depth - 3 + 3, 13):
            put(px, x, y - 2 + (3 - depth) - 1, shade(LIGHT, 1.1 - 0.05 * abs(x - 7.5)))
    for x in range(3, 13):
        put(px, x, 12, shade(STEEL, 0.9))
    for y in range(12, 15):
        px[7, y] = STEEL; px[8, y] = shade(STEEL, 0.8)
    for x in range(5, 11):
        px[x, 15] = DARK
    for y in (9, 10):  # emitter
        px[7, y] = CYAN; px[8, y] = CYAN
    for x, y in ((3, 1), (12, 1), (2, 5), (13, 5)):  # beam sparkles
        px[x, y] = shade(CYAN, 0.8)
    return outline(img), (0, -2), None


def beacon_capsule():
    """Small rocket capsule with a porthole showing the resource."""
    img = new(); px = img.load()
    for y in range(0, 15):
        if y < 4:
            half = 1 + y
        elif y < 12:
            half = 5
        else:
            half = 4
        for x in range(8 - half, 8 + half):
            light = 1.3 - 0.09 * (x - (8 - half))
            px[x, y] = shade(LIGHT if y >= 4 else hexc("#d94a4a"), light)
    for x in (1, 2, 13, 14):  # fins
        for y in range(10, 15):
            if (x in (1, 14) and y > 11) or x in (2, 13):
                px[x, y] = hexc("#c23c3c")
    for x in range(5, 11):
        px[x, 15] = ORANGE if x in (7, 8) else YELLOW
    for y in range(4, 12):  # porthole
        for x in range(3, 13):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 3.9:
                px[x, y] = shade(DARK, 0.8)
            elif d <= 4.8:
                px[x, y] = shade(STEEL, 1.2)
    return outline(img), (0, 0), "small"


def beacon_diamond():
    """Rotated frame with antenna, like a targeting reticle."""
    img = new(); px = img.load()
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d <= 5.5:
                px[x, y] = shade(DARK, 0.8 + 0.1 * noise(x, y, 3))
            elif d <= 7.5:
                px[x, y] = shade(STEEL, 1.35 - 0.1 * (x + y) / 6)
    for x, y in ((7, 0), (8, 0), (0, 7), (0, 8), (15, 7), (15, 8), (7, 15), (8, 15)):
        px[x, y] = CYAN
    return img, (0, 0), "small"


def beacon_chip():
    """Data chip / cartridge with the resource printed on it."""
    img = new(); px = img.load()
    for y in range(2, 15):
        for x in range(2, 14):
            if x + y < 6:  # cut corner
                continue
            edge = x in (2, 13) or y in (2, 14) or x + y == 6
            px[x, y] = shade(STEEL, 1.3) if edge else shade(DARK, 0.85 + 0.08 * noise(x, y, 5))
    for y in (5, 8, 11):  # pins
        px[0, y] = YELLOW; px[1, y] = shade(YELLOW, 0.8)
        px[15, y] = YELLOW; px[14, y] = shade(YELLOW, 0.8)
    for x in range(10, 13):
        px[x, 13] = CYAN
    return outline(img), (0, 0), "small"


BEACONS = {
    "A_anneau": beacon_ring,
    "B_parabole": beacon_dish,
    "C_capsule": beacon_capsule,
    "D_losange": beacon_diamond,
    "E_puce": beacon_chip,
}


def small_icons():
    """6x6 versions of the icon shapes, centered at (7.5, 7.5)."""
    W = (255, 255, 255, 255)
    shapes = {
        "ingot": ["......", ".####.", "######", "######", "%%%%%%", "......"],
        "gem":   ["..##..", ".####.", "######", ".%%%%.", "..%%..", "......"],
        "dust":  [".#..#.", "......", "..##..", ".####.", "######", "......"],
        "rock":  ["..###.", ".#####", "######", "######", ".####.", "......"],
        "mob":   [".####.", "######", "#..#.#", "######", ".#.#.#", "......"],
        "star":  ["..#...", "..#...", "#####.", "..#...", "..#...", "......"],
    }
    out = {}
    for name, rows in shapes.items():
        img = new(); px = img.load()
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == "#":
                    px[5 + i, 5 + j] = shade(W, 0.95 - 0.04 * j)
                elif ch == "%":
                    px[5 + i, 5 + j] = shade(W, 0.6)
        out[name] = img
    out["star"] = star_small()
    return out


def star_small():
    img = new(); px = img.load()
    for x, y in ((7, 4), (8, 4), (7, 5), (8, 5), (4, 7), (5, 7), (10, 7), (11, 7), (4, 8), (5, 8), (10, 8), (11, 8),
                 (7, 10), (8, 10), (7, 11), (8, 11)):
        px[x, y] = (230, 230, 230, 255)
    for y in range(6, 10):
        for x in range(6, 10):
            px[x, y] = (255, 255, 255, 255)
    return img


SAMPLES = [("ingot", 0xD8D8D8), ("ingot", 0xFFD83D), ("gem", 0x5CE1E6), ("dust", 0xE01B1B),
           ("rock", 0x8F8F8F), ("mob", 0x6B8F4E), ("star", 0xF5F5D0), ("ingot", 0xCE51E0)]


def tint(img, color):
    img = img.copy(); px = img.load()
    r, g, b = (color >> 16) & 255, (color >> 8) & 255, color & 255
    for y in range(16):
        for x in range(16):
            p = px[x, y]
            if p[3]:
                px[x, y] = (p[0] * r // 255, p[1] * g // 255, p[2] * b // 255, p[3])
    return img


def shifted(img, dx, dy):
    out = new(); out.alpha_composite(img, (dx, dy)) if dx >= 0 and dy >= 0 else out.paste(img, (dx, dy), img)
    return out


big = {s: Image.open(ICONS / f"beacon_icon_{s}.png").convert("RGBA") for s, _ in SAMPLES}
small = small_icons()
beacon_rows = {}
for name, fn in BEACONS.items():
    frame, (dx, dy), size = fn()
    (OUT / f"beacon_{name}").mkdir(exist_ok=True)
    frame.save(OUT / f"beacon_{name}/targeting_beacon.png")
    row = []
    for shape, color in SAMPLES:
        icon = (small if size == "small" else big)[shape]
        img = frame.copy()
        img.alpha_composite(tint(shifted(icon, dx, dy), color))
        row.append(img)
    beacon_rows[name] = row

# ============================================================================ drones
TIER_COLORS = ["#c9ced6", "#ffcf3a", "#5ce1e6", "#5a4a50", "#ff8c2a", "#d14cff"]


def pips(px, tier, x0=1, y=0, c=None):
    for i in range(tier):
        put(px, x0 + i * 2, y, c or YELLOW)


def drone_quad(c, tier):
    img = new(); px = img.load()
    for y in range(5, 10):
        for x in range(4, 12):
            px[x, y] = shade(c, 1.2 - 0.07 * (y - 5))
    for x in range(1, 15):
        if x < 4 or x > 11:
            px[x, 6] = shade(STEEL, 1.1)
    for x in (1, 2, 13, 14):
        px[x, 5] = shade(STEEL, 1.4)
    px[7, 7] = CYAN; px[8, 7] = CYAN
    for y in range(10, 14):
        w = max(0, 2 - (y - 10) // 2)
        for x in range(8 - w - 1, 8 + w + 1):
            px[x, y] = shade(STEEL, 0.9 + 0.15 * ((x + y) % 2))
    for i in range(tier):
        px[4 + i, 3] = c
    return outline(img)


def drone_pod(c, tier):
    """Round mining pod with glass dome, tier band and drill."""
    img = new(); px = img.load()
    for y in range(1, 12):
        for x in range(2, 14):
            d = math.hypot(x - 7.5, (y - 6.5) * 1.1)
            if d <= 5.4:
                if y <= 4:
                    px[x, y] = shade(GLASS, 1.15 - 0.08 * (y - 1) - (0.15 if x > 9 else 0))
                elif y in (6, 7):
                    px[x, y] = shade(c, 1.15 - 0.04 * abs(x - 7.5))
                else:
                    px[x, y] = shade(LIGHT, 1.05 - 0.06 * (y - 5) - 0.03 * abs(x - 7.5))
    for x, y in ((5, 2), (5, 3)):
        px[x, y] = (230, 255, 255, 255)
    for y in range(12, 16):
        w = 3 - (y - 12)
        for x in range(8 - w, 8 + w):
            if w > 0:
                px[x, y] = shade(STEEL, 1.2 if (x + y) % 2 else 0.85)
    for y in (6, 7):
        px[1, y] = ORANGE; px[14, y] = ORANGE
    for i in range(tier):
        put(px, 5 + i, 9, YELLOW if tier < 4 else shade(YELLOW, 1.1))
    return outline(img)


def drone_ship(c, tier):
    """Side view asteroid-mining ship with claw."""
    img = new(); px = img.load()
    for y in range(4, 10):
        x0 = 2 + max(0, 5 - y) if y < 6 else 2
        x1 = 12 if y < 9 else 11
        for x in range(x0, x1 + 1):
            px[x, y] = shade(c, 1.25 - 0.08 * (y - 4))
    for x, y in ((10, 5), (11, 5), (11, 6), (12, 6), (12, 7)):
        px[x, y] = GLASS
    px[13, 7] = shade(c, 0.9); px[13, 8] = shade(c, 0.8)
    for y in (6, 7, 8):  # engine
        px[1, y] = ORANGE; px[0, y] = YELLOW if y == 7 else ORANGE
    for x in range(4, 10):
        px[x, 10] = shade(STEEL, 1.0)
    for x, y in ((5, 11), (5, 12), (6, 13), (8, 11), (8, 12), (7, 13)):  # claw
        px[x, y] = shade(STEEL, 1.3)
    for i in range(tier):
        put(px, 3 + i, 7, YELLOW)
    return outline(img)


def drone_spider(c, tier):
    """Walking crawler with drill, lands on asteroids."""
    img = new(); px = img.load()
    for y in range(4, 10):
        for x in range(3, 13):
            if math.hypot((x - 7.5) / 1.3, y - 6.8) <= 3.3:
                px[x, y] = shade(c, 1.2 - 0.07 * (y - 4))
    px[6, 6] = CYAN; px[9, 6] = CYAN
    legs = [((3, 7), (1, 9), (1, 12)), ((12, 7), (14, 9), (14, 12)), ((4, 9), (3, 11), (3, 14)), ((11, 9), (12, 11), (12, 14))]
    for pts in legs:
        for (ax, ay), (bx, by) in zip(pts, pts[1:]):
            steps = max(abs(bx - ax), abs(by - ay))
            for s in range(steps + 1):
                put(px, round(ax + (bx - ax) * s / steps), round(ay + (by - ay) * s / steps), shade(STEEL, 1.2))
    for y in range(10, 14):
        w = 2 - (y - 10) // 2
        for x in range(8 - w, 8 + w):
            px[x, y] = shade(STEEL, 0.9 + 0.2 * ((x + y) % 2))
    for i in range(tier):
        put(px, 5 + i, 3, YELLOW)
    return outline(img)


def drone_rocket(c, tier):
    """Drill-nosed rocket that dives into asteroids."""
    img = new(); px = img.load()
    for y in range(0, 5):  # drill nose
        w = 1 + y // 2
        for x in range(8 - w, 8 + w):
            px[x, y] = shade(STEEL, 1.3 if (x + y) % 2 else 0.9)
    for y in range(5, 12):
        for x in range(5, 11):
            px[x, y] = shade(c, 1.25 - 0.08 * (x - 5))
    px[7, 7] = GLASS; px[8, 7] = GLASS; px[7, 8] = shade(GLASS, 0.8); px[8, 8] = shade(GLASS, 0.8)
    for x, y in ((3, 10), (4, 9), (4, 10), (4, 11), (12, 10), (11, 9), (11, 10), (11, 11), (3, 11), (12, 11)):
        px[x, y] = shade(c, 0.75)
    for x in range(6, 10):
        px[x, 12] = DARK
    for x, y in ((6, 13), (7, 13), (8, 13), (9, 13), (7, 14), (8, 14)):
        px[x, y] = ORANGE if y == 13 else YELLOW
    for i in range(tier):
        put(px, 5 + i, 10, YELLOW if c != hexc(TIER_COLORS[1]) else shade(DARK, 1.4))
    return outline(img)


DRONES = {
    "A_quadri": drone_quad,
    "B_capsule": drone_pod,
    "C_vaisseau": drone_ship,
    "D_araignee": drone_spider,
    "E_fusee": drone_rocket,
}
drone_rows = {}
for name, fn in DRONES.items():
    (OUT / f"drone_{name}").mkdir(exist_ok=True)
    row = []
    for tier, color in enumerate(TIER_COLORS, start=1):
        img = fn(hexc(color), tier)
        img.save(OUT / f"drone_{name}/mining_drone_t{tier}.png")
        row.append(img)
    drone_rows[name] = row


# ============================================================================ sheets
def sheet(rows, path, title):
    scale, slot, label_w = 5, 18, 150
    n = max(len(r) for r in rows.values())
    w = label_w + n * slot * scale + 20
    h = 40 + len(rows) * (slot * scale + 12)
    out = Image.new("RGBA", (w, h), (198, 198, 198, 255))
    d = ImageDraw.Draw(out)
    d.text((10, 10), title, fill=(40, 40, 40, 255))
    for r, (name, imgs) in enumerate(rows.items()):
        y = 40 + r * (slot * scale + 12)
        d.text((10, y + slot * scale // 2 - 6), name.replace("_", " - ", 1), fill=(20, 20, 20, 255))
        for i, img in enumerate(imgs):
            x = label_w + i * slot * scale
            d.rectangle([x, y, x + slot * scale - 1, y + slot * scale - 1], fill=(139, 139, 139, 255))
            d.rectangle([x, y, x + slot * scale - 1, y + 3], fill=(55, 55, 55, 255))
            out.alpha_composite(img.resize((16 * scale, 16 * scale), Image.NEAREST), (x + scale, y + scale))
    out.save(path)


sheet(beacon_rows, OUT / "sheet_beacons.png", "Balises : fer, or, diamant, redstone, pierre, zombie, etoile du Nether, unobtainium")
sheet(drone_rows, OUT / "sheet_drones.png", "Drones : tiers 1 a 6")
print("previews written to", OUT)
