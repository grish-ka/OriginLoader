@echo off
title OriginLoader - Origin Multiplayer server
cd /d "%~dp0"

REM The server is the Origin Multiplayer mod jar; it needs neither the game nor LWJGL.
set "JAR="
for %%f in (".minecraft\mods\originMultiplayer-*.jar") do set "JAR=%%f"
if not defined JAR (
    echo originMultiplayer jar not found in .minecraft\mods
    pause
    exit /b 1
)

REM The world and its saves live in the server folder. Options: --port 25570 --max-players 8
if not exist "server" mkdir "server"
java -jar "%JAR%" --world "server\world.dat" %*

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo Server stopped with an error. Ensure Java 17+ is installed.
    pause
)
