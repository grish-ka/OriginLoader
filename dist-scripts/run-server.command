#!/bin/bash
# Origin Multiplayer server for macOS, using the Java installed on this Mac.
# Double-click it in Finder, or run it in Terminal: ./run-server.command
# Options: --port 25570 --max-players 8. Type "stop" to save and quit.
#
# Needs Java 17 or newer installed (Adoptium's .pkg from https://adoptium.net).
# No Java installed? Put one in a "java" folder here and use ./run-server-local.command.
set -e

cd "$(dirname "$0")"

JAVA=java
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA="$JAVA_HOME/bin/java"
fi
if ! "$JAVA" -version >/dev/null 2>&1; then
    echo "No working Java found on this Mac."
    echo "Install Adoptium JDK 17 from https://adoptium.net,"
    echo "or unpack its .tar.gz into a folder named java here and run ./run-server-local.command"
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
