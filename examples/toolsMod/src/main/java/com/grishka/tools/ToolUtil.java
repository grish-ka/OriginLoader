package com.grishka.tools;

import com.grishka.itemapi.ItemAPI;
import com.grishka.itemapi.block.BlockItem;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.Tile;

final class ToolUtil {
    private ToolUtil() {}

    static boolean inBounds(Level level, int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < level.width && y < level.depth && z < level.height;
    }

    /**
     * Breaks one extra block that a tool reached: sets it to air (multiplayer syncs it like any
     * other change) and, outside creative, puts its block item in the inventory.
     */
    static void breakExtra(Level level, int x, int y, int z, Tile tile) {
        level.setTile(x, y, z, 0);
        if (ItemAPI.creative) return;
        BlockItem item = ItemAPI.getBlockItem(tile);
        if (item != null) ItemAPI.getInventory().add(new ItemStack(item, 1));
    }
}
