package com.grishka.claudebridge;

import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.event.OriginEvents;
import com.mojang.rubydung.gui.Font;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * Claude Bridge: lets Claude Code (or any local program) see and play the game through a small
 * HTTP server on 127.0.0.1. Off until you press F8 in the game, or start the game with
 * {@code -Dclaudebridge=on}. Every request needs the token from
 * {@code .minecraft/config/claudebridge.token}, which changes each time the bridge starts.
 *
 * <p>Options: {@code -Dclaudebridge.port=25580}; {@code -Dclaudebridge.nograb=true} leaves the
 * mouse free while playing, so the game doesn't take over the mouse on a shared desktop.
 */
public class ClaudeBridgeMod {
    public static final String VERSION = "0.1.0";

    private static BridgeServer server;
    private static final Actions ACTIONS = new Actions();
    private static final boolean NO_GRAB = Boolean.getBoolean("claudebridge.nograb");

    public static void init() {
        OriginLogger.LOGGER.info("[claudebridge] Claude Bridge " + VERSION + " (F8 turns it on or off)");

        OriginEvents.registerTick(() -> {
            if (NO_GRAB && Mouse.isCreated() && Mouse.isGrabbed()) Mouse.setGrabbed(false);
            ACTIONS.tick();
        });
        OriginEvents.registerKeyListener((key, down) -> {
            if (key == Keyboard.KEY_F8 && down) {
                toggle();
                return true;
            }
            return false;
        });
        OriginEvents.registerHudRenderer((w, h, a) -> {
            if (server == null) return;
            String line = "Claude bridge on :" + server.port();
            String doing = ACTIONS.doing();
            if (doing != null) line = "Claude: " + doing;
            Font.drawShadow(Font.trim(line, w / 2, 2), w - 10 - Math.min(Font.width(line, 2), w / 2), 10, 2, 0xFFB070);
        });

        OriginEvents.registerPostInit(ACTIONS::hookChat);

        if ("on".equalsIgnoreCase(System.getProperty("claudebridge"))) start();
    }

    private static synchronized void toggle() {
        if (server == null) start();
        else stop();
    }

    private static synchronized void start() {
        if (server != null) return;
        int port = Integer.getInteger("claudebridge.port", 25580);
        try {
            server = new BridgeServer(port, ACTIONS);
            OriginLogger.LOGGER.info("[claudebridge] Listening on 127.0.0.1:" + port + ", token in " + server.tokenFile());
        } catch (Exception e) {
            OriginLogger.LOGGER.warning("[claudebridge] Could not start on port " + port + ": " + e);
            server = null;
        }
    }

    private static synchronized void stop() {
        if (server == null) return;
        server.stop();
        server = null;
        ACTIONS.cancelAll("The bridge was turned off");
        OriginLogger.LOGGER.info("[claudebridge] Stopped");
    }
}
