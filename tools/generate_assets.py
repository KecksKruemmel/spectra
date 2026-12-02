"""Writes the model, blockstate, loot, recipe and language files for the blocks and items added after 1.0.0.

Run from the repository root:  python tools/generate_assets.py
Hand-written files from 1.0.0 are left alone, except the shared tag lists and the language files,
which are merged in place.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = ROOT / "assets/spectra"
DATA = ROOT / "data/spectra"

WAVELENGTHS = ["infrared", "visible", "ultraviolet"]
MODES = ["white", "infrared", "visible", "ultraviolet"]
EYE = {"white": "sensor_eye_all", "infrared": "sensor_eye_infrared", "visible": "sensor_eye_visible", "ultraviolet": "sensor_eye_ultraviolet"}
FACING_Y = {"north": 0, "east": 90, "south": 180, "west": 270}

BLOCKS = [
    "spectral_emitter", "beam_splitter", "dichroic_mirror", "beam_amplifier", "light_gate",
    "photon_lamp", "grow_lamp", "brass_block", "optical_glass",
    "cut_brass", "brass_pillar", "resonance_block", "charged_resonance_block",
    "filter_glass", "fibre_cable", "beam_timer", "laser_cannon", "retro_reflector", "brass_lamp",
]

ITEM_MODEL = {
    "spectral_emitter": "spectral_emitter_white",
    "beam_splitter": "beam_splitter",
    "dichroic_mirror": "dichroic_mirror_visible",
    "beam_amplifier": "beam_amplifier_off",
    "light_gate": "light_gate_open",
    "photon_lamp": "photon_lamp_off",
    "grow_lamp": "grow_lamp_off",
    "brass_block": "brass_block",
    "optical_glass": "optical_glass",
    "cut_brass": "cut_brass",
    "brass_pillar": "brass_pillar",
    "resonance_block": "resonance_block",
    "charged_resonance_block": "charged_resonance_block",
    "filter_glass": "filter_glass_visible",
    "fibre_cable": "fibre_cable",
    "beam_timer": "beam_timer_off",
    "laser_cannon": "laser_cannon_off",
    "retro_reflector": "retro_reflector",
    "brass_lamp": "brass_lamp",
}

FLAT_ITEMS = {
    "brass_nugget": "minecraft:item/generated",
    "prism_shard": "minecraft:item/generated",
    "lens_blank": "minecraft:item/generated",
    "light_meter": "minecraft:item/handheld",
    "brass_plate": "minecraft:item/generated",
    "brass_gear": "minecraft:item/generated",
    "optical_fibre": "minecraft:item/generated",
    "resonance_dust": "minecraft:item/generated",
}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def model(name, **fields):
    write(ASSETS / "models/block" / f"{name}.json", fields)


def cube(name, texture):
    model(name, parent="minecraft:block/cube_all", textures={"all": f"spectra:block/{texture}"})


def variant(model_name, y=0):
    entry = {"model": f"spectra:block/{model_name}"}
    if y:
        entry["y"] = y
    return entry


def mirror_variants(straight, diagonal):
    result = {}
    for rotation in range(8):
        y = (rotation // 2) * 90
        result[f"rotation={rotation}"] = variant(diagonal if rotation % 2 else straight, y)
    return result


def models_and_states():
    for mode in MODES:
        model(f"spectral_emitter_{mode}", parent="spectra:block/solar_collector",
              textures={"cell": "spectra:block/emitter_top", "lens": f"spectra:block/{EYE[mode]}"})
    write(ASSETS / "blockstates/spectral_emitter.json", {"variants": {
        f"facing={facing},mode={mode}": variant(f"spectral_emitter_{mode}", y)
        for facing, y in FACING_Y.items() for mode in MODES
    }})

    for suffix in ("", "_diagonal"):
        model(f"beam_splitter{suffix}", parent=f"spectra:block/brass_mirror{suffix}",
              textures={"mirror": "spectra:block/splitter_surface"})
        for wavelength in WAVELENGTHS:
            model(f"dichroic_mirror_{wavelength}{suffix}", parent=f"spectra:block/brass_mirror{suffix}",
                  textures={"mirror": f"spectra:block/dichroic_{wavelength}"})
    write(ASSETS / "blockstates/beam_splitter.json", {"variants": mirror_variants("beam_splitter", "beam_splitter_diagonal")})
    dichroic = {}
    for wavelength in WAVELENGTHS:
        for rotation in range(8):
            y = (rotation // 2) * 90
            name = f"dichroic_mirror_{wavelength}" + ("_diagonal" if rotation % 2 else "")
            dichroic[f"filter={wavelength},rotation={rotation}"] = variant(name, y)
    write(ASSETS / "blockstates/dichroic_mirror.json", {"variants": dichroic})

    cube("beam_amplifier_off", "amplifier_off")
    cube("beam_amplifier_on", "amplifier_on")
    write(ASSETS / "blockstates/beam_amplifier.json", {"variants": {
        "powered=false": variant("beam_amplifier_off"),
        "powered=true": variant("beam_amplifier_on"),
    }})

    cube("light_gate_open", "gate_open")
    cube("light_gate_closed", "gate_closed")
    write(ASSETS / "blockstates/light_gate.json", {"variants": {
        "powered=false": variant("light_gate_open"),
        "powered=true": variant("light_gate_closed"),
    }})

    cube("photon_lamp_off", "photon_lamp_off")
    cube("photon_lamp_dim", "photon_lamp_dim")
    cube("photon_lamp_bright", "photon_lamp_bright")
    lamp = {}
    for level in range(16):
        name = "photon_lamp_off" if level == 0 else "photon_lamp_dim" if level < 8 else "photon_lamp_bright"
        lamp[f"level={level}"] = variant(name)
    write(ASSETS / "blockstates/photon_lamp.json", {"variants": lamp})

    cube("grow_lamp_off", "grow_lamp_off")
    cube("grow_lamp_on", "grow_lamp_on")
    write(ASSETS / "blockstates/grow_lamp.json", {"variants": {
        "lit=false": variant("grow_lamp_off"),
        "lit=true": variant("grow_lamp_on"),
    }})

    cube("brass_block", "brass_block")
    write(ASSETS / "blockstates/brass_block.json", {"variants": {"": variant("brass_block")}})
    cube("optical_glass", "optical_glass")
    write(ASSETS / "blockstates/optical_glass.json", {"variants": {"": variant("optical_glass")}})


LAMP_COLORS = ["white", "infrared", "visible", "ultraviolet", "warm", "cold", "magenta"]


def orientable(name, front):
    model(name, parent="minecraft:block/orientable", textures={
        "front": f"spectra:block/{front}", "side": "spectra:block/brass", "top": "spectra:block/brass"})


def both_ends(name, texture):
    model(name, parent="minecraft:block/cube", textures={
        "particle": "spectra:block/brass", "front": f"spectra:block/{texture}", "side": "spectra:block/brass",
        "north": "#front", "south": "#front", "east": "#side", "west": "#side", "up": "#side", "down": "#side"})


def directional():
    orientable("photon_lamp_off", "photon_lamp_off")
    for color in LAMP_COLORS:
        orientable(f"photon_lamp_{color}_dim", f"photon_{color}_dim")
        orientable(f"photon_lamp_{color}_bright", f"photon_{color}_bright")
    lamp = {}
    for facing, y in FACING_Y.items():
        for color in LAMP_COLORS:
            for level in range(16):
                name = "photon_lamp_off" if level == 0 else f"photon_lamp_{color}_" + ("dim" if level < 8 else "bright")
                lamp[f"color={color},facing={facing},level={level}"] = variant(name, y)
    write(ASSETS / "blockstates/photon_lamp.json", {"variants": lamp})

    orientable("grow_lamp_off", "grow_lamp_off")
    orientable("grow_lamp_on", "grow_lamp_on")
    write(ASSETS / "blockstates/grow_lamp.json", {"variants": {
        f"facing={facing},lit={lit}": variant("grow_lamp_on" if lit == "true" else "grow_lamp_off", y)
        for facing, y in FACING_Y.items() for lit in ("false", "true")}})

    both_ends("beam_amplifier_off", "amplifier_off")
    both_ends("beam_amplifier_on", "amplifier_on")
    write(ASSETS / "blockstates/beam_amplifier.json", {"variants": {
        f"facing={facing},powered={powered}": variant("beam_amplifier_on" if powered == "true" else "beam_amplifier_off", y)
        for facing, y in FACING_Y.items() for powered in ("false", "true")}})
    both_ends("light_gate_open", "gate_open")
    both_ends("light_gate_closed", "gate_closed")
    write(ASSETS / "blockstates/light_gate.json", {"variants": {
        f"facing={facing},powered={powered}": variant("light_gate_closed" if powered == "true" else "light_gate_open", y)
        for facing, y in FACING_Y.items() for powered in ("false", "true")}})

    face = {side: {"texture": "#brass"} for side in ("north", "east", "south", "west", "up", "down")}
    write(ASSETS / "models/block/optical_sensor.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": "spectra:block/sensor_side", "brass": "spectra:block/brass",
                     "side": "spectra:block/sensor_side", "top": "spectra:block/sensor_top",
                     "eye": "spectra:block/sensor_eye_all"},
        "elements": [
            {"from": [0, 0, 0], "to": [16, 4, 16], "faces": {
                "north": {"texture": "#side"}, "east": {"texture": "#side"}, "south": {"texture": "#side"},
                "west": {"texture": "#side"}, "up": {"texture": "#top"}, "down": {"texture": "#brass"}}},
            {"from": [3, 4, 3], "to": [13, 12, 13], "faces": dict(face, north={"texture": "#eye"})},
        ]})
    write(ASSETS / "blockstates/optical_sensor.json", {"variants": {
        f"facing={facing},mode={mode}": variant(f"optical_sensor_{mode}", y)
        for facing, y in FACING_Y.items() for mode in ("all", "infrared", "visible", "ultraviolet")}})


def decorative():
    for name in ("cut_brass", "resonance_block", "charged_resonance_block"):
        cube(name, name)
        write(ASSETS / "blockstates" / f"{name}.json", {"variants": {"": variant(name)}})
    model("brass_pillar", parent="minecraft:block/cube_column", textures={
        "end": "spectra:block/brass_pillar_top", "side": "spectra:block/brass_pillar"})
    model("brass_pillar_horizontal", parent="minecraft:block/cube_column_horizontal", textures={
        "end": "spectra:block/brass_pillar_top", "side": "spectra:block/brass_pillar"})
    write(ASSETS / "blockstates/brass_pillar.json", {"variants": {
        "axis=y": variant("brass_pillar"),
        "axis=z": {"model": "spectra:block/brass_pillar_horizontal", "x": 90},
        "axis=x": {"model": "spectra:block/brass_pillar_horizontal", "x": 90, "y": 90}}})


def optics_additions():
    for wavelength in WAVELENGTHS:
        cube(f"filter_glass_{wavelength}", f"filter_glass_{wavelength}")
    write(ASSETS / "blockstates/filter_glass.json", {"variants": {
        f"filter={w}": variant(f"filter_glass_{w}") for w in WAVELENGTHS}})

    model("fibre_cable", parent="minecraft:block/cube", textures={
        "particle": "spectra:block/fibre_side", "end": "spectra:block/fibre_end", "side": "spectra:block/fibre_side",
        "north": "#end", "south": "#end", "east": "#side", "west": "#side", "up": "#side", "down": "#side"})
    write(ASSETS / "blockstates/fibre_cable.json", {"variants": {
        f"facing={facing}": variant("fibre_cable", y) for facing, y in FACING_Y.items()}})

    for name in ("off", "wait", "on"):
        orientable(f"beam_timer_{name}", f"timer_{name}")
    timer = {}
    for facing, y in FACING_Y.items():
        for delay in range(1, 5):
            for lit in ("false", "true"):
                for powered in ("false", "true"):
                    name = "on" if powered == "true" else "wait" if lit == "true" else "off"
                    timer[f"delay={delay},facing={facing},lit={lit},powered={powered}"] = variant(f"beam_timer_{name}", y)
    write(ASSETS / "blockstates/beam_timer.json", {"variants": timer})

    for name in ("off", "on"):
        orientable(f"laser_cannon_{name}", f"cannon_{name}")
    write(ASSETS / "blockstates/laser_cannon.json", {"variants": {
        f"facing={facing},powered={powered}": variant("laser_cannon_on" if powered == "true" else "laser_cannon_off", y)
        for facing, y in FACING_Y.items() for powered in ("false", "true")}})


def simple_cubes():
    for name in ("retro_reflector", "brass_lamp"):
        cube(name, name)
        write(ASSETS / "blockstates" / f"{name}.json", {"variants": {"": variant(name)}})


def item_definitions():
    for block, model_name in ITEM_MODEL.items():
        write(ASSETS / "items" / f"{block}.json", {"model": {"type": "minecraft:model", "model": f"spectra:block/{model_name}"}})
    for item, parent in FLAT_ITEMS.items():
        write(ASSETS / "items" / f"{item}.json", {"model": {"type": "minecraft:model", "model": f"spectra:item/{item}"}})
        write(ASSETS / "models/item" / f"{item}.json", {"parent": parent, "textures": {"layer0": f"spectra:item/{item}"}})


def loot_tables():
    for block in BLOCKS:
        write(DATA / "loot_table/blocks" / f"{block}.json", {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1.0,
                "bonus_rolls": 0.0,
                "entries": [{"type": "minecraft:item", "name": f"spectra:{block}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
            "random_sequence": f"spectra:blocks/{block}",
        })


def shaped(name, category, pattern, key, result, count=1):
    write(DATA / "recipe" / f"{name}.json", {
        "type": "minecraft:crafting_shaped", "category": category, "key": key, "pattern": pattern,
        "result": {"count": count, "id": f"spectra:{result}"},
    })


def shapeless(name, category, ingredients, result, count=1):
    write(DATA / "recipe" / f"{name}.json", {
        "type": "minecraft:crafting_shapeless", "category": category, "ingredients": ingredients,
        "result": {"count": count, "id": f"spectra:{result}"},
    })


def recipes():
    brass, nugget, shard, lens = "#c:ingots/brass", "spectra:brass_nugget", "spectra:prism_shard", "spectra:lens_blank"
    shapeless("brass_block", "building", [brass] * 9, "brass_block")
    shapeless("brass_ingot_from_block", "misc", ["spectra:brass_block"], "brass_ingot", 9)
    shapeless("brass_nugget", "misc", [brass], "brass_nugget", 9)
    shapeless("brass_ingot_from_nuggets", "misc", [nugget] * 9, "brass_ingot")
    shapeless("prism_shard", "misc", ["#c:gems/quartz", "#c:gems/amethyst"], "prism_shard", 2)
    shaped("lens_blank", "misc", [" G ", "GNG", " G "], {"G": "#c:glass_blocks/colorless", "N": nugget}, "lens_blank", 2)
    shapeless("brass_plate_from_ingot", "misc", [brass, brass], "brass_plate", 2)
    shaped("brass_gear", "misc", [" P ", "PNP", " P "], {"P": "spectra:brass_plate", "N": nugget}, "brass_gear")
    shapeless("optical_fibre", "misc", ["#c:glass_panes/colorless", shard], "optical_fibre", 4)
    shapeless("resonance_dust", "misc", ["spectra:resonance_crystal"], "resonance_dust", 4)
    shapeless("resonance_crystal_from_dust", "misc", ["spectra:resonance_dust"] * 4, "resonance_crystal")
    shaped("cut_brass", "building", ["BB", "BB"], {"B": brass}, "cut_brass", 4)
    shaped("brass_pillar", "building", ["C", "C"], {"C": "spectra:cut_brass"}, "brass_pillar", 2)
    shaped("resonance_block", "building", ["RR", "RR"], {"R": "spectra:resonance_crystal"}, "resonance_block")
    shaped("charged_resonance_block", "building", ["RR", "RR"], {"R": "spectra:charged_resonance_crystal"}, "charged_resonance_block")
    shaped("light_meter", "equipment", [" L ", "BRB", " B "], {"L": lens, "B": brass, "R": "#c:dusts/redstone"}, "light_meter")
    shaped("spectral_emitter", "redstone", [" F ", "BCB", "BRB"],
           {"F": "spectra:optical_fibre", "B": brass, "C": "spectra:charged_resonance_crystal", "R": "minecraft:redstone_lamp"}, "spectral_emitter")
    shapeless("beam_splitter", "redstone", ["spectra:brass_mirror", shard, shard], "beam_splitter")
    shapeless("dichroic_mirror", "redstone", ["spectra:brass_mirror", lens, shard], "dichroic_mirror")
    shaped("beam_amplifier", "redstone", ["BLB", "RCR", "BGB"],
           {"B": brass, "L": lens, "R": "#c:dusts/redstone", "C": "spectra:charged_resonance_crystal", "G": "spectra:brass_gear"}, "beam_amplifier")
    shaped("light_gate", "redstone", ["BPB", "LRL", "BPB"], {"B": brass, "P": "spectra:brass_plate", "L": lens, "R": "#c:dusts/redstone"}, "light_gate")
    shaped("photon_lamp", "redstone", ["GGG", "GDG", "BBB"],
           {"G": "#c:glass_blocks/colorless", "D": "minecraft:glowstone_dust", "B": brass}, "photon_lamp")
    shaped("grow_lamp", "redstone", ["GGG", "GRG", "BBB"],
           {"G": "#c:glass_blocks/colorless", "R": "spectra:resonance_crystal", "B": brass}, "grow_lamp")
    shapeless("filter_glass", "redstone", ["spectra:optical_glass", shard, "spectra:brass_plate"], "filter_glass", 2)
    shaped("fibre_cable", "redstone", ["FFF", "PPP"], {"F": "spectra:optical_fibre", "P": "spectra:brass_plate"}, "fibre_cable", 3)
    shaped("beam_timer", "redstone", ["BLB", "RKR", "BBB"],
           {"B": brass, "L": lens, "R": "#c:dusts/redstone", "K": "minecraft:clock"}, "beam_timer")
    shaped("laser_cannon", "redstone", ["BLB", "GAG", "PCP"],
           {"B": brass, "L": lens, "G": "spectra:brass_gear", "A": "spectra:beam_amplifier", "P": "spectra:brass_plate",
            "C": "spectra:charged_resonance_crystal"}, "laser_cannon")
    shaped("retro_reflector", "redstone", ["BSB", "SMS", "BSB"], {"B": brass, "S": shard, "M": "spectra:brass_mirror"}, "retro_reflector")
    shaped("brass_lamp", "building", ["BGB", "GDG", "BGB"],
           {"B": brass, "G": "#c:glass_blocks/colorless", "D": "minecraft:glowstone_dust"}, "brass_lamp")
    shapeless("optical_glass", "building", ["#c:glass_blocks/colorless", "#c:gems/quartz"], "optical_glass", 2)


def merge_tag(path, additions):
    data = json.loads(path.read_text(encoding="utf-8"))
    for value in additions:
        if value not in data["values"]:
            data["values"].append(value)
    write(path, data)


def tags():
    merge_tag(ROOT / "data/minecraft/tags/block/mineable/pickaxe.json", [f"spectra:{b}" for b in BLOCKS])
    merge_tag(DATA / "tags/block/beam_transparent.json", ["spectra:optical_glass"])


ENGLISH = {
    "block.spectra.retro_reflector": "Retroreflector",
    "block.spectra.brass_lamp": "Brass Lamp",
    "block.spectra.filter_glass": "Colour Filter Glass",
    "block.spectra.fibre_cable": "Fibre Cable",
    "block.spectra.beam_timer": "Beam Timer",
    "block.spectra.laser_cannon": "Laser Cannon",
    "spectra.calibration.filter": "Passes %s only",
    "spectra.calibration.timer": "Delay %s s",
    "block.spectra.spectral_emitter": "Spectral Emitter",
    "block.spectra.beam_splitter": "Beam Splitter",
    "block.spectra.dichroic_mirror": "Dichroic Mirror",
    "block.spectra.beam_amplifier": "Beam Amplifier",
    "block.spectra.light_gate": "Light Gate",
    "block.spectra.photon_lamp": "Photon Lamp",
    "block.spectra.grow_lamp": "Grow Lamp",
    "block.spectra.brass_block": "Block of Brass",
    "block.spectra.optical_glass": "Optical Glass",
    "item.spectra.brass_nugget": "Brass Nugget",
    "item.spectra.prism_shard": "Prism Shard",
    "item.spectra.lens_blank": "Lens Blank",
    "item.spectra.light_meter": "Light Meter",
    "block.spectra.cut_brass": "Cut Brass",
    "block.spectra.brass_pillar": "Brass Pillar",
    "block.spectra.resonance_block": "Block of Resonance Crystal",
    "block.spectra.charged_resonance_block": "Block of Charged Resonance Crystal",
    "item.spectra.brass_plate": "Brass Plate",
    "item.spectra.brass_gear": "Brass Gear",
    "item.spectra.optical_fibre": "Optical Fibre",
    "item.spectra.resonance_dust": "Resonance Dust",
    "spectra.calibration.dichroic": "Angle %s°, reflects %s",
    "spectra.calibration.emitter": "Output: %s, mode: %s",
    "spectra.emitter_mode.white": "White",
    "spectra.emitter_mode.infrared": "Infrared",
    "spectra.emitter_mode.visible": "Visible",
    "spectra.emitter_mode.ultraviolet": "Ultraviolet",
    "spectra.meter.dark": "No light here",
    "spectra.meter.reading": "IR %s  |  Visible %s  |  UV %s",
    "spectra.config.title": "Spectra Settings",
    "spectra.config.done": "Done",
    "spectra.config.reset": "Reset all",
}

GERMAN = {
    "block.spectra.retro_reflector": "Retroreflektor",
    "block.spectra.brass_lamp": "Messinglampe",
    "block.spectra.filter_glass": "Farbfilter-Glas",
    "block.spectra.fibre_cable": "Glasfaserkabel",
    "block.spectra.beam_timer": "Strahl-Zeitgeber",
    "block.spectra.laser_cannon": "Laserkanone",
    "spectra.calibration.filter": "Lässt nur %s durch",
    "spectra.calibration.timer": "Verzögerung %s s",
    "block.spectra.spectral_emitter": "Spektralemitter",
    "block.spectra.beam_splitter": "Strahlteiler",
    "block.spectra.dichroic_mirror": "Dichroitischer Spiegel",
    "block.spectra.beam_amplifier": "Strahlverstärker",
    "block.spectra.light_gate": "Lichtschranke",
    "block.spectra.photon_lamp": "Photonenlampe",
    "block.spectra.grow_lamp": "Pflanzenlampe",
    "block.spectra.brass_block": "Messingblock",
    "block.spectra.optical_glass": "Optisches Glas",
    "item.spectra.brass_nugget": "Messingklumpen",
    "item.spectra.prism_shard": "Prismensplitter",
    "item.spectra.lens_blank": "Linsenrohling",
    "item.spectra.light_meter": "Lichtmesser",
    "block.spectra.cut_brass": "Geschnittenes Messing",
    "block.spectra.brass_pillar": "Messingsäule",
    "block.spectra.resonance_block": "Resonanzkristallblock",
    "block.spectra.charged_resonance_block": "Geladener Resonanzkristallblock",
    "item.spectra.brass_plate": "Messingplatte",
    "item.spectra.brass_gear": "Messingzahnrad",
    "item.spectra.optical_fibre": "Glasfaser",
    "item.spectra.resonance_dust": "Resonanzstaub",
    "spectra.calibration.dichroic": "Winkel %s°, reflektiert %s",
    "spectra.calibration.emitter": "Ausgang: %s, Modus: %s",
    "spectra.emitter_mode.white": "Weiß",
    "spectra.emitter_mode.infrared": "Infrarot",
    "spectra.emitter_mode.visible": "Sichtbar",
    "spectra.emitter_mode.ultraviolet": "Ultraviolett",
    "spectra.meter.dark": "Hier ist kein Licht",
    "spectra.meter.reading": "IR %s  |  Sichtbar %s  |  UV %s",
    "spectra.config.title": "Spectra-Einstellungen",
    "spectra.config.done": "Fertig",
    "spectra.config.reset": "Alles zurücksetzen",
}


def languages():
    for code, additions in (("en_us", ENGLISH), ("de_de", GERMAN)):
        path = ASSETS / "lang" / f"{code}.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        data.update(additions)
        write(path, data)


def main():
    models_and_states()
    directional()
    optics_additions()
    simple_cubes()
    decorative()
    item_definitions()
    loot_tables()
    recipes()
    tags()
    languages()


if __name__ == "__main__":
    main()
