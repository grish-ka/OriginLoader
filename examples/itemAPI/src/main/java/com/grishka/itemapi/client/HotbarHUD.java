package com.grishka.itemapi.client;

import com.grishka.itemapi.inventory.Inventory;

/** The 9-slot hotbar at the bottom centre of the screen. */
public class HotbarHUD {
    public static final int SLOT = 40;
    public static final int ICON = 28;
    private static final int MARGIN = 8;

    private final Inventory inventory;

    public HotbarHUD(Inventory inventory) {
        this.inventory = inventory;
    }

    public void render(int width, int height) {
        int total = Inventory.HOTBAR_SIZE * SLOT;
        float x0 = (width - total) / 2.0F;
        float y0 = height - SLOT - MARGIN;

        Gui.fillRect(x0 - 2, y0 - 2, total + 4, SLOT + 4, 0.0F, 0.0F, 0.0F, 0.5F);
        for (int i = 0; i < Inventory.HOTBAR_SIZE; i++) {
            float x = x0 + i * SLOT;
            Gui.fillRect(x + 2, y0 + 2, SLOT - 4, SLOT - 4, 0.35F, 0.35F, 0.35F, 0.55F);
            float pad = (SLOT - ICON) / 2.0F;
            Gui.drawStack(this.inventory.getStack(i), x + pad, y0 + pad, ICON);
        }
        float sx = x0 + this.inventory.getSelectedSlot() * SLOT;
        Gui.border(sx - 2, y0 - 2, SLOT + 4, SLOT + 4, 3, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
