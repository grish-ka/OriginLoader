package com.grishka.originmp;

import com.grishka.originmp.client.ChatHud;
import com.grishka.originmp.client.ChatScreen;
import com.grishka.originmp.client.ClientConfig;
import com.grishka.originmp.client.ConnectingScreen;
import com.grishka.originmp.client.MultiplayerClient;
import com.grishka.originmp.client.MultiplayerScreen;
import com.grishka.originmp.client.PlayerListHud;
import com.grishka.originmp.client.PlayerRenderer;
import com.grishka.originmp.net.Protocol;
import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.event.OriginEvents;
import com.mojang.rubydung.gui.Button;
import com.mojang.rubydung.gui.Menus;
import com.mojang.rubydung.gui.PauseScreen;
import com.mojang.rubydung.gui.Screens;
import com.mojang.rubydung.gui.TitleScreen;
import org.lwjgl.input.Keyboard;

/**
 * Origin Multiplayer, client side. Adds a Multiplayer button to the title screen; while connected,
 * T opens chat and holding Tab shows the player list. The server is in {@code server.OriginServer}.
 *
 * <p>Connect at startup with {@code -Doriginmp.connect=host[:port]} and optionally
 * {@code -Doriginmp.name=YourName}.
 */
public class OriginMultiplayerMod {
    public static final String VERSION = "1.0.0";
    private static boolean autoConnectDone;

    public static void init() {
        OriginLogger.LOGGER.info("[originmp] Origin Multiplayer " + VERSION + " (protocol " + Protocol.VERSION + ")");

        Menus.addTitleButton("Multiplayer", () -> Screens.open(new MultiplayerScreen(Screens.current())));

        OriginEvents.registerTick(() -> {
            autoConnect();
            MultiplayerClient.tick();
        });
        OriginEvents.registerWorldRender(PlayerRenderer::render);
        OriginEvents.registerHudRenderer((w, h, a) -> {
            ChatHud.render(w, h);
            PlayerListHud.render(w, h);
        });
        OriginEvents.registerKeyListener((key, down) -> {
            if (key == Keyboard.KEY_T && down && MultiplayerClient.isConnected()) {
                Screens.open(new ChatScreen());
                return true;
            }
            return false;
        });
        OriginEvents.registerScreenOpen(screen -> {
            if (!MultiplayerClient.isConnected()) return;
            if (screen instanceof TitleScreen) {
                // "Quit to Title" from the pause menu: leave the server
                MultiplayerClient.leave();
            } else if (screen instanceof PauseScreen) {
                // Quit to Title leaves the server (the TitleScreen branch above); name it for what it does
                for (Button b : screen.getButtons()) {
                    if (b.label.equals("Quit to Title")) b.label = "Disconnect";
                }
            }
        });
    }

    /** {@code -Doriginmp.connect=host[:port]}: connect as soon as the game is up. */
    private static void autoConnect() {
        if (autoConnectDone) return;
        autoConnectDone = true;
        String target = System.getProperty("originmp.connect");
        if (target == null || target.isBlank()) return;
        String host = target;
        int port = Protocol.DEFAULT_PORT;
        int colon = target.lastIndexOf(':');
        if (colon > 0) {
            host = target.substring(0, colon);
            port = Integer.parseInt(target.substring(colon + 1));
        }
        String name = System.getProperty("originmp.name", ClientConfig.getName());
        OriginLogger.LOGGER.info("[originmp] Auto-connecting to " + host + ":" + port + " as " + name);
        MultiplayerClient.connect(host, port, name);
        Screens.open(new ConnectingScreen(host + ":" + port));
    }
}
