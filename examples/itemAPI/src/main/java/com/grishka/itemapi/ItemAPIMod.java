package com.grishka.itemapi;

import com.grishka.itemapi.block.BlockDropRegistry;
import com.grishka.itemapi.block.BlockIntegration;
import com.grishka.itemapi.block.BlockItem;
import com.grishka.itemapi.client.HotbarHUD;
import com.grishka.itemapi.client.InventoryScreen;
import com.grishka.itemapi.inventory.Inventory;
import com.grishka.itemapi.item.Item;
import com.grishka.itemapi.item.ItemRegistry;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.event.BlockBreakEvent;
import com.mojang.rubydung.event.BlockPlaceEvent;
import com.mojang.rubydung.event.MouseListener;
import com.mojang.rubydung.event.OriginEvents;
import org.lwjgl.input.Keyboard;

/** itemAPI entry point: wires the inventory, hotbar and block items into the engine. */
public class ItemAPIMod {
    private static HotbarHUD hotbar;
    private static InventoryScreen screen;

    public static void init() {
        OriginLogger.LOGGER.info("[itemAPI] v" + ItemAPI.VERSION + " starting");
        Inventory inventory = ItemAPI.getInventory();
        hotbar = new HotbarHUD(inventory);
        screen = new InventoryScreen(inventory);

        BlockIntegration.registerVanilla();

        OriginEvents.registerPostInit(BlockIntegration::wrapUnregisteredTiles);
        // Runs after the wrap above, so every tile has an item by now
        OriginEvents.registerPostInit(() -> {
            if (!ItemAPI.creative) return;
            for (Item item : ItemRegistry.get().getItems()) {
                if (item instanceof BlockItem) inventory.add(new ItemStack(item, 1));
            }
        });
        OriginEvents.registerHudRenderer((w, h, a) -> {
            hotbar.render(w, h);
            if (screen.isOpen()) screen.render(w, h);
        });
        OriginEvents.registerKeyListener(ItemAPIMod::onKey);
        OriginEvents.registerMouseListener(new MouseListener() {
            @Override
            public boolean onButton(int button, boolean down, int x, int y) {
                return screen.isOpen() && screen.onButton(button, down, x, y);
            }

            @Override
            public boolean onWheel(int delta) {
                if (screen.isOpen()) return screen.onWheel(delta);
                // Wheel down (towards you) moves right, like later Minecraft versions
                inventory.scroll(delta > 0 ? -1 : 1);
                return true;
            }
        });
        OriginEvents.registerBlockPlace(ItemAPIMod::onPlace);
        OriginEvents.registerBlockBreak(ItemAPIMod::onBreak);
    }

    private static boolean onKey(int key, boolean down) {
        if (key >= Keyboard.KEY_1 && key <= Keyboard.KEY_9) {
            if (down) ItemAPI.getInventory().setSelectedSlot(key - Keyboard.KEY_1);
            return true;
        }
        if (key == Keyboard.KEY_E || key == Keyboard.KEY_I) {
            if (down) screen.toggle();
            return true;
        }
        return false;
    }

    private static void onPlace(BlockPlaceEvent event) {
        if (event.isCancelled()) return;
        Inventory inventory = ItemAPI.getInventory();
        ItemStack held = inventory.getSelectedStack();
        if (held == null) {
            event.cancel(); // nothing in hand, nothing to place
            return;
        }
        if (held.getItem() instanceof BlockItem) {
            event.tileId = ((BlockItem) held.getItem()).getTile().id;
            if (!ItemAPI.creative) inventory.consumeSelected(1);
        } else {
            event.cancel();
            held.getItem().onUse(held, event.level, event.x, event.y, event.z);
            if (held.isEmpty()) inventory.setStack(inventory.getSelectedSlot(), null);
        }
    }

    private static void onBreak(BlockBreakEvent event) {
        if (event.isCancelled()) return;
        Inventory inventory = ItemAPI.getInventory();
        ItemStack held = inventory.getSelectedStack();
        if (held != null && !held.getItem().onAttack(held, event.level, event.x, event.y, event.z, event.tile)) {
            event.cancel();
            if (held.isEmpty()) inventory.setStack(inventory.getSelectedSlot(), null);
            return;
        }
        if (held != null) {
            held.getItem().onBlockBreak(held, event.level, event.x, event.y, event.z, event.tile);
            if (held.isEmpty()) inventory.setStack(inventory.getSelectedSlot(), null);
        }
        if (ItemAPI.creative) return; // no drops in creative
        ItemStack drop = BlockDropRegistry.getDrop(event.tile);
        if (drop != null && !drop.isEmpty()) {
            int lost = inventory.add(drop);
            if (lost > 0) {
                OriginLogger.LOGGER.info("[itemAPI] Inventory full; " + lost + "x " + drop.getItem() + " lost");
            }
        }
    }
}
