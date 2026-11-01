#!/usr/bin/env python3
"""
Synthesises the game's background music: one loop for the menus, one for building, one for flight.

Generated rather than recorded, like the sound effects next to it, so that what ships can be
rebuilt from this repository and nothing in it has a licence to trace. Nobody has listened to
these while writing them: every choice below is on paper, and what can be measured is measured
and printed at the end — length, loudness, peaks, and how big a jump the loop makes where it wraps.

    python3 tools/sounds/generate-music.py src/main/resources/music

Mono at 22 050 Hz: background music sits under the effects and the game's own noise, and three
loops at CD quality would weigh more than every image in the game put together.
"""

import math
import random
import struct
import sys
import wave
from pathlib import Path

RATE = 22050
random.seed(2550)


def freq(note):
    """MIDI note number to hertz: 69 is the A above middle C."""
    return 440.0 * 2 ** ((note - 69) / 12)


# --- Instruments. Each returns a list of samples, starting at the note's start. -------------

def adsr(n, attack, decay, sustain, release):
    a, d, r = int(attack * RATE), int(decay * RATE), int(release * RATE)
    out = []
    for i in range(n + r):
        if i < a:
            v = i / max(1, a)
        elif i < a + d:
            v = 1 - (1 - sustain) * (i - a) / max(1, d)
        elif i < n:
            v = sustain
        else:
            v = sustain * max(0.0, 1 - (i - n) / max(1, r))
        out.append(v)
    return out


def pad(note, seconds):
    """Three slightly detuned triangles, slow to rise and to fade: the chords."""
    n = int(seconds * RATE)
    env = adsr(n, 0.5, 0.3, 0.8, 0.9)
    out = [0.0] * len(env)
    for cents in (-7, 0, 7):
        f = freq(note) * 2 ** (cents / 1200)
        phase = random.random()
        for i in range(len(env)):
            p = (phase + f * i / RATE) % 1.0
            out[i] += (4 * abs(p - 0.5) - 1) * env[i] / 3
    return lowpass(out, 1400)


def bell(note, seconds):
    """Two-operator FM with a falling index: bright when struck, a sine as it rings out."""
    n = int(max(seconds, 1.6) * RATE)
    f = freq(note)
    out = []
    for i in range(n):
        t = i / RATE
        index = 2.2 * math.exp(-t * 5)
        mod = math.sin(2 * math.pi * f * 3.5 * t) * index
        out.append(math.sin(2 * math.pi * f * t + mod) * math.exp(-t * 2.2))
    return out


def pluck(note, seconds):
    """Karplus-Strong: a burst of noise through a delay line that averages itself into a string."""
    period = max(2, int(RATE / freq(note)))
    line = [random.uniform(-1, 1) for _ in range(period)]
    n = int(max(seconds, 0.6) * RATE)
    out = []
    for i in range(n):
        v = line[i % period]
        line[i % period] = 0.496 * (v + line[(i + 1) % period])
        out.append(v)
    return lowpass(out, 3500)


def bass(note, seconds):
    """A triangle with a little of a sine an octave under it: round, but with enough of its
    harmonics left that a laptop's speakers, which stop well above it, still carry the line."""
    n = int(seconds * RATE)
    env = adsr(n, 0.005, 0.08, 0.65, 0.06)
    f = freq(note)
    out = []
    for i in range(len(env)):
        t = i / RATE
        p = (f * t) % 1.0
        out.append(((4 * abs(p - 0.5) - 1) * 0.75 + math.sin(math.pi * f * t) * 0.35) * env[i])
    return lowpass(out, 900)


def kick(_note, _seconds):
    """A sine falling from 110 Hz to 45 Hz: felt more than heard."""
    n = int(0.22 * RATE)
    out, phase = [], 0.0
    for i in range(n):
        t = i / RATE
        phase += 2 * math.pi * (45 + 65 * math.exp(-t * 30)) / RATE
        out.append(math.sin(phase) * math.exp(-t * 14))
    return out


def hat(_note, _seconds):
    """Noise with the low end taken out, gone in forty milliseconds."""
    n = int(0.05 * RATE)
    noise = [random.uniform(-1, 1) for _ in range(n)]
    low = lowpass(noise, 4000)
    return [(noise[i] - low[i]) * math.exp(-i / RATE * 70) for i in range(n)]


def snare(_note, _seconds):
    """A short burst of noise over a low tone."""
    n = int(0.16 * RATE)
    noise = lowpass([random.uniform(-1, 1) for _ in range(n)], 5000)
    return [(noise[i] * 0.8 + math.sin(2 * math.pi * 185 * i / RATE) * 0.4) * math.exp(-i / RATE * 22)
            for i in range(n)]


# --- Processing. ------------------------------------------------------------------------------

def lowpass(samples, cutoff):
    """One pole: enough to take the edge off, not enough to sound filtered."""
    alpha = 1 - math.exp(-2 * math.pi * cutoff / RATE)
    out, y = [], 0.0
    for x in samples:
        y += alpha * (x - y)
        out.append(y)
    return out


def echo(samples, seconds, feedback, mix):
    delay = int(seconds * RATE)
    out = list(samples)
    for i in range(delay, len(out)):
        out[i] += out[i - delay] * feedback
    return [samples[i] * (1 - mix) + out[i] * mix for i in range(len(samples))]


# --- The pieces. --------------------------------------------------------------------------------

class Track:
    """Notes placed on a grid of beats, rendered three times, of which the second pass is kept: the
    tails and echoes of the end of the first pass are what the second begins with, so the loop
    wraps the way it would if the music had simply kept playing."""

    def __init__(self, bpm, bars):
        self.beat = 60.0 / bpm
        self.length = bars * 4 * self.beat
        self.voices = {}

    def add(self, voice, instrument, note, beat, beats, gain):
        self.voices.setdefault(voice, []).append((instrument, note, beat, beats, gain))

    def render(self, effects):
        loop = int(self.length * RATE)
        total = 3 * loop + 3 * RATE
        mix = [0.0] * total
        for voice, notes in self.voices.items():
            part = [0.0] * total
            for instrument, note, beat, beats, gain in notes:
                # Rendered once and placed in both passes: a string or a hat drawn afresh for the
                # second pass would not match its own tail at the start, and the wrap would click.
                sound = instrument(note, beats * self.beat)
                for repeat in (0, 1, 2):
                    start = repeat * loop + int(beat * self.beat * RATE)
                    for i, v in enumerate(sound):
                        if start + i < total:
                            part[start + i] += v * gain
            for effect in effects.get(voice, []):
                part = effect(part)
            for i in range(total):
                mix[i] += part[i]
        # A third pass, only to check that the second is what playing on would have sounded like:
        # if the third repeats it sample for sample, wrapping round is the same as carrying on.
        self.wrap_error = max(abs(mix[loop + i] - mix[2 * loop + i]) for i in range(loop))
        return mix[loop:2 * loop]


def chord_tones(root, minor):
    return [root, root + (3 if minor else 4), root + 7]


def menu():
    """Calm and wide: four chords two bars each, a slow bell over them, everything echoing."""
    t = Track(bpm=72, bars=8)
    chords = [(57, True), (53, False), (55 + 5, False), (55, False)]  # Am, F, C, G
    roots = [45, 41, 48, 43]
    melody = [  # (beat, note): A minor, mostly chord tones, nothing faster than a beat
        (0, 76), (2, 72), (4, 69), (6, 71),
        (8, 69), (10, 72), (12, 74), (14, 72),
        (16, 76), (18, 79), (20, 76), (22, 74),
        (24, 74), (26, 67), (28, 71), (30, 69)]
    for k, ((root, minor), bass_root) in enumerate(zip(chords, roots)):
        for note in chord_tones(root, minor):
            t.add("pad", pad, note, k * 8, 8, 0.16)
        t.add("bass", bass, bass_root, k * 8, 3.5, 0.20)
        t.add("bass", bass, bass_root, k * 8 + 4, 3.5, 0.17)
    for beat, note in melody:
        t.add("bell", bell, note, beat, 2, 0.21)
    t.effects = {"bell": [lambda s: echo(s, t.beat * 0.75, 0.38, 0.35)],
                 "pad": [lambda s: echo(s, t.beat * 1.5, 0.25, 0.2)]}
    return t


def building():
    """Busy and light: a plucked arpeggio in eighths, a bass that bounces, a quiet kick and hat."""
    t = Track(bpm=112, bars=8)
    progression = [(48, False), (45, True), (41, False), (43, False),
                   (48, False), (45, True), (50, True), (43, False)]  # C Am F G C Am Dm G
    for bar, (root, minor) in enumerate(progression):
        tones = chord_tones(root + 12, minor)
        pattern = [tones[0], tones[2], tones[1] + 12, tones[2], tones[0] + 12, tones[2], tones[1] + 12, tones[2]]
        for i, note in enumerate(pattern):
            t.add("pluck", pluck, note, bar * 4 + i * 0.5, 0.5, 0.36)
        b = bar * 4
        for beat, note, beats in ((0, root - 12, 1.5), (1.5, root - 5, 0.5), (2, root - 12, 1), (3, root, 1)):
            t.add("bass", bass, note, b + beat, beats * 0.9, 0.14)
        for beat in (0, 2):
            t.add("drums", kick, 0, b + beat, 1, 0.17)
        for beat in (0.5, 1.5, 2.5, 3.5):
            t.add("drums", hat, 0, b + beat, 0.25, 0.14)
    t.effects = {"pluck": [lambda s: echo(s, t.beat * 0.75, 0.3, 0.25)]}
    return t


def flight():
    """Driving and minor: bass in eighths, a dark pad, four on the floor with a snare on two and
    four. The last two bars land on A major, which pulls back to D minor where the loop starts."""
    t = Track(bpm=124, bars=8)
    progression = [(50, True), (50, True), (46, False), (46, False),
                   (48, False), (48, False), (45, False), (45, False)]  # Dm Dm Bb Bb C C A A
    for bar, (root, minor) in enumerate(progression):
        b = bar * 4
        if bar % 2 == 0:
            for note in chord_tones(root + 12, minor):
                t.add("pad", pad, note, b, 8, 0.14)
        for i in range(8):
            t.add("bass", bass, root - 12 + (12 if i % 4 == 3 else 0), b + i * 0.5, 0.45, 0.15)
        for beat in range(4):
            t.add("drums", kick, 0, b + beat, 1, 0.22)
            t.add("drums", hat, 0, b + beat + 0.5, 0.25, 0.13)
        for beat in (1, 3):
            t.add("drums", snare, 0, b + beat, 1, 0.19)
        tones = chord_tones(root + 24, minor)
        for i, note in enumerate([tones[0], tones[1], tones[2], tones[1]]):
            t.add("pluck", pluck, note, b + i + 0.5 * (bar % 2), 0.5, 0.22)
    t.effects = {"pluck": [lambda s: echo(s, t.beat * 0.75, 0.35, 0.3)]}
    return t


# --- Writing, and measuring what was written. -----------------------------------------------------

def master(samples, rms_db=-20.0, peak_db=-1.0):
    """Soft-clipped, brought to a background loudness, and never past the peak ceiling."""
    mean = sum(samples) / len(samples)
    samples = [math.tanh((s - mean) * 1.4) / 1.4 for s in samples]
    rms = math.sqrt(sum(s * s for s in samples) / len(samples))
    gain = 10 ** (rms_db / 20) / rms
    peak = max(abs(s) for s in samples) * gain
    ceiling = 10 ** (peak_db / 20)
    if peak > ceiling:
        gain *= ceiling / peak
    return [s * gain for s in samples]


def write(path, samples):
    with wave.open(str(path), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, s)) * 32767)) for s in samples))


def report(name, samples, wrap_error):
    db = lambda x: 20 * math.log10(max(x, 1e-9))
    rms = math.sqrt(sum(s * s for s in samples) / len(samples))
    peak = max(abs(s) for s in samples)
    # Where the energy is. Background music that lives in the bass vanishes on a laptop's
    # speakers, which do not go that low, and leaves only a faint tune behind.
    low = lowpass(lowpass(samples, 200), 200)
    high = [samples[i] - v for i, v in enumerate(lowpass(lowpass(samples, 2000), 2000))]
    energy = lambda xs: sum(v * v for v in xs)
    total = energy(samples)
    lows, highs = energy(low) / total, energy(high) / total
    print(f"{name:9s} {len(samples) / RATE:5.1f} s   RMS {db(rms):6.1f} dBFS   picco {db(peak):5.1f} dBFS   "
          f"bassi {lows:4.0%}  medi {max(0.0, 1 - lows - highs):4.0%}  acuti {highs:4.0%}   "
          f"giunta: diverso dal suonare di seguito di {wrap_error:.1e}")


def main():
    out = Path(sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/music")
    out.mkdir(parents=True, exist_ok=True)
    for name, piece in (("menu", menu), ("building", building), ("flight", flight)):
        track = piece()
        samples = master(track.render(track.effects))
        write(out / f"{name}.wav", samples)
        report(name, samples, track.wrap_error)


if __name__ == "__main__":
    main()
