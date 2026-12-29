# Playing it

## Opening it

Open the app and it opens — a window, no questions in a terminal, nothing to set up first. The
first screen has two answers, and a game with friends needs nothing else:

- **Create a game** opens one on this computer, asks how many players and which flight, and leaves
  you in it with a seat to fill.
- **I have an invitation** is for whoever was sent a code by the friend who did.

**Advanced settings**, folded under them, are for coming in by address and for changing the one the
game gives out. If the connection is lost, the game leads back here.

## Hosting

Creating a game runs a real server inside your own, so nobody has to start a second program. On
your own network the others can come in by typing your address, which the game shows under the
seats. It picks the best guess — a real network card ahead of a tunnel or a virtual adapter — and
the advanced settings offer the others this machine has, with `127.0.0.1` at the end for when
everyone is playing at the same keyboard.

**The address matters more than it looks.** It is written into the stubs RMI hands out, so it has
to be one the other players can reach. Your own game does not go through it: a network that comes
and goes does not throw you out of what you are hosting.

Two things are worth knowing:

- **Quitting ends the game for everyone.** Nothing underneath can be taken down and started again —
  not the acceptor, not the socket, not the RMI registry — so the server lasts as long as the
  program: create another game and it is on the same one, at the same address. The window asks
  before it closes.
- **If a port is taken** the game says which one. The usual reason is a dedicated server already
  running on the same machine.

While hosting, the settings panel shows the address, so you can read it out again mid-flight.

## Friends on another network

Nothing you have to set up on the router and no server in between: the two machines find each other, once
each knows where to look. That takes a code each way, through any chat you both have.

1. Whoever hosts creates the game and presses **Invite a friend** on an empty seat, copies the code
   and sends it.
2. The friend presses **I have an invitation** on the first screen, pastes it, and gets a code to
   send back — and stays on that screen.
3. Whoever hosts pastes that one and presses **Let them in**. The friend picks a name and is sitting
   in the game.

A code is good for one friend and for half an hour. More friends take an invitation each, and
somebody else on the host's own network can still come in with the address.

**The router can help.** If yours takes requests from the programs in the house — it is called UPnP
or NAT-PMP, and it may be off in its settings — the game asks it for a port, and then the friend
gets in from many networks that would not make it otherwise. One of the two routers is enough. The
port is random and leads only to the game. The game closes it when the friend leaves or the game
ends, and after a crash the router does, within the hour. The few routers that know no time limit
are cleaned up the next time the game starts. Turning UPnP on lets every program in the house do the
same, so it is worth it only if you cannot connect without.

**It does not work from everywhere.** Two ordinary home routers let it through, and so does IPv6
wherever both have it. Some networks give a machine a different way out for every place it calls,
or let nothing in at all — offices, schools, most phones — and with one of those at one end, and no
port on the other, it may fail. The host is told after half a minute; the friend is not, because from there it looks like
somebody who has not pasted the code yet. Another network at either end is the way round it.

To learn what the machine looks like from outside, the game asks a public server
(`stun.l.google.com`), which sees an address and nothing of the game.

## A dedicated server

For a game that should outlive the window that started it, on any computer with Java 25:

```bash
java -jar Galaxy-Trucker-Server-<version>.jar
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

Without an invitation, from the advanced settings: an address, a transport, and then the list of
the games on that server.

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
on Windows that means Windows Terminal rather than the old console. Arrows move between the choices
and over the ship, and Enter confirms.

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

Sound on or off, how loud, and the language. The sound is short effects on the moments that
carry information — a tile settling, the hourglass turning, a card revealed, the hull being hit.
A tile only sounds when it is *your* tile: four people building at once would otherwise be a
constant clatter. The hourglass and a won fight belong to the whole table, so everyone hears
those.

## When something is refused

The server answers a refused action with a code, and the client turns it into a sentence in your
language. If you ever see `Something went wrong:` followed by an English sentence, that is not a
rule of the game — it is a fault in the program, and the original wording is kept so it can be
searched for.
