<div align="center">

# KisdeTweaks

**A client-side collection of configurable gameplay and interface tweaks for Minecraft Java 1.12.2 on Ornithe.**

</div>

---

## What is it?

KisdeTweaks extends the LiteTweaker 1.12.2 project and uses MaLiLib for configuration and hotkeys. It is under active development; features are being ported and added in stages.

## Documentation

**[Project documentation](docs/README.md)**

## Features

- Inherited LiteTweaker 1.12.2 tweaks.
- Optional protection against placing blocks beside Nether Portal sides.
- Optional entity render suppression by entity type.
- Local arithmetic `/calc` command and automatic command suggestions.
- Expandable saved hotbars and optional Litematica shulker picking.
- Piston previews, searchable sound volume controls, and enhanced book editing.
- Inventory hotkey fixes and resource-pack redstone colors.

## Requirements

- Minecraft Java Edition 1.12.2 with [Ornithe](https://ornithemc.net/) (Fabric Loader)
- [Ornithe Standard Libraries](https://modrinth.com/mod/osl)
- MaLiLib 0.60.2 for Ornithe
- Optional: Litematica 0.40.1, Tweakeroo 0.40.1 and Item Scroller 0.40.1 for Ornithe

The LiteLoader version is on the [`liteloader`](../../tree/liteloader) branch and is no longer developed.

## Installation

1. Download the `.jar` file from the [latest release](https://github.com/froyln/KisdeTweaks/releases/latest).
2. Install Ornithe for Minecraft 1.12.2, Ornithe Standard Libraries, and MaLiLib.
3. Put KisdeTweaks in your instance's `minecraft/mods/` folder. Replace older KisdeTweaks files to avoid duplicates.
4. Restart Minecraft. Press **End** to open the configuration menu.

## Building from Source

Use JDK 25:

```bash
./gradlew build
```

The mod is written to `build/libs/kisdetweaks-ornithe-1.12.2-<version>.jar`. The build also runs the tests in `tests/`.

## License

KisdeTweaks is based on LiteTweaker, licensed under GNU LGPL version 3. See [LICENSE](LICENSE) and preserve the upstream copyright notices.
