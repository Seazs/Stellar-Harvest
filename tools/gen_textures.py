"""Procedural 16x16 placeholder textures for Stellar Harvest."""
import math
import sys
from pathlib import Path
from PIL import Image

ROOT = Path(sys.argv[1]) / "src/main/resources/assets/stellarharvest/textures"
BLOCK = ROOT / "block"
ITEM = ROOT / "item"
BLOCK.mkdir(parents=True, exist_ok=True)
ITEM.mkdir(parents=True, exist_ok=True)


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


def noise(x, y, seed=0):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFF) / 255.0


def new():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def plate(img, base, seed=1, border=True):
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = shade(base, 0.92 + 0.12 * noise(x, y, seed))
    if border:
        for i in range(16):
            px[i, 0] = shade(base, 1.25)
            px[0, i] = shade(base, 1.18)
            px[i, 15] = shade(base, 0.6)
            px[15, i] = shade(base, 0.68)
    return px


def rivets(px, base, spots=((2, 2), (13, 2), (2, 13), (13, 13))):
    for x, y in spots:
        px[x, y] = shade(base, 1.45)
        px[x + 1, y + 1] = shade(base, 0.55)


STEEL = hexc("#5b6474")
DARK = hexc("#2b303b")
CYAN = hexc("#4fd8ff")
ORANGE = hexc("#ff9a2e")
YELLOW = hexc("#ffd23f")

# --- blocks -----------------------------------------------------------------
img = new(); px = plate(img, DARK, 3); rivets(px, DARK)
img.save(BLOCK / "machine_bottom.png")

img = new(); px = plate(img, STEEL, 5)
for y in range(11, 15):
    for x in range(1, 15):
        px[x, y] = YELLOW if ((x + y) // 2) % 2 == 0 else shade(DARK, 0.9)
for y in range(3, 9):
    for x in (4, 6, 8, 10):
        px[x, y] = shade(DARK, 0.7)
        px[x + 1, y] = shade(STEEL, 1.15)
rivets(px, STEEL, ((2, 2), (13, 2)))
img.save(BLOCK / "orbital_launcher_side.png")

img = new(); px = plate(img, STEEL, 7)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        if 5.5 <= d < 7.2:
            px[x, y] = YELLOW if (int(math.degrees(math.atan2(y - 7.5, x - 7.5)) + 180) // 30) % 2 == 0 else shade(DARK, 0.9)
        elif d < 5.5:
            px[x, y] = shade(DARK, 0.8 + 0.25 * noise(x, y, 9))
        if d < 2.2:
            px[x, y] = shade(ORANGE, 0.9 + 0.3 * (1 - d / 2.2))
img.save(BLOCK / "orbital_launcher_top.png")

img = new(); px = plate(img, STEEL, 11)
for y in range(2, 14):
    px[7, y] = shade(DARK, 0.8)
    px[8, y] = shade(STEEL, 1.2)
for x, y in ((3, 4), (3, 8), (12, 4), (12, 8)):
    px[x, y] = CYAN
    px[x, y + 1] = shade(CYAN, 0.6)
rivets(px, STEEL, ((2, 13), (13, 13)))
img.save(BLOCK / "orbital_receiver_side.png")

img = new(); px = plate(img, STEEL, 13)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        if d < 7.0:
            ring = int(d) % 2
            px[x, y] = shade(hexc("#9aa6ba"), 0.75 + 0.1 * ring + 0.25 * (1 - d / 7))
        if d < 1.6:
            px[x, y] = CYAN
img.save(BLOCK / "orbital_receiver_top.png")

# Targeting array: rack of beacon cells (side), antenna grid (top)
img = new(); px = plate(img, STEEL, 29)
for row, y0 in enumerate((2, 9)):
    for col, x0 in enumerate((2, 7, 12)):
        for y in range(y0, y0 + 5):
            for x in range(x0, x0 + 3):
                px[x, y] = shade(DARK, 0.75)
        for y in range(y0 + 1, y0 + 4):
            px[x0 + 1, y] = shade(hexc("#c9ced6"), 1.0 if y == y0 + 1 else 0.85)
        px[x0 + 1, y0 + 4] = CYAN if (row + col) % 2 == 0 else shade(CYAN, 0.5)
img.save(BLOCK / "targeting_array_side.png")

img = new(); px = plate(img, STEEL, 31)
for i in range(1, 15):
    for j in (4, 11):
        px[i, j] = shade(DARK, 0.8); px[j, i] = shade(DARK, 0.8)
for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
    px[x, y] = CYAN
for y in range(6, 10):
    for x in range(6, 10):
        px[x, y] = shade(hexc("#d94a4a"), 1.1 if (x + y) % 2 else 0.9)
img.save(BLOCK / "targeting_array_top.png")

img = new(); px = plate(img, STEEL, 17); rivets(px, STEEL)
img.save(BLOCK / "fleet_terminal_side.png")
img = new(); px = plate(img, STEEL, 19); rivets(px, STEEL)
for x in range(4, 12):
    px[x, 7] = shade(DARK, 0.7)
img.save(BLOCK / "fleet_terminal_top.png")

img = new(); px = plate(img, STEEL, 23)
SCREEN = hexc("#0b1830")
for y in range(2, 12):
    for x in range(2, 14):
        px[x, y] = shade(SCREEN, 0.9 + 0.2 * noise(x, y, 4))
for x, y in ((4, 4), (9, 3), (11, 7), (6, 8), (8, 6)):
    px[x, y] = CYAN
for x in range(3, 13):
    if x % 3 == 0:
        px[x, 10] = shade(CYAN, 0.55)
for x in (4, 7, 10):
    px[x, 13] = (hexc("#7cdb8a") if x == 4 else ORANGE if x == 7 else hexc("#ff5d5d"))
img.save(BLOCK / "fleet_terminal_front.png")


# --- items ------------------------------------------------------------------
def outline(img):
    """Adds a dark outline around opaque pixels."""
    src = img.copy().load()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if src[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and src[nx, ny][3] > 0:
                        px[x, y] = (20, 22, 30, 255)
                        break


img = new(); px = img.load()
for y in range(16):
    for x in range(16):
        d = abs(x - 7.5) + abs(y - 7.5)
        if 3 <= d < 6:
            px[x, y] = shade(STEEL, 0.9 + 0.3 * noise(x, y, 2))
        elif d < 3:
            px[x, y] = shade(hexc("#ff4d5e"), 1.0 + 0.3 * (1 - d / 3))
outline(img); img.save(ITEM / "targeting_core.png")

img = new(); px = img.load()
for y in range(2, 11):
    w = 1 + (y - 2) // 2
    for x in range(8 - w, 8 + w):
        px[x, y] = shade(STEEL, 1.25 - 0.08 * abs(x - 7.5))
for y in range(11, 15):
    w = max(1, 3 - (y - 11))
    for x in range(8 - w, 8 + w):
        px[x, y] = YELLOW if y < 13 and abs(x - 7.5) < 1.5 else ORANGE
outline(img); img.save(ITEM / "thruster.png")

# Targeting beacon frame + tinted resource icons, and mining drones: hand-made sprites (see texture_concepts.py).
import texture_concepts  # noqa: E402

texture_concepts.write_assets(ITEM)



print("textures written to", ROOT)
