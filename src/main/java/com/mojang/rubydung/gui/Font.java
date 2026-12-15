package com.mojang.rubydung.gui;

import org.lwjgl.opengl.GL11;

/**
 * The engine's built-in 5x7 pixel font, drawn as quads (no texture needed). Covers printable ASCII;
 * anything else draws as '?'. Glyphs are proportional, and {@code scale} multiplies every pixel.
 */
public final class Font {
    /** Pixel height of a line of text at scale 1, including spacing below. */
    public static final int LINE_HEIGHT = 9;
    public static final int GLYPH_HEIGHT = 7;

    // Printable ASCII 32..126; 7 rows per glyph, 2 hex digits per row, bit 4 = leftmost column.
    private static final String DATA =
          "00000000000000" + "04040404040004" + "0A0A0000000000" + "0A0A1F0A1F0A0A" // space ! " #
        + "040F140E051E04" + "18190204081303" + "0C12140815120D" + "04040000000000" // $ % & '
        + "02040808080402" + "08040202020408" + "0004150E150400" + "0004041F040400" // ( ) * +
        + "00000000060408" + "0000001F000000" + "00000000000C0C" + "00010204081000" // , - . /
        + "0E11131519110E" + "040C040404040E" + "0E11010204081F" + "1F02040201110E" // 0 1 2 3
        + "02060A121F0202" + "1F101E0101110E" + "0608101E11110E" + "1F010204080808" // 4 5 6 7
        + "0E11110E11110E" + "0E11110F01020C" + "000C0C000C0C00" + "000C0C000C0408" // 8 9 : ;
        + "02040810080402" + "00001F001F0000" + "08040201020408" + "0E110102040004" // < = > ?
        + "0E11010D15150E" + "0E1111111F1111" + "1E11111E11111E" + "0E11101010110E" // @ A B C
        + "1C12111111121C" + "1F10101E10101F" + "1F10101E101010" + "0E11101711110F" // D E F G
        + "1111111F111111" + "0E04040404040E" + "0702020202120C" + "11121418141211" // H I J K
        + "1010101010101F" + "111B1515111111" + "11111915131111" + "0E11111111110E" // L M N O
        + "1E11111E101010" + "0E11111115120D" + "1E11111E141211" + "0F10100E01011E" // P Q R S
        + "1F040404040404" + "1111111111110E" + "11111111110A04" + "1111111515150A" // T U V W
        + "11110A040A1111" + "1111110A040404" + "1F01020408101F" + "0E08080808080E" // X Y Z [
        + "00100804020100" + "0E02020202020E" + "040A1100000000" + "0000000000001F" // \ ] ^ _
        + "08040200000000" + "00000E010F110F" + "1010161911111E" + "00000E1010110E" // ` a b c
        + "01010D1311110F" + "00000E111F100E" + "0609081C080808" + "000F11110F010E" // d e f g
        + "10101619111111" + "04000C0404040E" + "0200060202120C" + "10101214181412" // h i j k
        + "0C04040404040E" + "00001A15151111" + "00001619111111" + "00000E1111110E" // l m n o
        + "00001E111E1010" + "00000D130F0101" + "00001619101010" + "00000E100E011E" // p q r s
        + "08081C08080906" + "0000111111130D" + "00001111110A04" + "0000111115150A" // t u v w
        + "0000110A040A11" + "000011110F010E" + "00001F0204081F" // x y z
        + "02040408040402" + "04040404040404" + "08040402040408" + "00000815020000"; // { | } ~

    private static final int[][] ROWS = new int[95][7];
    private static final int[] LEFT = new int[95];
    private static final int[] WIDTH = new int[95];

    static {
        for (int g = 0; g < 95; g++) {
            int minCol = 5, maxCol = -1;
            for (int r = 0; r < 7; r++) {
                int bits = Integer.parseInt(DATA.substring(g * 14 + r * 2, g * 14 + r * 2 + 2), 16);
                ROWS[g][r] = bits;
                for (int c = 0; c < 5; c++) {
                    if ((bits & (0x10 >> c)) != 0) {
                        minCol = Math.min(minCol, c);
                        maxCol = Math.max(maxCol, c);
                    }
                }
            }
            LEFT[g] = maxCol < 0 ? 0 : minCol;
            WIDTH[g] = maxCol < 0 ? 3 : maxCol - minCol + 1; // space is 3 wide
        }
    }

    private Font() {}

    private static int glyph(char ch) {
        return ch >= 32 && ch <= 126 ? ch - 32 : '?' - 32;
    }

    /** Width in screen pixels of {@code text} at {@code scale}. */
    public static int width(String text, int scale) {
        int w = 0;
        for (int i = 0; i < text.length(); i++) {
            w += (WIDTH[glyph(text.charAt(i))] + 1) * scale;
        }
        return Math.max(0, w - scale);
    }

    /** Draws text with its top-left at (x, y). {@code rgb} is 0xRRGGBB. */
    public static void draw(String text, float x, float y, int scale, int rgb) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, 1.0F);
        GL11.glBegin(GL11.GL_QUADS);
        float cx = x;
        for (int i = 0; i < text.length(); i++) {
            int g = glyph(text.charAt(i));
            for (int r = 0; r < 7; r++) {
                int bits = ROWS[g][r];
                for (int c = 0; c < 5; c++) {
                    if ((bits & (0x10 >> c)) == 0) continue;
                    float px = cx + (c - LEFT[g]) * scale, py = y + r * scale;
                    GL11.glVertex2f(px, py);
                    GL11.glVertex2f(px, py + scale);
                    GL11.glVertex2f(px + scale, py + scale);
                    GL11.glVertex2f(px + scale, py);
                }
            }
            cx += (WIDTH[g] + 1) * scale;
        }
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Draws text with a dark drop shadow, the usual style on top of the world. */
    public static void drawShadow(String text, float x, float y, int scale, int rgb) {
        int shadow = (rgb & 0xFCFCFC) >> 2;
        draw(text, x + scale, y + scale, scale, shadow);
        draw(text, x, y, scale, rgb);
    }

    /** Draws shadowed text centred on {@code centerX}. */
    public static void drawCentered(String text, float centerX, float y, int scale, int rgb) {
        drawShadow(text, centerX - width(text, scale) / 2.0F, y, scale, rgb);
    }

    /** Cuts text to fit {@code maxWidth} pixels, ending in "..." when shortened. */
    public static String trim(String text, int maxWidth, int scale) {
        if (width(text, scale) <= maxWidth) return text;
        String dots = "...";
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + dots, scale) > maxWidth) end--;
        return text.substring(0, end) + dots;
    }
}
