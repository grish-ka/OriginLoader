#!/bin/bash
# OriginLoader for macOS, using the Java in this folder's "java" folder.
# Double-click it in Finder, or run it in Terminal: ./run-local.command
#
# Setup: download Adoptium's JDK 17 for macOS x64 as a .tar.gz (https://adoptium.net),
# make a folder named "java" next to this script and unpack the JDK into it.
# x64 is right on every Mac, Apple Silicon included: the game's LWJGL 2 libraries are
# Intel-only, and macOS runs them through Rosetta 2.
set -e

cd "$(dirname "$0")"
ROOT_DIR="$(pwd)"

# The JDK can sit straight in java/ or in the folder its .tar.gz unpacks to (jdk-17.../Contents/Home).
JAVA=""
for candidate in java/bin/java java/Contents/Home/bin/java java/*/Contents/Home/bin/java java/*/bin/java; do
    if [ -x "$candidate" ]; then
        JAVA="$candidate"
        break
    fi
done
if [ -z "$JAVA" ]; then
    echo "No Java found in $ROOT_DIR/java"
    echo "Download Adoptium JDK 17 for macOS x64 (.tar.gz) from https://adoptium.net"
    echo "and unpack it into a folder named java next to this script."
    echo "To use the Java installed on this Mac instead, run ./run.command"
    exit 1
fi

PROPS=$("$JAVA" -XshowSettings:properties -version 2>&1) || {
    echo "$JAVA does not run:"
    echo "$PROPS"
    exit 1
}
SPEC=$(echo "$PROPS" | sed -n 's/^ *java.specification.version = //p')
ARCH=$(echo "$PROPS" | sed -n 's/^ *os.arch = //p')
if [ "${SPEC%%.*}" -lt 17 ] 2>/dev/null; then
    echo "$JAVA is Java $SPEC; OriginLoader needs Java 17 or newer."
    exit 1
fi
if [ "$ARCH" = "aarch64" ]; then
    echo "$JAVA is the Apple Silicon (aarch64) build of Java."
    echo "The game's LWJGL 2 libraries are Intel-only, so it needs the macOS x64 build of"
    echo "Java 17 (it runs through Rosetta 2). Replace the java folder with the x64 .tar.gz."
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
