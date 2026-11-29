@echo off
REM ============================================================
REM  GuessArena - build the Windows .exe installer
REM  Needs (install once):
REM    1) JDK 17 or newer      (https://adoptium.net)  - gives javac, jar, jpackage
REM    2) WiX Toolset 3.x      (https://wixtoolset.org) - jpackage uses it for .exe
REM  Then just double-click this file.  Output: dist\GuessArena-1.0.0.exe
REM ============================================================
setlocal
set APP=GuessArena
set VER=1.0.0

if exist build rmdir /s /q build
if exist dist rmdir /s /q dist
mkdir build\classes build\input

echo [1/4] Compiling...
dir /s /b src\*.java > build\sources.txt
javac -encoding UTF-8 -d build\classes @build\sources.txt || goto :err

echo [2/4] Generating logo and icon...
java -cp build\classes guessarena.IconTool assets || goto :err

echo [3/4] Creating JAR...
jar --create --file build\input\%APP%.jar --main-class guessarena.Main -C build\classes . || goto :err

echo [4/4] Building installer...
jpackage --type exe --name %APP% --app-version %VER% --vendor "GuessArena" ^
  --description "Real-time multiplayer number and word game" ^
  --input build\input --main-jar %APP%.jar --main-class guessarena.Main ^
  --icon assets\guessarena.ico ^
  --win-shortcut --win-menu --win-dir-chooser --win-menu-group "GuessArena" ^
  --dest dist || goto :err

echo.
echo DONE.  Installer: dist\%APP%-%VER%.exe
pause
exit /b 0

:err
echo.
echo BUILD FAILED - read the message above.
echo (If it says "light.exe / candle.exe not found", install WiX Toolset 3.x and reopen this window.)
pause
exit /b 1
