@echo off
setlocal enabledelayedexpansion

if not exist out mkdir out

echo Compiling AuraLib Library Book Management System...
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
set ERR=%ERRORLEVEL%
del sources.txt

if not "%ERR%"=="0" (
    echo Compilation failed. Make sure JDK 8+ is installed and on your PATH.
    pause
    exit /b %ERR%
)

echo Launching AuraLib...
java -cp out com.library.Main
