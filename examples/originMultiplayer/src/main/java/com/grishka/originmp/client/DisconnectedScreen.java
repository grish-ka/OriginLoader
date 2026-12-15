package com.grishka.originmp.client;

import com.mojang.rubydung.gui.Button;
import com.mojang.rubydung.gui.Font;
import com.mojang.rubydung.gui.Screen;
import com.mojang.rubydung.gui.Screens;
import com.mojang.rubydung.gui.TitleScreen;

/** Why the connection ended (refused, kicked, lost...), with a way back. */
public class DisconnectedScreen extends Screen {
    private final String reason;

    public DisconnectedScreen(String reason) {
        this.reason = reason;
    }

    @Override
    protected void init() {
        addButton(new Button((this.width - 300) / 2, (int) (this.height * 0.6F), 300, Button.DEFAULT_HEIGHT, "Back to Title", this::onEscape));
    }

    @Override
    protected void onEscape() {
        Screens.open(new TitleScreen());
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        super.render(mouseX, mouseY, partialTick);
        Font.drawCentered("Disconnected", this.width / 2.0F, this.height * 0.3F, 4, 0xFFFFFF);
        Font.drawCentered(Font.trim(this.reason, this.width - 40, 2), this.width / 2.0F, this.height * 0.3F + 60, 2, 0xFF9090);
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
