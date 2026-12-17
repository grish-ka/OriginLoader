package com.grishka.originmp.server;

import com.grishka.originmp.net.Connection;
import com.grishka.originmp.net.Packet;
import com.grishka.originmp.net.Protocol;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The dedicated Origin Multiplayer server. Needs neither the game nor LWJGL:
 *
 * <pre>java -jar originMultiplayer-1.0.1.jar [--port 25570] [--world world.dat] [--max-players 8]</pre>
 *
 * Console commands: {@code list}, {@code say <message>}, {@code kick <name>}, {@code save}, {@code stop}.
 */
public class OriginServer {
    private static final int TICKS_PER_SECOND = 20;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final int port;
    private final int maxPlayers;
    private final ServerWorld world;
    private final List<ClientHandler> players = new CopyOnWriteArrayList<>();
    private final AtomicInteger nextPlayerId = new AtomicInteger(1);
    private volatile boolean running = true;
    private ServerSocket serverSocket;

    public OriginServer(int port, File worldFile, int maxPlayers) {
        this.port = port;
        this.maxPlayers = maxPlayers;
        this.world = new ServerWorld(worldFile);
    }

    public static void main(String[] args) throws Exception {
        int port = Protocol.DEFAULT_PORT;
        File worldFile = new File("world.dat");
        int maxPlayers = 8;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--port" -> port = Integer.parseInt(args[++i]);
                case "--world" -> worldFile = new File(args[++i]);
                case "--max-players" -> maxPlayers = Integer.parseInt(args[++i]);
                case "--help", "-h" -> {
                    System.out.println("Usage: java -jar originMultiplayer.jar [--port " + Protocol.DEFAULT_PORT
                        + "] [--world world.dat] [--max-players 8]");
                    return;
                }
                default -> {
                    System.err.println("Unknown option " + args[i] + " (try --help)");
                    System.exit(2);
                }
            }
        }
        new OriginServer(port, worldFile, maxPlayers).run();
    }

    static void log(String message) {
        System.out.println("[" + LocalTime.now().format(TIME) + "] " + message);
    }

    public void run() throws IOException {
        this.world.loadOrGenerate();
        this.serverSocket = new ServerSocket(this.port);
        log("Origin Multiplayer server (protocol " + Protocol.VERSION + ") listening on port " + this.port);
        log("Commands: list, say <message>, kick <name>, save, stop");

        Thread acceptor = new Thread(this::acceptLoop, "accept");
        acceptor.setDaemon(true);
        acceptor.start();
        Thread console = new Thread(this::consoleLoop, "console");
        console.setDaemon(true);
        console.start();
        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown, "shutdown"));

        long tick = 0;
        long next = System.nanoTime();
        while (this.running) {
            tick(tick++);
            next += 1_000_000_000L / TICKS_PER_SECOND;
            long sleep = (next - System.nanoTime()) / 1_000_000L;
            if (sleep > 0) {
                try {
                    Thread.sleep(sleep);
                } catch (InterruptedException e) {
                    break;
                }
            } else {
                next = System.nanoTime();
            }
        }
        shutdown();
    }

    private void tick(long tick) {
        // Positions, 20 times a second, to everyone but the mover
        for (ClientHandler p : this.players) {
            if (p.loggedIn && p.moved) {
                p.moved = false;
                broadcastExcept(p, new Packet.PlayerMove(p.playerId, p.x, p.y, p.z, p.yRot, p.xRot));
            }
        }
        // Every 2 seconds: ping and the player list
        if (tick % (TICKS_PER_SECOND * 2) == 0) {
            List<Packet.PlayerList.Entry> entries = new ArrayList<>();
            for (ClientHandler p : this.players) {
                if (!p.loggedIn) continue;
                long token = System.nanoTime();
                p.keepAliveSentNanos = token;
                p.conn.trySend(new Packet.KeepAlive(token));
                entries.add(new Packet.PlayerList.Entry(p.playerId, p.name, p.pingMs));
            }
            broadcast(new Packet.PlayerList(entries.toArray(new Packet.PlayerList.Entry[0])));
        }
        // Autosave every 5 minutes
        if (tick > 0 && tick % (TICKS_PER_SECOND * 300) == 0) save();
    }

    private void acceptLoop() {
        while (this.running) {
            try {
                Socket socket = this.serverSocket.accept();
                Connection conn = new Connection(socket);
                ClientHandler handler = new ClientHandler(this, conn, this.nextPlayerId.getAndIncrement());
                Thread t = new Thread(handler, "player-" + handler.playerId);
                t.setDaemon(true);
                t.start();
            } catch (IOException e) {
                if (this.running) log("Accept failed: " + e.getMessage());
            }
        }
    }

    private void consoleLoop() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = in.readLine()) != null) {
                line = line.strip();
                if (line.isEmpty()) continue;
                String[] parts = line.split(" ", 2);
                switch (parts[0]) {
                    case "stop" -> {
                        this.running = false;
                        return;
                    }
                    case "list" -> {
                        List<String> names = new ArrayList<>();
                        for (ClientHandler p : this.players) if (p.loggedIn) names.add(p.name + " (" + p.pingMs + " ms)");
                        log(names.size() + "/" + this.maxPlayers + " players: " + String.join(", ", names));
                    }
                    case "say" -> broadcastChat("[Server] " + (parts.length > 1 ? parts[1] : ""));
                    case "kick" -> {
                        ClientHandler p = find(parts.length > 1 ? parts[1] : "");
                        if (p == null) log("No player named " + (parts.length > 1 ? parts[1] : "''"));
                        else p.kick("Kicked by the server");
                    }
                    case "save" -> save();
                    default -> log("Unknown command: " + parts[0]);
                }
            }
        } catch (IOException e) {
            log("Console closed: " + e.getMessage());
        }
    }

    private ClientHandler find(String name) {
        for (ClientHandler p : this.players) if (p.loggedIn && p.name.equalsIgnoreCase(name)) return p;
        return null;
    }

    /** Null if the login is acceptable, otherwise the reason to refuse it. */
    private String checkLogin(Packet.Login login) {
        if (login.version() != Protocol.VERSION) {
            return "Wrong version: server uses protocol " + Protocol.VERSION + ", you have " + login.version();
        }
        if (!Protocol.isValidName(login.name())) return "Names are 1-16 letters, digits or _";
        if (find(login.name()) != null) return "Someone called " + login.name() + " is already playing";
        if (this.players.size() >= this.maxPlayers) return "The server is full (" + this.maxPlayers + " players)";
        return null;
    }

    /** Checks the login and, if it is fine, joins the player. Returns null on success, else the refusal. */
    synchronized String tryJoin(ClientHandler p, Packet.Login login) throws IOException {
        String problem = checkLogin(login);
        if (problem != null) return problem;
        p.name = login.name();
        float sx = this.world.width / 2.0F + (float) (Math.random() * 8 - 4);
        float sz = this.world.height / 2.0F + (float) (Math.random() * 8 - 4);
        float sy = this.world.spawnY();
        p.x = sx; p.y = sy; p.z = sz;
        p.conn.send(new Packet.LoginOk(p.playerId, this.world.width, this.world.height, this.world.depth, sx, sy, sz,
            Connection.gzip(this.world.snapshot())));
        for (ClientHandler other : this.players) {
            if (other.loggedIn) p.conn.send(new Packet.PlayerAdd(other.playerId, other.name, other.x, other.y, other.z, other.yRot, other.xRot));
        }
        this.players.add(p);
        p.loggedIn = true;
        broadcastExcept(p, new Packet.PlayerAdd(p.playerId, p.name, p.x, p.y, p.z, p.yRot, p.xRot));
        log(p.name + " joined from " + p.conn.remoteAddress() + " (id " + p.playerId + ")");
        broadcastChat(p.name + " joined the game");
        return null;
    }

    synchronized void leave(ClientHandler p, String reason) {
        if (!this.players.remove(p) || !p.loggedIn) return;
        p.loggedIn = false;
        broadcast(new Packet.PlayerRemove(p.playerId));
        log(p.name + " left (" + reason + ")");
        broadcastChat(p.name + " left the game");
    }

    void setBlock(ClientHandler from, Packet.SetBlock b) {
        if (this.world.setBlock(b.x(), b.y(), b.z(), b.tile())) {
            broadcastExcept(from, b);
        }
    }

    void broadcastChat(String line) {
        log("[chat] " + line);
        broadcast(new Packet.Chat(line));
    }

    void broadcast(Packet packet) {
        broadcastExcept(null, packet);
    }

    void broadcastExcept(ClientHandler except, Packet packet) {
        for (ClientHandler p : this.players) {
            if (p != except && p.loggedIn) p.conn.trySend(packet);
        }
    }

    private void save() {
        try {
            if (this.world.isDirty()) {
                this.world.save();
                log("World saved");
            }
        } catch (IOException e) {
            log("Saving failed: " + e.getMessage());
        }
    }

    private volatile boolean shutDown;

    private synchronized void shutdown() {
        if (this.shutDown) return;
        this.shutDown = true;
        this.running = false;
        log("Stopping");
        for (ClientHandler p : this.players) p.kick("Server stopped");
        // Sending is asynchronous: give the "Server stopped" packets a moment to go out
        long deadline = System.currentTimeMillis() + 2_000;
        for (ClientHandler p : this.players) {
            try {
                p.conn.awaitClosed(Math.max(0, deadline - System.currentTimeMillis()));
            } catch (InterruptedException e) {
                break;
            }
        }
        try {
            if (this.serverSocket != null) this.serverSocket.close();
        } catch (IOException ignored) {
        }
        save();
    }
}
