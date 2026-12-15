package com.grishka.itemapi.block;

import com.grishka.itemapi.item.Item;
import com.mojang.rubydung.level.Tile;

/** An item that places a {@link Tile}. Its icon is the tile's atlas cell. */
public class BlockItem extends Item {
    private final Tile tile;

    public BlockItem(String id, String name, Tile tile) {
        super(id, name);
        if (tile == null) throw new IllegalArgumentException("tile is null");
        this.tile = tile;
        setIcon(tile.getTexU(), tile.getTexV());
    }

    public Tile getTile() {
        return this.tile;
    }

    /**
     * The block item for a tile: the one already registered, or a new one registered as
     * {@code itemapi:tile_<id>}.
     */
    public static BlockItem fromTile(Tile tile) {
        BlockItem existing = BlockIntegration.getItem(tile);
        return existing != null ? existing : BlockIntegration.register("itemapi:tile_" + tile.id, "Tile #" + tile.id, tile);
    }
}
