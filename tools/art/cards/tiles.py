#!/usr/bin/env python3
"""Draws the modules of the ships, and what is loaded on them.

    python3 tools/art/cards/tiles.py                 everything
    python3 tools/art/cards/tiles.py 96 119 covered  only these modules
    python3 tools/art/cards/tiles.py human energy    only these tokens

What a module is, and the pipes on each of its sides, are read from Tiles.json: a pipe that is in
the picture is one the rules know about. Needs a Mac, for the same reason as deck.py.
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
TOKENS = RESOURCES / "image/misc"

# How large they are kept. Picture.java halves them for the screen, and both can be halved three times.
MODULE, TOKEN = 360, 192

PIPES = {"EMPTY": 0, "SINGLE": 1, "DOUBLE": 2, "TRIPLE": 3}

# The cabin each ship starts from, in the colour of its player.
FIRST_CABINS = {152: 7, 153: 8, 154: 9, 155: 10}
PLAIN = {"Connectors": 11, "LifeSupportBrown": 16, "LifeSupportPurple": 17, "Shield": 18}
COVERED = 19

# The variant of icons.metal each token is.
LOADED = {"redCargo": 0, "yellowCargo": 1, "greenCargo": 2, "blueCargo": 3, "human": 18,
          "energy": 14, "energySpent": 15, "purpleAlien": 16, "brownAlien": 17}


def variant(module):
    """Which of the shapes in tile.metal it is."""
    kind = module["type"]
    if kind == "Battery":
        return {2: 0, 3: 1}[module["energyNumber"]]
    if kind == "Storage":
        return ({1: 4, 2: 5} if module["dangerous"] else {2: 2, 3: 3})[module["goodsCapacity"]]
    if kind == "Cabin":
        return FIRST_CABINS.get(module["ID"], 6)
    if kind == "Engine":
        return {1: 12, 2: 13}[module["engineStrength"]]
    if kind == "Cannon":
        return {1: 14, 2: 15}[module["cannonStrength"]]
    return PLAIN[kind]


def main():
    modules = {str(module["ID"]): module for module in json.loads((RESOURCES / "json/Tiles.json").read_text())}
    wanted = sys.argv[1:] or [*modules, "covered", *LOADED]
    java = Path(os.environ["JAVA_HOME"], "bin/java") if "JAVA_HOME" in os.environ else "java"
    with tempfile.TemporaryDirectory() as temporary:
        work = Path(temporary)
        tool = work / "draw"
        subprocess.run(["swiftc", "-O", HERE / "draw.swift", "-o", tool], check=True)

        def one(name):
            picture = work / f"{name}.png"
            if name in LOADED:
                draw(tool, "icons", picture, TOKEN, TOKEN, variant=LOADED[name], alpha=1, line=2.6, glow=0, hatch=0.55)
                return picture, TOKENS / f"{name}.png"
            if name == "covered":
                shape, seed, sides = COVERED, 5, [0, 0, 0, 0]
            else:
                shape, seed = variant(modules[name]), int(name) + 3
                sides = [PIPES[side] for side in modules[name]["connectors"]]
            draw(tool, "tile", picture, MODULE, MODULE, variant=shape, seed=seed, alpha=1, line=2, glow=0, hatch=0.55,
                 items=",".join(map(str, sides)))
            return picture, MODULES / f"{name}.png"

        # The graphics card does the drawing, but preparing it is the processor's work.
        with ThreadPoolExecutor(3) as pool:
            pictures = list(pool.map(one, wanted))
        (work / "list.tsv").write_text("".join(f"{drawn}\t{kept}\n" for drawn, kept in pictures), encoding="utf-8")
        subprocess.run([java, "-Djava.awt.headless=true", HERE / "Palette.java", work / "list.tsv"], check=True)


if __name__ == "__main__":
    main()
