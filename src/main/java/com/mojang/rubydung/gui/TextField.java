package com.mojang.rubydung.gui;

import org.lwjgl.input.Keyboard;

/**
 * A one-line text box. A screen owns it: call {@link #render}, pass clicks to {@link #mouseClicked}
 * and keys to {@link #keyPressed}. Accepts printable ASCII; Backspace deletes.
 */
public class TextField {
    public int x;
    public int y;
    public int width;
    public int height;
    public int maxLength = 64;
    public boolean focused;
    /** Grey text shown while the field is empty. */
    public String placeholder = "";
    private String text = "";

    public TextField(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public String getText() {
        return this.text;
    }

    public void setText(String text) {
        this.text = text == null ? "" : text.length() > this.maxLength ? text.substring(0, this.maxLength) : text;
    }

    public boolean isHovered(int mx, int my) {
        return mx >= this.x && my >= this.y && mx < this.x + this.width && my < this.y + this.height;
    }

    /** Focuses the field when clicked, unfocuses it when the click is elsewhere. */
    public void mouseClicked(int mx, int my, int button) {
        if (button == 0) this.focused = isHovered(mx, my);
    }

    /** Edits the text if focused. Returns true if the key was used. */
    public boolean keyPressed(int key, char character) {
        if (!this.focused) return false;
        if (key == Keyboard.KEY_BACK) {
            if (!this.text.isEmpty()) this.text = this.text.substring(0, this.text.length() - 1);
            return true;
        }
        if (character >= 32 && character <= 126 && this.text.length() < this.maxLength) {
            this.text += character;
            return true;
        }
        return false;
    }

    public void render() {
        Gui.fill(this.x, this.y, this.width, this.height, 0xE0000000);
        Gui.border(this.x, this.y, this.width, this.height, 2, this.focused ? 0xFFFFFFFF : 0xFF808080);
        int scale = 2;
        float textY = this.y + (this.height - Font.GLYPH_HEIGHT * scale) / 2.0F;
        int inner = this.width - 16;
        if (this.text.isEmpty() && !this.focused) {
            Font.draw(Font.trim(this.placeholder, inner, scale), this.x + 8, textY, scale, 0x707070);
            return;
        }
        // Show the end of the text when it is too long to fit
        String shown = this.text;
        while (!shown.isEmpty() && Font.width(shown + "_", scale) > inner) shown = shown.substring(1);
        boolean caret = this.focused && System.currentTimeMillis() / 500 % 2 == 0;
        Font.draw(shown + (caret ? "_" : ""), this.x + 8, textY, scale, 0xFFFFFF);
    }
}
