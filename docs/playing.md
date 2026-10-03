# Playing it

## Opening it

Open the app and it opens — a window, no questions in a terminal, nothing to set up first. The
first screen asks the only thing it has to: where you want to play.

**Join a game** wants an address and a transport. **Host a game** holds one open on this machine
and tells you the address to read out to everybody else.

## Hosting

Hosting runs a real server inside your own game, so nobody has to start a second program. It asks
which address to advertise, and offers the ones this machine has, best guess first — a real
network card ahead of a tunnel or a virtual adapter, with `127.0.0.1` at the end for when everyone
is playing at the same keyboard.

**The address matters more than it looks.** It is written into the stubs RMI hands out, so it has
to be one the other players can reach *and* one this machine can reach, because your own client
dials the same string as everybody else. If in doubt, use the address the game suggests.

Two things are worth knowing:

- **You can host once per launch, and quitting ends the game for everyone.** Nothing underneath
  can be taken down and started again — not the acceptor, not the socket, not the RMI registry —
  so the honest shutdown is quitting the program. The window asks before it closes.
- **If a port is taken** the game says which one. The usual reason is a dedicated server already
  running on the same machine.

While hosting, the settings panel shows the address, so you can read it out again mid-flight.

## A dedicated server

For a game that should outlive the window that started it:

```bash
java -jar GalaxyTrucker-Server-<platform>.jar
```

It asks for the address to listen on — the address clients will use to reach it, so `127.0.0.1`
for a game on one machine and the machine's LAN or public address otherwise. Then it holds two
ports:

| Port | What |
|---|---|
| **2550** | TCP |
| **2551** | RMI registry |

One server is enough for any number of games: it runs them side by side, each with its own
lobby, its own board and its own event queue.

## Joining

An address and a transport:

- **Socket** is the one that works everywhere.
- **RMI** needs the server reachable at the address it advertises, which a NAT or a hosting
  provider will often prevent.

Whatever worked last time is filled in for you next time. A player per client, and several
clients on one machine is fine — it is how the game gets tested.

## Playing in a terminal

The terminal interface plays the same game, reads the same model and talks to the same server, so
two players can use different ones in the same match.

The app image carries a second launcher for it. The settings offer to install a command that
calls that launcher, so it can be started the way anything else is:

```bash
galaxytrucker
```

The command goes somewhere that needs no password — `~/.local/bin` on macOS and Linux, and on
Windows a directory that is already on `PATH`. If your shell cannot find it afterwards, the game
tells you which line to add to your profile. Opening a *new* terminal is always required: a shell
that is already running will not see it.

Removing it again is in the same place.

It draws with box-drawing characters and ANSI colour, so it wants a terminal that can show them —
on Windows that means Windows Terminal rather than the old console. Everything is a numbered
menu: type the number, press enter. Coordinates are typed as `row col`, for example `10 5`.

## The language

The game picks English or Italian from the machine's own locale, and remembers what you choose
afterwards. Three ways to steer it:

- nothing at all — it follows `Locale.getDefault()`;
- `--lang=en` or `--lang=it` on the command line, for that run only;
- the **settings panel**, reachable from the cog in the top right corner of every screen, which
  changes it there and then and keeps the choice for next time.

Changing it mid-game does not lose the game: the screen is rebuilt from the model it was already
drawing itself from.

The card artwork changes with it. The titles are painted into the images, so there are forty
Italian cards and forty English ones; the backs carry no text and are shared.

## The settings panel

Sound on or off, how loud, and the language. The sound is ten short effects on the moments that
carry information — a tile settling, the hourglass turning, a card revealed, the hull being hit.
A tile only sounds when it is *your* tile: four people building at once would otherwise be a
constant clatter. The hourglass and a won fight belong to the whole table, so everyone hears
those.

## When something is refused

The server answers a refused action with a code, and the client turns it into a sentence in your
language. If you ever see `Something went wrong:` followed by an English sentence, that is not a
rule of the game — it is a fault in the program, and the original wording is kept so it can be
searched for.
