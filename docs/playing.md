# Playing it

## Starting a server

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

## Starting a client

```bash
java -jar GalaxyTrucker-Client-<platform>.jar
```

It asks three things:

1. **`tui` or `gui`** — the terminal interface or the JavaFX one. They play the same game and
   read the same model, so two players can use different ones in the same match.
2. **`rmi` or `tcp`** — how to reach the server. TCP is the one that works everywhere; RMI needs
   the server to be reachable at the address it advertises, which a NAT or a hosting provider
   will often prevent.
3. **The server's address.**

A player per client. Several clients on one machine is fine, and is how the game gets tested.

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

## The terminal interface

It draws with box-drawing characters and ANSI colour, so it wants a terminal that can show them —
on Windows that means Windows Terminal rather than the old console. It checks the encoding at
startup and says which output it is using.

Everything is a numbered menu: type the number, press enter. Coordinates are typed as
`row col`, for example `10 5`.

## When something is refused

The server answers a refused action with a code, and the client turns it into a sentence in your
language. If you ever see `Something went wrong:` followed by an English sentence, that is not a
rule of the game — it is a fault in the program, and the original wording is kept so it can be
searched for.
