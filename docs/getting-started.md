# Getting Started

## Requirements

- Java 17 (Gradle toolchain)
- LWJGL 2 jars in `src/lib/` (`lwjgl.jar`, `lwjgl_util.jar`); CI downloads 2.9.3 from Maven Central
- Native libraries in `src/lib/natives/`

## Build

```console
./gradlew build
```

`build` compiles the loader jar and runs `BuildExamples`. That builds every mod under
`examples/` (helloMod, itemAPI) and copies their jars into `src/main/resources/mods`.

| Task | What it does |
| --- | --- |
| `./gradlew jar` | Loader fat jar in `build/libs/` |
| `./gradlew BuildExamples` | Builds the example mods and copies them into `src/main/resources/mods` |
| `./gradlew run` | Assembles a sandbox `.minecraft` under `build/dist` and launches the game |
| `./gradlew packageReleaseZip` | Portable release zip |
| `./gradlew packageMDKZip` | Mod Development Kit zip |

## Controls

| Input | Action |
| --- | --- |
| WASD / arrows | Move |
| Space | Jump |
| Left mouse | Place a block |
| Right mouse | Break a block |
| R | Respawn at a random position |
| Enter | Save the level |
| Esc | Pause menu (Resume, Save Level, Mods, Quit to Title) |

The game opens on the title screen: **Play** starts, **Quit** exits. Esc no longer quits.

With [itemAPI](mods/itemapi.md) installed: **1–9** and the **mouse wheel** pick a hotbar slot, and
**E** or **I** opens the inventory.

## Write a mod

A mod is a jar with a class that has `public static void init()`. Tell the loader which class it
is, in the jar manifest or in `origin.json` (see [API Reference](reference/api.md#mod-metadata)).

```java
package com.example.mymod;

import com.mojang.rubydung.OriginLogger;

public class MyMod {
    public static void init() {
        OriginLogger.LOGGER.info("Hello from MyMod!");
    }
}
```

Start from `mdk/` or copy `examples/helloMod`. Drop the built jar into `.minecraft/mods/`.

## Next steps

- [API Reference](reference/api.md)
- [Engine Events](reference/events.md)
- [itemAPI](mods/itemapi.md)
