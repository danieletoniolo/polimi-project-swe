# Building it

## What you need

Nothing installed. `./setup.sh` fetches a JDK and Maven into `tools/` and resolves the
dependencies into `.mvn/repo`, and it never touches `~/.m2`. Run it once after cloning.

If you would rather use a JDK and a Maven you already have, that works too — put them on `PATH`
and skip `setup.sh`. `galaxytrucker.sh` prefers `tools/` and falls back to `PATH`, which is also
how continuous integration runs the same commands you do, instead of a second build that can
drift from this one.

## Why Java 25

Java 21 cannot compile this source. It uses unnamed variables — `catch (RemoteException _)` —
which only became final in Java 22. So the toolchain is **Java 25 LTS** with **JavaFX 25.0.1**.

The project shipped against `javafx.version` `24-ea+19`, an early access build, with
`javafx-controls` and `javafx-fxml` each declared twice and four of the six dependencies ignoring
the property. That is all one property now.

## The commands

```bash
./galaxytrucker.sh build      # compile and package both jars
./galaxytrucker.sh test       # run the suite
./galaxytrucker.sh server     # start a server
./galaxytrucker.sh client     # start a client
./galaxytrucker.sh package    # build a native app image for this machine
./galaxytrucker.sh preview    # photograph every screen to a PNG, without opening a window
./galaxytrucker.sh clean      # remove target/
```

`build` and `package` produce `target/libs/Client.jar`, `target/libs/Server.jar` and, for
`package`, app images under `target/jpackage/` that carry their own runtime.

The client image gets a **second launcher**, `galaxytrucker-tui`, described by
`packaging/tui.properties` and added with `--add-launcher`. It is what the installable command
line launcher calls, and it is how the terminal interface is reachable now that opening the app
opens a window. It carries its own main class rather than an `arguments=` line, because jpackage
treats that line as a default and drops it the moment the player passes an argument of their own.

Note that `build` runs `mvn clean`, which takes `target/jpackage` with it. Run `package` again
after a build if you want the app images back.

## The tests

There are 2347 of them, and they are **seeded**: `Rng` is the one source of randomness and an
auto-registered JUnit extension reseeds it before every test, so a failure can be reproduced
rather than chased. Override the seed with `-Dgalaxytrucker.seed=<n>` if you want a different
deal of the cards.

None of them need a display. They cover the model, the controller, the network, the events and
the dictionaries; JavaFX is never started.

For a while they did not run at all outside an IDE. Surefire was never declared, so Maven fell
back to 2.12.4, which predates the JUnit Platform: `mvn test` reported zero tests and passed. It
is pinned now.

## Looking at the interface without running the game

```bash
./galaxytrucker.sh preview
```

JavaFX can photograph a scene with nobody watching, so every screen and every component is
rendered to a PNG in `target/preview/` from a script. This is how the look of the interface gets
checked — it caught a lobby list that had turned into a slab of orange, and a settings cog that
was not drawing at all because `String.format` had written its SVG path with Italian commas.

Screens that need a model to draw themselves come out mostly empty; that is a limit of the tool,
not a fault in the screen.

What moves is filmed instead, one MP4 for each effect of the flight. It needs ffmpeg:

```bash
java -cp target/libs/Client.jar tools/preview/Film.java target/film          # all of them
java -cp target/libs/Client.jar tools/preview/Film.java target/film cannoni  # only this one
```

It presses the real buttons and lets the game's own timers run, a thirtieth of a second for every
frame. A photograph of an effect is taken after a single drawing: it does not show what goes wrong
from one frame to the next, and a shield that slowly turned white was only ever seen on film.

What happens only in a game is looked for in one. `Trucker.java` is a player with no window, who does
what it is told on a port and says what it sees. Two of them make a table:

```bash
java -Duser.home=target/ada -cp target/libs/Client.jar tools/preview/Trucker.java 47101 1440 860
```

```bash
echo "check" | nc 127.0.0.1 47101
```

It clicks through the scene as a mouse does, so it cannot press what is covered, and `check` says what
is cut, out of place or in the way. The commands are at the top of the file.

## The generated assets

Three things in this repository are built rather than authored, and each has its script:

- `tools/art/cards/deck.py` draws the forty cards and the two backs, in both languages, from
  what `Cards.json` says each is worth. It needs a Mac with the Xcode command line tools, since the
  drawing is done through Metal. How it works is in [assets.md](assets.md).
- `tools/art/cards/tiles.py` draws the 156 ship modules, with the pipes `Tiles.json` gives them, and
  the crates, crew and charges that go on them, and the icons. Same tools, same needs.
- `tools/sounds/generate-sounds.py` synthesises the sound effects. Pure Python, fixed seed,
  byte-identical anywhere — continuous integration regenerates them and fails if they moved.

## Continuous integration

`.github/workflows/ci.yml` builds and tests on Ubuntu, macOS and Windows with the same
`./galaxytrucker.sh test` you run, and checks that the generated assets still reproduce.

`.github/workflows/release.yml` runs on a `v*` tag: it builds a jar and an app image on each
platform and attaches them to a draft release. That is where the 34 MB jars live now — they used
to be committed, five times over, which is most of why the pack was 131 MB for 57k lines of code.
