import com.mojang.rubydung.OriginDirectories;
import com.mojang.rubydung.level.Level;
import java.io.File;
import java.nio.file.Files;

/**
 * Release test: the world survives a save and a reload, without opening a window.
 * Run: java -Duser.home=<empty dir> -cp <dir>/.minecraft/versions/rd-132211.jar WorldSaveLoad.java
 */
public class WorldSaveLoad {
    // A fresh world is solid up to y = 64 * 2 / 3 = 42 and air above it
    private static final int[] PLACED = {10, 50, 10};  // air -> block
    private static final int[] DUG = {20, 10, 20};     // block -> air

    public static void main(String[] args) throws Exception {
        OriginDirectories.init();
        File save = Level.saveFile();
        if (save.exists()) fail(save + " already exists; run with an empty user.home");

        // 1. No save yet: a fresh world
        Level level = new Level(256, 256, 64);
        expect(level, PLACED, 0, "fresh world");
        expect(level, DUG, 1, "fresh world");

        // 2. Change two blocks and save
        level.setTile(PLACED[0], PLACED[1], PLACED[2], 1);
        level.setTile(DUG[0], DUG[1], DUG[2], 0);
        level.save();
        if (!save.isFile()) fail("save() wrote no " + save);
        if (new File(save.getPath() + ".tmp").exists()) fail("save() left its .tmp file behind");
        System.out.println("saved " + save + " (" + save.length() + " bytes)");

        // 3. A new Level, as on the next launch, must load both changes
        Level reloaded = new Level(256, 256, 64);
        expect(reloaded, PLACED, 1, "reloaded world");
        expect(reloaded, DUG, 0, "reloaded world");

        // 4. With saving off (e.g. connected to a server), save() must leave the file alone
        byte[] before = Files.readAllBytes(save.toPath());
        reloaded.setSavingEnabled(false);
        reloaded.setTile(PLACED[0], PLACED[1], PLACED[2], 0);
        reloaded.save();
        if (!java.util.Arrays.equals(before, Files.readAllBytes(save.toPath()))) fail("save() wrote while saving was off");

        // 5. A damaged save: a fresh world rather than a crash or a half-loaded one
        Files.write(save.toPath(), new byte[] {0x1f, (byte) 0x8b, 8, 0, 1, 2, 3});
        Level fallback = new Level(256, 256, 64);
        expect(fallback, PLACED, 0, "world after a damaged save");
        expect(fallback, DUG, 1, "world after a damaged save");

        System.out.println("WORLD SAVE/LOAD OK");
    }

    private static void expect(Level level, int[] pos, int tile, String what) {
        int got = level.getTile(pos[0], pos[1], pos[2]);
        System.out.println(what + ": block at " + pos[0] + "," + pos[1] + "," + pos[2] + " = " + got);
        if (got != tile) fail(what + ": expected " + tile + " at " + pos[0] + "," + pos[1] + "," + pos[2] + ", got " + got);
    }

    private static void fail(String message) {
        System.err.println("FAIL: " + message);
        System.exit(1);
    }
}
