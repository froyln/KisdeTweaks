#!/usr/bin/env python3
"""Write deterministic, synthetic 1.12.2 .litematic benchmark inputs."""
import argparse
from array import array
import gzip
from pathlib import Path
import struct
import sys


def named(tag, name, payload):
    raw_name = name.encode("ascii")
    return bytes([tag]) + struct.pack(">H", len(raw_name)) + raw_name + payload


def compound(*tags):
    return b"".join(tags) + b"\0"


def integer(name, value):
    return named(3, name, struct.pack(">i", value))


def string(name, value):
    raw = value.encode("ascii")
    return named(8, name, struct.pack(">H", len(raw)) + raw)


def vector(name, xyz):
    return named(10, name, compound(*(integer(key, value) for key, value in zip("xyz", xyz))))


def compounds(name, values):
    return named(9, name, struct.pack(">BI", 10, len(values)) + b"".join(values))


def region(name, origin, size, blocks, palette, tile_entities=()):
    palette_tags = []
    for block, properties in palette:
        tags = [string("Name", "minecraft:" + block)]
        if properties:
            tags.append(named(10, "Properties", compound(*(string(k, v) for k, v in properties.items()))))
        palette_tags.append(compound(*tags))

    width, height, length = size
    volume = width * height * length
    bits = max(2, (len(palette) - 1).bit_length())
    words = array("Q", [0]) * ((volume * bits + 63) // 64)
    count = 0
    mask = (1 << 64) - 1
    for x, y, z, state in blocks:
        assert 0 <= x < width and 0 <= y < height and 0 <= z < length
        assert 0 < state < len(palette)
        offset = ((y * length + z) * width + x) * bits
        word, shift = divmod(offset, 64)
        words[word] |= (state << shift) & mask
        if shift + bits > 64:
            words[word + 1] |= state >> (64 - shift)
        count += 1
    if sys.byteorder == "little":
        words.byteswap()
    data = named(12, "BlockStates", struct.pack(">I", len(words)) + words.tobytes())
    return named(10, name, compound(vector("Position", origin), vector("Size", size),
                                     compounds("BlockStatePalette", palette_tags), data,
                                     compounds("TileEntities", tile_entities), compounds("Entities", ()),
                                     compounds("PendingBlockTicks", ()))), count, volume


def write_fixture(path, title, enclosing_size, regions):
    metadata = named(10, "Metadata", compound(
        string("Name", title), string("Author", "KisdeTweaks fixture"),
        vector("EnclosingSize", enclosing_size), integer("RegionCount", len(regions)),
        integer("TotalBlocks", sum(count for _, count, _ in regions)),
        integer("TotalVolume", sum(volume for _, _, volume in regions))))
    root = named(10, "", compound(integer("Version", 4), integer("MinecraftDataVersion", 1343),
                                  metadata, named(10, "Regions", compound(*(tag for tag, _, _ in regions)))))
    with path.open("xb") as file:
        with gzip.GzipFile(filename="", mode="wb", fileobj=file, mtime=0) as output:
            output.write(root)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path, help="new or empty output directory")
    directory = parser.parse_args().directory
    directory.mkdir(parents=True, exist_ok=True)
    if any(directory.iterdir()):
        parser.error("output directory must be empty")
    palette = (("air", {}), ("stone", {}), ("glass", {}), ("leaves", {"variant": "oak"}),
               ("water", {"level": "0"}), ("chest", {"facing": "north"}))
    basic = palette[:2]
    dense = ((x, y, z, 1 + ((x // 4 + y // 3 + z // 5) % 4))
             for y in range(48) for z in range(128) for x in range(128)
             if (x + y + z) % 5 != 0)
    size = (128, 48, 128)
    write_fixture(directory / "dense.litematic", "Dense render fixture", size,
                  [region("dense", (0, 0, 0), size, dense, palette)])
    size = (512, 256, 256)
    sparse = ((x, y, z, 1) for y in range(0, 256, 31)
              for z in range(0, 256, 31) for x in range(0, 512, 31))
    write_fixture(directory / "sparse.litematic", "Sparse heap fixture", size,
                  [region("sparse", (0, 0, 0), size, sparse, basic)])

    chest = compound(string("id", "minecraft:chest"), integer("x", 0), integer("y", 1),
                     integer("z", 0), compounds("Items", ()))
    mixed = [(x, 0, z, 1) for z in range(24) for x in range(24)]
    mixed.extend([(0, 1, 0, 5), (15, 1, 15, 2), (16, 1, 16, 3), (23, 1, 23, 4)])
    write_fixture(directory / "moving.litematic", "Moving layer fixture", (24, 3, 24),
                  [region("mixed", (-20, 0, -20), (24, 3, 24), mixed, palette, (chest,))])
    write_fixture(directory / "neighbor.litematic", "Neighbor fixture", (8, 1, 8),
                  [region("neighbor", (0, 0, 0), (8, 1, 8),
                          ((x, 0, z, 1) for z in range(8) for x in range(8)), basic)])


if __name__ == "__main__":
    main()
