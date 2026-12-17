package com.grishka.claudebridge;

import com.mojang.rubydung.Player;
import com.mojang.rubydung.RubyDung;
import com.mojang.rubydung.event.BlockBreakEvent;
import com.mojang.rubydung.event.BlockPlaceEvent;
import com.mojang.rubydung.event.OriginEvents;
import com.mojang.rubydung.gui.Screen;
import com.mojang.rubydung.gui.Screens;
import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.Tile;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/**
 * Everything the bridge does to the game, run on the game thread from the tick hook: queries
 * answered at once, and scripts of commands that may take many ticks (walking, waiting).
 */
final class Actions {
    /** Instant commands (set, fill, place...) run per tick before the script yields, so building is quick. */
    private static final int INSTANT_PER_TICK = 2000;
    private static final int MAX_FILL = 65536;
    private static final float REACH = 8.0F;

    private final Queue<Runnable> tasks = new ConcurrentLinkedQueue<>();
    private final Queue<Script> scripts = new ConcurrentLinkedQueue<>();
    private Script current;
    private volatile String doing;

    // ---------------------------------------------------------------- called from HTTP threads

    /** Runs {@code task} on the game thread and waits for its result. */
    <T> T call(Callable<T> task, int timeoutSeconds) throws Exception {
        CompletableFuture<T> f = new CompletableFuture<>();
        this.tasks.add(() -> {
            try {
                f.complete(task.call());
            } catch (Throwable t) {
                f.completeExceptionally(t);
            }
        });
        try {
            return f.get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException e) {
            if (e.getCause() instanceof Exception cause) throw cause;
            throw e;
        }
    }

    CompletableFuture<String> runScript(List<String> lines) {
        Script s = new Script(lines);
        this.scripts.add(s);
        return s.result;
    }

    /** What the current script is doing, for the HUD; null when idle. */
    String doing() {
        return this.doing;
    }

    void cancelAll(String why) {
        this.tasks.clear();
        Script s;
        while ((s = this.scripts.poll()) != null) s.result.complete("cancelled: " + why + "\n");
        // The current script is finished by the game thread on its next tick
        Script c = this.current;
        if (c != null) c.cancelled = why;
    }

    // ---------------------------------------------------------------- game thread

    void tick() {
        Runnable r;
        while ((r = this.tasks.poll()) != null) r.run();

        if (this.current == null) this.current = this.scripts.poll();
        Script s = this.current;
        if (s == null) {
            this.doing = null;
            return;
        }
        if (s.cancelled != null) {
            s.out.append("cancelled: ").append(s.cancelled).append('\n');
            finish(s);
            return;
        }
        int budget = INSTANT_PER_TICK;
        while (budget-- > 0) {
            if (s.step == null) {
                if (s.next >= s.lines.size()) {
                    finish(s);
                    return;
                }
                String line = s.lines.get(s.next++);
                this.doing = line;
                try {
                    s.step = start(line);
                } catch (RuntimeException e) {
                    s.out.append("error: ").append(line).append(": ").append(e.getMessage()).append('\n');
                    s.out.append("stopped; the lines after it did not run\n");
                    finish(s);
                    return;
                }
            }
            String done = s.step.tick();
            if (done == null) return; // still going: continue next tick
            s.out.append(done).append('\n');
            boolean timed = s.step.timed;
            s.step = null;
            if (timed) return; // a command that took ticks: give the game a tick before the next one
        }
    }

    private void finish(Script s) {
        s.result.complete(s.out.toString());
        this.current = null;
        this.doing = null;
    }

    private static final class Script {
        final List<String> lines;
        final CompletableFuture<String> result = new CompletableFuture<>();
        final StringBuilder out = new StringBuilder();
        int next;
        Step step;
        volatile String cancelled;

        Script(List<String> lines) {
            this.lines = lines;
        }
    }

    /** One command in progress. {@link #tick} returns null while it runs, then its result line. */
    private abstract static class Step {
        final boolean timed;

        Step(boolean timed) {
            this.timed = timed;
        }

        abstract String tick();

        static Step now(String result) {
            return new Step(false) {
                String tick() {
                    return result;
                }
            };
        }
    }

    private static RubyDung game() {
        return RubyDung.getInstance();
    }

    private Step start(String line) {
        String[] a = line.trim().split("\\s+");
        String cmd = a[0].toLowerCase(Locale.ROOT);
        Player p = game().getPlayer();
        Level level = game().getLevel();
        switch (cmd) {
            case "play": {
                Screen s = Screens.current();
                if (s == null) return Step.now("play: already in the game");
                Screens.close();
                return Step.now("play: closed " + s.getClass().getSimpleName());
            }
            case "quit": {
                game().quit();
                return Step.now("quit: closing the game");
            }
            case "look": {
                need(a, 3);
                p.yRot = f(a[1]);
                p.xRot = clampPitch(f(a[2]));
                return Step.now("look: yaw " + fmt(p.yRot) + " pitch " + fmt(p.xRot));
            }
            case "lookat": {
                need(a, 4);
                face(p, f(a[1]), f(a[2]), f(a[3]));
                return Step.now("lookat: yaw " + fmt(p.yRot) + " pitch " + fmt(p.xRot));
            }
            case "tp": {
                need(a, 4);
                p.teleport(f(a[1]), f(a[2]), f(a[3]));
                return Step.now("tp: " + pos(p));
            }
            case "jump": {
                if (p.onGround) p.yd = 0.12F;
                return Step.now(p.onGround ? "jump" : "jump: not on the ground");
            }
            case "wait": {
                need(a, 2);
                int ticks = i(a[1]);
                return new Step(true) {
                    int left = ticks;

                    String tick() {
                        return left-- > 0 ? null : "wait: " + ticks + " ticks";
                    }
                };
            }
            case "walk":
                need(a, 3);
                return walk(p, f(a[1]), f(a[2]), a.length > 3 ? i(a[3]) : 400);
            case "place": {
                need(a, 4);
                int x = i(a[1]), y = i(a[2]), z = i(a[3]);
                inBounds(level, x, y, z);
                if (level.isTile(x, y, z)) return Step.now("place: " + x + " " + y + " " + z + " is not empty");
                BlockPlaceEvent e = OriginEvents.firePlace(new BlockPlaceEvent(level, x, y, z));
                if (e.isCancelled()) return Step.now("place: cancelled (nothing held?)");
                level.setTile(x, y, z, e.tileId);
                return Step.now("place: " + x + " " + y + " " + z + " = " + shownId(level, x, y, z));
            }
            case "break": {
                need(a, 4);
                int x = i(a[1]), y = i(a[2]), z = i(a[3]);
                inBounds(level, x, y, z);
                if (!level.isTile(x, y, z)) return Step.now("break: " + x + " " + y + " " + z + " is already air");
                int was = shownId(level, x, y, z);
                BlockBreakEvent e = OriginEvents.fireBreak(new BlockBreakEvent(level, x, y, z, Tile.resolve(level, x, y, z)));
                if (e.isCancelled()) return Step.now("break: cancelled");
                level.setTile(x, y, z, 0);
                return Step.now("break: " + x + " " + y + " " + z + " (was " + was + ")");
            }
            case "set": {
                need(a, 5);
                int x = i(a[1]), y = i(a[2]), z = i(a[3]), t = tile(a[4]);
                inBounds(level, x, y, z);
                level.setTile(x, y, z, t);
                return Step.now("set: " + x + " " + y + " " + z + " = " + t);
            }
            case "fill": {
                need(a, 8);
                int x0 = i(a[1]), y0 = i(a[2]), z0 = i(a[3]), x1 = i(a[4]), y1 = i(a[5]), z1 = i(a[6]), t = tile(a[7]);
                int ax = Math.min(x0, x1), bx = Math.max(x0, x1);
                int ay = Math.min(y0, y1), by = Math.max(y0, y1);
                int az = Math.min(z0, z1), bz = Math.max(z0, z1);
                inBounds(level, ax, ay, az);
                inBounds(level, bx, by, bz);
                long count = (long) (bx - ax + 1) * (by - ay + 1) * (bz - az + 1);
                if (count > MAX_FILL) throw new IllegalArgumentException(count + " blocks; at most " + MAX_FILL + " at once");
                for (int y = ay; y <= by; y++)
                    for (int z = az; z <= bz; z++)
                        for (int x = ax; x <= bx; x++) level.setTile(x, y, z, t);
                return Step.now("fill: " + count + " blocks = " + t);
            }
            case "key":
            case "slot": {
                need(a, 2);
                int key = cmd.equals("slot") ? slotKey(a[1]) : keyCode(a[1]);
                boolean used = OriginEvents.fireKey(key, true);
                OriginEvents.fireKey(key, false);
                return Step.now(cmd + " " + a[1] + (used ? "" : " (no mod used it)"));
            }
            case "leap": {
                need(a, 4);
                return leap(p, level, i(a[1]), i(a[2]), i(a[3]));
            }
            case "walkto": {
                need(a, 2);
                String name = a[1];
                int maxTicks = a.length > 2 ? i(a[2]) : 600;
                float[] at = playerPos(name);
                if (at == null) return Step.now("walkto: no player called " + name + " is here");
                // Walk to just in front of them, re-aiming at where they are now every second
                return new Step(true) {
                    Step leg;
                    int ticks;

                    String tick() {
                        if (ticks++ % 20 == 0 || leg == null) {
                            float[] now = playerPos(name);
                            if (now == null) return "walkto: " + name + " left";
                            float dx = p.x - now[0], dz = p.z - now[2];
                            float d = (float) Math.sqrt(dx * dx + dz * dz);
                            if (d < 2.0F) return "walkto: next to " + name + " at " + pos(p);
                            leg = walk(p, now[0] + dx / d * 1.5F, now[2] + dz / d * 1.5F, maxTicks);
                        }
                        if (ticks > maxTicks) return "walkto: stopped after " + maxTicks + " ticks at " + pos(p);
                        String r = leg.tick();
                        if (r != null) leg = null;
                        return null;
                    }
                };
            }
            case "chat": {
                String text = line.trim().substring(4).trim();
                if (text.isEmpty()) throw new IllegalArgumentException("chat needs some text");
                return Step.now(chat(text));
            }
            default:
                throw new IllegalArgumentException("unknown command (GET / lists them)");
        }
    }

    private Step walk(Player p, float tx, float tz, int maxTicks) {
        return new Step(true) {
            int ticks;
            float lastX = p.x, lastZ = p.z;

            String tick() {
                float dx = tx - p.x, dz = tz - p.z;
                float dist = (float) Math.sqrt(dx * dx + dz * dz);
                if (dist < 0.3F) return "walk: arrived at " + pos(p);
                if (ticks++ >= maxTicks) return "walk: stopped after " + maxTicks + " ticks at " + pos(p) + ", " + fmt(dist) + " away";
                // Face the target, then move like holding W
                p.yRot = (float) Math.toDegrees(Math.atan2(dx, -dz));
                float speed = p.onGround ? 0.02F : 0.005F;
                if (dist < 1.0F) speed *= dist; // slow down near the target instead of overshooting
                p.moveRelative(0.0F, -1.0F, speed);
                // Blocked by a step while on the ground: jump
                float moved = Math.abs(p.x - lastX) + Math.abs(p.z - lastZ);
                if (p.onGround && ticks > 2 && moved < 0.01F) p.yd = 0.12F;
                lastX = p.x;
                lastZ = p.z;
                return null;
            }
        };
    }

    /**
     * A parkour jump onto the block at (bx, by, bz): run at it, jump at the last moment before the
     * edge (or when close enough), steer in the air, and report where it landed.
     */
    private Step leap(Player p, Level level, int bx, int by, int bz) {
        float tx = bx + 0.5F, tz = bz + 0.5F;
        return new Step(true) {
            int ticks;
            boolean jumped;
            int airTicks;
            int backup = -1; // ticks spent backing up for a run-up; -1 = not started

            String tick() {
                float dx = tx - p.x, dz = tz - p.z;
                float dist = (float) Math.sqrt(dx * dx + dz * dz);
                if (ticks++ > 400) return "leap: gave up after 400 ticks at " + pos(p);
                p.yRot = (float) Math.toDegrees(Math.atan2(dx, -dz));
                if (!jumped) {
                    if (!p.onGround) return null; // still landing from before
                    // Already on it (a 1-step move): done
                    if (onTarget() && dist < 0.35F) return "leap: already on " + bx + " " + by + " " + bz;
                    double fx = Math.sin(Math.toRadians(p.yRot)), fz = -Math.cos(Math.toRadians(p.yRot));
                    int below = (int) Math.floor(p.bb.y0 - 0.5F);
                    // Run-up: first back away from the target while there is ground behind (max 12 ticks)
                    if (backup < 12 && dist > 1.6F) {
                        if (backup < 0) backup = 0;
                        int bxx = (int) Math.floor(p.x - fx * 0.35), bzz = (int) Math.floor(p.z - fz * 0.35);
                        if (below >= 0 && level.isTile(bxx, below, bzz)) {
                            backup++;
                            p.moveRelative(0.0F, 1.0F, 0.02F);
                            return null;
                        }
                        backup = 12;
                    }
                    p.moveRelative(0.0F, -1.0F, 0.02F);
                    // Jump when the ground ends just ahead, or when the target is within reach
                    int ax = (int) Math.floor(p.x + fx * 0.45), az = (int) Math.floor(p.z + fz * 0.45);
                    boolean edge = below < 0 || !level.isTile(ax, below, az);
                    if (edge || dist < 1.6F) {
                        p.yd = 0.12F;
                        jumped = true;
                    }
                    return null;
                }
                // In the air: keep pushing towards the pad, ease off when above it
                airTicks++;
                if (dist > 0.25F) p.moveRelative(0.0F, -1.0F, 0.005F);
                else {
                    p.xd *= 0.5F;
                    p.zd *= 0.5F;
                }
                if (airTicks > 2 && p.onGround) {
                    if (onTarget()) return "leap: landed on " + bx + " " + by + " " + bz;
                    return "leap: MISSED, landed at " + pos(p);
                }
                return null;
            }

            /** Standing on the target: feet on its top and the bounding box overlapping it. */
            boolean onTarget() {
                return Math.abs(p.bb.y0 - (by + 1)) < 0.05F
                        && p.bb.x1 > bx && p.bb.x0 < bx + 1 && p.bb.z1 > bz && p.bb.z0 < bz + 1;
            }
        };
    }

    private static void face(Player p, float x, float y, float z) {
        float dx = x - p.x, dy = y - p.y, dz = z - p.z;
        p.yRot = (float) Math.toDegrees(Math.atan2(dx, -dz));
        p.xRot = clampPitch((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private static String chat(String text) {
        try {
            Class<?> client = Class.forName("com.grishka.originmp.client.MultiplayerClient");
            if (!(Boolean) client.getMethod("isConnected").invoke(null)) return "chat: not connected to a server";
            Method send = client.getMethod("sendChat", String.class);
            send.invoke(null, text);
            return "chat: sent";
        } catch (ClassNotFoundException e) {
            return "chat: Origin Multiplayer is not installed";
        } catch (ReflectiveOperationException e) {
            return "chat: failed: " + e;
        }
    }

    // ---------------------------------------------------------------- multiplayer (through Origin Multiplayer, if installed)

    private static final int CHAT_KEPT = 500;
    private final List<String> chatLog = new ArrayList<>();
    private int chatFirstSeq = 1;

    /** Hooks into Origin Multiplayer's chat. Call after all mods loaded. */
    void hookChat() {
        try {
            Class<?> client = mpClient();
            client.getMethod("addChatListener", java.util.function.Consumer.class)
                .invoke(null, (java.util.function.Consumer<String>) this::onChat);
        } catch (ClassNotFoundException e) {
            // Origin Multiplayer is not installed: no chat
        } catch (ReflectiveOperationException e) {
            com.mojang.rubydung.OriginLogger.LOGGER.warning("[claudebridge] Can't read chat: " + e);
        }
    }

    private synchronized void onChat(String line) {
        this.chatLog.add(line);
        while (this.chatLog.size() > CHAT_KEPT) {
            this.chatLog.remove(0);
            this.chatFirstSeq++;
        }
    }

    /**
     * Chat lines after number {@code since}, one per line as "number TAB text", then
     * "next=N": pass N as since next time.
     */
    synchronized String chatSince(int since) {
        StringBuilder out = new StringBuilder();
        int start = Math.max(since + 1, this.chatFirstSeq);
        for (int seq = start; seq < this.chatFirstSeq + this.chatLog.size(); seq++) {
            out.append(seq).append('\t').append(this.chatLog.get(seq - this.chatFirstSeq)).append('\n');
        }
        return out.append("next=").append(this.chatFirstSeq + this.chatLog.size() - 1).append('\n').toString();
    }

    private static Class<?> mpClient() throws ClassNotFoundException {
        return Class.forName("com.grishka.originmp.client.MultiplayerClient", true, Actions.class.getClassLoader());
    }

    /** Eye position of the named player (case ignored), or null. */
    private static float[] playerPos(String name) {
        try {
            for (Object rp : (java.util.Collection<?>) mpClient().getMethod("getPlayers").invoke(null)) {
                Class<?> c = rp.getClass();
                if (((String) c.getField("name").get(rp)).equalsIgnoreCase(name)) {
                    return new float[] {c.getField("x").getFloat(rp), c.getField("y").getFloat(rp), c.getField("z").getFloat(rp)};
                }
            }
        } catch (ReflectiveOperationException | ClassCastException ignored) {
        }
        return null;
    }

    private static String multiplayerJson() {
        try {
            Class<?> client = mpClient();
            if (!(Boolean) client.getMethod("isConnected").invoke(null)) return "{\"connected\": false}";
            StringBuilder j = new StringBuilder("{\"connected\": true, \"server\": ")
                .append(quote(String.valueOf(client.getMethod("getServerAddress").invoke(null)))).append(", \"players\": [");
            boolean first = true;
            for (Object rp : (java.util.Collection<?>) client.getMethod("getPlayers").invoke(null)) {
                Class<?> c = rp.getClass();
                j.append(first ? "" : ", ").append("{\"name\": ").append(quote((String) c.getField("name").get(rp)))
                    .append(", \"x\": ").append(fmt(c.getField("x").getFloat(rp)))
                    .append(", \"y\": ").append(fmt(c.getField("y").getFloat(rp)))
                    .append(", \"z\": ").append(fmt(c.getField("z").getFloat(rp))).append('}');
                first = false;
            }
            return j.append("]}").toString();
        } catch (ClassNotFoundException e) {
            return "null";
        } catch (ReflectiveOperationException | ClassCastException e) {
            return quote("error: " + e);
        }
    }

    // ---------------------------------------------------------------- queries

    String stateJson() {
        RubyDung g = game();
        Player p = g.getPlayer();
        Level level = g.getLevel();
        Screen s = Screens.current();
        StringBuilder j = new StringBuilder("{\n");
        j.append("  \"screen\": ").append(s == null ? "null" : quote(s.getClass().getSimpleName())).append(",\n");
        j.append("  \"player\": {\"x\": ").append(fmt(p.x)).append(", \"y\": ").append(fmt(p.y))
            .append(", \"z\": ").append(fmt(p.z)).append(", \"feet\": ").append(fmt(p.bb.y0))
            .append(", \"yaw\": ").append(fmt(p.yRot)).append(", \"pitch\": ").append(fmt(p.xRot))
            .append(", \"onGround\": ").append(p.onGround).append("},\n");
        int[] hit = raycast(p, level);
        if (hit == null) {
            j.append("  \"lookingAt\": null,\n");
        } else {
            j.append("  \"lookingAt\": {\"x\": ").append(hit[0]).append(", \"y\": ").append(hit[1]).append(", \"z\": ")
                .append(hit[2]).append(", \"tile\": ").append(shownId(level, hit[0], hit[1], hit[2]))
                .append(", \"placeAt\": [").append(hit[3]).append(", ").append(hit[4]).append(", ").append(hit[5]).append("]},\n");
        }
        j.append("  \"world\": {\"xSize\": ").append(level.width).append(", \"ySize\": ").append(level.depth)
            .append(", \"zSize\": ").append(level.height).append("},\n");
        List<Integer> ids = new ArrayList<>();
        for (Tile t : Tile.tiles) if (t != null) ids.add(t.id);
        j.append("  \"tileIds\": ").append(ids).append(",\n");
        j.append("  \"window\": {\"width\": ").append(g.getWidth()).append(", \"height\": ").append(g.getHeight()).append("},\n");
        j.append("  \"multiplayer\": ").append(multiplayerJson()).append(",\n");
        j.append("  \"busy\": ").append(this.doing == null ? "null" : quote(this.doing)).append('\n');
        return j.append("}\n").toString();
    }

    /** Block ids as text, one layer per y from the top down. '.' is air, then 0-9 a-z for ids. */
    String blocks(int x0, int y0, int z0, int x1, int y1, int z1) {
        Level level = game().getLevel();
        int ax = Math.min(x0, x1), bx = Math.max(x0, x1), ay = Math.min(y0, y1), by = Math.max(y0, y1);
        int az = Math.min(z0, z1), bz = Math.max(z0, z1);
        if ((long) (bx - ax + 1) * (by - ay + 1) * (bz - az + 1) > 65536) throw new IllegalArgumentException("At most 65536 blocks at once");
        StringBuilder out = new StringBuilder();
        out.append("x ").append(ax).append("..").append(bx).append(" left to right, z ").append(az).append("..").append(bz)
            .append(" top to bottom. '.' air, otherwise the tile id (base 36)\n");
        for (int y = by; y >= ay; y--) {
            out.append("y=").append(y).append('\n');
            for (int z = az; z <= bz; z++) {
                for (int x = ax; x <= bx; x++) {
                    if (x < 0 || y < 0 || z < 0 || x >= level.width || y >= level.depth || z >= level.height) out.append(' ');
                    else if (!level.isTile(x, y, z)) out.append('.');
                    else out.append(Character.forDigit(Math.min(35, shownId(level, x, y, z)), 36));
                }
                out.append('\n');
            }
        }
        return out.toString();
    }

    /** For each column, the y of its highest block (-1 if none), rows of z, columns of x. */
    String top(int x0, int z0, int x1, int z1) {
        Level level = game().getLevel();
        int ax = Math.max(0, Math.min(x0, x1)), bx = Math.min(level.width - 1, Math.max(x0, x1));
        int az = Math.max(0, Math.min(z0, z1)), bz = Math.min(level.height - 1, Math.max(z0, z1));
        if ((long) (bx - ax + 1) * (bz - az + 1) > 16384) throw new IllegalArgumentException("At most 16384 columns at once");
        StringBuilder out = new StringBuilder("x ").append(ax).append("..").append(bx).append(", z ").append(az).append("..").append(bz).append('\n');
        for (int z = az; z <= bz; z++) {
            for (int x = ax; x <= bx; x++) {
                int y = level.depth - 1;
                while (y >= 0 && !level.isTile(x, y, z)) y--;
                out.append(x > ax ? " " : "").append(y);
            }
            out.append('\n');
        }
        return out.toString();
    }

    /** The frame on screen (the front buffer: the last finished frame, with the HUD and screens). */
    byte[] screenshot(int maxWidth) throws Exception {
        int w = game().getWidth(), h = game().getHeight();
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 3);
        GL11.glReadBuffer(GL11.GL_FRONT);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glReadPixels(0, 0, w, h, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, buf);
        GL11.glReadBuffer(GL11.GL_BACK);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = ((h - 1 - y) * w + x) * 3;
                img.setRGB(x, y, (buf.get(i) & 0xFF) << 16 | (buf.get(i + 1) & 0xFF) << 8 | (buf.get(i + 2) & 0xFF));
            }
        }
        if (maxWidth > 0 && w > maxWidth) {
            int nh = Math.max(1, h * maxWidth / w);
            BufferedImage small = new BufferedImage(maxWidth, nh, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = small.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, 0, 0, maxWidth, nh, null);
            g.dispose();
            img = small;
        }
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(img, "png", png);
        return png.toByteArray();
    }

    /**
     * The first block along the view, within {@link #REACH}: {x, y, z, placeX, placeY, placeZ}
     * (the place spot is the empty cell just before it), or null.
     */
    private static int[] raycast(Player p, Level level) {
        double yaw = Math.toRadians(p.yRot), pitch = Math.toRadians(p.xRot);
        double dx = Math.sin(yaw) * Math.cos(pitch), dy = -Math.sin(pitch), dz = -Math.cos(yaw) * Math.cos(pitch);
        int px = Integer.MIN_VALUE, py = 0, pz = 0;
        for (double t = 0; t <= REACH; t += 0.02) {
            int x = (int) Math.floor(p.x + dx * t), y = (int) Math.floor(p.y + dy * t), z = (int) Math.floor(p.z + dz * t);
            if (x == px && y == py && z == pz) continue;
            if (x >= 0 && y >= 0 && z >= 0 && x < level.width && y < level.depth && z < level.height && level.isTile(x, y, z)) {
                return px == Integer.MIN_VALUE ? new int[] {x, y, z, x, y + 1, z} : new int[] {x, y, z, px, py, pz};
            }
            px = x;
            py = y;
            pz = z;
        }
        return null;
    }

    // ---------------------------------------------------------------- helpers

    /** The id as you see it: terrain (id 1) resolved to the grass, rock or generated tile it shows as. */
    private static int shownId(Level level, int x, int y, int z) {
        int id = level.getTile(x, y, z);
        if (id != Tile.TERRAIN_ID) return id;
        Tile t = Tile.resolve(level, x, y, z);
        return t == null ? id : t.id;
    }

    private static void inBounds(Level level, int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= level.width || y >= level.depth || z >= level.height) {
            throw new IllegalArgumentException(x + " " + y + " " + z + " is outside the world (x 0-" + (level.width - 1)
                + ", y 0-" + (level.depth - 1) + ", z 0-" + (level.height - 1) + ")");
        }
    }

    private static int tile(String s) {
        int t = i(s);
        if (t < 0 || t > 255) throw new IllegalArgumentException("tile ids are 0-255");
        if (t > 1 && Tile.tiles[t] == null) throw new IllegalArgumentException("no tile with id " + t);
        return t;
    }

    private static int slotKey(String s) {
        int n = i(s);
        if (n < 1 || n > 9) throw new IllegalArgumentException("slots are 1-9");
        return Keyboard.KEY_1 + n - 1;
    }

    private static int keyCode(String s) {
        if (s.matches("\\d")) return slotKey(s);
        if (s.matches("\\d+")) return Integer.parseInt(s);
        int k = Keyboard.getKeyIndex(s.toUpperCase(Locale.ROOT));
        if (k == Keyboard.KEY_NONE) throw new IllegalArgumentException("unknown key " + s);
        return k;
    }

    private static void need(String[] a, int n) {
        if (a.length < n) throw new IllegalArgumentException("needs " + (n - 1) + " values");
    }

    private static float f(String s) {
        try {
            return Float.parseFloat(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("not a number: " + s);
        }
    }

    private static int i(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("not a whole number: " + s);
        }
    }

    private static float clampPitch(float pitch) {
        return Math.max(-90.0F, Math.min(90.0F, pitch));
    }

    private static String fmt(float v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static String pos(Player p) {
        return fmt(p.x) + " " + fmt(p.y) + " " + fmt(p.z);
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
