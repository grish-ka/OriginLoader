# Changelog

All notable changes to OriginLoader are recorded here.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this
project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html):
`MAJOR.MINOR.PATCH`, where

- **MAJOR**: incompatible changes; existing usage breaks
- **MINOR**: new functionality, added backwards-compatibly
- **PATCH**: backwards-compatible bug fixes

Group entries under **Added**, **Changed**, **Deprecated**, **Removed**, **Fixed**, or
**Security**. Newest release first.

## [Unreleased]

### Added

- Fly 1.0.0 (`examples/flyMod`), a new example mod: double-tap space to fly, hold space to go up
  and Left Shift to go down. It is not in the portable zip. See [Fly](mods/fly.md).
- Sprint 1.0.0 (`examples/sprintMod`), a new example mod: hold Left Ctrl or double-tap W to run
  about 1.6 times as fast. It is not in the portable zip. See [Sprint](mods/sprint.md).
- Tools 1.0.0 (`examples/toolsMod`), a new example mod for itemAPI: a pickaxe that breaks rock
  3x3x3, an axe that chops a whole stacked column, and a sword that dashes forward instead of
  breaking blocks. It is not in the portable zip. See [Tools](mods/tools.md).
- Claude Bridge 0.1.0 (`examples/claudeBridge`), a new example mod. It lets Claude Code, or any
  local program, see and play the game through an HTTP server on 127.0.0.1: screenshots, state,
  block maps, and commands to walk, parkour-jump (`leap`), look, place, break, fill, press mod keys
  and chat. It is off until F8 or `-Dclaudebridge=on`, and needs a token that changes each start.
  It is not in the portable zip. See [Claude Bridge](mods/claudebridge.md).
- A crosshair: a small "+" in the middle of the screen while playing, where blocks are placed and
  broken. It inverts the colours behind it, so it shows on sky, grass and rock. It is hidden on the
  title screen, the pause menu and other screens such as the inventory.

## [1.0.1-alpha.2] — 2026-12-17

The bug fix of this alpha is the multiplayer server freeze. It also carries the macOS support and
the title screen version line, merged since alpha.1.

### Fixed

- One player could freeze a multiplayer server for everyone (Origin Multiplayer 1.0.1). Packets
  were written straight to the socket, under a lock, by whichever thread sent them. When a player
  stopped reading (a frozen game, a stalled network), their socket buffers filled up and that
  write blocked forever: the tick loop, the threads of the other players and new joins all
  stopped. Each connection now has a send queue and its own writer thread, so sending never
  waits. A player with 4096 packets waiting is dropped, with "Not reading" in the server log.
  Closing a connection still sends the packets already queued, such as a kick message, and gives
  up on them after 5 seconds; `stop` waits up to 2 seconds for its "Server stopped" messages.
- New release test (`StalledClientTest`): a player who never reads, while another floods block
  edits. Against Origin Multiplayer 1.0.0 the server stops reading after its buffers fill; with
  1.0.1 the stalled player is dropped and the others carry on.

### Added

- macOS support in the portable zip: LWJGL 2.9.3's macOS libraries (`liblwjgl.dylib`,
  `openal.dylib`), and four double-clickable scripts. `run-local.command` and
  `run-server-local.command` use a JDK unpacked into a `java` folder next to them;
  `run.command` and `run-server.command` use the Java installed on the Mac. See
  [Getting Started](getting-started.md#play-on-a-mac).

### Changed

- The title screen's corner shows the version when the game runs from source too:
  `OriginLoader dev 1.0.1-alpha.1` from `gradlew run` or an IDE, instead of `OriginLoader dev`.
  The build writes the version into `origin-version.properties`, which `OriginVersion.get()`
  reads when the jar manifest is absent. New `OriginVersion.isDev()`.
- The `.sh` and `.command` scripts are executable in the portable zip.

## [1.0.1-alpha.1] — 2026-12-16

The first 1.0.1 alpha. Each 1.0.1 alpha fixes one bug; 1.0.1 collects them.

### Fixed

- Worlds now load again. Since 1.0-SNAPSHOT, `Level.load()` opened `level.dat` without reading it,
  so every launch started a fresh world and quitting saved it over your old one. A missing save
  now starts a new world quietly. An unreadable save is reported, and the game starts a new world
  rather than a half-loaded one.
- `Level.save()` writes `level.dat.tmp` and then swaps it in, so a crash while saving can't leave a
  damaged `level.dat`.

### Added

- `Level.saveFile()`: where the world is saved (`.minecraft/worlds/level.dat`).
- A release test that saves a world, loads it again and checks the blocks, so this can't break
  unnoticed again.

## [1.0.0] — 2026-12-15

The first stable release. Mods written against the 1.0 API keep working through 1.x.

### Added

- Title screen (Play, Mods, Quit) over a slowly turning world, and a pause menu on Esc (Resume,
  Save Level, Mods, Quit to Title).
- Mods screen listing every mod jar with name, version and description; failed mods show their error.
- Screen API in `com.mojang.rubydung.gui`: `Screen`, `Screens`, `Button`, `TextField`, a built-in 5x7
  `Font`, and `Gui` drawing helpers. Key repeat is on while a screen is open.
- `Menus.addTitleButton`, `addPauseButton` and `addBrandingLine` for mods, plus
  `OriginEvents.registerScreenOpen`.
- `ModLoader.getMods()` / `ModInfo`, `OriginVersion.get()`, and `RubyDung.getInstance()` with
  `quit()`, `saveLevel()`, `getLevel()`, `getPlayer()`.
- `OriginEvents.registerTick` (every game tick, also while paused) and
  `OriginEvents.registerWorldRender` (draw in world coordinates).
- `Level.getBlocks()`, `setBlocks(byte[])` and `setSavingEnabled(boolean)`; `Player.teleport(x, y, z)`.
- `originMultiplayer` example mod (`examples/originMultiplayer`, `originmp` 1.0.0): a dedicated
  server and a client with a Multiplayer screen. It shares the world and block edits, shows other
  players with name tags, and has chat (T) and a player list (Tab). The jar ships in the portable
  zip and as a release file.
- `run-server.bat` / `run-server.sh` in the portable zip and `./gradlew runServer` start the
  multiplayer server.
- The release job starts the server from the portable zip, runs a scripted-client protocol test
  against it, and checks that it saves on `stop`.

### Changed

- **itemAPI 1.0.1:** the inventory is now an engine `Screen` (`ItemAPI.openInventory()`). It adds
  item-name tooltips, panel titles, and a **Creative: On / Off** button that switches modes in game.
  E, I or Esc closes it, and the world keeps running behind it. Stack counts use the engine font.
- Esc opens the pause menu instead of quitting the game.
- The pause menu's Save button reads "Saving Off" and is disabled while a mod has turned saving off.
- The loader jar manifest carries `Implementation-Version`.
- The release smoke test also checks `ModLoader.getMods()`, Origin Multiplayer, and itemAPI 1.0.1.

### Deprecated

- itemAPI's `client.TinyFont`: use the engine's `gui.Font`.

### Fixed

- CI and release downloads of LWJGL no longer fail when Maven Central rate-limits GitHub's runners
  (HTTP 429). They retry, fall back to Google's mirror of Maven Central, and check each file
  against a pinned SHA-256. `gradle.yml` also fails on an HTTP error now, rather than saving the
  error page.
- Locally built portable zips no longer pick up what `gradlew run` left in its play folder (your
  world, logs, settings and extra mods). The zip takes its mods straight from the build.
- Building an example mod with a new version replaces the old jar instead of keeping both, which
  would load the mod twice.
- `./gradlew runServer` runs a copy of the server jar, so builds work while the server is running
  (Windows locks a running jar).

## [1.0.0-alpha.5] — 2026-12-15

### Added

- `itemAPI` example mod (`examples/itemAPI`, `itemapi` 1.0.0): items, stacks, a 36-slot inventory
  with a hotbar HUD, an inventory screen, block items for every tile, and custom block drops.
  Creative mode is the default (`ItemAPI.creative`), with a creative menu of every item in the
  inventory screen.
- `com.mojang.rubydung.event.OriginEvents`: HUD rendering, keyboard, mouse (buttons and wheel),
  block place/break and post-init hooks, plus `setInputCaptured` for mod screens.
- Tile ids: `Tile.id`, `Tile.tiles`, `Tile.resolve`, `Tile.getTexU/getTexV`, and `Level.getTile`.
  Placed blocks can now be a specific tile.
- `ModLoader` reads `origin.json` (`mainClass`, `version`) when the manifest has no
  `Origin-Mod-Class`.
- Documentation in `docs/`.
- Release workflow (`.github/workflows/release.yml`): `v*` tags publish a GitHub release, and
  pushes to `main` replace a rolling `nightly` prerelease. Both attach the portable zip, the MDK zip,
  and the itemAPI and helloMod jars. Each build is checked by a headless mod-loading smoke test.

### Changed

- All mod jars load into one shared class loader (`ModLoader.getModClassLoader()`), so mods can
  use each other's classes. Jars load in filename order.
- `Level.isTile` treats any non-zero block id as solid (it used to check only `1`).
- `BuildExamples` also builds `examples/itemAPI`.
- The helloMod jar is versioned `1.0.0`, matching its mod version (was `1.0-SNAPSHOT`).

### Fixed

- The terrain atlas is no longer re-baked once per mod jar during loading.
