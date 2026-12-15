package com.grishka.originmp.client;

import com.mojang.rubydung.Player;
import com.mojang.rubydung.RubyDung;
import com.mojang.rubydung.gui.Font;
import com.mojang.rubydung.gui.Gui;
import java.awt.Color;
import org.lwjgl.opengl.GL11;

/** Draws other players as simple block figures with a name tag, in the world render pass. */
public final class PlayerRenderer {
    private static final float EYE_HEIGHT = 1.62F;

    private PlayerRenderer() {}

    public static void render(float partialTick) {
        if (!MultiplayerClient.isConnected()) return;
        Player me = RubyDung.getInstance().getPlayer();
        for (RemotePlayer p : MultiplayerClient.getPlayers()) {
            renderFigure(p);
            renderNameTag(p, me);
        }
    }

    private static void renderFigure(RemotePlayer p) {
        int rgb = Color.HSBtoRGB((p.id * 0.618034F) % 1.0F, 0.55F, 0.85F);
        float r = (rgb >> 16 & 0xFF) / 255.0F, g = (rgb >> 8 & 0xFF) / 255.0F, b = (rgb & 0xFF) / 255.0F;

        GL11.glPushMatrix();
        GL11.glTranslatef(p.x, p.y - EYE_HEIGHT, p.z); // feet
        GL11.glRotatef(-p.yRot, 0.0F, 1.0F, 0.0F);       // face where they look (front is -z)
        GL11.glBegin(GL11.GL_QUADS);
        box(-0.25F, 0.0F, -0.125F, -0.01F, 0.75F, 0.125F, 0.2F, 0.25F, 0.55F); // left leg
        box(0.01F, 0.0F, -0.125F, 0.25F, 0.75F, 0.125F, 0.2F, 0.25F, 0.55F);   // right leg
        box(-0.25F, 0.75F, -0.125F, 0.25F, 1.45F, 0.125F, r, g, b);            // body, the player's colour
        box(-0.45F, 0.8F, -0.1F, -0.26F, 1.45F, 0.1F, r * 0.8F, g * 0.8F, b * 0.8F); // left arm
        box(0.26F, 0.8F, -0.1F, 0.45F, 1.45F, 0.1F, r * 0.8F, g * 0.8F, b * 0.8F);   // right arm
        GL11.glEnd();

        // Head tilts with where they look
        GL11.glTranslatef(0.0F, 1.45F, 0.0F);
        GL11.glRotatef(-p.xRot, 1.0F, 0.0F, 0.0F);
        GL11.glBegin(GL11.GL_QUADS);
        box(-0.25F, 0.0F, -0.25F, 0.25F, 0.5F, 0.25F, 0.93F, 0.78F, 0.62F);
        // Eyes on the front face, just in front of it
        GL11.glColor3f(0.1F, 0.1F, 0.15F);
        quadZ(-0.17F, 0.22F, -0.06F, 0.3F, -0.252F);
        quadZ(0.06F, 0.22F, 0.17F, 0.3F, -0.252F);
        GL11.glEnd();
        GL11.glPopMatrix();
    }

    private static void renderNameTag(RemotePlayer p, Player me) {
        GL11.glPushMatrix();
        GL11.glTranslatef(p.x, p.y - EYE_HEIGHT + 2.25F, p.z);
        // Face the camera: undo its turn and tilt
        GL11.glRotatef(-me.yRot, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-me.xRot, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(0.025F, -0.025F, 0.025F);
        GL11.glDisable(GL11.GL_DEPTH_TEST); // readable through walls
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        int w = Font.width(p.name, 1);
        Gui.fill(-w / 2.0F - 2, -2, w + 4, Font.GLYPH_HEIGHT + 4, 0x70000000);
        Font.draw(p.name, -w / 2.0F, 0, 1, 0xFFFFFF);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glPopMatrix();
    }

    /** An axis-aligned box inside an open GL_QUADS block, shaded per face like the world. */
    private static void box(float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b) {
        shade(r, g, b, 1.0F); // top
        GL11.glVertex3f(x0, y1, z0); GL11.glVertex3f(x0, y1, z1); GL11.glVertex3f(x1, y1, z1); GL11.glVertex3f(x1, y1, z0);
        shade(r, g, b, 0.5F); // bottom
        GL11.glVertex3f(x0, y0, z0); GL11.glVertex3f(x1, y0, z0); GL11.glVertex3f(x1, y0, z1); GL11.glVertex3f(x0, y0, z1);
        shade(r, g, b, 0.8F); // front and back
        GL11.glVertex3f(x0, y0, z0); GL11.glVertex3f(x0, y1, z0); GL11.glVertex3f(x1, y1, z0); GL11.glVertex3f(x1, y0, z0);
        GL11.glVertex3f(x0, y0, z1); GL11.glVertex3f(x1, y0, z1); GL11.glVertex3f(x1, y1, z1); GL11.glVertex3f(x0, y1, z1);
        shade(r, g, b, 0.6F); // sides
        GL11.glVertex3f(x0, y0, z0); GL11.glVertex3f(x0, y0, z1); GL11.glVertex3f(x0, y1, z1); GL11.glVertex3f(x0, y1, z0);
        GL11.glVertex3f(x1, y0, z0); GL11.glVertex3f(x1, y1, z0); GL11.glVertex3f(x1, y1, z1); GL11.glVertex3f(x1, y0, z1);
    }

    private static void quadZ(float x0, float y0, float x1, float y1, float z) {
        GL11.glVertex3f(x0, y0, z); GL11.glVertex3f(x0, y1, z); GL11.glVertex3f(x1, y1, z); GL11.glVertex3f(x1, y0, z);
    }

    private static void shade(float r, float g, float b, float f) {
        GL11.glColor3f(r * f, g * f, b * f);
    }
}
