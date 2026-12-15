package com.grishka.originmp.client;

import com.mojang.rubydung.OriginDirectories;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Properties;

/** Remembers your name and the last server in .minecraft/config/originmp.properties. */
public final class ClientConfig {
    private static final File FILE = new File(new File(OriginDirectories.MINECRAFT_DIR, "config"), "originmp.properties");
    private static final Properties PROPS = new Properties();
    private static boolean loaded;

    private ClientConfig() {}

    private static void load() {
        if (loaded) return;
        loaded = true;
        if (FILE.isFile()) {
            try (FileReader r = new FileReader(FILE)) {
                PROPS.load(r);
            } catch (IOException ignored) {
            }
        }
    }

    public static String getName() {
        load();
        return PROPS.getProperty("name", "Player" + (100 + (int) (Math.random() * 900)));
    }

    public static String getAddress() {
        load();
        return PROPS.getProperty("address", "localhost");
    }

    public static void save(String name, String address) {
        load();
        PROPS.setProperty("name", name);
        PROPS.setProperty("address", address);
        FILE.getParentFile().mkdirs();
        try (FileWriter w = new FileWriter(FILE)) {
            PROPS.store(w, "Origin Multiplayer");
        } catch (IOException ignored) {
        }
    }
}
