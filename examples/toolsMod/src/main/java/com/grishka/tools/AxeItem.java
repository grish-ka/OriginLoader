package com.grishka.tools;

import com.grishka.itemapi.item.Item;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.Tile;

/** Chops like a tree: breaking a block also breaks the column of the same block stacked on top. */
public class AxeItem extends Item {
    public AxeItem() {
        super("tools:axe", "Axe");
        setMaxStackSize(1);
    }

    @Override
    public void onBlockBreak(ItemStack stack, Level level, int x, int y, int z, Tile tile) {
        for (int by = y + 1; by < level.depth && Tile.resolve(level, x, by, z) == tile; by++) {
            ToolUtil.breakExtra(level, x, by, z, tile);
        }
    }
}
