# OriginLoader

OriginLoader is a mod loader for Minecraft **rd-132211** ("RubyDung"). It loads mod jars from
`.minecraft/mods`, gives them hooks into world generation, textures, input, rendering and block
events, and ships with example mods.

## Contents

- [Getting Started](getting-started.md): build, run, and write a first mod
- [API Reference](reference/api.md): mod metadata, tiles, textures, world generators
- [Engine Events](reference/events.md): HUD, keyboard, mouse, block place/break, post-init hooks
- [itemAPI](mods/itemapi.md): the items, inventory and hotbar library mod
- [Changelog](changelog.md): what changed, newest first

## Overview

The loader is the rd-132211 client with a small mod layer on top:

- **ModLoader** finds every `*.jar` in `.minecraft/mods`, loads them all into **one shared class
  loader** (so mods can depend on each other), and calls each mod's `public static void init()`.
- **TextureRegistry** bakes 16x16 mod textures into the terrain atlas after all mods load.
- **Tile** ids let the level store which block sits where; mods create tiles with `new Tile(u, v)`.
- **OriginEvents** gives mods input, HUD and block hooks without patching the engine.

Example mods live in `examples/`: `helloMod` (a custom block via world generation) and `itemAPI`
(items, inventory and hotbar). The MDK template lives in `mdk/`.
