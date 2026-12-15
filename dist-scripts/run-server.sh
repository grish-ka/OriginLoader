#!/bin/bash
set -e

cd "$(dirname "$0")"

# The server is the Origin Multiplayer mod jar; it needs neither the game nor LWJGL.
JAR=$(ls .minecraft/mods/originMultiplayer-*.jar 2>/dev/null | tail -n 1)
if [ -z "$JAR" ]; then
    echo "originMultiplayer jar not found in .minecraft/mods" >&2
    exit 1
fi

# The world and its saves live in the server folder. Options: --port 25570 --max-players 8
mkdir -p server
exec java -jar "$JAR" --world server/world.dat "$@"
