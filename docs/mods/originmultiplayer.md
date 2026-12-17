# Origin Multiplayer

Origin Multiplayer (`examples/originMultiplayer`, mod id `originmp`, version 1.0.1) lets several
players share one world on a **dedicated server**. Everyone sees the others move, block edits are
shared, and there is chat and a player list.

One jar does both jobs:

- In `.minecraft/mods` it is the **client** mod: a Multiplayer button on the title screen.
- Run with `java -jar` it is the **server**. The server needs neither the game nor LWJGL.

## Running a server

From the **portable zip**, run the script next to `run.bat` / `run.sh`:

```
run-server.bat                (Windows)
./run-server.sh               (Linux, macOS)
```

It starts the server from `.minecraft/mods/originMultiplayer-*.jar`, with the world in the `server`
folder (`server/world.dat`). Options go after the script name, e.g. `run-server.bat --port 25571`.

From a **source checkout**, build and run it with Gradle; the world goes in `build/server`:

```
./gradlew runServer
./gradlew runServer --args="--port 25571 --max-players 4"
```

Or run the jar **anywhere**, with any world file:

```
java -jar originMultiplayer-1.0.1.jar [--port 25570] [--world world.dat] [--max-players 8]
```

| Option | Default | Meaning |
| --- | --- | --- |
| `--port` | `25570` | TCP port to listen on |
| `--world` | `world.dat` | The world file. A new flat world is made when it doesn't exist |
| `--max-players` | `8` | Further players are refused with "The server is full" |

The world is the same size and format as the game's own `level.dat`: 256 × 256 × 64, gzipped. You
can start a server from a single-player save by copying `.minecraft/worlds/level.dat` to `world.dat`.
The server saves every 5 minutes and when it stops.

Console commands:

| Command | Does |
| --- | --- |
| `list` | Players online and their ping |
| `say <message>` | Chat as `[Server]` |
| `kick <name>` | Disconnect a player |
| `save` | Save the world now |
| `stop` | Disconnect everyone, save and exit |

Open the port in your firewall or router for players outside your network.

## Joining

1. Title screen → **Multiplayer**.
2. Enter your name (1–16 letters, digits or `_`) and the address: `host`, or `host:port` when the
   server doesn't use 25570.
3. **Connect**. Name and address are remembered in `.minecraft/config/originmp.properties`.

While connected:

| Key | Does |
| --- | --- |
| T | Chat: type, Enter sends, Esc cancels |
| Tab (hold) | Player list with ping |
| Esc | Pause menu; **Disconnect** leaves the server |

Other players are drawn as block figures in their own colour, with a name tag that shows through
walls. With the pause menu open you stand still, but the connection stays up: the others keep
moving, and the world keeps receiving their edits.

**Your own world is safe.** While you are connected, the server's world replaces yours in memory and
saving is off (the pause menu's Save button reads "Saving Off"). Your world comes back when you
disconnect, whether you leave, are kicked or lose the connection.

To connect straight away at startup, for testing or a launcher shortcut:

```
java -Doriginmp.connect=host:port -Doriginmp.name=Alex ... -jar rd-132211.jar
```

## How it works

A session, packet by packet:

1. Client → server: `Login(version, name)`.
2. Server → client: `LoginOk(id, size, spawn, gzipped world)`, then a `PlayerAdd` for everyone
   already there. Everyone else gets a `PlayerAdd` for the newcomer.
3. Client → server, up to 20 times a second while it moves: `Move(x, y, z, yaw, pitch)`. The server
   sends it on to the others as `PlayerMove(id, ...)`, 20 times a second.
4. Client → server: `SetBlock(x, y, z, tile)` for each edit. The server sends it to the others.
5. Client → server: `Chat(text)`. The server sends `Chat("<name> text")` to everyone, the sender
   included.
6. Either side: `Disconnect(reason)`. The server tells the others with `PlayerRemove(id)`.

Details:

- Plain TCP. Each packet is an id byte followed by big-endian fields; see
  `com.grishka.originmp.net.Packet` for every packet's layout. `Protocol.VERSION` is 1, and a client
  with another version is refused with a message saying both versions.
- The server is the authority on the world. It applies each edit and forwards it to everyone else.
  The client applies its own edits straight away, so building has no lag.
- The client reads the network on a background thread and applies everything in the
  [tick hook](../reference/events.md#tick), on the game thread.
- Every 2 seconds the server sends a keep-alive (which measures ping) and the player list. A client
  that sends nothing for 30 seconds is dropped.
- Sending never waits for the network. Each connection has a queue and its own writer thread, so a
  player whose game or network stalls cannot hold up the server or the other players. If 4096
  packets are waiting for one player, that player is dropped ("Not reading" in the server log).
- Block ids are sent as they are. A mod that adds blocks (helloMod, for example) must be installed on
  every client, or those blocks show wrong for players without it.

Engine hooks it relies on (all general-purpose; see [Engine Events](../reference/events.md) and
[Menus and Screens](../reference/menus.md#other-api)): `registerTick`, `registerWorldRender`,
`Level.getBlocks` / `setBlocks` / `setSavingEnabled`, `Player.teleport`, and `TextField`.

## Limits

- There is no login security: anyone who can reach the port can join under any unused name. Run
  servers for people you trust.
- No survival sync: inventories are local. With itemAPI's creative mode on (the default), that
  doesn't matter.
- The world is the fixed rd-132211 size.

---

*Back to the [index](../README.md).*
