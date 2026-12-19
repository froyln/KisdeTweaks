#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
test_dir=$(mktemp -d)
trap 'rm -r "$test_dir"' EXIT
cat > "$test_dir/classpath.gradle" <<'GRADLE'
allprojects {
    task massCraftingTestClasspath {
        doLast { println sourceSets.main.runtimeClasspath.asPath }
    }
}
GRADLE
bash gradlew -q -I "$test_dir/classpath.gradle" classes massCraftingTestClasspath > "$test_dir/classpath.txt"
classpath="$(tail -n 1 "$test_dir/classpath.txt"):$PWD/build/classes/java/main:$PWD/build/resources/main"
javac -source 8 -target 8 -cp "$classpath" -d "$test_dir" tests/StoredCraftingRecipeTest.java tests/ItemScrollerMassCraftingTest.java
(cd "$test_dir"; java -ea -cp "$test_dir:$classpath" StoredCraftingRecipeTest; java -ea -cp "$test_dir:$classpath" ItemScrollerMassCraftingTest)
