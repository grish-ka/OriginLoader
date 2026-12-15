package com.mojang.rubydung.event;

import com.mojang.rubydung.OriginLogger;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Engine hooks for mods. Register listeners from your mod's {@code init()}. Listeners run in
 * registration order; an exception in one is logged and does not stop the others.
 */
public final class OriginEvents {
    private static final List<HudRenderListener> HUD = new CopyOnWriteArrayList<>();
    private static final List<KeyListener> KEYS = new CopyOnWriteArrayList<>();
    private static final List<MouseListener> MOUSE = new CopyOnWriteArrayList<>();
    private static final List<PostInitListener> POST_INIT = new CopyOnWriteArrayList<>();
    private static final List<BlockPlaceEvent.Listener> PLACE = new CopyOnWriteArrayList<>();
    private static final List<BlockBreakEvent.Listener> BREAK = new CopyOnWriteArrayList<>();
    private static final List<ScreenOpenListener> SCREEN_OPEN = new CopyOnWriteArrayList<>();
    private static final List<TickListener> TICK = new CopyOnWriteArrayList<>();
    private static final List<WorldRenderListener> WORLD_RENDER = new CopyOnWriteArrayList<>();

    private static volatile boolean inputCaptured;

    private OriginEvents() {}

    public static void registerHudRenderer(HudRenderListener l) { HUD.add(l); }
    public static void registerKeyListener(KeyListener l) { KEYS.add(l); }
    public static void registerMouseListener(MouseListener l) { MOUSE.add(l); }
    public static void registerPostInit(PostInitListener l) { POST_INIT.add(l); }
    public static void registerBlockPlace(BlockPlaceEvent.Listener l) { PLACE.add(l); }
    public static void registerBlockBreak(BlockBreakEvent.Listener l) { BREAK.add(l); }
    public static void registerScreenOpen(ScreenOpenListener l) { SCREEN_OPEN.add(l); }
    public static void registerTick(TickListener l) { TICK.add(l); }
    public static void registerWorldRender(WorldRenderListener l) { WORLD_RENDER.add(l); }

    /**
     * While true (for example while a mod's screen is open) the player doesn't move or turn and
     * world clicks are ignored. Key and mouse listeners still receive events.
     */
    public static void setInputCaptured(boolean captured) { inputCaptured = captured; }

    public static boolean isInputCaptured() { return inputCaptured; }

    // ---- dispatch, called by the engine ----

    public static void fireHud(int width, int height, float partialTick) {
        each(HUD, l -> l.renderHud(width, height, partialTick));
    }

    public static boolean fireKey(int key, boolean down) {
        for (KeyListener l : KEYS) {
            try {
                if (l.onKey(key, down)) return true;
            } catch (RuntimeException e) {
                log(e);
            }
        }
        return false;
    }

    public static boolean fireMouseButton(int button, boolean down, int x, int y) {
        for (MouseListener l : MOUSE) {
            try {
                if (l.onButton(button, down, x, y)) return true;
            } catch (RuntimeException e) {
                log(e);
            }
        }
        return false;
    }

    public static boolean fireMouseWheel(int delta) {
        for (MouseListener l : MOUSE) {
            try {
                if (l.onWheel(delta)) return true;
            } catch (RuntimeException e) {
                log(e);
            }
        }
        return false;
    }

    public static void fireTick() {
        each(TICK, TickListener::tick);
    }

    public static void fireWorldRender(float partialTick) {
        each(WORLD_RENDER, l -> l.renderWorld(partialTick));
    }

    public static void firePostInit() {
        each(POST_INIT, PostInitListener::postInit);
    }

    public static BlockPlaceEvent firePlace(BlockPlaceEvent event) {
        each(PLACE, l -> l.onBlockPlace(event));
        return event;
    }

    public static void fireScreenOpen(com.mojang.rubydung.gui.Screen screen) {
        each(SCREEN_OPEN, l -> l.onScreenOpen(screen));
    }

    public static BlockBreakEvent fireBreak(BlockBreakEvent event) {
        each(BREAK, l -> l.onBlockBreak(event));
        return event;
    }

    private static <T> void each(List<T> listeners, Consumer<T> call) {
        for (T l : listeners) {
            try {
                call.accept(l);
            } catch (RuntimeException e) {
                log(e);
            }
        }
    }

    private static void log(RuntimeException e) {
        OriginLogger.LOGGER.warning("Mod event listener failed: " + e);
        e.printStackTrace();
    }
}
