"""GUI textures of the Targeting Array scanner (asteroid sprite, glow, rays).

The asteroid is split in two layers so the game can tint the ore spots with the resource's color:
asteroid_rock.png (shaded gray rock) and asteroid_ore.png (white ore spots, shaded, tinted in game).
Called by gen_textures.py; also used by scan_screen_concepts.py for the mockups.
"""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

ASTEROID_SIZE = 48
ROCK = (122, 112, 104)


def asteroid_layers(n=ASTEROID_SIZE, seed=7):
    rnd = random.Random(seed)
    rock = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    ore = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    rp, op = rock.load(), ore.load()
    c = (n - 1) / 2
    R = n / 2 - 1.5
    harm = [(rnd.randint(2, 5), rnd.uniform(0.04, 0.10), rnd.uniform(0, 6.28)) for _ in range(3)]
    craters = [(c + rnd.uniform(-0.45, 0.45) * R, c + rnd.uniform(-0.45, 0.45) * R, rnd.uniform(0.14, 0.24) * R)
               for _ in range(3)]
    veins = [(c + rnd.uniform(-0.6, 0.6) * R, c + rnd.uniform(-0.6, 0.6) * R) for _ in range(5)]
    scale = n / 48

    def rad(a):
        return R * (0.9 + sum(amp * math.sin(k * a + ph) for k, amp, ph in harm))

    for y in range(n):
        for x in range(n):
            dx, dy = x - c, y - c
            dist = math.hypot(dx, dy)
            rr = rad(math.atan2(dy, dx))
            if dist > rr:
                continue
            nx, ny = dx / rr, dy / rr
            nz = math.sqrt(max(0.0, 1 - nx * nx - ny * ny))
            light = max(0.0, -0.55 * nx - 0.6 * ny + 0.58 * nz)
            val = 0.28 + 0.85 * light
            for cx, cy, cr in craters:
                cd = math.hypot(x - cx, y - cy)
                if cd < cr - 1:
                    val *= 0.72
                elif cd < cr and (x - cx) + (y - cy) > 0:
                    val *= 1.25
            h = ((x * 73856093) ^ (y * 19349663) ^ seed) % 1000 / 1000
            val *= 0.9 + 0.2 * h
            edge = dist > rr - 1.2
            col = tuple(max(0, min(255, int(v * val * (0.55 if edge else 1)))) for v in ROCK)
            rp[x, y] = col + (255,)
            near = min(math.hypot(x - vx, y - vy) for vx, vy in veins)
            if near < 3.0 * scale and h > 0.15 and not edge:
                v = max(0, min(255, int(255 * (0.55 + 0.7 * light))))
                op[x, y] = (v, v, v, 255)
    return rock, ore


def tinted_asteroid(n, color, seed=7):
    rock, ore = asteroid_layers(n, seed)
    r, g, b = color[:3]
    px = ore.load()
    for y in range(n):
        for x in range(n):
            p = px[x, y]
            if p[3]:
                px[x, y] = (p[0] * r // 255, p[1] * g // 255, p[2] * b // 255, 255)
    rock.alpha_composite(ore)
    return rock


def glow(n=64):
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    px = img.load()
    c = (n - 1) / 2
    for y in range(n):
        for x in range(n):
            f = 1 - math.hypot(x - c, y - c) / (n / 2)
            if f > 0:
                px[x, y] = (255, 255, 255, int(170 * f * f))
    return img


def rays(n=64, count=10):
    img = Image.new("RGBA", (n * 4, n * 4), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = n * 2
    for k in range(count):
        a = k * 2 * math.pi / count
        d.polygon([(c, c), (c + 2 * c * math.cos(a - 0.12), c + 2 * c * math.sin(a - 0.12)),
                   (c + 2 * c * math.cos(a + 0.12), c + 2 * c * math.sin(a + 0.12))], fill=(255, 255, 255, 90))
    img = img.resize((n, n), Image.LANCZOS)
    # fade the rays out towards the edge so the texture can be rotated without visible corners
    px = img.load()
    cc = (n - 1) / 2
    for y in range(n):
        for x in range(n):
            f = max(0.0, 1 - math.hypot(x - cc, y - cc) / (n / 2))
            p = px[x, y]
            px[x, y] = (255, 255, 255, int(p[3] * min(1.0, f * 1.6)))
    return img


def write_assets(gui_dir):
    gui_dir = Path(gui_dir)
    gui_dir.mkdir(parents=True, exist_ok=True)
    rock, ore = asteroid_layers()
    rock.save(gui_dir / "asteroid_rock.png")
    ore.save(gui_dir / "asteroid_ore.png")
    glow().save(gui_dir / "scan_glow.png")
    rays().save(gui_dir / "scan_rays.png")
