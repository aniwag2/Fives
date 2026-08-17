#!/usr/bin/env bash
# Wraps Fives.jar into a native installer for the machine you run this on:
#   macOS -> dist/Fives-1.0.dmg
#   Linux -> dist/fives_1.0_amd64.deb
#
# jpackage can only build for the platform it runs on, so run this once on each
# OS you want to ship. Windows has its own script, package.bat.
#
# Needs JDK 14 or newer. The people you give the installer to do NOT need Java -
# jpackage bundles a trimmed runtime inside the app.
set -euo pipefail

cd "$(dirname "$0")"

if ! command -v jpackage > /dev/null; then
  echo "jpackage not found. It ships with JDK 14+; check that your JDK's bin is on PATH."
  echo "Current java: $(command -v java || echo none)"
  exit 1
fi

[ -f build/Fives.jar ] || { echo "build/Fives.jar missing - run ./build.sh first."; exit 1; }

# jpackage copies everything in --input, so stage the jar on its own.
rm -rf build/stage dist
mkdir -p build/stage dist
cp build/Fives.jar build/stage/

# Pass a type explicitly to override, e.g. ./package.sh app-image
if [ $# -gt 0 ]; then
  TYPE="$1"
else
  case "$(uname -s)" in
    Darwin) TYPE=dmg ;;
    Linux)  TYPE=deb ;;
    *)      TYPE=app-image ;;
  esac
fi

echo "Building a $TYPE installer..."
jpackage \
  --name Fives \
  --app-version 1.0 \
  --description "Fives - a single-player card game" \
  --input build/stage \
  --main-jar Fives.jar \
  --main-class game \
  --type "$TYPE" \
  --dest dist

echo
echo "Done. Installer is in dist/:"
ls -1 dist
