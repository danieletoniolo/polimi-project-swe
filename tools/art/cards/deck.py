#!/usr/bin/env python3
"""Draws the forty cards and the two backs, in both languages.

    python3 tools/art/cards/deck.py            the whole deck
    python3 tools/art/cards/deck.py 8 9 back1  only these

What a card is worth is read from Cards.json, so the picture and the rules cannot drift apart; what
is written here is only how each one is drawn. Needs a Mac, because the drawing is done by the
graphics card through Metal, with the Xcode command line tools and the JDK of the project.
"""
import json
import os
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
RESOURCES = HERE.parents[2] / "src/main/resources"
OUT = RESOURCES / "image/card"
WIDTH, HEIGHT = 720, 1104

TITLES = {
    "Slavers": ("SCHIAVISTI", "SLAVERS"),
    "Smugglers": ("CONTRABBANDIERI", "SMUGGLERS"),
    "Pirates": ("PIRATI", "PIRATES"),
    "StarDust": ("POLVERE STELLARE", "STARDUST"),
    "OpenSpace": ("SPAZIO APERTO", "OPEN SPACE"),
    "MeteorSwarm": ("PIOGGIA DI METEORITI", "METEOR SWARM"),
    "Planets": ("PIANETI", "PLANETS"),
    "CombatZone": ("ZONA DI GUERRA", "COMBAT ZONE"),
    "AbandonedShip": ("NAVE ABBANDONATA", "ABANDONED SHIP"),
    "AbandonedStation": ("STAZIONE ABBANDONATA", "ABANDONED STATION"),
    "Epidemic": ("EPIDEMIA", "EPIDEMIC"),
}

# How each card is drawn: the scene, the seed of its sky, and which of the scene's variants.
SCENES = {
    0: ("slavers", 31, 1), 20: ("slavers", 9, 0),
    1: ("smugglers", 41, 1), 21: ("smugglers", 14, 0),
    2: ("pirates", 23, 1), 22: ("pirates", 5, 0),
    3: ("dust", 8, 1), 23: ("dust", 3, 0),
    4: ("warp", 6, 0), 5: ("warp", 11, 1), 6: ("warp", 19, 2), 7: ("warp", 25, 3),
    25: ("warp", 32, 4), 26: ("warp", 44, 5), 27: ("warp", 53, 6),
    8: ("meteors", 9, 0), 9: ("meteors", 12, 0), 10: ("meteors", 15, 0),
    28: ("meteors", 4, 0), 29: ("meteors", 21, 0), 30: ("meteors", 26, 0),
    11: ("planets", 11, 0), 12: ("planets", 16, 0), 13: ("planets", 22, 0), 14: ("planets", 28, 0),
    31: ("planets", 35, 0), 32: ("planets", 41, 0), 33: ("planets", 7, 0), 34: ("planets", 52, 0),
    15: ("war", 27, 1), 35: ("war", 17, 0),
    16: ("derelict", 33, 1), 17: ("derelict", 47, 2), 36: ("derelict", 58, 3), 37: ("derelict", 21, 0),
    18: ("station", 12, 1), 19: ("station", 45, 2), 38: ("station", 61, 3), 39: ("station", 33, 0),
    24: ("plague", 12, 0),
}

# Where each rock of a swarm is, in the order it hits: x, y, size. The side comes from the card.
ROCKS = {
    8: [(0.35, 1.35, 0.86), (-1.00, -0.55, 0.46), (0.95, -1.85, 0.46)],
    9: [(-0.75, 2.00, 0.42), (0.75, 2.20, 0.42), (-1.10, 0.15, 0.42), (1.15, -0.65, 0.42), (-0.05, -1.70, 0.42)],
    10: [(-1.30, 0.90, 0.80), (0.05, -1.20, 0.44), (1.30, -0.40, 0.80)],
    28: [(-1.25, 2.05, 0.40), (0.55, 2.30, 0.38), (-0.20, 0.35, 0.80), (-0.95, -1.30, 0.38), (0.35, -2.20, 0.40)],
    29: [(-1.00, 1.50, 0.76), (1.15, 1.10, 0.76), (-0.95, -1.20, 0.44), (0.75, -1.60, 0.44)],
    30: [(1.25, 2.05, 0.40), (-0.55, 2.30, 0.38), (0.20, 0.35, 0.80), (0.95, -1.30, 0.38), (-0.35, -2.20, 0.40)],
}

# Where the planets of a card are, by how many there are: x, y, radius.
ORBITS = {
    2: [(0.56, 0.50, 0.44), (-0.58, -0.44, 0.44)],
    3: [(0.60, 0.68, 0.36), (-0.62, 0.02, 0.36), (0.60, -0.66, 0.34)],
    4: [(0.56, 0.80, 0.31), (-0.58, 0.24, 0.29), (0.58, -0.34, 0.30), (-0.58, -0.90, 0.27)],
}
LAVA, GOLD, JUNGLE, ICE = range(4)
# The world that goes with what is mined on it.
WORLDS = {
    11: (ICE, GOLD, LAVA, JUNGLE), 12: (LAVA, ICE, GOLD), 13: (ICE, GOLD), 14: (JUNGLE, GOLD, ICE),
    31: (LAVA, JUNGLE, ICE), 32: (LAVA, JUNGLE), 33: (LAVA, ICE, JUNGLE, GOLD), 34: (JUNGLE, GOLD, ICE),
}

COLOURS = "RYGB"
SIDES = "NESW"


def letters(goods):
    return "".join(good["color"][0] for good in goods)


def hits(shots):
    """LARGEMETEOR from NORTH is LN, LIGHTFIRE too: which of the two it is depends on the card."""
    return " ".join(shot["type"][0] + shot["direction"][0] for shot in shots)


def worth(card):
    """What Card.java has to write on it."""
    kind = card["type"]
    days = card.get("flightDays")
    if kind == "Pirates":
        return {"cannons": card["cannonStrengthRequired"], "credits": card["credit"], "days": days,
                "fires": hits(card["fires"])}
    if kind == "Slavers":
        return {"cannons": card["cannonStrengthRequired"], "credits": card["credit"], "days": days,
                "crew": card["crewLost"]}
    if kind == "Smugglers":
        return {"cannons": card["cannonStrengthRequired"], "goods": letters(card["goodsReward"]), "days": days,
                "loss": card["goodsLoss"]}
    if kind == "AbandonedShip":
        return {"crew": card["crewRequired"], "credits": card["credit"], "days": days}
    if kind == "AbandonedStation":
        return {"crew": card["crewRequired"], "goods": letters(card["goods"]), "days": days}
    if kind == "Planets":
        return {"planets": ",".join(letters(planet) for planet in card["planets"]), "days": days,
                "at": ";".join("%g,%g,%g" % orbit for orbit in ORBITS[len(card["planets"])])}
    if kind == "MeteorSwarm":
        return {"meteors": hits(card["meteors"])}
    if kind == "CombatZone":
        # CombatZoneState goes through the three in a different order at each level.
        order = "crew>days engines>crew cannons>fires" if card["level"] == 1 else "cannons>days engines>goods crew>fires"
        return {"order": order, "days": days, "lost": card["lost"], "fires": hits(card["fires"])}
    return {}


def things(card):
    """What the scene has to place, one x,y,z,w for each."""
    kind, ident = card["type"], card["ID"]
    if kind == "MeteorSwarm":
        rocks = ROCKS[ident]
        if len(rocks) != len(card["meteors"]):
            sys.exit(f"Card {ident} has {len(card['meteors'])} meteors, and {len(rocks)} are drawn")
        return [(*rock, SIDES.index(hit["direction"][0])) for rock, hit in zip(rocks, card["meteors"])]
    if kind == "Planets":
        return [(*orbit, world) for orbit, world in zip(ORBITS[len(card["planets"])], WORLDS[ident], strict=True)]
    if kind == "AbandonedStation":
        return [(COLOURS.index(good["color"][0]), 0, 0, 0) for good in card["goods"]]
    return []


def draw(tool, scene, to, width, height, **options):
    subprocess.run([tool, HERE / f"scenes/{scene}.metal", to, str(width), str(height),
                    *(f"{key}={value}" for key, value in options.items())], check=True, stdout=subprocess.DEVNULL)


def main():
    cards = {str(card["ID"]): card for card in json.loads((RESOURCES / "json/Cards.json").read_text())}
    wanted = sys.argv[1:] or [*cards, "back1", "back2"]
    java = Path(os.environ["JAVA_HOME"], "bin/java") if "JAVA_HOME" in os.environ else "java"
    with tempfile.TemporaryDirectory() as temporary:
        work = Path(temporary)
        tool = work / "draw"
        subprocess.run(["swiftc", "-O", HERE / "draw.swift", "-o", tool], check=True)
        (work / "icons").mkdir()
        for i in (0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12, 13):
            draw(tool, "icons", work / f"icons/{i}.png", 256, 256, variant=i, alpha=1, line=2.0, glow=0.12, hatch=0.55)

        lines = []
        for name in wanted:
            picture = work / f"{name}.png"
            if name.startswith("back"):
                level = int(name[-1])
                draw(tool, "back", picture, WIDTH, HEIGHT, seed=8, variant=level)
                lines.append([picture, OUT / f"covered_{level}.jpg", f"Back{level}", ""])
                continue
            card = cards[name]
            scene, seed, variant = SCENES[card["ID"]]
            options = {"seed": seed, "variant": variant}
            placed = things(card)
            if placed:
                options["items"] = ";".join(",".join("%g" % n for n in thing) for thing in placed)
            draw(tool, scene, picture, WIDTH, HEIGHT, **options)
            values = [f"{key}={value}" for key, value in worth(card).items()]
            for language, title in zip(("it", "en"), TITLES[card["type"]]):
                lines.append([picture, OUT / language / f"{name}.jpg", card["type"], title, *values])
            print(f"{name:>3} {card['type']}", flush=True)

        # Writing on them is one core's work, so it is shared out.
        shares = [lines[i::4] for i in range(4) if lines[i::4]]
        for i, share in enumerate(shares):
            (work / f"{i}.tsv").write_text("".join("\t".join(map(str, line)) + "\n" for line in share), encoding="utf-8")
        with ThreadPoolExecutor() as pool:
            list(pool.map(lambda i: subprocess.run(
                [java, "-Djava.awt.headless=true", HERE / "Card.java", work / f"{i}.tsv", work / "icons",
                 RESOURCES / "font/Lamiera-Regular.ttf"], check=True), range(len(shares))))
        print(f"{len(lines)} images in {OUT}")


if __name__ == "__main__":
    main()
