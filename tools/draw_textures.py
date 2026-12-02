"""Draws the block textures of the brass family and restyles the rest so everything sits next to vanilla blocks.

Run from the repository root:  python tools/draw_textures.py
Needs Pillow. Output is deterministic (fixed seeds). Vanilla textures are built from a handful of flat tones with random
speckle and a one pixel lit edge, so that is what this does: no gradients, no dithering patterns, muted colours.
"""
import colorsys
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/spectra/textures"
BLOCK = ROOT / "block"
ITEM = ROOT / "item"

BRASS = [(78, 54, 28), (112, 78, 38), (146, 106, 50), (176, 134, 68), (204, 164, 94)]
DARK = (38, 28, 22)

LAMPS = {
    "photon_lamp_off": ((140, 128, 96), 0.15),
    "photon_lamp_dim": ((230, 200, 120), 0.55),
    "photon_lamp_bright": ((250, 232, 160), 1.0),
    "grow_lamp_off": ((92, 66, 112), 0.15),
    "grow_lamp_on": ((184, 120, 236), 0.95),
    "brass_lamp": ((250, 214, 120), 1.0),
}
PHOTON = {
    "white": (246, 240, 228), "infrared": (236, 84, 58), "visible": (240, 218, 160), "ultraviolet": (150, 100, 240),
    "warm": (240, 160, 120), "cold": (196, 168, 214), "magenta": (200, 90, 150),
}
WAVELENGTH = {"infrared": (236, 84, 58), "visible": (240, 218, 160), "ultraviolet": (150, 100, 240)}


def seeded(name):
    return random.Random(sum(ord(c) * (i + 1) for i, c in enumerate(name)))


def scale(color, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in color)


def blend(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


class Tile:
    def __init__(self):
        self.image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
        self.px = self.image.load()

    def put(self, x, y, color):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[x, y] = (*color, 255)

    def rect(self, x0, y0, x1, y1, color):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(x, y, color)

    def speckle(self, x0, y0, x1, y1, tones, rng):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(x, y, rng.choice(tones))

    def save(self, path):
        self.image.save(path)


def plate(name, rivets=True):
    """Brass casing: speckled face, lit top and left edge, shaded bottom and right edge, a rivet in each corner."""
    rng = seeded(name)
    tile = Tile()
    tile.speckle(0, 0, 16, 16, [BRASS[2], BRASS[2], BRASS[2], BRASS[2], BRASS[3], BRASS[3], BRASS[1]], rng)
    for i in range(16):
        tile.put(i, 0, rng.choice([BRASS[3], BRASS[4]]))
        tile.put(0, i, rng.choice([BRASS[3], BRASS[4]]))
        tile.put(i, 15, rng.choice([BRASS[0], BRASS[1]]))
        tile.put(15, i, rng.choice([BRASS[0], BRASS[1]]))
    tile.put(0, 15, BRASS[1])
    tile.put(15, 0, BRASS[3])
    if rivets:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            tile.put(x, y, BRASS[4])
            tile.put(x + 1, y + 1, BRASS[0])
    return tile


def inset(tile, x0, y0, x1, y1):
    """One pixel dark outline with a lit lower edge, around the area x0..x1, y0..y1 (exclusive end)."""
    tile.rect(x0 - 1, y0 - 1, x1 + 1, y1 + 1, DARK)
    for x in range(x0 - 1, x1 + 1):
        tile.put(x, y1, BRASS[3])


def glass_window(tile, color, glow, rng):
    deep = scale(color, 0.35 + 0.35 * glow)
    mid = scale(color, 0.55 + 0.4 * glow)
    bright = scale(color, 0.75 + 0.25 * glow)
    inset(tile, 4, 4, 12, 12)
    for y in range(4, 12):
        for x in range(4, 12):
            edge = min(x - 4, 11 - x, y - 4, 11 - y)
            tone = deep if edge == 0 else mid if edge == 1 else bright
            if glow < 0.3:
                tone = deep if edge == 0 else mid
            elif rng.random() < 0.12:
                tone = mid if tone == bright else bright
            tile.put(x, y, tone)
    tile.put(5, 5, blend(color, (255, 255, 255), 0.55 if glow > 0.3 else 0.2))


def lamp(name, color, glow):
    rng = seeded(name)
    tile = plate(name)
    glass_window(tile, color, glow, rng)
    tile.save(BLOCK / f"{name}.png")


def lamps():
    for name, (color, glow) in LAMPS.items():
        lamp(name, color, glow)
    for key, color in PHOTON.items():
        lamp(f"photon_{key}_dim", color, 0.5)
        lamp(f"photon_{key}_bright", color, 1.0)
    for key, color in WAVELENGTH.items():
        lamp(f"filter_glass_{key}", color, 0.7)


def disc(tile, cx, cy, radius, color):
    for y in range(16):
        for x in range(16):
            if (x - cx) ** 2 + (y - cy) ** 2 <= radius * radius:
                tile.put(x, y, color)


def brass_family():
    rng = seeded("brass_block")
    tile = Tile()
    tile.speckle(0, 0, 16, 16, [BRASS[2], BRASS[3], BRASS[3], BRASS[4], BRASS[2], BRASS[1]], rng)
    for i in range(16):
        tile.put(i, 0, BRASS[4])
        tile.put(0, i, BRASS[4])
        tile.put(i, 15, BRASS[1])
        tile.put(15, i, BRASS[1])
    tile.save(BLOCK / "brass_block.png")

    rng = seeded("cut_brass")
    tile = Tile()
    tile.speckle(0, 0, 16, 16, [BRASS[2], BRASS[3], BRASS[3], BRASS[2], BRASS[4], BRASS[1]], rng)
    for i in range(16):
        for line in (0, 7, 8, 15):
            tile.put(i, line, BRASS[1] if line in (7, 15) else BRASS[4])
            tile.put(line, i, BRASS[1] if line in (7, 15) else BRASS[4])
    tile.put(7, 7, BRASS[0])
    tile.put(15, 15, BRASS[0])
    tile.save(BLOCK / "cut_brass.png")

    rng = seeded("brass_pillar")
    tile = Tile()
    tile.speckle(0, 0, 16, 16, [BRASS[2], BRASS[3], BRASS[2], BRASS[1]], rng)
    for y in range(16):
        for x in (0, 15):
            tile.put(x, y, BRASS[0])
        for x in (1, 8, 14):
            tile.put(x, y, BRASS[4] if x == 1 else BRASS[1])
        tile.put(2, y, BRASS[3])
        tile.put(9, y, BRASS[3])
    tile.save(BLOCK / "brass_pillar.png")

    rng = seeded("brass_pillar_top")
    tile = Tile()
    tile.speckle(0, 0, 16, 16, [BRASS[2], BRASS[3], BRASS[2]], rng)
    tile.rect(0, 0, 16, 1, BRASS[0])
    tile.rect(0, 15, 16, 16, BRASS[0])
    tile.rect(0, 0, 1, 16, BRASS[0])
    tile.rect(15, 0, 16, 16, BRASS[0])
    inset(tile, 4, 4, 12, 12)
    tile.speckle(4, 4, 12, 12, [BRASS[1], BRASS[2]], rng)
    tile.save(BLOCK / "brass_pillar_top.png")

    plate("brass").save(BLOCK / "brass.png")
    plate("brass_plate", rivets=False).save(BLOCK / "brass_plate.png")


def gates():
    tile = plate("gate_open")
    rng = seeded("gate_open")
    inset(tile, 5, 3, 11, 13)
    tile.speckle(5, 3, 11, 13, [(250, 214, 120), (250, 214, 120), (232, 184, 96)], rng)
    tile.rect(7, 3, 9, 13, (255, 240, 190))
    tile.save(BLOCK / "gate_open.png")

    tile = plate("gate_closed")
    inset(tile, 4, 3, 12, 13)
    tile.rect(4, 3, 12, 13, (46, 34, 26))
    for top in (4, 7, 10):
        tile.rect(4, top, 12, top + 2, BRASS[1])
        tile.rect(4, top, 12, top + 1, BRASS[3])
    tile.put(11, 12, (190, 70, 44))
    tile.save(BLOCK / "gate_closed.png")


def amplifier():
    for state in ("off", "on"):
        rng = seeded("amp" + state)
        tile = plate("amp" + state)
        base = (110, 76, 176) if state == "off" else (176, 124, 240)
        inset(tile, 4, 4, 12, 12)
        tile.rect(4, 4, 12, 12, scale(base, 0.4))
        for y in range(4, 12):
            for x in range(4, 12):
                distance = abs(x - 7.5) + abs(y - 7.5)
                if distance <= 4:
                    tile.put(x, y, scale(base, 0.7) if distance > 2.5 else base if distance > 1 else blend(base, (255, 255, 255), 0.6 if state == "on" else 0.3))
        tile.save(BLOCK / f"amplifier_{state}.png")


def cannon():
    for state in ("off", "on"):
        tile = plate("cannon" + state)
        inset(tile, 4, 4, 12, 12)
        tile.rect(4, 4, 12, 12, (46, 34, 26))
        disc(tile, 7.5, 7.5, 3.6, BRASS[1])
        disc(tile, 7.5, 7.5, 2.6, (40, 30, 26))
        inner = (226, 66, 42) if state == "on" else (92, 40, 34)
        disc(tile, 7.5, 7.5, 1.6, inner)
        if state == "on":
            tile.put(7, 7, (255, 214, 160))
            tile.put(8, 7, (255, 214, 160))
        tile.save(BLOCK / f"cannon_{state}.png")


def timer():
    sweeps = {"off": [(7, 7), (7, 8)], "wait": [(7, 7), (8, 6), (9, 5)], "on": [(7, 7), (7, 6), (7, 5), (7, 4)]}
    for state in ("off", "wait", "on"):
        tile = plate("timer" + state)
        lit = state != "off"
        face = (236, 190, 96) if lit else (60, 48, 38)
        mark = (255, 236, 170) if lit else (110, 90, 66)
        inset(tile, 4, 4, 12, 12)
        tile.rect(4, 4, 12, 12, scale(face, 0.55))
        for step in range(8):
            angle = step / 8.0 * 2 * math.pi
            tile.put(round(7.5 + 3.2 * math.sin(angle)), round(7.5 - 3.2 * math.cos(angle)), mark)
        for x, y in sweeps[state]:
            tile.put(x, y, face if not lit else (255, 250, 220))
        tile.save(BLOCK / f"timer_{state}.png")


def fibre_and_retro():
    rng = seeded("fibre_end")
    tile = plate("fibre_end")
    inset(tile, 4, 4, 12, 12)
    tile.rect(4, 4, 12, 12, (40, 54, 62))
    disc(tile, 7.5, 7.5, 3.4, (150, 196, 214))
    for y in range(16):
        for x in range(16):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 11.6 and rng.random() < 0.3:
                tile.put(x, y, (222, 244, 252))
    tile.save(BLOCK / "fibre_end.png")

    rng = seeded("fibre_side")
    tile = Tile()
    tile.speckle(0, 0, 16, 16, [BRASS[1], BRASS[2], BRASS[1]], rng)
    for x in (2, 5, 8, 11):
        for y in range(16):
            tile.put(x, y, (222, 244, 252) if (y + x) % 5 else (150, 196, 214))
            tile.put(x + 1, y, (96, 132, 150))
    for y in (3, 12):
        tile.rect(0, y, 16, y + 1, BRASS[3])
        tile.rect(0, y + 1, 16, y + 2, BRASS[0])
    tile.save(BLOCK / "fibre_side.png")

    rng = seeded("retro")
    tile = plate("retro")
    inset(tile, 3, 3, 13, 13)
    for cy in range(3):
        for cx in range(3):
            x0, y0 = 3 + cx * 3 + (1 if cx else 0), 3 + cy * 3 + (1 if cy else 0)
            tile.rect(x0, y0, x0 + 3, y0 + 3, rng.choice([(176, 184, 196), (156, 164, 178)]))
            tile.put(x0, y0, (228, 234, 242))
    tile.save(BLOCK / "retro_reflector.png")


def cap_saturation(color, limit):
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in color))
    return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h, min(s, limit), v))


def restyle(path, colors, limit=0.62):
    """Caps the saturation and collapses the image to a few flat tones, keeping the alpha channel."""
    source = Image.open(path).convert("RGBA")
    alpha = source.getchannel("A")
    flat = source.convert("RGB").quantize(colors=colors, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert("RGB")
    out = Image.new("RGBA", source.size)
    px, ap, fp = out.load(), alpha.load(), flat.load()
    for y in range(source.height):
        for x in range(source.width):
            px[x, y] = (*cap_saturation(fp[x, y], limit), ap[x, y])
    out.save(path)


def restyle_rest():
    keep = {"brass", "brass_block", "brass_plate", "brass_pillar", "brass_pillar_top", "cut_brass", "gate_open", "gate_closed",
            "amplifier_off", "amplifier_on", "cannon_off", "cannon_on", "fibre_end", "fibre_side", "retro_reflector"}
    drawn = set(LAMPS) | {f"photon_{k}_{s}" for k in PHOTON for s in ("dim", "bright")} | {f"filter_glass_{k}" for k in WAVELENGTH}
    drawn |= {f"timer_{s}" for s in ("off", "wait", "on")}
    for path in sorted(BLOCK.glob("*.png")):
        if path.stem not in keep and path.stem not in drawn:
            restyle(path, 7)
    for path in sorted(ITEM.glob("*.png")):
        restyle(path, 9)


def main():
    brass_family()
    lamps()
    gates()
    amplifier()
    cannon()
    timer()
    fibre_and_retro()
    restyle_rest()


if __name__ == "__main__":
    main()
