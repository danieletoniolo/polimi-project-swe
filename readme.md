# Galaxy Trucker

A Java implementation of the board game **[Galaxy Trucker](https://www.craniocreations.it/prodotto/galaxy-trucker)** by Vlaada Chvátil: a client and a server, a graphical interface and a terminal one, played over TCP or RMI, or straight between two homes.

It was the final project for Software Engineering at Politecnico di Milano, 2024-2025. **Final grade: 30/30.**

<p align="center">
  <img src="docs/screenshots/menu.png" width="720" alt="The lobby screen">
</p>

## The people who wrote it

- [Daniele Toniolo](https://github.com/danieletoniolo)
- [Vittorio Sironi](https://github.com/vittoriosironi)
- [Lorenzo Trenti](https://github.com/LorenzoTrenti)
- [Matteo Zappa](https://github.com/Mz2305)

## What it does

The whole game: building the ship against the hourglass, checking it, hiring the crew, flying the route card by card, and the final reckoning. Two of the optional requirements are in as well — a **trial flight** with its own shorter rules and board, and **several games at once** on one server, so players can join an open game or start a new one.

<p align="center">
  <img src="docs/screenshots/flight.png" width="720" alt="In flight: the card, the ship, the route and the players">
</p>

It speaks **English and Italian**, both interfaces, the card art and the server's errors. It picks the language from the machine and lets you change it while you play.

<p align="center">
  <img src="docs/screenshots/options.png" width="620" alt="The settings panel in English and in Italian">
</p>

The forty adventure cards are drawn for this project, by a script that reads what each is worth from the same file the rules do. Only the title is written in a language; the rest is pictures.

<p align="center">
  <img src="docs/screenshots/cards.png" width="720" alt="Two cards, in Italian and in English">
</p>

## Playing it

Download it for your platform from the [releases](../../releases). The app image brings its own
Java runtime; the `.jar` beside it needs a Java 25 one.

Open it, and it opens. One player picks **Host a game** — the game tells them the address to read
out — and the others type it and pick **Join**. Nobody has to run a server in a second terminal. A
friend on another network comes in with an [invitation](docs/playing.md#friends-on-another-network)
instead: a code each way, in any chat.

<p align="center">
  <img src="docs/screenshots/connect.png" width="680" alt="The first screen: join a game or host one">
</p>

A dedicated server, for a game that should outlive the window that started it, is still its own
program:

```bash
java -jar GalaxyTrucker-Server-linux.jar
```

It asks for the address to listen on, then holds TCP **2550** and RMI **2551**.

### In a terminal

The game has a full terminal interface as well, and it plays the same game against the same
server. The settings offer to install a command for it:

```bash
galaxytrucker
```

Add `--lang=en` or `--lang=it` to either one to override the language for that run.

There is more in [docs/playing.md](docs/playing.md), including what to do when RMI will not
connect.

## Building it

Nothing has to be installed first, and nothing is written outside the project directory:

```bash
./setup.sh
```

That fetches a JDK and Maven into `tools/` and resolves the dependencies into `.mvn/repo` — your `~/.m2` is left alone. Then:

```bash
./galaxytrucker.sh build
```

`./galaxytrucker.sh` is the only entry point: `build`, `test`, `server`, `client`, `package`, `preview`, `tui-preview`, `clean`. It uses the toolchain in `tools/` when it is there and whatever is on `PATH` when it is not, which is how continuous integration runs the same commands you do.

The test suite is **2347 tests**, seeded so a failure can be reproduced:

```bash
./galaxytrucker.sh test
```

[docs/building.md](docs/building.md) explains the toolchain, and [docs/architecture.md](docs/architecture.md) how the program is put together.

## How it is arranged

| | |
|---|---|
| `src/main/java/.../model` | the rules, as a state machine |
| `src/main/java/.../controller` | lobbies, matches and turns |
| `src/main/java/.../event` | the vocabulary the client and the server share |
| `src/main/java/.../network` | the transports: socket, RMI, and straight between two players (`p2p`) |
| `src/main/java/.../view/miniModel` | what both interfaces read |
| `src/main/java/.../view/tui` | the terminal interface |
| `src/main/java/.../view/gui` | the JavaFX interface |
| `tools/` | the scripts that generate the skies, the tiles, the interface and the card art, the sound effects, the music and the app icons |
| `docs/` | how to build it, play it, and read it |
| `deliverables/` | the UML and protocol documents handed in with the project |

## The documents handed in

- [UML, high level](deliverables/UML%20High%20Level.pdf) — and `UML Low Level.pdf` beside it for the detail
- [The network protocol](deliverables/NetworkProtocol.pdf) — the network classes and the patterns behind them
- Sequence diagrams for connecting and for placing a tile, over [TCP](deliverables/TCP%20-%20Protocol%20ClientServer.pdf) and over [RMI](deliverables/RMI%20-%20Protocol%20ClientServer.pdf)
- [The assignment](assets/Requisiti%20e%20Tabella%20di%20Valutazione.pdf)

## Since the exam

The project was handed in as exam code and has been reworked since: it no longer depends on an IDE, the tests run from a command line, the interface moves and makes a noise, and the game speaks two languages. [docs/changes.md](docs/changes.md) says what changed and why.

## License [![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)

The code is under the GPL-3.0 — see [LICENSE](LICENSE).

## Copyright

Galaxy Trucker is a board game by **Vlaada Chvátil**, published by **Czech Games Edition** and in Italy by **Cranio Creations**. All rights to the game and to its name remain with them. This is a university project, free and unofficial: it is neither affiliated with them nor endorsed by them. *Wreck on Delivery* is only what we call this version.

Every picture in the game is drawn for this project by the scripts in `tools/art`: none comes from the original.
