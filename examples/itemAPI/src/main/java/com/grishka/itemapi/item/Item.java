package com.grishka.itemapi.item;

import com.mojang.rubydung.TextureRegistry;
import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.Tile;

/**
 * An item type. Register one with {@link ItemRegistry} (or {@code ItemAPI.registerItem}); subclass it
 * to react to use, attack and block-break.
 *
 * <p>Icons come from the shared 16x16-cell terrain atlas: either {@link #setIcon(int, int)} for a
 * cell you already own, or {@link #setTexture(String, ClassLoader)} to bake a 16x16 PNG into a new
 * cell. Call {@code setTexture} from your mod's {@code init()}; the atlas is baked after that.
 */
public class Item {
    public static final int DEFAULT_MAX_STACK = 64;

    /** Namespaced id, e.g. {@code "itemapi:stick"}. */
    public final String id;
    private String name;
    private int numericId = -1;
    private int maxStackSize = DEFAULT_MAX_STACK;
    private int iconU = -1;
    private int iconV = -1;
    private String texturePath;

    public Item(String id, String name) {
        if (id == null || !id.matches("[A-Za-z0-9_.-]+:[A-Za-z0-9_./-]+")) {
            throw new IllegalArgumentException("Item id must look like \"modid:name\": " + id);
        }
        this.id = id;
        this.name = name;
    }

    public String getName() {
        return this.name;
    }

    public Item setName(String name) {
        this.name = name;
        return this;
    }

    /** Assigned by {@link ItemRegistry#register}; -1 before registration. */
    public int getNumericId() {
        return this.numericId;
    }

    void setNumericId(int numericId) {
        this.numericId = numericId;
    }

    public int getMaxStackSize() {
        return this.maxStackSize;
    }

    public Item setMaxStackSize(int maxStackSize) {
        if (maxStackSize < 1) throw new IllegalArgumentException("maxStackSize must be at least 1");
        this.maxStackSize = maxStackSize;
        return this;
    }

    /** Uses an existing atlas cell (column u, row v, each 0-15) as this item's icon. */
    public Item setIcon(int u, int v) {
        this.iconU = u;
        this.iconV = v;
        return this;
    }

    /** Bakes a 16x16 PNG from your jar into the terrain atlas and uses it as this item's icon. */
    public Item setTexture(String resourcePath, ClassLoader loader) {
        int[] slot = TextureRegistry.registerModTexture(resourcePath, loader);
        this.texturePath = resourcePath;
        return setIcon(slot[0], slot[1]);
    }

    public boolean hasIcon() {
        return this.iconU >= 0 && this.iconV >= 0;
    }

    public int getIconU() {
        return this.iconU;
    }

    public int getIconV() {
        return this.iconV;
    }

    public String getTexturePath() {
        return this.texturePath;
    }

    // ---- interaction callbacks; override to customize ----

    /**
     * The player used (left-clicked) with this item in hand while targeting a block. (x, y, z) is the
     * empty cell next to the targeted face, where a block would go. Block items place a block instead.
     */
    public void onUse(ItemStack stack, Level level, int x, int y, int z) {
    }

    /**
     * The player hit a block with this item in hand. Return false to stop the block from breaking.
     */
    public boolean onAttack(ItemStack stack, Level level, int x, int y, int z, Tile tile) {
        return true;
    }

    /** A block was broken while this item was in hand (after {@link #onAttack} allowed it). */
    public void onBlockBreak(ItemStack stack, Level level, int x, int y, int z, Tile tile) {
    }

    @Override
    public String toString() {
        return this.id;
    }
}
