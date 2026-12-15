package com.mojang.rubydung.event;

import com.mojang.rubydung.gui.Screen;

/**
 * Called whenever a screen opens, after its {@code init()} has laid out its buttons. Check the type
 * ({@code screen instanceof TitleScreen}) and call {@code screen.addButton(...)} to extend it.
 */
@FunctionalInterface
public interface ScreenOpenListener {
    void onScreenOpen(Screen screen);
}
