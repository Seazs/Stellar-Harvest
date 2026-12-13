"""Mod logo (pixel art, drawn on an 80x80 grid then scaled x5 = 400x400).

Usage: python tools/logo.py <project root>
Writes src/main/resources/stellarharvest_logo.png (mod list logo) and docs/publishing/logo.png (project avatar).
"""
import math
import random
import sys
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import texture_concepts as tc  # noqa: E402

N = 80
SCALE = 5


def rgb(h):
    return tc.rgb(h)


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def main(root):
    rnd = random.Random(7)
    img = Image.new("RGBA", (N, N))
    px = img.load()
    top, bottom = rgb("#0b1020"), rgb("#1d1638")
    for y in range(N):
        for x in range(N):
            px[x, y] = lerp(top, bottom, y / (N - 1))
    # stars
    for _ in range(70):
        x, y = rnd.randrange(N), rnd.randrange(N)
        px[x, y] = rgb("#ffffff") if rnd.random() < 0.3 else rgb("#8f9bc4")

    # asteroid: lumpy disc with lit upper-left side and colored ore veins
    cx, cy, r = 50, 50, 22
    ores = [rgb(c) for c in ("#5ce1e6", "#ffd83d", "#e07a4f", "#2ed66b", "#c84bff")]
    for y in range(N):
        for x in range(N):
            a = math.atan2(y - cy, x - cx)
            rr = r + 2.2 * math.sin(3 * a) + 1.4 * math.cos(5 * a + 1)
            d = math.hypot(x - cx, y - cy)
            if d < rr:
                light = ((cx - x) + (cy - y)) / (2 * r)
                base = lerp(rgb("#4a4450"), rgb("#9a90a0"), max(0, min(1, 0.45 + light * 0.6)))
                if d > rr - 1.2:
                    base = rgb("#2e2a36")
                px[x, y] = base
    for ox, oy in ((-8, -6), (6, -10), (10, 4), (-4, 8), (-12, 4), (2, -2), (12, -4), (-2, 14)):
        c = ores[rnd.randrange(len(ores))]
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            px[cx + ox + dx, cy + oy + dy] = c
        px[cx + ox, cy + oy] = lerp(c, rgb("#ffffff"), 0.5)
    # craters
    for ox, oy, cr in ((-6, 2, 3), (8, 10, 2), (4, -14, 2)):
        for y in range(-cr, cr + 1):
            for x in range(-cr, cr + 1):
                if x * x + y * y <= cr * cr:
                    p = px[cx + ox + x, cy + oy + y]
                    px[cx + ox + x, cy + oy + y] = tuple(int(v * 0.72) for v in p[:3]) + (255,)

    # upright drones climbing toward the belt, with exhaust trails (integer scale keeps pixels crisp)
    def drone(tier, x0, y0, scale, trail):
        spr = tc.drone(tc.ROCKET, tier)
        spr = spr.resize((16 * scale, 16 * scale), Image.NEAREST)
        cxd = x0 + 8 * scale
        for i in range(trail):
            c = lerp(rgb("#ffd23f") if i < trail // 3 else rgb("#ff8a2e"), px[cxd, y0 + 15 * scale + i], i / trail)
            for w in range(-scale // 2, scale // 2 + (scale % 2)):
                px[cxd - 1 + w, y0 + 15 * scale + i] = c
        img.alpha_composite(spr, (x0, y0))

    drone(6, 8, 6, 2, 14)
    drone(3, 12, 52, 1, 8)
    out = img.resize((N * SCALE, N * SCALE), Image.NEAREST)
    root = Path(root)
    targets = [root / "src/main/resources/stellarharvest_logo.png", root / "docs/publishing/logo.png"]
    for t in targets:
        t.parent.mkdir(parents=True, exist_ok=True)
        out.save(t)
    return targets


if __name__ == "__main__":
    for t in main(sys.argv[1] if len(sys.argv) > 1 else "."):
        print(t)
