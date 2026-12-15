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
