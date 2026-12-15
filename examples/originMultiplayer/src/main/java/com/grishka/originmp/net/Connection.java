package com.grishka.originmp.net;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** A packet stream over a TCP socket. {@link #send} is thread-safe; read from one thread only. */
public class Connection implements AutoCloseable {
    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private volatile boolean closed;

    public Connection(Socket socket) throws IOException {
        this.socket = socket;
        socket.setTcpNoDelay(true);
        this.in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
    }

    public Packet read() throws IOException {
        return Packet.read(this.in);
    }

    public synchronized void send(Packet packet) throws IOException {
        this.out.writeByte(packet.id());
        packet.write(this.out);
        this.out.flush();
    }

    /** Sends and swallows errors; the reader notices a dead connection soon enough. */
    public void trySend(Packet packet) {
        try {
            send(packet);
        } catch (IOException e) {
            close();
        }
    }

    public void setReadTimeout(int millis) throws IOException {
        this.socket.setSoTimeout(millis);
    }

    public String remoteAddress() {
        return String.valueOf(this.socket.getRemoteSocketAddress());
    }

    public boolean isClosed() {
        return this.closed;
    }

    @Override
    public void close() {
        this.closed = true;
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
