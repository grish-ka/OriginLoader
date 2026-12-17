# Claude Bridge

Claude Bridge (`examples/claudeBridge`, mod id `claudebridge`, version 0.1.0) lets Claude Code, or
any other program on your computer, see and play the game. It runs a small HTTP server on
`127.0.0.1`, so Claude can take screenshots, look around, walk, place and break blocks, build, press
mod keys and chat on a multiplayer server.

## Turning it on

It is **off** until you turn it on:

- press **F8** in the game (again to turn it off), or
- start the game with `-Dclaudebridge=on`.

While it is on, the top-right corner says `Claude bridge on :25580`, or what Claude is doing.

| Option | Default | Meaning |
| --- | --- | --- |
| `-Dclaudebridge=on` | off | Start with the bridge on |
| `-Dclaudebridge.port=N` | `25580` | The port |
| `-Dclaudebridge.nograb=true` | false | Don't capture the mouse while playing, so the game doesn't take over the mouse while Claude plays |
| `-Dclaudebridge.fps=N` | 0 (no cap) | At most N frames a second. Use it when you also play on the same computer: an uncapped second game can run at thousands of frames a second and slow yours down |

## Safety

- It listens on `127.0.0.1` only: other computers can't reach it.
- Every request (except the help page, `GET /`) needs the header `X-Bridge-Token` with the token in
  `.minecraft/config/claudebridge.token`. The token is new each time the bridge starts, and the file
  is deleted when it stops.
- Requests sent by web pages (with an `Origin` header) are refused, so a site open in your browser
  can't drive the game.

Any program you run on the same computer can read the token file, like it can read your saves.

## Using it

```bash
T=$(cat .minecraft/config/claudebridge.token)
curl -s 127.0.0.1:25580/                                   # help
curl -s -H "X-Bridge-Token: $T" 127.0.0.1:25580/state
curl -s -H "X-Bridge-Token: $T" 127.0.0.1:25580/screenshot -o shot.png
curl -s -H "X-Bridge-Token: $T" 127.0.0.1:25580/do --data-binary $'play\nwalk 60 40\nlook 0 30'
```

| Request | Returns |
| --- | --- |
| `GET /state` | JSON: the open screen, the player's position (`y` is eye height, `feet` the bottom, 1.62 lower), yaw and pitch, the block it looks at and where a block would be placed, world size, tile ids |
| `GET /blocks?x0=&y0=&z0=&x1=&y1=&z1=` | Block ids as text, one layer per y from the top down; `.` is air, then ids in base 36. At most 65536 blocks |
| `GET /top?x0=&z0=&x1=&z1=` | The y of the highest block in each column |
| `GET /screenshot[?max=960]` | The last frame as PNG, scaled down to at most `max` pixels wide |
| `POST /do` | Runs the commands in the body, one per line (`#` starts a comment), and returns one result line each. It waits until they finish; an error stops the rest |

Commands for `/do`:

| Command | What it does |
| --- | --- |
| `play` | Closes the title screen or any open screen |
| `look <yaw> <pitch>` | Yaw 0 faces -z, 90 faces +x. Pitch -90 is straight up, 90 straight down |
| `lookat <x> <y> <z>` | Faces a point; use `.5` for a block's centre |
| `walk <x> <z> [ticks]` | Walks there like holding W, jumping when blocked; gives up after `ticks` (400) |
| `leap <x> <y> <z>` | A parkour jump onto that block: backs up for a run-up, runs at it, jumps at the edge and steers in the air. Reports `landed on` or `MISSED`. Straight 2-block gaps and 1x1 diagonals work; longer diagonals are too far |
| `jump` | Jumps if on the ground |
| `tp <x> <y> <z>` | Teleports; `y` is eye height, 1.62 above the feet: to stand on block y `b`, pass `b + 2.62` |
| `place <x> <y> <z>` | Places like a left click: mods decide what (with itemAPI, the selected hotbar block) |
| `break <x> <y> <z>` | Breaks like a right click; mods may give drops |
| `set <x> <y> <z> <tile>` | Sets one block directly; 0 is air |
| `fill <x0> <y0> <z0> <x1> <y1> <z1> <tile>` | Sets a box of blocks directly, at most 65536 |
| `key <name or code>` | Presses and releases a key for mods, e.g. `key E` |
| `slot <1-9>` | Selects a hotbar slot (the same as `key 1`..`key 9`) |
| `chat <text>` | Says something on the multiplayer server you are connected to |
| `wait <ticks>` | Waits; 20 ticks are one second |

`place`, `break` and `walk` act like the player, so mods see them. `set` and `fill` change the
world directly, like a creative tool. On a multiplayer server both are sent to the others as
normal block edits.

Block ids: 0 is air, 2 grass and 3 rock. Mods add more from 4 up (helloMod's test block is 4).
`/state` lists the ids that exist. The world is 256 × 64 × 256 (x, y, z); the flat world's ground
is at y = 42.

## How it works

Requests arrive on HTTP threads. Each one becomes a task for the game thread, which runs it from the
[tick hook](../reference/events.md#tick), so the bridge never touches the world from another thread.
Instant commands (`set`, `fill`, `place`...) run many per tick. `walk` and `wait` take one tick per
step. Screenshots read the front buffer: the last frame shown, with the HUD and any open screen.

---

*Back to the [index](../README.md).*
