# Tools

Tools (`examples/toolsMod`, mod id `tools`, version 1.0.0) adds a pickaxe, an axe and a sword. It is
an add-on for [itemAPI](itemapi.md): put both jars in `.minecraft/mods`. There is no crafting yet,
so every player starts with one of each in the inventory.

Blocks break instantly in this game, so the tools don't mine faster. Each one does something
special instead.

| Tool | What it does |
| --- | --- |
| Pickaxe | Breaking rock also breaks all the rock touching it: a 3x3x3 area. It never digs below y 1 |
| Axe | Breaking a block also chops the column of the same block stacked on top of it, like felling a tree |
| Sword | Doesn't break blocks. Using it (left click on a block) dashes you about 5 blocks the way you face; only from the ground |

Outside creative mode (`ItemAPI.creative = false`), the extra blocks the pickaxe and axe break go
into your inventory, the same as the block you broke.

## Multiplayer

The extra blocks are ordinary block changes, so the server sends them to everyone. Only the
players who want the tools need the mod; the server doesn't.

It comes in the portable zip, and each release also has it as a separate download.

## Building

```
cd examples/toolsMod
../../gradlew build
```

It compiles against the newest loader jar in `build/libs` and the itemAPI jar in
`examples/itemAPI/build/libs`, so build both first. The jar is `build/libs/toolsMod-1.0.0.jar`.
