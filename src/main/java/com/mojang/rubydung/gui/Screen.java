package com.mojang.rubydung.gui;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.input.Keyboard;

/**
 * Base class for menus and other full-screen UIs. Open one with {@link Screens#open(Screen)}.
 *
 * <p>Override {@link #init()} to add buttons (it runs on every open, with {@link #width} and
 * {@link #height} set), {@link #render} to draw (call {@code super.render} to draw the buttons), and
 * the input methods to react. While a screen is open the mouse is free and the player can't move.
 * Rendering uses the same 2D state as the HUD: pixels, origin top-left, texturing off, blending on.
 */
public abstract class Screen {
    protected int width;
    protected int height;
    protected final List<Button> buttons = new ArrayList<>();

    /** Called by {@link Screens} with the display size before {@link #init()}. */
    final void setup(int width, int height) {
        this.width = width;
        this.height = height;
        this.buttons.clear();
        init();
    }

    public int getWidth() {
        return this.width;
    }

    public int getHeight() {
        return this.height;
    }

    /** Adds a button and returns it. Typically called from {@link #init()} or a screen-open listener. */
    public Button addButton(Button button) {
        this.buttons.add(button);
        return button;
    }

    public List<Button> getButtons() {
        return this.buttons;
    }

    /** Lay out buttons here. */
    protected void init() {
    }

    /** Called 60 times a second while open. */
    public void tick() {
    }

    /** Draws the screen. The default draws {@link #renderBackground()} and then every button. */
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        for (Button b : this.buttons) b.render(mouseX, mouseY);
    }

    /** A dark translucent wash over the world. */
    public void renderBackground() {
        Gui.gradient(0, 0, this.width, this.height, 0xA0101018, 0xC0101018);
    }

    /** A mouse button went down. The default presses the button under the cursor (left click). */
    public void mouseClicked(int x, int y, int button) {
        if (button != 0) return;
        for (Button b : new ArrayList<>(this.buttons)) {
            if (b.enabled && b.isHovered(x, y)) {
                b.press();
                return;
            }
        }
    }

    public void mouseReleased(int x, int y, int button) {
    }

    /** Mouse wheel; positive is away from the user. */
    public void mouseScrolled(int delta) {
    }

    /** A key went down. The default closes the screen on Esc via {@link #onEscape()}. */
    public void keyPressed(int key, char character) {
        if (key == Keyboard.KEY_ESCAPE) onEscape();
    }

    /** Esc was pressed. The default closes the screen. */
    protected void onEscape() {
        Screens.close();
    }

    /** Called when this screen stops being the current one. */
    public void onClose() {
    }

    /** True to stop the player and world ticking while open. */
    public boolean pausesGame() {
        return true;
    }

    /** True to slowly turn the camera around the world behind this screen (title-screen style). */
    public boolean showsPanorama() {
        return false;
    }

    /** True to hide mod HUDs (hotbars and the like) while open. */
    public boolean hidesHud() {
        return false;
    }
}
