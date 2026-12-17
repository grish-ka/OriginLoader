# OriginLoader

OriginLoader is a mod loader for Minecraft **rd-132211** ("RubyDung"). It loads mod jars from
`.minecraft/mods`, gives them hooks into world generation, textures, input, rendering and block
events, and ships with example mods.

## Contents

- [Getting Started](getting-started.md): build, run, and write a first mod
- [API Reference](reference/api.md): mod metadata, tiles, textures, world generators
- [Engine Events](reference/events.md): HUD, keyboard, mouse, block place/break, tick, world render, post-init hooks
- [Menus and Screens](reference/menus.md): title screen, pause menu, and the mod API for menus and custom screens
- [itemAPI](mods/itemapi.md): the items, inventory and hotbar library mod
- [Origin Multiplayer](mods/originmultiplayer.md): the dedicated server and multiplayer client mod
- [Fly](mods/fly.md): double-tap space to fly
- [Sprint](mods/sprint.md): hold Left Ctrl or double-tap W to run faster
- [Tools](mods/tools.md): a pickaxe, an axe and a sword for itemAPI
- [Claude Bridge](mods/claudebridge.md): lets Claude Code see and play the game through a local control port
- [Changelog](changelog.md): what changed, newest first

## Overview

The loader is the rd-132211 client with a small mod layer on top:

- **ModLoader** finds every `*.jar` in `.minecraft/mods`, loads them all into **one shared class
  loader** (so mods can depend on each other), and calls each mod's `public static void init()`.
- **TextureRegistry** bakes 16x16 mod textures into the terrain atlas after all mods load.
- **Tile** ids let the level store which block sits where; mods create tiles with `new Tile(u, v)`.
- **OriginEvents** gives mods input, HUD and block hooks without patching the engine.
- **Menus**: a title screen and pause menu that mods can add buttons to, plus a `Screen` API for
  mods' own menus.

Example mods live in `examples/`: `helloMod` (a custom block via world generation), `itemAPI`
(items, inventory and hotbar) and `originMultiplayer` (a dedicated server plus multiplayer client).
The MDK template lives in `mdk/`.
