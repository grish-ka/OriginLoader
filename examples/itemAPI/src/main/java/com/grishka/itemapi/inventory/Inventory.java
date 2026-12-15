package com.grishka.itemapi.inventory;

import com.grishka.itemapi.item.ItemStack;

/** The player's 36 slots: 0-8 are the hotbar, 9-35 the main grid. Empty slots hold null. */
public class Inventory {
    public static final int SIZE = 36;
    public static final int HOTBAR_SIZE = 9;

    private final ItemStack[] slots = new ItemStack[SIZE];
    private int selected;

    public ItemStack getStack(int slot) {
        return this.slots[slot];
    }

    /** Puts a stack in a slot (an empty stack clears it) and returns what was there. */
    public ItemStack setStack(int slot, ItemStack stack) {
        ItemStack old = this.slots[slot];
        this.slots[slot] = stack == null || stack.isEmpty() ? null : stack;
        return old;
    }

    public int getSelectedSlot() {
        return this.selected;
    }

    public void setSelectedSlot(int slot) {
        if (slot >= 0 && slot < HOTBAR_SIZE) this.selected = slot;
    }

    /** Moves the selection by {@code delta} slots, wrapping around the hotbar. */
    public void scroll(int delta) {
        this.selected = Math.floorMod(this.selected + delta, HOTBAR_SIZE);
    }

    /** The stack in the selected hotbar slot, or null. */
    public ItemStack getSelectedStack() {
        return this.slots[this.selected];
    }

    /** Removes up to {@code n} items from the selected stack and clears the slot when it runs out. */
    public void consumeSelected(int n) {
        ItemStack stack = this.slots[this.selected];
        if (stack == null) return;
        stack.shrink(n);
        if (stack.isEmpty()) this.slots[this.selected] = null;
    }

    /**
     * Adds a stack: first into existing stacks of the same item (hotbar first), then into empty
     * slots. {@code stack} shrinks by what was added. Returns how many items did not fit.
     */
    public int add(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        for (int i = 0; i < SIZE && !stack.isEmpty(); i++) {
            ItemStack existing = this.slots[i];
            if (existing != null && existing.isSameItem(stack)) {
                existing.merge(stack);
            }
        }
        for (int i = 0; i < SIZE && !stack.isEmpty(); i++) {
            if (this.slots[i] == null) {
                this.slots[i] = stack.split(stack.getMaxStackSize());
            }
        }
        return Math.max(0, stack.getCount());
    }

    public void clear() {
        java.util.Arrays.fill(this.slots, null);
    }
}
