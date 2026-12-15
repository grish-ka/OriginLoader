package com.grishka.originmp.net;

/**
 * Wire constants. Every packet is one id byte followed by its fields, big-endian
 * ({@link java.io.DataOutputStream}). Strings are modified UTF-8 ({@code writeUTF}).
 * Bump {@link #VERSION} whenever a packet changes.
 */
public final class Protocol {
    public static final int VERSION = 1;
    public static final int DEFAULT_PORT = 25570;

    // World size; must match the client's Level (256 x 256 x 64 in rd-132211)
    public static final int WORLD_WIDTH = 256;
    public static final int WORLD_HEIGHT = 256; // z
    public static final int WORLD_DEPTH = 64;   // y

    public static final int MAX_NAME_LENGTH = 16;
    public static final int MAX_CHAT_LENGTH = 100;
    public static final int MAX_WORLD_BYTES = 16 * 1024 * 1024;

    private Protocol() {}

    /** Names are 1-16 letters, digits or underscores. */
    public static boolean isValidName(String name) {
        return name != null && name.matches("[A-Za-z0-9_]{1," + MAX_NAME_LENGTH + "}");
    }
}
