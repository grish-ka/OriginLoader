package com.grishka.originmp.client;

import com.grishka.originmp.net.Connection;
import com.grishka.originmp.net.Packet;
import com.grishka.originmp.net.Protocol;
import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.Player;
import com.mojang.rubydung.RubyDung;
import com.mojang.rubydung.gui.Screens;
import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.LevelListener;
import java.io.EOFException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The client's side of a server connection. A background thread reads packets into a queue; the
 * game thread applies them in {@link #tick()}, so the level is only ever touched from the game thread.
 *
 * <p>While connected, the server's world replaces the level in memory and saving is turned off. Your
 * own world is kept aside and put back when you disconnect, so the server's world never overwrites it.
 */
public final class MultiplayerClient {
    public enum State { DISCONNECTED, CONNECTING, CONNECTED }

    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int READ_TIMEOUT_MS = 30_000;

    /** A packet or a failure from the reader thread, tagged with the attempt it belongs to. */
    private record Incoming(int attempt, Packet packet, String failure) {}

    private static final ConcurrentLinkedQueue<Incoming> INBOX = new ConcurrentLinkedQueue<>();
    private static final Map<Integer, RemotePlayer> PLAYERS = new LinkedHashMap<>();

    private static volatile State state = State.DISCONNECTED;
    private static volatile int attempt; // bumped on every connect/cancel; stale results are ignored
    private static volatile Connection connection;
    private static String serverAddress = "";
    private static Packet.PlayerList.Entry[] playerList = new Packet.PlayerList.Entry[0];
    private static byte[] ownWorld;
    private static boolean applyingRemote;
    private static boolean listenerAdded;
    private static int ticks;
    private static float lastX = Float.NaN, lastY, lastZ, lastYRot, lastXRot;

    private MultiplayerClient() {}

    public static State getState() {
        return state;
    }

    public static boolean isConnected() {
        return state == State.CONNECTED;
    }

    public static String getServerAddress() {
        return serverAddress;
    }

    public static Collection<RemotePlayer> getPlayers() {
        return Collections.unmodifiableCollection(PLAYERS.values());
    }

    private static final java.util.List<Consumer<String>> CHAT_LISTENERS = new CopyOnWriteArrayList<>();

    /** Calls {@code listener} on the game thread with every chat line the server sends. */
    public static void addChatListener(Consumer<String> listener) {
        CHAT_LISTENERS.add(listener);
    }

    public static Packet.PlayerList.Entry[] getPlayerList() {
        return playerList;
    }

    /** Starts connecting in the background. The result arrives through {@link #tick()}. */
    public static synchronized void connect(String host, int port, String name) {
        if (state != State.DISCONNECTED) return;
        state = State.CONNECTING;
        serverAddress = host + (port == Protocol.DEFAULT_PORT ? "" : ":" + port);
        int myAttempt = ++attempt;
        INBOX.clear();
        Thread t = new Thread(() -> readLoop(myAttempt, host, port, name), "originmp-client");
        t.setDaemon(true);
        t.start();
    }

    /** Gives up on a connection that is still being made. */
    public static synchronized void cancel() {
        if (state != State.CONNECTING) return;
        attempt++;
        closeConnection();
        state = State.DISCONNECTED;
    }

    /** Leaves the server on purpose: says goodbye and returns to your own world, without a message screen. */
    public static void leave() {
        Connection c = connection;
        if (c != null) c.trySend(new Packet.Disconnect("Quit"));
        endSession(null);
    }

    public static void sendChat(String text) {
        Connection c = connection;
        if (isConnected() && c != null) c.trySend(new Packet.Chat(text));
    }

    private static void readLoop(int myAttempt, String host, int port, String name) {
        try {
            Socket socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            Connection c = new Connection(socket);
            c.setReadTimeout(READ_TIMEOUT_MS);
            synchronized (MultiplayerClient.class) {
                if (myAttempt != attempt) { // cancelled meanwhile
                    c.close();
                    return;
                }
                connection = c;
            }
            c.send(new Packet.Login(Protocol.VERSION, name));
            while (!c.isClosed()) {
                INBOX.add(new Incoming(myAttempt, c.read(), null));
            }
        } catch (UnknownHostException e) {
            INBOX.add(new Incoming(myAttempt, null, "Unknown host: " + host));
        } catch (ConnectException e) {
            INBOX.add(new Incoming(myAttempt, null, "Can't connect to " + host + ":" + port + " (" + e.getMessage() + ")"));
        } catch (SocketTimeoutException e) {
            INBOX.add(new Incoming(myAttempt, null, "Timed out"));
        } catch (EOFException | SocketException e) {
            INBOX.add(new Incoming(myAttempt, null, "Connection lost"));
        } catch (IOException e) {
            INBOX.add(new Incoming(myAttempt, null, "Network error: " + e.getMessage()));
        }
    }

    /** Game thread, every tick (also while paused). */
    public static void tick() {
        RubyDung game = RubyDung.getInstance();
        if (game == null || game.getLevel() == null) return;
        if (!listenerAdded) {
            game.getLevel().addListener(new BlockSync(game.getLevel()));
            listenerAdded = true;
        }

        Incoming in;
        while ((in = INBOX.poll()) != null) {
            if (in.attempt() != attempt) continue;
            if (in.failure() != null) {
                endSession(in.failure());
                return;
            }
            handle(game, in.packet());
            if (state == State.DISCONNECTED) return;
        }

        if (state != State.CONNECTED) return;
        for (RemotePlayer p : PLAYERS.values()) p.tick();

        // Our position, 20 times a second, when it changed
        if (++ticks % 3 == 0) {
            Player me = game.getPlayer();
            if (me.x != lastX || me.y != lastY || me.z != lastZ || me.yRot != lastYRot || me.xRot != lastXRot) {
                lastX = me.x; lastY = me.y; lastZ = me.z; lastYRot = me.yRot; lastXRot = me.xRot;
                Connection c = connection;
                if (c != null) c.trySend(new Packet.Move(me.x, me.y, me.z, me.yRot, me.xRot));
            }
        }
    }

    private static void handle(RubyDung game, Packet p) {
        Level level = game.getLevel();
        if (p instanceof Packet.LoginOk ok) {
            if (state != State.CONNECTING) return;
            if (ok.width() != level.width || ok.height() != level.height || ok.depth() != level.depth) {
                leaveWithError("The server's world is " + ok.width() + "x" + ok.height() + "x" + ok.depth()
                    + ", yours is " + level.width + "x" + level.height + "x" + level.depth);
                return;
            }
            byte[] world;
            try {
                world = Connection.gunzip(ok.world(), level.width * level.height * level.depth);
            } catch (IOException e) {
                leaveWithError("Bad world data: " + e.getMessage());
                return;
            }
            ownWorld = level.getBlocks();
            level.setSavingEnabled(false);
            level.setBlocks(world);
            game.getPlayer().teleport(ok.spawnX(), ok.spawnY(), ok.spawnZ());
            lastX = Float.NaN;
            state = State.CONNECTED;
            Screens.close();
            ChatHud.add("Connected to " + serverAddress);
            OriginLogger.LOGGER.info("[originmp] Connected to " + serverAddress + " as player " + ok.playerId());
        } else if (p instanceof Packet.Disconnect d) {
            endSession(d.reason());
        } else if (state != State.CONNECTED) {
            // Nothing else is valid before the world arrives
        } else if (p instanceof Packet.PlayerAdd a) {
            PLAYERS.put(a.playerId(), new RemotePlayer(a.playerId(), a.name(), a.x(), a.y(), a.z(), a.yRot(), a.xRot()));
        } else if (p instanceof Packet.PlayerRemove r) {
            PLAYERS.remove(r.playerId());
        } else if (p instanceof Packet.PlayerMove m) {
            RemotePlayer rp = PLAYERS.get(m.playerId());
            if (rp != null) rp.moveTo(m.x(), m.y(), m.z(), m.yRot(), m.xRot());
        } else if (p instanceof Packet.SetBlock b) {
            applyingRemote = true;
            try {
                level.setTile(b.x(), b.y(), b.z(), b.tile());
            } finally {
                applyingRemote = false;
            }
        } else if (p instanceof Packet.Chat c) {
            ChatHud.add(c.text());
            for (Consumer<String> l : CHAT_LISTENERS) {
                try {
                    l.accept(c.text());
                } catch (RuntimeException e) {
                    OriginLogger.LOGGER.warning("[originmp] Chat listener failed: " + e);
                }
            }
        } else if (p instanceof Packet.KeepAlive k) {
            Connection c = connection;
            if (c != null) c.trySend(k);
        } else if (p instanceof Packet.PlayerList l) {
            playerList = l.players();
        }
    }

    private static void leaveWithError(String reason) {
        Connection c = connection;
        if (c != null) c.trySend(new Packet.Disconnect(reason));
        endSession(reason);
    }

    /** Ends the session: closes the socket, puts your own world back, and shows {@code reason} if given. */
    private static synchronized void endSession(String reason) {
        attempt++;
        closeConnection();
        if (state == State.CONNECTED) {
            RubyDung game = RubyDung.getInstance();
            if (ownWorld != null) game.getLevel().setBlocks(ownWorld);
            game.getLevel().setSavingEnabled(true);
            OriginLogger.LOGGER.info("[originmp] Disconnected from " + serverAddress + (reason == null ? "" : ": " + reason));
        }
        ownWorld = null;
        PLAYERS.clear();
        playerList = new Packet.PlayerList.Entry[0];
        ChatHud.clear();
        state = State.DISCONNECTED;
        if (reason != null) Screens.open(new DisconnectedScreen(reason));
    }

    private static void closeConnection() {
        Connection c = connection;
        connection = null;
        if (c != null) c.close();
    }

    /** Sends our own block changes; skips the ones we are applying from the server. */
    private static final class BlockSync implements LevelListener {
        private final Level level;

        BlockSync(Level level) {
            this.level = level;
        }

        @Override
        public void tileChanged(int x, int y, int z) {
            Connection c = connection;
            if (state == State.CONNECTED && !applyingRemote && c != null) {
                c.trySend(new Packet.SetBlock(x, y, z, this.level.getTile(x, y, z)));
            }
        }

        @Override
        public void lightColumnChanged(int x, int z, int y0, int y1) {
        }

        @Override
        public void allChanged() {
        }
    }
}
