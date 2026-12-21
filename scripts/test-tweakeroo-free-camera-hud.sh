#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
test_dir=$(mktemp -d)
trap 'rm -r "$test_dir"' EXIT
mkdir -p "$test_dir/fi/dy/masa/tweakeroo/util"
cat > "$test_dir/fi/dy/masa/tweakeroo/util/CameraEntity.java" <<'JAVA'
package fi.dy.masa.tweakeroo.util;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

public class CameraEntity extends Entity {
    public CameraEntity() {
        super(null);
    }

    @Override
    protected void entityInit() { }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) { }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) { }
}
JAVA
cat > "$test_dir/classpath.gradle" <<'GRADLE'
allprojects {
    task tweakerooFreeCameraHudTestClasspath {
        doLast { println sourceSets.main.runtimeClasspath.asPath }
    }
}
GRADLE
bash gradlew -q -I "$test_dir/classpath.gradle" classes tweakerooFreeCameraHudTestClasspath > "$test_dir/classpath.txt"
classpath="$(tail -n 1 "$test_dir/classpath.txt"):$PWD/build/classes/java/main:$PWD/build/resources/main"
javac -source 8 -target 8 -cp "$classpath" -d "$test_dir" \
    "$test_dir/fi/dy/masa/tweakeroo/util/CameraEntity.java" \
    tests/TweakerooFreeCameraHudTest.java
(cd "$test_dir"; java -ea -cp "$test_dir:$classpath" TweakerooFreeCameraHudTest)
