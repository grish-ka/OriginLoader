package com.grishka.originmp.net;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Every packet, with its encoding. C = sent by the client, S = sent by the server. */
public interface Packet {
    int LOGIN = 1, LOGIN_OK = 2, DISCONNECT = 3, PLAYER_ADD = 4, PLAYER_REMOVE = 5, MOVE = 6,
        PLAYER_MOVE = 7, SET_BLOCK = 8, CHAT = 9, KEEP_ALIVE = 10, PLAYER_LIST = 11;

    int id();

    void write(DataOutputStream out) throws IOException;

    /** C: first packet on a connection. */
    record Login(int version, String name) implements Packet {
        public int id() { return LOGIN; }
        public void write(DataOutputStream out) throws IOException { out.writeInt(version); out.writeUTF(name); }
    }

    /** S: accepted. {@code world} is the gzip-compressed block array; spawn is where to put the player. */
    record LoginOk(int playerId, int width, int height, int depth, float spawnX, float spawnY, float spawnZ, byte[] world) implements Packet {
        public int id() { return LOGIN_OK; }
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(playerId); out.writeInt(width); out.writeInt(height); out.writeInt(depth);
            out.writeFloat(spawnX); out.writeFloat(spawnY); out.writeFloat(spawnZ);
            out.writeInt(world.length); out.write(world);
        }
    }

    /** Both: the connection is ending, with a reason for the other side to show. */
    record Disconnect(String reason) implements Packet {
        public int id() { return DISCONNECT; }
        public void write(DataOutputStream out) throws IOException { out.writeUTF(reason); }
    }

    /** S: another player is in the world. */
    record PlayerAdd(int playerId, String name, float x, float y, float z, float yRot, float xRot) implements Packet {
        public int id() { return PLAYER_ADD; }
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(playerId); out.writeUTF(name);
            out.writeFloat(x); out.writeFloat(y); out.writeFloat(z); out.writeFloat(yRot); out.writeFloat(xRot);
        }
    }

    /** S: a player left. */
    record PlayerRemove(int playerId) implements Packet {
        public int id() { return PLAYER_REMOVE; }
        public void write(DataOutputStream out) throws IOException { out.writeInt(playerId); }
    }

    /** C: where I am (eye position) and where I'm looking. */
    record Move(float x, float y, float z, float yRot, float xRot) implements Packet {
        public int id() { return MOVE; }
        public void write(DataOutputStream out) throws IOException {
            out.writeFloat(x); out.writeFloat(y); out.writeFloat(z); out.writeFloat(yRot); out.writeFloat(xRot);
        }
    }

    /** S: where another player is. */
    record PlayerMove(int playerId, float x, float y, float z, float yRot, float xRot) implements Packet {
        public int id() { return PLAYER_MOVE; }
        public void write(DataOutputStream out) throws IOException {
            out.writeInt(playerId); out.writeFloat(x); out.writeFloat(y); out.writeFloat(z); out.writeFloat(yRot); out.writeFloat(xRot);
        }
    }

    /** Both: a block changed. {@code tile} is the block id (0 = air). */
    record SetBlock(int x, int y, int z, int tile) implements Packet {
        public int id() { return SET_BLOCK; }
        public void write(DataOutputStream out) throws IOException {
            out.writeShort(x); out.writeShort(y); out.writeShort(z); out.writeByte(tile);
        }
    }

    /** C: a message to send. S: a line to show (already formatted, e.g. "<Alex> hi"). */
    record Chat(String text) implements Packet {
        public int id() { return CHAT; }
        public void write(DataOutputStream out) throws IOException { out.writeUTF(text); }
    }

    /** S: a token to echo back; C: the echo. The server measures ping from the round trip. */
    record KeepAlive(long token) implements Packet {
        public int id() { return KEEP_ALIVE; }
        public void write(DataOutputStream out) throws IOException { out.writeLong(token); }
    }

    /** S: everyone connected, with ping in milliseconds. */
    record PlayerList(Entry[] players) implements Packet {
        public record Entry(int playerId, String name, int pingMs) {}

        public int id() { return PLAYER_LIST; }
        public void write(DataOutputStream out) throws IOException {
            out.writeShort(players.length);
            for (Entry e : players) { out.writeInt(e.playerId); out.writeUTF(e.name); out.writeInt(e.pingMs); }
        }
    }

    /** Reads one packet. Throws {@link IOException} on a malformed or unknown packet. */
    static Packet read(DataInputStream in) throws IOException {
        int id = in.readUnsignedByte();
        switch (id) {
            case LOGIN: return new Login(in.readInt(), in.readUTF());
            case LOGIN_OK: {
                int pid = in.readInt(), w = in.readInt(), h = in.readInt(), d = in.readInt();
                float sx = in.readFloat(), sy = in.readFloat(), sz = in.readFloat();
                int len = in.readInt();
                if (len < 0 || len > Protocol.MAX_WORLD_BYTES) throw new IOException("Bad world size " + len);
                byte[] world = new byte[len];
                in.readFully(world);
                return new LoginOk(pid, w, h, d, sx, sy, sz, world);
            }
            case DISCONNECT: return new Disconnect(in.readUTF());
            case PLAYER_ADD: return new PlayerAdd(in.readInt(), in.readUTF(), in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat());
            case PLAYER_REMOVE: return new PlayerRemove(in.readInt());
            case MOVE: return new Move(in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat());
            case PLAYER_MOVE: return new PlayerMove(in.readInt(), in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat());
            case SET_BLOCK: return new SetBlock(in.readShort(), in.readShort(), in.readShort(), in.readUnsignedByte());
            case CHAT: return new Chat(in.readUTF());
            case KEEP_ALIVE: return new KeepAlive(in.readLong());
            case PLAYER_LIST: {
                int n = in.readUnsignedShort();
                PlayerList.Entry[] entries = new PlayerList.Entry[n];
                for (int i = 0; i < n; i++) entries[i] = new PlayerList.Entry(in.readInt(), in.readUTF(), in.readInt());
                return new PlayerList(entries);
            }
            default: throw new IOException("Unknown packet id " + id);
        }
    }
}
