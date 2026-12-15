package com.mojang.rubydung.event;

/** Receives every keyboard event before the engine handles it. */
@FunctionalInterface
public interface KeyListener {
    /**
     * @param key  an LWJGL {@code Keyboard.KEY_*} code
     * @param down true on press, false on release
     * @return true to consume the event, so later listeners and the engine don't see it
     */
    boolean onKey(int key, boolean down);
}
