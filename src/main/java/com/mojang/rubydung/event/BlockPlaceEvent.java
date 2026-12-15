package com.mojang.rubydung.event;

import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.Tile;

/**
 * Fired when the player places a block, before the level changes. Listeners may change
 * {@link #tileId} (default {@link Tile#TERRAIN_ID}, the vanilla behaviour) or cancel the placement.
 */
public class BlockPlaceEvent {
    public final Level level;
    public final int x;
    public final int y;
    public final int z;
    /** The block id to write. */
    public int tileId = Tile.TERRAIN_ID;
    private boolean cancelled;

    public BlockPlaceEvent(Level level, int x, int y, int z) {
        this.level = level;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public void cancel() {
        this.cancelled = true;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    @FunctionalInterface
    public interface Listener {
        void onBlockPlace(BlockPlaceEvent event);
    }
}
