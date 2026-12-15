package com.mojang.rubydung.event;

/** Called once after every mod's {@code init()} has run and before the texture atlas is baked. */
@FunctionalInterface
public interface PostInitListener {
    void postInit();
}
