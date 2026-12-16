package com.mojang.rubydung.level;

import com.mojang.rubydung.phys.AABB;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import com.mojang.rubydung.OriginDirectories;

public class Level {
   public final int width;
   public final int height;
   public final int depth;
   private byte[] blocks;
   private int[] lightDepths;
   private ArrayList<LevelListener> levelListeners = new ArrayList<>();

   public Level(int w, int h, int d) {
      this.width = w;
      this.height = h;
      this.depth = d;
      this.blocks = new byte[w * h * d];
      this.lightDepths = new int[w * h];

      for (int x = 0; x < w; x++) {
         for (int y = 0; y < d; y++) {
            for (int z = 0; z < h; z++) {
               int i = (y * this.height + z) * this.width + x;
               this.blocks[i] = (byte)(y <= d * 2 / 3 ? 1 : 0);
            }
         }
      }

      this.calcLightDepths(0, 0, w, h);
      this.load();
   }

   /** The save file: {@code .minecraft/worlds/level.dat}, the gzipped block array. */
   public static File saveFile() {
      return new File(OriginDirectories.WORLDS_DIR, "level.dat");
   }

   /**
    * Loads the saved world, if there is one. With no save, or one that can't be read, the freshly
    * generated world stays as it is.
    */
   public void load() {
      File file = saveFile();
      if (!file.isFile()) {
         return; // first run: nothing saved yet
      }

      // Read into a separate buffer, so a damaged file can't leave the world half-overwritten
      byte[] loaded = new byte[this.blocks.length];
      try (DataInputStream dis = new DataInputStream(new GZIPInputStream(new FileInputStream(file)))) {
         dis.readFully(loaded);
      } catch (Exception e) {
         System.err.println("Couldn't load " + file + ", starting a new world: " + e);
         return;
      }

      System.arraycopy(loaded, 0, this.blocks, 0, loaded.length);
      this.calcLightDepths(0, 0, this.width, this.height);

      for (int i = 0; i < this.levelListeners.size(); i++) {
         this.levelListeners.get(i).allChanged();
      }
   }

   private boolean savingEnabled = true;

   /**
    * Turns saving to level.dat on or off. Mods that show a world that isn't the player's own (for
    * example one downloaded from a server) turn it off so it never overwrites the local level.
    */
   public void setSavingEnabled(boolean enabled) {
      this.savingEnabled = enabled;
   }

   public boolean isSavingEnabled() {
      return this.savingEnabled;
   }

   /** A copy of every block id, indexed {@code (y * height + z) * width + x}. */
   public byte[] getBlocks() {
      return this.blocks.clone();
   }

   /**
    * Replaces every block at once (same layout as {@link #getBlocks()}), recalculates light and
    * tells listeners that everything changed. Doesn't fire per-tile changes.
    */
   public void setBlocks(byte[] newBlocks) {
      if (newBlocks.length != this.blocks.length) {
         throw new IllegalArgumentException("Expected " + this.blocks.length + " blocks, got " + newBlocks.length);
      }
      System.arraycopy(newBlocks, 0, this.blocks, 0, newBlocks.length);
      this.calcLightDepths(0, 0, this.width, this.height);
      for (int i = 0; i < this.levelListeners.size(); i++) {
         this.levelListeners.get(i).allChanged();
      }
   }

   public void save() {
      if (!this.savingEnabled) {
         return;
      }
      // Write a temporary file and then swap it in, so a crash mid-save can't corrupt level.dat
      File file = saveFile();
      File tmp = new File(file.getPath() + ".tmp");
      try {
         file.getParentFile().mkdirs();
         try (DataOutputStream dos = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(tmp)))) {
            dos.write(this.blocks);
         }
         java.nio.file.Files.move(tmp.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      } catch (Exception e) {
         System.err.println("Couldn't save " + file + ": " + e);
         tmp.delete();
      }
   }

   public void calcLightDepths(int x0, int y0, int x1, int y1) {
      for (int x = x0; x < x0 + x1; x++) {
         for (int z = y0; z < y0 + y1; z++) {
            int oldDepth = this.lightDepths[x + z * this.width];
            int y = this.depth - 1;

            while (y > 0 && !this.isLightBlocker(x, y, z)) {
               y--;
            }

            this.lightDepths[x + z * this.width] = y;
            if (oldDepth != y) {
               int yl0 = oldDepth < y ? oldDepth : y;
               int yl1 = oldDepth > y ? oldDepth : y;

               for (int i = 0; i < this.levelListeners.size(); i++) {
                  this.levelListeners.get(i).lightColumnChanged(x, z, yl0, yl1);
               }
            }
         }
      }
   }

   public void addListener(LevelListener levelListener) {
      this.levelListeners.add(levelListener);
   }

   public void removeListener(LevelListener levelListener) {
      this.levelListeners.remove(levelListener);
   }

   public boolean isTile(int x, int y, int z) {
      return x >= 0 && y >= 0 && z >= 0 && x < this.width && y < this.depth && z < this.height
         ? this.blocks[(y * this.height + z) * this.width + x] != 0
         : false;
   }

   /** The block id stored at a position (0 = air, see {@link Tile#tiles}); 0 outside the level. */
   public int getTile(int x, int y, int z) {
      return x >= 0 && y >= 0 && z >= 0 && x < this.width && y < this.depth && z < this.height
         ? this.blocks[(y * this.height + z) * this.width + x] & 0xFF
         : 0;
   }

   public boolean isSolidTile(int x, int y, int z) {
      return this.isTile(x, y, z);
   }

   public boolean isLightBlocker(int x, int y, int z) {
      return this.isSolidTile(x, y, z);
   }

   public ArrayList<AABB> getCubes(AABB aABB) {
      ArrayList<AABB> aABBs = new ArrayList<>();
      int x0 = (int)aABB.x0;
      int x1 = (int)(aABB.x1 + 1.0F);
      int y0 = (int)aABB.y0;
      int y1 = (int)(aABB.y1 + 1.0F);
      int z0 = (int)aABB.z0;
      int z1 = (int)(aABB.z1 + 1.0F);
      if (x0 < 0) {
         x0 = 0;
      }

      if (y0 < 0) {
         y0 = 0;
      }

      if (z0 < 0) {
         z0 = 0;
      }

      if (x1 > this.width) {
         x1 = this.width;
      }

      if (y1 > this.depth) {
         y1 = this.depth;
      }

      if (z1 > this.height) {
         z1 = this.height;
      }

      for (int x = x0; x < x1; x++) {
         for (int y = y0; y < y1; y++) {
            for (int z = z0; z < z1; z++) {
               if (this.isSolidTile(x, y, z)) {
                  aABBs.add(new AABB(x, y, z, x + 1, y + 1, z + 1));
               }
            }
         }
      }

      return aABBs;
   }

   public float getBrightness(int x, int y, int z) {
      float dark = 0.8F;
      float light = 1.0F;
      if (x < 0 || y < 0 || z < 0 || x >= this.width || y >= this.depth || z >= this.height) {
         return light;
      } else {
         return y < this.lightDepths[x + z * this.width] ? dark : light;
      }
   }

   public void setTile(int x, int y, int z, int type) {
      if (x >= 0 && y >= 0 && z >= 0 && x < this.width && y < this.depth && z < this.height) {
         this.blocks[(y * this.height + z) * this.width + x] = (byte)type;
         this.calcLightDepths(x, z, 1, 1);

         for (int i = 0; i < this.levelListeners.size(); i++) {
            this.levelListeners.get(i).tileChanged(x, y, z);
         }
      }
   }
}
