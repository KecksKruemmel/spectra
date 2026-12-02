"""Builds the textures added after 1.0.0.

Run from the repository root:  python tools/generate_textures.py
Needs Pillow. The 1.0.0 textures (brass, plate, mirror, sensor eyes, crystals, ...) are only read, never overwritten.

Everything is drawn from colour ramps with a fixed seed, so the output is the same on every run. The shading follows the
hand drawn originals: light from the top left, shadows pushed towards brown or purple instead of plain black, ordered
dithering between ramp steps, and a few scuffs so no surface is perfectly clean.
"""
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/spectra/textures"
BLOCK = ROOT / "block"
ITEM = ROOT / "item"

BRASS = [(58, 34, 18), (104, 64, 24), (158, 104, 34), (206, 150, 52), (240, 196, 92), (255, 232, 150)]
OUTLINE = (46, 28, 16)
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]

WAVELENGTH = {
    "infrared": (255, 74, 46),
    "visible": (255, 233, 184),
    "ultraviolet": (155, 92, 255),
}

LAMP_COLORS = {
    "white": (255, 248, 240),
    "infrared": (255, 74, 46),
    "visible": (255, 233, 184),
    "ultraviolet": (155, 92, 255),
    "warm": (255, 156, 116),
    "cold": (205, 166, 220),
    "magenta": (205, 83, 152),
}


def load(name):
    return Image.open(BLOCK / f"{name}.png").convert("RGBA")


def rgba(color, alpha=255):
    return (color[0], color[1], color[2], alpha)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def ramp_from(color):
    """Five steps from a shadow towards purple to a highlight towards yellow."""
    shadow = mix(tuple(round(c * 0.28) for c in color), (40, 20, 60), 0.35)
    dark = mix(tuple(round(c * 0.55) for c in color), (60, 30, 70), 0.15)
    light = mix(color, (255, 240, 200), 0.3)
    shine = mix(color, (255, 255, 255), 0.7)
    return [shadow, dark, color, light, shine]


def dithered(ramp, value, x, y):
    """Picks a ramp step for value in 0..1 and dithers between two steps with a 4x4 Bayer matrix."""
    position = max(0.0, min(0.999, value)) * (len(ramp) - 1)
    low = int(position)
    fraction = position - low
    threshold = (BAYER[y % 4][x % 4] + 0.5) / 16.0
    return ramp[low + 1] if fraction > threshold else ramp[low]


class Canvas:
    def __init__(self, base=None, size=16):
        self.image = base.copy() if base is not None else Image.new("RGBA", (size, size), (0, 0, 0, 0))
        self.px = self.image.load()
        self.size = self.image.width

    def put(self, x, y, color, alpha=255):
        if 0 <= x < self.size and 0 <= y < self.size:
            self.px[x, y] = rgba(color, alpha)

    def get(self, x, y):
        return self.px[x, y]

    def rect(self, x0, y0, x1, y1, color):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(x, y, color)

    def save(self, path):
        self.image.save(path)


def seeded(name):
    return random.Random(sum(ord(c) * (i + 1) for i, c in enumerate(name)))


def bolts(canvas, positions):
    for x, y in positions:
        canvas.put(x, y, BRASS[1])
        canvas.put(x - 1, y - 1, BRASS[4])
        canvas.put(x + 1, y + 1, BRASS[0])


def scuffs(canvas, rng, count, lo=0, hi=16):
    for _ in range(count):
        x, y = rng.randrange(lo, hi), rng.randrange(lo, hi)
        if canvas.get(x, y)[3] == 0:
            continue
        r, g, b, a = canvas.get(x, y)
        shift = rng.choice((-14, -9, 8, 12))
        canvas.put(x, y, (max(0, min(255, r + shift)), max(0, min(255, g + shift)), max(0, min(255, b + shift))), a)


def worn_bolts(canvas, rng, positions):
    kept = [pos for pos in positions if rng.random() > 0.22]
    while len(kept) < 2:
        kept.append(rng.choice(positions))
    bolts(canvas, kept)
    for x, y in kept:
        if rng.random() < 0.3:
            canvas.put(x, y, BRASS[0])


def scratches(canvas, rng, count):
    for _ in range(count):
        x, y = rng.randrange(2, 13), rng.randrange(2, 13)
        step = rng.choice((-1, 1))
        for i in range(rng.randrange(3, 6)):
            px, py = x + i * step, y + i
            if canvas.get(px, py)[3] and not (3 <= px < 13 and 3 <= py < 13):
                canvas.put(px, py, BRASS[4] if rng.random() < 0.6 else BRASS[0])


def grime(canvas, rng):
    for x in range(16):
        for y in range(11, 16):
            if rng.random() < (y - 10) * 0.07 and canvas.get(x, y)[3]:
                r, g, b, a = canvas.get(x, y)
                canvas.put(x, y, (max(0, r - 16), max(0, g - 14), max(0, b - 12)), a)


def bevel(canvas, x0, y0, x1, y1, lit=BRASS[4], shade=BRASS[0]):
    for x in range(x0, x1):
        canvas.put(x, y0, lit)
        canvas.put(x, y1 - 1, shade)
    for y in range(y0 + 1, y1 - 1):
        canvas.put(x0, y, lit)
        canvas.put(x1 - 1, y, shade)


# ---------------------------------------------------------------- blocks

def window(canvas, color, glow, name, bright=True):
    """A glass window set into the brass frame; glow in 0..1 decides how lit it looks."""
    rng = seeded(name)
    ramp = ramp_from(color)
    for y in range(3, 13):
        for x in range(3, 13):
            dx, dy = x - 7.5, y - 7.5
            radial = 1.0 - min(1.0, (dx * dx + dy * dy) ** 0.5 / 6.5)
            value = glow * (0.3 + 0.7 * radial)
            # unlit glass is a flat two step gradient, dithering only reads as noise there
            canvas.put(x, y, ramp[1 if value > 0.11 else 0] if glow < 0.3 else dithered(ramp, value, x, y))
    for i in range(3, 13):
        canvas.put(i, 2, BRASS[0])
        canvas.put(2, i, BRASS[0])
        canvas.put(i, 13, BRASS[4])
        canvas.put(13, i, BRASS[3])
    hx, hy = rng.choice(((4, 4), (5, 4), (4, 5), (5, 5)))
    canvas.put(hx, hy, ramp[4])
    canvas.put(hx + 1, hy, ramp[3])
    canvas.put(hx, hy + 1, ramp[3])
    if bright:
        canvas.put(10, 11, ramp[3])


def lamp_frame(color, glow, name):
    canvas = Canvas(load("brass"))
    rng = seeded(name + "w")
    worn_bolts(canvas, rng, [(1, 1), (14, 1), (1, 14), (14, 14)])
    window(canvas, color, glow, name)
    scuffs(canvas, seeded(name + "s"), 8)
    scratches(canvas, rng, rng.randrange(1, 3))
    grime(canvas, rng)
    canvas.save(BLOCK / f"{name}.png")


def lamps():
    lamp_frame((150, 140, 100), 0.22, "photon_lamp_off")
    lamp_frame((252, 226, 140), 0.55, "photon_lamp_dim")
    lamp_frame((255, 244, 190), 0.95, "photon_lamp_bright")
    lamp_frame((96, 64, 128), 0.2, "grow_lamp_off")
    lamp_frame((196, 128, 255), 0.9, "grow_lamp_on")
    for name, rgb in LAMP_COLORS.items():
        lamp_frame(rgb, 0.5, f"photon_{name}_dim")
        lamp_frame(rgb, 0.95, f"photon_{name}_bright")


def gate():
    for state in ("open", "closed"):
        canvas = Canvas(load("brass"))
        rng = seeded("gate" + state)
        bolts(canvas, [(1, 1), (14, 1), (1, 14), (14, 14)])
        bevel(canvas, 2, 2, 14, 14)
        if state == "open":
            ramp = ramp_from((255, 214, 120))
            for y in range(3, 13):
                for x in range(6, 10):
                    centre = 1.0 - abs(x - 7.5) / 2.5
                    canvas.put(x, y, dithered(ramp, 0.35 + 0.65 * centre + (rng.random() - 0.5) * 0.1, x, y))
            for y in range(3, 13):
                canvas.put(5, y, BRASS[0])
                canvas.put(10, y, BRASS[3])
        else:
            for slat, top in enumerate((3, 6, 9)):
                shift = rng.choice((-1, 0, 0, 1))
                for x in range(3, 13):
                    canvas.put(x + shift if 3 <= x + shift < 13 else x, top, BRASS[4])
                    canvas.put(x, top + 1, BRASS[2])
                    canvas.put(x, top + 2, BRASS[0])
                canvas.put(3, top + 1, BRASS[1])
                canvas.put(12, top + 1, BRASS[1])
            canvas.put(12, 12, (150, 70, 40))
            canvas.put(11, 12, (120, 56, 34))
        scuffs(canvas, rng, 7)
        canvas.save(BLOCK / f"gate_{state}.png")


def filter_glass():
    for name, rgb in WAVELENGTH.items():
        canvas = Canvas(load("brass"))
        rng = seeded("filter" + name)
        worn_bolts(canvas, rng, [(1, 1), (14, 1), (1, 14), (14, 14)])
        ramp = ramp_from(rgb)
        for y in range(3, 13):
            for x in range(3, 13):
                canvas.put(x, y, dithered(ramp, 0.45 + 0.35 * (1.0 - (x + y - 6) / 18.0), x, y))
        for i in range(3, 13):
            canvas.put(i, 2, BRASS[0])
            canvas.put(2, i, BRASS[0])
            canvas.put(i, 13, BRASS[4])
            canvas.put(13, i, BRASS[3])
        for i in range(4):
            canvas.put(4 + i, 4 + i, ramp[4])
        scuffs(canvas, rng, 7)
        grime(canvas, rng)
        canvas.save(BLOCK / f"filter_glass_{name}.png")


def fibre_cable():
    end = Canvas(load("brass"))
    rng = seeded("fibre_end")
    bevel(end, 1, 1, 15, 15)
    ramp = ramp_from((200, 232, 240))
    for y in range(4, 12):
        for x in range(4, 12):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 14:
                end.put(x, y, ramp[1 + (x * 3 + y * 5 + rng.randrange(2)) % 4])
    end.put(6, 6, ramp[4])
    scuffs(end, rng, 6)
    end.save(BLOCK / "fibre_end.png")

    side = Canvas(load("brass"))
    rng = seeded("fibre_side")
    for x0 in (3, 6, 9, 12):
        for y in range(1, 15):
            side.put(x0, y, (170, 214, 226) if (y + x0) % 4 else (236, 250, 255))
            side.put(x0 + 1, y, (96, 138, 156))
    for y in (4, 11):
        for x in range(1, 15):
            side.put(x, y, BRASS[3] if x % 2 else BRASS[1])
    scuffs(side, rng, 5)
    side.save(BLOCK / "fibre_side.png")


def timer_faces():
    sweeps = {"off": [(7, 7), (7, 8)], "wait": [(7, 7), (8, 6), (9, 5)], "on": [(7, 7), (7, 6), (7, 5), (7, 4)]}
    for state, lit in (("off", False), ("wait", True), ("on", True)):
        canvas = Canvas(load("brass"))
        rng = seeded("timer" + state)
        worn_bolts(canvas, rng, [(1, 1), (14, 1), (1, 14), (14, 14)])
        bevel(canvas, 2, 2, 14, 14)
        ramp = ramp_from((255, 196, 74) if lit else (120, 90, 40))
        canvas.rect(4, 4, 12, 12, ramp[0])
        for step in range(8):
            angle = step / 8.0 * 2 * math.pi
            canvas.put(round(7.5 + 3.4 * math.sin(angle)), round(7.5 - 3.4 * math.cos(angle)), ramp[3] if lit else ramp[1])
        for x, y in sweeps[state]:
            canvas.put(x, y, ramp[4] if lit else ramp[2])
        canvas.put(8, 8, BRASS[4])
        scuffs(canvas, rng, 6)
        canvas.save(BLOCK / f"timer_{state}.png")


def cannon_faces():
    for state in ("off", "on"):
        canvas = Canvas(load("brass"))
        rng = seeded("cannon" + state)
        worn_bolts(canvas, rng, [(1, 1), (14, 1), (1, 14), (14, 14)])
        bevel(canvas, 2, 2, 14, 14)
        ramp = ramp_from((255, 80, 52) if state == "on" else (120, 56, 44))
        for y in range(4, 12):
            for x in range(4, 12):
                distance = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                if distance <= 2.0:
                    canvas.put(x, y, dithered(ramp, 0.95 - distance * 0.15 if state == "on" else 0.15, x, y))
                elif distance <= 4.2:
                    canvas.put(x, y, BRASS[1] if distance > 3.4 else BRASS[0])
        canvas.put(6, 6, ramp[4] if state == "on" else BRASS[3])
        scuffs(canvas, rng, 6)
        grime(canvas, rng)
        canvas.save(BLOCK / f"cannon_{state}.png")


def retro_reflector():
    canvas = Canvas(load("brass"))
    rng = seeded("retro")
    worn_bolts(canvas, rng, [(1, 1), (14, 1), (1, 14), (14, 14)])
    bevel(canvas, 2, 2, 14, 14)
    ramp = ramp_from((205, 214, 224))
    for y in range(3, 13):
        for x in range(3, 13):
            cell = (x // 3 + y // 3) % 3
            canvas.put(x, y, ramp[1 + cell] if (x + y) % 3 else ramp[0])
    for i in range(3, 13, 3):
        canvas.put(i, 3, ramp[4])
        canvas.put(3, i, ramp[4])
    scuffs(canvas, rng, 7)
    grime(canvas, rng)
    canvas.save(BLOCK / "retro_reflector.png")


def amplifier():
    for state in ("off", "on"):
        canvas = Canvas(load("brass_plate"))
        rng = seeded("amp" + state)
        base = (120, 78, 190) if state == "off" else (190, 130, 255)
        ramp = ramp_from(base)
        facets = {(7, 3): 3, (8, 3): 3, (6, 4): 2, (7, 4): 4, (8, 4): 3, (9, 4): 1,
                  (5, 5): 2, (6, 5): 3, (7, 5): 4, (8, 5): 3, (9, 5): 2, (10, 5): 1,
                  (5, 6): 2, (6, 6): 4, (7, 6): 3, (8, 6): 2, (9, 6): 2, (10, 6): 1,
                  (5, 7): 1, (6, 7): 3, (7, 7): 2, (8, 7): 2, (9, 7): 1, (10, 7): 0,
                  (5, 8): 1, (6, 8): 2, (7, 8): 2, (8, 8): 1, (9, 8): 1, (10, 8): 0,
                  (6, 9): 1, (7, 9): 1, (8, 9): 1, (9, 9): 0, (7, 10): 0, (8, 10): 0}
        for (x, y), step in facets.items():
            level = step if state == "on" else max(0, step - 1)
            canvas.put(x, y, ramp[min(4, level)])
        for (x, y) in facets:
            for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                if (nx, ny) not in facets:
                    canvas.put(nx, ny, ramp[0] if state == "off" else mix(ramp[1], (255, 255, 255), 0.15))
        if state == "on":
            glow = ramp_from((230, 190, 255))
            for y in range(2, 14):
                for x in range(2, 14):
                    if (x, y) in facets:
                        continue
                    d = ((x - 7.5) ** 2 + (y - 6.5) ** 2) ** 0.5
                    if d < 6.5 and canvas.get(x, y)[3] and BAYER[y % 4][x % 4] / 16.0 < (1.0 - d / 6.5) * 0.55:
                        canvas.put(x, y, glow[2])
        scuffs(canvas, rng, 6)
        canvas.save(BLOCK / f"amplifier_{state}.png")


def mirrors():
    base = load("mirror_surface")
    split = base.copy()
    px = split.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            band = (x - y) % 8
            if band in (0, 1):
                px[x, y] = (min(255, r + 34), min(255, g + 34), min(255, b + 38), a)
            elif band in (4, 5):
                px[x, y] = (r, g, b, round(a * 0.5))
    split.save(BLOCK / "splitter_surface.png")
    for name, color in WAVELENGTH.items():
        image = base.copy()
        px = image.load()
        for y in range(16):
            for x in range(16):
                r, g, b, a = px[x, y]
                depth = 0.7 - 0.45 * ((x + y) / 30.0)
                px[x, y] = (round(r + (color[0] - r) * depth), round(g + (color[1] - g) * depth), round(b + (color[2] - b) * depth), a)
        image.save(BLOCK / f"dichroic_{name}.png")


def brass_block():
    canvas = Canvas(load("brass"))
    rng = seeded("brassblock")
    bevel(canvas, 0, 0, 16, 16)
    bevel(canvas, 1, 1, 15, 15, lit=BRASS[3], shade=BRASS[1])
    bolts(canvas, [(3, 3), (12, 3), (3, 12), (12, 12)])
    for x in range(4, 12):
        if rng.random() < 0.5:
            canvas.put(x, 7 + rng.choice((0, 1)), BRASS[3])
    scuffs(canvas, rng, 14, 2, 14)
    canvas.save(BLOCK / "brass_block.png")


def cut_brass():
    canvas = Canvas(load("brass"))
    rng = seeded("cutbrass")
    for y0 in (0, 8):
        for x0 in (0, 8):
            bevel(canvas, x0, y0, x0 + 8, y0 + 8, lit=BRASS[4], shade=BRASS[0])
            canvas.put(x0 + 3, y0 + 3, BRASS[3])
    scuffs(canvas, rng, 12)
    canvas.save(BLOCK / "cut_brass.png")


def brass_pillar():
    side = Canvas(load("brass"))
    rng = seeded("pillar")
    for x in (0, 15):
        for y in range(16):
            side.put(x, y, BRASS[0] if x else BRASS[4])
    for y in (0, 1, 14, 15):
        for x in range(1, 15):
            side.put(x, y, BRASS[1] if y in (0, 15) else BRASS[2])
    for x in (4, 5, 10, 11):
        for y in range(2, 14):
            side.put(x, y, BRASS[3] if x in (4, 10) else BRASS[1])
    scuffs(side, rng, 8, 2, 14)
    side.save(BLOCK / "brass_pillar.png")
    top = Canvas(load("brass_plate"))
    top.save(BLOCK / "brass_pillar_top.png")


def resonance_blocks():
    for name, base in (("resonance_block", (140, 96, 214)), ("charged_resonance_block", (186, 138, 255))):
        rng = seeded(name)
        ramp = ramp_from(base)
        seeds = []
        for _ in range(7):
            seeds.append((rng.uniform(0, 16), rng.uniform(0, 16), rng.uniform(0, 6.28)))
        cell = [[0] * 16 for _ in range(16)]
        for y in range(16):
            for x in range(16):
                cell[y][x] = min(range(len(seeds)), key=lambda i: (seeds[i][0] - x) ** 2 + (seeds[i][1] - y) ** 2)
        canvas = Canvas(size=16)
        for y in range(16):
            for x in range(16):
                i = cell[y][x]
                sx, sy, angle = seeds[i]
                lit = 0.5 + 0.5 * (-(sx - x) * 0.05 - (sy - y) * 0.05) + 0.35 * (0.5 + 0.5 * __import__("math").cos(angle - 0.8))
                step = round(max(0.0, min(1.0, lit)) * 3) + (0 if "charged" in name else 0)
                canvas.put(x, y, ramp[max(0, min(3, step))])
        for y in range(16):
            for x in range(16):
                for nx, ny in ((x + 1, y), (x, y + 1)):
                    if nx < 16 and ny < 16 and cell[ny][nx] != cell[y][x]:
                        canvas.put(x, y, ramp[0])
        for x, y in ((rng.randrange(2, 14), rng.randrange(2, 14)) for _ in range(5)):
            canvas.put(x, y, ramp[4])
        canvas.save(BLOCK / f"{name}.png")


def emitter_top():
    canvas = Canvas(load("brass_plate"))
    for (x, y), color in zip(((2, 2), (13, 2), (2, 13)), WAVELENGTH.values()):
        canvas.put(x, y, color)
        canvas.put(x + 1, y, mix(color, (40, 20, 10), 0.5))
    canvas.put(13, 13, (255, 252, 240))
    canvas.put(12, 13, (150, 140, 120))
    canvas.save(BLOCK / "emitter_top.png")


# ---------------------------------------------------------------- items

def brass_nugget():
    canvas = Canvas()
    rng = seeded("nugget")
    outline = OUTLINE
    shape = {5: (6, 9), 6: (5, 10), 7: (5, 11), 8: (5, 10), 9: (6, 10), 10: (7, 9)}
    for y, (x0, x1) in shape.items():
        for x in range(x0, x1 + 1):
            step = 3 - (1 if (x - 5) + (y - 5) > 6 else 0) + (1 if x + y < 12 else 0)
            canvas.put(x, y, BRASS[max(1, min(4, step))])
        canvas.put(x0 - 1, y, outline)
        canvas.put(x1 + 1, y, outline)
    for x in range(6, 10):
        canvas.put(x, 4, outline)
    for x in range(7, 9):
        canvas.put(x, 11, outline)
    canvas.put(6, 6, BRASS[5])
    canvas.put(7, 6, BRASS[4])
    canvas.put(9, 9, BRASS[1])
    canvas.put(8, 10, BRASS[0])
    scuffs(canvas, rng, 3, 5, 11)
    canvas.save(ITEM / "brass_nugget.png")


def brass_plate_item():
    canvas = Canvas()
    for y in range(4, 12):
        for x in range(3, 13):
            canvas.put(x, y, BRASS[2 if y > 5 else 3])
    for x in range(3, 13):
        canvas.put(x, 3, OUTLINE)
        canvas.put(x, 12, OUTLINE)
        canvas.put(x, 4, BRASS[4])
        canvas.put(x, 11, BRASS[1])
    for y in range(4, 12):
        canvas.put(2, y, OUTLINE)
        canvas.put(13, y, OUTLINE)
    for x, y in ((4, 5), (11, 5), (4, 10), (11, 10)):
        canvas.put(x, y, BRASS[0])
    canvas.put(7, 7, BRASS[4])
    canvas.put(8, 8, BRASS[1])
    canvas.save(ITEM / "brass_plate.png")


def brass_gear():
    canvas = Canvas()
    cx = cy = 7.5
    import math
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            angle = math.atan2(y - cy, x - cx)
            tooth = d < 6.4 and abs(math.sin(angle * 4)) > 0.82
            if (1.7 < d < 4.6) or tooth:
                canvas.put(x, y, BRASS[4] if x + y < 13 else BRASS[2] if x + y < 17 else BRASS[1])
    for y in range(16):
        for x in range(16):
            if canvas.get(x, y)[3] == 0:
                for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                    if 0 <= nx < 16 and 0 <= ny < 16 and canvas.get(nx, ny)[3] and canvas.get(nx, ny)[:3] != OUTLINE:
                        canvas.put(x, y, OUTLINE)
                        break
    canvas.put(5, 5, BRASS[5])
    canvas.save(ITEM / "brass_gear.png")


def optical_fibre():
    canvas = Canvas()
    ramp = ramp_from((200, 232, 240))
    for i in range(12):
        x, y = 2 + i, 12 - i
        canvas.put(x, y, ramp[2])
        canvas.put(x, y - 1, ramp[3] if i % 3 else ramp[4])
        canvas.put(x + 1, y, ramp[1])
        canvas.put(x - 1, y, OUTLINE if False else ramp[0])
    canvas.put(13, 2, (255, 255, 255))
    canvas.put(2, 13, ramp[4])
    canvas.save(ITEM / "optical_fibre.png")


def resonance_dust():
    canvas = Canvas()
    rng = seeded("dust")
    ramp = ramp_from((176, 130, 240))
    for y in range(5, 12):
        for x in range(4, 12):
            d = ((x - 7.5) ** 2 + (y - 8.5) ** 2) ** 0.5
            if d < 3.3 + rng.random() * 1.2 - (y - 8) * 0.12:
                canvas.put(x, y, ramp[1 + int((8 - y) / 3 + (rng.random() * 1.6)) % 4])
    for x, y in ((3, 4), (12, 5), (11, 12), (5, 12)):
        canvas.put(x, y, ramp[4])
    canvas.save(ITEM / "resonance_dust.png")


def prism_shard():
    canvas = Canvas()
    ramp = ramp_from((190, 170, 220))
    outline = (52, 38, 74)
    rows = {2: (7, 8), 3: (6, 9), 4: (6, 10), 5: (5, 10), 6: (5, 11), 7: (5, 11), 8: (6, 11), 9: (6, 10), 10: (7, 10), 11: (7, 9), 12: (8, 9)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            face = 3 if x < (x0 + x1) / 2 else 1
            if x == x0:
                face = 4
            canvas.put(x, y, ramp[face])
        canvas.put(x0 - 1, y, outline)
        canvas.put(x1 + 1, y, outline)
    canvas.put(7, 1, outline)
    canvas.put(8, 1, outline)
    canvas.put(8, 13, outline)
    canvas.put(9, 13, outline)
    canvas.put(7, 3, (255, 255, 255))
    canvas.put(6, 5, ramp[4])
    canvas.put(9, 9, ramp[0])
    canvas.save(ITEM / "prism_shard.png")


def lens_blank():
    canvas = Canvas()
    ramp = ramp_from((150, 196, 226))
    outline = (40, 64, 96)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d <= 5.6:
                value = 0.55 + 0.35 * (1 - d / 5.6) - 0.28 * ((x + y) / 30.0)
                canvas.put(x, y, dithered(ramp, value, x, y), 235)
            elif d <= 6.6:
                canvas.put(x, y, outline)
    for x, y in ((4, 5), (5, 4), (6, 4), (4, 6)):
        canvas.put(x, y, (255, 255, 255))
    for x, y in ((10, 11), (11, 10), (9, 11)):
        canvas.put(x, y, ramp[0])
    canvas.save(ITEM / "lens_blank.png")


def light_meter():
    canvas = Canvas()
    for y in range(2, 14):
        for x in range(4, 12):
            canvas.put(x, y, BRASS[2 + (1 if x < 6 else 0) - (1 if x > 9 else 0)])
    for x in range(4, 12):
        canvas.put(x, 2, OUTLINE)
        canvas.put(x, 13, OUTLINE)
        canvas.put(x, 3, BRASS[4])
    for y in range(2, 14):
        canvas.put(3, y, OUTLINE)
        canvas.put(12, y, OUTLINE)
    for y in range(4, 8):
        for x in range(5, 11):
            canvas.put(x, y, (24, 28, 40))
    for x in range(5, 11):
        canvas.put(x, 4, (60, 68, 90))
    for x, y, color in ((6, 6, (255, 74, 46)), (7, 6, (255, 233, 184)), (8, 6, (155, 92, 255))):
        canvas.put(x, y, color)
    canvas.put(7, 5, (255, 255, 255))
    canvas.put(6, 9, BRASS[0])
    canvas.put(7, 9, BRASS[0])
    canvas.put(9, 10, BRASS[5])
    canvas.put(9, 11, BRASS[4])
    canvas.save(ITEM / "light_meter.png")


def main():
    BLOCK.mkdir(parents=True, exist_ok=True)
    ITEM.mkdir(parents=True, exist_ok=True)
    lamps()
    lamp_frame((255, 214, 120), 1.0, "brass_lamp")
    retro_reflector()
    gate()
    amplifier()
    filter_glass()
    fibre_cable()
    timer_faces()
    cannon_faces()
    mirrors()
    brass_block()
    cut_brass()
    brass_pillar()
    resonance_blocks()
    emitter_top()
    brass_nugget()
    brass_plate_item()
    brass_gear()
    optical_fibre()
    resonance_dust()
    prism_shard()
    lens_blank()
    light_meter()


if __name__ == "__main__":
    main()
