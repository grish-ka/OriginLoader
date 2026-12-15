package com.mojang.rubydung.event;

/** Receives every mouse event before the engine handles it. */
public interface MouseListener {
    /**
     * @param button 0 = left, 1 = right, 2 = middle
     * @param down   true on press, false on release
     * @param x      cursor x in screen pixels, origin top-left
     * @param y      cursor y in screen pixels, origin top-left
     * @return true to consume the event, so later listeners and the engine don't see it
     */
    default boolean onButton(int button, boolean down, int x, int y) {
        return false;
    }

    /**
     * @param delta wheel movement; positive is away from the user
     * @return true to consume the event
     */
    default boolean onWheel(int delta) {
        return false;
    }
}
