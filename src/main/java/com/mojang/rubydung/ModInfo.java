package com.mojang.rubydung;

/**
 * What the loader knows about one mod jar: metadata from origin.json and the manifest, and whether
 * it loaded. See {@link ModLoader#getMods()}.
 */
public final class ModInfo {
    /** From origin.json {@code id}; otherwise the jar's file name without {@code .jar}. */
    public final String id;
    /** From origin.json {@code name}; otherwise the id. */
    public final String name;
    /** Manifest {@code Origin-Mod-Version}, then origin.json {@code version}; otherwise "unknown". */
    public final String version;
    /** From origin.json {@code description}; empty when absent. */
    public final String description;
    public final String mainClass;
    public final String fileName;
    /** Null when the mod loaded; otherwise why it failed. */
    public final String error;

    ModInfo(String id, String name, String version, String description, String mainClass, String fileName, String error) {
        this.id = id;
        this.name = name;
        this.version = version;
        this.description = description;
        this.mainClass = mainClass;
        this.fileName = fileName;
        this.error = error;
    }

    public boolean isLoaded() {
        return this.error == null;
    }

    @Override
    public String toString() {
        return this.name + " " + this.version + (isLoaded() ? "" : " (failed: " + this.error + ")");
    }
}
