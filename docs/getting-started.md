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

## Play on a Mac

1. Download the Portable zip from the [releases](https://github.com/grish-ka/OriginLoader/releases)
   and unzip it.
2. Download Java 17 from [Adoptium](https://adoptium.net): **macOS, x64, JDK, `.tar.gz`**.
   Take x64 even on an Apple Silicon (M1 and later) Mac. LWJGL 2.9.3's macOS libraries
   are Intel-only, and macOS runs them through Rosetta 2.
3. Make a folder named `java` inside the OriginLoader folder and unpack the `.tar.gz` into
   it. The scripts find `java/jdk-17…/Contents/Home/bin/java` as it unpacks, or `java/bin/java`.
4. Double-click `run-local.command` for the game, or `run-server-local.command` for the
   multiplayer server.

| Script | Starts | Java it uses |
| --- | --- | --- |
| `run-local.command` | the game | the `java` folder |
| `run-server-local.command` | the server | the `java` folder |
| `run.command` | the game | Java installed on the Mac (`JAVA_HOME`, then `java` on the PATH) |
| `run-server.command` | the server | Java installed on the Mac |

The game scripts stop with a message when Java is older than 17 or is the Apple Silicon
(aarch64) build. The server has no native libraries, so it runs on either build.

If macOS refuses to open a script ("cannot be verified"), open **System Settings › Privacy &
Security** and click **Open Anyway**, or run it in Terminal as `bash run-local.command`.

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
