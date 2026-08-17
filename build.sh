#!/usr/bin/env bash
# Builds Fives.jar - a double-clickable jar that runs on any machine with Java 11+.
# On Windows use build.bat instead, or run this from Git Bash / WSL.
set -euo pipefail

cd "$(dirname "$0")"
rm -rf build 2>/dev/null || true    # a locked file should not abort the build
mkdir -p build/classes

echo "Compiling..."
javac -encoding UTF-8 -d build/classes *.java

echo "Packaging..."
jar --create --file build/Fives.jar --main-class game -C build/classes .

echo
echo "Built build/Fives.jar"
echo "Run it with:  java -jar build/Fives.jar"
echo "Or double-click the jar if your system associates .jar with Java."
