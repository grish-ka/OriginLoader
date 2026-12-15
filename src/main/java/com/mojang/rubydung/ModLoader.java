// src/main/java/com/mojang/rubydung/ModLoader.java
package com.mojang.rubydung;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// import local systems
import com.mojang.rubydung.OriginDirectories;
import com.mojang.rubydung.OriginLogger;
import com.mojang.rubydung.event.OriginEvents;
import com.mojang.rubydung.level.IWorldGenerator;

public class ModLoader {
    // A list to hold all registered mod generators
    public static final List<IWorldGenerator> GENERATORS = new ArrayList<>();
    public static int terrainTextureId;

    /** One class loader for every mod jar, so mods can use each other's classes (e.g. itemAPI). */
    private static URLClassLoader modClassLoader;

    public static void registerGenerator(IWorldGenerator gen) {
        OriginLogger.LOGGER.info("Registering world generator: " + gen.getClass().getName());
        GENERATORS.add(gen);
    }

    /** The class loader shared by all mods, or null before {@link #loadMods()}. */
    public static ClassLoader getModClassLoader() {
        return modClassLoader;
    }

    public static void loadMods() {
        File[] files = OriginDirectories.MODS_DIR.listFiles((dir, name) -> name.endsWith(".jar"));
        if (files == null) files = new File[0];
        Arrays.sort(files); // deterministic load order

        List<URL> urls = new ArrayList<>();
        for (File file : files) {
            try {
                urls.add(file.toURI().toURL());
            } catch (Exception e) {
                OriginLogger.LOGGER.warning("Skipping mod " + file.getName() + ": " + e.getMessage());
            }
        }
        modClassLoader = new URLClassLoader(urls.toArray(new URL[0]), ModLoader.class.getClassLoader());

        for (File file : files) {
            try {
                OriginLogger.LOGGER.info("Loading mod: " + file.getName());

                String modClassName = null;
                String modVersion = null;

                try (JarFile jarFile = new JarFile(file)) {
                    // 1. The manifest wins
                    Manifest manifest = jarFile.getManifest();
                    if (manifest != null) {
                        modClassName = manifest.getMainAttributes().getValue("Origin-Mod-Class");
                        modVersion = manifest.getMainAttributes().getValue("Origin-Mod-Version");
                    }

                    // 2. Then origin.json at the jar root
                    JarEntry json = jarFile.getJarEntry("origin.json");
                    if (json != null) {
                        String text;
                        try (InputStream in = jarFile.getInputStream(json)) {
                            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                        }
                        if (modClassName == null) modClassName = jsonString(text, "mainClass");
                        if (modVersion == null) modVersion = jsonString(text, "version");
                    }
                }

                // 3. Fallback to the standard "OriginMod"
                if (modClassName == null) {
                    modClassName = "OriginMod";
                }
                if (modVersion == null) {
                    modVersion = "unknown version";
                }

                Class<?> modClass = Class.forName(modClassName, true, modClassLoader);
                modClass.getDeclaredMethod("init").invoke(null);

                OriginLogger.LOGGER.info("Successfully initialized mod: " + modClassName + " v" + modVersion);
            } catch (Throwable e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                OriginLogger.LOGGER.warning("Failed to load mod " + file.getName() + ": " + cause);
            }
        }

        // Every mod is initialized; let them finish cross-mod setup. The atlas is baked by the caller.
        OriginEvents.firePostInit();
    }

    /** Reads a top-level string field from a flat JSON object; null when absent. */
    private static String jsonString(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(json);
        return m.find() ? m.group(1).replace("\\\"", "\"").replace("\\\\", "\\") : null;
    }
}
