package com.grishka.tools;

import com.grishka.itemapi.item.Item;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.Tile;

/** Breaking rock with the pickaxe also breaks every rock block touching it (a 3x3x3 area). */
public class PickaxeItem extends Item {
    public PickaxeItem() {
        super("tools:pickaxe", "Pickaxe");
        setMaxStackSize(1);
    }

    @Override
    public void onBlockBreak(ItemStack stack, Level level, int x, int y, int z, Tile tile) {
        if (tile != Tile.rock) return;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int bx = x + dx, by = y + dy, bz = z + dz;
                    if ((dx | dy | dz) == 0 || by < 1 || !ToolUtil.inBounds(level, bx, by, bz)) continue;
                    if (Tile.resolve(level, bx, by, bz) == Tile.rock) ToolUtil.breakExtra(level, bx, by, bz, Tile.rock);
                }
            }
        }
    }
}
