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
  # unzip exits 11 when one of the two patterns matches nothing (harmless); don't let set -e abort.
  unzip -o -j "$j" 'macos/arm64/org/lwjgl/*/*.dylib' 'macos/arm64/org/lwjgl/*.dylib' -d natives >/dev/null || true
done
# bytedeco JavaCPP/OpenCV/OpenBLAS natives (classifier jars) -> ./natives (java.library.path)
# Elide resolves the :macosx-arm64 classifier jars but doesn't classpath them, so extract
# the dylibs flat into ./natives where -Djava.library.path (see elide.pkl) can find them.
for j in .dev/dependencies/m2/org/bytedeco/*/*/*-macosx-arm64.jar; do
  [ -f "$j" ] && unzip -o -j "$j" 'org/bytedeco/*/macosx-arm64/*.dylib' -d natives >/dev/null 2>&1 || true
done
# The nolapack JNI lib (libjniopenblas_nolapack.dylib, which opencv_core loads) has an
# @rpath dependency on libopenblas_nolapack.0.dylib, but the classifier jar only ships the
# full libopenblas.0.dylib. @rpath resolves to ./natives, so alias the missing name to the
# real openblas lib (a superset) to satisfy the dynamic linker.
if [ -f natives/libopenblas.0.dylib ] && [ ! -e natives/libopenblas_nolapack.0.dylib ]; then
  ln -sf libopenblas.0.dylib natives/libopenblas_nolapack.0.dylib
fi
echo "Staged natives (LWJGL + bytedeco):"; ls -1 natives/ | head
