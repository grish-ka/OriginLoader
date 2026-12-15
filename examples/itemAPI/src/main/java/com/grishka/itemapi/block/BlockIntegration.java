package com.grishka.itemapi.block;

import com.grishka.itemapi.item.ItemRegistry;
import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.level.Tile;

/** Links RubyDung tiles to their block items. */
public final class BlockIntegration {
    private static final BlockItem[] BY_TILE_ID = new BlockItem[Tile.tiles.length];

    private BlockIntegration() {}

    /** Registers a block item for a tile. Throws if the tile or the item id is already registered. */
    public static synchronized BlockItem register(String id, String name, Tile tile) {
        if (BY_TILE_ID[tile.id] != null) {
            throw new IllegalStateException("Tile #" + tile.id + " already has an item: " + BY_TILE_ID[tile.id].id);
        }
        BlockItem item = ItemRegistry.get().register(new BlockItem(id, name, tile));
        BY_TILE_ID[tile.id] = item;
        return item;
    }

    /** The block item for a tile, or null if none is registered. */
    public static synchronized BlockItem getItem(Tile tile) {
        return tile == null ? null : BY_TILE_ID[tile.id];
    }

    /** Wraps the engine's own tiles. */
    public static void registerVanilla() {
        register("itemapi:grass", "Grass", Tile.grass);
        register("itemapi:rock", "Rock", Tile.rock);
    }

    /** Gives every tile that has no item yet (e.g. from a mod that doesn't know itemAPI) a default one. */
    public static void wrapUnregisteredTiles() {
        for (Tile tile : Tile.tiles) {
            if (tile != null && getItem(tile) == null) {
                BlockItem item = BlockItem.fromTile(tile);
                OriginLogger.LOGGER.info("[itemAPI] Auto-wrapped tile #" + tile.id + " as " + item.id);
            }
        }
    }
}
