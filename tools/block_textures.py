"""Machine block textures, AE2 / Refined Storage-like: light gray casing, colored accents, no noise.

Usage: python tools/block_textures.py <project root>   -> build/previews/sheet_blocks.png (preview only)
gen_textures.py calls write_assets(block_dir) to write the real textures.
Each texture is drawn on a 16x16 grid with a small shared palette; '_on' variants are the active state.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw


def rgb(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def mix(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


P = {
    "frame": rgb("#7d8590"),   # outer seam
    "hi": rgb("#f2f4f7"),
    "base": rgb("#c9ced6"),
    "shade": rgb("#a3aab5"),
    "dark": rgb("#6b7280"),
    "recess": rgb("#2a2f37"),
    "recess2": rgb("#3a404a"),
    "glass": rgb("#e8fbff"),
    "metal": rgb("#8a929e"),
    "metal2": rgb("#d0d5dc"),
    "hazard": rgb("#f2c230"),
}
ACCENT = {
    "launcher": rgb("#ff8a2e"),
    "array": rgb("#4fd8ff"),
    "receiver": rgb("#5be37a"),
    "terminal": rgb("#6aa8ff"),
}


class Tex:
    def __init__(self):
        self.img = Image.new("RGBA", (16, 16), P["base"])
        self.px = self.img.load()

    def set(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[x, y] = c

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, c)

    def bevel(self, x0, y0, x1, y1, raised=True):
        """1px bevel: light top/left, dark bottom/right (inverted when recessed)."""
        a, b = (P["hi"], P["shade"]) if raised else (P["shade"], P["hi"])
        for x in range(x0, x1 + 1):
            self.set(x, y0, a); self.set(x, y1, b)
        for y in range(y0, y1 + 1):
            self.set(x0, y, a); self.set(x1, y, b)

    def recess(self, x0, y0, x1, y1, c=None):
        self.rect(x0, y0, x1, y1, c or P["recess"])
        self.bevel(x0 - 1, y0 - 1, x1 + 1, y1 + 1, raised=False)


def casing():
    t = Tex()
    for i in range(16):
        for c in ((i, 0), (0, i), (i, 15), (15, i)):
            t.set(*c, P["frame"])
    t.bevel(1, 1, 14, 14)
    return t


def screws(t):
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        t.set(x, y, P["dark"])


# ------------------------------------------------------------------ shared
def bottom():
    t = casing(); screws(t)
    t.recess(5, 5, 10, 10, P["recess2"])
    return t


def side(accent):
    """Casing with a vent strip and two accent LEDs, shared look across machines."""
    t = casing(); screws(t)
    t.recess(3, 6, 12, 9)
    for x in range(4, 12, 2):
        t.rect(x, 6, x, 9, P["recess2"])
    t.set(3, 12, accent); t.set(4, 12, mix(accent, 0.6))
    return t


# ------------------------------------------------------------------ launcher
def launcher_top(on):
    t = casing()
    # hazard ring around a round hatch
    for y in range(2, 14):
        for x in range(2, 14):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 3.2:
                t.set(x, y, P["recess"])
            elif d < 4.6:
                t.set(x, y, P["metal"])
            elif d < 5.9:
                t.set(x, y, P["hazard"] if (x + y) % 4 < 2 else P["recess2"])
    if on:
        glow = ACCENT["launcher"]
        for y in range(5, 11):
            for x in range(5, 11):
                d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                if d < 1.5:
                    t.set(x, y, rgb("#ffe9a8"))
                elif d < 2.4:
                    t.set(x, y, rgb("#ffd23f"))
                elif d < 3.2:
                    t.set(x, y, glow)
    return t


def launcher_front(on):
    t = casing(); screws(t)
    acc = ACCENT["launcher"]
    # status window with a charge bar
    t.recess(4, 3, 11, 5)
    bar = acc if on else mix(acc, 0.35)
    t.rect(5, 4, 10 if on else 6, 4, bar)
    # loading hatch with a rocket silhouette
    t.recess(5, 8, 10, 12, P["recess2"])
    for y, (x0, x1) in zip(range(8, 13), ((7, 8), (7, 8), (6, 9), (6, 9), (6, 9))):
        t.rect(x0, y, x1, y, P["metal2"] if y < 11 else P["metal"])
    if on:
        t.rect(7, 12, 8, 12, rgb("#ffd23f"))
    t.set(12, 11, acc if on else mix(acc, 0.35))
    return t


# ------------------------------------------------------------------ targeting array
def array_front(on):
    """Rack of three beacon cells, like a drive bay."""
    t = casing(); screws(t)
    acc = ACCENT["array"]
    for i, x in enumerate((3, 7, 11)):
        t.recess(x, 3, x + 1, 12, P["recess2"])
        t.rect(x, 4, x + 1, 9, P["metal2"])
        t.rect(x, 5, x + 1, 7, mix(acc, 0.9) if on else P["recess"])
        t.set(x, 11, acc if on else mix(acc, 0.3))
        t.set(x + 1, 11, P["recess"])
    return t


def array_top(on):
    t = casing()
    t.recess(3, 3, 12, 12)
    red = rgb("#ff4d5e")
    dim = mix(red, 0.45)
    for i in range(3, 13):
        t.set(i, 7, P["recess2"]); t.set(i, 8, P["recess2"])
        t.set(7, i, P["recess2"]); t.set(8, i, P["recess2"])
    ring = red if on else dim
    for y in range(3, 13):
        for x in range(3, 13):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 3.6 < d < 4.6:
                t.set(x, y, ring)
    t.rect(7, 7, 8, 8, red if on else dim)
    return t


# ------------------------------------------------------------------ receiver
def receiver_top(on):
    t = casing()
    acc = ACCENT["receiver"]
    for y in range(1, 15):
        for x in range(1, 15):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 1.6:
                t.set(x, y, acc if on else mix(acc, 0.35))
            elif d < 2.6:
                t.set(x, y, P["recess"])
            elif d < 5.0:
                t.set(x, y, P["metal2"] if (x - y) > 0 else P["base"])
            elif d < 6.0:
                t.set(x, y, P["metal"])
    if on:
        for x, y in ((7, 3), (12, 7), (8, 12), (3, 8)):
            t.set(x, y, mix(acc, 1.1))
    return t


def receiver_front(on):
    """Output port: 3x3 item slots and a downward arrow."""
    t = casing(); screws(t)
    acc = ACCENT["receiver"]
    t.recess(4, 3, 11, 10, P["recess2"])
    for gy in range(3):
        for gx in range(3):
            x, y = 5 + gx * 2 + gx // 1 * 0, 4 + gy * 2
            t.rect(4 + gx * 3, 3 + gy * 3, 5 + gx * 3, 4 + gy * 3, P["recess"])
    arrow = acc if on else mix(acc, 0.35)
    for i, w in enumerate((3, 2, 1)):
        t.rect(8 - w, 11 + i, 7 + w, 11 + i, arrow) if i < 2 else t.rect(7, 13, 8, 13, arrow)
    return t


# ------------------------------------------------------------------ terminal
def terminal_front():
    t = casing(); screws(t)
    acc = ACCENT["terminal"]
    t.recess(3, 3, 12, 10)
    for i, y in enumerate((4, 6, 8)):
        t.rect(4, y, 5, y, mix(rgb("#4fd8ff"), 0.9))
        t.rect(7, y, 7 + (4, 2, 3)[i], y, acc)
    t.rect(5, 12, 10, 12, P["shade"])
    t.set(12, 12, rgb("#5be37a"))
    return t


def terminal_top():
    t = casing(); screws(t)
    t.recess(4, 4, 11, 11, P["recess2"])
    t.rect(6, 6, 9, 9, mix(ACCENT["terminal"], 0.5))
    return t


def textures():
    """name -> 16x16 image, as written to textures/block/."""
    out = {"machine_bottom": bottom()}
    for name in ("launcher", "array", "receiver", "terminal"):
        out[f"{name}_side"] = side(ACCENT[name])
    for on in (False, True):
        s = "_on" if on else ""
        out["orbital_launcher_top" + s] = launcher_top(on)
        out["orbital_launcher_front" + s] = launcher_front(on)
        out["targeting_array_front" + s] = array_front(on)
        out["targeting_array_top" + s] = array_top(on)
        out["orbital_receiver_top" + s] = receiver_top(on)
        out["orbital_receiver_front" + s] = receiver_front(on)
    out["fleet_terminal_front"] = terminal_front()
    out["fleet_terminal_top"] = terminal_top()
    renamed = {}
    for k, v in out.items():
        k = {"launcher_side": "orbital_launcher_side", "array_side": "targeting_array_side",
             "receiver_side": "orbital_receiver_side", "terminal_side": "fleet_terminal_side"}.get(k, k)
        renamed[k] = v.img
    return renamed


def write_assets(block_dir):
    block_dir = Path(block_dir)
    block_dir.mkdir(parents=True, exist_ok=True)
    for name, img in textures().items():
        img.save(block_dir / f"{name}.png")


# ------------------------------------------------------------------ preview sheet
def iso(front, side_, top, scale=7):
    """Isometric cube render: front face on the left, side on the right, top above."""
    s = scale
    w = int(32 * s * 0.866) + 4
    img = Image.new("RGBA", (w, 32 * s + 4), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    cx = 16 * s * 0.866 + 2
    ex, ey = s * 0.866, s * 0.5

    def face(tex, origin, e1, e2, f):
        px = tex.load()
        for v in range(16):
            for u in range(16):
                o = (origin[0] + u * e1[0] + v * e2[0], origin[1] + u * e1[1] + v * e2[1])
                quad = [o, (o[0] + e1[0], o[1] + e1[1]), (o[0] + e1[0] + e2[0], o[1] + e1[1] + e2[1]),
                        (o[0] + e2[0], o[1] + e2[1])]
                d.polygon(quad, fill=mix(px[u, v], f))

    face(top, (2, 8 * s + 2), (ex, -ey), (ex, ey), 1.0)
    face(front, (2, 8 * s + 2), (ex, ey), (0, s), 0.86)
    face(side_, (cx, 16 * s + 2), (ex, -ey), (0, s), 0.72)
    return img


def sheet(root):
    tex = textures()
    blocks = [
        ("Orbital Launcher", "orbital_launcher", True),
        ("Targeting Array", "targeting_array", True),
        ("Orbital Receiver", "orbital_receiver", True),
        ("Fleet Terminal", "fleet_terminal", False),
    ]
    cols = []
    for label, key, has_on in blocks:
        states = [False, True] if has_on else [False]
        renders = []
        for on in states:
            s = "_on" if on else ""
            top = tex.get(f"{key}_top{s}", tex.get(f"{key}_top"))
            front = tex.get(f"{key}_front{s}", tex.get(f"{key}_front"))
            renders.append((("active" if on else "idle") if has_on else "", iso(front, tex[f"{key}_side"], top)))
        cols.append((label, key, renders))
    cell_w, cell_h = 240, 270
    W = sum(cell_w * len(r) for _, _, r in cols) + 40
    per_row = (W - 40) // 104
    H = cell_h + 60 + 104 * -(-len(tex) // per_row)
    img = Image.new("RGBA", (W, H), rgb("#1e2228"))
    d = ImageDraw.Draw(img)
    x = 20
    for label, key, renders in cols:
        d.text((x + 6, 10), label, fill=(240, 240, 240, 255))
        for state, r in renders:
            img.alpha_composite(r, (x + (cell_w - r.width) // 2, 34))
            d.text((x + 6, 34 + r.height + 4), state, fill=(170, 175, 185, 255))
            x += cell_w
    # flat faces at 6x
    x, y = 20, cell_h + 50
    for name in sorted(tex):
        if x + 100 > W:
            x, y = 20, y + 104
        img.alpha_composite(tex[name].resize((96, 96), Image.NEAREST), (x, y))
        x += 104
    out = Path(root) / "build/previews/sheet_blocks.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)
    return out


if __name__ == "__main__":
    print(sheet(sys.argv[1] if len(sys.argv) > 1 else "."))
