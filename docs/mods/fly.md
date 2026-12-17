# Fly

Fly (`examples/flyMod`, mod id `fly`, version 1.0.0) lets you fly.

| Key | What it does |
| --- | --- |
| Space, twice quickly | Start or stop flying |
| Space (held) | Go up |
| Left Shift (held) | Go down |
| WASD or arrow keys | Move, about twice walking speed |

There is no gravity while you fly, so you hover where you stop. Landing on the ground stops flying.
It doesn't react while a screen such as the inventory is open.

It needs no other mod. On a multiplayer server only the players who want it need it; the server
doesn't check how players move.

## For mod authors

`FlyMod.isFlying()` and `FlyMod.setFlying(boolean)` read and change it from another mod.

It comes in the portable zip, and each release also has it as a separate download.

## Building

```
cd examples/flyMod
../../gradlew build
```

The jar is `build/libs/flyMod-1.0.0.jar`.
