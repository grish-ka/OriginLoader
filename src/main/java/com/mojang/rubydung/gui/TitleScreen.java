package com.mojang.rubydung.gui;

import com.mojang.rubydung.ModInfo;
import com.mojang.rubydung.ModLoader;
import com.mojang.rubydung.OriginVersion;
import com.mojang.rubydung.RubyDung;
import java.util.ArrayList;
import java.util.List;

/** The screen shown at launch: Play, any mod buttons, Mods and Quit, over the slowly turning world. */
public class TitleScreen extends Screen {
    @Override
    protected void init() {
        int x = (this.width - Button.DEFAULT_WIDTH) / 2;
        int y = (int) (this.height * 0.42F);
        int step = Button.DEFAULT_HEIGHT + 10;

        addButton(new Button(x, y, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, "Play", Screens::close));
        for (Menus.Entry e : Menus.getTitleButtons()) {
            y += step;
            addButton(new Button(x, y, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, e.label, e.action));
        }
        y += step;
        addButton(new Button(x, y, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, "Mods", () -> Screens.open(new ModListScreen(this))));
        y += step;
        addButton(new Button(x, y, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, "Quit", () -> RubyDung.getInstance().quit()));
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        Gui.gradient(0, 0, this.width, this.height, 0x60101830, 0xB0101018);

        float titleY = this.height * 0.16F;
        Font.drawCentered("OriginLoader", this.width / 2.0F, titleY, 7, 0xFFFFFF);
        Font.drawCentered("rd-132211 mod loader", this.width / 2.0F, titleY + 7 * 7 + 14, 2, 0xFFE070);

        for (Button b : this.buttons) b.render(mouseX, mouseY);

        // Corner text: loader version, mod count, then lines from mods
        List<String> lines = new ArrayList<>();
        lines.add("OriginLoader " + (OriginVersion.isDev() ? "dev " : "") + OriginVersion.get());
        int loaded = 0, failed = 0;
        for (ModInfo m : ModLoader.getMods()) {
            if (m.isLoaded()) loaded++; else failed++;
        }
        lines.add(loaded + (loaded == 1 ? " mod" : " mods") + " loaded" + (failed > 0 ? ", " + failed + " failed" : ""));
        lines.addAll(Menus.getBrandingLines());
        float lineY = this.height - 10 - lines.size() * Font.LINE_HEIGHT * 2;
        for (String line : lines) {
            Font.drawShadow(line, 10, lineY, 2, 0xFFFFFF);
            lineY += Font.LINE_HEIGHT * 2;
        }
    }

    @Override
    protected void onEscape() {
        // Nothing to go back to: use Quit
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
