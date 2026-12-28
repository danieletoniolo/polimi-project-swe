#!/usr/bin/env python3
"""
Synthesises the game's sound effects.

They are generated rather than recorded, like the cards and the tiles: what ships can be rebuilt from
what is in this repository, and nothing here carries a licence that has to be traced. They are the
sounds of what is drawn: plate, rock, fire, glass and card, struck, scraped or burning.

    python3 tools/sounds/generate-sounds.py src/main/resources/sound [name ...]

Three things make them up. Something struck rings at a handful of pitches that have nothing to do with
each other, and how fast those die says what it is made of (`ring`). Air and fire are noise through a
filter that moves (`noise`, `band`). And everything happens in the same place (`room`).

Where a sound goes with something seen, the times in it are the ones of the animation, and it says so.
"""

import math
import random
import struct
import sys
import wave
from multiprocessing import Pool
from pathlib import Path

RATE = 44100


# --- What it is made of ---------------------------------------------------------------------------

def line(points):
    """A value that goes through (time, value) points, straight from one to the next."""
    def at(t):
        if t <= points[0][0]:
            return points[0][1]
        for (t0, v0), (t1, v1) in zip(points, points[1:]):
            if t < t1:
                return v0 + (v1 - v0) * (t - t0) / (t1 - t0)
        return points[-1][1]
    return at


def slide(points):
    """The same for pitches, which the ear hears as ratios."""
    bent = line([(t, math.log(v)) for t, v in points])
    return lambda t: math.exp(bent(t))


def shaped(samples, points):
    envelope = line(points)
    # Worked out sixteen samples at a time: a third of a millisecond, too short to hear as steps.
    out, now = [], envelope(0)
    for start in range(0, len(samples), 16):
        after = envelope((start + 16) / RATE)
        for i, v in enumerate(samples[start:start + 16]):
            out.append(v * (now + (after - now) * i / 16))
        now = after
    return out


def noise(rng, seconds):
    return [rng.uniform(-1, 1) for _ in range(int(seconds * RATE))]


def band(samples, pitch, narrow=0.7, keep="band"):
    """A filter that can move while it works: keeps what is around a pitch, under it or over it."""
    move = pitch if callable(pitch) else (lambda _t: pitch)
    low = mid = 0.0
    out = []
    damp = 1 / narrow
    for i, v in enumerate(samples):
        if i % 32 == 0:
            g = math.tan(math.pi * min(move(i / RATE), RATE * 0.45) / RATE)
            a = 1 / (1 + g * (g + damp))
        high = (v - (damp + g) * mid - low) * a
        rise = g * high
        b = rise + mid
        mid = b + rise
        lift = g * b
        l = lift + low
        low = l + lift
        out.append(l if keep == "low" else high if keep == "high" else b * damp)
    return out


def tone(seconds, pitch, shape="sine"):
    move = pitch if callable(pitch) else (lambda _t: pitch)
    phase, out, f = 0.0, [], 0.0
    for i in range(int(seconds * RATE)):
        if i % 16 == 0:
            f = move(i / RATE)
        phase = (phase + f / RATE) % 1.0
        if shape == "saw":
            v = 2 * phase - 1
            # Rounds off the jump, which would whistle otherwise.
            step = f / RATE
            if phase < step:
                x = phase / step
                v -= x + x - x * x - 1
            elif phase > 1 - step:
                x = (phase - 1) / step
                v -= x * x + x + x + 1
        else:
            v = math.sin(2 * math.pi * phase)
        out.append(v)
    return out


def ring(seconds, parts):
    """Something struck: (pitch, seconds until it has all but gone, how loud) for each way it rings."""
    n = int(seconds * RATE)
    out = [0.0] * n
    for pitch, last, loud in parts:
        turn = 2 * math.pi * pitch / RATE
        fade = math.exp(-5.0 / (last * RATE))
        again, before = 2 * fade * math.cos(turn), fade * fade
        y1, y2 = loud * fade * math.sin(turn), 0.0
        for i in range(1, n):
            out[i] += y1
            y1, y2 = again * y1 - before * y2, y1
    return out


def click(rng, pitch, seconds=0.006):
    """The moment two hard things touch."""
    return shaped(band(noise(rng, seconds + 0.002), pitch, 0.9), [(0, 1), (seconds, 0)])


def drive(samples, much):
    """Pushed until it folds: what makes a blast rough rather than round."""
    top = math.tanh(much)
    return [math.tanh(v * much) / top for v in samples]


def crackle(rng, seconds, each, pitches):
    """Embers: that many small snaps a second, as `each` says for each moment."""
    out = [0.0] * int(seconds * RATE)
    for start in range(0, len(out) - 400, 64):
        if rng.random() < each(start / RATE) * 64 / RATE:
            loud = rng.uniform(0.2, 1) ** 2
            for i, v in enumerate(click(rng, rng.uniform(*pitches), rng.uniform(0.001, 0.005))):
                out[start + i] += v * loud
    return out


def times(samples, loud):
    return [v * loud for v in samples]


def mix(*placed):
    """Puts sounds over each other: each is (when, how loud, samples)."""
    out = [0.0] * max(int(at * RATE) + len(s) for at, _loud, s in placed)
    for at, loud, samples in placed:
        start = int(at * RATE)
        for i, v in enumerate(samples):
            out[start + i] += v * loud
    return out


def room(samples, wet=0.2, size=1.0, tail=0.5):
    """The place it is heard in: eight walls that answer late, each a little duller than the last time."""
    fed = samples + [0.0] * int(tail * RATE)
    heard = [0.0] * len(fed)
    for delay in (1116, 1277, 1422, 1617):
        delay = int(delay * size)
        back = 0.001 ** (delay / RATE / max(tail, 0.05))
        store, dull = [0.0] * delay, 0.0
        for i, v in enumerate(fed):
            old = store[i % delay]
            dull += 0.55 * (old - dull)
            store[i % delay] = v + dull * back
            heard[i] += old * 0.25
    for delay in (225, 556):
        store = [0.0] * delay
        for i, v in enumerate(heard):
            old = store[i % delay]
            store[i % delay] = v + old * 0.5
            heard[i] = old - v * 0.5
    return [a + b * wet for a, b in zip(fed, heard)]


def loudest(samples, window=0.2):
    """How loud it is where it is loudest, without what a laptop's speakers leave out."""
    heard = band(samples, 160, 0.7, "high")
    size, total, best = int(window * RATE), 0.0, 0.0
    for i, v in enumerate(heard):
        total += v * v
        if i >= size:
            total -= heard[i - size] ** 2
        best = max(best, total)
    return math.sqrt(best / size)


def level(samples, loudness):
    """
    Brings it to a declared loudness: the loudest fifth of a second, not the highest peak and not the
    whole length. A knock and a roar with the same peak are nowhere near as loud as each other, and a
    long tail would make the same knock count as a quiet one. What sticks out is folded in, not cut.
    """
    share = loudness / (loudest(samples) or 1.0)
    out = []
    for v in samples:
        v *= share
        if abs(v) > 0.6:
            v = math.copysign(0.6 + 0.35 * math.tanh((abs(v) - 0.6) / 0.35), v)
        out.append(v)
    # The room is left as soon as it is quiet: what follows weighs as much, and nobody hears it.
    while len(out) > RATE // 10 and abs(out[-1]) < 0.0012:
        out.pop()
    # The end is let down over a hundredth of a second, so that it stops without a click.
    end = min(len(out), RATE // 100)
    for i in range(end):
        out[-1 - i] *= i / end
    return out


# --- What things are made of ----------------------------------------------------------------------

def plate(rng, seconds, pitch, last, soft=1.0):
    """A sheet of hull. The higher it rings, the sooner that is over."""
    return ring(seconds, [(pitch * k * rng.uniform(0.985, 1.015), last / k ** 0.6, soft ** i / (1 + 0.35 * i))
                          for i, k in enumerate((1, 1.58, 2.24, 2.92, 3.46, 4.47, 5.9))])


def stone(rng, seconds, pitch):
    """A pebble: it hardly rings at all."""
    return ring(seconds, [(pitch, 0.035, 1), (pitch * 1.83, 0.022, 0.7), (pitch * 2.71, 0.014, 0.5)])


def fire(rng, seconds, dark, bright, beat=0.35):
    """Burning gas: a rumble and a hiss, neither of which can keep still."""
    flutter = band(noise(rng, seconds), 11, 0.6, "low")
    most = max(abs(v) for v in flutter)
    unsteady = [1 + beat * v / most for v in flutter]
    # Two different noises: out of one, the two would cancel out where they meet, and that would be heard moving.
    low = band(band(noise(rng, seconds), dark, 0.8, "low"), 55, 0.7, "high")
    hiss = band(noise(rng, seconds), bright, 0.8)
    return [(a * 2.6 + b * 0.5) * u for a, b, u in zip(low, hiss, unsteady)]


def shower(rng, seconds, many, make, start=0.0, loud=(0.15, 1.0)):
    """Pieces coming down: a lot of them at first, and then fewer, and softer."""
    placed = []
    for _ in range(many):
        at = start + (seconds - start) * rng.random() ** 1.7
        placed.append((at, rng.uniform(*loud) * (1 - 0.75 * at / seconds), make()))
    return mix(*placed)


def brass(seconds, pitch, swell=0.05):
    """A horn: it starts dull, and opens up as it is blown."""
    reeds = mix(*[(0, 0.4, tone(seconds, lambda t, k=k: pitch * k * (1 + 0.003 * math.sin(2 * math.pi * 5.2 * t) * min(1, t * 3)), "saw"))
                  for k in (0.997, 1, 1.004)])
    opened = band(reeds, slide([(0, pitch * 1.4), (swell, pitch * 6), (seconds, pitch * 3)]), 0.8, "low")
    return shaped(opened, [(0, 0), (swell * 0.6, 1), (seconds * 0.7, 0.8), (seconds, 0)])


# --- The effects ----------------------------------------------------------------------------------

def tile_picked(rng):
    """Lifted off a magnet: a scrape, and the plate ringing lightly once it is free."""
    scrape = shaped(band(noise(rng, 0.09), slide([(0, 1800), (0.09, 4200)]), 1.4), [(0, 0), (0.04, 1), (0.09, 0)])
    return level(room(mix((0, 0.8, scrape), (0.05, 0.35, plate(rng, 0.2, 1180, 0.12)), (0.05, 0.5, click(rng, 3000))), 0.10, 0.6, 0.12), 0.085)


def tile_placed(rng):
    """Dropped onto the hull. It is a tenth of a second in coming down (Animations.SETTLE), and then a latch closes."""
    size = rng.uniform(0.92, 1.08)
    body = shaped(tone(0.16, slide([(0, 210 * size), (0.05, 120 * size), (0.16, 85 * size)])), [(0, 0), (0.003, 1), (0.16, 0)])
    return level(room(mix((0.09, 1.0, body), (0.09, 0.42, plate(rng, 0.34, 395 * size, 0.20, 0.8)), (0.09, 0.9, click(rng, 1500, 0.012)),
                          (0.165, 0.5, click(rng, 2600)), (0.165, 0.16, plate(rng, 0.2, 1650, 0.09))), 0.16, 0.8, 0.22), 0.15)


def tile_rotated(rng):
    """A quarter turn: two teeth of a ratchet."""
    tooth = lambda pitch: mix((0, 1, click(rng, pitch)), (0, 0.35, plate(rng, 0.07, pitch * 0.55, 0.045)))
    return level(room(mix((0, 0.6, tooth(2300)), (0.05, 1, tooth(1900))), 0.08, 0.6, 0.08), 0.050)


def timer_flipped(rng):
    """The hourglass goes over in half a second (Animations.TURN_OVER), stands, and the sand starts."""
    over = shaped(band(noise(rng, 0.5), slide([(0, 500), (0.25, 1500), (0.5, 600)]), 1.2), [(0, 0), (0.25, 1), (0.5, 0)])
    stand = mix((0, 1, ring(0.3, [(240, 0.12, 1), (410, 0.09, 0.7), (905, 0.05, 0.4)])), (0, 0.8, click(rng, 1200, 0.01)),
                (0.01, 0.22, ring(0.5, [(2350, 0.4, 1), (3920, 0.25, 0.6)])))
    grains = crackle(rng, 1.3, line([(0, 200), (0.15, 1500), (1.3, 900)]), (3500, 8000))
    pour = shaped(mix((0, 1, grains), (0, 0.10, band(noise(rng, 1.3), 5200, 0.8))), [(0, 0), (0.12, 1), (0.6, 0.7), (1.3, 0)])
    return level(room(mix((0, 0.5, over), (0.5, 0.8, stand), (0.52, 0.9, pour)), 0.12, 0.7, 0.25), 0.13)


def timer_urgent(rng):
    """One of the last ten seconds: a knuckle on hollow wood."""
    return level(room(mix((0, 1, ring(0.12, [(1040, 0.07, 1), (1630, 0.04, 0.5), (2790, 0.02, 0.3)])), (0, 0.5, click(rng, 2400))), 0.14, 0.7, 0.15), 0.12)


def card_revealed(rng):
    """Turned over (Animations.FLIP, twice): the card through the air, its snap on the table, and the gold it throws off."""
    air = shaped(band(noise(rng, 0.24), slide([(0, 900), (0.13, 2600), (0.24, 1400)]), 1.1), [(0, 0), (0.13, 1), (0.24, 0.1)])
    snap = mix((0, 1, click(rng, 2100, 0.018)), (0, 0.6, shaped(tone(0.07, slide([(0, 260), (0.07, 140)])), [(0, 1), (0.07, 0)])))
    notes = (2093, 2637, 3136, 3951, 4186, 5274)
    glint = lambda: (lambda f: ring(0.6, [(f, 0.45, 1), (f * 2.76, 0.18, 0.3)]))(rng.choice(notes))
    gold = mix(*[(0.05 * i + rng.uniform(0, 0.03), 0.9 - 0.08 * i, glint()) for i in range(9)])
    return level(room(mix((0, 0.8, air), (0.24, 0.9, snap), (0.27, 0.10, gold)), 0.22, 1.0, 0.5), 0.13)


def cards_taken(rng):
    """A deck taken off the table, or put back: its edges running under a thumb."""
    leaf = lambda i: mix((0, 1, shaped(band(noise(rng, 0.03), 2400 + 260 * i, 1.2), [(0, 1), (0.03, 0)])))
    return level(room(mix(*[(0.032 * i + 0.0022 * i * i, 0.5 + 0.1 * i, leaf(i)) for i in range(6)], (0.27, 1.2, click(rng, 900, 0.02))), 0.1, 0.7, 0.12), 0.10)


def dice(rng):
    """Two dice on the table, each bouncing lower and sooner until it lies still."""
    placed = []
    for die, start in ((0, 0.0), (1, 0.045)):
        at, gap, loud = start, rng.uniform(0.13, 0.16), 1.0
        while gap > 0.018:
            pitch = rng.uniform(1500, 2100) * (1 + 0.15 * die)
            placed.append((at, loud, mix((0, 1, ring(0.07, [(pitch, 0.03, 1), (pitch * 1.62, 0.02, 0.8), (pitch * 2.4, 0.012, 0.5)])),
                                         (0, 0.7, ring(0.09, [(230, 0.06, 1), (385, 0.04, 0.5)])), (0, 0.7, click(rng, 3200, 0.004)))))
            at += gap
            gap *= rng.uniform(0.62, 0.74)
            loud *= 0.72
    return level(room(mix(*placed), 0.14, 0.8, 0.2), 0.13)


def charge(rng):
    """A battery in a double engine, a double cannon or a shield: the contact, and the hum of it coming on."""
    hum = mix((0, 1, tone(0.6, slide([(0, 70), (0.22, 220), (0.6, 232)]), "saw")), (0, 0.6, tone(0.6, slide([(0, 141), (0.22, 441), (0.6, 466)]), "saw")))
    hum = shaped(band(hum, slide([(0, 200), (0.22, 1900), (0.6, 500)]), 1.6, "low"), [(0, 0), (0.06, 0.6), (0.22, 1), (0.6, 0)])
    arcs = shaped(crackle(rng, 0.35, lambda t: 160, (2500, 7000)), [(0, 1), (0.35, 0)])
    return level(room(mix((0, 1.0, click(rng, 1900, 0.008)), (0, 0.4, plate(rng, 0.2, 720, 0.10)), (0.02, 0.5, hum), (0.02, 0.7, arcs)), 0.12, 0.7, 0.2), 0.11)


def engines(rng):
    """
    Flat out for a second and a half (ShipPower.RELEASE). The ship settles back while they catch, and is
    away a quarter of a second in (Animations.surge); then the fire dies in the nozzles.
    """
    much = [(0, 0), (0.05, 0.75), (0.22, 0.55), (0.34, 1), (1.45, 0.85), (1.9, 0.25), (2.5, 0)]
    burn = fire(rng, 2.5, slide([(0, 260), (0.34, 1100), (1.45, 800), (2.5, 160)]), slide([(0, 1200), (0.34, 3400), (1.45, 2600), (2.5, 700)]), 0.45)
    bore = drive(mix((0, 0.6, tone(2.5, slide([(0, 38), (0.34, 74), (1.45, 82), (2.5, 40)]), "saw")), (0, 0.5, tone(2.5, slide([(0, 57), (0.34, 111.5), (1.45, 123), (2.5, 60)]), "saw"))), 1.6)
    catch = mix((0, 1, shaped(tone(0.3, slide([(0, 150), (0.3, 45)])), [(0, 0), (0.004, 1), (0.3, 0)])), (0, 0.8, click(rng, 700, 0.03)))
    sparks = shaped(crackle(rng, 2.5, line([(0, 60), (0.34, 130), (1.5, 90), (2.4, 30)]), (1200, 5000)), much)
    roar = shaped(mix((0, 1, burn), (0, 0.42, band(bore, 420, 0.8, "low"))), much)
    return level(room(mix((0, 0.9, catch), (0, 1.0, drive(roar, 1.4)), (0, 0.35, sparks)), 0.18, 1.2, 0.5), 0.21)


def cannon(rng):
    """One barrel: the crack of it, the kick, and the bolt on its way (it takes four tenths: Particles.FLIGHT)."""
    size = rng.uniform(0.9, 1.1)
    crack = drive(shaped(band(noise(rng, 0.10), slide([(0, 5200), (0.10, 700)]), 0.8, "low"), [(0, 1), (0.02, 0.6), (0.10, 0)]), 2.2)
    kick = shaped(tone(0.2, slide([(0, 270 * size), (0.05, 95 * size), (0.2, 48 * size)])), [(0, 0), (0.002, 1), (0.2, 0)])
    bolt = band(tone(0.42, slide([(0, 2300 * size), (0.09, 720 * size), (0.42, 260 * size)]), "saw"), slide([(0, 6000), (0.42, 900)]), 1.2, "low")
    bolt = shaped(bolt, [(0, 0), (0.004, 1), (0.10, 0.45), (0.42, 0)])
    return level(room(mix((0, 1.0, crack), (0, 1.1, kick), (0, 0.42, bolt), (0, 0.2, plate(rng, 0.4, 310 * size, 0.25))), 0.20, 1.1, 0.4), 0.21)


def coming(rng, seconds, there, dark, bright, embers, low):
    """Something burning that gets nearer until it is `there` seconds in, and then hangs in front of the ship."""
    much = [(0, 0), (there * 0.4, 0.18), (there * 0.85, 0.85), (there, 1), (there + 0.25, 0.42), (seconds, 0)]
    burn = fire(rng, seconds, slide([(0, dark * 0.4), (there, dark), (seconds, dark * 0.5)]), slide([(0, bright * 0.45), (there, bright), (seconds, bright * 0.6)]), 0.4)
    # What it weighs: a rumble around a pitch, not a note, which would hum.
    body = band(noise(rng, seconds), slide([(0, low * 1.5), (there, low), (seconds, low * 0.8)]), 2.5)
    return shaped(mix((0, 1, burn), (0, 2.2, body), (0, 0.9, crackle(rng, seconds, lambda _t: embers, (900, 4500)))), much)


def meteor_large(rng):
    """It takes eight tenths of a second to get where it waits (Incoming.ARRIVAL)."""
    return level(room(drive(coming(rng, 1.9, 0.8, 620, 1700, 70, 52), 1.5), 0.22, 1.3, 0.5), 0.17)


def meteor_small(rng):
    return level(room(coming(rng, 1.4, 0.8, 1100, 3200, 50, 120), 0.18, 1.0, 0.35), 0.11)


def shot_coming(rng):
    """Enemy fire: the same eight tenths, with a whistle that drops as it comes."""
    whistle = shaped(tone(1.3, slide([(0, 1500), (0.8, 640), (1.3, 560)])), [(0, 0), (0.3, 0.3), (0.75, 1), (0.95, 0.25), (1.3, 0)])
    return level(room(mix((0, 1, coming(rng, 1.3, 0.8, 900, 3800, 25, 90)), (0, 0.16, whistle)), 0.2, 1.1, 0.4), 0.13)


def passing(rng):
    """Something large goes by without touching: loudest halfway, and lower once it has gone past."""
    much = [(0, 0), (0.5, 0.35), (0.85, 1), (1.2, 0.35), (1.8, 0)]
    burn = fire(rng, 1.8, slide([(0, 380), (0.75, 1000), (0.95, 520), (1.8, 170)]), slide([(0, 1500), (0.75, 3200), (0.95, 1500), (1.8, 600)]), 0.35)
    body = tone(1.8, slide([(0, 92), (0.72, 90), (1.0, 62), (1.8, 58)]), "saw")
    return level(room(shaped(mix((0, 1, burn), (0, 0.35, band(body, 340, 0.8, "low"))), much), 0.22, 1.3, 0.5), 0.15)


def lunge(rng):
    """What was waiting draws back, and comes (Incoming.RECOIL and BLOW: a third of a second between them).
    It dies away under what it hits, so that there is no hole between the two."""
    back = shaped(band(noise(rng, 0.15), slide([(0, 900), (0.15, 380)]), 1.4), [(0, 0), (0.08, 0.35), (0.15, 0.1)])
    blow = shaped(band(noise(rng, 0.33), slide([(0, 420), (0.2, 3000), (0.33, 1200)]), 1.0), [(0, 0.05), (0.2, 1), (0.33, 0)])
    return level(mix((0, 1, back), (0.13, 1, blow)), 0.12)


def hit(rng):
    """A piece of the ship is gone: the blast, the hull giving way under it, and what is left coming down."""
    size = rng.uniform(0.9, 1.1)
    crack = shaped(band(noise(rng, 0.05), 3800, 0.7, "low"), [(0, 1), (0.05, 0)])
    boom = shaped(tone(0.7, slide([(0, 165 * size), (0.09, 74 * size), (0.7, 30 * size)])), [(0, 0), (0.003, 1), (0.10, 0.5), (0.3, 0.14), (0.7, 0)])
    blast = shaped(fire(rng, 1.1, slide([(0, 3200), (0.2, 900), (1.1, 170)]), slide([(0, 4200), (1.1, 700)]), 0.5), [(0, 0), (0.004, 1), (0.16, 0.6), (0.5, 0.22), (1.1, 0)])
    torn = mix((0, 1, plate(rng, 0.7, 176, 0.45)), (0.02, 0.7, plate(rng, 0.6, 263, 0.35)), (0.05, 0.5, plate(rng, 0.5, 611, 0.25)))
    scrap = shower(rng, 1.3, 13, lambda: mix((0, 1, plate(rng, 0.22, rng.uniform(700, 2300), rng.uniform(0.06, 0.18))), (0, 0.8, click(rng, 2600))), 0.16, (0.5, 1))
    blow = drive(mix((0, 1.0, crack), (0, 1.3, boom), (0, 1.0, blast), (0, 0.24, torn)), 1.7)
    return level(room(mix((0, 1, blow), (0, 0.20, scrap)), 0.24, 1.3, 0.7), 0.30)


def rock_broken(rng):
    """A meteor shot to pieces: it splits, and the pieces knock against each other on their way."""
    split = drive(mix((0, 1, shaped(band(noise(rng, 0.22), slide([(0, 2600), (0.22, 420)]), 0.8, "low"), [(0, 1), (0.05, 0.5), (0.22, 0)])),
                      (0, 1.1, shaped(tone(0.3, slide([(0, 190), (0.3, 52)])), [(0, 0), (0.003, 1), (0.3, 0)])),
                      (0.03, 0.8, shaped(band(noise(rng, 0.09), 1100, 1.2), [(0, 1), (0.09, 0)]))), 2.0)
    grit = shaped(fire(rng, 0.9, slide([(0, 900), (0.9, 200)]), 1900, 0.5), [(0, 0.5), (0.2, 0.25), (0.9, 0)])
    bits = shower(rng, 0.95, 26, lambda: mix((0, 1, stone(rng, 0.06, rng.uniform(420, 1500))), (0, 0.4, click(rng, 1800, 0.004))), 0.05)
    return level(room(mix((0, 1, split), (0, 0.35, grit), (0, 0.42, bits)), 0.22, 1.2, 0.5), 0.24)


def bounce(rng):
    """A small rock on smooth plate: a knock, the whole side of the ship ringing after it, and crumbs."""
    knock = mix((0, 1, click(rng, 1300, 0.012)), (0, 1, shaped(tone(0.08, slide([(0, 340), (0.08, 150)])), [(0, 1), (0.08, 0)])))
    crumbs = shower(rng, 0.5, 6, lambda: stone(rng, 0.05, rng.uniform(900, 2000)), 0.06)
    return level(room(mix((0, 1, knock), (0, 0.40, plate(rng, 1.0, 348, 0.85)), (0, 0.16, crumbs)), 0.2, 1.1, 0.4), 0.18)


def shield(rng):
    """The wall comes up at once, stands for a second and a half (ShipPower.RELEASE), and goes."""
    much = [(0, 0), (0.12, 1), (0.5, 0.7), (1.45, 0.55), (2.0, 0)]
    rise = lambda k: slide([(0, 95 * k), (0.16, 164.8 * k), (2.0, 164.8 * k)])
    hum = mix(*[(0, loud, tone(2.0, rise(k), "saw")) for k, loud in ((1, 0.6), (1.004, 0.6), (1.5, 0.35), (2.006, 0.3))])
    hum = band(hum, slide([(0, 300), (0.14, 2400), (0.6, 1000), (2.0, 420)]), 1.3, "low")
    glass = mix(*[(0, loud, [v * (0.6 + 0.4 * math.sin(2 * math.pi * slow * i / RATE)) for i, v in enumerate(tone(2.0, rise(k)))])
                  for k, loud, slow in ((8.01, 0.5, 5.3), (12.03, 0.35, 7.1), (15.98, 0.25, 6.2))])
    arcs = crackle(rng, 2.0, line([(0, 260), (0.3, 70), (2.0, 30)]), (3000, 8000))
    return level(room(shaped(mix((0, 1, hum), (0, 0.16, glass), (0, 0.7, arcs)), much), 0.25, 1.1, 0.5), 0.14)


def shield_hit(rng):
    """Something runs into the wall, and it is the wall that answers."""
    spark = shaped(crackle(rng, 0.5, line([(0, 1400), (0.5, 40)]), (2200, 8000)), [(0, 1), (0.5, 0)])
    zap = shaped(band(tone(0.35, slide([(0, 1900), (0.35, 210)]), "saw"), slide([(0, 5200), (0.35, 700)]), 1.6, "low"), [(0, 0), (0.003, 1), (0.35, 0)])
    wall = ring(0.9, [(659, 0.8, 1), (988, 0.6, 0.7), (1322, 0.5, 0.5), (2640, 0.3, 0.35), (3957, 0.2, 0.2)])
    thud = shaped(tone(0.25, slide([(0, 180), (0.25, 60)])), [(0, 0), (0.003, 1), (0.25, 0)])
    return level(room(mix((0, 0.9, thud), (0, 0.5, zap), (0, 0.32, wall), (0, 0.8, spark)), 0.26, 1.1, 0.5), 0.21)


def crates(rng):
    """Goods moved between holds: a crate set down, and its lid."""
    box = lambda pitch: mix((0, 1, ring(0.25, [(pitch, 0.13, 1), (pitch * 1.71, 0.09, 0.7), (pitch * 2.63, 0.06, 0.4)])), (0, 1, click(rng, 900, 0.015)))
    return level(room(mix((0, 1, box(142)), (0.13, 0.7, box(188)), (0.2, 0.16, plate(rng, 0.2, 980, 0.10))), 0.16, 0.9, 0.25), 0.14)


def hatch(rng):
    """Somebody comes aboard, or leaves: the air of the lock, and the door."""
    air = shaped(band(noise(rng, 0.4), slide([(0, 5200), (0.4, 2300)]), 0.9), [(0, 0), (0.02, 1), (0.15, 0.45), (0.4, 0)])
    door = mix((0, 1, shaped(tone(0.14, slide([(0, 170), (0.14, 80)])), [(0, 1), (0.14, 0)])), (0, 0.35, plate(rng, 0.3, 300, 0.2)), (0, 0.7, click(rng, 1100, 0.012)))
    return level(room(mix((0, 0.9, air), (0.33, 1, door)), 0.16, 0.9, 0.25), 0.11)


def coins(rng):
    """Cosmic credits, a handful, into the purse."""
    coin = lambda: (lambda f: mix((0, 1, ring(0.4, [(f, 0.3, 1), (f * 1.52, 0.22, 0.8), (f * 2.41, 0.12, 0.5)])), (0, 0.5, click(rng, 5000, 0.003))))(rng.uniform(2500, 3300))
    return level(room(mix(*[(at, loud, coin()) for at, loud in ((0, 0.7), (0.07, 1), (0.13, 0.6), (0.21, 0.85), (0.33, 0.5))]), 0.12, 0.7, 0.2), 0.10)


def button(rng):
    """A switch on a control panel."""
    return level(mix((0, 0.6, click(rng, 2000, 0.004)), (0.028, 1, click(rng, 1300, 0.007)), (0.028, 0.4, ring(0.06, [(520, 0.035, 1), (1370, 0.02, 0.5)]))), 0.035)


def your_turn(rng):
    """The table is waiting: two soft notes, a fourth apart."""
    note = lambda f: ring(0.9, [(f, 0.7, 1), (f * 2, 0.4, 0.35), (f * 3.01, 0.2, 0.15)])
    return level(room(mix((0, 0.8, note(587.3)), (0.12, 1, note(784))), 0.25, 1.0, 0.5), 0.11)


def countdown(rng):
    """A second less to the start: a lamp going out on the board."""
    return level(room(mix((0, 1, ring(0.3, [(523.3, 0.22, 1), (1046.5, 0.12, 0.4)])), (0, 0.6, click(rng, 1700))), 0.2, 0.9, 0.3), 0.12)


def horn(rng):
    """And off: what a truck says when it leaves."""
    chord = lambda s: mix(*[(0, 0.5, brass(s, f, 0.07)) for f in (233.1, 293.7, 349.2)])
    return level(room(mix((0, 0.9, chord(0.22)), (0.29, 1, chord(1.0))), 0.28, 1.4, 0.7), 0.19)


def refused(rng):
    """The server said no: a dull buzzer, twice."""
    buzz = lambda s: shaped(band(mix((0, 1, tone(s, 146.8, "saw")), (0, 0.8, tone(s, 155.6, "saw"))), 720, 1.1, "low"), [(0, 0), (0.008, 1), (s - 0.03, 0.8), (s, 0)])
    return level(room(mix((0, 0.9, buzz(0.10)), (0.145, 1, buzz(0.20))), 0.08, 0.7, 0.12), 0.11)


def reward(rng):
    """The podium comes up from the last place to the first (Animations.STAGGER), and the winner has the chord."""
    placed = [(0, 0.7, brass(0.16, 349.2)), (0.14, 0.75, brass(0.16, 440)), (0.28, 0.8, brass(0.16, 523.3))]
    placed += [(0.44, 0.62, brass(1.7, f, 0.09)) for f in (349.2, 440, 523.3, 698.5)]
    placed.append((0.44, 0.9, shaped(tone(0.5, slide([(0, 130), (0.5, 60)])), [(0, 0), (0.004, 1), (0.5, 0)])))
    glint = lambda: (lambda f: ring(0.7, [(f, 0.5, 1), (f * 2.76, 0.2, 0.3)]))(rng.choice((2793.8, 3520, 4186, 5587.7)))
    placed += [(0.5 + 0.09 * i + rng.uniform(0, 0.04), 0.09, glint()) for i in range(12)]
    return level(room(mix(*placed), 0.3, 1.4, 0.9), 0.19)


EFFECTS = {make.__name__.replace("_", "-"): make for make in (
    tile_picked, tile_placed, tile_rotated, timer_flipped, timer_urgent, card_revealed, cards_taken, dice, charge, engines, cannon,
    meteor_large, meteor_small, shot_coming, passing, lunge, hit, rock_broken, bounce, shield, shield_hit, crates, hatch, coins,
    button, your_turn, countdown, horn, refused, reward)}

# What is heard again and again is not the same every time: these are made more than once (Sound says how often).
AGAIN = {"tile-placed": 3, "cannon": 4, "hit": 3}


def files():
    for name in EFFECTS:
        for turn in range(1, AGAIN.get(name, 1) + 1):
            yield name, f"{name}-{turn}" if name in AGAIN else name


def write(samples, path):
    with wave.open(str(path), "w") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(struct.pack(f"<{len(samples)}h", *(int(v * 32767) for v in samples)))


def make(job):
    out, name, file = job
    # Its own dice, thrown the same way every time: a rebuild changes nothing, and neither does another effect.
    samples = EFFECTS[name](random.Random(file))
    write(samples, out / f"{file}.wav")
    return f"  {file:14} {len(samples) / RATE:4.2f} s  loudest {loudest(samples):.3f}  peak {max(map(abs, samples)):.2f}"


def main():
    out = Path(sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/sound")
    out.mkdir(parents=True, exist_ok=True)
    wanted = [(out, name, file) for name, file in files() if not sys.argv[2:] or name in sys.argv[2:]]
    with Pool() as pool:
        for said in pool.imap(make, wanted):
            print(said)
    print(f"{len(wanted)} files in {out}")


if __name__ == "__main__":
    main()
