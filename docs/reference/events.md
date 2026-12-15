# Engine Events

`com.mojang.rubydung.event.OriginEvents` lets mods react to input, draw on screen and take part in
block placing and breaking. Register listeners in your mod's `init()`. Listeners run in
registration order. An exception in one listener is logged and doesn't stop the others.

With no listeners registered, the game behaves exactly like vanilla rd-132211.

## HUD rendering

```java
OriginEvents.registerHudRenderer((width, height, partialTick) -> { /* draw */ });
```

Runs every frame after the world is drawn. The projection is `glOrtho(0, width, height, 0, -100, 100)`
(origin top-left, y down) and the modelview is identity. Depth test, fog and face culling are off,
alpha blending is on, and texturing is off. The engine restores its own state afterwards.

## Keyboard

```java
OriginEvents.registerKeyListener((key, down) -> key == Keyboard.KEY_G && down);
```

`key` is an LWJGL `Keyboard.KEY_*` code. Return `true` to consume the event: later listeners and
the engine won't see it.

## Mouse

```java
OriginEvents.registerMouseListener(new MouseListener() {
    @Override public boolean onButton(int button, boolean down, int x, int y) { return false; }
    @Override public boolean onWheel(int delta) { return false; }
});
```

`button` is 0 (left), 1 (right) or 2 (middle). `x, y` are screen pixels from the top-left. Return
`true` from `onButton` to stop the engine placing or breaking a block for that click.

While a [screen](menus.md) is open, it gets every key and mouse event; these listeners don't.

## Capturing input

```java
OriginEvents.setInputCaptured(true);
```

Use this while your mod shows a screen. The player stops moving and turning, and world clicks are
ignored, but key and mouse listeners still get every event. Release the mouse yourself with
`Mouse.setGrabbed(false)`, and grab it again when the screen closes.

## Block place

```java
OriginEvents.registerBlockPlace(event -> {
    event.tileId = myTile.id;   // what to place (default Tile.TERRAIN_ID)
    // or event.cancel();
});
```

Fired when the player places a block, before the level changes. Has `level`, `x`, `y`, `z`.

## Block break

```java
OriginEvents.registerBlockBreak(event -> {
    if (event.tile == Tile.rock) event.cancel();
});
```

Fired when the player breaks a block, before the level changes. `event.tile` is the tile as drawn
(terrain is resolved through world generators).

## Screen open

```java
OriginEvents.registerScreenOpen(screen -> {
    if (screen instanceof TitleScreen) screen.addButton(new Button(10, 10, 120, 30, "Hi", () -> {}));
});
```

Runs whenever a screen opens, after its `init()` has laid out its buttons. See
[Menus and Screens](menus.md).

## Post-init

```java
OriginEvents.registerPostInit(() -> { /* every mod's init() has run */ });
```

Runs once after all mods are initialized and before the texture atlas is baked.

---

*Back to the [index](../README.md).*
