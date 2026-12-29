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
./galaxytrucker.sh package    # build the native app images for this machine
./galaxytrucker.sh dist       # build what a player downloads for this machine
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

Note that `build` runs `mvn clean`, which takes `target/jpackage` and `target/dist` with it. Run
`package` or `dist` again after a build if you want them back.

## The tests

There are about 2500 of them, and they are **seeded**: `Rng` is the one source of randomness and an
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

The pictures in the README come out of the same tools: two of them are films. When the game changes
they can all be made again, in a minute, with ffmpeg, ImageMagick and libwebp installed:

```bash
tools/preview/readme.sh
```

## The generated assets

Three things in this repository are built rather than authored, and each has its script:

- `tools/art/cards/deck.py` draws the forty cards and the two backs, in both languages, from
  what `Cards.json` says each is worth. It needs a Mac with the Xcode command line tools, since the
  drawing is done through Metal. How it works is in [assets.md](assets.md).
- `tools/art/cards/tiles.py` draws the 156 ship modules, with the pipes `Tiles.json` gives them, and
  the crates, crew and charges that go on them, and the icons. Same tools, same needs.
- `tools/sounds/generate-sounds.py` synthesises the sound effects. Pure Python, fixed seed,
  byte-identical anywhere — continuous integration regenerates them and fails if they moved.

## The installers

`dist` wraps the app image the way each system expects it, in `target/dist/`:

| | |
|---|---|
| Windows | an `.msi` that installs for the player alone and asks for no password, and a `.zip` |
| macOS | a `.dmg` with the app and a link to Applications |
| Linux | a `.deb` that names the libraries the window and the sound need, a `.tar.gz`, and the server's jar |

Each can only be made on its own system, and for its own processor: the game carries native libraries.
The server uses none, so one jar does for everybody.

The version is the POM's, without `-SNAPSHOT`, or the one given: `./galaxytrucker.sh dist 2.1.0`. An
installer only takes numbers, so `2.1.0-rc1` is 2.1.0 to the system and keeps its name on the file.

None of them is signed with a paid certificate, which is why Windows and macOS warn the first time.

```bash
./packaging/check.sh --window
```

tries what `dist` made: both launchers, the licence, one jar and not two, the terminal interface up to
its first question, and a window that stays open for fifteen seconds and closes when asked.

## Continuous integration

`.github/workflows/ci.yml` runs on every push to `main`, on every pull request, and by hand from the
Actions page. It does three things:

- the tests, on Ubuntu, macOS and Windows, with the same `./galaxytrucker.sh test` you run;
- the generated sounds, which must come out identical to the committed ones;
- the installers, for Windows, Linux and both kinds of Mac. Each is made with `dist`, really installed
  on that machine, and opened with `packaging/check.sh`. They stay attached to the run for two weeks,
  so a build can be tried on another computer without releasing anything.

## Making a release

```bash
git tag v2.0.0
```

```bash
git push origin v2.0.0
```

`.github/workflows/release.yml` runs all of the above with that version on it. Only if everything passes
does it put the installers, the server's jar and their checksums in a **draft** release, with
`packaging/release-notes.md` at the top. Nobody sees it until it is published by hand. A tag with a dash,
like `v2.1.0-rc1`, is marked as a pre-release.

Raise the version in `pom.xml` afterwards. Nothing depends on it, but a build made from `main` would
otherwise call itself the version already released.
