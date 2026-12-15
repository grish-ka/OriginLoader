package com.grishka.originmp.client;

import com.mojang.rubydung.gui.Button;
import com.mojang.rubydung.gui.Font;
import com.mojang.rubydung.gui.Screen;
import com.mojang.rubydung.gui.Screens;
import com.mojang.rubydung.gui.TitleScreen;

/** Shown while connecting; closes itself once the world has arrived. */
public class ConnectingScreen extends Screen {
    private final String address;

    public ConnectingScreen(String address) {
        this.address = address;
    }

    @Override
    protected void init() {
        addButton(new Button((this.width - 200) / 2, (int) (this.height * 0.6F), 200, Button.DEFAULT_HEIGHT, "Cancel", this::onEscape));
    }

    @Override
    protected void onEscape() {
        MultiplayerClient.cancel();
        Screens.open(new MultiplayerScreen(new TitleScreen()));
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        super.render(mouseX, mouseY, partialTick);
        int dots = (int) (System.currentTimeMillis() / 400 % 4);
        Font.drawCentered("Connecting to " + this.address + ".".repeat(dots), this.width / 2.0F, this.height * 0.4F, 2, 0xFFFFFF);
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
