"""Report sheets rendered from the mod's real assets (generated block models + textures), no game needed.

Usage: python tools/report_renders.py <project root>   -> build/previews/report/
- dish.png: capture dish as built (stepped blocks) and formed (the smooth paraboloid CaptureDishRenderer draws,
  same formula and colors);
- terminal.png: the standing console from its generated models, plus a mock of its live screen.
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).parent))
import iso_render as iso  # noqa: E402
from multiblock_concepts import (BG, MID, SMALL, SUB, TEXT, TITLE, BIG, bullets, label, new_sheet, panel,  # noqa: E402
                                 place, at, rgb)

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else ".")
TEX = ROOT / "src/main/resources/assets/stellarharvest/textures/block"
MODELS = ROOT / "src/generated/resources/assets/stellarharvest/models/block"


def tex(name):
    return Image.open(TEX / f"{name}.png").convert("RGBA")


def crop(img, a, b, n):
    """The n x n texel patch of a 16x16 texture at cell (a, b) of an (16/n)-grid."""
    return img.crop((a * n, b * n, a * n + n, b * n + n))


# ------------------------------------------------------------------ block models -> voxels
def face_uv(face, f, t, uv):
    """(u0, v0, u1, v1) and the world axes they follow, like Minecraft's automatic UVs."""
    auto = {
        "north": (16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]),
        "south": (f[0], 16 - t[1], t[0], 16 - f[1]),
        "east": (16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]),
        "west": (f[2], 16 - t[1], t[2], 16 - f[1]),
        "up": (f[0], f[2], t[0], t[2]),
    }[face]
    return uv or auto


def sample(face, f, t, uv, img, x, y, z):
    """Texel of `face` seen at voxel (x, y, z) (voxel centers, model pixels)."""
    u0, v0, u1, v1 = face_uv(face, f, t, uv)
    cx, cy, cz = x + 0.5, y + 0.5, z + 0.5

    def lerp(a0, a1, c0, c1, c):
        return a0 + (c - c0) / (c1 - c0) * (a1 - a0) if c1 != c0 else a0

    if face == "north":
        u, v = lerp(u0, u1, t[0], f[0], cx), lerp(v0, v1, t[1], f[1], cy)
    elif face == "south":
        u, v = lerp(u0, u1, f[0], t[0], cx), lerp(v0, v1, t[1], f[1], cy)
    elif face == "east":
        u, v = lerp(u0, u1, t[2], f[2], cz), lerp(v0, v1, t[1], f[1], cy)
    elif face == "west":
        u, v = lerp(u0, u1, f[2], t[2], cz), lerp(v0, v1, t[1], f[1], cy)
    else:
        u, v = lerp(u0, u1, f[0], t[0], cx), lerp(v0, v1, f[2], t[2], cz)
    w, h = img.size
    px = img.getpixel((min(w - 1, max(0, int(u * w / 16))), min(h - 1, max(0, int(v * h / 16)))))
    return px


def resolve(model, key):
    textures = model.get("textures", {})
    while key.startswith("#"):
        key = textures[key[1:]]
    return tex(key.split("/")[-1])


def voxelize(m, model_name, dy=0):
    """Adds a model (front = north) turned to face south, so the iso view shows its front (+z) and west side (+x)."""
    model = json.loads((MODELS / f"{model_name}.json").read_text())
    imgs = {}
    for e in model["elements"]:
        f, t = e["from"], e["to"]
        faces = e["faces"]
        for x in range(int(f[0]), int(math.ceil(t[0]))):
            for y in range(int(f[1]), int(math.ceil(t[1]))):
                for z in range(int(f[2]), int(math.ceil(t[2]))):
                    cols = {}
                    for view, face in (("top", "up"), ("left", "north"), ("right", "west")):
                        spec = faces.get(face)
                        if spec is None:
                            cols[view] = (0, 0, 0, 0)
                            continue
                        img = imgs.setdefault(spec["texture"], resolve(model, spec["texture"]))
                        cols[view] = sample(face, f, t, spec.get("uv"), img, x, y, z)
                    glow = None
                    if faces.get("north", {}).get("emissivity"):
                        glow = {"left": Image.new("RGBA", (1, 1), cols["left"])}
                    mat = iso.Material(*(Image.new("RGBA", (1, 1), cols[k]) for k in ("top", "left", "right")), glow)
                    m.put(15 - x, y + dy, 15 - z, mat)


# ------------------------------------------------------------------ capture dish
RES = 8
RADIUS, CENTER, EDGE, THICK = 2.5, 0.3, 2.1, 3 / 16
FOCAL = RADIUS * RADIUS / (4 * (EDGE - CENTER))
SURFACE, RING, RIM, METAL = rgb("#f2f4f7"), rgb("#d9dee5"), rgb("#7d8590"), rgb("#8a929e")
GREEN = rgb("#5be37a")


def block_mat(top, left, right, a, b, c):
    """Material of the res-8 cell at sub-position (a, b, c) of a block, cut from 16x16 textures."""
    n = 16 // RES
    return iso.Material(crop(top, a, RES - 1 - c, n), crop(left, a, RES - 1 - b, n), crop(right, RES - 1 - c, RES - 1 - b, n))


def put_block(m, bx, by, bz, top, left, right):
    for a in range(RES):
        for b in range(RES):
            for c in range(RES):
                if a in (0, RES - 1) or b in (0, RES - 1) or c in (0, RES - 1):
                    m.put(bx * RES + a, by * RES + b, bz * RES + c, block_mat(top, left, right, a, b, c))


def socle(m):
    casing, bottom = tex("machine_casing"), tex("machine_bottom")
    ctrl = tex("capture_dish_controller_front_on")
    item, energy = tex("item_port"), tex("energy_port")
    for y in range(2):
        for x in range(1, 4):
            for z in range(1, 4):
                left = ctrl if (x, y, z) == (2, 1, 3) else item if (x, y, z) == (2, 0, 3) else casing
                right = energy if (x, y, z) == (3, 0, 2) else item if (x, y, z) == (3, 1, 2) else casing
                put_block(m, x, y, z, casing, left, right)


def dish_built():
    m = iso.Model(RES)
    socle(m)
    panel_top, panel_side = tex("dish_panel"), tex("dish_panel_side")
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            ring = max(abs(dx), abs(dz))
            put_block(m, 2 + dx, 2 + ring, 2 + dz, panel_top, panel_side, panel_side)
    mast = tex("dish_mast")
    for y in (3, 4):
        for a in range(3, 5):
            for c in range(3, 5):
                for b in range(RES):
                    m.put(2 * RES + a, y * RES + b, 2 * RES + c, block_mat(mast, mast, mast, a, b, c))
    focus = tex("dish_focus")
    lit = iso.Material(focus, focus, focus, {k: focus for k in ("top", "left", "right")})
    m.put(2 * RES + 3, 5 * RES + 3, 2 * RES + 3, lit)
    for a in range(RES):
        for b in range(RES):
            for c in range(RES):
                cm = crop(focus, a, b, 2)
                m.put(2 * RES + a, 5 * RES + b, 2 * RES + c, iso.Material(cm, cm, cm, {k: cm for k in ("top", "left", "right")}))
    return m


def dish_formed():
    m = iso.Model(RES)
    socle(m)
    c = 2.5 * RES
    n = int(2 * RADIUS * RES)
    for i in range(n):
        for j in range(n):
            x, z = -RADIUS + (i + 0.5) / RES, -RADIUS + (j + 0.5) / RES
            r = math.hypot(x, z)
            if r > RADIUS:
                continue
            top = 2 + CENTER + r * r / (4 * FOCAL)
            col = RIM if r > RADIUS - 0.16 else RING if (r % 0.625) < 0.1 and r > 0.3 else SURFACE
            for y in range(int((top - THICK) * RES), int(top * RES)):
                m.put(int(c - n / 2) + i, y, int(c - n / 2) + j, iso.solid(col))
    metal = iso.solid(METAL)
    for y in range(int((2 + CENTER) * RES), int((2 + 3.2) * RES)):
        for a in (19, 20):
            for b in (19, 20):
                m.put(a, y, b, metal)
    lit = iso.Material(*(Image.new("RGBA", (1, 1), GREEN),) * 3, {k: Image.new("RGBA", (1, 1), GREEN) for k in ("top", "left", "right")})
    fy = int((2 + 3.5) * RES)
    for x in range(int(c) - 2, int(c) + 2):
        for y in range(fy - 2, fy + 2):
            for z in range(int(c) - 2, int(c) + 2):
                if math.dist((x + 0.5, y + 0.5, z + 0.5), (c, fy, c)) <= 1.9:
                    m.put(x, y, z, lit)
    return m


def sheet_dish(out):
    W, H = 1500, 860
    img, d = new_sheet(W, H, "Parabole de capture : rendu formé « radiotélescope » (implémenté)",
                       "Rendus faits à partir des textures réelles du mod ; la parabole suit les mêmes dimensions que "
                       "CaptureDishRenderer (version voxel)")
    A, B = (30, 730), (760, 1470)
    panel(d, A[0], 100, 700, 740, "1. Telle que construite")
    panel(d, B[0], 100, 710, 740, "2. Une fois formée")
    r1 = iso.render(dish_built(), 50)
    p1 = place(img, r1, 380, 650)
    label(d, "Panneaux en gradins", at(p1, r1, 0.5, 4.9, 0.5), "L", 170, A)
    label(d, "Foyer", at(p1, r1, 2.5, 5.6, 2.5), "R", 170, A)
    label(d, "Contrôleur", at(p1, r1, 2.5, 1.5, 4), "L", 600, A)
    r2 = iso.render(dish_option(30, False), 38)
    p2 = place(img, r2, 1115, 650)
    label(d, "Réflecteur Ø 6,5 incliné à 30°", at(p2, r2, 1.0, 5.6, 2.0), "L", 170, B)
    label(d, "Foyer lumineux", at(p2, r2, 2.5, 6.6, 4.1), "R", 150, B)
    label(d, "Bandeau à panneaux", at(p2, r2, 4.6, 3.9, 5.2), "R", 560, B)
    bullets(d, 50, 680, ["Les blocs posés restent là (collisions, casse) : seul leur rendu change.",
                         "Casser un bloc défait la structure : les blocs réapparaissent en moins de 1 s."], width=660)
    bullets(d, 780, 680, ["Les panneaux, le mât et le foyer deviennent invisibles ; le contrôleur dessine la "
                          "parabole sur sa fourche et le foyer qui pulse.",
                          "Éclairée comme le monde (lumière prise au-dessus du foyer)."], width=670)
    img.save(out / "dish.png")


# ------------------------------------------------------------------ terminal
def screen_mock(w=264, h=264):
    """What FleetTerminalRenderer draws on the glass (88 px drawn at 3x), from its layout constants."""
    s = 3
    img = Image.new("RGBA", (w, h), rgb("#0d1622"))
    d = ImageDraw.Draw(img)
    d.text((4 * s, 3 * s), "FLOTTE", font=BIG, fill=rgb("#6aa8ff"))
    d.rectangle(((88 - 10) * s, 4 * s, (88 - 5) * s, 9 * s), fill=GREEN)
    d.text((4 * s, 14 * s), "12,4/s", font=TITLE, fill=rgb("#e8f2ff"))
    d.text((4 * s, 31 * s), "1,2k drones en orbite", font=SMALL, fill=rgb("#8fa3bc"))
    hist = [3, 4, 4, 5, 6, 6, 7, 8, 8, 9, 10, 10, 11, 12, 12, 12.4]
    bottom, height, bar = (88 - 4) * s, 30 * s, (80 // 16) * s
    d.rectangle((4 * s, bottom, 84 * s, bottom + s), fill=rgb("#2a3a50"))
    for i, v in enumerate(hist):
        hh = max(s, round(v / 12.4 * height))
        x = 4 * s + i * bar
        d.rectangle((x, bottom - hh, x + bar - s, bottom), fill=GREEN if i == 15 else rgb("#6aa8ff"))
    return img


def alert_mock(w=264, h=264):
    s = 3
    img = Image.new("RGBA", (w, h), rgb("#0d1622"))
    d = ImageDraw.Draw(img)
    d.text((4 * s, 3 * s), "FLOTTE", font=BIG, fill=rgb("#6aa8ff"))
    d.rectangle(((88 - 10) * s, 4 * s, (88 - 5) * s, 9 * s), fill=rgb("#ff5a5a"))
    d.text((4 * s, 30 * s), "AUCUN RECEVEUR", font=BIG, fill=rgb("#ff5a5a"))
    d.rectangle((4 * s, (84) * s, 84 * s, 85 * s), fill=rgb("#2a3a50"))
    return img


def sheet_terminal(out):
    W, H = 1500, 860
    img, d = new_sheet(W, H, "Terminal de flotte : console debout (option A), retravaillée",
                       "Rendu fait à partir des modèles et textures générés par le mod ; écran : maquette de ce que "
                       "dessine le rendu en jeu")
    A, B = (30, 730), (760, 1470)
    panel(d, A[0], 100, 700, 740, "Modèle (2 blocs)")
    panel(d, B[0], 100, 710, 740, "Écran en jeu")
    m = iso.Model(16)
    voxelize(m, "fleet_terminal_lower")
    voxelize(m, "fleet_terminal_upper", 16)
    r = iso.render(m, 200)
    p = place(img, r, 380, 800)
    label(d, "Écran (rendu vivant)", at(p, r, 0.5, 1.6, 0.7), "L", 200, A)
    label(d, "Plateau clavier", at(p, r, 0.5, 1.0, 0.9), "L", 430, A)
    label(d, "Socle, bande d'état", at(p, r, 0.5, 0.35, 0.87), "L", 560, A)
    label(d, "Panneau écran (côté)", at(p, r, 0.94, 1.5, 0.35), "R", 330, A)
    img.alpha_composite(screen_mock(), (800, 180))
    img.alpha_composite(alert_mock(), (1140, 180))
    d.text((800, 455), "Fonctionnement normal", font=MID, fill=SUB)
    d.text((1140, 455), "Aucun receveur actif (clignote)", font=MID, fill=SUB)
    bullets(d, 780, 510, ["Un seul volume plein en bas (socle + plateau) : plus de renfoncement entre les deux moitiés.",
                          "Chaque texture est dessinée aux pixels exacts de sa face : plus de cadre coupé sur les côtés.",
                          "Écran : débit total, drones en orbite, courbe des 16 dernières mesures (toutes les 5 s).",
                          "Visible jusqu'à 24 blocs."], width=670)
    img.save(out / "terminal.png")


# ------------------------------------------------------------------ launch animation
IGNITION, FLIGHT, CEILING = 14, 46, 42


def altitude(t):
    """Same curve as LaunchRenderer.altitude (launch pad scale)."""
    if t < IGNITION:
        return (t / IGNITION - 1) * 0.9
    f = (t - IGNITION) / FLIGHT
    return f * f * CEILING


def pad_model(res):
    m = iso.Model(res)
    global RES
    old, RES = RES, res
    plate, hazard, casing = tex("launch_plate"), tex("launch_plate_hazard"), tex("machine_casing")
    well = tex("launch_well_on")
    ctrl = tex("launch_pad_controller_front_on")
    tower, cap_top, cap_side = tex("service_tower_copper"), tex("service_tower_cap_top"), tex("service_tower_cap_side")
    for x in range(5):
        for z in range(5):
            edge = x in (0, 4) or z in (0, 4)
            top = well if (x, z) == (2, 2) else hazard if edge else plate
            left = ctrl if (x, z) == (2, 4) else casing
            put_block(m, x, 0, z, top, left, casing)
    for y in range(1, 4):
        put_block(m, 0, y, 0, tower, tower, tower)
    put_block(m, 0, 4, 0, cap_top, cap_side, cap_side)
    RES = old
    return m


def add_capsule(m, res, t):
    """Capsule (octagonal rocket) at its height for time t, flame below, smoke ring during ignition."""
    base = 1 + altitude(t)
    cx = cz = 2.5
    body, band, dark, window = SURFACE, rgb("#ff8a2e"), rgb("#6b7280"), rgb("#4fd8ff")
    for yi in range(int((base - 0.2) * res), int((base + 0.82) * res) + 1):
        y = (yi + 0.5) / res - base
        if y < 0 or y > 0.82 or yi < res:  # stays hidden inside the well below the pad's top
            continue
        r = 0.10 if y < 0.06 else 0.17 if y < 0.55 else 0.17 * (0.82 - y) / 0.27
        col = dark if y < 0.06 else band if 0.40 <= y < 0.47 else window if 0.30 <= y < 0.36 else body
        for xi in range(int((cx - 0.35) * res), int((cx + 0.35) * res) + 1):
            for zi in range(int((cz - 0.35) * res), int((cz + 0.35) * res) + 1):
                dx, dz = (xi + 0.5) / res - cx, (zi + 0.5) / res - cz
                d = math.hypot(dx, dz)
                if d <= r:
                    m.put(xi, yi, zi, iso.solid(col))
                elif y < 0.28 and d <= 0.30 and (abs(dx) < 0.03 or abs(dz) < 0.03) and y < 0.28 - (d - 0.15) * 1.2:
                    m.put(xi, yi, zi, iso.solid(dark))
    flame_len = (0.35 + 0.4 * t / IGNITION) if t < IGNITION else 1.1
    for k in range(int(flame_len * res)):
        yi = int((base) * res) - 1 - k
        if yi < res:
            break
        f = k / (flame_len * res)
        col = (255, int(230 - 140 * f), 40, 255)
        lit = iso.Material(*(Image.new("RGBA", (1, 1), col),) * 3, {q: Image.new("RGBA", (1, 1), col) for q in ("top", "left", "right")})
        rr = max(1, int(0.09 * (1 - 0.7 * f) * res))
        for xi in range(int(cx * res) - rr, int(cx * res) + rr):
            for zi in range(int(cz * res) - rr, int(cz * res) + rr):
                m.put(xi, yi, zi, lit)
    if t < IGNITION + 4:
        import random
        rnd = random.Random(int(t))
        spread = 0.4 + 1.6 * min(1, t / (IGNITION + 4))
        smoke = iso.solid(rgb("#c9ced6"))
        for _ in range(28):
            a = rnd.random() * math.tau
            d = spread * (0.6 + 0.4 * rnd.random())
            x, z = cx + math.cos(a) * d, cz + math.sin(a) * d
            y = 1.05 + rnd.random() * 0.35
            s = int(0.18 * res)
            for q in range(s):
                for w in range(s):
                    for e in range(s):
                        m.put(int(x * res) + q, int(y * res) + e, int(z * res) + w, smoke)


def sheet_launch(out):
    frames = [(4, "Allumage : la capsule sort du puits"), (10, "Anneau de fumée sur le pas de tir"),
              (18, "Décollage"), (26, "Accélération, traînée de flammes")]
    W, H = 1700, 760
    img, d = new_sheet(W, H, "Animation de lancement (implémentée)",
                       "Jouée à chaque lancement (au plus une fois toutes les 2 s) ; images tirées de la même "
                       "courbe que LaunchRenderer, sur le pas de tir")
    res = 16
    for i, (t, caption) in enumerate(frames):
        x0 = 30 + i * 418
        panel(d, x0, 100, 400, 620, f"t = {t / 20:.1f} s")
        m = pad_model(res)
        add_capsule(m, res, t)
        r = iso.render(m, 50)
        place(img, r, x0 + 200, 600)
        d.text((x0 + 18, 640), caption, font=MID, fill=TEXT)
    d.text((30, 730), "Le lanceur en un bloc joue la même animation avec une capsule plus petite qui part de son "
                      "dessus. Le son : un souffle grave au départ (plus de feux d'artifice).", font=SMALL, fill=SUB)
    img.save(out / "launch.png")


# ------------------------------------------------------------------ capture dish: radio-telescope proposals
from PIL import ImageOps  # noqa: E402

D_R, D_F, D_THICK, D_BAND, D_HUB = 3.25, 2.5, 0.19, 0.6, 0.95
D_SURF, D_SEAM, D_BANDC, D_BANDL = rgb("#b9c5d3"), rgb("#a3b0c0"), rgb("#e3e7ec"), rgb("#7d8590")
D_BACK, D_CABIN, D_STRUT, D_MOUNT = rgb("#cdd3db"), rgb("#eceff2"), rgb("#e6e9ed"), rgb("#9aa2ad")


def _h(r):
    return r * r / (4 * D_F)


def _seg_dist(p, a, b):
    ab = [b[i] - a[i] for i in range(3)]
    ap = [p[i] - a[i] for i in range(3)]
    t = max(0.0, min(1.0, sum(ab[i] * ap[i] for i in range(3)) / sum(c * c for c in ab)))
    return math.dist(p, [a[i] + ab[i] * t for i in range(3)])


def dish_local(x, y, z):
    """Material color of the dish (local frame: vertex at the origin, axis +y) at (x, y, z), or None."""
    r = math.hypot(x, z)
    if r <= D_R + 0.02:
        hr = _h(min(r, D_R))
        band_top, band_bot = _h(D_R), _h(D_R) - D_BAND
        if r >= D_R - 0.14 and band_bot <= y <= band_top + 0.03:
            # paneled rim band, zigzag seams
            s = (math.atan2(z, x) / math.tau * 16) % 1
            k = int((math.atan2(z, x) / math.tau * 16) % 16)
            v = (y - band_bot) / D_BAND
            target = v if k % 2 == 0 else 1 - v
            return D_BANDL if s < 0.07 or abs(s - target) < 0.09 or y > band_top - 0.04 else D_BANDC
        if hr - D_THICK <= y <= hr:
            return D_SEAM if (r % 0.8) < 0.1 and r > 0.5 else D_SURF
        low = -0.5 if r <= D_HUB else -0.5 + (r - D_HUB) / (D_R - D_HUB) * (band_bot + 0.5)
        if low <= y < hr - D_THICK:
            return D_BACK
    if r <= D_HUB and -1.1 <= y < -0.5:
        return D_BANDL if abs(y + 0.8) < 0.05 else D_CABIN
    # quadrupod and subreflector housing
    if r <= 0.32 and D_F + 0.02 <= y <= D_F + 0.4:
        return D_CABIN
    rs = D_R * 0.8
    for k in range(4):
        a = math.radians(45 + 90 * k)
        if _seg_dist((x, y, z), (math.cos(a) * rs, _h(rs), math.sin(a) * rs), (0, D_F + 0.1, 0)) <= 0.085:
            return D_STRUT
    return None


def dish_option(tilt_deg, under):
    """Radio-telescope dish over the 3x3 base. tilt 0: pointing up on a short pedestal; else tilted toward +z on a
    yoke. under: rendered from below (model flipped, then the image flipped back)."""
    cells = {}
    casing = tex("machine_casing")
    top = tex("machine_bottom") if under else casing
    ctrl, item, energy = tex("capture_dish_controller_front_on"), tex("item_port"), tex("energy_port")
    mm = iso.Model(RES)
    for y in range(2):
        for x in range(1, 4):
            for zz in range(1, 4):
                left = ctrl if (x, y, zz) == (2, 1, 3) else item if (x, y, zz) == (2, 0, 3) else casing
                right = energy if (x, y, zz) == (3, 0, 2) else item if (x, y, zz) == (3, 1, 2) else casing
                put_block(mm, x, y, zz, top, left, right)
    cells.update(mm.cells)
    t = math.radians(tilt_deg)
    ct, st = math.cos(t), math.sin(t)
    if tilt_deg == 0:
        pivot, vertex = (2.5, 3.6, 2.5), 0.0
    else:
        pivot, vertex = (2.5, 4.0, 2.5), 0.8
    mats = {}

    def mat(col, glow=False):
        key = (col, glow)
        if key not in mats:
            img = Image.new("RGBA", (1, 1), col)
            mats[key] = iso.Material(img, img, img, {q: img for q in ("top", "left", "right")} if glow else None)
        return mats[key]

    focus_local = (0, D_F - 0.2, 0)
    for xi in range(-2 * RES, 7 * RES):
        for yi in range(2 * RES, int(7.6 * RES)):
            for zi in range(-2 * RES, 8 * RES):
                wx, wy, wz = (xi + 0.5) / RES, (yi + 0.5) / RES, (zi + 0.5) / RES
                dx, dy, dz = wx - pivot[0], wy - pivot[1], wz - pivot[2]
                ly, lz = dy * ct + dz * st, -dy * st + dz * ct
                lx, ly = dx, ly - vertex
                col = None
                if math.dist((lx, ly, lz), focus_local) <= 0.24:
                    cells[(xi, yi, zi)] = mat(GREEN, True)
                    continue
                col = dish_local(lx, ly, lz)
                if col is None:
                    rr = math.hypot(dx, dz)
                    if tilt_deg == 0:
                        if wy < 2.14 and rr <= 1.3:
                            col = D_MOUNT
                        elif wy < 2.6 and rr <= 0.7:
                            col = D_BANDL
                    else:
                        if wy < 2.16 and rr <= 1.3:
                            col = D_MOUNT
                        elif wy < 2.8 and rr <= 0.7:
                            col = D_BANDL
                        elif 2.7 <= wy < 3.0 and abs(dx) <= 1.35 and abs(dz) <= 0.4:
                            col = D_MOUNT
                        elif 2.7 <= wy < 4.3 and 1.05 <= abs(dx) <= 1.35 and abs(dz) <= 0.4:
                            col = D_MOUNT
                        elif abs(dy) <= 0.18 and math.hypot(dy, dz) <= 0.18 and 0.9 <= abs(dx) <= 1.45:
                            col = D_BANDL  # elevation axle
                if col is not None:
                    cells[(xi, yi, zi)] = mat(col)
    m = iso.Model(RES)
    if not under:
        m.cells = cells
        return m
    ym = max(c[1] for c in cells)
    flipped = {}
    for (x, y, z), mt in cells.items():
        key = id(mt)
        if key not in flipped:
            dark = Image.eval(mt.faces["top"], lambda v: int(v * 0.62)).convert("RGBA")
            dark.putalpha(mt.faces["top"].getchannel("A"))
            glow = {q: ImageOps.flip(g) for q, g in mt.glow.items()} or None
            if glow:
                dark = mt.faces["top"]
            flipped[key] = iso.Material(dark, ImageOps.flip(mt.faces["left"]), ImageOps.flip(mt.faces["right"]), glow)
        m.cells[(x, ym - y, z)] = flipped[key]
    return m


def render_under(model, px):
    r = iso.render(model, px)
    r.image = ImageOps.flip(r.image)
    r.glow = ImageOps.flip(r.glow)
    return r


def sheet_dish_options(out):
    W, H = 1600, 1640
    img, d = new_sheet(W, H, "Parabole de capture : pistes « radiotélescope » (proposition)",
                       "Même structure de blocs (socle 3×3, 25 panneaux, mât, foyer) ; seul le rendu une fois formée change. "
                       "Ø 6,5 blocs au lieu de 5, plus plate, avec support et dos plein")
    cols = [(30, "A. Pointée vers le ciel, sur pivot", 0), (810, "B. Inclinée à 30°, sur fourche (comme la photo)", 30)]
    for x0, title, tilt in cols:
        panel(d, x0, 100, 760, 720, title)
        r = iso.render(dish_option(tilt, False), 56)
        place(img, r, x0 + 380, 805)
        d.text((x0 + 18, 140), "Vue de dessus", font=MID, fill=SUB)
        panel(d, x0, 840, 760, 680, "")
        # tilted dish: seen from behind, where its back, cabin and yoke show
        r2 = render_under(dish_option(-tilt, True), 56)
        pos = (int(x0 + 380 - r2.image.width / 2), 880)
        iso.paste(img, r2, pos)
        d.text((x0 + 18, 854), "Vue de dessous (contre-plongée)" + (", depuis l'arrière" if tilt else ""), font=MID, fill=SUB)
    bullets(d, 50, 1540, ["Dos de la parabole plein (cône + bandeau à panneaux et coutures en zigzag) : plus rien ne « vole ».",
                          "Pivot court : la parabole repose sur une cabine ronde posée sur le socle.",
                          "Quadripode : 4 bras vers le boîtier du foyer ; le foyer vert reste lumineux."], width=740)
    bullets(d, 830, 1540, ["Fourche : plateau tournant, pied et deux bras qui tiennent l'axe d'élévation.",
                           "Option : quand la parabole capte, elle tourne lentement sur elle-même (suivi du ciel).",
                           "Déborde du socle d'un côté : choisir le sens (vers l'arrière du contrôleur par défaut)."], width=740)
    img.save(out / "dish_options.png")


# ------------------------------------------------------------------ launch pad: more impressive proposals
def _line(m, a, b, mat, thick=1):
    """Voxel line from a to b (block coordinates), thick x thick cells."""
    n = int(max(abs(b[i] - a[i]) for i in range(3)) * RES * 1.5) + 1
    for k in range(n + 1):
        f = k / n
        x, y, z = (int((a[i] + (b[i] - a[i]) * f) * RES) for i in range(3))
        for dx in range(thick):
            for dy in range(thick):
                for dz in range(thick):
                    m.put(x + dx, y + dy, z + dz, mat)


def _pad(m, n, ox=0, oz=0, ctrl_side=True):
    plate, hazard, well = tex("launch_plate"), tex("launch_plate_hazard"), tex("launch_well_on")
    casing, ctrl = tex("machine_casing"), tex("launch_pad_controller_front_on")
    c = n // 2
    for x in range(n):
        for z in range(n):
            edge = x in (0, n - 1) or z in (0, n - 1)
            top = well if (x, z) == (c, c) else hazard if edge else plate
            left = ctrl if ctrl_side and (x, z) == (c, n - 1) else casing
            put_block(m, ox + x, 0, oz + z, top, left, casing)


def _tower(m, x, z, floors, w=1, rod=True):
    seg, cap_top, cap_side = tex("service_tower_allthemodium"), tex("service_tower_cap_top"), tex("service_tower_cap_side")
    for y in range(1, floors + 1):
        for dx in range(w):
            for dz in range(w):
                put_block(m, x + dx, y, z + dz, seg, seg, seg)
    for dx in range(w):
        for dz in range(w):
            put_block(m, x + dx, floors + 1, z + dz, cap_top, cap_side, cap_side)
    if rod:
        metal = iso.solid(rgb("#c9ced6"))
        cx, cz = x + w / 2, z + w / 2
        _line(m, (cx - 0.06, floors + 2, cz - 0.06), (cx - 0.06, floors + 3.6, cz - 0.06), metal, 1)


def _rocket(m, cx, cy, cz, height=2.6, r=0.32):
    body, band, dark, window = iso.solid(SURFACE), iso.solid(rgb("#ff8a2e")), iso.solid(rgb("#6b7280")), iso.solid(rgb("#4fd8ff"))
    for yi in range(int(cy * RES), int((cy + height) * RES)):
        y = (yi + 0.5) / RES - cy
        rr = r if y < height * 0.72 else r * (height - y) / (height * 0.28)
        mat = dark if y < 0.12 else band if 0.62 * height < y < 0.68 * height else window if 0.5 * height < y < 0.54 * height else body
        for xi in range(int((cx - 0.8) * RES), int((cx + 0.8) * RES)):
            for zi in range(int((cz - 0.8) * RES), int((cz + 0.8) * RES)):
                dx, dz = (xi + 0.5) / RES - cx, (zi + 0.5) / RES - cz
                d = math.hypot(dx, dz)
                if d <= rr:
                    m.put(xi, yi, zi, mat)
                elif y < 0.5 and d <= r + 0.28 and (abs(dx) < 0.07 or abs(dz) < 0.07) and y < 0.5 - (d - r) * 1.4:
                    m.put(xi, yi, zi, dark)


def _arm(m, x0, z0, x1, z1, y, mat):
    """Truss bridge at height y from (x0, z0) to (x1, z1): two chords and diagonals."""
    for h in (0, 0.5):
        _line(m, (x0, y + h, z0), (x1, y + h, z1), mat, 2)
    n = int(math.hypot(x1 - x0, z1 - z0) / 0.5)
    for k in range(n):
        a, b = k / n, (k + 1) / n
        p = (x0 + (x1 - x0) * a, z0 + (z1 - z0) * a)
        q = (x0 + (x1 - x0) * b, z0 + (z1 - z0) * b)
        lo, hi = (y, y + 0.5) if k % 2 == 0 else (y + 0.5, y)
        _line(m, (p[0], lo, p[1]), (q[0], hi, q[1]), mat, 2)


def launchpad_a():
    """Umbilical tower: 2x2 tower beside the pad, truss arm to the rocket waiting on the well."""
    m = iso.Model(RES)
    _pad(m, 5, 0, 0)
    # behind the pad (low z is away from the camera), arms coming toward the rocket
    _tower(m, 1, -2, 6, w=2)
    _arm(m, 2.0, 0.0, 2.0, 2.0, 4.4, iso.solid(rgb("#c9ced6")))
    _arm(m, 2.0, 0.0, 2.0, 2.0, 2.6, iso.solid(rgb("#c9ced6")))
    _rocket(m, 2.5, 1.0, 2.5, height=4.2, r=0.42)
    return m


def launchpad_b():
    """Four lightning pylons on the corners, wires between their tops, flame trench around the well."""
    m = iso.Model(RES)
    _pad(m, 5, 0, 0)
    for x, z in ((0, 0), (4, 0), (0, 4), (4, 4)):
        _tower(m, x, z, 5)
    wire = iso.solid(rgb("#4b5563"))
    tops = [(0.5, 8.4, 0.5), (4.5, 8.4, 0.5), (4.5, 8.4, 4.5), (0.5, 8.4, 4.5)]
    for i in range(4):
        a, b = tops[i], tops[(i + 1) % 4]
        for k in range(40):
            f0, f1 = k / 40, (k + 1) / 40
            sag = lambda f: -1.2 * 4 * f * (1 - f)
            p = [a[j] + (b[j] - a[j]) * f0 for j in range(3)]
            q = [a[j] + (b[j] - a[j]) * f1 for j in range(3)]
            p[1] += sag(f0)
            q[1] += sag(f1)
            _line(m, p, q, wire)
    rim = iso.solid(rgb("#6b7280"))
    for k in range(64):
        a = k / 64 * math.tau
        x, z = 2.5 + math.cos(a) * 1.05, 2.5 + math.sin(a) * 1.05
        for h in range(3):
            m.put(int(x * RES), RES + h, int(z * RES), rim)
    _rocket(m, 2.5, 1.0, 2.5, height=3.2, r=0.36)
    return m


def launchpad_c():
    """Launch complex: 7x7 pad, raised 3x3 launch mount, 2x2 umbilical tower with arm, two pylons."""
    m = iso.Model(RES)
    _pad(m, 7, 0, 0)
    casing, hazard, well = tex("machine_casing"), tex("launch_plate_hazard"), tex("launch_well_on")
    for x in range(2, 5):
        for z in range(2, 5):
            put_block(m, x, 1, z, well if (x, z) == (3, 3) else hazard, casing, casing)
    _tower(m, 0, 0, 7, w=2)
    _arm(m, 2.0, 2.0, 3.05, 3.05, 5.2, iso.solid(rgb("#c9ced6")))
    _arm(m, 2.0, 2.0, 3.05, 3.05, 3.4, iso.solid(rgb("#c9ced6")))
    _tower(m, 6, 0, 5)
    _tower(m, 0, 6, 5)
    _rocket(m, 3.5, 2.0, 3.5, height=4.8, r=0.46)
    return m


def sheet_launchpad_options(out):
    W, H = 1860, 1060
    img, d = new_sheet(W, H, "Pas de tir : pistes plus impressionnantes (proposition)",
                       "Rendus avec les vraies textures (tour de tier 4) ; la fusée, les bras et les câbles "
                       "seraient dessinés une fois le multibloc formé")
    opts = [("A. Tour ombilicale", launchpad_a(), [
                "Tour 2×2 à côté du pas de tir (4 segments par étage), même règle de tier/étages qu'aujourd'hui.",
                "Une fois formé : deux bras en treillis vont de la tour à la fusée.",
                "La fusée (4 blocs) monte du puits, attend contre les bras, puis décolle."]),
            ("B. Quatre pylônes", launchpad_b(), [
                "Un pylône (tour 1×1 + paratonnerre) sur chaque coin, comme les vrais pas de tir.",
                "Une fois formé : câbles tendus entre les sommets, anneau de déflecteur autour du puits.",
                "Tier = le pylône le plus faible : il faut monter les 4."]),
            ("C. Complexe de lancement", launchpad_c(), [
                "Pas de tir 7×7 avec une table de lancement 3×3 surélevée (puits au centre).",
                "Tour ombilicale 2×2 avec bras + deux pylônes d'angle.",
                "Le plus impressionnant, mais le plus gros chantier."])]
    for i, (title, model, lines) in enumerate(opts):
        x0 = 30 + i * 610
        panel(d, x0, 100, 590, 940, title)
        r = iso.render(model, 34)
        place(img, r, x0 + 295, 780)
        bullets(d, x0 + 20, 810, lines, width=560)
    img.save(out / "launchpad_options.png")


# ------------------------------------------------------------------ 7x7 launch complex: variants of option C
def _cyl(m, cx, cz, r, y0, y1, colfn):
    """Vertical cylinder; colfn(y, angle) -> material or None."""
    for yi in range(int(y0 * RES), int(y1 * RES)):
        y = (yi + 0.5) / RES
        for xi in range(int((cx - r - 0.2) * RES), int((cx + r + 0.2) * RES) + 1):
            for zi in range(int((cz - r - 0.2) * RES), int((cz + r + 0.2) * RES) + 1):
                dx, dz = (xi + 0.5) / RES - cx, (zi + 0.5) / RES - cz
                if math.hypot(dx, dz) <= r:
                    mat = colfn(y, math.atan2(dz, dx))
                    if mat is not None:
                        m.put(xi, yi, zi, mat)


def _table(m, x0, z0, levels=1, trench=False):
    """3x3 launch table, `levels` blocks high; trench: the middle of each side's bottom layer is left open."""
    casing, hazard, well = tex("machine_casing"), tex("launch_plate_hazard"), tex("launch_well_on")
    for lv in range(levels):
        for x in range(3):
            for z in range(3):
                if trench and lv == 0 and (x == 1 or z == 1):
                    continue
                top_layer = lv == levels - 1
                top = (well if (x, z) == (1, 1) else hazard) if top_layer else casing
                put_block(m, x0 + x, 1 + lv, z0 + z, top, casing, casing)


METAL_LIGHT = None


def _metal():
    return iso.solid(rgb("#c9ced6"))


def launch_c2():
    """Double gantry: two 2x2 towers on each side of the table, a bridge over the rocket, arms at two heights."""
    m = iso.Model(RES)
    _pad(m, 7)
    _table(m, 2, 2)
    _tower(m, 0, 2, 6, w=2, rod=False)
    _tower(m, 5, 2, 6, w=2, rod=False)
    _arm(m, 2.0, 3.0, 5.0, 3.0, 7.0, _metal())
    _arm(m, 2.0, 3.0, 5.0, 3.0, 7.6, _metal())
    for x in (2.0, 4.6):
        _line(m, (x, 4.6, 3.0), (3.5 + (0.45 if x > 3 else -0.45), 4.6, 3.3), _metal(), 2)
    _rocket(m, 3.5, 2.0, 3.5, height=4.8, r=0.46)
    return m


def launch_c3():
    """Flame trench and water tower: table raised 2 blocks with open trenches, 2x2 tower and arm, water tank."""
    m = iso.Model(RES)
    _pad(m, 7)
    _table(m, 2, 2, levels=2, trench=True)
    _tower(m, 0, 0, 7, w=2)
    _arm(m, 2.0, 2.0, 3.05, 3.05, 6.0, _metal())
    _tower(m, 6, 0, 4, rod=False)
    white, blue = iso.solid(rgb("#eceff2")), iso.solid(rgb("#4f8fd8"))
    _cyl(m, 6.5, 0.5, 0.95, 6.0, 7.6, lambda y, a: blue if 6.9 < y < 7.05 else white)
    pipe = iso.solid(rgb("#8a929e"))
    _line(m, (6.3, 6.0, 0.6), (6.3, 1.0, 0.6), pipe, 2)
    _line(m, (6.3, 1.0, 0.6), (4.6, 1.0, 2.4), pipe, 2)
    _rocket(m, 3.5, 3.0, 3.5, height=4.8, r=0.46)
    return m


def launch_c4():
    """Service structure: a 3x3 tower right behind the table, swing arms at three heights, lightning rods on the
    pad corners."""
    m = iso.Model(RES)
    _pad(m, 7)
    _table(m, 2, 3)
    _tower(m, 2, 0, 7, w=3)
    for y in (3.2, 4.8, 6.4):
        _arm(m, 3.5, 3.0, 3.5, 3.95, y, _metal())
    for x, z in ((0, 0), (6, 0), (0, 6), (6, 6)):
        _line(m, (x + 0.45, 1.0, z + 0.45), (x + 0.45, 3.4, z + 0.45), _metal(), 1)
    _rocket(m, 3.5, 2.0, 4.5, height=4.8, r=0.46)
    return m


def launch_c5():
    """Crown (after your sketch): four corner towers, flying arms from their tops to a ring around the rocket."""
    m = iso.Model(RES)
    _pad(m, 7)
    _table(m, 2, 2)
    for x, z in ((0, 0), (6, 0), (0, 6), (6, 6)):
        _tower(m, x, z, 5)
    ring = iso.solid(rgb("#ff8a2e"))
    for k in range(96):
        a = k / 96 * math.tau
        m.put(int((3.5 + math.cos(a) * 0.95) * RES), int(5.6 * RES), int((3.5 + math.sin(a) * 0.95) * RES), ring)
    for x, z in ((0.5, 0.5), (6.5, 0.5), (0.5, 6.5), (6.5, 6.5)):
        dx, dz = 3.5 - x, 3.5 - z
        d = math.hypot(dx, dz)
        _line(m, (x, 6.6, z), (3.5 - dx / d * 0.95, 5.6, 3.5 - dz / d * 0.95), _metal(), 2)
    _rocket(m, 3.5, 2.0, 3.5, height=4.8, r=0.46)
    return m


def sheet_launch_c_variants(out):
    W, H = 1860, 1960
    img, d = new_sheet(W, H, "Pas de tir 7×7 : variantes de la piste C (proposition)",
                       "Même socle 7×7 et table 3×3 ; tours de tier 4 (le tier reste : matériau + nombre d'étages de la "
                       "tour principale). Fusée, bras, câbles et réservoir : dessinés une fois formé")
    opts = [("C1. Piste C d'origine", launchpad_c(), [
                "Table 3×3 surélevée, tour ombilicale 2×2 avec bras, deux pylônes d'angle."]),
            ("C2. Double portique", launch_c2(), [
                "Deux tours 2×2 de part et d'autre de la table, reliées par une passerelle au-dessus de la fusée.",
                "Des bras partent des deux tours à mi-hauteur.", "Les deux tours doivent avoir le même tier."]),
            ("C3. Tranchée et château d'eau", launch_c3(), [
                "Table sur 2 étages, ouverte au milieu de chaque côté : tranchées pour les flammes.",
                "Tour 2×2 avec bras + château d'eau sur un pylône (déluge au décollage : vapeur).",
                "Fumée et vapeur sortent par les tranchées."]),
            ("C4. Tour de service 3×3", launch_c4(), [
                "Grosse tour 3×3 juste derrière la table, trois bras pivotants à différentes hauteurs.",
                "Paratonnerres aux 4 coins du pas de tir.",
                "Les bras s'écartent juste avant le décollage."]),
            ("C5. Couronne (ton croquis)", launch_c5(), [
                "Quatre tours aux coins ; des arcs partent de leurs sommets vers un anneau autour de la fusée.",
                "Silhouette symétrique, proche de ton idée de piliers.", "Tier = la tour la plus faible."]),
            ]
    for i, (title, model, lines) in enumerate(opts):
        col, row = i % 3, i // 3
        x0, y0 = 30 + col * 610, 100 + row * 930
        panel(d, x0, y0, 590, 910, title)
        r = iso.render(model, 32)
        place(img, r, x0 + 295, y0 + 680)
        bullets(d, x0 + 20, y0 + 710, lines, width=560)
    x0, y0 = 30 + 2 * 610, 100 + 930
    panel(d, x0, y0, 590, 910, "Commun à toutes")
    bullets(d, x0 + 20, y0 + 60, [
        "La fusée monte du puits par un ascenseur, reste quelques instants sur la table, puis décolle "
        "(une à la fois toutes les 1,5 s au plus).",
        "Fusée de ~5 blocs ; capsules plus petites gardées pour le lanceur en un bloc.",
        "Les éléments dessinés (bras, passerelle, câbles, réservoir) n'ont pas de collision : seuls les blocs posés en ont.",
        "Les ports d'énergie / d'objets restent sur les bords du pas de tir.",
        "Coût en blocs : C1 ≈ C5 < C2 ≈ C3 < C4."], width=560)
    img.save(out / "launch_c_variants.png")


# ------------------------------------------------------------------ targeting array: multiblock proposals
def _lit(color):
    img = Image.new("RGBA", (1, 1), color)
    return iso.Material(img, img, img, {q: img for q in ("top", "left", "right")})


def _relay_mast(m, x, z, y0=1, h=1.6):
    metal, tip = _metal(), _lit(rgb("#4fd8ff"))
    _line(m, (x + 0.44, y0, z + 0.44), (x + 0.44, y0 + h, z + 0.44), metal, 2)
    for dy in range(2):
        for dx in range(-1, 3):
            for dz in range(-1, 3):
                m.put(int((x + 0.44) * RES) + dx, int((y0 + h) * RES) + dy, int((z + 0.44) * RES) + dz, tip)


def _hologram(m, cx, cy, cz, r):
    star, belt, target = _lit(rgb("#ffe27a")), _lit(rgb("#4fd8ff")), _lit(rgb("#5be37a"))
    for dx in range(-1, 2):
        for dy in range(-1, 2):
            for dz in range(-1, 2):
                m.put(int(cx * RES) + dx, int(cy * RES) + dy, int(cz * RES) + dz, star)
    for k in range(int(r * 40)):
        a = k / int(r * 40) * math.tau
        rr = r * (1 + 0.08 * math.sin(k * 2.3))
        mat = target if k == 3 else belt
        if k % 2 == 0 or k == 3:
            m.put(int((cx + math.cos(a) * rr) * RES), int((cy + 0.1 * math.sin(k * 1.7)) * RES),
                  int((cz + math.sin(a) * rr) * RES), mat)


def _core(m, x, y, z):
    put_block(m, x, y, z, tex("targeting_array_top_on"), tex("targeting_array_front_on"), tex("targeting_array_side"))


def _casing_box(m, x0, y0, z0, x1, y1, z1):
    casing = tex("machine_casing")
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                put_block(m, x, y, z, casing, casing, casing)


def _mini_dish(m, cx, cy, cz, radius, tilt_deg, heading_deg):
    """Small tilted paraboloid (vertex at (cx, cy, cz)) seen from the dish frame."""
    t, hd = math.radians(tilt_deg), math.radians(heading_deg)
    ax = (math.sin(t) * math.cos(hd), math.cos(t), math.sin(t) * math.sin(hd))
    surf, back = iso.solid(rgb("#e3e7ec")), iso.solid(rgb("#aab2bd"))
    f = radius * 0.9
    span = radius + 0.3
    for xi in range(int((cx - span) * RES), int((cx + span) * RES) + 1):
        for yi in range(int((cy - 0.4) * RES), int((cy + span * 1.2) * RES) + 1):
            for zi in range(int((cz - span) * RES), int((cz + span) * RES) + 1):
                p = ((xi + 0.5) / RES - cx, (yi + 0.5) / RES - cy, (zi + 0.5) / RES - cz)
                h = sum(p[i] * ax[i] for i in range(3))
                rad = math.sqrt(max(0.0, sum(c * c for c in p) - h * h))
                if rad <= radius and abs(h - rad * rad / (4 * f)) < 0.09:
                    m.put(xi, yi, zi, surf if rad < radius - 0.1 else back)
    _line(m, (cx, cy, cz), (cx + ax[0] * f, cy + ax[1] * f, cz + ax[2] * f), _metal(), 1)
    m.put(int((cx + ax[0] * f) * RES), int((cy + ax[1] * f) * RES), int((cz + ax[2] * f) * RES), _lit(rgb("#4fd8ff")))


def target_t1():
    """Observatory: 5x5 building, rotating dome with a slit and a telescope; relays on the horseshoe around."""
    m = iso.Model(RES)
    _casing_box(m, 0, 0, 0, 4, 1, 4)
    _core(m, 2, 0, 4)
    white, slit, tube = iso.solid(rgb("#eceff2")), iso.solid(rgb("#2a3140")), iso.solid(rgb("#6b7280"))
    cx, cy, cz, R = 2.5, 2.0, 2.5, 2.4
    for xi in range(int((cx - R) * RES), int((cx + R) * RES) + 1):
        for yi in range(int(cy * RES), int((cy + R) * RES) + 1):
            for zi in range(int((cz - R) * RES), int((cz + R) * RES) + 1):
                x, y, z = (xi + 0.5) / RES - cx, (yi + 0.5) / RES - cy, (zi + 0.5) / RES - cz
                d = math.sqrt(x * x + y * y + z * z)
                if R - 0.16 <= d <= R:
                    in_slit = abs(x + z) < 0.5 and (z - x) > 0 and y > 0.4
                    m.put(xi, yi, zi, slit if in_slit else white)
    _line(m, (2.5, 2.4, 2.5), (1.7, 4.0, 3.3), tube, 4)
    # relays: horseshoe on the ground, open at the front (+z)
    for x, z in ((-2, 0), (-2, 3), (2, -2), (6, 0), (6, 3)):
        put_block(m, x, 0, z, tex("machine_casing"), tex("machine_casing"), tex("machine_casing"))
        _relay_mast(m, x, z)
    return m


def target_t2():
    """Antenna array: 3x3 control building with the hologram on its roof; relays turn into small dishes on masts."""
    m = iso.Model(RES)
    _casing_box(m, 2, 0, 2, 4, 1, 4)
    _core(m, 3, 0, 4)
    _hologram(m, 3.5, 2.9, 3.5, 0.9)
    spots = [(0, 1), (0, 5), (3, 7), (6, 5), (6, 1)]
    for i, (x, z) in enumerate(spots):
        put_block(m, x, 0, z, tex("machine_casing"), tex("machine_casing"), tex("machine_casing"))
        _line(m, (x + 0.42, 1.0, z + 0.42), (x + 0.42, 2.6, z + 0.42), _metal(), 2)
        _mini_dish(m, x + 0.5, 2.7, z + 0.5, 0.85, 40, 300)
    return m


def target_t3():
    """Phased-array pyramid: stepped 5x5 / 3x3 / core, slanted radar panels on its faces, big hologram on top."""
    m = iso.Model(RES)
    _casing_box(m, 0, 0, 0, 4, 0, 4)
    _casing_box(m, 1, 1, 1, 3, 1, 3)
    _core(m, 2, 2, 2)
    panel_c, grid = iso.solid(rgb("#1f3a5f")), iso.solid(rgb("#4fd8ff"))
    for side in range(4):
        for u in range(int(0.6 * RES), int(4.4 * RES)):
            for k in range(int(2.0 * RES)):
                t = k / RES  # 0..2 up the slope
                y = 0.95 + t * 0.95
                out = 0.15 + (2.0 - t) * 0.55
                col = grid if (u % 6 == 0 or k % 6 == 0) else panel_c
                uu = u / RES
                if side == 0:
                    x, z = uu, 2.5 + 2.0 + out - 1.4
                elif side == 1:
                    x, z = 2.5 + 2.0 + out - 1.4, uu
                elif side == 2:
                    x, z = uu, 2.5 - 2.0 - out + 1.4
                else:
                    x, z = 2.5 - 2.0 - out + 1.4, uu
                m.put(int(x * RES), int(y * RES), int(z * RES), col)
    _hologram(m, 2.5, 4.6, 2.5, 1.6)
    for x, z in ((0, 0), (4, 0), (0, 4), (4, 4)):
        _relay_mast(m, x, z, y0=1.0, h=1.2)
    return m


def target_t4():
    """Great telescope: 3x3 base, fork mount and a long tube that slews toward the target during a scan."""
    m = iso.Model(RES)
    _casing_box(m, 1, 0, 1, 3, 1, 3)
    _core(m, 2, 0, 3)
    _cyl(m, 2.5, 2.5, 1.2, 2.0, 2.3, lambda y, a: iso.solid(rgb("#9aa2ad")))
    mount = iso.solid(rgb("#9aa2ad"))
    for x in (1.35, 3.45):
        _line(m, (x, 2.3, 2.3), (x, 4.0, 2.3), mount, 3)
    white, ring, dark = iso.solid(rgb("#eceff2")), iso.solid(rgb("#ff8a2e")), iso.solid(rgb("#2a3140"))
    t = math.radians(50)
    ax = (0.0, math.cos(t), -math.sin(t))
    base = (2.5, 4.0, 2.5)
    for xi in range(0, 6 * RES):
        for yi in range(int(2 * RES), int(9 * RES)):
            for zi in range(int(-3 * RES), int(5 * RES)):
                p = ((xi + 0.5) / RES - base[0], (yi + 0.5) / RES - base[1], (zi + 0.5) / RES - base[2])
                h = sum(p[i] * ax[i] for i in range(3))
                rad = math.sqrt(max(0.0, sum(c * c for c in p) - h * h))
                if -2.0 <= h <= 4.0 and rad <= 0.75:
                    if h > 3.85 and rad < 0.62:
                        m.put(xi, yi, zi, dark)
                    elif rad > 0.6:
                        m.put(xi, yi, zi, ring if abs(h - 2.6) < 0.12 or abs(h + 1.2) < 0.12 else white)
    for dx, dz in ((-2, 0), (-2, 2), (0, 2), (2, 2), (2, 0)):
        rx, rz = 2 + dx * 1.5, 2 - dz * 1.2 + 1
        _relay_mast(m, int(round(rx)), int(round(rz)), y0=0.0, h=1.4)
    return m


def sheet_targeting_options(out):
    W, H = 1600, 1960
    img, d = new_sheet(W, H, "Baie de ciblage : pistes de multibloc (proposition)",
                       "Rendus avec les vraies textures ; coupole, télescope, paraboles, panneaux et hologramme seraient "
                       "dessinés une fois formé. Les relais gardent leur rôle (1 canal de scan chacun, 5 au plus)")
    opts = [("T1. Observatoire à coupole", target_t1(), [
                "Bâtiment 5×5 sur 2 de haut, contrôleur en façade.",
                "Coupole qui pivote vers la balise scannée, la fente s'ouvre et le télescope sort.",
                "Relais : petites antennes posées en fer à cheval autour."]),
            ("T2. Réseau d'antennes", target_t2(), [
                "Poste de contrôle 3×3, l'hologramme actuel en plus grand sur le toit.",
                "Chaque relais devient une petite parabole sur un mât de 2 blocs ; elles s'orientent toutes "
                "ensemble pendant un scan.",
                "Le plus proche de l'actuel : peu de blocs en plus, beaucoup plus d'allure."]),
            ("T3. Pyramide radar", target_t3(), [
                "Pyramide 5×5 / 3×3 / cœur, panneaux radar inclinés sur les 4 faces.",
                "Grand hologramme de la ceinture d'astéroïdes au sommet (cible qui clignote).",
                "Relais : 4 antennes aux coins (+ 1 au sommet)."]),
            ("T4. Grand télescope", target_t4(), [
                "Socle 3×3, plateau tournant, fourche et long tube (6 blocs).",
                "Le tube pivote vers la balise pendant le scan, puis revient au repos.",
                "Relais : antennes autour du socle."])]
    for i, (title, model, lines) in enumerate(opts):
        col, row = i % 2, i // 2
        x0, y0 = 30 + col * 780, 100 + row * 930
        panel(d, x0, y0, 760, 910, title)
        r = iso.render(model, 52 if i < 3 else 46)
        place(img, r, x0 + 380, y0 + 690)
        bullets(d, x0 + 20, y0 + 710, lines, width=720)
    img.save(out / "targeting_options.png")


def main():
    out = ROOT / "build/previews/report"
    out.mkdir(parents=True, exist_ok=True)
    sheet_dish(out)
    sheet_terminal(out)
    sheet_launch(out)
    sheet_dish_options(out)
    sheet_launchpad_options(out)
    sheet_launch_c_variants(out)
    sheet_targeting_options(out)
    print("report sheets written to", out)


if __name__ == "__main__":
    main()
