package com.mojang.rubydung.gui;

import com.mojang.rubydung.RubyDung;

/** Esc in game: Resume, Save Level, Mods, any mod buttons, Quit to Title. */
public class PauseScreen extends Screen {
    private int savedTicks; // shows "Level Saved" for a moment after saving
    private Button save;

    @Override
    protected void init() {
        int x = (this.width - Button.DEFAULT_WIDTH) / 2;
        int y = (int) (this.height * 0.32F);
        int step = Button.DEFAULT_HEIGHT + 10;

        addButton(new Button(x, y, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, "Resume", Screens::close));
        y += step;
        this.save = addButton(new Button(x, y, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, "Save Level", () -> {
            RubyDung.getInstance().saveLevel();
            this.savedTicks = 120;
        }));
        y += step;
        addButton(new Button(x, y, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, "Mods", () -> Screens.open(new ModListScreen(this))));
        for (Menus.Entry e : Menus.getPauseButtons()) {
            y += step;
            addButton(new Button(x, y, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, e.label, e.action));
        }
        y += step;
        addButton(new Button(x, y, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, "Quit to Title", () -> {
            RubyDung.getInstance().saveLevel();
            Screens.open(new TitleScreen());
        }));
    }

    @Override
    public void tick() {
        if (this.savedTicks > 0) this.savedTicks--;
        // A mod showing a world that isn't yours (e.g. multiplayer) turns saving off
        boolean canSave = RubyDung.getInstance().getLevel().isSavingEnabled();
        this.save.enabled = canSave;
        this.save.label = !canSave ? "Saving Off" : this.savedTicks > 0 ? "Level Saved" : "Save Level";
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        Font.drawCentered("Game Paused", this.width / 2.0F, this.height * 0.18F, 4, 0xFFFFFF);
        for (Button b : this.buttons) b.render(mouseX, mouseY);
    }
}
