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
    """Holographic table front (the model uses rows 4-15): small scope screen and status LEDs."""
    t = casing(); screws(t)
    for x in range(16):
        t.set(x, 4, P["frame"]); t.set(x, 5, P["hi"])
    for x in range(16):
        for y in range(0, 4):
            t.set(x, y, P["base"])
    acc = ACCENT["array"]
    t.recess(3, 7, 12, 11)
    wave = (10, 9, 8, 8, 9, 10, 10, 9, 8, 9)
    for i, y in enumerate(wave):
        t.set(3 + i, y, acc if on else mix(acc, 0.35))
    for i, x in enumerate((4, 6, 8)):
        t.set(x, 13, (acc if on else mix(acc, 0.3)) if i < 2 else rgb("#5be37a") if on else P["dark"])
    return t


def array_side():
    """Side of the 12-high table: frame on row 4, vent strip."""
    t = casing(); screws(t)
    for x in range(16):
        for y in range(0, 4):
            t.set(x, y, P["base"])
        t.set(x, 4, P["frame"]); t.set(x, 5, P["hi"])
    t.recess(3, 8, 12, 10)
    for x in range(4, 12, 2):
        t.rect(x, 8, x, 10, P["recess2"])
    t.set(3, 13, ACCENT["array"]); t.set(4, 13, mix(ACCENT["array"], 0.6))
    return t


def array_top(on):
    """Hologram projector: dark lens in a recess, ringed by cyan emitters."""
    t = casing()
    t.recess(2, 2, 13, 13)
    acc = ACCENT["array"]
    for y in range(2, 14):
        for x in range(2, 14):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 4.2 < d < 5.3:
                t.set(x, y, acc if on else mix(acc, 0.4))
            elif d < 1.6:
                t.set(x, y, rgb("#bff4ff") if on else mix(acc, 0.5))
            elif d < 2.6:
                t.set(x, y, P["metal"])
    for x, y in ((7, 2), (13, 7), (8, 13), (2, 8)):
        t.set(x, y, acc if on else mix(acc, 0.5))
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


# ------------------------------------------------------------------ terminal (standing console, 1x2)
# Every texture is drawn at the pixels its model faces use (auto UVs: north u = 16-x, east/west u = 16-z with
# the west face mirrored, up u = x / v = z, south u = x; v = 16-y on the sides), so no frame is cut in half.
# Lower half: pedestal x1-15 y0-13 z2-16, desk x1-15 y13-16 z0-16. Upper half: panel x1-15 y0-16 z6-16,
# screen bezel x1-15 y0-15 z5-6.
def panel(t, u0, v0, u1, v1):
    """A casing panel exactly covering u0..u1, v0..v1 (inclusive): light top/left, dark bottom/right edges."""
    t.rect(u0, v0, u1, v1, P["base"])
    for u in range(u0, u1 + 1):
        t.set(u, v0, P["hi"]); t.set(u, v1, P["frame"])
    for v in range(v0, v1 + 1):
        t.set(u0, v, P["hi"]); t.set(u1, v, P["frame"])


def empty_tex():
    t = Tex()
    t.rect(0, 0, 15, 15, (0, 0, 0, 0))
    return t


def terminal_front():
    """North face of the lower half: desk lip (v0-2) and pedestal front (v3-15) with vents and the status strip."""
    t = empty_tex()
    acc = ACCENT["terminal"]
    panel(t, 1, 0, 14, 2)
    panel(t, 1, 3, 14, 15)
    for v in (5, 7, 9):
        t.rect(4, v, 11, v, P["recess2"])
    t.rect(3, 11, 12, 11, acc)
    t.set(3, 11, rgb("#5be37a"))
    t.rect(2, 14, 13, 14, P["dark"])
    return t


def terminal_side():
    """East/west faces of the lower half: desk lip (u0-15, v0-2) over the pedestal side (u0-13, v3-15)."""
    t = empty_tex()
    panel(t, 0, 0, 15, 2)
    panel(t, 0, 3, 13, 15)
    for v in (6, 8, 10):
        t.rect(5, v, 10, v, P["recess2"])
    t.rect(3, 13, 12, 13, ACCENT["terminal"])
    return t


def terminal_side_upper():
    """East/west faces of the upper half: screen panel (u0-9) and the screen bezel edge (u10, v1-15)."""
    t = empty_tex()
    panel(t, 0, 0, 9, 15)
    for v in (4, 6, 8):
        t.rect(4, v, 7, v, P["recess2"])
    t.rect(3, 12, 8, 12, ACCENT["terminal"])
    t.rect(10, 1, 10, 15, P["dark"])
    return t


def terminal_keyboard():
    """Top of the desk: keyboard on the free front strip (v0-4), plain casing under the screen panel."""
    t = empty_tex()
    acc = ACCENT["terminal"]
    panel(t, 1, 0, 14, 15)
    t.rect(2, 1, 13, 4, P["recess2"])
    for gy, v in enumerate((1, 3)):
        for gx, u in enumerate(range(3, 13, 2)):
            c = P["metal2"]
            if (gx, gy) == (0, 0):
                c = acc
            elif (gx, gy) == (4, 0):
                c = rgb("#5be37a")
            t.set(u, v, c)
    t.rect(5, 4, 10, 4, P["metal2"])
    return t


def terminal_screen():
    """North face of the upper half: bezel (u1-14, v1-15) around dark glass u2-12, v2-12 (the live display)."""
    t = empty_tex()
    panel(t, 1, 0, 14, 15)
    t.rect(2, 2, 12, 12, rgb("#0d1622"))
    for u in range(2, 13):
        t.set(u, 2, rgb("#08101a"))
    t.rect(13, 2, 13, 12, P["shade"])
    t.rect(5, 14, 10, 14, ACCENT["terminal"])
    return t


def terminal_back():
    """South face of the lower half (pedestal and desk share the plane z = 16)."""
    t = empty_tex()
    panel(t, 1, 0, 14, 15)
    for v in (4, 6, 8, 10):
        t.rect(4, v, 11, v, P["recess2"])
    for u, v in ((3, 2), (12, 2), (3, 13), (12, 13)):
        t.set(u, v, P["dark"])
    return t


def terminal_back_upper():
    t = empty_tex()
    panel(t, 1, 0, 14, 15)
    for v in (4, 6, 8):
        t.rect(4, v, 11, v, P["recess2"])
    t.rect(2, 12, 13, 12, ACCENT["terminal"])
    return t


def terminal_top():
    """Top of the upper half: bezel strip (v5) and screen panel top (v6-15)."""
    t = empty_tex()
    panel(t, 1, 5, 14, 15)
    t.rect(4, 10, 11, 11, P["shade"])
    return t


def textures():
    """name -> 16x16 image, as written to textures/block/."""
    out = {"machine_bottom": bottom()}
    for name in ("launcher", "receiver"):
        out[f"{name}_side"] = side(ACCENT[name])
    out["array_side"] = array_side()
    for on in (False, True):
        s = "_on" if on else ""
        out["orbital_launcher_top" + s] = launcher_top(on)
        out["orbital_launcher_front" + s] = launcher_front(on)
        out["targeting_array_front" + s] = array_front(on)
        out["targeting_array_top" + s] = array_top(on)
        out["orbital_receiver_top" + s] = receiver_top(on)
        out["orbital_receiver_front" + s] = receiver_front(on)
    out["fleet_terminal_front"] = terminal_front()
    out["fleet_terminal_side"] = terminal_side()
    out["fleet_terminal_side_upper"] = terminal_side_upper()
    out["fleet_terminal_top"] = terminal_top()
    out["fleet_terminal_keyboard"] = terminal_keyboard()
    out["fleet_terminal_screen"] = terminal_screen()
    out["fleet_terminal_back"] = terminal_back()
    out["fleet_terminal_back_upper"] = terminal_back_upper()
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
