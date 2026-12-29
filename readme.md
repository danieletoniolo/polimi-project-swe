<p align="center">
  <img src="docs/readme/banner.webp" width="100%" alt="Galaxy Trucker: Wreck on Delivery. Build a ship out of scrap. See how much of it arrives.">
</p>

<p align="center">
  <a href="../../releases/latest"><img src="docs/readme/download.webp" height="60" alt="Download it"></a>
  &nbsp;&nbsp;
  <a href="docs/playing.md"><img src="docs/readme/playing.webp" height="60" alt="How to play"></a>
</p>

<p align="center">
  A free computer version of <b><a href="https://www.craniocreations.it/prodotto/galaxy-trucker">Galaxy Trucker</a></b>, the board game by Vlaada Chvátil.<br>
  Up to four players, on the same sofa or in four different homes. In English and Italian, on Windows, Mac and Linux.
</p>

## A flight, in three acts

### 1. Build it

<p align="center">
  <img src="docs/readme/build.webp" width="100%" alt="A ship being put together tile by tile while the hourglass runs out">
</p>

Everybody grabs parts from the same heap, at the same time, face down. You take one, turn it over, and decide whether it goes on your ship or back on the table for somebody else. Pipes have to fit the pipes next to them, cannons need nothing ahead of them and engines nothing behind. When the sand runs out you leave with what you have, and what you put on wrong comes off before you start.

### 2. Fly it

<p align="center">
  <img src="docs/readme/fly.webp" width="100%" alt="The ship opens fire on the slavers, and then a meteor takes a piece off its side">
</p>

The route is a deck of cards: eight on a trial flight, twelve on a real one. Slavers want your crew, pirates want target practice, and planets have crates to load if you can spare the days. Meteors come from wherever the dice say, and find the part you were hoping they would not.

### 3. Get paid for what is left

<p align="center">
  <img src="docs/readme/delivered.webp" width="100%" alt="The same ship after the flight, with five parts drifting away from it, and a delivery note that adds up to 22 coins">
</p>

You are paid for arriving early, for the crates still on board, and for the best looking ship, which is the one with the fewest pipes sticking out into nothing. Then you pay for every part you lost on the way. If there is still a coin in your pocket, you did well. Whoever has the most did better.

## What you build it with

| <img src="src/main/resources/image/components/34-0.png" width="110" alt=""> | <img src="src/main/resources/image/components/66-0.png" width="110" alt=""> | <img src="src/main/resources/image/components/96-0.png" width="110" alt=""> | <img src="src/main/resources/image/components/0-0.png" width="110" alt=""> |
|:---:|:---:|:---:|:---:|
| **Cabin**<br>Two astronauts live here. With none left, you are going home. | **Engine**<br>The more you have, the further you get in open space. | **Cannon**<br>For slavers, pirates and large meteors. | **Battery**<br>Shields and double engines and cannons spend a charge each time. |
| <img src="src/main/resources/image/components/144-0.png" width="110" alt=""> | <img src="src/main/resources/image/components/17-0.png" width="110" alt=""> | <img src="src/main/resources/image/components/138-0.png" width="110" alt=""> | <img src="src/main/resources/image/components/51-0.png" width="110" alt=""> |
| **Shield**<br>Covers two sides, against anything small. | **Hold**<br>For the crates. The red ones only travel in a red hold. | **Life support**<br>Lets an alien move into the cabin next door. | **Pipes**<br>They do nothing, and nothing stays on without them. |

There are 156 parts and 40 cards. Every one is drawn for this project, by a program that reads what it is worth from the same file the rules do.

<p align="center">
  <img src="docs/readme/cards.webp" width="100%" alt="Seven of the cards: combat zone, epidemic, abandoned ship, pirates, planets, meteor swarm and abandoned station">
</p>

## Play it

Take the file for your computer from the [latest release](../../releases/latest). It brings everything it needs, Java included.

| Your computer | The file |
|---|---|
| **Windows** | `windows-x64.msi`, or the `.zip` to unpack and run |
| **Mac** with an Apple chip | `macos-arm64.dmg` |
| **Mac** with an Intel processor | `macos-x64.dmg` |
| **Linux** | `linux-x64.deb` on Debian and Ubuntu, the `.tar.gz` elsewhere |

> [!NOTE]
> The first time, your system will say it does not know who made the game.
> On **Windows**, pick *More info* and then *Run anyway*.
> On a **Mac**, close the warning, then go to *System Settings → Privacy & Security* and press *Open Anyway*.

### With friends

One of you presses **Host a game**. Whoever is on the same network types the address the game shows. Whoever is somewhere else gets an invitation, which is a message each way in any chat:

<p align="center">
  <img src="docs/readme/invitation.webp" width="100%" alt="You send a friend a code, the friend sends one back, and you are flying together">
</p>

From there the two computers talk to each other directly. There is no account, no server in the middle, and nothing to set up on the router. Offices, schools and most phones may not let it through: [here is what to do then](docs/playing.md#friends-on-another-network).

### Without a window

The same game also runs in a terminal, and both kinds of player can sit at the same table. The settings offer to install the command that starts it, `galaxytrucker`.

<p align="center">
  <img src="docs/readme/both.webp" width="100%" alt="One ship, half of it drawn in the window and half of it typed in the terminal">
</p>

## Build it from source

Two commands. The first fetches Java, Maven and the libraries into the project's own folder, and touches nothing outside it:

```bash
./setup.sh
```

```bash
./galaxytrucker.sh client
```

The same script runs the tests (`test`, about 2500 of them), a server on its own (`server`) and the installer for your computer (`dist`). Every push to `main` is tested, packaged, installed and opened on Windows, Linux and both kinds of Mac.

- [Building it](docs/building.md): the tools, the tests, how a release is made
- [How it is put together](docs/architecture.md): the client, the server, and what goes between them
- [How the art, the sounds and the music are made](docs/assets.md)

<details>
<summary><b>Where things are</b></summary>

| | |
|---|---|
| `src/main/java/.../model` | the rules, as a state machine |
| `src/main/java/.../controller` | lobbies, matches and turns |
| `src/main/java/.../event` | the words the client and the server share |
| `src/main/java/.../network` | the ways they reach each other: TCP, RMI, and straight between two homes (`p2p`) |
| `src/main/java/.../view/miniModel` | what both interfaces read |
| `src/main/java/.../view/gui` | the window, in JavaFX |
| `src/main/java/.../view/tui` | the terminal |
| `tools/` | what draws the art and makes the sounds, the music, the icons and the pictures on this page |
| `packaging/` | what the installers are made with, and what tries them |
| `deliverables/` | the documents handed in for the exam |

</details>

## Where it comes from

It began as the final project for Software Engineering at Politecnico di Milano, 2024-2025, by [Daniele Toniolo](https://github.com/danieletoniolo), [Vittorio Sironi](https://github.com/vittoriosironi), [Lorenzo Trenti](https://github.com/LorenzoTrenti) and [Matteo Zappa](https://github.com/Mz2305). It was graded **30/30**.

It has been reworked since, to be a game worth playing and not only an exam: [what changed, and why](docs/changes.md). The documents handed in are still here, and describe the project as it was then: the UML at a [high](deliverables/UML%20High%20Level.pdf) and a [low](deliverables/UML%20Low%20Level.pdf) level, the [network protocol](deliverables/NetworkProtocol.pdf), its sequence diagrams over [TCP](deliverables/TCP%20-%20Protocol%20ClientServer.pdf) and [RMI](deliverables/RMI%20-%20Protocol%20ClientServer.pdf), and [the assignment](assets/Requisiti%20e%20Tabella%20di%20Valutazione.pdf).

## Licence and copyright

The code is under the [GPL-3.0](LICENSE).

Galaxy Trucker is a board game by **Vlaada Chvátil**, published by **Czech Games Edition** and in Italy by **Cranio Creations**. All rights to the game and to its name remain with them. This is a university project, free and unofficial: it is neither affiliated with them nor endorsed by them. *Wreck on Delivery* is only what we call this version. Every picture in the game is drawn for this project by the scripts in `tools/art`: none comes from the original.
