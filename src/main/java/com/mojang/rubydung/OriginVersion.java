package com.mojang.rubydung;

import java.io.InputStream;
import java.util.Properties;

/** The running OriginLoader version. */
public final class OriginVersion {
    private OriginVersion() {}

    /**
     * E.g. {@code "1.0.1-alpha.1"}. Read from the jar manifest ({@code Implementation-Version}), or,
     * when running from the build's classes (for example {@code gradlew run}), from
     * {@code origin-version.properties}, which the build fills in. {@code "unknown"} if neither is there.
     */
    public static String get() {
        String v = OriginVersion.class.getPackage().getImplementationVersion();
        return v != null ? v : fromResource();
    }

    /** True when not running from the built jar, for example from {@code gradlew run} or an IDE. */
    public static boolean isDev() {
        return OriginVersion.class.getPackage().getImplementationVersion() == null;
    }

    private static String fromResource() {
        try (InputStream in = OriginVersion.class.getResourceAsStream("/origin-version.properties")) {
            if (in != null) {
                Properties p = new Properties();
                p.load(in);
                String v = p.getProperty("version");
                if (v != null && !v.isEmpty() && !v.startsWith("$")) return v;
            }
        } catch (Exception ignored) {
        }
        return "unknown";
    }
}
