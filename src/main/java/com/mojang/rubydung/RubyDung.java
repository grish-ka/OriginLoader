package com.mojang.rubydung;

import com.mojang.rubydung.event.BlockBreakEvent;
import com.mojang.rubydung.event.BlockPlaceEvent;
import com.mojang.rubydung.event.OriginEvents;
import com.mojang.rubydung.level.Chunk;
import com.mojang.rubydung.level.Tile;
import com.mojang.rubydung.level.Level;
import com.mojang.rubydung.level.LevelRenderer;
import com.mojang.rubydung.OriginDirectories;
import com.mojang.rubydung.OriginLogger;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import javax.swing.JOptionPane;
import org.lwjgl.BufferUtils;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

public class RubyDung implements Runnable {
   private static final boolean FULLSCREEN_MODE = false;
   private int width;
   private int height;
   private FloatBuffer fogColor = BufferUtils.createFloatBuffer(4);
   private Timer timer = new Timer(60.0F);
   private Level level;
   private LevelRenderer levelRenderer;
   private Player player;
   private IntBuffer viewportBuffer = BufferUtils.createIntBuffer(16);
   private IntBuffer selectBuffer = BufferUtils.createIntBuffer(2000);
   private HitResult hitResult = null;

   public void init() throws LWJGLException, IOException {
      int col = 920330;
      float fr = 0.5F;
      float fg = 0.8F;
      float fb = 1.0F;
      this.fogColor.put(new float[]{(col >> 16 & 0xFF) / 255.0F, (col >> 8 & 0xFF) / 255.0F, (col & 0xFF) / 255.0F, 1.0F});
      ((Buffer)this.fogColor).flip();
      Display.setDisplayMode(new DisplayMode(1024, 768));
      Display.create();

         OriginLogger.LOGGER.info("Scanning for mods...");
      ModLoader.loadMods();


      ModLoader.terrainTextureId = Textures.bakeAtlas("/terrain.png");
      
      // 3. Update the engine to use the new baked texture
      Chunk.texture = ModLoader.terrainTextureId;
      Keyboard.create();
      Mouse.create();
      this.width = Display.getDisplayMode().getWidth();
      this.height = Display.getDisplayMode().getHeight();
      GL11.glEnable(3553);
      GL11.glShadeModel(7425);
      GL11.glClearColor(fr, fg, fb, 0.0F);
      GL11.glClearDepth(1.0);
      GL11.glEnable(2929);
      GL11.glDepthFunc(515);
      GL11.glMatrixMode(5889);
      GL11.glLoadIdentity();
      GL11.glMatrixMode(5888);
      this.level = new Level(256, 256, 64);
      this.levelRenderer = new LevelRenderer(this.level);
      this.player = new Player(this.level);
      Mouse.setGrabbed(true);
   }

   public void destroy() {
      this.level.save();
      Mouse.destroy();
      Keyboard.destroy();
      Display.destroy();
   }

   @Override
   public void run() {
      try {
         this.init();
      } catch (Exception var9) {
         JOptionPane.showMessageDialog(null, var9.toString(), "Failed to start RubyDung", 0);
         System.exit(0);
      }

      long lastTime = System.currentTimeMillis();
      int frames = 0;

      try {
         while (!Keyboard.isKeyDown(1) && !Display.isCloseRequested()) {
            this.timer.advanceTime();

            for (int i = 0; i < this.timer.ticks; i++) {
               this.tick();
            }

            this.render(this.timer.a);
            frames++;

            while (System.currentTimeMillis() >= lastTime + 1000L) {
               OriginLogger.LOGGER.info(frames + " fps, " + Chunk.updates + " Chunk Updates");
               Chunk.updates = 0;
               lastTime += 1000L;
               frames = 0;
            }
         }
      } catch (Exception var10) {
         var10.printStackTrace();
      } finally {
         this.destroy();
      }
   }

   public void tick() {
      this.player.tick();
   }

   private void moveCameraToPlayer(float a) {
      GL11.glTranslatef(0.0F, 0.0F, -0.3F);
      GL11.glRotatef(this.player.xRot, 1.0F, 0.0F, 0.0F);
      GL11.glRotatef(this.player.yRot, 0.0F, 1.0F, 0.0F);
      float x = this.player.xo + (this.player.x - this.player.xo) * a;
      float y = this.player.yo + (this.player.y - this.player.yo) * a;
      float z = this.player.zo + (this.player.z - this.player.zo) * a;
      GL11.glTranslatef(-x, -y, -z);
   }

   private void setupCamera(float a) {
      GL11.glMatrixMode(5889);
      GL11.glLoadIdentity();
      GLU.gluPerspective(70.0F, (float)this.width / this.height, 0.05F, 1000.0F);
      GL11.glMatrixMode(5888);
      GL11.glLoadIdentity();
      this.moveCameraToPlayer(a);
   }

   private void setupPickCamera(float a, int x, int y) {
      GL11.glMatrixMode(5889);
      GL11.glLoadIdentity();
      ((Buffer)this.viewportBuffer).clear();
      GL11.glGetInteger(2978, this.viewportBuffer);
      ((Buffer)this.viewportBuffer).flip();
      ((Buffer)this.viewportBuffer).limit(16);
      GLU.gluPickMatrix(x, y, 5.0F, 5.0F, this.viewportBuffer);
      GLU.gluPerspective(70.0F, (float)this.width / this.height, 0.05F, 1000.0F);
      GL11.glMatrixMode(5888);
      GL11.glLoadIdentity();
      this.moveCameraToPlayer(a);
   }

   private void pick(float a) {
      ((Buffer)this.selectBuffer).clear();
      GL11.glSelectBuffer(this.selectBuffer);
      GL11.glRenderMode(7170);
      this.setupPickCamera(a, this.width / 2, this.height / 2);
      this.levelRenderer.pick(this.player);
      int hits = GL11.glRenderMode(7168);
      ((Buffer)this.selectBuffer).flip();
      ((Buffer)this.selectBuffer).limit(this.selectBuffer.capacity());
      long closest = 0L;
      int[] names = new int[10];
      int hitNameCount = 0;

      for (int i = 0; i < hits; i++) {
         int nameCount = this.selectBuffer.get();
         long minZ = this.selectBuffer.get();
         this.selectBuffer.get();
         if (minZ >= closest && i != 0) {
            for (int j = 0; j < nameCount; j++) {
               this.selectBuffer.get();
            }
         } else {
            closest = minZ;
            hitNameCount = nameCount;

            for (int j = 0; j < nameCount; j++) {
               names[j] = this.selectBuffer.get();
            }
         }
      }

      if (hitNameCount > 0) {
         this.hitResult = new HitResult(names[0], names[1], names[2], names[3], names[4]);
      } else {
         this.hitResult = null;
      }
   }

   public void render(float a) {
      float xo = Mouse.getDX();
      float yo = Mouse.getDY();
      if (!OriginEvents.isInputCaptured()) {
         this.player.turn(xo, yo);
      }
      this.pick(a);

      while (Mouse.next()) {
         int button = Mouse.getEventButton();
         boolean down = Mouse.getEventButtonState();
         int wheel = Mouse.getEventDWheel();
         if (wheel != 0) {
            OriginEvents.fireMouseWheel(wheel);
         }

         if (button >= 0
            && OriginEvents.fireMouseButton(button, down, Mouse.getEventX(), this.height - Mouse.getEventY() - 1)) {
            continue;
         }

         if (OriginEvents.isInputCaptured()) {
            continue;
         }

         if (button == 1 && down && this.hitResult != null) {
            int x = this.hitResult.x;
            int y = this.hitResult.y;
            int z = this.hitResult.z;
            BlockBreakEvent event = OriginEvents.fireBreak(new BlockBreakEvent(this.level, x, y, z, Tile.resolve(this.level, x, y, z)));
            if (!event.isCancelled()) {
               this.level.setTile(x, y, z, 0);
            }
         }

         if (button == 0 && down && this.hitResult != null) {
            int x = this.hitResult.x;
            int y = this.hitResult.y;
            int z = this.hitResult.z;
            if (this.hitResult.f == 0) {
               y--;
            }

            if (this.hitResult.f == 1) {
               y++;
            }

            if (this.hitResult.f == 2) {
               z--;
            }

            if (this.hitResult.f == 3) {
               z++;
            }

            if (this.hitResult.f == 4) {
               x--;
            }

            if (this.hitResult.f == 5) {
               x++;
            }

            BlockPlaceEvent event = OriginEvents.firePlace(new BlockPlaceEvent(this.level, x, y, z));
            if (!event.isCancelled()) {
               this.level.setTile(x, y, z, event.tileId);
            }
         }
      }

      while (Keyboard.next()) {
         if (OriginEvents.fireKey(Keyboard.getEventKey(), Keyboard.getEventKeyState())) {
            continue;
         }

         if (Keyboard.getEventKey() == 28 && Keyboard.getEventKeyState()) {
            this.level.save();
         }
      }

      GL11.glClear(16640);
      this.setupCamera(a);
      GL11.glEnable(2884);
      GL11.glEnable(2912);
      GL11.glFogi(2917, 2048);
      GL11.glFogf(2914, 0.2F);
      GL11.glFog(2918, this.fogColor);
      GL11.glDisable(2912);
      this.levelRenderer.render(this.player, 0);
      GL11.glEnable(2912);
      this.levelRenderer.render(this.player, 1);
      GL11.glDisable(3553);
      if (this.hitResult != null) {
         this.levelRenderer.renderHit(this.hitResult);
      }

      GL11.glDisable(2912);
      this.renderHud(a);
      Display.update();
   }

   /** 2D pass for mods: see {@link com.mojang.rubydung.event.HudRenderListener} for the GL state. */
   private void renderHud(float a) {
      GL11.glMatrixMode(GL11.GL_PROJECTION);
      GL11.glPushMatrix();
      GL11.glLoadIdentity();
      GL11.glOrtho(0.0, this.width, this.height, 0.0, -100.0, 100.0);
      GL11.glMatrixMode(GL11.GL_MODELVIEW);
      GL11.glPushMatrix();
      GL11.glLoadIdentity();
      GL11.glDisable(GL11.GL_DEPTH_TEST);
      GL11.glDisable(GL11.GL_CULL_FACE);
      GL11.glDisable(GL11.GL_FOG);
      GL11.glDisable(GL11.GL_TEXTURE_2D);
      GL11.glEnable(GL11.GL_BLEND);
      GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

      OriginEvents.fireHud(this.width, this.height, a);

      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
      GL11.glDisable(GL11.GL_BLEND);
      GL11.glDisable(GL11.GL_TEXTURE_2D);
      GL11.glEnable(GL11.GL_DEPTH_TEST);
      GL11.glMatrixMode(GL11.GL_PROJECTION);
      GL11.glPopMatrix();
      GL11.glMatrixMode(GL11.GL_MODELVIEW);
      GL11.glPopMatrix();
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   public static void checkError() {
      int e = GL11.glGetError();
      if (e != 0) {
         throw new IllegalStateException(GLU.gluErrorString(e));
      }
   }

   public static void main(String[] args) throws LWJGLException {
      OriginDirectories.init();
    
      // 2. Setup formatted logging in run/.minecraft/logs/latest.log
      OriginLogger.setup();
      
      
      try {
         new Thread(new RubyDung()).start();
      } catch (Exception e) {
         OriginLogger.LOGGER.severe("Startup failure: " + e.getMessage());
    }
}
}
