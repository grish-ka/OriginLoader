package com.mojang.rubydung.gui;

import com.mojang.rubydung.ModInfo;
import com.mojang.rubydung.ModLoader;
import java.util.List;

/** Lists every mod jar with its name, version and description; failed mods show their error. */
public class ModListScreen extends Screen {
    private static final int ENTRY_H = 64;
    private static final int LIST_W = 640;

    private final Screen parent;
    private int scroll; // index of the first visible entry

    public ModListScreen(Screen parent) {
        this.parent = parent;
    }

    private int listTop() {
        return 90;
    }

    private int visibleEntries() {
        return Math.max(1, (this.height - listTop() - 80) / ENTRY_H);
    }

    private int maxScroll() {
        return Math.max(0, ModLoader.getMods().size() - visibleEntries());
    }

    @Override
    protected void init() {
        addButton(new Button((this.width - 200) / 2, this.height - 60, 200, Button.DEFAULT_HEIGHT, "Back", this::onEscape));
    }

    @Override
    protected void onEscape() {
        if (this.parent != null) Screens.open(this.parent); else Screens.close();
    }

    @Override
    public void mouseScrolled(int delta) {
        this.scroll = Math.max(0, Math.min(maxScroll(), this.scroll + (delta > 0 ? -1 : 1)));
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        List<ModInfo> mods = ModLoader.getMods();
        Font.drawCentered("Mods (" + mods.size() + ")", this.width / 2.0F, 40, 3, 0xFFFFFF);

        float x = (this.width - LIST_W) / 2.0F;
        if (mods.isEmpty()) {
            Font.drawCentered("No mods installed.", this.width / 2.0F, listTop() + 20, 2, 0xC0C0C0);
            Font.drawCentered("Put mod jars in .minecraft/mods", this.width / 2.0F, listTop() + 44, 2, 0x909090);
        }

        int visible = visibleEntries();
        this.scroll = Math.min(this.scroll, maxScroll());
        for (int i = 0; i < visible && this.scroll + i < mods.size(); i++) {
            ModInfo mod = mods.get(this.scroll + i);
            float y = listTop() + i * ENTRY_H;
            Gui.fill(x, y, LIST_W, ENTRY_H - 6, 0x90000000);
            Gui.fill(x, y, 4, ENTRY_H - 6, mod.isLoaded() ? 0xFF55CC55 : 0xFFDD4444);

            String title = mod.name;
            Font.drawShadow(Font.trim(title, LIST_W - 200, 2), x + 14, y + 8, 2, 0xFFFFFF);
            String version = mod.version;
            Font.drawShadow(version, x + LIST_W - 12 - Font.width(version, 2), y + 8, 2, 0xA0A0A0);

            String second = mod.isLoaded()
                ? (mod.description.isEmpty() ? mod.fileName : mod.description)
                : "Failed: " + mod.error;
            Font.drawShadow(Font.trim(second, LIST_W - 28, 2), x + 14, y + 32, 2, mod.isLoaded() ? 0xB0B0B0 : 0xFF7070);
        }

        // Scrollbar when the list doesn't fit
        int max = maxScroll();
        if (max > 0) {
            float trackH = visible * ENTRY_H - 6;
            float thumbH = trackH * visible / mods.size();
            float thumbY = listTop() + (trackH - thumbH) * this.scroll / max;
            Gui.fill(x + LIST_W + 6, listTop(), 6, trackH, 0x60FFFFFF);
            Gui.fill(x + LIST_W + 6, thumbY, 6, thumbH, 0xE0FFFFFF);
        }

        for (Button b : this.buttons) b.render(mouseX, mouseY);
    }

    @Override
    public boolean showsPanorama() {
        return this.parent != null && this.parent.showsPanorama();
    }

    @Override
    public boolean hidesHud() {
        return true;
    }
}
