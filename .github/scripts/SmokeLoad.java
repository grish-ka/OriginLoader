import com.mojang.rubydung.ModInfo;
import com.mojang.rubydung.ModLoader;
import com.mojang.rubydung.OriginDirectories;
import com.mojang.rubydung.level.Tile;

/**
 * Release smoke test: loads the mods from an unpacked portable zip (user.home must point at the
 * folder holding .minecraft) without opening a window, and fails if itemAPI, helloMod, Origin Multiplayer,
 * Tools, Sprint or Fly didn't load.
 * Run: java -Duser.home=<dir> -cp <dir>/.minecraft/versions/rd-132211.jar SmokeLoad.java
 */
public class SmokeLoad {
    public static void main(String[] args) throws Exception {
        OriginDirectories.init();
        ModLoader.loadMods();
        ClassLoader cl = ModLoader.getModClassLoader();

        Class<?> blocks = Class.forName("com.grishka.itemapi.block.BlockIntegration", true, cl);
        int wrapped = 0;
        for (Tile t : Tile.tiles) {
            if (t == null) continue;
            Object item = blocks.getMethod("getItem", Tile.class).invoke(null, t);
            System.out.println("tile #" + t.id + " -> " + item);
            if (item == null) fail("tile #" + t.id + " has no item");
            wrapped++;
        }
        // grass + rock + helloMod's test block
        if (wrapped < 3) fail("expected at least 3 tiles with items, got " + wrapped + " (did helloMod load?)");

        // The mod list behind the Mods screen
        java.util.List<ModInfo> mods = ModLoader.getMods();
        for (ModInfo m : mods) System.out.println("mod " + m.id + " | " + m.name + " | " + m.version + " | loaded=" + m.isLoaded());
        if (mods.size() < 3) fail("expected at least 3 mods in ModLoader.getMods(), got " + mods.size());
        for (ModInfo m : mods) {
            if (!m.isLoaded()) fail("mod " + m.fileName + " failed to load: " + m.error);
        }
        ModInfo itemApi = mods.stream().filter(m -> m.id.equals("itemapi")).findFirst().orElse(null);
        if (itemApi == null || !itemApi.name.equals("itemAPI") || !itemApi.version.equals("1.0.1")) {
            fail("itemAPI's origin.json metadata was not picked up: " + itemApi);
        }
        if (mods.stream().noneMatch(m -> m.id.equals("originmp") && m.isLoaded())) fail("Origin Multiplayer did not load");
        for (String id : new String[] {"tools", "sprint", "fly"}) {
            if (mods.stream().noneMatch(m -> m.id.equals(id) && m.isLoaded())) fail("mod " + id + " did not load");
        }
        Class<?> itemApiClass = Class.forName("com.grishka.itemapi.ItemAPI", true, cl);
        for (String id : new String[] {"tools:pickaxe", "tools:axe", "tools:sword"}) {
            if (itemApiClass.getMethod("getItem", String.class).invoke(null, id) == null) fail("item " + id + " was not registered");
        }

        Object inv = Class.forName("com.grishka.itemapi.ItemAPI", true, cl).getMethod("getInventory").invoke(null);
        Object first = inv.getClass().getMethod("getStack", int.class).invoke(inv, 0);
        if (first == null) fail("creative inventory is empty");
        System.out.println("SMOKE OK: " + wrapped + " block items, slot 0 = " + first);
    }

    private static void fail(String why) {
        System.err.println("SMOKE FAILED: " + why);
        System.exit(1);
    }
}
