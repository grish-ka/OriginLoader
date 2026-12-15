# API Reference

The loader's public surface for mods. Engine hooks have their own page:
[Engine Events](events.md).

## Mod metadata

The loader needs the class holding `public static void init()`. It checks, in order:

1. The jar manifest attribute `Origin-Mod-Class` (and `Origin-Mod-Version`). The `OriginMod`
   Gradle plugin adds `Origin-Mod-Version` from `originMod { MODVERSION = ... }`.
2. `origin.json` at the jar root:

   ```json
   {
     "id": "mymod",
     "version": "1.0.0",
     "mainClass": "com.example.mymod.MyMod"
   }
   ```

3. A class named `OriginMod` in the default package.

All mod jars share one class loader, so a mod can call another mod's classes directly, as long as
the other jar is installed. Jars load in filename order. Use a
[post-init listener](events.md#post-init) for setup that needs every mod loaded.

## `ModLoader`

| Member | Description |
| --- | --- |
| `registerGenerator(IWorldGenerator gen)` | Adds a world generator (see below) |
| `GENERATORS` | The registered generators, in order |
| `terrainTextureId` | GL texture id of the baked terrain atlas (valid once the game has started) |
| `getModClassLoader()` | The class loader shared by all mods |

## `Tile`

`new Tile(u, v)` creates a block type whose texture is atlas cell column `u`, row `v` (0–15). Every
tile gets a block **id** automatically, and the level stores that id.

| Member | Description |
| --- | --- |
| `id` | The block id (2–255) |
| `tiles` | Every tile by id |
| `grass`, `rock` | The vanilla tiles (ids 2 and 3) |
| `TERRAIN_ID` (1) | Block id written by world generation and by vanilla placement: drawn as grass at the surface height, rock below, then passed through every `IWorldGenerator` |
| `getTexU()`, `getTexV()` | The atlas cell |
| `resolve(level, x, y, z)` | The tile drawn at a position (resolves `TERRAIN_ID`); `null` for air |

`Level.getTile(x, y, z)` returns the raw block id (0 = air).

## `TextureRegistry`

```java
int[] slot = TextureRegistry.registerModTexture("assets/mymod/ruby.png", MyMod.class.getClassLoader());
Tile ruby = new Tile(slot[0], slot[1]);
```

Registers a 16x16 PNG from your jar and returns its atlas cell `{u, v}`. Call it during `init()`;
the atlas is baked after every mod has loaded.

## `IWorldGenerator`

```java
Tile getTile(int y, int depth, Tile currentTile);
```

Called for every terrain (`TERRAIN_ID`) block when its chunk is built. Return `currentTile` to keep
what earlier generators chose, or another tile to replace it. Blocks placed with a specific id (for
example through itemAPI) don't go through generators.

---

*Back to the [index](../README.md).*
