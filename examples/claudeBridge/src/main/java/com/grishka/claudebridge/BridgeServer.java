package com.grishka.claudebridge;

import com.mojang.rubydung.OriginDirectories;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * The bridge's HTTP server, on 127.0.0.1 only. Every request except {@code GET /} needs the header
 * {@code X-Bridge-Token} with the token from {@link #tokenFile()}. Requests that come from a web
 * page (they carry an {@code Origin} header) are refused, so a site open in your browser cannot
 * drive the game.
 */
final class BridgeServer {
    private static final String HELP = """
        Claude Bridge %s. Send the header X-Bridge-Token: <contents of %s>

        GET  /state                       player, what it looks at, the open screen, as JSON
        GET  /blocks?x0=&y0=&z0=&x1=&y1=&z1=  block ids, one text layer per y, top layer first
        GET  /top?x0=&z0=&x1=&z1=          the highest block's y for each column
        GET  /screenshot[?max=960]        the last frame as PNG, at most max pixels wide
        GET  /chat[?since=N]              multiplayer chat lines after number N, then next=<last number>
        POST /do                          commands, one per line; waits until they are done

        Commands:
          play                       close the title screen or any open screen
          quit                       close the game (leaves the server)
          look <yaw> <pitch>         yaw 0 = towards -z, 90 = +x; pitch -90 up .. 90 down
          lookat <x> <y> <z>         face a point (use .5 for a block's centre)
          walk <x> <z> [ticks]       walk there, jumping over 1-block steps (default up to 400 ticks)
          leap <x> <y> <z>           parkour jump onto that block: run, jump at the edge, steer
          jump
          tp <x> <y> <z>             teleport (y is eye height, 1.62 above the feet)
          place <x> <y> <z>          place what is held, like a left click (mods may change or cancel it)
          break <x> <y> <z>          break a block, like a right click (mods may give drops)
          set <x> <y> <z> <tile>     set a block directly (0 = air)
          fill <x0> <y0> <z0> <x1> <y1> <z1> <tile>   set a box of blocks directly (at most 65536)
          key <name|code>            press and release a key for mods, e.g. key 1, key E
          slot <1-9>                 same as key 1..9
          walkto <player> [ticks]    walk up to another player on the server
          chat <text>                say something on a multiplayer server
          wait <ticks>               20 ticks = 1 second
        """;

    private final HttpServer http;
    private final Actions actions;
    private final File tokenFile;
    private final byte[] token;

    BridgeServer(int port, Actions actions) throws IOException {
        this.actions = actions;
        byte[] raw = new byte[24];
        new SecureRandom().nextBytes(raw);
        String tokenText = HexFormat.of().formatHex(raw);
        this.token = tokenText.getBytes(StandardCharsets.US_ASCII);
        File config = new File(OriginDirectories.MINECRAFT_DIR, "config");
        config.mkdirs();
        this.tokenFile = new File(config, "claudebridge.token");
        Files.writeString(this.tokenFile.toPath(), tokenText + "\n");

        this.http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        this.http.setExecutor(Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "claudebridge-http");
            t.setDaemon(true);
            return t;
        }));
        this.http.createContext("/", this::handle);
        // HttpServer's dispatcher thread copies the daemon flag of the thread that starts it. Start
        // it from a daemon thread, or it keeps the JVM running after the game window is closed.
        Thread starter = new Thread(this.http::start, "claudebridge-start");
        starter.setDaemon(true);
        starter.start();
        try {
            starter.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    int port() {
        return this.http.getAddress().getPort();
    }

    File tokenFile() {
        return this.tokenFile;
    }

    void stop() {
        this.http.stop(0);
        this.tokenFile.delete();
    }

    private void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            if (ex.getRequestHeaders().containsKey("Origin")) {
                send(ex, 403, "text/plain", "Requests from web pages are not allowed\n");
                return;
            }
            if (path.equals("/") && ex.getRequestMethod().equals("GET")) {
                send(ex, 200, "text/plain", HELP.formatted(ClaudeBridgeMod.VERSION, this.tokenFile));
                return;
            }
            String given = ex.getRequestHeaders().getFirst("X-Bridge-Token");
            if (given == null || !MessageDigest.isEqual(given.trim().getBytes(StandardCharsets.US_ASCII), this.token)) {
                send(ex, 401, "text/plain", "Missing or wrong X-Bridge-Token (see " + this.tokenFile + ")\n");
                return;
            }
            Map<String, String> q = query(ex.getRequestURI().getRawQuery());
            switch (ex.getRequestMethod() + " " + path) {
                case "GET /state" -> send(ex, 200, "application/json", this.actions.call(this.actions::stateJson, 10));
                case "GET /blocks" -> send(ex, 200, "text/plain", this.actions.call(() -> this.actions.blocks(
                    num(q, "x0"), num(q, "y0"), num(q, "z0"), num(q, "x1"), num(q, "y1"), num(q, "z1")), 10));
                case "GET /top" -> send(ex, 200, "text/plain", this.actions.call(() -> this.actions.top(
                    num(q, "x0"), num(q, "z0"), num(q, "x1"), num(q, "z1")), 10));
                case "GET /chat" -> send(ex, 200, "text/plain", this.actions.chatSince(q.containsKey("since") ? num(q, "since") : 0));
                case "GET /screenshot" -> {
                    int max = q.containsKey("max") ? num(q, "max") : 960;
                    byte[] png = this.actions.call(() -> this.actions.screenshot(max), 10);
                    sendBytes(ex, 200, "image/png", png);
                }
                case "POST /do" -> {
                    String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    List<String> lines = Arrays.stream(body.split("\\R")).map(String::strip)
                        .filter(l -> !l.isEmpty() && !l.startsWith("#")).toList();
                    String result = this.actions.runScript(lines).get(10, TimeUnit.MINUTES);
                    send(ex, 200, "text/plain", result);
                }
                default -> send(ex, 404, "text/plain", "Unknown request. GET / lists them.\n");
            }
        } catch (IllegalArgumentException e) {
            send(ex, 400, "text/plain", e.getMessage() + "\n");
        } catch (Exception e) {
            send(ex, 500, "text/plain", "Failed: " + e + "\n");
        } finally {
            ex.close();
        }
    }

    private static int num(Map<String, String> q, String key) {
        String v = q.get(key);
        if (v == null) throw new IllegalArgumentException("Missing parameter " + key);
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Parameter " + key + " is not a whole number: " + v);
        }
    }

    private static Map<String, String> query(String raw) {
        Map<String, String> out = new HashMap<>();
        if (raw == null) return out;
        for (String part : raw.split("&")) {
            int eq = part.indexOf('=');
            if (eq < 0) continue;
            out.put(URLDecoder.decode(part.substring(0, eq), StandardCharsets.UTF_8),
                URLDecoder.decode(part.substring(eq + 1), StandardCharsets.UTF_8));
        }
        return out;
    }

    private static void send(HttpExchange ex, int status, String type, String text) throws IOException {
        sendBytes(ex, status, type + "; charset=utf-8", text.getBytes(StandardCharsets.UTF_8));
    }

    private static void sendBytes(HttpExchange ex, int status, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, body.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(body);
        }
    }
}
