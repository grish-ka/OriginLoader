package com.mojang.rubydung.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Lets mods extend the built-in menus. Call these from your mod's {@code init()}.
 *
 * <pre>{@code
 * Menus.addTitleButton("My Mod Settings", () -> Screens.open(new MySettingsScreen()));
 * Menus.addPauseButton("Teleport Home", MyMod::goHome);
 * Menus.addBrandingLine("MyMod 2.1");
 * }</pre>
 *
 * For anything else, register a screen-open listener with
 * {@code OriginEvents.registerScreenOpen} and add buttons to the screen directly.
 */
public final class Menus {
    /** A label and the action to run when its button is pressed. */
    public static final class Entry {
        public final String label;
        public final Runnable action;

        Entry(String label, Runnable action) {
            this.label = label;
            this.action = action;
        }
    }

    private static final List<Entry> TITLE = new CopyOnWriteArrayList<>();
    private static final List<Entry> PAUSE = new CopyOnWriteArrayList<>();
    private static final List<Supplier<String>> BRANDING = new CopyOnWriteArrayList<>();

    private Menus() {}

    /** Adds a button to the title screen, between Play and Mods. */
    public static void addTitleButton(String label, Runnable action) {
        TITLE.add(new Entry(label, action));
    }

    /** Adds a button to the pause menu, between Mods and Quit to Title. */
    public static void addPauseButton(String label, Runnable action) {
        PAUSE.add(new Entry(label, action));
    }

    /** Adds a line to the title screen's bottom-left corner text. */
    public static void addBrandingLine(String line) {
        BRANDING.add(() -> line);
    }

    /** Adds a corner line that is re-read every frame, for text that changes. */
    public static void addBrandingLine(Supplier<String> line) {
        BRANDING.add(line);
    }

    public static List<Entry> getTitleButtons() {
        return Collections.unmodifiableList(TITLE);
    }

    public static List<Entry> getPauseButtons() {
        return Collections.unmodifiableList(PAUSE);
    }

    /** The current text of every mod branding line (null lines are skipped). */
    public static List<String> getBrandingLines() {
        List<String> lines = new ArrayList<>();
        for (Supplier<String> s : BRANDING) {
            try {
                String line = s.get();
                if (line != null) lines.add(line);
            } catch (RuntimeException e) {
                lines.add("?");
            }
        }
        return lines;
    }
}
