"""Builds the textures added after 1.0.0 from the original pixel art.

Run from the repository root:  python tools/generate_textures.py
Needs Pillow. Existing base textures are only read, never overwritten.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/spectra/textures"
BLOCK = ROOT / "block"
ITEM = ROOT / "item"

BRASS_DARK = (122, 78, 24, 255)
BRASS_MID = (190, 132, 38, 255)
BRASS_LIGHT = (236, 182, 66, 255)
BRASS_SHINE = (255, 228, 138, 255)
OUTLINE = (66, 42, 14, 255)

WAVELENGTH_TINT = {
    "infrared": (255, 74, 46),
    "visible": (255, 233, 184),
    "ultraviolet": (155, 92, 255),
}


def load(name):
    return Image.open(BLOCK / f"{name}.png").convert("RGBA")


def tint(image, color, amount):
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            px[x, y] = (
                round(r + (color[0] - r) * amount),
                round(g + (color[1] - g) * amount),
                round(b + (color[2] - b) * amount),
                a,
            )
    return out


def shade(image, factor):
    out = image.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            px[x, y] = (min(255, round(r * factor)), min(255, round(g * factor)), min(255, round(b * factor)), a)
    return out


def fill(image, box, color):
    px = image.load()
    for y in range(box[1], box[3]):
        for x in range(box[0], box[2]):
            px[x, y] = color


def brass_block():
    image = load("brass")
    px = image.load()
    for i in range(16):
        for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
            r, g, b, a = px[x, y]
            px[x, y] = (round(r * 0.72), round(g * 0.72), round(b * 0.72), a)
    for i in range(1, 15):
        px[i, 1] = BRASS_LIGHT
        px[1, i] = BRASS_LIGHT
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        px[x, y] = BRASS_SHINE
        px[x + 1 if x < 8 else x - 1, y] = BRASS_DARK
    image.save(BLOCK / "brass_block.png")


def mirrors():
    base = load("mirror_surface")
    split = base.copy()
    px = split.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if (x // 2 + y // 2) % 2 == 0:
                px[x, y] = (r, g, b, round(a * 0.35))
    split.save(BLOCK / "splitter_surface.png")
    for name, color in WAVELENGTH_TINT.items():
        tint(base, color, 0.5).save(BLOCK / f"dichroic_{name}.png")


def amplifier():
    for state, boost in (("off", 0.0), ("on", 1.0)):
        image = load("brass_plate")
        core = load("amethyst_core").crop((4, 4, 12, 12))
        if boost:
            core = tint(core, (255, 255, 255), 0.35)
        image.paste(core, (4, 4))
        px = image.load()
        ring = (240, 200, 255, 255) if boost else (86, 58, 110, 255)
        for i in range(3, 13):
            px[i, 3] = ring
            px[i, 12] = ring
            px[3, i] = ring
            px[12, i] = ring
        image.save(BLOCK / f"amplifier_{state}.png")


def gate():
    for state in ("open", "closed"):
        image = load("brass")
        px = image.load()
        if state == "open":
            fill(image, (6, 2, 10, 14), (24, 18, 12, 255))
            fill(image, (7, 3, 9, 13), (255, 238, 176, 255))
        else:
            for y in range(3, 14, 3):
                fill(image, (2, y, 14, y + 2), BRASS_DARK)
                fill(image, (2, y, 14, y + 1), OUTLINE)
            fill(image, (2, 2, 3, 14), OUTLINE)
            fill(image, (13, 2, 14, 14), OUTLINE)
        image.save(BLOCK / f"gate_{state}.png")


def frame(inner, name):
    image = load("brass")
    fill(image, (2, 2, 14, 14), inner)
    px = image.load()
    for i in range(2, 14):
        px[i, 2] = tuple(min(255, round(c * 1.2)) for c in inner[:3]) + (255,)
        px[2, i] = px[i, 2]
    px[3, 3] = (255, 255, 255, 255)
    image.save(BLOCK / f"{name}.png")


def lamps():
    frame((176, 160, 112, 255), "photon_lamp_off")
    frame((252, 226, 140, 255), "photon_lamp_dim")
    frame((255, 250, 212, 255), "photon_lamp_bright")
    frame((92, 60, 128, 255), "grow_lamp_off")
    frame((196, 128, 255, 255), "grow_lamp_on")


LAMP_COLORS = {
    "white": (255, 248, 240),
    "infrared": (255, 74, 46),
    "visible": (255, 233, 184),
    "ultraviolet": (155, 92, 255),
    "warm": (255, 156, 116),
    "cold": (205, 166, 220),
    "magenta": (205, 83, 152),
}


def lamp_colors():
    for name, rgb in LAMP_COLORS.items():
        dim = tuple(round(c * 0.62) for c in rgb) + (255,)
        bright = tuple(min(255, round(c * 0.8 + 60)) for c in rgb) + (255,)
        frame(dim, f"photon_{name}_dim")
        frame(bright, f"photon_{name}_bright")


def emitter_top():
    image = load("brass_plate")
    px = image.load()
    for (x, y), color in zip(((2, 2), (13, 2), (2, 13), (13, 13)), WAVELENGTH_TINT.values()):
        px[x, y] = color + (255,)
    px[13, 13] = (255, 255, 255, 255)
    image.save(BLOCK / "emitter_top.png")


class Sprite:
    def __init__(self):
        self.image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        self.px = self.image.load()

    def dot(self, x, y, color):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[x, y] = color

    def line(self, points, color):
        for x, y in points:
            self.dot(x, y, color)

    def save(self, name):
        self.image.save(ITEM / f"{name}.png")


def brass_nugget():
    s = Sprite()
    blob = [(7, 6), (8, 6), (9, 6), (6, 7), (7, 7), (8, 7), (9, 7), (10, 7), (6, 8), (7, 8), (8, 8), (9, 8), (10, 8), (7, 9), (8, 9), (9, 9)]
    s.line([(x, y + 1) for x, y in blob], OUTLINE)
    s.line(blob, BRASS_MID)
    s.line([(7, 7), (8, 7), (7, 8)], BRASS_LIGHT)
    s.dot(7, 7, BRASS_SHINE)
    s.line([(9, 9), (10, 8), (8, 9)], BRASS_DARK)
    s.save("brass_nugget")


def prism_shard():
    s = Sprite()
    outline = (58, 44, 78, 255)
    body = (168, 150, 196, 255)
    light = (214, 204, 236, 255)
    dark = (112, 94, 142, 255)
    rows = {3: (7, 8), 4: (6, 9), 5: (6, 10), 6: (5, 10), 7: (5, 11), 8: (5, 11), 9: (6, 11), 10: (6, 10), 11: (7, 10), 12: (8, 9)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            s.dot(x, y, body)
        s.dot(x0 - 1, y, outline)
        s.dot(x1 + 1, y, outline)
    s.line([(7, 2), (8, 2), (8, 13), (9, 13)], outline)
    s.line([(7, 4), (6, 5), (6, 6), (6, 7)], light)
    s.line([(10, 8), (10, 9), (9, 10), (9, 11)], dark)
    s.dot(7, 5, (255, 255, 255, 255))
    s.save("prism_shard")


def lens_blank():
    s = Sprite()
    rim = (232, 238, 244, 255)
    glass = (170, 206, 226, 200)
    edge = (70, 96, 120, 255)
    for y in range(16):
        for x in range(16):
            d = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d <= 30:
                s.dot(x, y, glass)
            if 22 < d <= 30:
                s.dot(x, y, rim)
            if 30 < d <= 38:
                s.dot(x, y, edge)
    s.line([(5, 5), (6, 4), (5, 6)], (255, 255, 255, 255))
    s.save("lens_blank")


def light_meter():
    s = Sprite()
    s.line([(x, y) for x in range(4, 12) for y in (2, 13)], OUTLINE)
    s.line([(x, y) for y in range(2, 14) for x in (4, 11)], OUTLINE)
    for y in range(3, 13):
        for x in range(5, 11):
            s.dot(x, y, BRASS_MID)
    for x in range(5, 11):
        s.dot(x, 3, BRASS_LIGHT)
    for x in range(6, 10):
        for y in range(4, 8):
            s.dot(x, y, (30, 34, 44, 255))
    s.line([(6, 4), (7, 5), (8, 6)], (255, 233, 184, 255))
    s.dot(9, 4, (255, 74, 46, 255))
    s.dot(6, 7, (155, 92, 255, 255))
    s.line([(6, 10), (7, 10)], BRASS_DARK)
    s.line([(9, 10), (9, 11)], BRASS_SHINE)
    s.save("light_meter")


def main():
    BLOCK.mkdir(parents=True, exist_ok=True)
    ITEM.mkdir(parents=True, exist_ok=True)
    brass_block()
    mirrors()
    amplifier()
    gate()
    lamps()
    lamp_colors()
    emitter_top()
    brass_nugget()
    prism_shard()
    lens_blank()
    light_meter()


if __name__ == "__main__":
    main()
