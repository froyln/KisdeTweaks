#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
runtime_classpath=${1:?Pass the 1.12.2 runtime classpath with bundled LiteLoader Mixin, MaLiLib, and ASM, without Litematica}
litematica=${2:?Pass the Litematica 0.31.4 LiteLoader artifact}
artifact=${3:?Pass the built KisdeTweaks .litemod}
java_home=${JAVA8_HOME:-${JAVA_HOME:-}}
javac_command=${java_home:+$java_home/bin/}javac
java_command=${java_home:+$java_home/bin/}java
test_dir=$(mktemp -d)
trap 'rm -rf "$test_dir"' EXIT
"$javac_command" -source 8 -target 8 -proc:none -cp "$runtime_classpath" -d "$test_dir" tests/LitematicaRenderMixinTest.java
"$java_command" -ea -Xmx256m -Dkisdetweaks.test.singleWorker=true -cp "$test_dir:$artifact:$runtime_classpath:$litematica" LitematicaRenderMixinTest
"$java_command" -ea -cp "$test_dir:$artifact:$runtime_classpath" LitematicaRenderMixinTest absent
