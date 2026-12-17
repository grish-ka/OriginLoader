#!/bin/bash
# Origin Multiplayer server for macOS, using the Java in this folder's "java" folder.
# Double-click it in Finder, or run it in Terminal: ./run-server-local.command
# Options: --port 25570 --max-players 8. Type "stop" to save and quit.
#
# Setup: download Adoptium's JDK 17 for macOS (.tar.gz) from https://adoptium.net,
# make a folder named "java" next to this script and unpack the JDK into it.
# The server has no native libraries, so either the x64 or the aarch64 JDK works;
# take x64 if the same folder also runs the game (./run-local.command needs x64).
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
    echo "Download Adoptium JDK 17 for macOS (.tar.gz) from https://adoptium.net"
    echo "and unpack it into a folder named java next to this script."
    echo "To use the Java installed on this Mac instead, run ./run-server.command"
    exit 1
fi

# The server is the Origin Multiplayer mod jar; it needs neither the game nor LWJGL.
JAR=$(ls .minecraft/mods/originMultiplayer-*.jar 2>/dev/null | tail -n 1)
if [ -z "$JAR" ]; then
    echo "originMultiplayer jar not found in .minecraft/mods" >&2
    exit 1
fi

# The world and its saves live in the server folder.
mkdir -p server
exec "$JAVA" -jar "$JAR" --world server/world.dat "$@"
