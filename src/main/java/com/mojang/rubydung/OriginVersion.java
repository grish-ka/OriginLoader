package com.mojang.rubydung;

/** The running OriginLoader version, from the jar manifest ({@code Implementation-Version}). */
public final class OriginVersion {
    private OriginVersion() {}

    /** E.g. {@code "1.0.0-alpha.5"}; {@code "dev"} when not running from the built jar. */
    public static String get() {
        String v = OriginVersion.class.getPackage().getImplementationVersion();
        return v == null ? "dev" : v;
    }
}
