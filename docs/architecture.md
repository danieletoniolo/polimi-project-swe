# How it is put together

## The shape of it

A server holds every game. A client holds an interface and a copy of what it is allowed to know.
Between them travels a fixed vocabulary of events, over one of two transports.

```
   Client                                    Server
   ┌──────────────┐                          ┌──────────────┐
   │ GUI   │ TUI  │                          │ MatchController
   │   miniModel  │  ◄── events ──►          │   GameController (one per game)
   │ EventHandler │                          │     State machine
   └──────────────┘                          │       Board, SpaceShip, Cards
        TCP / RMI                            └──────────────┘
```

## The rules are a state machine

`model/state` is where the game actually lives: twenty states, one per phase and per card type —
`BuildingState`, `ValidationState`, `CrewState`, then `OpenSpaceState`, `PiratesState`,
`MeteorSwarmState` and the rest, and finally `RewardState`. A state decides what is allowed, and
refuses everything else by throwing.

A refusal is a `GameException` carrying a `GameError` and its arguments, not a sentence. That is
what lets a client show it in its own language, and it is why there are 71 error codes rather
than the 186 different English strings the states used to throw. Forty of those said "cannot do X
in this state" — a protocol violation a correct client never commits, and no help to a player —
so they are one code.

`State.exit()` drives the transitions, and `GameController` is the only way in from outside.

## One model, two interfaces

`view/miniModel` is what a client is allowed to know: the board, the ships, the cards in play, the
other players. Both interfaces read it and neither owns it.

It is an observer tree. A view object notifies its observers when it changes, and whatever is
drawing it redraws. The terminal interface redraws its whole screen; the graphical one redraws
the node that changed.

The mini model used to import JavaFX in fourteen of its forty-seven files, and some of them
imported the GUI's controllers directly — a cycle, not a neutral model. The nodes now live in a
registry on the GUI side (`view/gui/Nodes`), so the terminal interface no longer compiles against
a window toolkit it does not use.

## Events and who sent them

An event is a record. `event/` holds them in three groups: what a client asks
(`clientToServer`), what a server announces (`serverToClient`), and the two status replies —
`Tac` for yes and `Pota` for no.

A request is sent through a `Requester` and answered by a `Responder`. Each connection has a
reader thread that puts what arrives on a queue, and one dispatch thread per `NetworkTransceiver`
drains it and calls the listeners.

Two things about that dispatch are worth knowing:

**The identity comes from the connection, not from the message.** It used to come from the
payload — `UUID.fromString(data.userID())`, in thirty-three places — so a client could act as
another player simply by writing their id. The reader now carries the connection's id alongside
the event, through the queue and the dispatch, in a `ThreadLocal` the controller reads with
`NetworkTransceiver.currentSource()`.

**A connection is whatever carries events.** A socket, RMI, and since the invitations a WebRTC data
channel (`network/p2p`): the server is handed the connection and never learns which one it is. The
player who hosts is still the server; a guest opens one connection, to them. `client/Online` is
what both interfaces call, and only `PeerLink` and `P2PConnection` know there is a library.
`RouterPort` asks the router for a way in and gives it back: every port has a time, so that a crash
leaves nothing open for long, and `LeftOpen` writes down the ones that do not.

**One bad event no longer stops a game.** The dispatch loop called `listener.handle(event)` with
no try/catch, so the first unhandled exception killed the only consumer of the queue: that lobby
— or, on the server's own transceiver, the whole server — went quiet with nothing logged.

## The graphical interface

JavaFX, with FXML for the layouts and one stylesheet for the colours.

`GuiManager` is the only way to reach a screen: a `GuiScene` names its layout and `navigateTo`
loads it, on the JavaFX thread, with a cross fade. There were seven copies of that method, and
they ran off whichever thread happened to call them while touching the scene graph.

Requests do not block the interface. `Requester.request()` waits on a lock for the server's
answer, and forty-nine call sites did that inside a click handler, which froze the window until
the server replied. They go through `view/gui/utils/Requests` now, which sends on a
single-threaded executor — single-threaded on purpose, because a rotate overtaking a place is a
desync — and comes back on the JavaFX thread.

Colour is decided in one place, `css/theme.css`, with the palette sampled from the game's own
artwork. It replaces 86 `setStyle(` calls and 23 inline styles.

## The terminal interface

`view/tui` is a stack of screens, each one a class that knows what it draws, what the numbered
options are, and which screen comes next. It has always had the discipline the graphical side
had to be given: one way to reach a screen.

Cards are drawn in a frame exactly 21 columns wide. The titles used to be padded by hand —
`"│      SLAVERS      │"`, with the spaces counted — so a translation of a different length would
have pushed the frame open. They are centred on the width now, and `CardBoxTest` draws every card
in both languages and counts the columns.

## Randomness

`utils/Rng` is the only source, and it is seedable with `-Dgalaxytrucker.seed=<n>`. Before that
there were `new Random()` calls in the card manager, the board and the tile manager, `Math.random()`
for the dice, and about 140 more in the tests — which made a failed test impossible to reproduce.
