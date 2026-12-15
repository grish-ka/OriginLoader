package com.mojang.rubydung.event;

/**
 * Draws extra things into the 3D world, after the level and before the HUD. The modelview is the
 * camera's, so coordinates are world blocks. Depth test is on, culling, fog, texturing and blending
 * are off; set what you need and leave it as you found it.
 */
@FunctionalInterface
public interface WorldRenderListener {
    void renderWorld(float partialTick);
}
