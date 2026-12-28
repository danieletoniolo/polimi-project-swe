#!/usr/bin/env python3
"""Draws the modules of the ships, what is loaded on them, and the signs the game explains itself with.

    python3 tools/art/cards/tiles.py                 everything
    python3 tools/art/cards/tiles.py 96 119 covered  only these modules
    python3 tools/art/cards/tiles.py load human      only what goes in the modules, and this token
    python3 tools/art/cards/tiles.py tokens          only what is drawn by itself, all of it
    python3 tools/art/cards/tiles.py flight          only the meteors that fly at a ship
    python3 tools/art/cards/tiles.py players         only the truckers, and the shuttles they go round the route with
    python3 tools/art/cards/tiles.py route           only the ring they go round, one for each length of the lap
    python3 tools/art/cards/tiles.py skies           only what is behind the screens
    python3 tools/art/cards/tiles.py timer           only the hourglass
    python3 tools/art/cards/tiles.py title           only the name of the game and its icon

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
FLIGHT = RESOURCES / "image/flight"
PLAYERS = RESOURCES / "image/players"
ROUTE = RESOURCES / "image/route"
SPACE = RESOURCES / "image/space"
TIMER = RESOURCES / "image/timer"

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

# What is drawn by itself: the variant of icons.metal it is.
TOKEN_SHAPES = {"redCargo": 0, "yellowCargo": 1, "greenCargo": 2, "blueCargo": 3, "human": 18,
                "purpleAlien": 16, "brownAlien": 17, "coin": 4, "firepower": 5, "thrust": 10,
                "fireLight": 8, "fireHeavy": 9, "shield": 19, "smooth": 20, "flag": 21, "star": 22,
                "wreck": 23, "never": 24, "warning": 25, "info": 26}

# These reach the edge of the picture, where a card has room around them.
BURNING = {"thrust", "fireLight", "fireHeavy", "wreck"}

# The meteors are the ones on the cards: a seed, and where the rock is, how large and which way it goes.
METEORS = {"meteorLarge": (9, "-0.12,-0.75,1.4,0"), "meteorSmall": (12, "-0.06,-0.62,1.05,0")}
TOKENS_DRAWN = [*TOKEN_SHAPES, *METEORS]

# In flight they are a film that goes round, one for each side they can come from: the light stays
# where it is. How large each is kept, how many pictures there are, and where the rock is in them:
# Incoming.java has the same numbers.
FLYING = {"meteorLarge": 384, "meteorSmall": 240}
PICTURES = 8
SIDES = {"north": (0, -1), "east": (-1, 0), "south": (0, 1), "west": (1, 0)}
AHEAD, ROCK = 1.22, 1.12

# Who plays: a face for each colour, and a shuttle drawn for each way it can be going on the route.
# Players.java has the same sizes and the same number of ways.
COLOURS = ("red", "yellow", "green", "blue")
TRUCKER, SHUTTLE, WAYS = 384, 192, 24

# The route, by how many steps there are in a lap. Track.java has the same size.
LAPS = (18, 24)
RING = (1424, 1052)

# What is behind the screens. In the first there are the four of them on their way: where each is, how
# large, and which way it goes, in degrees clockwise from the right, with its colour after the point.
SKIES = {"title": {"variant": 0, "seed": 11, "items": "0.475,0.335,0.055,200.2;-0.52,0.375,0.085,168.1;-0.74,-0.06,0.135,78.3;0.62,-0.345,0.215,18.0"},
         "dock": {"variant": 1, "seed": 12}, "flight": {"variant": 2, "seed": 13}}
SKY = (2560, 1440)

# The hourglass, once for each amount of sand gone through, from none to all of it. Hourglass.java has
# the same number of them.
SANDS, GLASS = 25, (192, 288)

# The name of the game, and the face it has in the Dock and in the taskbar: after that one is drawn,
# tools/icons/Icons.java makes the icons of the packages from it.
TITLE, ICON = (1600, 864), 512
ICON_FILE = RESOURCES / "image/background/galaxyTruckerIcon.png"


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
    wanted = sys.argv[1:] or [*modules, "covered", "load", "tokens", "flight", "players", "route", "skies", "timer", "title"]
    if "tokens" in wanted:
        wanted = [name for name in wanted if name != "tokens"] + TOKENS_DRAWN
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
            if name in METEORS:
                seed, rock = METEORS[name]
                scene, which = "meteors", {"seed": seed, "items": rock}
            else:
                scene, which = "icons", {"variant": TOKEN_SHAPES[name], "u0": 0.13 if name in BURNING else 0}
            draw(tool, scene, work / f"token-{name}.png", TOKEN, TOKEN, **which, alpha=1, line=2.6, glow=0, hatch=0.55)

        def draw_flight(name):
            lines = []
            for side, (across, up) in SIDES.items():
                rock = f"{across * AHEAD},{up * AHEAD},{ROCK},{4 + list(SIDES).index(side)}"
                for i in range(PICTURES):
                    lines.append(f"{work}/{name}-{side}-{i}.png items={rock} u0={1 + (i + 0.5) / PICTURES}")
            (work / f"{name}.txt").write_text("\n".join(lines), encoding="utf-8")
            draw(tool, "meteors", f"@{work}/{name}.txt", FLYING[name], FLYING[name], seed=METEORS[name][0], alpha=1, line=2.4, glow=0, hatch=0.55)

        def draw_player(colour):
            shape = COLOURS.index(colour)
            draw(tool, "truckers", work / f"{colour}.png", TRUCKER, TRUCKER, variant=shape, alpha=1, line=2, glow=0, hatch=0.55)
            (work / f"{colour}.txt").write_text("\n".join(f"{work}/{colour}-{i}.png items={360 * i / WAYS},0,0,0" for i in range(WAYS)), encoding="utf-8")
            draw(tool, "shuttle", f"@{work}/{colour}.txt", SHUTTLE, SHUTTLE, variant=shape, alpha=1, line=3.2, glow=0, hatch=0.45)

        def draw_route(steps):
            draw(tool, "route", work / f"route-{steps}.png", *RING, variant=steps, alpha=1, line=0.95, glow=0, hatch=0.40)

        def draw_sky(name):
            draw(tool, "sky", work / f"sky-{name}.png", *SKY, **SKIES[name], line=0.55, glow=0.16, hatch=0.6)
            # Painted all over, it is smaller as a photograph than in a few colours.
            subprocess.run(["sips", "-s", "format", "jpeg", "-s", "formatOptions", "88", work / f"sky-{name}.png", "--out", SPACE / f"{name}.jpg"],
                           check=True, stdout=subprocess.DEVNULL)

        # One at a time: at this size each takes the graphics card's memory for itself.
        for name in SKIES if "skies" in wanted else ():
            draw_sky(name)

        def draw_timer():
            (work / "timer.txt").write_text("\n".join(f"{work}/sand-{i}.png u0={i / (SANDS - 1)}" for i in range(SANDS)), encoding="utf-8")
            draw(tool, "hourglass", f"@{work}/timer.txt", *GLASS, alpha=1, line=2.6, glow=0, hatch=0.45)

        if "timer" in wanted:
            draw_timer()
            kept += [(work / f"sand-{i}.png", TIMER / f"{i}.png") for i in range(SANDS)]

        if "title" in wanted:
            draw(tool, "title", work / "title.png", *TITLE, variant=0, alpha=1, line=0.95, glow=0, hatch=0.5)
            draw(tool, "truckers", work / "icon.png", ICON, ICON, variant=4, alpha=1, line=1.6, glow=0, hatch=0.55)
            kept += [(work / "title.png", TOKENS / "title.png"), (work / "icon.png", ICON_FILE)]

        laps = LAPS if "route" in wanted else ()
        kept += [(work / f"route-{steps}.png", ROUTE / f"{steps}.png") for steps in laps]

        players = COLOURS if "players" in wanted else ()
        for colour in players:
            kept += [(work / f"{name}.png", PLAYERS / f"{name}.png") for name in (colour, *(f"{colour}-{i}" for i in range(WAYS)))]

        flying = FLYING if "flight" in wanted else {}
        for name in flying:
            kept += [(work / f"{name}-{side}-{i}.png", FLIGHT / f"{name}-{side}-{i}.png") for side in SIDES for i in range(PICTURES)]

        tokens = [name for name in wanted if name in TOKENS_DRAWN]
        kept += [(work / f"token-{name}.png", TOKENS / f"{name}.png") for name in tokens]
        # The graphics card does the drawing, but preparing it is the processor's work.
        with ThreadPoolExecutor(3) as pool:
            longest_first = sorted(jobs, key=lambda shape: -len(jobs[shape]))
            for drawn in [*[pool.submit(draw_shape, shape) for shape in longest_first], *[pool.submit(draw_token, name) for name in tokens],
                          *[pool.submit(draw_flight, name) for name in flying], *[pool.submit(draw_player, colour) for colour in players],
                          *[pool.submit(draw_route, steps) for steps in laps]]:
                drawn.result()
        LOAD.mkdir(exist_ok=True)
        FLIGHT.mkdir(exist_ok=True)
        PLAYERS.mkdir(exist_ok=True)
        ROUTE.mkdir(exist_ok=True)
        TIMER.mkdir(exist_ok=True)
        if not kept:
            return
        (work / "list.tsv").write_text("".join("\t".join(map(str, line)) + "\n" for line in kept), encoding="utf-8")
        subprocess.run([java, "-Djava.awt.headless=true", HERE / "Palette.java", work / "list.tsv"], check=True)


if __name__ == "__main__":
    main()
