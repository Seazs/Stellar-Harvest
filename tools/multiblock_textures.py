"""Textures of the multiblock parts (launch pad, service tower, capture dish, targeting relay), same style as
block_textures.py. gen_textures.py calls write_assets(block_dir).

Usage: python tools/multiblock_textures.py <project root>  -> build/previews/sheet_multiblock_blocks.png
"""
import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from block_textures import ACCENT, P, Tex, casing, mix, rgb, screws  # noqa: E402

# Service tower materials, tier 2..6 (iron, diamond, netherite, allthemodium, unobtainium).
TOWER = {"iron": rgb("#d8dde3"), "diamond": rgb("#4fe0d8"), "netherite": rgb("#6b5a5f"),
         "allthemodium": rgb("#f5b52e"), "unobtainium": rgb("#c06bff")}
YELLOW = rgb("#ffd23f")
BLUE = rgb("#6aa8ff")


def plate(hazard=False):
    t = casing()
    t.recess(4, 4, 11, 11, P["recess2"])
    for x in range(5, 11, 2):
        t.rect(x, 5, x, 10, P["recess"])
    if hazard:
        for i in range(16):
            for j in (0, 1):
                for x, y in ((i, j), (i, 15 - j), (j, i), (15 - j, i)):
                    t.set(x, y, P["hazard"] if ((i + j) // 2) % 2 == 0 else P["recess"])
    return t


def well(on):
    t = Tex()
    t.rect(0, 0, 15, 15, P["recess"])
    acc = ACCENT["launcher"]
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7.4:
                t.set(x, y, P["frame"])
            elif d > 6.3:
                t.set(x, y, P["hazard"] if int(math.degrees(math.atan2(y - 7.5, x - 7.5)) // 30) % 2 else P["recess2"])
            elif d > 5.3:
                t.set(x, y, acc if on else mix(acc, 0.45))
            elif d < 2.2:
                t.set(x, y, rgb("#ffe9a8") if on else P["recess2"])
    return t


def controller(accent, on):
    t = casing(); screws(t)
    t.recess(3, 3, 12, 9)
    for i, h in enumerate((2, 4, 3, 5, 4, 6)):
        t.rect(4 + i, 9 - h + 1, 4 + i, 8, accent if on else mix(accent, 0.35))
    t.set(11, 4, rgb("#5be37a") if on else P["dark"])
    for x in (4, 6, 8):
        t.rect(x, 12, x + 1, 12, P["dark"])
    t.rect(10, 12, 11, 12, accent if on else mix(accent, 0.35))
    return t


def port(kind):
    t = casing(); screws(t)
    t.recess(4, 4, 11, 11)
    if kind == "energy":
        for x, y in ((8, 5), (7, 6), (8, 6), (6, 7), (7, 7), (8, 7), (9, 7), (10, 7), (7, 8), (8, 8), (9, 8),
                     (8, 9), (7, 10)):
            t.set(x, y, YELLOW)
    else:
        t.rect(6, 6, 9, 9, BLUE)
        t.rect(7, 7, 8, 8, P["recess"])
    return t


def tower(col):
    t = Tex()
    t.rect(0, 0, 15, 15, P["recess"])
    for i in range(16):
        t.set(i, i, P["metal"]); t.set(15 - i, i, P["metal"])
    for i in range(16):
        for x, y in ((i, 0), (0, i), (i, 15), (15, i)):
            t.set(x, y, P["frame"])
        for x, y in ((i, 1), (1, i), (14, i), (i, 14)):
            t.set(x, y, col)
    for y in (5, 10):
        t.rect(2, y, 13, y, mix(col, 0.75))
    return t


def tower_cap_top():
    t = casing()
    t.recess(4, 4, 11, 11)
    acc = ACCENT["launcher"]
    for i in range(16):
        t.set(i, 3, acc); t.set(i, 12, acc)
    t.rect(6, 6, 9, 9, mix(acc, 0.6))
    return t


def tower_cap_side():
    t = casing(); screws(t)
    acc = ACCENT["launcher"]
    t.rect(1, 6, 14, 8, P["recess"])
    for x in range(2, 14, 3):
        t.rect(x, 7, x + 1, 7, acc)
    return t


def dish_panel():
    t = Tex()
    t.rect(0, 0, 15, 15, P["hi"])
    for i in range(16):
        t.set(i, 0, P["shade"]); t.set(0, i, P["shade"])
    for y in (5, 10):
        t.rect(1, y, 15, y, mix(P["hi"], 0.93))
    t.rect(7, 7, 8, 8, mix(ACCENT["receiver"], 0.8))
    return t


def dish_panel_side():
    t = casing()
    t.rect(1, 1, 14, 3, P["hi"])
    return t


def deluge_tank_side():
    # white tank shell with vertical seams and the blue water band, like the drawn water tower
    t = Tex()
    white, seam = rgb("#eceff2"), rgb("#c9ced6")
    t.rect(0, 0, 15, 15, white)
    for x in (0, 5, 10, 15):
        t.rect(x, 0, x, 15, seam)
    t.rect(0, 6, 15, 8, BLUE)
    t.rect(0, 0, 15, 0, P["frame"]); t.rect(0, 15, 15, 15, P["frame"])
    return t


def deluge_tank_top():
    t = casing()
    t.recess(3, 3, 12, 12, rgb("#2c5fa8"))
    t.rect(5, 5, 10, 10, BLUE)
    t.rect(7, 7, 8, 8, rgb("#d8ecff"))
    return t


def metal():
    t = Tex()
    t.rect(0, 0, 15, 15, P["metal"])
    for y in range(16):
        t.set(0, y, P["dark"]); t.set(15, y, P["dark"]); t.set(7, y, P["metal2"])
    return t


def focus():
    t = Tex()
    acc = ACCENT["receiver"]
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            t.set(x, y, rgb("#eaffef") if d < 3 else mix(acc, 1.15) if d < 6 else acc)
    return t


def relay_tip():
    t = Tex()
    t.rect(0, 0, 15, 15, ACCENT["array"])
    t.rect(4, 4, 11, 11, rgb("#d8f8ff"))
    return t


def machine_casing():
    t = casing(); screws(t)
    return t


def textures():
    out = {
        "launch_plate": plate(),
        "launch_plate_hazard": plate(True),
        "launch_well": well(False),
        "launch_well_on": well(True),
        "launch_pad_controller_front": controller(ACCENT["launcher"], False),
        "launch_pad_controller_front_on": controller(ACCENT["launcher"], True),
        "targeting_station_front": controller(ACCENT["array"], False),
        "targeting_station_front_on": controller(ACCENT["array"], True),
        "capture_dish_controller_front": controller(ACCENT["receiver"], False),
        "capture_dish_controller_front_on": controller(ACCENT["receiver"], True),
        "energy_port": port("energy"),
        "item_port": port("item"),
        "machine_casing": machine_casing(),
        "service_tower_cap_top": tower_cap_top(),
        "service_tower_cap_side": tower_cap_side(),
        "deluge_tank_side": deluge_tank_side(),
        "deluge_tank_top": deluge_tank_top(),
        "dish_panel": dish_panel(),
        "dish_panel_side": dish_panel_side(),
        "dish_mast": metal(),
        "dish_focus": focus(),
        "relay_tip": relay_tip(),
    }
    for name, col in TOWER.items():
        out[f"service_tower_{name}"] = tower(col)
    return {k: v.img for k, v in out.items()}


def write_assets(block_dir):
    block_dir = Path(block_dir)
    block_dir.mkdir(parents=True, exist_ok=True)
    for name, img in textures().items():
        img.save(block_dir / f"{name}.png")
    # plain white, tinted by vertex colors: the formed capture dish surface (drawn by its renderer)
    misc = block_dir.parent / "misc"
    misc.mkdir(exist_ok=True)
    Image.new("RGBA", (16, 16), (255, 255, 255, 255)).save(misc / "white.png")


def sheet(root):
    tex = textures()
    cols = 8
    rows = -(-len(tex) // cols)
    img = Image.new("RGBA", (cols * 110 + 10, rows * 130 + 10), rgb("#1e2228"))
    from PIL import ImageDraw
    d = ImageDraw.Draw(img)
    for i, (name, t) in enumerate(sorted(tex.items())):
        x, y = 10 + (i % cols) * 110, 10 + (i // cols) * 130
        img.alpha_composite(t.resize((96, 96), Image.NEAREST), (x, y))
        d.text((x, y + 100), name[:17], fill=(220, 220, 220, 255))
    out = Path(root) / "build/previews/sheet_multiblock_blocks.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)
    return out


if __name__ == "__main__":
    print(sheet(sys.argv[1] if len(sys.argv) > 1 else "."))
