package com.grishka.fly;

import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.Player;
import com.mojang.rubydung.RubyDung;
import com.mojang.rubydung.event.OriginEvents;
import com.mojang.rubydung.gui.Screens;
import org.lwjgl.input.Keyboard;

/**
 * Flying: double-tap space to start or stop. While flying there is no gravity; hold space to go up,
 * Left Shift to go down, and move with WASD at about twice walking speed. Landing on the ground
 * stops flying.
 */
public class FlyMod {
    public static final String VERSION = "1.0.0";
    /** A second space press within this many ticks of the first toggles flying. */
    private static final int DOUBLE_TAP_TICKS = 15;
    private static final float VERTICAL_SPEED = 0.15F;
    /** Horizontal push per tick while flying (walking on the ground uses 0.02). */
    private static final float FLY_PUSH = 0.03F;

    private static boolean flying;
    private static int ticks;
    private static int lastSpaceTick = -1000;
    /** Ticks since flying started; landing only stops it after the take-off. */
    private static int flyTicks;

    public static void init() {
        OriginLogger.LOGGER.info("[fly] v" + VERSION + " starting");
        OriginEvents.registerKeyListener(FlyMod::onKey);
        OriginEvents.registerTick(FlyMod::tick);
    }

    public static boolean isFlying() {
        return flying;
    }

    public static void setFlying(boolean on) {
        flying = on;
        flyTicks = 0;
    }

    private static boolean onKey(int key, boolean down) {
        if (key != Keyboard.KEY_SPACE || !down || Screens.isOpen()) return false;
        if (ticks - lastSpaceTick <= DOUBLE_TAP_TICKS) {
            setFlying(!flying);
            lastSpaceTick = -1000;
        } else {
            lastSpaceTick = ticks;
        }
        return false; // the game still sees the press, so the first tap jumps as usual
    }

    private static boolean key(int key) {
        return !OriginEvents.isInputCaptured() && !Screens.isOpen() && Keyboard.isKeyDown(key);
    }

    private static void tick() {
        ticks++;
        RubyDung game = RubyDung.getInstance();
        Player p = game == null ? null : game.getPlayer();
        if (p == null || !flying) return;
        flyTicks++;
        if (p.onGround && flyTicks > 10 && !key(Keyboard.KEY_SPACE)) {
            flying = false;
            return;
        }
        float vy = 0.0F;
        if (key(Keyboard.KEY_SPACE)) vy += VERTICAL_SPEED;
        if (key(Keyboard.KEY_LSHIFT)) vy -= VERTICAL_SPEED;
        // The next player tick subtracts 0.005 gravity before moving: add it back so we hover
        p.yd = vy + 0.005F;
        float xa = 0.0F, za = 0.0F;
        if (key(Keyboard.KEY_W) || key(Keyboard.KEY_UP)) za--;
        if (key(Keyboard.KEY_S) || key(Keyboard.KEY_DOWN)) za++;
        if (key(Keyboard.KEY_A) || key(Keyboard.KEY_LEFT)) xa--;
        if (key(Keyboard.KEY_D) || key(Keyboard.KEY_RIGHT)) xa++;
        if (xa != 0.0F || za != 0.0F) p.moveRelative(xa, za, FLY_PUSH);
    }
}
