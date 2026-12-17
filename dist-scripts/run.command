#!/bin/bash
# OriginLoader for macOS, using the Java installed on this Mac.
# Double-click it in Finder, or run it in Terminal: ./run.command
#
# Needs Java 17 for macOS x64 installed (Adoptium's .pkg from https://adoptium.net).
# x64 is right on every Mac, Apple Silicon included: the game's LWJGL 2 libraries are
# Intel-only, and macOS runs them through Rosetta 2.
# No Java installed? Put one in a "java" folder here and use ./run-local.command.
set -e

cd "$(dirname "$0")"
ROOT_DIR="$(pwd)"

JAVA=java
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA="$JAVA_HOME/bin/java"
fi

PROPS=$("$JAVA" -XshowSettings:properties -version 2>&1) || {
    echo "No working Java found on this Mac."
    echo "Install Adoptium JDK 17 for macOS x64 from https://adoptium.net,"
    echo "or unpack its .tar.gz into a folder named java here and run ./run-local.command"
    exit 1
}
SPEC=$(echo "$PROPS" | sed -n 's/^ *java.specification.version = //p')
ARCH=$(echo "$PROPS" | sed -n 's/^ *os.arch = //p')
if [ "${SPEC%%.*}" -lt 17 ] 2>/dev/null; then
    echo "The Java on this Mac is Java $SPEC; OriginLoader needs Java 17 or newer."
    exit 1
fi
if [ "$ARCH" = "aarch64" ]; then
    echo "The Java on this Mac is the Apple Silicon (aarch64) build."
    echo "The game's LWJGL 2 libraries are Intel-only, so it needs the macOS x64 build of"
    echo "Java 17 (it runs through Rosetta 2). Put the x64 .tar.gz in a folder named java"
    echo "here and run ./run-local.command"
    exit 1
fi

mkdir -p ".minecraft/mods"

# Files unpacked from a download carry macOS's quarantine flag, which stops Java from
# loading the game's native libraries. Clear it on those libraries only.
xattr -dr com.apple.quarantine ".minecraft/bin/natives" 2>/dev/null || true

exec "$JAVA" -Duser.home="$ROOT_DIR" \
     -Djava.library.path=".minecraft/bin/natives" \
     --enable-native-access=ALL-UNNAMED \
     --add-opens=java.base/java.nio=ALL-UNNAMED \
     --add-opens=java.desktop/sun.awt=ALL-UNNAMED \
     -cp ".minecraft/versions/rd-132211.jar" \
     com.mojang.rubydung.RubyDung
