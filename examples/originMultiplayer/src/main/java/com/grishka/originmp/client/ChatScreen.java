package com.grishka.originmp.client;

import com.grishka.originmp.net.Protocol;
import com.mojang.rubydung.gui.Screen;
import com.mojang.rubydung.gui.Screens;
import com.mojang.rubydung.gui.TextField;
import org.lwjgl.input.Keyboard;

/** T opens it: type a message, Enter sends, Esc cancels. The game keeps running behind it. */
public class ChatScreen extends Screen {
    private TextField field;

    @Override
    protected void init() {
        this.field = new TextField(6, this.height - 44, this.width - 12, 36);
        this.field.maxLength = Protocol.MAX_CHAT_LENGTH;
        this.field.focused = true;
    }

    @Override
    public void keyPressed(int key, char character) {
        if (key == Keyboard.KEY_RETURN) {
            String text = this.field.getText().strip();
            if (!text.isEmpty()) MultiplayerClient.sendChat(text);
            Screens.close();
        } else if (key == Keyboard.KEY_ESCAPE) {
            Screens.close();
        } else {
            this.field.keyPressed(key, character);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        this.field.render();
    }

    @Override
    public void tick() {
        // Kicked or disconnected while typing: the disconnect screen replaces this one
        if (!MultiplayerClient.isConnected()) Screens.close();
    }

    @Override
    public boolean pausesGame() {
        return false;
    }
}
