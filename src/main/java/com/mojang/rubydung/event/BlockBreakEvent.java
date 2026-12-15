package com.mojang.rubydung.event;

import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.Tile;

/** Fired when the player breaks a block, before the level changes. Listeners may cancel it. */
public class BlockBreakEvent {
    public final Level level;
    public final int x;
    public final int y;
    public final int z;
    /** The tile as drawn (terrain resolved through height and world generators). */
    public final Tile tile;
    private boolean cancelled;

    public BlockBreakEvent(Level level, int x, int y, int z, Tile tile) {
        this.level = level;
        this.x = x;
        this.y = y;
        this.z = z;
        this.tile = tile;
    }

    public void cancel() {
        this.cancelled = true;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    @FunctionalInterface
    public interface Listener {
        void onBlockBreak(BlockBreakEvent event);
    }
}
