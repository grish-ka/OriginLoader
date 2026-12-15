# itemAPI

`itemapi` 1.0.1 is a library mod that adds items, item stacks, a 36-slot player inventory with a
hotbar, an inventory screen, and block items for every tile. Other mods use it to add items and
blocks without writing any inventory or UI code.

Source: `examples/itemAPI/`. Built jar: `examples/itemAPI/build/libs/itemAPI-1.0.1.jar`. Drop it
into `.minecraft/mods/`.

## Playing with itemAPI

- The hotbar sits at the bottom of the screen. **1–9** pick a slot; the **mouse wheel** cycles
  through them.
- **Placing** places the block in the selected slot. With an empty slot you place nothing.
- **E** or **I** opens the inventory: a 9x3 grid above your hotbar row. **E**, **I** or **Esc**
  closes it. The world keeps running behind it.
  - Hover over a stack to see the item's name.
  - Left click picks up a stack, then places, merges or swaps it. You can also drag a stack
    onto another slot and let go.
  - Right click picks up half a stack, or places one item from the stack you hold.
  - **1–9** still pick the hotbar slot while it is open.
  - Closing the screen puts any held stack back into the inventory.

### Creative mode

The game runs in **creative mode** (`ItemAPI.creative = true`, the default):

- Your inventory starts with one of every block item, including blocks from other mods.
- The inventory screen shows a **creative menu** above your inventory: every registered item,
  from itemAPI and from other mods. Left click an item to take a full stack, or right click to take
  one. The mouse wheel scrolls the menu when it has more than three rows. To delete a stack, click
  it onto the menu or drag it there. The menu gets a red outline while you hold a stack over it.
- Placing never uses up the item.
- Breaking a block doesn't add anything to your inventory.

The **Creative: On / Off** button above the inventory screen switches modes while you play. With
creative off you get survival behaviour: placing uses one item, and breaking adds the block's drop
to your inventory (merged into matching stacks first, then into empty slots). A mod can start the
game in survival by setting `ItemAPI.creative = false` in its `init()`; the inventory then starts
empty.

## Adding a block

```java
import com.grishka.itemapi.ItemAPI;
import com.mojang.rubydung.TextureRegistry;
import com.mojang.rubydung.level.Tile;

public class MyMod {
    public static Tile ruby;

    public static void init() {
        int[] slot = TextureRegistry.registerModTexture("assets/mymod/ruby_block.png", MyMod.class.getClassLoader());
        ruby = new Tile(slot[0], slot[1]);
        ItemAPI.registerBlock("mymod:ruby_block", ruby, "Ruby Block");
    }
}
```

That gives the block an inventory item, a hotbar icon, placement, and a default drop (itself).

A tile that no mod registers still gets an item. After every mod has loaded, itemAPI wraps it as
`itemapi:tile_<id>`. `BlockItem.fromTile(tile)` returns a tile's item and creates one if needed.

## Adding an item

```java
Item ruby = ItemAPI.registerItem(
    new Item("mymod:ruby", "Ruby")
        .setTexture("assets/mymod/ruby.png", MyMod.class.getClassLoader())
        .setMaxStackSize(16));
```

Item ids are namespaced, `modid:name`. Subclass `Item` to react to the player:

| Callback | When |
| --- | --- |
| `onUse(stack, level, x, y, z)` | Left click on a block with this item in hand. (x, y, z) is the empty cell next to the targeted face. Block items place their block instead. |
| `onAttack(stack, level, x, y, z, tile) → boolean` | Right click on a block. Return `false` to stop the block from breaking. |
| `onBlockBreak(stack, level, x, y, z, tile)` | The block broke while this item was in hand. |

A callback may shrink the stack. An empty stack is removed from the slot.

## Custom drops

```java
ItemAPI.setDrop(ruby, tile -> new ItemStack(ItemAPI.getItem("mymod:ruby"), 2));
BlockDropRegistry.setDrop(Tile.rock, new ItemStack(ItemAPI.getItem("mymod:pebble"), 3));
```

Return `null` or an empty stack to drop nothing. Drops only reach the inventory in survival (`ItemAPI.creative = false`).

## Reference

| Class | Purpose |
| --- | --- |
| `ItemAPI` | Facade: `registerItem`, `registerBlock`, `getItem`, `getBlockItem`, `setDrop`, `getInventory`, `openInventory()`, `creative` |
| `client.InventoryScreen` | The inventory as an engine [`Screen`](../reference/menus.md); open it with `ItemAPI.openInventory()` |
| `client.Gui` | Item drawing for HUDs and screens: `drawStack`, `drawIcon`, `drawCube` |
| `item.Item` | Item type: `id`, `getNumericId()`, `getName()`, `getMaxStackSize()` (default 64), icon (`setIcon(u, v)` / `setTexture(path, loader)`), callbacks |
| `item.ItemStack` | Item and count: `isEmpty`, `split(n)`, `merge(other)` → leftover, `copy`, `grow`, `shrink` |
| `item.ItemRegistry` | `ItemRegistry.get()`: `register`, `getItem(String)`, `getItem(int)`, `getItems()` |
| `block.BlockItem` | Item that places a tile; `getTile()`, `fromTile(tile)` |
| `block.BlockIntegration` | Tile ↔ block item lookup; registers `itemapi:grass` and `itemapi:rock` |
| `block.BlockDropRegistry` | `setDrop(tile, fn)`, `setDrop(tile, stack)`, `getDrop(tile)` |
| `inventory.Inventory` | 36 slots (0–8 hotbar): `getStack`, `setStack`, `add`, `getSelectedSlot`, `setSelectedSlot`, `scroll`, `consumeSelected` |

## Depending on itemAPI

Compile against `itemAPI-1.0.1.jar` (`compileOnly`) and install both jars. Mods share one class
loader, so it doesn't matter which jar loads first.

---

*Back to the [index](../README.md).*
