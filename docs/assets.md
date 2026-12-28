# The generated assets

The pictures and sounds here are built by scripts rather than drawn or recorded by hand, so anyone
who clones the repository can rebuild them instead of inheriting files nobody can reproduce.

## The cards

```bash
python3 tools/art/cards/deck.py            # the whole deck, a little over a minute
python3 tools/art/cards/deck.py 8 9 back1  # only these
```

Writes `src/main/resources/image/card/{it,en}/{0..39}.jpg` and the two backs, `covered_1.jpg` and
`covered_2.jpg`, at 720×1104. Nothing in them comes from the cards of the board game: ships, rocks,
planets, icons and lettering are all drawn here.

**What a card is worth is read from `Cards.json`**, never typed twice: cannons, credits, days,
crates, and the side every shot and meteor comes from. The meteors in the picture arrive from the
same sides as the ones in the row under them, and the crates on an abandoned station are the ones
it gives. After changing a card in the deck, draw it again. `CardArtTest` fails if a card has no
picture, but it cannot tell that a picture is out of date.

**Only the title is language.** Everything else is a picture, so each drawing is made once and
written on twice. The backs carry no text and are shared.

It happens in two steps:

| | |
|---|---|
| `draw.swift` | draws a scene through Metal, at three times the size it is kept |
| `scenes/*.metal` | one scene for each kind of card: the shapes, and what they are painted with |
| `hull.metal`, `world.metal`, `pen.metal` | what scenes share: plating and rivets, planets, and the ink strokes, flames and skies |
| `draw.metal` | from shapes to a drawing: three flat tones, hatching that follows the form, ink where the shape ends, paper grain |
| `Card.java` | the frame, the title and the numbers |
| `deck.py` | which scene, sky and paint each card has |

Level I and level II enemies are the same ship. The one at level I carries fewer guns and other
colours.

**It needs a Mac**, because of Metal, with the Xcode command line tools, python3 and the project's
JDK. That is why the images are committed, and why continuous integration checks that they are all
there rather than drawing them again. On the same machine they come out byte for byte the same.

## The modules, what is loaded on them, and the icons

```bash
python3 tools/art/cards/tiles.py                 # everything, about a minute
python3 tools/art/cards/tiles.py 96 119 covered  # only these modules
python3 tools/art/cards/tiles.py load human      # only what goes in the modules, and this token
python3 tools/art/cards/tiles.py tokens          # only the icons, a few seconds
python3 tools/art/cards/tiles.py flight          # only the meteors that fly at a ship
python3 tools/art/cards/tiles.py players         # only the truckers and their shuttles
python3 tools/art/cards/tiles.py route           # only the ring they go round
python3 tools/art/cards/tiles.py skies           # only what is behind the screens
python3 tools/art/cards/tiles.py timer           # only the hourglass
python3 tools/art/cards/tiles.py title           # only the name of the game and its icon
```

Writes `src/main/resources/image/components/{0..155}-{0..3}.png` and `covered.png` at 360×360, what
goes in them in `components/load`, and in `image/misc`, at 192×192, what is drawn by itself: the
crates, the crew, and the signs of the route, the players' plates and the messages. They come out of the same drawing tools as the cards, so what is said above about them holds
here too.

**Each module is drawn four times**, once for every way it can be turned. They are seen from a little
below, so they have a near side, and the light comes from the upper left: turning the picture would
turn both, and a ship would be lit from four directions at once.

**The meteors that fly at a ship are a film**: in `image/flight`, eight pictures that go round, for
each of the two sizes and each side they can come from. They are the rocks of the cards, and only the
fire moves. A flame in `pen.metal` takes a time for this: left out, it is the picture it always was,
so the cards do not change. Where the rock is in the picture is written in `tiles.py` and in
`Incoming.java`, and `FlightArtTest` checks that it is there.

**Each colour is somebody**: in `image/players`, a trucker looking out of a porthole of that colour,
and the shuttle they go round the route with. The porthole is there for the small sizes, where the
colour is all that can be read. The shuttle is drawn for 24 ways it can be going, on a route as
flattened as the one in `Track.java`, and the game turns the nearest one by the little that is left.

**The route is an object, and the code only lights it.** `image/route` has the ring for a lap of 18 steps
and for one of 24. Its arrows are dark glass: `Route.java` draws the light in them, the shuttles and
their trails. `Track.java` has the numbers the ring was drawn with, and `TrackTest` looks for every
arrow in the picture where the code would light it.

**The skies** are in `image/space`: the four truckers on their way for the first screens, the yard for
the menus and for building, open space for the flight. They are dark where the panels and the ship go.

**The hourglass** is drawn 25 times, from full to run out, in `image/timer`. `Hourglass.java` fades one
picture into the next while the seconds go by, and turns it over when a player does.

**The typeface** of the titles and of the numbers is Lamiera, the letters of that name made narrower.
`java tools/art/Typeface.java src/main/resources/font` cuts it, and `generate.sh` does too. It has capitals,
digits, the accents of Italian and of its neighbours, and signs; a small letter is the same as its
capital. After changing it, draw the cards again: their titles are written in it.

**The name of the game** is `scenes/title.metal`: letters cut from sheet metal and bolted to pipes, none of
them from a font. `variant=1` leaves out the plate under it. **The icon** is the red trucker of
`scenes/truckers.metal` in a frame of the same metal. After drawing it, make the ones of the packages again:

```bash
java tools/icons/Icons.java src/main/resources/image/background/galaxyTruckerIcon.png packaging
```

**The pipes are read from `Tiles.json`.** `TileArtTest` looks at the four edges of every picture and
wants the connectors the rules give that side. The scans used before got one wrong: module 119, a
cannon, has a pipe to the east that was not in the picture.

| | |
|---|---|
| `scenes/tile.metal` | the nineteen shapes a module can have, and the lid of one still face down |
| `scenes/icons.metal` | the crates, the crew and the signs, which are also the icons of the cards |
| `scenes/meteors.metal` | the meteors, on the cards and without their sky as icons |
| `tiles.py` | which shape and which pipes each module has |
| `Palette.java` | keeps each picture in 96 colours, transparency included, and takes the load off a module |

Each kind of connector has a look of its own: one wide pipe, sometimes tapped by a thin line or with
a bellows in it; two pipes held apart by a lattice; all three in brass sockets, which is what takes
either of the others. A pipe runs off the edge of the picture and into the next one. How it bends on
its way to the hull, and what it carries, changes with the number of the module.

**What a module carries is drawn inside it.** Each crate, trucker and charge is drawn in every place it
can have, on an empty module with no pipes; what changed from the same module without it, shadow
included, is kept as a layer the size of the tile. `Load.java` picks the layers and lays them on, so it
knows no positions. The deck of a module that carries something must therefore look the same whatever
its number is, and only the pipes may vary.

Where barrels and nozzles end is in `ShipPower.java`: a shape that moves in `tile.metal` moves there too.

**What moves is drawn by the game, not here**: the flames of the engines, the shots, the explosions.
`Ink.java` does it, with the colours and the shapes of `pen.metal`. A colour that changes in one
changes in the other.

## The sound effects

```bash
python3 tools/sounds/generate-sounds.py src/main/resources/sound
```

Thirty effects, synthesised. No recordings were downloaded, for the same reason the cards are
generated: what ships can be rebuilt from what is here, and there is no third-party licence to trace.
Pure Python, each effect with a seed of its own, so they are byte-identical on any machine and one can
change without touching the others — continuous integration regenerates them and fails if one moved.
A name after the folder makes only that one.

They sound like what is drawn. Three things make them up:

- **Something struck** rings at a few pitches that have nothing to do with each other, and how fast
  those die says what it is made of: hull plate rings on, wood and stone hardly do.
- **Air and fire** are noise through a filter that moves. The rumble and the hiss of a fire are two
  different noises: out of a single one they cancel out where they meet, and that is heard sweeping.
- **The room** is the same for all of them, larger for what happens outside the ship.

| | |
|---|---|
| Building | `tile-picked` `tile-placed` `tile-rotated` `timer-flipped` `timer-urgent` `cards-taken` `hatch` |
| Flight | `card-revealed` `your-turn` `dice` `crates` `coins` `charge` `engines` `cannon` `shield` |
| What flies at a ship | `meteor-large` `meteor-small` `shot-coming` `passing` `lunge` `hit` `rock-broken` `bounce` `shield-hit` |
| Around the game | `button` `countdown` `horn` `refused` `reward` |

**They keep the time of the animations.** A meteor is loudest eight tenths of a second in, when it gets to
where it waits; a tile knocks when it has come down, not when it is let go; the engines run for as long
as their fire does. The script says which animation each time comes from, and `IncomingSoundTest` fails if
the two part ways. What happens on one side of the window is heard on that side, a volley is one
sound for each barrel, and the sounds heard most often are made three or four times and take turns.

**They are levelled by the loudest fifth of a second**, not by peak and not over their whole length. A
knock and a roar with the same peak are nowhere near as loud as each other, and a long tail would
make the same knock count as a quiet one. What is under 160 Hz is left out of the count, because a
laptop leaves it out too. The levels run deliberately from a button, the quietest thing in the game,
to losing a piece of the ship, the loudest.

`tools/preview/Film.java` films the animations with what the game plays under them, which is how to
hear whether the two go together.

## The music

```bash
java tools/sounds/Music.java src/main/resources/music          # all three
java tools/sounds/Music.java src/main/resources/music flight   # only this one
```

One tune, played three ways, a minute and a half each. It is country and blues, because they are
truckers. In flight a bent electric guitar has it over a train beat; in the menu it is slow, and a pedal
steel has the last word; while the ship is built the same notes lie over G major instead of E minor,
where they are cheerful, among a banjo and somebody hitting a plate with a wrench.

Nothing is recorded here either. A string is a burst of noise going round a loop as long as its note
and losing a little of itself each time; the drums are noise and falling tones. The number written next
to each instrument is how loud it is to be for an ear, and that is what the balance is: with
`-Dparts=true` it prints how loud each one is, four bars at a time.

They go round without a seam: what still rings after the last bar rings over the first. That is why they
are WAVs, and why they weigh twelve megabytes each. The game's player starts a WAV over at once, and
takes half a second for an mp3 or an m4a, which in the middle of a train beat is a hole.

The game turns the music down for a moment when a piece of the ship blows up, and off for the horn and
the fanfare, which are in a key of their own.
