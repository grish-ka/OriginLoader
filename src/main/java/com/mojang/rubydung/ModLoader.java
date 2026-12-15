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

    private static final List<ModInfo> MODS = new ArrayList<>();

    /** Every mod jar found, in load order, including ones that failed to load. */
    public static List<ModInfo> getMods() {
        return java.util.Collections.unmodifiableList(MODS);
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
            String modClassName = null;
            String modVersion = null;
            String id = null, name = null, description = null;
            String error = null;
            try {
                OriginLogger.LOGGER.info("Loading mod: " + file.getName());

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
                        id = jsonString(text, "id");
                        name = jsonString(text, "name");
                        description = jsonString(text, "description");
                    }
                }

                // 3. Fallback to the standard "OriginMod"
                if (modClassName == null) {
                    modClassName = "OriginMod";
                }

                Class<?> modClass = Class.forName(modClassName, true, modClassLoader);
                modClass.getDeclaredMethod("init").invoke(null);

                OriginLogger.LOGGER.info("Successfully initialized mod: " + modClassName + " v" + (modVersion == null ? "unknown" : modVersion));
            } catch (Throwable e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                error = cause.toString();
                OriginLogger.LOGGER.warning("Failed to load mod " + file.getName() + ": " + cause);
            }

            if (id == null) id = file.getName().replaceFirst("\\.jar$", "");
            MODS.add(new ModInfo(id, name == null ? id : name, modVersion == null ? "unknown" : modVersion,
                description == null ? "" : description, modClassName, file.getName(), error));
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
