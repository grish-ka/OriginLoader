package com.grishka.originmp.net;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * A packet stream over a TCP socket. Read from one thread only.
 *
 * <p>Sending never blocks: {@link #send} puts the packet on this connection's queue and its own
 * writer thread writes it. So a peer that stops reading cannot hold up the thread that sends to it
 * (the server's tick loop, or another player's thread). If {@value #MAX_QUEUED} packets are waiting,
 * the peer is not keeping up and the connection is dropped.
 */
public class Connection implements AutoCloseable {
    /** Packets that may wait to be written before the peer counts as not reading. */
    public static final int MAX_QUEUED = 4096;
    /** How long {@link #close} waits for the queued packets to be written before giving up on them. */
    private static final long CLOSE_GRACE_MS = 5_000;
    /** Queued by {@link #close}: write everything before it, then close the socket. */
    private static final Object END = new Object();
    private static final ScheduledExecutorService WATCHDOG = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "connection-watchdog");
        t.setDaemon(true);
        return t;
    });

    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final BlockingQueue<Object> queue = new LinkedBlockingQueue<>(MAX_QUEUED);
    private final Thread writer;
    private final CountDownLatch finished = new CountDownLatch(1);
    /** No more packets are accepted. */
    private volatile boolean closing;
    /** Why the connection was dropped, if it was not closed normally. */
    private volatile String dropReason;

    public Connection(Socket socket) throws IOException {
        this.socket = socket;
        socket.setTcpNoDelay(true);
        this.in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        this.writer = new Thread(this::writeLoop, "send-" + socket.getRemoteSocketAddress());
        this.writer.setDaemon(true);
        this.writer.start();
    }

    public Packet read() throws IOException {
        return Packet.read(this.in);
    }

    /**
     * Queues a packet; it is written in order with the others, on the writer thread.
     *
     * @throws IOException if the connection is closed, or if the queue is full; then the
     *     connection is dropped
     */
    public void send(Packet packet) throws IOException {
        if (this.closing) throw new IOException(this.dropReason != null ? this.dropReason : "Connection closed");
        if (!this.queue.offer(packet)) {
            drop("Not reading: " + MAX_QUEUED + " packets waiting to be sent");
            throw new IOException(this.dropReason);
        }
    }

    /** Sends and swallows errors; the reader notices a dead connection soon enough. */
    public void trySend(Packet packet) {
        try {
            send(packet);
        } catch (IOException ignored) {
        }
    }

    private void writeLoop() {
        try {
            while (true) {
                Object next = this.queue.take();
                if (next == END) break;
                Packet packet = (Packet) next;
                this.out.writeByte(packet.id());
                packet.write(this.out);
                if (this.queue.isEmpty()) this.out.flush();
            }
            this.out.flush();
            this.socket.shutdownOutput();
        } catch (IOException | InterruptedException ignored) {
            // Dropped, or the peer went away: the reader sees the closed socket
        } finally {
            this.closing = true;
            closeSocket();
            this.queue.clear();
            this.finished.countDown();
        }
    }

    public void setReadTimeout(int millis) throws IOException {
        this.socket.setSoTimeout(millis);
    }

    public String remoteAddress() {
        return String.valueOf(this.socket.getRemoteSocketAddress());
    }

    /** True once {@link #close} was called or the connection was dropped. */
    public boolean isClosed() {
        return this.closing;
    }

    /** Why the connection was dropped (e.g. the peer stopped reading), or null. */
    public String dropReason() {
        return this.dropReason;
    }

    /**
     * Closes after writing the packets already queued, so a last {@code Disconnect} still arrives.
     * Gives up on them after a few seconds if the peer does not read.
     */
    @Override
    public void close() {
        if (this.closing) return;
        this.closing = true;
        if (!this.queue.offer(END)) {
            drop("Not reading: " + MAX_QUEUED + " packets waiting to be sent");
            return;
        }
        WATCHDOG.schedule(() -> {
            if (this.finished.getCount() > 0) drop("Closed without the last packets: the peer did not read them");
        }, CLOSE_GRACE_MS, TimeUnit.MILLISECONDS);
    }

    /** Closes the socket now; queued packets are lost. */
    public void drop(String reason) {
        if (this.dropReason == null) this.dropReason = reason;
        this.closing = true;
        closeSocket();
        this.writer.interrupt();
    }

    /** Waits until the writer is done and the socket is closed. True if it finished in time. */
    public boolean awaitClosed(long millis) throws InterruptedException {
        return this.finished.await(millis, TimeUnit.MILLISECONDS);
    }

    private void closeSocket() {
        try {
            this.socket.close();
        } catch (IOException ignored) {
        }
    }

    public static byte[] gzip(byte[] data) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(bytes)) {
            gz.write(data);
        }
        return bytes.toByteArray();
    }

    public static byte[] gunzip(byte[] data, int expectedLength) throws IOException {
        try (DataInputStream gz = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(data)))) {
            byte[] out = new byte[expectedLength];
            gz.readFully(out);
            if (gz.read() != -1) throw new IOException("World data is larger than " + expectedLength + " bytes");
            return out;
        }
    }
}
