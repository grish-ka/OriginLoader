package com.grishka.originmp.client;

import com.grishka.originmp.net.Packet;
import com.mojang.rubydung.gui.Font;
import com.mojang.rubydung.gui.Gui;
import com.mojang.rubydung.gui.Screens;
import org.lwjgl.input.Keyboard;

/** Hold Tab while connected: everyone on the server with their ping. */
public final class PlayerListHud {
    private PlayerListHud() {}

    public static void render(int width, int height) {
        if (!MultiplayerClient.isConnected() || Screens.isOpen() || !Keyboard.isKeyDown(Keyboard.KEY_TAB)) return;
        Packet.PlayerList.Entry[] players = MultiplayerClient.getPlayerList();
        int rowH = 24, panelW = 420;
        int panelH = 50 + Math.max(1, players.length) * rowH;
        float x = (width - panelW) / 2.0F, y = 40;

        Gui.fill(x, y, panelW, panelH, 0xB0000000);
        Font.drawCentered(MultiplayerClient.getServerAddress() + " - " + players.length
            + (players.length == 1 ? " player" : " players"), width / 2.0F, y + 12, 2, 0xFFE070);
        float rowY = y + 40;
        for (Packet.PlayerList.Entry e : players) {
            Font.drawShadow(e.name(), x + 16, rowY, 2, 0xFFFFFF);
            String ping = e.pingMs() + " ms";
            int color = e.pingMs() < 100 ? 0x55FF55 : e.pingMs() < 300 ? 0xFFFF55 : 0xFF5555;
            Font.drawShadow(ping, x + panelW - 16 - Font.width(ping, 2), rowY, 2, color);
            rowY += rowH;
        }
    }
}
