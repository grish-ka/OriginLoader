package com.grishka.itemapi.client;

import com.grishka.itemapi.ItemAPI;
import com.grishka.itemapi.inventory.Inventory;
import com.grishka.itemapi.item.Item;
import com.grishka.itemapi.item.ItemRegistry;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.gui.Button;
import com.mojang.rubydung.gui.Font;
import com.mojang.rubydung.gui.Screen;
import com.mojang.rubydung.gui.Screens;
import java.util.List;
import org.lwjgl.input.Keyboard;

/**
 * The inventory screen, an engine {@link Screen}: a 9x3 main grid above the hotbar row. Open it with
 * {@link ItemAPI#openInventory()} (E or I in game); E, I or Esc closes it. The world keeps running
 * behind it, and the player stands still.
 *
 * <p>Left click picks up a stack, then places, merges or swaps it; you can also drag a stack onto
 * another slot and release. Right click picks up half a stack, or places one item from the held stack.
 * Hovering a stack shows its name.
 *
 * <p>In creative mode a palette of every registered item sits above the inventory; the mouse
 * wheel scrolls it. The button in the corner turns creative mode on and off.
 */
public class InventoryScreen extends Screen {
    private static final int SLOT = HotbarHUD.SLOT;
    private static final int ICON = HotbarHUD.ICON;
    private static final int PAD = 12;
    private static final int TITLE = 24; // room for the panel title above the slots
    private static final int GAP = 12;
    private static final int COLS = 9;
    private static final int ROWS = 3;
    private static final int PALETTE_ROWS = 3;
    private static final int PALETTE_GAP = 8;

    private static final int PANEL = 0xF2C0C0C0, PANEL_EDGE = 0xFF404040, SLOT_BG = 0xFF737373;
    private static final int PALETTE = 0xF28CA6D9, PALETTE_EDGE = 0xFF334066, PALETTE_SLOT = 0xFF667399;
    private static final int HOVER = 0x59FFFFFF, DELETE_EDGE = 0xFFE63333;

    private final Inventory inventory;
    private ItemStack cursor;
    private int dragFrom = -1;
    private int scroll; // first visible palette row
    private Button creativeButton;

    public InventoryScreen(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    protected void init() {
        int w = 200, h = 24; // wide enough for "Creative: Off" at scale 2
        this.creativeButton = addButton(new Button((int) (panelX() + panelW() - w), (int) (top() - h - 6), w, h,
            creativeLabel(), () -> {
                ItemAPI.creative = !ItemAPI.creative;
                this.scroll = 0;
                init(); // the layout depends on whether the palette shows
            }));
        // init() runs again on a toggle: keep just the newest button
        getButtons().removeIf(b -> b != this.creativeButton);
    }

    private static String creativeLabel() {
        return "Creative: " + (ItemAPI.creative ? "On" : "Off");
    }

    /** Puts a stack still held on the cursor back into the inventory. */
    @Override
    public void onClose() {
        this.dragFrom = -1;
        if (this.cursor != null) {
            int lost = this.inventory.add(this.cursor);
            if (lost > 0) {
                OriginLogger.LOGGER.warning("[itemAPI] Inventory full; dropped " + lost + "x " + this.cursor.getItem());
            }
            this.cursor = null;
        }
    }

    @Override
    public boolean pausesGame() {
        return false;
    }

    @Override
    public void keyPressed(int key, char character) {
        if (key == Keyboard.KEY_E || key == Keyboard.KEY_I || key == Keyboard.KEY_ESCAPE) {
            Screens.close();
        } else if (key >= Keyboard.KEY_1 && key <= Keyboard.KEY_9) {
            this.inventory.setSelectedSlot(key - Keyboard.KEY_1);
        }
    }

    // ---- layout ----

    private float panelW() {
        return COLS * SLOT + 2 * PAD;
    }

    private float panelH() {
        return TITLE + (ROWS + 1) * SLOT + GAP + 2 * PAD;
    }

    private float panelX() {
        return (this.width - panelW()) / 2.0F;
    }

    /** Top of everything drawn: the creative palette when shown, else the inventory panel. */
    private float top() {
        float total = panelH() + (showPalette() ? paletteH() + PALETTE_GAP : 0);
        return (this.height - total) / 2.0F;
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
        return TITLE + PALETTE_ROWS * SLOT + 2 * PAD;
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
        float gx = x - panelX() - PAD, gy = y - paletteY() - PAD - TITLE;
        if (gx < 0 || gy < 0 || gx >= COLS * SLOT || gy >= PALETTE_ROWS * SLOT) return -1;
        int index = ((int) (gy / SLOT) + this.scroll) * COLS + (int) (gx / SLOT);
        return index < paletteItems().size() ? index : -1;
    }

    /** Top-left corner of a slot: rows 9-35 form the grid, 0-8 the hotbar row underneath. */
    private float slotX(int slot) {
        return panelX() + PAD + (slot % COLS) * SLOT;
    }

    private float slotY(int slot) {
        float top = panelY() + PAD + TITLE;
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

    @Override
    public void mouseClicked(int x, int y, int button) {
        if (this.cursor == null && this.creativeButton.isHovered(x, y)) {
            super.mouseClicked(x, y, button);
            return;
        }
        if (inPalette(x, y)) {
            onPaletteButton(button, true, x, y);
            return;
        }
        int slot = slotAt(x, y);
        if (button == 0) {
            if (slot < 0) return;
            if (this.cursor == null) {
                this.cursor = this.inventory.setStack(slot, null);
                this.dragFrom = this.cursor != null ? slot : -1;
            } else {
                leftClickWithCursor(slot);
            }
        } else if (button == 1 && slot >= 0) {
            rightClick(slot);
        }
    }

    @Override
    public void mouseReleased(int x, int y, int button) {
        if (inPalette(x, y)) {
            onPaletteButton(button, false, x, y);
            return;
        }
        if (button == 0) {
            // Drag-and-drop: released over another slot than the one it was picked from
            int slot = slotAt(x, y);
            if (this.dragFrom >= 0 && slot >= 0 && slot != this.dragFrom && this.cursor != null) {
                leftClickWithCursor(slot);
            }
            this.dragFrom = -1;
        }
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

    /** Mouse wheel: scrolls the creative palette. */
    @Override
    public void mouseScrolled(int delta) {
        if (showPalette()) {
            this.scroll = Math.max(0, Math.min(maxScroll(), this.scroll + (delta > 0 ? -1 : 1)));
        }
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

    @Override
    public void render(int mx, int my, float partialTick) {
        com.mojang.rubydung.gui.Gui.fill(0, 0, this.width, this.height, 0x73000000);
        float px = panelX(), py = panelY();
        com.mojang.rubydung.gui.Gui.fill(px, py, panelW(), panelH(), PANEL);
        com.mojang.rubydung.gui.Gui.border(px, py, panelW(), panelH(), 2, PANEL_EDGE);
        Font.draw("Inventory", px + PAD, py + PAD, 2, 0x404040);

        int hovered = slotAt(mx, my);
        float pad = (SLOT - ICON) / 2.0F;
        for (int i = 0; i < Inventory.SIZE; i++) {
            float sx = slotX(i), sy = slotY(i);
            com.mojang.rubydung.gui.Gui.fill(sx + 2, sy + 2, SLOT - 4, SLOT - 4, SLOT_BG);
            if (i == hovered) com.mojang.rubydung.gui.Gui.fill(sx + 2, sy + 2, SLOT - 4, SLOT - 4, HOVER);
            Gui.drawStack(this.inventory.getStack(i), sx + pad, sy + pad, ICON);
        }
        int sel = this.inventory.getSelectedSlot();
        com.mojang.rubydung.gui.Gui.border(slotX(sel), slotY(sel), SLOT, SLOT, 2, 0xFFFFFFFF);

        Item tooltip = null;
        if (hovered >= 0 && this.inventory.getStack(hovered) != null) tooltip = this.inventory.getStack(hovered).getItem();
        if (showPalette()) {
            Item fromPalette = renderPalette(mx, my, pad);
            if (fromPalette != null) tooltip = fromPalette;
        }

        for (Button b : this.buttons) b.render(mx, my);

        if (this.cursor != null) {
            Gui.drawStack(this.cursor, mx - ICON / 2.0F, my - ICON / 2.0F, ICON);
        } else if (tooltip != null) {
            renderTooltip(tooltip.getName(), mx, my);
        }
    }

    /** Draws the palette and returns the item under the mouse, if any. */
    private Item renderPalette(int mx, int my, float pad) {
        List<Item> items = paletteItems();
        this.scroll = Math.min(this.scroll, maxScroll());
        float px = panelX(), py = paletteY(), pw = panelW(), ph = paletteH();

        // Tinted blue so it reads as "creative", not part of your inventory
        com.mojang.rubydung.gui.Gui.fill(px, py, pw, ph, PALETTE);
        com.mojang.rubydung.gui.Gui.border(px, py, pw, ph, 2, PALETTE_EDGE);
        // Holding a stack over the palette: red outline means "drop here to delete"
        boolean deleting = this.cursor != null && inPalette(mx, my);
        if (deleting) com.mojang.rubydung.gui.Gui.border(px, py, pw, ph, 3, DELETE_EDGE);
        Font.draw(deleting ? "Drop here to delete" : "All items", px + PAD, py + PAD, 2, deleting ? 0x801010 : 0x202840);

        int hovered = this.cursor == null ? paletteIndexAt(mx, my) : -1;
        for (int row = 0; row < PALETTE_ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                float sx = px + PAD + col * SLOT, sy = py + PAD + TITLE + row * SLOT;
                com.mojang.rubydung.gui.Gui.fill(sx + 2, sy + 2, SLOT - 4, SLOT - 4, PALETTE_SLOT);
                int index = (row + this.scroll) * COLS + col;
                if (index >= items.size()) continue;
                if (index == hovered) com.mojang.rubydung.gui.Gui.fill(sx + 2, sy + 2, SLOT - 4, SLOT - 4, HOVER);
                Gui.drawStack(new ItemStack(items.get(index), 1), sx + pad, sy + pad, ICON);
            }
        }

        // Scrollbar in the right padding, only when there is more than fits
        int max = maxScroll();
        if (max > 0) {
            float trackX = px + pw - PAD + 3, trackY = py + PAD + TITLE, trackH = PALETTE_ROWS * SLOT;
            float thumbH = trackH * PALETTE_ROWS / (float) paletteRows();
            float thumbY = trackY + (trackH - thumbH) * this.scroll / max;
            com.mojang.rubydung.gui.Gui.fill(trackX, trackY, 5, trackH, 0x99334066);
            com.mojang.rubydung.gui.Gui.fill(trackX, thumbY, 5, thumbH, 0xE6FFFFFF);
        }
        return hovered >= 0 ? items.get(hovered) : null;
    }

    private void renderTooltip(String text, int mx, int my) {
        int w = Font.width(text, 2) + 12, h = Font.GLYPH_HEIGHT * 2 + 10;
        float x = Math.min(mx + 14, this.width - w - 2), y = Math.max(2, my - h - 4);
        com.mojang.rubydung.gui.Gui.fill(x, y, w, h, 0xF0100010);
        com.mojang.rubydung.gui.Gui.border(x, y, w, h, 2, 0xFF5000A0);
        Font.draw(text, x + 6, y + 5, 2, 0xFFFFFF);
    }
}
