package com.grishka.itemapi.block;

import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.level.Tile;
import java.util.function.Function;

/** What a tile drops when broken. The default is one of its own block item. */
public final class BlockDropRegistry {
    @SuppressWarnings("unchecked")
    private static final Function<Tile, ItemStack>[] DROPS = new Function[Tile.tiles.length];

    private BlockDropRegistry() {}

    /** Sets a tile's drop. The function may return null or an empty stack for "drops nothing". */
    public static synchronized void setDrop(Tile tile, Function<Tile, ItemStack> drop) {
        DROPS[tile.id] = drop;
    }

    /** Sets a tile's drop to a fixed stack (copied each time). */
    public static void setDrop(Tile tile, ItemStack drop) {
        ItemStack template = drop.copy();
        setDrop(tile, t -> template.copy());
    }

    /** The stack a tile drops, or null for nothing. */
    public static synchronized ItemStack getDrop(Tile tile) {
        if (tile == null) return null;
        Function<Tile, ItemStack> custom = DROPS[tile.id];
        if (custom != null) {
            return custom.apply(tile);
        }
        BlockItem item = BlockIntegration.getItem(tile);
        return item == null ? null : new ItemStack(item, 1);
    }
}
