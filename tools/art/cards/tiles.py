#!/usr/bin/env python3
"""Draws the modules of the ships, and what is loaded on them.

    python3 tools/art/cards/tiles.py                 everything
    python3 tools/art/cards/tiles.py 96 119 covered  only these modules
    python3 tools/art/cards/tiles.py load human      only what goes in the modules, and this token

What a module is, and the pipes on each of its sides, are read from Tiles.json: a pipe that is in
the picture is one the rules know about. Needs a Mac, for the same reason as deck.py.

Each module is drawn four times, once for every way it can be turned: the light and the eye stay
where they are. What it carries is drawn in place, on the module, and kept as a layer on its own.
"""
import json
import os
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from deck import HERE, RESOURCES, draw

MODULES = RESOURCES / "image/components"
LOAD = MODULES / "load"
TOKENS = RESOURCES / "image/misc"

# How large they are kept. Picture.java halves them for the screen, and both can be halved three times.
MODULE, TOKEN = 360, 192

PIPES = {"EMPTY": 0, "SINGLE": 1, "DOUBLE": 2, "TRIPLE": 3}

# The cabin each ship starts from, in the colour of its player.
FIRST_CABINS = {152: 7, 153: 8, 154: 9, 155: 10}
PLAIN = {"Connectors": 11, "LifeSupportBrown": 16, "LifeSupportPurple": 17, "Shield": 18}
CABIN, COVERED = 6, 19

# The shape of each kind of module that carries something, and how many places there are in it.
BATTERIES = {"battery2": (0, 2), "battery3": (1, 3)}
HOLDS = {"storage2": (2, 2), "storage3": (3, 3), "dangerous1": (4, 1), "dangerous2": (5, 2)}
GOODS = {"red": 1, "yellow": 2, "green": 3, "blue": 4}
CREW = {"human-0": (1, 0, 0), "human-1": (0, 1, 0), "purpleAlien": (0, 0, 1), "brownAlien": (0, 0, 2)}

# The variant of icons.metal each token is.
TOKEN_SHAPES = {"redCargo": 0, "yellowCargo": 1, "greenCargo": 2, "blueCargo": 3, "human": 18,
                "purpleAlien": 16, "brownAlien": 17}


def variant(module):
    """Which of the shapes in tile.metal it is."""
    kind = module["type"]
    if kind == "Battery":
        return BATTERIES[f"battery{module['energyNumber']}"][0]
    if kind == "Storage":
        return HOLDS[f"{'dangerous' if module['dangerous'] else 'storage'}{module['goodsCapacity']}"][0]
    if kind == "Cabin":
        return FIRST_CABINS.get(module["ID"], CABIN)
    if kind == "Engine":
        return {1: 12, 2: 13}[module["engineStrength"]]
    if kind == "Cannon":
        return {1: 14, 2: 15}[module["cannonStrength"]]
    return PLAIN[kind]


def main():
    modules = {str(module["ID"]): module for module in json.loads((RESOURCES / "json/Tiles.json").read_text())}
    wanted = sys.argv[1:] or [*modules, "covered", "load", *TOKEN_SHAPES]
    java = Path(os.environ["JAVA_HOME"], "bin/java") if "JAVA_HOME" in os.environ else "java"
    with tempfile.TemporaryDirectory() as temporary:
        work = Path(temporary)
        tool = work / "draw"
        subprocess.run(["swiftc", "-O", HERE / "draw.swift", "-o", tool], check=True)

        jobs = {}  # what to draw, by shape
        kept = []  # what to keep of it: the picture, where it goes and what to leave out

        def add(shape, name, seed=1, sides=(0, 0, 0, 0), turn=0, load=(0, 0, 0)):
            items = ";".join(",".join(map(str, item)) for item in (sides, (turn, 0, 0, 0), (*load, 0)))
            jobs.setdefault(shape, []).append(f"{work}/{name}.png seed={seed} items={items}")
            return work / f"{name}.png"

        def add_load(shape, name, load, turn=0):
            """A module with nothing but that in it, and no pipes: they are of the one it will be laid on."""
            empty = f"empty-{shape}-{turn}"
            if not any(f"/{empty}.png" in job for job in jobs.get(shape, [])):
                add(shape, empty, turn=turn)
            kept.append((add(shape, name, turn=turn, load=load), LOAD / f"{name}.png", work / f"{empty}.png"))

        for name in wanted:
            if name == "load":
                for turn in range(4):
                    for kind, (shape, places) in BATTERIES.items():
                        for place in range(places):
                            add_load(shape, f"{kind}-{place}-{turn}", [int(i == place) for i in range(3)], turn)
                    for kind, (shape, places) in HOLDS.items():
                        for place in range(places):
                            for good, colour in GOODS.items():
                                add_load(shape, f"{kind}-{place}-{good}-{turn}", [colour * (i == place) for i in range(3)], turn)
                for who, load in CREW.items():
                    add_load(CABIN, who, load)
            elif name == "covered":
                kept.append((add(COVERED, name, seed=5), MODULES / f"{name}.png"))
            elif name in modules:
                sides = [PIPES[side] for side in modules[name]["connectors"]]
                for turn in range(4):
                    picture = add(variant(modules[name]), f"{name}-{turn}", int(name) + 3, sides, turn)
                    kept.append((picture, MODULES / f"{name}-{turn}.png"))

        def draw_shape(shape):
            (work / f"{shape}.txt").write_text("\n".join(jobs[shape]), encoding="utf-8")
            draw(tool, "tile", f"@{work}/{shape}.txt", MODULE, MODULE, variant=shape, alpha=1, line=2, glow=0, hatch=0.55)

        def draw_token(name):
            draw(tool, "icons", work / f"token-{name}.png", TOKEN, TOKEN, variant=TOKEN_SHAPES[name], alpha=1, line=2.6, glow=0, hatch=0.55)

        tokens = [name for name in wanted if name in TOKEN_SHAPES]
        kept += [(work / f"token-{name}.png", TOKENS / f"{name}.png") for name in tokens]
        # The graphics card does the drawing, but preparing it is the processor's work.
        with ThreadPoolExecutor(3) as pool:
            longest_first = sorted(jobs, key=lambda shape: -len(jobs[shape]))
            for drawn in [*[pool.submit(draw_shape, shape) for shape in longest_first], *[pool.submit(draw_token, name) for name in tokens]]:
                drawn.result()
        LOAD.mkdir(exist_ok=True)
        (work / "list.tsv").write_text("".join("\t".join(map(str, line)) + "\n" for line in kept), encoding="utf-8")
        subprocess.run([java, "-Djava.awt.headless=true", HERE / "Palette.java", work / "list.tsv"], check=True)


if __name__ == "__main__":
    main()
