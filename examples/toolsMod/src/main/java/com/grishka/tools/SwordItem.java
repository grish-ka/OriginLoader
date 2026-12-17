package com.grishka.tools;

import com.grishka.itemapi.item.Item;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.Player;
import com.mojang.rubydung.RubyDung;
import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.Tile;

/** The sword doesn't break blocks; using it (left click) dashes you a few blocks forward. */
public class SwordItem extends Item {
    private static final float DASH = 0.5F;

    public SwordItem() {
        super("tools:sword", "Sword");
        setMaxStackSize(1);
    }

    @Override
    public boolean onAttack(ItemStack stack, Level level, int x, int y, int z, Tile tile) {
        return false;
    }

    @Override
    public void onUse(ItemStack stack, Level level, int x, int y, int z) {
        RubyDung game = RubyDung.getInstance();
        Player p = game == null ? null : game.getPlayer();
        if (p == null || !p.onGround) return; // no dashing in mid-air
        double yaw = Math.toRadians(p.yRot);
        p.xd += (float) Math.sin(yaw) * DASH;
        p.zd -= (float) Math.cos(yaw) * DASH;
        p.yd = 0.1F;
    }
}
