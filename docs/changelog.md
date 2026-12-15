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

- Title screen (Play, Mods, Quit) over a slowly turning world, and a pause menu on Esc (Resume,
  Save Level, Mods, Quit to Title).
- Mods screen listing every mod jar with name, version and description; failed mods show their error.
- Screen API in `com.mojang.rubydung.gui`: `Screen`, `Screens`, `Button`, a built-in 5x7 `Font`, and
  `Gui` drawing helpers.
- `Menus.addTitleButton`, `addPauseButton` and `addBrandingLine` for mods, plus
  `OriginEvents.registerScreenOpen`.
- `ModLoader.getMods()` / `ModInfo`, `OriginVersion.get()`, and `RubyDung.getInstance()` with
  `quit()`, `saveLevel()`, `getLevel()`, `getPlayer()`.

### Fixed

- CI and release downloads of LWJGL no longer fail when Maven Central rate-limits GitHub's runners
  (HTTP 429). They retry, fall back to Google's mirror of Maven Central, and check each file
  against a pinned SHA-256. `gradle.yml` also fails on an HTTP error now, rather than saving the
  error page.

### Changed

- Esc opens the pause menu instead of quitting the game.
- The loader jar manifest carries `Implementation-Version`.
- The release smoke test also checks `ModLoader.getMods()`.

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
