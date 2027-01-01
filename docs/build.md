# Building

The project uses Minecraft 1.12.2, Feather mappings, Fabric Loom with Ploceus, Ornithe Standard Libraries, and MaLiLib 0.60.2. Gradle downloads all of them.

Use JDK 25:

```bash
./gradlew build
```

The mod is written to `build/libs/kisdetweaks-ornithe-1.12.2-<version>.jar`.

`./gradlew check` runs every test in `tests/`. The Litematica fixture test needs `python3`. The native input test needs `xvfb-run` and is skipped without it, because it presses keys on the display it runs on.
