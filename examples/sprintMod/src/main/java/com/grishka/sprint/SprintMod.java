package com.grishka.sprint;

import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.Player;
import com.mojang.rubydung.RubyDung;
import com.mojang.rubydung.event.OriginEvents;
import com.mojang.rubydung.gui.Screens;
import org.lwjgl.input.Keyboard;

/**
 * Sprinting: hold Left Ctrl while walking forward, or double-tap W (sprint lasts until you let go
 * of W). Each tick it adds a second push forward on top of the game's own, about 1.6x the speed.
 */
public class SprintMod {
    public static final String VERSION = "1.0.0";
    /** Extra forward push per tick, on top of the game's 0.02 (ground) and 0.005 (air). */
    private static final float EXTRA_GROUND = 0.012F, EXTRA_AIR = 0.003F;
    /** A second W press within this many ticks of the first starts a sprint. */
    private static final int DOUBLE_TAP_TICKS = 15;

    private static boolean wasForward;
    private static int sinceForwardRelease = 1000;
    private static boolean tapSprint;

    public static void init() {
        OriginLogger.LOGGER.info("[sprint] v" + VERSION + " starting");
        OriginEvents.registerTick(SprintMod::tick);
    }

    private static boolean key(int key) {
        return !OriginEvents.isInputCaptured() && !Screens.isOpen() && Keyboard.isKeyDown(key);
    }

    private static void tick() {
        RubyDung game = RubyDung.getInstance();
        Player p = game == null ? null : game.getPlayer();
        if (p == null) return;
        boolean forward = key(Keyboard.KEY_W) || key(Keyboard.KEY_UP);
        if (forward && !wasForward) tapSprint = sinceForwardRelease <= DOUBLE_TAP_TICKS;
        if (!forward) {
            if (wasForward) sinceForwardRelease = 0;
            else sinceForwardRelease++;
            tapSprint = false;
        }
        wasForward = forward;
        if (forward && (tapSprint || key(Keyboard.KEY_LCONTROL))) {
            p.moveRelative(0.0F, -1.0F, p.onGround ? EXTRA_GROUND : EXTRA_AIR);
        }
    }
}
