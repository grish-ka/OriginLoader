package com.mojang.rubydung.level;

import com.mojang.rubydung.ModLoader;

public class Tile {
   /** Every tile by id. Id 0 is air, id 1 is the terrain sentinel (see {@link #resolve}). */
   public static final Tile[] tiles = new Tile[256];
   /** Block id 1: "whatever the engine draws here" (height-based grass/rock plus world generators). */
   public static final int TERRAIN_ID = 1;
   private static int nextId = 2;

   public static Tile grass = new Tile(0, 0);
   public static Tile rock = new Tile(1, 0);

   /** This tile's block id, as stored in {@link Level}. Assigned automatically from 2 upward. */
   public final int id;
   private int texU;
   private int texV;

   // Changed to public so mods can create new block types
   public Tile(int u, int v) {
      if (nextId >= tiles.length) {
         throw new IllegalStateException("Out of tile ids (max " + (tiles.length - 1) + ")");
      }
      this.id = nextId++;
      tiles[this.id] = this;
      this.texU = u;
      this.texV = v;
   }

   public int getTexU() {
      return this.texU;
   }

   public int getTexV() {
      return this.texV;
   }

   /**
    * The tile actually drawn at a position: for the terrain sentinel this is the height-based
    * grass/rock choice passed through every registered world generator; otherwise the stored tile.
    * Returns null for air.
    */
   public static Tile resolve(Level level, int x, int y, int z) {
      int id = level.getTile(x, y, z);
      if (id == 0) {
         return null;
      }
      if (id != TERRAIN_ID && tiles[id] != null) {
         return tiles[id];
      }
      Tile tile = (y == level.depth * 2 / 3) ? grass : rock;
      for (IWorldGenerator gen : ModLoader.GENERATORS) {
         tile = gen.getTile(y, level.depth, tile);
      }
      return tile;
   }

   public void render(Tesselator t, Level level, int layer, int x, int y, int z) {
      // Dynamically calculate UV based on the 16x16 grid
      float u0 = this.texU / 16.0F;
      float u1 = u0 + 0.0624375F;
      float v0 = this.texV / 16.0F; // No longer hardcoded to 0.0F
      float v1 = v0 + 0.0624375F;
      float c1 = 1.0F;
      float c2 = 0.8F;
      float c3 = 0.6F;
      float x0 = x + 0.0F;
      float x1 = x + 1.0F;
      float y0 = y + 0.0F;
      float y1 = y + 1.0F;
      float z0 = z + 0.0F;
      float z1 = z + 1.0F;
      if (!level.isSolidTile(x, y - 1, z)) {
         float br = level.getBrightness(x, y - 1, z) * c1;
         if (br == c1 ^ layer == 1) {
            t.color(br, br, br);
            t.tex(u0, v1);
            t.vertex(x0, y0, z1);
            t.tex(u0, v0);
            t.vertex(x0, y0, z0);
            t.tex(u1, v0);
            t.vertex(x1, y0, z0);
            t.tex(u1, v1);
            t.vertex(x1, y0, z1);
         }
      }

      if (!level.isSolidTile(x, y + 1, z)) {
         float br = level.getBrightness(x, y, z) * c1;
         if (br == c1 ^ layer == 1) {
            t.color(br, br, br);
            t.tex(u1, v1);
            t.vertex(x1, y1, z1);
            t.tex(u1, v0);
            t.vertex(x1, y1, z0);
            t.tex(u0, v0);
            t.vertex(x0, y1, z0);
            t.tex(u0, v1);
            t.vertex(x0, y1, z1);
         }
      }

      if (!level.isSolidTile(x, y, z - 1)) {
         float br = level.getBrightness(x, y, z - 1) * c2;
         if (br == c2 ^ layer == 1) {
            t.color(br, br, br);
            t.tex(u1, v0);
            t.vertex(x0, y1, z0);
            t.tex(u0, v0);
            t.vertex(x1, y1, z0);
            t.tex(u0, v1);
            t.vertex(x1, y0, z0);
            t.tex(u1, v1);
            t.vertex(x0, y0, z0);
         }
      }

      if (!level.isSolidTile(x, y, z + 1)) {
         float br = level.getBrightness(x, y, z + 1) * c2;
         if (br == c2 ^ layer == 1) {
            t.color(br, br, br);
            t.tex(u0, v0);
            t.vertex(x0, y1, z1);
            t.tex(u0, v1);
            t.vertex(x0, y0, z1);
            t.tex(u1, v1);
            t.vertex(x1, y0, z1);
            t.tex(u1, v0);
            t.vertex(x1, y1, z1);
         }
      }

      if (!level.isSolidTile(x - 1, y, z)) {
         float br = level.getBrightness(x - 1, y, z) * c3;
         if (br == c3 ^ layer == 1) {
            t.color(br, br, br);
            t.tex(u1, v0);
            t.vertex(x0, y1, z1);
            t.tex(u0, v0);
            t.vertex(x0, y1, z0);
            t.tex(u0, v1);
            t.vertex(x0, y0, z0);
            t.tex(u1, v1);
            t.vertex(x0, y0, z1);
         }
      }

      if (!level.isSolidTile(x + 1, y, z)) {
         float br = level.getBrightness(x + 1, y, z) * c3;
         if (br == c3 ^ layer == 1) {
            t.color(br, br, br);
            t.tex(u0, v1);
            t.vertex(x1, y0, z1);
            t.tex(u1, v1);
            t.vertex(x1, y0, z0);
            t.tex(u1, v0);
            t.vertex(x1, y1, z0);
            t.tex(u0, v0);
            t.vertex(x1, y1, z1);
         }
      }
   }

   public void renderFace(Tesselator t, int x, int y, int z, int face) {
      float x0 = x + 0.0F;
      float x1 = x + 1.0F;
      float y0 = y + 0.0F;
      float y1 = y + 1.0F;
      float z0 = z + 0.0F;
      float z1 = z + 1.0F;
      if (face == 0) {
         t.vertex(x0, y0, z1);
         t.vertex(x0, y0, z0);
         t.vertex(x1, y0, z0);
         t.vertex(x1, y0, z1);
      }

      if (face == 1) {
         t.vertex(x1, y1, z1);
         t.vertex(x1, y1, z0);
         t.vertex(x0, y1, z0);
         t.vertex(x0, y1, z1);
      }

      if (face == 2) {
         t.vertex(x0, y1, z0);
         t.vertex(x1, y1, z0);
         t.vertex(x1, y0, z0);
         t.vertex(x0, y0, z0);
      }

      if (face == 3) {
         t.vertex(x0, y1, z1);
         t.vertex(x0, y0, z1);
         t.vertex(x1, y0, z1);
         t.vertex(x1, y1, z1);
      }

      if (face == 4) {
         t.vertex(x0, y1, z1);
         t.vertex(x0, y1, z0);
         t.vertex(x0, y0, z0);
         t.vertex(x0, y0, z1);
      }

      if (face == 5) {
         t.vertex(x1, y0, z1);
         t.vertex(x1, y0, z0);
         t.vertex(x1, y1, z0);
         t.vertex(x1, y1, z1);
      }
   }
}
