package com.grishka.originmp.client;

import com.mojang.rubydung.gui.Font;
import com.mojang.rubydung.gui.Gui;
import com.mojang.rubydung.gui.Screens;
import java.util.ArrayList;
import java.util.List;

/** Chat lines in the bottom-left corner: recent ones fade out after 10 s; all show while typing. */
public final class ChatHud {
    private static final int SCALE = 2;
    private static final int WRAP_WIDTH = 560;
    private static final int MAX_LINES = 100;
    private static final long VISIBLE_MS = 10_000;

    private record Line(String text, long time) {}

    private static final List<Line> LINES = new ArrayList<>();

    private ChatHud() {}

    /** Adds a message, wrapped to the chat width. Game thread only. */
    public static void add(String message) {
        long now = System.currentTimeMillis();
        for (String line : wrap(message)) LINES.add(new Line(line, now));
        while (LINES.size() > MAX_LINES) LINES.remove(0);
    }

    public static void clear() {
        LINES.clear();
    }

    public static void render(int width, int height) {
        if (LINES.isEmpty()) return;
        boolean typing = Screens.current() instanceof ChatScreen;
        int lineH = Font.LINE_HEIGHT * SCALE;
        int bottom = height - (typing ? 52 : 110); // above the chat box, or above a hotbar
        int maxShown = typing ? 14 : 8;
        long now = System.currentTimeMillis();

        int shown = 0;
        for (int i = LINES.size() - 1; i >= 0 && shown < maxShown; i--) {
            Line line = LINES.get(i);
            if (!typing && now - line.time() > VISIBLE_MS) break;
            float y = bottom - (shown + 1) * lineH;
            Gui.fill(6, y - 2, WRAP_WIDTH + 8, lineH, 0x70000000);
            Font.drawShadow(line.text(), 10, y, SCALE, 0xFFFFFF);
            shown++;
        }
    }

    private static List<String> wrap(String text) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (Font.width(candidate, SCALE) <= WRAP_WIDTH) {
                line.setLength(0);
                line.append(candidate);
                continue;
            }
            if (line.length() > 0) out.add(line.toString());
            line.setLength(0);
            // A single word longer than the line: cut it
            while (Font.width(word, SCALE) > WRAP_WIDTH) {
                int cut = word.length();
                while (cut > 1 && Font.width(word.substring(0, cut), SCALE) > WRAP_WIDTH) cut--;
                out.add(word.substring(0, cut));
                word = word.substring(cut);
            }
            line.append(word);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
}
