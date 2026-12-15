package com.grishka.itemapi.client;

import com.grishka.itemapi.ItemAPI;
import com.grishka.itemapi.inventory.Inventory;
import com.grishka.itemapi.item.Item;
import com.grishka.itemapi.item.ItemRegistry;
import com.grishka.itemapi.item.ItemStack;
import java.util.List;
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
 *
 * <p>In creative mode a palette of every registered item sits above the inventory; the mouse
 * wheel scrolls it.
 */
public class InventoryScreen {
    private static final int SLOT = HotbarHUD.SLOT;
    private static final int ICON = HotbarHUD.ICON;
    private static final int PAD = 12;
    private static final int GAP = 12;
    private static final int COLS = 9;
    private static final int ROWS = 3;
    private static final int PALETTE_ROWS = 3;
    private static final int PALETTE_GAP = 8;

    private final Inventory inventory;
    private boolean open;
    private ItemStack cursor;
    private int dragFrom = -1;
    private int scroll; // first visible palette row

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

    /** Top of everything drawn: the creative palette when shown, else the inventory panel. */
    private float top() {
        float total = panelH() + (showPalette() ? paletteH() + PALETTE_GAP : 0);
        return (this.screenH - total) / 2.0F;
    }

    private float panelY() {
        return top() + (showPalette() ? paletteH() + PALETTE_GAP : 0);
    }

    // ---- creative palette layout ----

    private static boolean showPalette() {
        return ItemAPI.creative;
    }

    private static List<Item> paletteItems() {
        return ItemRegistry.get().getItems();
    }

    private float paletteH() {
        return PALETTE_ROWS * SLOT + 2 * PAD;
    }

    private float paletteY() {
        return top();
    }

    private int paletteRows() {
        return (paletteItems().size() + COLS - 1) / COLS;
    }

    private int maxScroll() {
        return Math.max(0, paletteRows() - PALETTE_ROWS);
    }

    private boolean inPalette(int x, int y) {
        float px = panelX(), py = paletteY();
        return showPalette() && x >= px && x < px + panelW() && y >= py && y < py + paletteH();
    }

    /** Index into {@link #paletteItems()} of the visible cell under (x, y), or -1. */
    private int paletteIndexAt(int x, int y) {
        if (!inPalette(x, y)) return -1;
        float gx = x - panelX() - PAD, gy = y - paletteY() - PAD;
        if (gx < 0 || gy < 0 || gx >= COLS * SLOT || gy >= PALETTE_ROWS * SLOT) return -1;
        int index = ((int) (gy / SLOT) + this.scroll) * COLS + (int) (gx / SLOT);
        return index < paletteItems().size() ? index : -1;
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
        if (inPalette(x, y)) {
            onPaletteButton(button, down, x, y);
            return true;
        }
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

    /**
     * Creative palette: with an empty hand, left click takes a full stack of the item and right click
     * takes one. Clicking or dropping a held stack anywhere on the palette deletes it.
     */
    private void onPaletteButton(int button, boolean down, int x, int y) {
        if (!down) {
            // Dragged a stack out of the inventory and let go over the palette: delete it
            if (button == 0 && this.dragFrom >= 0) this.cursor = null;
            this.dragFrom = -1;
            return;
        }
        if (this.cursor != null) {
            this.cursor = null;
            return;
        }
        int index = paletteIndexAt(x, y);
        if (index < 0) return;
        Item item = paletteItems().get(index);
        if (button == 0) {
            this.cursor = new ItemStack(item, item.getMaxStackSize());
        } else if (button == 1) {
            this.cursor = new ItemStack(item, 1);
        }
    }

    /** Mouse wheel while open: scrolls the creative palette. Always consumes the event. */
    public boolean onWheel(int delta) {
        if (showPalette()) {
            this.scroll = Math.max(0, Math.min(maxScroll(), this.scroll + (delta > 0 ? -1 : 1)));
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

        if (showPalette()) renderPalette(mx, my, pad);

        if (this.cursor != null) {
            Gui.drawStack(this.cursor, mx - ICON / 2.0F, my - ICON / 2.0F, ICON);
        }
    }

    private void renderPalette(int mx, int my, float pad) {
        List<Item> items = paletteItems();
        this.scroll = Math.min(this.scroll, maxScroll());
        float px = panelX(), py = paletteY(), pw = panelW(), ph = paletteH();

        // Tinted blue so it reads as "creative", not part of your inventory
        Gui.fillRect(px, py, pw, ph, 0.55F, 0.65F, 0.85F, 0.95F);
        Gui.border(px, py, pw, ph, 2, 0.2F, 0.25F, 0.4F, 1.0F);
        // Holding a stack over the palette: red outline means "drop here to delete"
        if (this.cursor != null && inPalette(mx, my)) {
            Gui.border(px, py, pw, ph, 3, 0.9F, 0.2F, 0.2F, 1.0F);
        }

        int hovered = this.cursor == null ? paletteIndexAt(mx, my) : -1;
        for (int row = 0; row < PALETTE_ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                float sx = px + PAD + col * SLOT, sy = py + PAD + row * SLOT;
                Gui.fillRect(sx + 2, sy + 2, SLOT - 4, SLOT - 4, 0.4F, 0.45F, 0.6F, 1.0F);
                int index = (row + this.scroll) * COLS + col;
                if (index >= items.size()) continue;
                if (index == hovered) {
                    Gui.fillRect(sx + 2, sy + 2, SLOT - 4, SLOT - 4, 1.0F, 1.0F, 1.0F, 0.35F);
                }
                Gui.drawStack(new ItemStack(items.get(index), 1), sx + pad, sy + pad, ICON);
            }
        }

        // Scrollbar in the right padding, only when there is more than fits
        int max = maxScroll();
        if (max > 0) {
            float trackX = px + pw - PAD + 3, trackY = py + PAD, trackH = PALETTE_ROWS * SLOT;
            float thumbH = trackH * PALETTE_ROWS / (float) paletteRows();
            float thumbY = trackY + (trackH - thumbH) * this.scroll / max;
            Gui.fillRect(trackX, trackY, 5, trackH, 0.2F, 0.25F, 0.4F, 0.6F);
            Gui.fillRect(trackX, thumbY, 5, thumbH, 1.0F, 1.0F, 1.0F, 0.9F);
        }
    }
}
