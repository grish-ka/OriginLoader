package com.grishka.tools;

import com.grishka.itemapi.ItemAPI;
import com.grishka.itemapi.item.Item;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.event.OriginEvents;

/** Tools entry point: registers the pickaxe, axe and sword and hands one of each to the player. */
public class ToolsMod {
    public static final String VERSION = "1.0.0";

    public static void init() {
        OriginLogger.LOGGER.info("[tools] v" + VERSION + " starting");
        ClassLoader loader = ToolsMod.class.getClassLoader();
        Item pickaxe = ItemAPI.registerItem(new PickaxeItem().setTexture("assets/tools/textures/pickaxe.png", loader));
        Item axe = ItemAPI.registerItem(new AxeItem().setTexture("assets/tools/textures/axe.png", loader));
        Item sword = ItemAPI.registerItem(new SwordItem().setTexture("assets/tools/textures/sword.png", loader));
        // There is no crafting yet, so every player starts with the set
        OriginEvents.registerPostInit(() -> {
            for (Item tool : new Item[] {pickaxe, axe, sword}) ItemAPI.getInventory().add(new ItemStack(tool, 1));
        });
    }
}
