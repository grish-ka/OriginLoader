package com.mojang.rubydung.event;

/**
 * Draws 2D overlays after the world. When called, the projection is
 * {@code glOrtho(0, width, height, 0, -100, 100)} (origin top-left, y down), the modelview is identity,
 * depth test, fog and face culling are off, blending is on, and texturing is off. The engine restores
 * its own state afterwards.
 */
@FunctionalInterface
public interface HudRenderListener {
    void renderHud(int width, int height, float partialTick);
}
