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
# Hand-made machine faces (front / top with active variants), see block_textures.py.
import block_textures  # noqa: E402

block_textures.write_assets(BLOCK)
# Multiblock parts (launch pad, service tower, capture dish, targeting relay), see multiblock_textures.py.
import multiblock_textures  # noqa: E402

multiblock_textures.write_assets(BLOCK)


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

import gui_textures  # noqa: E402
gui_textures.write_assets(ROOT / "gui")



print("textures written to", ROOT)
