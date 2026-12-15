package com.grishka.originmp.client;

import com.grishka.originmp.net.Protocol;
import com.mojang.rubydung.gui.Button;
import com.mojang.rubydung.gui.Font;
import com.mojang.rubydung.gui.Screen;
import com.mojang.rubydung.gui.Screens;
import com.mojang.rubydung.gui.TextField;
import org.lwjgl.input.Keyboard;

/** From the title screen: your name and a server address, then Connect. */
public class MultiplayerScreen extends Screen {
    private final Screen parent;
    private TextField name;
    private TextField address;
    private String error = "";

    public MultiplayerScreen(Screen parent) {
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 400, x = (this.width - w) / 2;
        int top = (int) (this.height * 0.30F);
        String oldName = this.name != null ? this.name.getText() : ClientConfig.getName();
        String oldAddress = this.address != null ? this.address.getText() : ClientConfig.getAddress();

        this.name = new TextField(x, top + 24, w, 36);
        this.name.maxLength = Protocol.MAX_NAME_LENGTH;
        this.name.setText(oldName);
        this.address = new TextField(x, top + 110, w, 36);
        this.address.maxLength = 255;
        this.address.placeholder = "host or host:port";
        this.address.setText(oldAddress);
        this.address.focused = true;

        addButton(new Button(x, top + 190, w, Button.DEFAULT_HEIGHT, "Connect", this::connect));
        addButton(new Button(x, top + 240, w, Button.DEFAULT_HEIGHT, "Back", this::onEscape));
    }

    private void connect() {
        String playerName = this.name.getText().strip();
        if (!Protocol.isValidName(playerName)) {
            this.error = "Names are 1-16 letters, digits or _";
            return;
        }
        String addr = this.address.getText().strip();
        if (addr.isEmpty()) {
            this.error = "Enter a server address";
            return;
        }
        String host = addr;
        int port = Protocol.DEFAULT_PORT;
        int colon = addr.lastIndexOf(':');
        if (colon > 0 && addr.indexOf(':') == colon) { // host:port (not an IPv6 address)
            host = addr.substring(0, colon);
            try {
                port = Integer.parseInt(addr.substring(colon + 1));
            } catch (NumberFormatException e) {
                this.error = "The port must be a number";
                return;
            }
        }
        ClientConfig.save(playerName, addr);
        MultiplayerClient.connect(host, port, playerName);
        Screens.open(new ConnectingScreen(host + ":" + port));
    }

    @Override
    public void mouseClicked(int x, int y, int button) {
        this.name.mouseClicked(x, y, button);
        this.address.mouseClicked(x, y, button);
        super.mouseClicked(x, y, button);
    }

    @Override
    public void keyPressed(int key, char character) {
        if (key == Keyboard.KEY_TAB) {
            boolean toAddress = this.name.focused;
            this.name.focused = !toAddress;
            this.address.focused = toAddress;
        } else if (key == Keyboard.KEY_RETURN) {
            connect();
        } else if (!this.name.keyPressed(key, character) && !this.address.keyPressed(key, character)) {
            super.keyPressed(key, character);
        }
    }

    @Override
    protected void onEscape() {
        Screens.open(this.parent);
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        super.render(mouseX, mouseY, partialTick);
        int top = (int) (this.height * 0.30F);
        Font.drawCentered("Multiplayer", this.width / 2.0F, top - 70, 4, 0xFFFFFF);
        Font.drawShadow("Your name", this.name.x, top, 2, 0xC0C0C0);
        this.name.render();
        Font.drawShadow("Server address", this.address.x, top + 86, 2, 0xC0C0C0);
        this.address.render();
        if (!this.error.isEmpty()) {
            Font.drawCentered(this.error, this.width / 2.0F, top + 160, 2, 0xFF6060);
        }
        Font.drawCentered("Default port " + Protocol.DEFAULT_PORT, this.width / 2.0F, top + 300, 2, 0x909090);
    }

    @Override
    public boolean showsPanorama() {
        return true;
    }

    @Override
    public boolean hidesHud() {
        return true;
    }
}
