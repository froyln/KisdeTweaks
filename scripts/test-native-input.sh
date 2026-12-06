#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
jna_jar=${1:?Pass the Minecraft JNA jar as argument 1}
lwjgl_jar=${2:?Pass the Minecraft LWJGL 2 jar as argument 2}
test_dir=$(mktemp -d)
trap 'rm -rf "$test_dir"' EXIT
javac -source 8 -target 8 -cp "$jna_jar:$lwjgl_jar" -d "$test_dir" src/main/java/xyz/kisde/kisdetweaks/util/{NativeInputState,HotkeyRecovery}.java tests/NativeInputStateTest.java
xvfb-run -a java -ea -cp "$test_dir:$jna_jar:$lwjgl_jar" NativeInputStateTest
if [[ "${3:-}" == "--probe" ]]; then
    java -ea -cp "$test_dir:$jna_jar:$lwjgl_jar" NativeInputStateTest --probe
fi
