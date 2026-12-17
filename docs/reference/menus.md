# Menus and Screens

OriginLoader starts on a **title screen** and has a **pause menu**. Mods can add buttons to both,
add text to the title screen, and build screens of their own. Everything is in
`com.mojang.rubydung.gui`.

## Built-in screens

| Screen | When | Buttons |
| --- | --- | --- |
| `TitleScreen` | At launch, and after **Quit to Title** | Play, *mod buttons*, Mods, Quit |
| `PauseScreen` | **Esc** in game | Resume, Save Level, Mods, *mod buttons*, Quit to Title |
| `ModListScreen` | **Mods** on either screen | Back |

- **Behind the title screen** the world turns slowly. The game is paused while the title or pause
  screen is open.
- **Mods screen:** lists every jar in `.minecraft/mods` with its name, version and description from
  `origin.json` (see [API Reference](api.md#mod-metadata)). A failed mod shows its error. The mouse
  wheel scrolls the list.
- **Esc** opens the pause menu. While a mod has input captured (e.g. itemAPI's inventory), Esc
  doesn't open it; close the mod's screen first.
- **Quitting:** Esc no longer quits the game. Use **Quit** on the title screen, or close the window.

## Adding buttons and text

Call these from your mod's `init()`:

```java
import com.mojang.rubydung.gui.Menus;
import com.mojang.rubydung.gui.Screens;

Menus.addTitleButton("My Mod Settings", () -> Screens.open(new MySettingsScreen()));
Menus.addPauseButton("Teleport Home", MyMod::goHome);
Menus.addBrandingLine("MyMod 2.1");                       // fixed text, bottom-left of the title
Menus.addBrandingLine(() -> "Worlds: " + countWorlds());  // re-read every frame
```

Title buttons go between Play and Mods. Pause buttons go between Mods and Quit to Title. If an
action throws, the error is logged instead of crashing the game.

## Changing any screen

A screen-open listener runs after a screen has laid out its own buttons:

```java
OriginEvents.registerScreenOpen(screen -> {
    if (screen instanceof PauseScreen) {
        screen.addButton(new Button(10, 10, 160, 30, "Debug", MyMod::toggleDebug));
    }
});
```

## Writing a screen

```java
public class MySettingsScreen extends Screen {
    private final Screen parent;

    public MySettingsScreen(Screen parent) { this.parent = parent; }

    @Override
    protected void init() {                          // runs on every open; width/height are set
        int x = (width - Button.DEFAULT_WIDTH) / 2;
        addButton(new Button(x, height / 2, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT,
            "Done", () -> Screens.open(parent)));
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        super.render(mouseX, mouseY, partialTick);   // background, then the buttons
        Font.drawCentered("My Mod Settings", width / 2f, 60, 3, 0xFFFFFF);
    }

    @Override
    protected void onEscape() { Screens.open(parent); }
}
```

`Screens.open(screen)` frees the mouse and shows the screen. `Screens.close()` returns to the game
and grabs the mouse again. Only one screen is open at a time, and opening one replaces the current
one. Screens render with the same 2D state as the HUD: pixel coordinates, origin top-left, blending on.

### `Screen` methods to override

| Method | Default |
| --- | --- |
| `init()` | Nothing. Add buttons here. |
| `render(mouseX, mouseY, partialTick)` | Dark background, then every button |
| `tick()` | Nothing; called 60 times a second |
| `mouseClicked(x, y, button)` | Presses the button under the cursor (left click) |
| `mouseReleased(x, y, button)`, `mouseScrolled(delta)` | Nothing |
| `keyPressed(key, character)` | Esc calls `onEscape()` |
| `onEscape()` | `Screens.close()` |
| `onClose()` | Nothing; called when the screen stops being current |
| `pausesGame()` | `true`: the player and world stop |
| `showsPanorama()` | `false`: `true` turns the camera slowly, like the title screen |
| `hidesHud()` | `false`: `true` hides mod HUDs such as itemAPI's hotbar |

## Drawing helpers

| Helper | Description |
| --- | --- |
| `Font.draw(text, x, y, scale, rgb)` | Built-in 5x7 pixel font; `scale` multiplies each pixel |
| `Font.drawShadow(...)`, `Font.drawCentered(text, centerX, y, scale, rgb)` | With a drop shadow |
| `Font.width(text, scale)`, `Font.trim(text, maxWidth, scale)` | Measuring and shortening with "..." |
| `Gui.fill(x, y, w, h, argb)`, `Gui.gradient(...)`, `Gui.border(...)` | Rectangles; colours are `0xAARRGGBB` |
| `Button` | `x`, `y`, `width`, `height`, `label`, `enabled`, `visible`; `Button.DEFAULT_WIDTH` × `DEFAULT_HEIGHT` is 300 × 40 |

## Other API

| Member | Description |
| --- | --- |
| `ModLoader.getMods()` | Every mod jar as a `ModInfo` (`id`, `name`, `version`, `description`, `fileName`, `isLoaded()`, `error`) |
| `OriginVersion.get()` | The running OriginLoader version, e.g. `1.0.1-alpha.1`, also when running from source |
| `OriginVersion.isDev()` | True when not running from the built jar (`gradlew run`, an IDE) |
| `RubyDung.getInstance()` | The game: `quit()`, `saveLevel()`, `getLevel()`, `getPlayer()` |
| `TextField` | One-line text box: `render()`, forward `mouseClicked` and `keyPressed` to it, `getText()` / `setText()`, `focused`, `maxLength`, `placeholder`. Key repeat is on while a screen is open |
| `Level.getBlocks()` / `setBlocks(byte[])` | Copy out or replace every block at once (`(y * height + z) * width + x`); `setBlocks` recalculates light and redraws |
| `Level.setSavingEnabled(boolean)` | Turn saving to `level.dat` off while showing a world that isn't the player's; the pause menu's Save button shows "Saving Off" |
| `Player.teleport(x, y, z)` | Move the player (camera position) and stop its movement |

---

*Back to the [index](../README.md).*
