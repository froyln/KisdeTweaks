#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
test_classpath=${1:?Pass the runtime/compile classpath with LiteLoader bundled Mixin 0.7 first}
test_artifact=${2:?Pass the built .litemod as argument 2}
java_home=${JAVA8_HOME:-${JAVA_HOME:-}}
javac_command=${java_home:+$java_home/bin/}javac
java_command=${java_home:+$java_home/bin/}java
test_dir=$(mktemp -d)
trap 'rm -rf "$test_dir"' EXIT
cat > "$test_dir/mixins.hotkey-recovery-test.json" <<'JSON'
{"required":true,"minVersion":"0.7","package":"xyz.kisde.kisdetweaks.mixins","compatibilityLevel":"JAVA_8","mixins":["Fixes.MixinKeyBindRecovery","Accessors.KeyBindStateAccessor","Accessors.HotkeyManagerAccessor"]}
JSON
"$javac_command" -source 8 -target 8 -proc:none -cp "$test_classpath" -d "$test_dir" tests/HotkeyRecoveryMixinTest.java
"$java_command" -ea -cp "$test_dir:$test_artifact:$test_classpath" HotkeyRecoveryMixinTest
