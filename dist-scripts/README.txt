use .\run.bat to run on windows,
./run.sh on linux
add mods to the mods folder

Multiplayer server: .\run-server.bat on windows, ./run-server.sh on linux
Its world is saved in the server folder. Type "stop" in its window to save and quit.
Players join from the title screen: Multiplayer, then your address (default port 25570).

Mac
---
1. Unzip OriginLoader.
2. Download Java 17 from https://adoptium.net: macOS, x64, JDK, the .tar.gz.
   Take x64 even on an Apple Silicon (M1 and later) Mac: the game's libraries are
   Intel-only and run through Rosetta 2.
3. Make a folder named java in the OriginLoader folder and unpack the .tar.gz into it.
4. Double-click run-local.command (the game) or run-server-local.command (the server).

Already have Java 17 for macOS x64 installed? Use run.command and run-server.command;
they use the installed Java and need no java folder.

If macOS says the script "cannot be opened" or "cannot be verified": open
System Settings > Privacy & Security, scroll down and click Open Anyway. Or open Terminal,
type   bash   and a space, drag the script into the window and press Return.
