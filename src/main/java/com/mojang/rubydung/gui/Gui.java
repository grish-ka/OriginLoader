package com.mojang.rubydung.gui;

import org.lwjgl.opengl.GL11;

/** 2D drawing helpers for screens and HUDs (screen pixels, origin top-left). Colours are 0xAARRGGBB. */
public final class Gui {
    private Gui() {}

    public static void fill(float x, float y, float w, float h, int argb) {
        gradient(x, y, w, h, argb, argb);
    }

    /** A rectangle shading from {@code top} to {@code bottom}. */
    public static void gradient(float x, float y, float w, float h, int top, int bottom) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_QUADS);
        color(top);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x, y);
        color(bottom);
        GL11.glVertex2f(x, y + h);
        GL11.glVertex2f(x + w, y + h);
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** An outline of thickness {@code t} inside the rectangle. */
    public static void border(float x, float y, float w, float h, float t, int argb) {
        fill(x, y, w, t, argb);
        fill(x, y + h - t, w, t, argb);
        fill(x, y + t, t, h - 2 * t, argb);
        fill(x + w - t, y + t, t, h - 2 * t, argb);
    }

    private static void color(int argb) {
        GL11.glColor4f((argb >> 16 & 0xFF) / 255.0F, (argb >> 8 & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F, (argb >>> 24) / 255.0F);
    }
}
