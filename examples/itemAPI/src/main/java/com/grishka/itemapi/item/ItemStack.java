package com.grishka.itemapi.item;

/** A number of one item. A stack with no item or a count of 0 or less is empty. */
public class ItemStack {
    private final Item item;
    private int count;

    public ItemStack(Item item) {
        this(item, 1);
    }

    public ItemStack(Item item, int count) {
        this.item = item;
        this.count = count;
    }

    public Item getItem() {
        return this.item;
    }

    public int getCount() {
        return this.count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public void grow(int n) {
        this.count += n;
    }

    public void shrink(int n) {
        this.count -= n;
    }

    public boolean isEmpty() {
        return this.item == null || this.count <= 0;
    }

    public int getMaxStackSize() {
        return this.item == null ? 0 : this.item.getMaxStackSize();
    }

    /** True if both stacks hold the same item, so they can merge. */
    public boolean isSameItem(ItemStack other) {
        return other != null && !isEmpty() && !other.isEmpty() && this.item == other.item;
    }

    /** Takes up to {@code n} items off this stack into a new stack. */
    public ItemStack split(int n) {
        int taken = Math.max(0, Math.min(n, this.count));
        this.count -= taken;
        return new ItemStack(this.item, taken);
    }

    /**
     * Moves as many items from {@code other} into this stack as fit under the max stack size.
     * {@code other} shrinks by that amount. Returns how many items are left in {@code other}.
     */
    public int merge(ItemStack other) {
        if (other == null || other.isEmpty()) return 0;
        if (!isSameItem(other)) return other.count;
        int moved = Math.max(0, Math.min(other.count, getMaxStackSize() - this.count));
        this.count += moved;
        other.count -= moved;
        return other.count;
    }

    public ItemStack copy() {
        return new ItemStack(this.item, this.count);
    }

    @Override
    public String toString() {
        return this.count + "x " + this.item;
    }
}
