# The generated assets

Two things here are built by a script rather than drawn or recorded, so anyone who clones the
repository can rebuild them instead of inheriting files nobody can reproduce.

## The English cards

```bash
tools/cards/generate-english-cards.sh
```

Reads `src/main/resources/image/card/it/{0..39}.jpg` and writes `en/`. Needs ImageMagick 7 and
python3. The two card backs carry no text and are shared, so they are not touched.

**Only the title plaque is Italian.** Everything else on a card is iconography — verified on the
Slavers, Planets, Epidemic, Meteor Swarm, Abandoned Station and Combat Zone cards, the last being
the most textual card in the game and still only icons.

**The plaque is identical and pixel-aligned across all forty.** That is what makes this possible:
compositing the per-pixel maximum of the whole deck erases the dark lettering almost everywhere
and leaves a clean plaque, rivets and edges sharp.

The measurements, none of them guessed:

| | | |
|---|---|---|
| Clean plaque | per-pixel maximum of the forty, then `-morphology Convolve Blur:0x7,0` | the **horizontal** blur removes what survives in the middle without touching the vertical gradient; the vertical one leaves streaks and a visible seam |
| Rectangle replaced | `268×31+32+20` | inside the plaque, clear of the rivets at x≈19 and x≈309 |
| Typeface | **Anton** (SIL Open Font License, so it lives in the repository) | ten candidates compared: the only one with the original's heavy condensed grotesque, flat-apex A and spurred G. Impact was close but is proprietary |
| Cap height | **18 px** | measured on the ink bounding box of seven different cards — 18 on every one |
| Ink | `#2A2A2D` | sampled from the core of the original glyphs |
| Position | `gravity North`, offset `+0+28` | where the original's capitals start |
| Widest title | **252 px** | `STAZIONE ABBANDONATA`, the longest, takes 250 |
| Rendering | drawn at `pointsize 120`, then reduced by Lanczos to `18/cap` | no whole point size lands on exactly 18 px (20 gives 17, 21 gives 19); going through a reduction gets the sub-pixel placement and edges as soft as the original's |
| Grain | **none** | tried and rejected: `-spread` plus noise corrodes the glyphs and reads far rougher than the original |

The titles are read from the `type` field of `src/main/resources/json/Cards.json`, so the art and
the deck cannot drift apart, and they are the game's own English names — the same ones the
terminal interface already printed.

The artwork remains Cranio Creations'. This is the same image with its title redrawn, for the
same university project.

## The sound effects

```bash
python3 tools/sounds/generate-sounds.py src/main/resources/sound
```

Ten WAVs, synthesised from oscillators and noise. No recordings were downloaded, for the same
reason the cards are generated: what ships can be rebuilt from what is here, and there is no
third-party licence to trace. Pure Python with a fixed seed, so they are byte-identical on any
machine — continuous integration regenerates them and fails if one moved.

| | What it is | Length |
|---|---|---|
| `tile-placed` | a low wooden knock, 190→120 Hz, with a little noise for body | 110 ms |
| `tile-picked` | a blip upwards, 430→700 Hz, square | 70 ms |
| `tile-rotated` | a dry tick | 35 ms |
| `timer-flipped` | sand starting to run: noise swelling and falling over a low sine | 420 ms |
| `timer-urgent` | 880 Hz square, one a second for the last ten | 65 ms |
| `card-revealed` | a short rustle over a sine rising 520→880 Hz | 170 ms |
| `hit` | a thud: dark noise over a sine falling 140→60 Hz | 260 ms |
| `cannon` | a sawtooth diving 760→180 Hz | 200 ms |
| `refused` | two square notes down, 320 then 220 Hz | 245 ms |
| `reward` | four notes up: C, E, G, C | 690 ms |

They are levelled by **RMS**, not by peak, and that matters. Matching peaks made a refused click
louder than the hull taking a hit, because a square wave sits near its peak throughout while a
noise-and-sine mix only touches it once. The levels run deliberately from the tick, the quietest
thing in the game, to the hit, the loudest.
