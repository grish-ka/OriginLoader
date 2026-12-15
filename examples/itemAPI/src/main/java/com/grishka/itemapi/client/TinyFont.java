package com.grishka.itemapi.client;

/**
 * 3x5 pixel digits drawn as quads, from before the engine had a font.
 *
 * @deprecated itemAPI now draws counts with {@link com.mojang.rubydung.gui.Font}; kept so mods using it still load.
 */
@Deprecated
public final class TinyFont {
    private static final String[] DIGITS = {
        "111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
        "111100111001111", "111100111101111", "111001001001001", "111101111101111", "111101111001111",
    };
    public static final int GLYPH_W = 3;
    public static final int GLYPH_H = 5;

    private TinyFont() {}

    /** Width in screen pixels of {@code n} drawn at {@code scale}. */
    public static float width(int n, float scale) {
        int len = Integer.toString(n).length();
        return (len * (GLYPH_W + 1) - 1) * scale;
    }

    /** Draws a non-negative number so its bottom-right corner sits at (right, bottom), with a shadow. */
    public static void drawNumber(int n, float right, float bottom, float scale) {
        String text = Integer.toString(Math.max(0, n));
        float x = right - width(n, scale);
        float y = bottom - GLYPH_H * scale;
        draw(text, x + scale, y + scale, scale, 0.15F, 0.15F, 0.15F);
        draw(text, x, y, scale, 1.0F, 1.0F, 1.0F);
    }

    private static void draw(String text, float x, float y, float scale, float r, float g, float b) {
        for (int c = 0; c < text.length(); c++) {
            String bits = DIGITS[text.charAt(c) - '0'];
            float gx = x + c * (GLYPH_W + 1) * scale;
            for (int i = 0; i < bits.length(); i++) {
                if (bits.charAt(i) == '1') {
                    Gui.fillRect(gx + (i % GLYPH_W) * scale, y + (i / GLYPH_W) * scale, scale, scale, r, g, b, 1.0F);
                }
            }
        }
    }
}
