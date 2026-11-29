#!/bin/sh
# Compile, run the automated tests, and build GuessArena.jar (any OS with a JDK).
set -e
rm -rf build && mkdir -p build/classes build/input
javac -encoding UTF-8 -d build/classes src/guessarena/*.java test/guessarena/*.java
java -cp build/classes guessarena.IconTool assets
echo "--- running self-test ---"
java -Duser.home=/tmp/guessarena-test -cp build/classes guessarena.SelfTest
jar --create --file build/input/GuessArena.jar --main-class guessarena.Main -C build/classes guessarena
echo "Built build/input/GuessArena.jar  (run: java -jar build/input/GuessArena.jar)"
