#!/usr/bin/env bash
# Extract LWJGL native dylibs from the resolved classifier jars into ./natives,
# where the app's -Dorg.lwjgl.librarypath (see elide.pkl jvm.flags) looks for them.
# Run after `elide install` (Elide fetches classifier jars but doesn't put them on
# the runtime classpath, so LWJGL can't self-extract them).
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p natives
shopt -s nullglob
for j in .dev/dependencies/m2/org/lwjgl/*/*/*-natives-macos-arm64.jar; do
  unzip -o -j "$j" 'macos/arm64/org/lwjgl/*/*.dylib' 'macos/arm64/org/lwjgl/*.dylib' -d natives >/dev/null
done
echo "Extracted natives:"; ls -1 natives/
