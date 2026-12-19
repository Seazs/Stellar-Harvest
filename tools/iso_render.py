"""Tiny isometric voxel renderer for concept sheets (no game needed).

A Model is a grid of cells at a given resolution (cells per block). Each cell has a material: one image per visible
face ('top', 'left' = the +z face, 'right' = the +x face). An image can be 16x16 (a block texture), 1x1 (a flat
colored voxel) or any size. Pixels listed in a material's glow images are drawn unshaded and also go to a glow
layer that the sheet blurs and adds, for lit parts.
"""
from PIL import Image, ImageChops, ImageDraw, ImageFilter

SHADE = {"top": 1.0, "left": 0.86, "right": 0.70}
NEIGHBOR = {"top": (0, 1, 0), "left": (0, 0, 1), "right": (1, 0, 0)}


def solid(color):
    """A flat colored material."""
    img = Image.new("RGBA", (1, 1), color)
    return Material(img, img, img)


class Material:
    def __init__(self, top, left, right, glow=None):
        self.faces = {"top": top, "left": left, "right": right}
        # glow: dict face -> RGBA image of the same size, alpha > 0 where the texel is lit
        self.glow = glow or {}


class Model:
    def __init__(self, res=1):
        self.res = res
        self.cells = {}

    def put(self, x, y, z, mat):
        self.cells[(x, y, z)] = mat

    def box(self, x0, y0, z0, x1, y1, z1, mat):
        """Fills the inclusive box with one material."""
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.cells[(x, y, z)] = mat

    def remove(self, x, y, z):
        self.cells.pop((x, y, z), None)


class Render:
    """Result: image, glow layer and a projection for callouts (block coordinates -> pixel in the image)."""

    def __init__(self, image, glow, project):
        self.image, self.glow, self.project = image, glow, project


def _shade(c, f):
    return (min(255, int(c[0] * f)), min(255, int(c[1] * f)), min(255, int(c[2] * f)), 255)


def render(model, block_px, margin=4):
    """block_px: on-screen height of one block's vertical edge."""
    u = block_px / model.res
    ex, ey = u * 0.866, u * 0.5

    def raw(x, y, z):
        return ((x - z) * ex, (x + z) * ey - y * u)

    if not model.cells:
        return Render(Image.new("RGBA", (1, 1)), Image.new("RGBA", (1, 1)), lambda *p: (0, 0))
    xs, ys = [], []
    for (x, y, z) in model.cells:
        for dx in (0, 1):
            for dy in (0, 1):
                for dz in (0, 1):
                    px, py = raw(x + dx, y + dy, z + dz)
                    xs.append(px)
                    ys.append(py)
    ox, oy = -min(xs) + margin, -min(ys) + margin
    w, h = int(max(xs) - min(xs) + 2 * margin) + 1, int(max(ys) - min(ys) + 2 * margin) + 1
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d, gd = ImageDraw.Draw(img), ImageDraw.Draw(glow)

    def P(x, y, z):
        px, py = raw(x, y, z)
        return (px + ox, py + oy)

    du, dz, dy = (ex, ey), (-ex, ey), (0, -u)
    for (x, y, z), mat in sorted(model.cells.items(), key=lambda kv: (sum(kv[0]), kv[0][1])):
        for face in ("top", "left", "right"):
            n = NEIGHBOR[face]
            if (x + n[0], y + n[1], z + n[2]) in model.cells:
                continue
            if face == "top":
                o, eu, ev = P(x, y + 1, z), du, dz
            elif face == "left":
                o, eu, ev = P(x, y + 1, z + 1), du, (0, u)
            else:
                o, eu, ev = P(x + 1, y + 1, z + 1), (ex, -ey), (0, u)
            tex = mat.faces[face]
            gl = mat.glow.get(face)
            px = tex.load()
            gpx = gl.load() if gl is not None else None
            tw, th = tex.size
            for b in range(th):
                for a in range(tw):
                    c = px[a, b]
                    if c[3] == 0:
                        continue
                    lit = gpx is not None and gpx[a, b][3] > 0
                    col = c if lit else _shade(c, SHADE[face])
                    p0 = (o[0] + eu[0] * a / tw + ev[0] * b / th, o[1] + eu[1] * a / tw + ev[1] * b / th)
                    quad = [p0,
                            (p0[0] + eu[0] / tw, p0[1] + eu[1] / tw),
                            (p0[0] + eu[0] / tw + ev[0] / th, p0[1] + eu[1] / tw + ev[1] / th),
                            (p0[0] + ev[0] / th, p0[1] + ev[1] / th)]
                    d.polygon(quad, fill=col, outline=col)
                    if lit:
                        g = gpx[a, b]
                        gd.polygon(quad, fill=g, outline=g)
                    else:
                        # geometry in front hides any glow drawn earlier behind it
                        gd.polygon(quad, fill=(0, 0, 0, 0))
    res = model.res
    return Render(img, glow, lambda x, y, z: P(x * res, y * res, z * res))


def paste(sheet, r, pos, glow_radius=6, glow_strength=1.0):
    """Pastes a render onto the sheet and adds its blurred glow."""
    x, y = int(pos[0]), int(pos[1])
    sheet.alpha_composite(r.image, (x, y))
    if r.glow.getbbox() is None:
        return
    pad = glow_radius * 3
    g = Image.new("RGBA", (r.glow.width + 2 * pad, r.glow.height + 2 * pad), (0, 0, 0, 0))
    g.paste(r.glow, (pad, pad))
    blurred = g.filter(ImageFilter.GaussianBlur(glow_radius))
    # premultiply by alpha, scale, then add onto the sheet's RGB
    rgb = Image.new("RGB", blurred.size, (0, 0, 0))
    rgb.paste(blurred.convert("RGB"), mask=blurred.split()[3])
    if glow_strength != 1.0:
        rgb = rgb.point(lambda v: min(255, int(v * glow_strength)))
    box = (x - pad, y - pad, x - pad + rgb.width, y - pad + rgb.height)
    region = sheet.crop(box)
    added = ImageChops.add(region.convert("RGB"), rgb)
    added.putalpha(region.split()[3])
    sheet.paste(added, box)
