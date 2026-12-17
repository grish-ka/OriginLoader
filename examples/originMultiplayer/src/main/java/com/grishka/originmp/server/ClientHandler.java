package com.grishka.originmp.server;

import com.grishka.originmp.net.Connection;
import com.grishka.originmp.net.Packet;
import com.grishka.originmp.net.Protocol;
import java.io.EOFException;
import java.io.IOException;
import java.net.SocketException;
import java.net.SocketTimeoutException;

/** One connected player: reads its packets on its own thread. */
class ClientHandler implements Runnable {
    private static final int LOGIN_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 30_000;

    final OriginServer server;
    final Connection conn;
    final int playerId;
    volatile String name;
    volatile float x, y, z, yRot, xRot;
    volatile boolean moved;
    volatile int pingMs;
    volatile long keepAliveSentNanos;
    volatile boolean loggedIn;

    ClientHandler(OriginServer server, Connection conn, int playerId) {
        this.server = server;
        this.conn = conn;
        this.playerId = playerId;
    }

    @Override
    public void run() {
        String reason = "Disconnected";
        try {
            this.conn.setReadTimeout(LOGIN_TIMEOUT_MS);
            Packet first = this.conn.read();
            if (!(first instanceof Packet.Login login)) {
                kick("Expected login");
                return;
            }
            this.conn.setReadTimeout(READ_TIMEOUT_MS);
            String problem = this.server.tryJoin(this, login);
            if (problem != null) {
                kick(problem);
                return;
            }

            while (!this.conn.isClosed()) {
                handle(this.conn.read());
            }
        } catch (SocketTimeoutException e) {
            reason = "Timed out";
            kick(reason);
        } catch (EOFException | SocketException e) {
            reason = this.conn.dropReason() != null ? this.conn.dropReason() : "Connection closed";
        } catch (LeaveException e) {
            reason = e.getMessage();
        } catch (IOException e) {
            reason = "Bad data: " + e.getMessage();
            kick("Protocol error: " + e.getMessage());
        } finally {
            this.conn.close();
            this.server.leave(this, reason);
        }
    }

    private void handle(Packet p) throws IOException {
        if (p instanceof Packet.Move m) {
            this.x = m.x(); this.y = m.y(); this.z = m.z(); this.yRot = m.yRot(); this.xRot = m.xRot();
            this.moved = true;
        } else if (p instanceof Packet.SetBlock b) {
            this.server.setBlock(this, b);
        } else if (p instanceof Packet.Chat c) {
            String text = c.text().strip();
            if (text.isEmpty()) return;
            if (text.length() > Protocol.MAX_CHAT_LENGTH) text = text.substring(0, Protocol.MAX_CHAT_LENGTH);
            this.server.broadcastChat("<" + this.name + "> " + text);
        } else if (p instanceof Packet.KeepAlive k) {
            if (k.token() == this.keepAliveSentNanos) {
                this.pingMs = (int) ((System.nanoTime() - k.token()) / 1_000_000L);
            }
        } else if (p instanceof Packet.Disconnect d) {
            throw new LeaveException("Left the game");
        } else {
            throw new IOException("Unexpected packet " + p.getClass().getSimpleName());
        }
    }

    void kick(String reason) {
        this.conn.trySend(new Packet.Disconnect(reason));
        this.conn.close();
    }

    /** The player said goodbye: not an error. */
    private static final class LeaveException extends IOException {
        LeaveException(String message) {
            super(message);
        }
    }
}
