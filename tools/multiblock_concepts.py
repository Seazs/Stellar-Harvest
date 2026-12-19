"""Concept sheets for the multiblock launcher, the capture dish, the fleet terminal and the targeting array.

Usage: python tools/multiblock_concepts.py <project root>  -> build/previews/multiblock/*.png
Preview only: nothing here is used by the mod. Rendered with tools/iso_render.py.
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).parent))
import iso_render as iso  # noqa: E402

try:
    TITLE = ImageFont.truetype("arialbd.ttf", 30)
    BIG = ImageFont.truetype("arialbd.ttf", 22)
    MID = ImageFont.truetype("arial.ttf", 17)
    SMALL = ImageFont.truetype("arial.ttf", 14)
except OSError:
    TITLE = BIG = MID = SMALL = ImageFont.load_default()

BG = (30, 34, 40, 255)
PANEL = (38, 43, 51, 255)
TEXT = (235, 238, 242, 255)
SUB = (165, 172, 184, 255)
LINE = (120, 130, 145, 255)


def rgb(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def mix(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


STYLES = {
    # AE2 / Refined Storage-like: light gray casing, colored accents (the current machine textures)
    "ae2": {"frame": "#7d8590", "hi": "#f2f4f7", "base": "#c9ced6", "shade": "#a3aab5", "dark": "#6b7280",
            "recess": "#2a2f37", "recess2": "#3a404a", "hazard": "#f2c230", "hazard2": "#2a2f37", "metal": "#8a929e"},
    # aerospace: white hull, navy panels, safety orange
    "aero": {"frame": "#24345a", "hi": "#ffffff", "base": "#eef1f4", "shade": "#cdd4dc", "dark": "#24345a",
             "recess": "#16213a", "recess2": "#24345a", "hazard": "#ff6a1a", "hazard2": "#eef1f4", "metal": "#9aa4b0"},
}
ACCENT = {"launcher": rgb("#ff8a2e"), "array": rgb("#4fd8ff"), "receiver": rgb("#5be37a"), "terminal": rgb("#6aa8ff")}
COILS = [("Cuivre", "T2", rgb("#d9824a")), ("Acier", "T3", rgb("#8fa3b8")), ("Allthemodium", "T4", rgb("#f5b52e")),
         ("Vibranium", "T5", rgb("#38e0a0")), ("Unobtainium", "T6", rgb("#c06bff"))]


# ---------------------------------------------------------------- 16x16 textures
class Tex:
    def __init__(self, pal, fill=None):
        self.pal = pal
        self.img = Image.new("RGBA", (16, 16), fill or self.c("base"))
        self.glow = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        self.px, self.gx = self.img.load(), self.glow.load()

    def c(self, key):
        return rgb(self.pal[key])

    def set(self, x, y, col, lit=False):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[x, y] = col
            self.gx[x, y] = mix(col, 0.8) if lit else (0, 0, 0, 0)

    def rect(self, x0, y0, x1, y1, col, lit=False):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, col, lit)

    def bevel(self, x0, y0, x1, y1, raised=True):
        a, b = (self.c("hi"), self.c("shade")) if raised else (self.c("shade"), self.c("hi"))
        for x in range(x0, x1 + 1):
            self.set(x, y0, a)
            self.set(x, y1, b)
        for y in range(y0, y1 + 1):
            self.set(x0, y, a)
            self.set(x1, y, b)

    def recess(self, x0, y0, x1, y1, col=None):
        self.rect(x0, y0, x1, y1, col or self.c("recess"))
        self.bevel(x0 - 1, y0 - 1, x1 + 1, y1 + 1, raised=False)


def casing(pal, screws=True):
    t = Tex(pal)
    for i in range(16):
        for p in ((i, 0), (0, i), (i, 15), (15, i)):
            t.set(*p, t.c("frame"))
    t.bevel(1, 1, 14, 14)
    if screws:
        for p in ((2, 2), (13, 2), (2, 13), (13, 13)):
            t.set(*p, t.c("dark"))
    return t


def mat(top, left, right=None):
    right = right or left
    glow = {}
    for name, t in (("top", top), ("left", left), ("right", right)):
        if t.glow.getbbox():
            glow[name] = t.glow
    return iso.Material(top.img, left.img, right.img, glow)


def mat_all(t):
    return mat(t, t, t)


def tex_controller(pal, accent):
    t = casing(pal)
    t.recess(3, 3, 12, 9)
    for i, h in enumerate((2, 4, 3, 5, 4, 6)):
        t.rect(4 + i, 9 - h + 1, 4 + i, 8, accent, lit=True)
    t.rect(11, 4, 11, 4, rgb("#5be37a"), lit=True)
    for x in (4, 6, 8):
        t.rect(x, 12, x + 1, 12, t.c("dark"))
    t.rect(10, 12, 11, 12, accent, lit=True)
    return t


def tex_port(pal, kind):
    t = casing(pal)
    t.recess(4, 4, 11, 11)
    if kind == "energy":
        col = rgb("#ffd23f")
        for x, y in ((8, 5), (7, 6), (8, 6), (6, 7), (7, 7), (8, 7), (9, 7), (10, 7), (7, 8), (8, 8), (9, 8),
                     (8, 9), (7, 10)):
            t.set(x, y, col, lit=True)
    elif kind == "item":
        col = rgb("#6aa8ff")
        t.rect(6, 6, 9, 9, col, lit=True)
        t.rect(7, 7, 8, 8, t.c("recess"))
    else:  # filtered item port (receiver)
        col = rgb("#5be37a")
        for y in range(5, 11):
            w = max(0, 3 - (y - 5) // 2) if y < 9 else 0
            t.rect(8 - w - 1, y, 8 + w, y, col, lit=True)
    return t


def tex_plate(pal, hazard=False):
    t = casing(pal, screws=False)
    t.recess(4, 4, 11, 11, t.c("recess2"))
    for x in range(5, 11, 2):
        t.rect(x, 5, x, 10, t.c("recess"))
    if hazard:
        for i in range(16):
            for j in range(3):
                col = t.c("hazard") if ((i + j) // 2) % 2 == 0 else t.c("hazard2")
                t.set(i, 15 - j, col)
    return t


def tex_well(pal, accent):
    t = Tex(pal, rgb(pal["recess"]))
    for i in range(16):
        for p in ((i, 0), (0, i), (i, 15), (15, i)):
            t.set(*p, t.c("frame"))
    for r in range(2, 8):
        for a in range(64):
            ang = a / 64 * math.tau
            x, y = int(7.5 + math.cos(ang) * r), int(7.5 + math.sin(ang) * r)
            if r in (6, 7):
                t.set(x, y, accent if r == 6 else mix(accent, 0.6), lit=r == 6)
    t.rect(6, 6, 9, 9, rgb(pal["recess2"]))
    return t


def tex_truss(pal):
    t = Tex(pal, rgb(pal["recess"]))
    for i in range(16):
        t.set(i, i, t.c("metal"))
        t.set(15 - i, i, t.c("metal"))
        for p in ((i, 0), (0, i), (i, 15), (15, i), (i, 1), (1, i), (14, i), (i, 14)):
            t.set(*p, t.c("base"))
    return t


def tex_coil(pal, col, accent, lit):
    t = Tex(pal, mix(col, 0.7))
    for y in range(16):
        f = 1.0 if y % 2 == 0 else 0.72
        t.rect(2, y, 13, y, mix(col, f))
    for y in range(16):
        t.set(0, y, t.c("frame"))
        t.set(15, y, t.c("frame"))
        t.set(1, y, t.c("base"))
        t.set(14, y, t.c("base"))
    t.rect(0, 7, 15, 8, accent if lit else t.c("dark"), lit=lit)
    return t


def tex_ring_top(pal):
    t = casing(pal, screws=False)
    t.recess(5, 5, 10, 10, t.c("recess2"))
    return t


def tex_muzzle(pal, accent):
    t = casing(pal, screws=False)
    for i in range(16):
        t.set(i, 3, accent, lit=True)
        t.set(i, 12, accent, lit=True)
    return t


def tex_hatch(pal, accent):
    t = Tex(pal, rgb(pal["base"]))
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 7.6:
                continue
            if r > 6.2:
                ang = math.atan2(y - 7.5, x - 7.5)
                t.set(x, y, t.c("hazard") if int((ang + math.pi) / (math.pi / 4)) % 2 == 0 else t.c("hazard2"))
            elif r > 5.2:
                t.set(x, y, t.c("dark"))
            else:
                t.set(x, y, t.c("shade") if (x + y) % 5 else t.c("base"))
    t.rect(7, 7, 8, 8, accent, lit=True)
    return t


def tex_silo_wall(pal, accent=None):
    t = Tex(pal, rgb(pal["shade"]))
    for y in range(16):
        t.set(0, y, t.c("frame"))
        t.set(7, y, t.c("dark"))
        t.set(8, y, t.c("hi"))
    for x in range(16):
        t.set(x, 15, t.c("frame"))
    if accent:
        t.rect(2, 6, 5, 7, accent, lit=True)
        t.rect(10, 6, 13, 7, accent, lit=True)
    return t


def tex_noise(base, var, seed, spots=None):
    t = Tex(STYLES["ae2"], base)
    r = random.Random(seed)
    for y in range(16):
        for x in range(16):
            t.set(x, y, mix(base, 1 + (r.random() - 0.5) * var))
            if spots and r.random() < spots[1]:
                t.set(x, y, spots[0])
    return t


def tex_grass_side():
    t = tex_noise(rgb("#7a5a3c"), 0.25, 3)
    r = random.Random(4)
    for x in range(16):
        for y in range(3 + (r.random() < 0.4)):
            t.set(x, y, mix(rgb("#5f9e3a"), 1 + (r.random() - 0.5) * 0.2))
    return t


def tex_dish(pal, accent, inner=True):
    t = Tex(pal, rgb(pal["hi"]))
    for i in range(16):
        t.set(i, 0, t.c("shade"))
        t.set(0, i, t.c("shade"))
    for i in range(2, 14, 4):
        for j in range(16):
            t.set(j, i, mix(rgb(pal["hi"]), 0.93))
    if inner:
        t.rect(7, 7, 8, 8, mix(accent, 0.8))
    return t


# ---------------------------------------------------------------- materials per style
class Kit:
    def __init__(self, style):
        p = self.pal = STYLES[style]
        cas = casing(p)
        self.casing = mat_all(cas)
        self.controller = {a: mat(cas, tex_controller(p, ACCENT[a]), cas) for a in ACCENT}
        self.controller_right = {a: mat(cas, cas, tex_controller(p, ACCENT[a])) for a in ACCENT}
        self.energy_left = mat(cas, tex_port(p, "energy"), cas)
        self.energy_right = mat(cas, cas, tex_port(p, "energy"))
        self.item_left = mat(cas, tex_port(p, "item"), cas)
        self.item_right = mat(cas, cas, tex_port(p, "item"))
        self.filter_right = mat(cas, cas, tex_port(p, "filter"))
        self.filter_left = mat(cas, tex_port(p, "filter"), cas)
        self.plate = mat(tex_plate(p), cas)
        self.plate_hazard = mat(tex_plate(p, hazard=True), cas)
        self.well = mat(tex_well(p, ACCENT["launcher"]), cas)
        self.truss = mat_all(tex_truss(p))
        self.ring_top = tex_ring_top(p)
        self.muzzle = mat(tex_muzzle(p, ACCENT["launcher"]), casing(p, screws=False))
        self.hatch = mat(tex_hatch(p, ACCENT["launcher"]), cas)
        self.silo = mat(tex_ring_top(p), tex_silo_wall(p))
        self.silo_lit = mat(tex_ring_top(p), tex_silo_wall(p, ACCENT["launcher"]))
        self.dish = mat(tex_dish(p, ACCENT["receiver"]), tex_silo_wall(p))
        self.metal = iso.solid(rgb(p["metal"]))

    def coil(self, col, lit=True):
        side = tex_coil(self.pal, col, ACCENT["launcher"], lit)
        return mat(self.ring_top, side, side)


GRASS = mat(tex_noise(rgb("#5f9e3a"), 0.2, 1), tex_grass_side())
DIRT = mat_all(tex_noise(rgb("#7a5a3c"), 0.25, 2))
STONE = mat_all(tex_noise(rgb("#7c7f86"), 0.22, 5, (rgb("#5d6066"), 0.12)))


# ---------------------------------------------------------------- launcher models
def launcher_pad(k):
    """A. Launch pad 5x5 with a service tower and a launch well in the middle."""
    m = iso.Model()
    for x in range(5):
        for z in range(5):
            edge = x in (0, 4) or z in (0, 4)
            m.put(x, 0, z, k.plate_hazard if edge else k.plate)
    m.put(2, 0, 2, k.well)
    m.put(2, 0, 4, k.controller["launcher"])
    m.put(4, 0, 1, k.energy_right)
    m.put(4, 0, 3, k.item_right)
    m.box(0, 1, 4, 0, 7, 4, k.truss)
    m.put(1, 6, 4, k.truss)
    m.put(0, 6, 3, k.truss)
    m.put(0, 8, 4, k.muzzle)
    return m


def launcher_silo(k, depth=9):
    """B. Underground silo 3x3, cut away at the front to show its depth."""
    m = iso.Model()
    size, c = 9, 4
    for x in range(size):
        for z in range(size):
            for y in range(-depth - 1, 1):
                if x >= c and z >= c:  # cutaway quadrant
                    continue
                m.put(x, y, z, GRASS if y == 0 else DIRT if y > -4 else STONE)
    for y in range(-depth, 1):
        for x in range(c - 1, c + 2):
            for z in range(c - 1, c + 2):
                if x == c and z == c:
                    m.remove(x, y, z)
                    continue
                front = (x == c + 1 and z >= c) or (z == c + 1 and x >= c)
                if front and y < 0:
                    m.remove(x, y, z)  # opened so the tube shows
                    continue
                m.put(x, y, z, k.silo_lit if y % 3 == 0 and y < 0 else k.silo)
    m.put(c, -depth - 1, c, k.well)
    m.put(c, 0, c, k.hatch)
    m.put(c - 1, 0, c + 1, k.controller["launcher"])
    m.put(c + 1, 0, c - 1, k.energy_right)
    m.put(c + 1, 0, c, k.item_right)
    m.put(c + 1, 0, c + 1, k.silo)
    return m


def launcher_tower(k, rings, coil_col):
    """C. Magnetic ring tower: 3x3 hollow, a stack of coil rings, a muzzle on top."""
    m = iso.Model()
    m.box(0, 0, 0, 2, 0, 2, k.casing)
    m.put(1, 0, 2, k.controller["launcher"])
    m.put(0, 0, 2, k.item_left)
    m.put(2, 0, 1, k.energy_right)
    coil = k.coil(coil_col)
    for y in range(1, rings + 1):
        for x in range(3):
            for z in range(3):
                if (x, z) != (1, 1):
                    m.put(x, y, z, coil)
    for x in range(3):
        for z in range(3):
            if (x, z) != (1, 1):
                m.put(x, rings + 1, z, k.muzzle)
    return m


def rocket():
    """A drone leaving the pad, voxels at 8 per block."""
    m = iso.Model(8)
    white, orange, dark = rgb("#eef1f5"), ACCENT["launcher"], rgb("#3a404a")
    m.box(3, 0, 3, 4, 7, 4, iso.solid(white))
    m.box(3, 8, 3, 4, 9, 4, iso.solid(orange))
    for x, z in ((2, 3), (5, 4), (3, 2), (4, 5)):
        m.box(x, 0, z, x, 2, z, iso.solid(dark))
    m.put(3, 5, 5 - 1, iso.solid(rgb("#4fd8ff")))
    return m


# ---------------------------------------------------------------- receiver
def capture_dish(k):
    """Parabola 5x5 on a 3x3 socle, with a focus mast. Must see the sky."""
    m = iso.Model()
    m.box(1, 0, 1, 3, 1, 3, k.casing)
    m.put(2, 1, 3, k.controller["receiver"])
    m.put(2, 0, 3, k.item_left)
    m.put(3, 1, 2, k.item_right)
    m.put(3, 0, 2, k.energy_right)
    for x in range(5):
        for z in range(5):
            dist = max(abs(x - 2), abs(z - 2))
            m.put(x, 2 + dist, z, k.dish)
    m.put(2, 3, 2, k.metal)
    m.put(2, 4, 2, k.metal)
    glow = Tex(k.pal, ACCENT["receiver"])
    glow.rect(0, 0, 15, 15, ACCENT["receiver"], lit=True)
    glow.rect(5, 5, 10, 10, rgb("#e6ffe9"), lit=True)
    m.put(2, 5, 2, mat_all(glow))
    return m


# ---------------------------------------------------------------- terminal (voxels)
FONT3 = {
    "0": "111101101101111", "1": "010110010010111", "2": "111001111100111", "3": "111001111001111",
    "4": "101101111001001", "5": "111100111001111", "6": "111100111101111", "7": "111001001001001",
    "8": "111101111101111", "9": "111101111001111", ".": "000000000000010", "K": "101101110101101",
    "/": "001001010100100", "S": "111100111001111", "!": "010010010000010", "F": "111100110100100",
    "E": "111100110100111", "R": "110101110101101", "X": "101101010101101", "N": "101111111101101",
    "O": "111101101101111", " ": "000000000000000", "M": "101111111101101", "T": "111010010010010",
}


def text3(img, x, y, s, col):
    px = img.load()
    for ch in s:
        g = FONT3.get(ch, FONT3[" "])
        for i, bit in enumerate(g):
            if bit == "1":
                xx, yy = x + i % 3, y + i // 3
                if 0 <= xx < img.width and 0 <= yy < img.height:
                    px[xx, yy] = col
        x += 4


def screen_image(w, h, alert=False, seed=7):
    img = Image.new("RGBA", (w, h), rgb("#0b1424"))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, w - 1, 6), fill=rgb("#182a4a"))
    if alert:
        d.rectangle((0, 0, w - 1, 6), fill=rgb("#5a1820"))
        text3(img, 2, 1, "NO RX", rgb("#ff6b6b"))
        d.rectangle((w // 2 - 6, 11, w // 2 + 5, h - 6), outline=rgb("#ff6b6b"))
        text3(img, w // 2 - 1, (h + 4) // 2 - 3, "!", rgb("#ff6b6b"))
        return img
    d.rectangle((2, 2, 3, 3), fill=rgb("#5be37a"))
    text3(img, 6, 1, "RX", rgb("#9fb6d8"))
    text3(img, 2, 9, "1.2K/S", rgb("#4fd8ff"))
    text3(img, 2, 16, "48K FE", rgb("#ffd23f"))
    r = random.Random(seed)
    top = 24 if h > 30 else 9
    left = 2 if h > 30 else 28
    bars = (w - left - 2) // 3
    for i in range(bars):
        frac = min(1.0, 0.25 + i / bars * 0.6 + r.random() * 0.25)
        bh = int((h - top - 3) * frac)
        col = lerp(rgb("#2f7dd6"), rgb("#5be37a"), i / max(1, bars - 1))
        d.rectangle((left + i * 3, h - 3 - bh, left + i * 3 + 1, h - 3), fill=col)
    d.line((left, h - 2, w - 3, h - 2), fill=rgb("#3a4c6c"))
    return img


def screen_voxel_mats(img, cols, rows):
    """Splits a screen image into per-voxel lit materials (front face = 'left', +z)."""
    cw, ch = img.width // cols, img.height // rows
    mats = {}
    for i in range(cols):
        for j in range(rows):
            crop = img.crop((i * cw, j * ch, (i + 1) * cw, (j + 1) * ch))
            glow = crop.point(lambda v: int(v * 0.6))
            glow.putalpha(255)
            one = Image.new("RGBA", (1, 1), crop.getpixel((0, 0)))
            mats[(i, j)] = iso.Material(one, crop, one, {"left": glow})
    return mats


def voxel_palette(style):
    p = STYLES[style]
    return {k: iso.solid(rgb(v)) for k, v in p.items()}


def terminal_console(style, alert=False):
    """A. Standing console, 1 wide x 2 tall, screen up, sloped keyboard down. 16 voxels per block."""
    v = voxel_palette(style)
    m = iso.Model(16)
    m.box(1, 0, 2, 14, 12, 13, v["base"])
    m.box(1, 0, 13, 14, 1, 13, v["dark"])
    for z, top in ((11, 13), (12, 13), (13, 14), (14, 14), (15, 15)):
        m.box(1, 13, 2, 14, top, z, v["base"])
    for x in range(2, 14, 2):
        for z in (12, 14):
            m.put(x, 15 if z == 14 else 14, z, v["recess2"])
    m.box(1, 15, 2, 14, 31, 9, v["base"])
    m.box(1, 31, 2, 14, 31, 9, v["shade"])
    img = screen_image(48, 52, alert)
    mats = screen_voxel_mats(img, 12, 13)
    for i in range(12):
        for j in range(13):
            m.put(2 + i, 29 - j, 10, mats[(i, j)])
    m.box(1, 16, 10, 1, 30, 10, v["frame"])
    m.box(14, 16, 10, 14, 30, 10, v["frame"])
    m.box(1, 30, 10, 14, 30, 10, v["frame"])
    m.box(1, 16, 10, 14, 16, 10, v["frame"])
    led = iso.Material(*(Image.new("RGBA", (1, 1), ACCENT["terminal"]),) * 3,
                       {"left": Image.new("RGBA", (1, 1), ACCENT["terminal"])})
    m.box(3, 8, 13, 12, 8, 13, led)
    return m


def terminal_desk(style, alert=False):
    """B. Desk, 2 wide x 1 tall, monitor on top. 16 voxels per block."""
    v = voxel_palette(style)
    m = iso.Model(16)
    m.box(1, 0, 3, 30, 6, 13, v["base"])
    m.box(1, 0, 13, 30, 1, 13, v["dark"])
    m.box(0, 7, 2, 31, 7, 15, v["shade"])
    for x in range(4, 28, 2):
        m.put(x, 8, 13, v["recess2"])
    m.box(4, 8, 4, 27, 15, 6, v["base"])
    img = screen_image(80, 28, alert)
    mats = screen_voxel_mats(img, 20, 7)
    for i in range(20):
        for j in range(7):
            m.put(6 + i, 14 - j, 7, mats[(i, j)])
    m.box(5, 7, 7, 5, 15, 7, v["frame"])
    m.box(26, 7, 7, 26, 15, 7, v["frame"])
    m.box(5, 15, 7, 26, 15, 7, v["frame"])
    return m


# ---------------------------------------------------------------- targeting array (voxels)
def telescope(style, azimuth, elevation, found=False, res=24, roof=False):
    """Radio telescope: a machine block below, a dish on a turntable above (1 wide x 2 tall)."""
    v = voxel_palette(style)
    p = STYLES[style]
    accent = ACCENT["receiver"] if found else ACCENT["array"]
    m = iso.Model(res)
    n = res
    m.box(0, 0, 0, n - 1, n - 3, n - 1, v["base"])
    m.box(0, n - 3, 0, n - 1, n - 3, n - 1, v["shade"])
    for x in range(0, n, n - 1):
        for z in range(0, n, n - 1):
            m.box(x, 0, z, x, n - 3, z, v["frame"])
    lit = iso.Material(*(Image.new("RGBA", (1, 1), accent),) * 3,
                       {"left": Image.new("RGBA", (1, 1), accent), "right": Image.new("RGBA", (1, 1), accent)})
    m.box(4, 6, n - 1, n - 5, 7, n - 1, lit)
    m.box(n - 1, 6, 4, n - 1, 7, n - 5, lit)
    m.box(6, 12, n - 1, n - 7, 15, n - 1, v["recess"])
    c = (n - 1) / 2
    m.box(int(c) - 4, n - 2, int(c) - 4, int(c) + 5, n - 1, int(c) + 5, v["dark"])
    m.box(int(c) - 1, n, int(c) - 1, int(c) + 2, n + 4, int(c) + 2, v["metal"])
    # dish: paraboloid shell around an axis given by azimuth/elevation
    hub = (c + 0.5, n + 6.5, c + 0.5)
    az, el = math.radians(azimuth), math.radians(elevation)
    axis = (math.cos(el) * math.sin(az), math.sin(el), math.cos(el) * math.cos(az))
    ref = (0, 1, 0) if abs(axis[1]) < 0.95 else (1, 0, 0)
    e1 = norm(cross(axis, ref))
    e2 = cross(axis, e1)
    R, f = n * 0.46, n * 0.34
    dish_col = rgb(p["hi"])
    for x in range(-n, 2 * n):
        for y in range(n, 3 * n):
            for z in range(-n, 2 * n):
                q = (x + 0.5 - hub[0], y + 0.5 - hub[1], z + 0.5 - hub[2])
                w = dot(q, axis)
                a, b = dot(q, e1), dot(q, e2)
                r2 = a * a + b * b
                if r2 > R * R:
                    continue
                surface = r2 / (4 * f)
                if abs(w - surface) < 0.75:
                    ring = int(math.sqrt(r2)) % 4 == 3
                    edge = math.sqrt(r2) > R - 1.2
                    col = rgb(p["frame"]) if edge else mix(dish_col, 0.9) if ring else dish_col
                    m.put(x, y, z, iso.solid(col))
                elif r2 < 1.0 and 0 < w < f:
                    m.put(x, y, z, v["metal"])
                elif r2 < 2.2 and f <= w < f + 2:
                    m.put(x, y, z, lit)
    if roof:
        stone = iso.solid(rgb("#7c7f86"))
        m.box(-n // 4, 3 * n, -n // 4, n + n // 4, 3 * n + n // 3, n + n // 4, stone)
    return m


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def dot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def norm(a):
    length = math.sqrt(dot(a, a))
    return (a[0] / length, a[1] / length, a[2] / length)


# ---------------------------------------------------------------- sheet helpers
def new_sheet(w, h, title, subtitle):
    img = Image.new("RGBA", (w, h), BG)
    d = ImageDraw.Draw(img)
    d.text((30, 22), title, font=TITLE, fill=TEXT)
    d.text((30, 62), subtitle, font=MID, fill=SUB)
    return img, d


def panel(d, x, y, w, h, title):
    d.rounded_rectangle((x, y, x + w, y + h), 12, fill=PANEL)
    d.text((x + 18, y + 14), title, font=BIG, fill=TEXT)


def bullets(d, x, y, lines, width=None, font=None, gap=6):
    font = font or MID
    for line in lines:
        d.text((x, y), "•", font=font, fill=SUB)
        for i, chunk in enumerate(wrap(d, line, width - 18 if width else 10_000, font)):
            d.text((x + 16, y), chunk, font=font, fill=TEXT)
            y += font.size + 4
        y += gap
    return y


def wrap(d, text, width, font):
    words, out, cur = text.split(), [], ""
    for wd in words:
        test = (cur + " " + wd).strip()
        if d.textlength(test, font=font) <= width:
            cur = test
        else:
            out.append(cur)
            cur = wd
    out.append(cur)
    return out


def callout(d, text, at, to, font=None, color=TEXT):
    """Line from `at` to `to`; the text starts at `to` (right of it) or ends there (left of it)."""
    font = font or SMALL
    d.line((at[0], at[1], to[0], to[1]), fill=LINE, width=1)
    d.ellipse((at[0] - 3, at[1] - 3, at[0] + 3, at[1] + 3), fill=LINE)
    tw = d.textlength(text, font=font)
    tx = to[0] + 4 if to[0] >= at[0] else to[0] - 4 - tw
    d.text((tx, to[1] - font.size // 2 - 1), text, font=font, fill=color)


def label(d, text, at, side, y, box, font=None, color=TEXT):
    """Callout whose text stays inside the panel `box` (x0, x1): on its left or right edge."""
    font = font or SMALL
    tw = d.textlength(text, font=font)
    if side == "L":
        tx = box[0] + 18
        end = (tx + tw + 6, y)
    else:
        tx = box[1] - 18 - tw
        end = (tx - 6, y)
    d.line((at[0], at[1], end[0], end[1]), fill=LINE, width=1)
    d.ellipse((at[0] - 3, at[1] - 3, at[0] + 3, at[1] + 3), fill=LINE)
    d.text((tx, y - font.size // 2 - 1), text, font=font, fill=color)


def place(sheet, r, cx, bottom):
    """Pastes a render centred on cx with its bottom at `bottom`; returns its top-left."""
    pos = (int(cx - r.image.width / 2), int(bottom - r.image.height))
    iso.paste(sheet, r, pos)
    return pos


def at(pos, r, x, y, z):
    px, py = r.project(x, y, z)
    return (pos[0] + px, pos[1] + py)


# ---------------------------------------------------------------- sheets
def sheet_launcher(out, style="ae2"):
    k = Kit(style)
    W, H = 1800, 1080
    img, d = new_sheet(W, H, "Lanceur orbital : 3 pistes de multibloc",
                       "Contrôleur = bloc avec écran orange · ports : énergie (éclair jaune) et objets (carré bleu) · "
                       "style AE2 / Refined Storage")
    A, B, C = (30, 590), (630, 1190), (1230, 1790)
    for box, t in ((A, "A. Pas de tir à tour de service"), (B, "B. Silo enterré"), (C, "C. Tour à anneaux magnétiques")):
        panel(d, box[0], 100, box[1] - box[0], 950, t)

    # A
    r = iso.render(launcher_pad(k), 38)
    pos = place(img, r, 330, 650)
    rk = iso.render(rocket(), 38)
    rp = at(pos, r, 2.5, 3.2, 2.5)
    for i in range(12):
        yy = rp[1] + 14 + i * 8
        a = max(0, 220 - i * 18)
        d.ellipse((rp[0] - 6, yy - 4, rp[0] + 6, yy + 4), fill=(255, 170, 70, a))
    iso.paste(img, rk, (rp[0] - rk.image.width // 2, rp[1] - rk.image.height // 2 - 10), glow_radius=4)
    label(d, "Tour de service (treillis)", at(pos, r, 0.5, 7, 5), "R", 190, A)
    label(d, "Drone au décollage", (rp[0] + 8, rp[1]), "R", 290, A)
    label(d, "Puits de lancement", at(pos, r, 2.5, 1, 2.5), "R", 400, A)
    label(d, "Port énergie", at(pos, r, 5, 0.5, 1.5), "R", 520, A)
    label(d, "Port objets", at(pos, r, 5, 0.5, 3.5), "R", 580, A)
    label(d, "Dalle 5×5, bord balisé", at(pos, r, 3.5, 1, 4.5), "L", 600, A)
    label(d, "Contrôleur", at(pos, r, 2.5, 0.5, 5), "L", 650, A)
    bullets(d, 50, 700, [
        "5×5 au sol + tour de service de 8 de haut à un coin.",
        "Construction : dalle de plaques de lancement, puits au centre, tour en treillis, contrôleur et ports sur "
        "le bord de la dalle.",
        "Animation : le drone sort du puits avec une traînée.",
        "Taille fixe : le multibloc débloque les tiers élevés.",
        "+ Très lisible, emblématique.  − Encombrant, ne grandit pas.",
    ], width=520)

    # B
    r = iso.render(launcher_silo(k), 28)
    pos = place(img, r, 910, 700)
    label(d, "Trappe = contrôleur de tir", at(pos, r, 4.5, 1, 4.5), "R", 170, B)
    label(d, "Contrôleur", at(pos, r, 3.5, 0.5, 5), "L", 230, B)
    label(d, "Ports en surface", at(pos, r, 5, 0.5, 4.5), "R", 230, B)
    label(d, "Tube vide (vue en coupe)", at(pos, r, 4.6, -4, 4.6), "R", 450, B)
    label(d, "Paroi éclairée", at(pos, r, 3.6, -6, 5), "L", 560, B)
    label(d, "Fond du silo", at(pos, r, 4.5, -9, 4.5), "R", 640, B)
    bullets(d, 650, 730, [
        "3×3 au sol, profondeur de 4 à 12 blocs.",
        "Construction : anneau de blocs de silo autour d'un tube vide, une trappe au centre en haut, ports "
        "sur l'anneau du haut.",
        "Plus le silo est profond, moins le lancement coûte de FE (plafonné).",
        "+ Compact, se cache sous la base.  − Peu spectaculaire, il faut creuser.",
    ], width=520)

    # C
    r1 = iso.render(launcher_tower(k, 5, COILS[0][2]), 32)
    r2 = iso.render(launcher_tower(k, 11, COILS[4][2]), 32)
    p1 = place(img, r1, 1370, 690)
    p2 = place(img, r2, 1590, 690)
    d.text((1300, 700), "5 anneaux cuivre", font=SMALL, fill=SUB)
    d.text((1300, 718), "T2 max · −20 %", font=SMALL, fill=TEXT)
    d.text((1510, 700), "11 anneaux unobtainium", font=SMALL, fill=SUB)
    d.text((1510, 718), "T6 · −40 % (plafond)", font=SMALL, fill=TEXT)
    label(d, "Bouche", at(p2, r2, 1.5, 13, 1.5), "R", 150, C)
    label(d, "Anneaux de bobines", at(p2, r2, 3, 7, 1.5), "R", 330, C)
    label(d, "Socle : contrôleur + ports", at(p1, r1, 1.5, 0.5, 3), "L", 330, C)
    x0 = 1260
    d.text((x0, 752), "Matériau des bobines = tier max des drones :", font=SMALL, fill=SUB)
    for i, (name, tier, col) in enumerate(COILS):
        rr = iso.render(_single(k.coil(col)), 26)
        iso.paste(img, rr, (x0 + i * 100, 776))
        d.text((x0 + i * 100, 830), name, font=SMALL, fill=TEXT)
        d.text((x0 + i * 100, 846), tier, font=SMALL, fill=SUB)
    bullets(d, 1250, 880, [
        "3×3 creux, de 4 à 16 de haut : socle, pile d'anneaux, bouche.",
        "Chaque anneau : −4 % de coût de lancement (max −40 %).",
        "+ La tour grandit avec la progression.  − Plus de règles.",
    ], width=530)
    img.save(out / "launcher_options.png")


def _single(mat_):
    m = iso.Model()
    m.put(0, 0, 0, mat_)
    return m


def sheet_styles(out):
    W, H = 1200, 820
    img, d = new_sheet(W, H, "Deux styles possibles",
                       "Même tour (option C) et même parabole : à gauche le style actuel, à droite une variante "
                       "aérospatiale")
    for i, (style, title, notes) in enumerate([
        ("ae2", "AE2 / Refined Storage (actuel)", ["Gris clair, accents colorés par machine", "Cohérent avec les "
                                                    "textures déjà faites"]),
        ("aero", "Aérospatial", ["Coque blanche, panneaux bleu nuit, orange sécurité",
                                 "Plus « fusée », se démarque des mods de stockage"]),
    ]):
        x = 30 + i * 590
        panel(d, x, 100, 560, 690, title)
        k = Kit(style)
        r = iso.render(launcher_tower(k, 7, COILS[2][2]), 36)
        place(img, r, x + 150, 620)
        r = iso.render(capture_dish(k), 36)
        place(img, r, x + 400, 620)
        bullets(d, x + 20, 660, notes, width=520)
    img.save(out / "style_comparison.png")


def formed_dish(style, res=8):
    """What the formed dish could look like: a smooth paraboloid (custom render), mast and glowing focus."""
    p = STYLES[style]
    m = iso.Model(res)
    c = 2.5 * res
    base = 2 * res
    R = 2.5 * res
    rise = 1.6 * res
    f = R * R / (4 * rise)
    white, ring, rim = rgb(p["hi"]), mix(rgb(p["hi"]), 0.9), rgb(p["frame"])
    for x in range(0, 5 * res):
        for z in range(0, 5 * res):
            r = math.hypot(x + 0.5 - c, z + 0.5 - c)
            if r > R:
                continue
            h = base + r * r / (4 * f)
            col = rim if r > R - 1 else ring if int(r) % 5 == 4 else white
            for y in range(int(h) - 1, int(h) + 1):
                m.put(x, y, z, iso.solid(col))
    metal = iso.solid(rgb(p["metal"]))
    m.box(int(c) - 1, base, int(c) - 1, int(c), base + int(1.9 * res), int(c), metal)
    green = ACCENT["receiver"]
    lit = iso.Material(*(Image.new("RGBA", (1, 1), green),) * 3,
                       {k_: Image.new("RGBA", (1, 1), green) for k_ in ("top", "left", "right")})
    fy = base + int(2.1 * res)
    for x in range(int(c) - 3, int(c) + 3):
        for y in range(fy - 3, fy + 3):
            for z in range(int(c) - 3, int(c) + 3):
                if math.dist((x + 0.5, y + 0.5, z + 0.5), (c, fy, c)) <= 2.8:
                    m.put(x, y, z, lit)
    return m


def socle(k):
    m = iso.Model()
    m.box(1, 0, 1, 3, 1, 3, k.casing)
    m.put(2, 1, 3, k.controller["receiver"])
    m.put(2, 0, 3, k.item_left)
    m.put(3, 1, 2, k.item_right)
    m.put(3, 0, 2, k.energy_right)
    return m


def sheet_receiver(out, style="ae2"):
    k = Kit(style)
    W, H = 1800, 1000
    img, d = new_sheet(W, H, "Receveur : parabole de capture",
                       "Les drones renvoient des capsules de cargaison ; la parabole les freine avec un champ "
                       "magnétique (= l'énergie par objet)")
    P1, P2, P3 = (30, 590), (620, 1290), (1320, 1770)
    panel(d, P1[0], 100, 560, 870, "1. Blocs à poser")
    panel(d, P2[0], 100, 670, 870, "2. Une fois formée")
    panel(d, P3[0], 100, 450, 870, "Comment ça marche")

    r = iso.render(capture_dish(k), 46)
    pos = place(img, r, 310, 620)
    label(d, "Foyer lumineux", at(pos, r, 2.5, 5.5, 2.5), "R", 170, P1)
    label(d, "Mât (2 blocs)", at(pos, r, 2.5, 3.6, 2.5), "L", 190, P1)
    label(d, "Panneaux de parabole en gradins", at(pos, r, 0.5, 5, 0.5), "L", 150, P1)
    label(d, "Contrôleur", at(pos, r, 2.5, 1.5, 4), "L", 560, P1)
    label(d, "Port objets", at(pos, r, 2.5, 0.5, 4), "L", 610, P1)
    label(d, "Port objets", at(pos, r, 4, 1.5, 2.5), "R", 520, P1)
    label(d, "Port énergie", at(pos, r, 4, 0.5, 2.5), "R", 570, P1)
    bullets(d, 50, 680, [
        "Socle 3×3 sur 2 de haut : contrôleur et ports.",
        "Parabole 5×5 au-dessus : centre, puis 2 anneaux qui montent d'un bloc chacun.",
        "Mât central de 2 blocs, foyer au sommet.",
        "Doit voir le ciel.",
    ], width=520)

    sky = Image.new("RGBA", (630, 640))
    sd = ImageDraw.Draw(sky)
    for y in range(640):
        sd.line((0, y, 630, y), fill=lerp(rgb("#0b1022"), rgb("#26324d"), y / 640))
    rnd = random.Random(3)
    for _ in range(110):
        b = rnd.randrange(120, 255)
        sd.point((rnd.randrange(630), rnd.randrange(460)), fill=(b, b, min(255, b + 20), 255))
    img.alpha_composite(sky, (640, 150))
    rs = iso.render(socle(k), 60)
    rd = iso.render(formed_dish(style), 60)
    sp = place(img, rs, 955, 900)
    target = at(sp, rs, 2.5, 2, 2.5)
    own = rd.project(2.5, 2, 2.5)
    dp = (int(target[0] - own[0]), int(target[1] - own[1]))
    iso.paste(img, rd, dp, glow_radius=10)
    focus = (dp[0] + rd.project(2.5, 4.1, 2.5)[0], dp[1] + rd.project(2.5, 4.1, 2.5)[1])
    for sx, sy, t in ((700, 160, 0.8), (860, 150, 0.55), (1150, 165, 0.7), (1260, 210, 0.45)):
        ex_, ey_ = sx + (focus[0] - sx) * t, sy + (focus[1] - sy) * t
        for wdt, a in ((9, 50), (5, 110), (2, 255)):
            d.line((sx, sy, ex_, ey_), fill=(150, 255, 170, a), width=wdt)
        d.ellipse((ex_ - 5, ey_ - 5, ex_ + 5, ey_ + 5), fill=(220, 255, 225, 255))
    label(d, "Capsules en approche", (860 + (focus[0] - 860) * 0.55, 150 + (focus[1] - 150) * 0.55), "L", 420, P2,
          color=rgb("#bfffcb"))
    label(d, "Parabole lisse (rendu formé)", (dp[0] + rd.project(0.6, 3.4, 2.5)[0], dp[1] + rd.project(0.6, 3.4, 2.5)[1]),
          "L", 930, P2)
    label(d, "Foyer", focus, "R", 300, P2)

    bullets(d, 1340, 150, [
        "Les ressources arrivent en continu, comme aujourd'hui : simple à automatiser.",
        "Chaque capsule est une traînée verte qui tombe sur le foyer (effet visuel uniquement).",
        "Ports simples (objets, énergie), sans filtre : le tri se fait avec les mods de logistique.",
        "Paraboles plus grandes (7×7, 9×9) : moins de FE par objet.",
        "Une fois formée, les blocs posés sont remplacés par un rendu de parabole lisse.",
        "Le receveur actuel en un bloc peut rester pour le début de partie.",
    ], width=420)
    img.save(out / "receiver_dish.png")


def sheet_terminal(out, style="ae2"):
    W, H = 1500, 960
    img, d = new_sheet(W, H, "Terminal de flotte : bloc unique de 2 cases",
                       "L'écran affiche en jeu le débit total, l'énergie du receveur et un graphique, et passe en "
                       "alerte sans receveur")
    A, B = (30, 730), (760, 1470)
    panel(d, A[0], 100, 700, 830, "A. Console debout (1 × 2 de haut)")
    panel(d, B[0], 100, 710, 830, "B. Pupitre (2 de large × 1)")
    r = iso.render(terminal_console(style), 165)
    pos = place(img, r, 330, 690)
    label(d, "Écran vivant", at(pos, r, 0.5, 1.45, 11 / 16), "R", 260, A)
    label(d, "Clavier incliné", at(pos, r, 0.5, 15 / 16, 14 / 16), "R", 470, A)
    label(d, "Voyant", at(pos, r, 0.5, 8.5 / 16, 14 / 16), "R", 560, A)
    r = iso.render(terminal_desk(style), 165)
    pos = place(img, r, 1110, 560)
    label(d, "Écran large", at(pos, r, 1.0, 11 / 16, 8 / 16), "R", 200, B)
    label(d, "Clavier", at(pos, r, 1.0, 9 / 16, 14 / 16), "L", 520, B)

    for i, (alert, text) in enumerate(((False, "Normal : débit, énergie, graphique"),
                                       (True, "Alerte : aucun receveur relié"))):
        s = screen_image(48, 52, alert).resize((144, 156), Image.NEAREST)
        x = 60 + i * 330
        img.alpha_composite(s, (x, 720))
        d.text((x, 885), text, font=SMALL, fill=SUB)
    s = screen_image(80, 28).resize((320, 112), Image.NEAREST)
    img.alpha_composite(s, (800, 620))
    d.text((800, 740), "Écran du pupitre (format large)", font=SMALL, fill=SUB)
    bullets(d, 790, 780, [
        "A : le plus « terminal », se pose contre un mur ou en îlot.",
        "B : prend 2 de large, écran plus bas mais plus large.",
        "Les deux s'ouvrent comme aujourd'hui (clic droit).",
    ], width=660)
    img.save(out / "terminal_options.png")


def sky_panel(w, h, kind):
    img = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(img)
    top, bottom = {"day": ("#6fb6ff", "#cfe8ff"), "night": ("#070b1c", "#1d2a4a"),
                   "rain": ("#5c6470", "#8d96a2"), "storm": ("#2a2e38", "#4a505c"),
                   "roof": ("#6fb6ff", "#cfe8ff")}[kind]
    for y in range(h):
        d.line((0, y, w, y), fill=lerp(rgb(top), rgb(bottom), y / h))
    r = random.Random(kind)
    if kind == "night":
        for _ in range(70):
            b = r.randrange(140, 255)
            d.point((r.randrange(w), r.randrange(h - 60)), fill=(b, b, 255, 255))
        d.ellipse((w - 70, 20, w - 36, 54), fill=rgb("#f3f1dc"))
    if kind in ("day", "roof"):
        d.ellipse((24, 20, 64, 60), fill=rgb("#ffe27a"))
    if kind in ("rain", "storm"):
        for _ in range(90):
            x, y = r.randrange(w), r.randrange(h)
            d.line((x, y, x - 4, y + 12), fill=(200, 215, 235, 170), width=1)
    if kind == "storm":
        pts = [(w * 0.7, 0), (w * 0.62, 50), (w * 0.72, 55), (w * 0.6, 120)]
        d.line(pts, fill=rgb("#fff6a8"), width=3)
    return img


def sheet_array(out, style="ae2"):
    W, H = 1700, 1080
    img, d = new_sheet(W, H, "Baie de ciblage : radiotélescope",
                       "Idée 1 : la parabole suit sa cible pendant le scan · Idée 2 : les conditions d'observation "
                       "changent la vitesse")
    panel(d, 30, 100, 1640, 470, "1. Radiotélescope animé (1 × 2 de haut)")
    frames = [(-50, 40, False, "Scan : balayage…"), (10, 55, False, "…suit la cible…"),
              (60, 65, False, "…verrouillage"), (60, 65, True, "Trouvé : se fige, éclat vert")]
    for i, (az, el, found, label) in enumerate(frames):
        r = iso.render(telescope(style, az, el, found), 120)
        cx = 230 + i * 400
        place(img, r, cx, 500)
        d.text((cx - d.textlength(label, font=MID) / 2, 515), label, font=MID, fill=TEXT)
    d.text((60, 540), "Bloc du bas = la machine actuelle (écran, 3 canaux) ; la parabole est animée en jeu "
           "(rendu spécial), elle tourne doucement en continu pendant un scan.", font=SMALL, fill=SUB)

    panel(d, 30, 600, 1640, 450, "2. Conditions d'observation (bonus, jamais bloquant sauf ciel masqué)")
    kinds = [("day", "Jour", "×1"), ("night", "Nuit", "×1,5 plus rapide"), ("rain", "Pluie", "×0,75"),
             ("storm", "Orage", "×0,5"), ("roof", "Ciel masqué", "pas de scan")]
    tel = iso.render(telescope(style, 20, 60, False), 80)
    slab = iso.Model()
    slab.box(0, 0, 0, 0, 0, 0, STONE)
    roof = iso.render(slab, 80)
    for i, (kind, name, effect) in enumerate(kinds):
        x = 60 + i * 322
        sky = sky_panel(300, 300, kind)
        img.alpha_composite(sky, (x, 650))
        iso.paste(img, tel, (x + 150 - tel.image.width // 2, 650 + 290 - tel.image.height))
        if kind == "roof":
            iso.paste(img, roof, (x + 150 - roof.image.width // 2, 650 + 290 - tel.image.height - roof.image.height + 45))
        d.text((x, 962), name, font=BIG, fill=TEXT)
        col = rgb("#ff6b6b") if kind == "roof" else rgb("#5be37a") if kind == "night" else SUB
        d.text((x, 994), effect, font=MID, fill=col)
        if kind == "roof":
            d.line((x + 20, 680, x + 280, 920), fill=rgb("#ff6b6b"), width=6)
            d.line((x + 280, 680, x + 20, 920), fill=rgb("#ff6b6b"), width=6)
    img.save(out / "targeting_array_options.png")


# ---------------------------------------------------------------- launcher A: upgradable service tower
TOWER = [("Aucune", "T1", None, 0)] + [(n, t, c, i + 3) for i, (n, t, c) in enumerate(COILS)]


def tex_tower(pal, col):
    t = Tex(pal, rgb(pal["recess"]))
    for i in range(16):
        t.set(i, i, t.c("metal"))
        t.set(15 - i, i, t.c("metal"))
        for p in ((i, 0), (0, i), (i, 15), (15, i)):
            t.set(*p, t.c("frame"))
        for p in ((i, 1), (1, i), (14, i), (i, 14)):
            t.set(*p, col)
    for y in (5, 10):
        t.rect(2, y, 13, y, mix(col, 0.75))
    return t


def launcher_pad_tower(k, col, floors):
    """A. Launch pad 5x5; the service tower on the back corner has `floors` segments of one material."""
    m = iso.Model()
    for x in range(5):
        for z in range(5):
            edge = x in (0, 4) or z in (0, 4)
            m.put(x, 0, z, k.plate_hazard if edge else k.plate)
    m.put(2, 0, 2, k.well)
    m.put(2, 0, 4, k.controller["launcher"])
    m.put(4, 0, 1, k.energy_right)
    m.put(4, 0, 3, k.item_right)
    if floors:
        seg = mat_all(tex_tower(k.pal, col))
        m.box(0, 1, 0, 0, floors, 0, seg)
        m.put(1, floors, 0, seg)        # service arm toward the well
        m.put(0, floors, 1, seg)
        m.put(0, floors + 1, 0, k.muzzle)
    return m


def sheet_launcher_tower(out, style="ae2"):
    k = Kit(style)
    W, H = 1500, 1120
    img, d = new_sheet(W, H, "Lanceur : pas de tir à tour de service évolutive (option A)",
                       "La tour monte d'un étage et change de matériau à chaque tier : c'est elle qui fixe le tier "
                       "maximal des drones lancés")
    A, B = (30, 760), (790, 1470)
    panel(d, A[0], 100, 730, 560, "Pas de tir complet (tour unobtainium, T6)")
    panel(d, B[0], 100, 680, 560, "Règles proposées")
    r = iso.render(launcher_pad_tower(k, COILS[4][2], 7), 34)
    pos = place(img, r, 380, 640)
    label(d, "Bras de service", at(pos, r, 1.5, 7.6, 0.5), "R", 170, A)
    label(d, "Segments de tour (matériau = tier)", at(pos, r, 0.5, 4.5, 1), "L", 300, A)
    label(d, "Puits de lancement", at(pos, r, 2.5, 1, 2.5), "R", 380, A)
    label(d, "Port énergie", at(pos, r, 5, 0.5, 1.5), "R", 470, A)
    label(d, "Port objets", at(pos, r, 5, 0.5, 3.5), "R", 530, A)
    label(d, "Contrôleur", at(pos, r, 2.5, 0.5, 5), "L", 600, A)
    bullets(d, 810, 150, [
        "Dalle 5×5 fixe : plaques de lancement, puits au centre, contrôleur et ports sur le bord.",
        "La tour se pose sur le coin arrière : une pile de segments du même matériau, coiffée d'une bouche.",
        "Tier max des drones = matériau des segments. Chaque tier demande aussi un étage de plus.",
        "Sans tour, la dalle lance déjà des drones T1.",
        "Monter de tier = démonter la tour et la reconstruire plus haute avec le nouveau matériau "
        "(les segments se récupèrent, comme tout bloc).",
        "Le lanceur en un bloc reste pour démarrer.",
        "Animation : le drone sort du puits avec une traînée, le bras de service s'écarte.",
    ], width=640)

    panel(d, 30, 690, 1440, 400, "Progression de la tour")
    for i, (name, tier, col, floors) in enumerate(TOWER):
        rr = iso.render(launcher_pad_tower(k, col, floors), 19)
        cx = 140 + i * 240
        place(img, rr, cx, 1010)
        title = f"{tier} · {name}" if floors else "T1 · sans tour"
        d.text((cx - d.textlength(title, font=MID) / 2, 1022), title, font=MID, fill=TEXT)
        sub = f"{floors} étages" if floors else "dalle seule"
        d.text((cx - d.textlength(sub, font=SMALL) / 2, 1048), sub, font=SMALL, fill=SUB)
    img.save(out / "launcher_pad_tower.png")


# ---------------------------------------------------------------- targeting array: 4 options at 16 voxels per block
def lit1(col):
    one = Image.new("RGBA", (1, 1), col)
    return iso.Material(one, one, one, {f: one for f in ("top", "left", "right")})


def textured_cube(m, x0, y0, z0, top, left, right, h=16):
    """Fills a 16 x h x 16 voxel box whose outer voxels take the texels of 16x16 Tex objects."""
    base = iso.solid(top.px[8, 8])
    for x in range(x0, x0 + 16):
        for y in range(y0, y0 + h):
            for z in range(z0, z0 + 16):
                m.put(x, y, z, base)
    faces = {}

    def texel(t, a, b):
        c = t.px[a, b]
        one = Image.new("RGBA", (1, 1), c)
        g = t.gx[a, b]
        return one, (Image.new("RGBA", (1, 1), g) if g[3] else None)

    for x in range(x0, x0 + 16):
        for y in range(y0, y0 + h):
            for z in range(z0, z0 + 16):
                on_top, on_left, on_right = y == y0 + h - 1, z == z0 + 15, x == x0 + 15
                if not (on_top or on_left or on_right):
                    continue
                v = 15 - (y - y0) * 16 // h
                ft = texel(top, x - x0, z - z0) if on_top else (Image.new("RGBA", (1, 1), top.px[8, 8]), None)
                fl = texel(left, x - x0, v) if on_left else ft
                fr = texel(right, 15 - (z - z0), v) if on_right else ft
                glow = {n: g for n, (_, g) in (("top", ft), ("left", fl), ("right", fr)) if g is not None}
                m.put(x, y, z, iso.Material(ft[0], fl[0], fr[0], glow))
    return faces


def line3(m, a, b, mat_, r=0.0):
    n = int(max(abs(b[i] - a[i]) for i in range(3)) * 2) + 1
    for i in range(n + 1):
        t = i / n
        p = [a[j] + (b[j] - a[j]) * t for j in range(3)]
        if r <= 0:
            m.put(int(p[0]), int(p[1]), int(p[2]), mat_)
        else:
            for dx in range(-2, 3):
                for dy in range(-2, 3):
                    for dz in range(-2, 3):
                        q = (int(p[0]) + dx, int(p[1]) + dy, int(p[2]) + dz)
                        if math.dist((q[0] + 0.5, q[1] + 0.5, q[2] + 0.5), p) <= r:
                            m.put(*q, mat_)


def cylinder(m, p0, axis, length, radius, mat_, cap=None):
    axis = norm(axis)
    e1 = norm(cross(axis, (0, 1, 0) if abs(axis[1]) < 0.95 else (1, 0, 0)))
    e2 = cross(axis, e1)
    lo = [int(min(p0[i], p0[i] + axis[i] * length) - radius - 1) for i in range(3)]
    hi = [int(max(p0[i], p0[i] + axis[i] * length) + radius + 2) for i in range(3)]
    for x in range(lo[0], hi[0]):
        for y in range(lo[1], hi[1]):
            for z in range(lo[2], hi[2]):
                q = (x + 0.5 - p0[0], y + 0.5 - p0[1], z + 0.5 - p0[2])
                w = dot(q, axis)
                if not 0 <= w <= length:
                    continue
                if dot(q, e1) ** 2 + dot(q, e2) ** 2 <= radius * radius:
                    m.put(x, y, z, cap if cap is not None and w > length - 1.2 else mat_)


def dish(m, hub, axis, R, f, pal, feed=None, struts=True):
    """Clean paraboloid shell (hub = vertex) with a rim, optional feed on 3 struts."""
    axis = norm(axis)
    e1 = norm(cross(axis, (0, 1, 0) if abs(axis[1]) < 0.95 else (1, 0, 0)))
    e2 = cross(axis, e1)
    white, rim, back = iso.solid(rgb(pal["hi"])), iso.solid(rgb(pal["frame"])), iso.solid(rgb(pal["shade"]))
    span = int(R + f + 2)
    for x in range(int(hub[0]) - span, int(hub[0]) + span + 1):
        for y in range(int(hub[1]) - span, int(hub[1]) + span + 1):
            for z in range(int(hub[2]) - span, int(hub[2]) + span + 1):
                q = (x + 0.5 - hub[0], y + 0.5 - hub[1], z + 0.5 - hub[2])
                w, a, b = dot(q, axis), dot(q, e1), dot(q, e2)
                r2 = a * a + b * b
                if r2 > R * R:
                    continue
                surf = r2 / (4 * f)
                if surf - 1.1 <= w <= surf + 0.2:
                    m.put(x, y, z, rim if math.sqrt(r2) > R - 1.1 else white if w > surf - 0.55 else back)
    focus = [hub[i] + axis[i] * f for i in range(3)]
    if struts:
        metal = iso.solid(rgb(pal["metal"]))
        for ang in (0, 2.094, 4.189):
            rr = R - 1.5
            pr = [hub[i] + e1[i] * math.cos(ang) * rr + e2[i] * math.sin(ang) * rr + axis[i] * (rr * rr / (4 * f))
                  for i in range(3)]
            line3(m, pr, focus, metal)
    if feed is not None:
        line3(m, [focus[i] - axis[i] for i in range(3)], [focus[i] + axis[i] * 0.5 for i in range(3)], feed, r=1.3)
    return focus


def small_base(m, v, size=8, h=3, off=4):
    m.box(off, 0, off, off + size - 1, h - 1, off + size - 1, v["base"])
    m.box(off, h - 1, off, off + size - 1, h - 1, off + size - 1, v["shade"])
    for x in (off, off + size - 1):
        for z in (off, off + size - 1):
            m.box(x, 0, z, x, h - 1, z, v["frame"])


def array_base(m, k, h=16):
    p = k.pal
    side = casing(p)
    vent = casing(p)
    for y in range(4, 12, 2):
        vent.rect(4, y, 11, y, vent.c("recess"))
    front = tex_controller(p, ACCENT["array"])
    top = casing(p, screws=False)
    textured_cube(m, 0, 0, 0, top, front, vent, h)


# A: observatory dome
def array_dome(k):
    v = voxel_palette("ae2")
    m = iso.Model(16)
    array_base(m, k)
    c = (8, 16, 8)
    for x in range(0, 16):
        for y in range(16, 25):
            for z in range(0, 16):
                dd = math.dist((x + 0.5, y + 0.5, z + 0.5), c)
                if dd > 7.6:
                    continue
                slit = abs(x + 0.5 - 8) < 2.1 and z + 0.5 > 8 and y >= 17
                if slit and dd > 6.4:
                    continue
                if dd <= 6.4:
                    m.put(x, y, z, v["recess"])
                else:
                    band = abs(x + 0.5 - 8) < 3.1 and not slit
                    m.put(x, y, z, v["shade"] if band else v["hi"])
    m.box(0, 16, 0, 15, 16, 15, v["dark"])
    cylinder(m, (8, 19, 8), (0, 0.72, 0.7), 11, 1.9, v["metal"], cap=lit1(ACCENT["array"]))
    return m


def relay_tripod(k):
    v = voxel_palette("ae2")
    m = iso.Model(16)
    top = (8, 9, 8)
    for foot in ((3, 0, 4), (13, 0, 5), (8, 0, 14)):
        line3(m, foot, top, v["dark"])
    m.box(7, 8, 7, 9, 10, 9, v["frame"])
    cylinder(m, (8, 10, 8), (0, 0.7, 0.72), 8, 1.4, v["base"], cap=lit1(ACCENT["array"]))
    return m


# B: holographic table
def array_holo(k):
    v = voxel_palette("ae2")
    m = iso.Model(16)
    p = k.pal
    top = casing(p, screws=False)
    top.recess(3, 3, 12, 12)
    for a in range(48):
        ang = a / 48 * math.tau
        top.set(int(7.5 + math.cos(ang) * 4.2), int(7.5 + math.sin(ang) * 4.2), ACCENT["array"], lit=True)
    front = tex_controller(p, ACCENT["array"])
    side = casing(p)
    textured_cube(m, 0, 0, 0, top, front, side, 12)
    holo = lit1(rgb("#7fe8ff"))
    dim = lit1(rgb("#3aa6c8"))
    cy = 22
    for x in range(6, 10):
        for y in range(cy - 2, cy + 2):
            for z in range(6, 10):
                if math.dist((x + 0.5, y + 0.5, z + 0.5), (8, cy, 8)) <= 1.9:
                    m.put(x, y, z, lit1(rgb("#ffe27a")))
    for a in range(40):
        ang = a / 40 * math.tau
        if a % 2 == 0:
            m.put(int(8 + math.cos(ang) * 7), cy, int(8 + math.sin(ang) * 7), dim)
    rnd = random.Random(11)
    for a in range(12):
        ang = a / 12 * math.tau + rnd.random() * 0.3
        rr = 5 + rnd.random() * 2
        x, z, y = int(8 + math.cos(ang) * rr), int(8 + math.sin(ang) * rr), cy + rnd.choice((-1, 0, 1))
        m.put(x, y, z, holo)
        if rnd.random() < 0.5:
            m.put(x + 1, y, z, holo)
    tx, tz = int(8 + math.cos(0.9) * 6), int(8 + math.sin(0.9) * 6)
    m.box(tx, cy + 1, tz, tx + 1, cy + 2, tz + 1, lit1(ACCENT["receiver"]))
    for y in range(13, cy - 2, 2):
        m.put(8, y, 8, dim)
    return m


def relay_yagi(k):
    v = voxel_palette("ae2")
    m = iso.Model(16)
    small_base(m, v, 10, 3, 3)
    m.box(7, 3, 7, 8, 30, 8, v["metal"])
    for y, half in ((12, 6), (17, 5), (22, 4), (27, 3)):
        m.box(8 - half, y, 7, 7 + half, y, 8, v["base"])
        m.put(8 - half, y, 7, v["frame"])
        m.put(7 + half, y, 8, v["frame"])
    m.box(7, 31, 7, 8, 32, 8, lit1(ACCENT["array"]))
    return m


# C: rotating phased-array radar
def panel_surface(m, center, half, tilt_deg, pal, tile=2):
    u = (1, 0, 0)
    t = math.radians(tilt_deg)
    vv = (0, math.cos(t), -math.sin(t))
    nn = cross(u, vv)
    rec, frame = iso.solid(rgb(pal["recess"])), iso.solid(rgb(pal["frame"]))
    on = lit1(ACCENT["array"])
    back = iso.solid(rgb(pal["shade"]))
    steps = int(half * 4)
    for i in range(-steps, steps + 1):
        for j in range(-steps, steps + 1):
            a, b = i / 4, j / 4
            for depth, which in ((0, "front"), (-0.8, "back")):
                pt = [center[k_] + u[k_] * a + vv[k_] * b + nn[k_] * depth for k_ in range(3)]
                q = (int(math.floor(pt[0])), int(math.floor(pt[1])), int(math.floor(pt[2])))
                if which == "back":
                    m.cells.setdefault(q, back)
                    continue
                if abs(a) > half - 1 or abs(b) > half - 1:
                    m.put(*q, frame)
                else:
                    cell = (int(math.floor(a + half)) // tile + int(math.floor(b + half)) // tile) % 2
                    m.put(*q, on if cell == 0 else rec)


def array_radar(k):
    v = voxel_palette("ae2")
    m = iso.Model(16)
    array_base(m, k)
    for x in range(2, 14):
        for z in range(2, 14):
            if math.dist((x + 0.5, z + 0.5), (8, 8)) <= 6:
                m.put(x, 16, z, v["dark"])
    m.box(7, 17, 7, 8, 21, 8, v["metal"])
    panel_surface(m, (8, 26, 8.5), 7.5, 35, k.pal)
    return m


def relay_panel(k):
    v = voxel_palette("ae2")
    m = iso.Model(16)
    small_base(m, v, 8, 3, 4)
    m.box(7, 3, 7, 8, 9, 8, v["metal"])
    panel_surface(m, (8, 13, 8.5), 5, 35, k.pal)
    return m


# D: compact radio telescope
def array_dish(k):
    v = voxel_palette("ae2")
    m = iso.Model(16)
    array_base(m, k)
    for x in range(3, 13):
        for z in range(3, 13):
            if math.dist((x + 0.5, z + 0.5), (8, 8)) <= 5:
                m.put(x, 16, z, v["dark"])
    m.box(6, 17, 6, 9, 19, 9, v["metal"])
    dish(m, (8, 21, 8.5), (0, 0.8, 0.6), 9.5, 5.5, k.pal, feed=lit1(ACCENT["array"]))
    return m


def relay_minidish(k):
    v = voxel_palette("ae2")
    m = iso.Model(16)
    small_base(m, v, 8, 3, 4)
    m.box(7, 3, 7, 8, 10, 8, v["metal"])
    dish(m, (8, 12, 8.5), (0, 0.8, 0.6), 6, 3.6, k.pal, feed=lit1(ACCENT["array"]))
    return m


ARRAY_OPTIONS = [
    ("A. Coupole d'observatoire", array_dome, relay_tripod, "Lunette sur trépied",
     ["Bloc central : machine + coupole blanche, une lunette sort par la fente.",
      "Animation : la coupole pivote, la lunette se lève vers la cible ; fente qui s'éclaire quand c'est trouvé.",
      "Relais : petite lunette sur trépied, orientée vers le ciel.",
      "+ Lecture immédiate « observatoire ».  − Moins « radio »."]),
    ("B. Table holographique", array_holo, relay_yagi, "Mât d'antenne",
     ["Bloc central plus bas (¾) : un hologramme de la ceinture d'astéroïdes flotte au-dessus.",
      "Animation : la ceinture tourne ; l'astéroïde visé clignote, il passe en vert quand il est trouvé.",
      "Relais : grand mât à barreaux (2 de haut) avec feu au sommet.",
      "+ Très lisible même de loin, unique.  − Effet « magie » plus que matériel."]),
    ("C. Radar à balayage", array_radar, relay_panel, "Panneau radar",
     ["Bloc central : machine + plateau tournant portant un panneau à antennes (grille de tuiles).",
      "Animation : le panneau tourne lentement, les tuiles s'allument en vague pendant le scan.",
      "Relais : petit panneau incliné sur un poteau.",
      "+ Style industriel proche d'AE2.  − Moins « espace »."]),
    ("D. Radiotélescope compact", array_dish, relay_minidish, "Mini-parabole",
     ["Bloc central : machine + parabole propre, source sur 3 bras (version retravaillée de l'idée 1).",
      "Animation : la parabole tourne et s'incline vers la cible.",
      "Relais : mini-parabole sur poteau.",
      "+ Le plus clair pour « scanner le ciel ».  − Proche du receveur (parabole aussi)."]),
]


def array_scene(img, k, central, relay, cx, bottom, bp=52):
    ground = iso.Model()
    for x in range(5):
        for z in range(5):
            ground.put(x, 0, z, GRASS)
    rg = iso.render(ground, bp)
    gp = place(img, rg, cx, bottom)
    rc, rr = iso.render(central(k), bp), iso.render(relay(k), bp)
    spots = [((2, 2), rc), ((0, 0), rr), ((4, 0), rr), ((0, 4), rr)]
    tops = {}
    for (bx, bz), r in sorted(spots, key=lambda s: s[0][0] + s[0][1]):
        g = at(gp, rg, bx, 1, bz)
        o = r.project(0, 0, 0)
        pos = (int(g[0] - o[0]), int(g[1] - o[1]))
        iso.paste(img, r, pos, glow_radius=4)
        tops[(bx, bz)] = at(pos, r, 0.5, 1.6 if r is rc else 1.0, 0.5)
    d = ImageDraw.Draw(img)
    c = tops[(2, 2)]
    for key in ((0, 0), (4, 0), (0, 4)):
        a = tops[key]
        n = 18
        for i in range(n):
            if i % 2:
                continue
            p0 = (a[0] + (c[0] - a[0]) * i / n, a[1] + (c[1] - a[1]) * i / n)
            p1 = (a[0] + (c[0] - a[0]) * (i + 1) / n, a[1] + (c[1] - a[1]) * (i + 1) / n)
            d.line((p0, p1), fill=ACCENT["array"], width=3)
        d.text((a[0] - 22, a[1] - 34), "+1", font=MID, fill=ACCENT["array"])


def sheet_array_v2(out, style="ae2"):
    k = Kit(style)
    row_h = 470
    W, H = 1800, 120 + 4 * (row_h + 20)
    img, d = new_sheet(W, H, "Baie de ciblage : 4 pistes (bloc central + antennes relais)",
                       "Bloc central = 3 canaux comme aujourd'hui · chaque antenne relais à 6 blocs ou moins : +1 canal "
                       "(3 relais max, donc 6 canaux) · ciel dégagé requis")
    for i, (title, central, relay, relay_name, notes) in enumerate(ARRAY_OPTIONS):
        y = 100 + i * (row_h + 20)
        panel(d, 30, y, 1740, row_h, title)
        rc = iso.render(central(k), 120)
        place(img, rc, 190, y + row_h - 50)
        d.text((190 - d.textlength("Bloc central", font=MID) / 2, y + row_h - 40), "Bloc central", font=MID, fill=SUB)
        rr = iso.render(relay(k), 120)
        place(img, rr, 430, y + row_h - 50)
        d.text((430 - d.textlength(relay_name, font=MID) / 2, y + row_h - 40), "Relais : " + relay_name
               if False else relay_name, font=MID, fill=SUB)
        array_scene(img, k, central, relay, 790, y + row_h - 25)
        d.text((1060, y + row_h - 40), "Exemple au centre : bloc central + 3 relais = 6 canaux", font=SMALL, fill=SUB)
        bullets(d, 1060, y + 60, notes, width=690)
    img.save(out / "targeting_array_v2.png")



def main(root):
    out = Path(root) / "build/previews/multiblock"
    out.mkdir(parents=True, exist_ok=True)
    sheet_launcher(out)
    sheet_receiver(out)
    sheet_terminal(out)
    sheet_array(out)
    sheet_styles(out)
    sheet_launcher_tower(out)
    sheet_array_v2(out)
    for f in sorted(out.glob("*.png")):
        print(f)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else ".")
