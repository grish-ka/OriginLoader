package com.mojang.rubydung.event;

/**
 * Called every game tick (60 a second), also while a menu has paused the game. Good for network
 * code and timers; check {@code Screens.current()} if you only want to act while playing.
 */
@FunctionalInterface
public interface TickListener {
    void tick();
}
