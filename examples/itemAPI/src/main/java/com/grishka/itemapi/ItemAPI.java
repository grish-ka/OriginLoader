package com.grishka.itemapi;

import com.grishka.itemapi.block.BlockDropRegistry;
import com.grishka.itemapi.block.BlockIntegration;
import com.grishka.itemapi.block.BlockItem;
import com.grishka.itemapi.client.InventoryScreen;
import com.grishka.itemapi.inventory.Inventory;
import com.grishka.itemapi.item.Item;
import com.grishka.itemapi.item.ItemRegistry;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.gui.Screens;
import com.mojang.rubydung.level.Tile;
import java.util.function.Function;

/**
 * The public face of itemAPI. Call these from your mod's {@code init()}.
 *
 * <pre>{@code
 * Tile ruby = new Tile(slot[0], slot[1]);
 * ItemAPI.registerBlock("mymod:ruby_block", ruby, "Ruby Block");
 * ItemAPI.registerItem(new Item("mymod:ruby", "Ruby").setTexture("assets/mymod/ruby.png", MyMod.class.getClassLoader()));
 * ItemAPI.setDrop(ruby, t -> new ItemStack(ItemAPI.getItem("mymod:ruby"), 2));
 * }</pre>
 */
public final class ItemAPI {
    public static final String MODID = "itemapi";
    public static final String VERSION = "1.0.1";

    /**
     * Creative mode (the default): placing doesn't use up items, breaking doesn't add drops, and the
     * inventory starts with one of every block item. False gives survival behaviour.
     */
    public static boolean creative = true;

    private static final Inventory INVENTORY = new Inventory();

    private ItemAPI() {}

    public static <T extends Item> T registerItem(T item) {
        return ItemRegistry.get().register(item);
    }

    /** Registers a block item that places {@code tile} and drops itself when broken. */
    public static BlockItem registerBlock(String id, Tile tile, String name) {
        return BlockIntegration.register(id, name, tile);
    }

    /** The registered item with this namespaced id, or null. */
    public static Item getItem(String id) {
        return ItemRegistry.get().getItem(id);
    }

    /** The block item for a tile, or null. */
    public static BlockItem getBlockItem(Tile tile) {
        return BlockIntegration.getItem(tile);
    }

    /** Overrides what {@code tile} drops; see {@link BlockDropRegistry}. */
    public static void setDrop(Tile tile, Function<Tile, ItemStack> drop) {
        BlockDropRegistry.setDrop(tile, drop);
    }

    /** The player's inventory. */
    public static Inventory getInventory() {
        return INVENTORY;
    }

    /** Opens the inventory screen, as E and I do in game. */
    public static void openInventory() {
        Screens.open(new InventoryScreen(INVENTORY));
    }
}
