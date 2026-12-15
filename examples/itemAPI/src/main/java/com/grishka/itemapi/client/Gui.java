package com.grishka.itemapi.client;

import com.grishka.itemapi.block.BlockItem;
import com.grishka.itemapi.item.Item;
import com.grishka.itemapi.item.ItemStack;
import com.mojang.rubydung.ModLoader;
import org.lwjgl.opengl.GL11;

/**
 * Item drawing for the HUD pass and screens (screen pixels, origin top-left): {@link #drawStack},
 * {@link #drawIcon}, {@link #drawCube}. For rectangles and text use the engine's
 * {@link com.mojang.rubydung.gui.Gui} and {@link com.mojang.rubydung.gui.Font}.
 */
public final class Gui {
    private static final float CELL = 1.0F / 16.0F;
    // A hair inside the cell, like Tile.render, so neighbouring atlas cells don't bleed in
    private static final float CELL_INSET = 0.0624375F;

    private Gui() {}

    public static void fillRect(float x, float y, float w, float h, float r, float g, float b, float a) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x, y + h);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x + w, y);
        GL11.glEnd();
    }

    /** An outline of thickness {@code t} drawn inside the rectangle. */
    public static void border(float x, float y, float w, float h, float t, float r, float g, float b, float a) {
        fillRect(x, y, w, t, r, g, b, a);
        fillRect(x, y + h - t, w, t, r, g, b, a);
        fillRect(x, y + t, t, h - 2 * t, r, g, b, a);
        fillRect(x + w - t, y + t, t, h - 2 * t, r, g, b, a);
    }

    /** Draws a stack's icon in a {@code size} x {@code size} box, with its count when above 1. */
    public static void drawStack(ItemStack stack, float x, float y, float size) {
        if (stack == null || stack.isEmpty()) return;
        Item item = stack.getItem();
        if (!item.hasIcon()) {
            // Missing-texture checker
            float half = size / 2;
            fillRect(x, y, size, size, 0.0F, 0.0F, 0.0F, 1.0F);
            fillRect(x, y, half, half, 1.0F, 0.0F, 1.0F, 1.0F);
            fillRect(x + half, y + half, half, half, 1.0F, 0.0F, 1.0F, 1.0F);
        } else if (item instanceof BlockItem) {
            drawCube(item.getIconU(), item.getIconV(), x, y, size);
        } else {
            drawIcon(item.getIconU(), item.getIconV(), x, y, size);
        }
        if (stack.getCount() > 1) {
            // Bottom-right corner, in the engine font
            String count = Integer.toString(stack.getCount());
            com.mojang.rubydung.gui.Font.drawShadow(count, x + size + 2 - com.mojang.rubydung.gui.Font.width(count, 2),
                y + size + 2 - com.mojang.rubydung.gui.Font.GLYPH_HEIGHT * 2, 2, 0xFFFFFF);
        }
    }

    /** A flat atlas cell. */
    public static void drawIcon(int u, int v, float x, float y, float size) {
        float u0 = u * CELL, v0 = v * CELL, u1 = u0 + CELL_INSET, v1 = v0 + CELL_INSET;
        bindAtlas();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(u0, v0); GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(u0, v1); GL11.glVertex2f(x, y + size);
        GL11.glTexCoord2f(u1, v1); GL11.glVertex2f(x + size, y + size);
        GL11.glTexCoord2f(u1, v0); GL11.glVertex2f(x + size, y);
        GL11.glEnd();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
    }

    /** An isometric cube with the atlas cell on its three visible faces, shaded like the world. */
    public static void drawCube(int u, int v, float x, float y, float size) {
        float u0 = u * CELL, v0 = v * CELL, u1 = u0 + CELL_INSET, v1 = v0 + CELL_INSET;
        float cx = x + size / 2, s = size, q = size / 4, h = size / 2;
        bindAtlas();
        GL11.glBegin(GL11.GL_QUADS);
        // top
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glTexCoord2f(u0, v0); GL11.glVertex2f(cx, y);
        GL11.glTexCoord2f(u0, v1); GL11.glVertex2f(x, y + q);
        GL11.glTexCoord2f(u1, v1); GL11.glVertex2f(cx, y + h);
        GL11.glTexCoord2f(u1, v0); GL11.glVertex2f(x + s, y + q);
        // left
        GL11.glColor4f(0.8F, 0.8F, 0.8F, 1.0F);
        GL11.glTexCoord2f(u0, v0); GL11.glVertex2f(x, y + q);
        GL11.glTexCoord2f(u0, v1); GL11.glVertex2f(x, y + 3 * q);
        GL11.glTexCoord2f(u1, v1); GL11.glVertex2f(cx, y + s);
        GL11.glTexCoord2f(u1, v0); GL11.glVertex2f(cx, y + h);
        // right
        GL11.glColor4f(0.6F, 0.6F, 0.6F, 1.0F);
        GL11.glTexCoord2f(u0, v0); GL11.glVertex2f(cx, y + h);
        GL11.glTexCoord2f(u0, v1); GL11.glVertex2f(cx, y + s);
        GL11.glTexCoord2f(u1, v1); GL11.glVertex2f(x + s, y + 3 * q);
        GL11.glTexCoord2f(u1, v0); GL11.glVertex2f(x + s, y + q);
        GL11.glEnd();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void bindAtlas() {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, ModLoader.terrainTextureId);
    }
}
