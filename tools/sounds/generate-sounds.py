#!/usr/bin/env python3
"""
Synthesises the game's sound effects.

The effects are generated rather than recorded, for the same reason the English card art is
generated: what ships can be rebuilt from what is in this repository, and nothing here carries a
licence that has to be traced. They are deliberately plain — short, chiptune-ish shapes that suit
the cartoon artwork without pretending to be recordings.

    python3 tools/sounds/generate-sounds.py src/main/resources/sound

Each effect below says, in words, what it is.
"""

import math
import random
import struct
import sys
import wave
from pathlib import Path

RATE = 44100


def envelope(n, attack=0.01, release=0.5):
    """A simple rise and fall, so nothing starts or stops with a click."""
    a = max(1, int(n * attack))
    r = max(1, int(n * release))
    out = []
    for i in range(n):
        if i < a:
            out.append(i / a)
        elif i > n - r:
            out.append(max(0.0, (n - i) / r))
        else:
            out.append(1.0)
    return out


def tone(freq_from, freq_to, ms, kind="sine", amp=0.5, attack=0.01, release=0.5):
    n = int(RATE * ms / 1000)
    env = envelope(n, attack, release)
    phase, out = 0.0, []
    for i in range(n):
        f = freq_from + (freq_to - freq_from) * (i / max(1, n - 1))
        phase += 2 * math.pi * f / RATE
        if kind == "square":
            v = 1.0 if math.sin(phase) >= 0 else -1.0
        elif kind == "saw":
            v = 2 * ((phase / (2 * math.pi)) % 1.0) - 1
        else:
            v = math.sin(phase)
        out.append(v * amp * env[i])
    return out


def noise(ms, amp=0.5, attack=0.005, release=0.9, colour=0.0):
    """White noise, optionally dulled towards brown by averaging with the previous sample."""
    n = int(RATE * ms / 1000)
    env = envelope(n, attack, release)
    out, last = [], 0.0
    for i in range(n):
        v = random.uniform(-1, 1)
        v = colour * last + (1 - colour) * v
        last = v
        out.append(v * amp * env[i])
    return out


def mix(*parts):
    longest = max(len(p) for p in parts)
    out = [0.0] * longest
    for part in parts:
        for i, v in enumerate(part):
            out[i] += v
    return out


def level(samples, loudness):
    """Scale to a declared loudness, measured as RMS rather than peak.

    Without this the effects land wherever their own arithmetic leaves them. Normalising the peak
    is not enough either: a square wave sits near its own peak throughout, while a noise-and-sine
    mix only touches it once, so matching peaks made a refused click sound louder than the hull
    taking damage. The numbers below are a deliberate order in perceived loudness — a hit is the
    loudest thing in the game, a tile tick the quietest.
    """
    rms = math.sqrt(sum(v * v for v in samples) / len(samples)) or 1.0
    out = [v / rms * loudness for v in samples]
    peak = max(abs(v) for v in out)
    if peak > 0.95:  # a peaky shape would clip at its target RMS
        out = [v * 0.95 / peak for v in out]
    return out


def chain(*parts):
    out = []
    for p in parts:
        out.extend(p)
    return out


def write(samples, path):
    with wave.open(str(path), "w") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(
            struct.pack("<h", int(max(-1.0, min(1.0, v)) * 32767)) for v in samples))


EFFECTS = {
    # A tile settling onto the hull: a low wooden knock with a little body.
    "tile-placed": lambda: level(mix(tone(190, 120, 110, "sine", 0.7, release=0.8),
                                     noise(45, 0.25, colour=0.75)), 0.18),

    # Lifting a tile off the board: a short blip upwards.
    "tile-picked": lambda: level(tone(430, 700, 70, "square", 0.35, release=0.7), 0.13),

    # A quarter turn: a dry tick.
    "tile-rotated": lambda: level(noise(35, 0.3, colour=0.55), 0.10),

    # The hourglass turned over: sand starting to run.
    "timer-flipped": lambda: level(mix(noise(420, 0.4, attack=0.25, release=0.6, colour=0.85),
                                       tone(320, 240, 420, "sine", 0.18, release=0.8)), 0.20),

    # One of the last ten seconds.
    "timer-urgent": lambda: level(tone(880, 880, 65, "square", 0.3, release=0.6), 0.17),

    # A card turned face up.
    "card-revealed": lambda: level(mix(noise(120, 0.28, attack=0.02, release=0.85, colour=0.6),
                                       tone(520, 880, 170, "sine", 0.32, release=0.7)), 0.20),

    # Something struck the ship.
    "hit": lambda: level(mix(noise(260, 0.75, release=0.85, colour=0.88),
                             tone(140, 60, 240, "sine", 0.55, release=0.8)), 0.34),

    # A cannon firing.
    "cannon": lambda: level(mix(tone(760, 180, 200, "saw", 0.5, release=0.75),
                                noise(90, 0.35, colour=0.7)), 0.30),

    # The server said no: two notes down.
    "refused": lambda: level(chain(tone(320, 320, 95, "square", 0.32, release=0.5),
                                   tone(220, 220, 150, "square", 0.32, release=0.6)), 0.16),

    # The flight is over: four notes up.
    "reward": lambda: level(chain(tone(523, 523, 130, "square", 0.3, release=0.45),
                                  tone(659, 659, 130, "square", 0.3, release=0.45),
                                  tone(784, 784, 130, "square", 0.3, release=0.45),
                                  tone(1047, 1047, 300, "square", 0.32, release=0.7)), 0.28),

    # The engines opened up: a roar that swells and runs out.
    "engines": lambda: level(mix(noise(1300, 0.8, attack=0.12, release=0.75, colour=0.93),
                                 tone(48, 92, 1300, "saw", 0.28, attack=0.15, release=0.7)), 0.30),

    # A shield coming up: a hum with a shimmer over it.
    "shield": lambda: level(mix(tone(180, 300, 700, "sine", 0.45, attack=0.08, release=0.7),
                                tone(720, 1210, 700, "sine", 0.16, attack=0.2, release=0.7),
                                noise(160, 0.12, attack=0.02, release=0.9, colour=0.4)), 0.24),

    # A small meteor thrown back by the plating: a knock, and the plate ringing after it.
    "bounce": lambda: level(mix(noise(40, 0.45, colour=0.6),
                                tone(410, 380, 260, "sine", 0.40, release=0.85),
                                tone(1130, 1090, 340, "sine", 0.18, release=0.9)), 0.24),
}


def main():
    out = Path(sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/sound")
    out.mkdir(parents=True, exist_ok=True)
    random.seed(20250830)  # the same noise every time, so a rebuild changes nothing
    for name, make in EFFECTS.items():
        path = out / f"{name}.wav"
        write(make(), path)
        print(f"  {name}.wav  {path.stat().st_size // 1024} KB")
    print(f"{len(EFFECTS)} effects in {out}")


if __name__ == "__main__":
    main()
