package com.mojang.rubydung.gui;

import com.mojang.rubydung.OriginLogger;

/** A clickable button. Add it to a screen with {@link Screen#addButton}. */
public class Button {
    public static final int DEFAULT_WIDTH = 300;
    public static final int DEFAULT_HEIGHT = 40;

    public int x;
    public int y;
    public int width;
    public int height;
    public String label;
    public boolean enabled = true;
    public boolean visible = true;
    private final Runnable action;

    public Button(int x, int y, int width, int height, String label, Runnable action) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.label = label;
        this.action = action;
    }

    public boolean isHovered(int mx, int my) {
        return this.visible && mx >= this.x && my >= this.y && mx < this.x + this.width && my < this.y + this.height;
    }

    public void render(int mx, int my) {
        if (!this.visible) return;
        boolean hover = this.enabled && isHovered(mx, my);
        int top = !this.enabled ? 0xCC3A3A3A : hover ? 0xEE6A7FB0 : 0xDD555555;
        int bottom = !this.enabled ? 0xCC2A2A2A : hover ? 0xEE4A5F90 : 0xDD3A3A3A;
        Gui.gradient(this.x, this.y, this.width, this.height, top, bottom);
        Gui.border(this.x, this.y, this.width, this.height, 2, hover ? 0xFFFFFFFF : 0xFF111111);
        int scale = 2;
        String text = Font.trim(this.label, this.width - 16, scale);
        Font.drawCentered(text, this.x + this.width / 2.0F, this.y + (this.height - Font.GLYPH_HEIGHT * scale) / 2.0F,
            scale, !this.enabled ? 0x8A8A8A : hover ? 0xFFFFA0 : 0xE0E0E0);
    }

    /** Runs the action; an exception is logged instead of crashing the game. */
    public void press() {
        if (!this.enabled || this.action == null) return;
        try {
            this.action.run();
        } catch (RuntimeException e) {
            OriginLogger.LOGGER.warning("Button '" + this.label + "' failed: " + e);
            e.printStackTrace();
        }
    }
}
