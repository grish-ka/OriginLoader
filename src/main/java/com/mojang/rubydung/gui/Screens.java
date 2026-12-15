package com.mojang.rubydung.gui;

import com.mojang.rubydung.event.OriginEvents;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

/** Which screen is open. Only one screen is open at a time; null means the player is in the game. */
public final class Screens {
    private static Screen current;

    private Screens() {}

    public static Screen current() {
        return current;
    }

    public static boolean isOpen() {
        return current != null;
    }

    /**
     * Opens a screen, replacing the current one. Frees the mouse, runs the screen's {@code init()},
     * then fires screen-open listeners so mods can add buttons. Must be called on the game thread.
     */
    public static void open(Screen screen) {
        if (screen == null) {
            close();
            return;
        }
        if (current != null) current.onClose();
        current = screen;
        screen.setup(Display.getDisplayMode().getWidth(), Display.getDisplayMode().getHeight());
        OriginEvents.fireScreenOpen(screen);
        if (Mouse.isCreated()) Mouse.setGrabbed(false);
        if (Keyboard.isCreated()) Keyboard.enableRepeatEvents(true); // holding a key repeats in text fields
    }

    /** Closes the current screen and returns to the game, grabbing the mouse again. */
    public static void close() {
        if (current == null) return;
        Screen old = current;
        current = null;
        old.onClose();
        if (Mouse.isCreated()) Mouse.setGrabbed(true);
        if (Keyboard.isCreated()) Keyboard.enableRepeatEvents(false);
    }
}
