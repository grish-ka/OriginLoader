package com.grishka.originmp.server;

import com.grishka.originmp.net.Protocol;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The server's copy of the world: one byte per block, same layout and terrain as the client's
 * Level ({@code (y * height + z) * width + x}; id 1 = terrain). Saved gzipped, like level.dat.
 */
public class ServerWorld {
    public final int width = Protocol.WORLD_WIDTH;
    public final int height = Protocol.WORLD_HEIGHT;
    public final int depth = Protocol.WORLD_DEPTH;
    private final byte[] blocks = new byte[width * height * depth];
    private final File file;
    private boolean dirty;

    public ServerWorld(File file) {
        this.file = file;
    }

    /** Loads the save file, or generates the flat rd-132211 terrain when there is none. */
    public synchronized void loadOrGenerate() throws IOException {
        if (this.file.isFile()) {
            try (DataInputStream in = new DataInputStream(new GZIPInputStream(new FileInputStream(this.file)))) {
                in.readFully(this.blocks);
            }
            OriginServer.log("Loaded world from " + this.file);
        } else {
            for (int y = 0; y < depth; y++) {
                byte id = (byte) (y <= depth * 2 / 3 ? 1 : 0);
                for (int z = 0; z < height; z++) {
                    for (int x = 0; x < width; x++) {
                        this.blocks[(y * height + z) * width + x] = id;
                    }
                }
            }
            this.dirty = true;
            OriginServer.log("Generated a new world (" + this.file + " not found)");
        }
    }

    public synchronized void save() throws IOException {
        File tmp = new File(this.file.getPath() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(tmp)))) {
            out.write(this.blocks);
        }
        if (this.file.exists() && !this.file.delete()) throw new IOException("Can't replace " + this.file);
        if (!tmp.renameTo(this.file)) throw new IOException("Can't rename " + tmp + " to " + this.file);
        this.dirty = false;
    }

    public synchronized boolean isDirty() {
        return this.dirty;
    }

    public boolean inBounds(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < width && y < depth && z < height;
    }

    /** Sets a block; returns false when out of bounds. */
    public synchronized boolean setBlock(int x, int y, int z, int tile) {
        if (!inBounds(x, y, z) || tile < 0 || tile > 255) return false;
        this.blocks[(y * height + z) * width + x] = (byte) tile;
        this.dirty = true;
        return true;
    }

    public synchronized int getBlock(int x, int y, int z) {
        return inBounds(x, y, z) ? this.blocks[(y * height + z) * width + x] & 0xFF : 0;
    }

    public synchronized byte[] snapshot() {
        return this.blocks.clone();
    }

    /** Ground level for spawning: one above the terrain surface. */
    public float spawnY() {
        return depth * 2 / 3 + 4.0F;
    }
}
