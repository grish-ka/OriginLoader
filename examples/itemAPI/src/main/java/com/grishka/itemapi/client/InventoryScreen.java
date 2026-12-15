package com.grishka.itemapi.client;

import com.grishka.itemapi.inventory.Inventory;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.event.OriginEvents;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

/**
 * The inventory screen: a 9x3 main grid above the hotbar row. While it is open the mouse is free
 * and the player doesn't move.
 *
 * <p>Left click picks up a stack, then places, merges or swaps it; you can also drag a stack onto
 * another slot and release. Right click picks up half a stack, or places one item from the held stack.
 */
public class InventoryScreen {
    private static final int SLOT = HotbarHUD.SLOT;
    private static final int ICON = HotbarHUD.ICON;
    private static final int PAD = 12;
    private static final int GAP = 12;
    private static final int COLS = 9;
    private static final int ROWS = 3;

    private final Inventory inventory;
    private boolean open;
    private ItemStack cursor;
    private int dragFrom = -1;

    // Panel origin for the current frame / screen size
    private int screenW;
    private int screenH;

    public InventoryScreen(Inventory inventory) {
        this.inventory = inventory;
    }

    public boolean isOpen() {
        return this.open;
    }

    public void toggle() {
        if (this.open) close(); else open();
    }

    public void open() {
        if (this.open) return;
        this.open = true;
        this.screenW = Display.getDisplayMode().getWidth();
        this.screenH = Display.getDisplayMode().getHeight();
        this.dragFrom = -1;
        OriginEvents.setInputCaptured(true);
        Mouse.setGrabbed(false);
    }

    public void close() {
        if (!this.open) return;
        this.open = false;
        this.dragFrom = -1;
        if (this.cursor != null) {
            int lost = this.inventory.add(this.cursor);
            if (lost > 0) {
                OriginLogger.LOGGER.warning("[itemAPI] Inventory full; dropped " + lost + "x " + this.cursor.getItem());
            }
            this.cursor = null;
        }
        OriginEvents.setInputCaptured(false);
        Mouse.setGrabbed(true);
    }

    // ---- layout ----

    private float panelW() {
        return COLS * SLOT + 2 * PAD;
    }

    private float panelH() {
        return (ROWS + 1) * SLOT + GAP + 2 * PAD;
    }

    private float panelX() {
        return (this.screenW - panelW()) / 2.0F;
    }

    private float panelY() {
        return (this.screenH - panelH()) / 2.0F;
    }

    /** Top-left corner of a slot: rows 9-35 form the grid, 0-8 the hotbar row underneath. */
    private float slotX(int slot) {
        return panelX() + PAD + (slot % COLS) * SLOT;
    }

    private float slotY(int slot) {
        float top = panelY() + PAD;
        return slot < Inventory.HOTBAR_SIZE ? top + ROWS * SLOT + GAP : top + (slot / COLS - 1) * SLOT;
    }

    private int slotAt(int x, int y) {
        for (int i = 0; i < Inventory.SIZE; i++) {
            float sx = slotX(i), sy = slotY(i);
            if (x >= sx && x < sx + SLOT && y >= sy && y < sy + SLOT) return i;
        }
        return -1;
    }

    // ---- input ----

    /** Handles a mouse button while open. Always consumes the event. */
    public boolean onButton(int button, boolean down, int x, int y) {
        int slot = slotAt(x, y);
        if (button == 0) {
            if (down) {
                if (slot < 0) return true;
                if (this.cursor == null) {
                    this.cursor = this.inventory.setStack(slot, null);
                    this.dragFrom = this.cursor != null ? slot : -1;
                } else {
                    leftClickWithCursor(slot);
                }
            } else {
                // Drag-and-drop: released over another slot than the one it was picked from
                if (this.dragFrom >= 0 && slot >= 0 && slot != this.dragFrom && this.cursor != null) {
                    leftClickWithCursor(slot);
                }
                this.dragFrom = -1;
            }
        } else if (button == 1 && down && slot >= 0) {
            rightClick(slot);
        }
        return true;
    }

    private void leftClickWithCursor(int slot) {
        ItemStack target = this.inventory.getStack(slot);
        if (target == null) {
            this.inventory.setStack(slot, this.cursor);
            this.cursor = null;
        } else if (target.isSameItem(this.cursor)) {
            target.merge(this.cursor);
            if (this.cursor.isEmpty()) this.cursor = null;
        } else {
            this.inventory.setStack(slot, this.cursor);
            this.cursor = target;
        }
    }

    private void rightClick(int slot) {
        ItemStack target = this.inventory.getStack(slot);
        if (this.cursor == null) {
            if (target != null) {
                this.cursor = target.split((target.getCount() + 1) / 2);
                if (target.isEmpty()) this.inventory.setStack(slot, null);
            }
        } else if (target == null) {
            this.inventory.setStack(slot, this.cursor.split(1));
        } else if (target.isSameItem(this.cursor) && target.getCount() < target.getMaxStackSize()) {
            target.grow(1);
            this.cursor.shrink(1);
        }
        if (this.cursor != null && this.cursor.isEmpty()) this.cursor = null;
    }

    // ---- rendering ----

    public void render(int width, int height) {
        this.screenW = width;
        this.screenH = height;

        Gui.fillRect(0, 0, width, height, 0.0F, 0.0F, 0.0F, 0.45F);
        float px = panelX(), py = panelY();
        Gui.fillRect(px, py, panelW(), panelH(), 0.75F, 0.75F, 0.75F, 0.95F);
        Gui.border(px, py, panelW(), panelH(), 2, 0.25F, 0.25F, 0.25F, 1.0F);

        int mx = Mouse.getX();
        int my = height - Mouse.getY() - 1;
        int hovered = slotAt(mx, my);
        float pad = (SLOT - ICON) / 2.0F;

        for (int i = 0; i < Inventory.SIZE; i++) {
            float sx = slotX(i), sy = slotY(i);
            Gui.fillRect(sx + 2, sy + 2, SLOT - 4, SLOT - 4, 0.45F, 0.45F, 0.45F, 1.0F);
            if (i == hovered) {
                Gui.fillRect(sx + 2, sy + 2, SLOT - 4, SLOT - 4, 1.0F, 1.0F, 1.0F, 0.35F);
            }
            Gui.drawStack(this.inventory.getStack(i), sx + pad, sy + pad, ICON);
        }
        int sel = this.inventory.getSelectedSlot();
        Gui.border(slotX(sel), slotY(sel), SLOT, SLOT, 2, 1.0F, 1.0F, 1.0F, 1.0F);

        if (this.cursor != null) {
            Gui.drawStack(this.cursor, mx - ICON / 2.0F, my - ICON / 2.0F, ICON);
        }
    }
}
