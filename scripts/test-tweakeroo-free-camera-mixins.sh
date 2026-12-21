#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
runtime_classpath=${1:?Pass the 1.12.2 runtime classpath with bundled LiteLoader Mixin 0.7, launchwrapper, asm, minecraft-1.12.2.jar, malilib, and liteloader (without Tweakeroo)}
tweakeroo=${2:?Pass the tweakeroo-liteloader-1.12.2-0.31.0.litemod artifact}
artifact=${3:?Pass the built KisdeTweaks .litemod}
java_home=${JAVA8_HOME:-${JAVA_HOME:-}}
javac_command=${java_home:+$java_home/bin/}javac
java_command=${java_home:+$java_home/bin/}java
test_dir=$(mktemp -d)
trap 'rm -rf "$test_dir"' EXIT
cat > "$test_dir/mixins.tweakeroo-free-camera-test.json" <<'JSON'
{
  "required": true,
  "package": "xyz.kisde.kisdetweaks.mixins",
  "compatibilityLevel": "JAVA_8",
  "refmap": "mixins.kisdetweaks.refmap.json",
  "minVersion": "0.7",
  "mixins": [
    "Fixes.MixinTweakerooFreeCameraHud",
    "Accessors.MinecraftAccessor"
  ]
}
JSON
"$javac_command" -source 8 -target 8 -proc:none -cp "$runtime_classpath" -d "$test_dir" tests/TweakerooFreeCameraMixinTest.java
"$java_command" -ea -cp "$test_dir:$artifact:$runtime_classpath:$tweakeroo" TweakerooFreeCameraMixinTest
"$java_command" -ea -cp "$test_dir:$artifact:$runtime_classpath" TweakerooFreeCameraMixinTest absent
