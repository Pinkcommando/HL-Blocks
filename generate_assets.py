"""Generates the HL Blocks resources from the source textures in texture-source/.

Run with:  py -3 generate_assets.py

The original texture set is exported two ways:

* one texture per block (``ca1x_con2``, ``drkmtlt_flr01``, ``crate09``, ``blastdoor``)
* grouped blocks that expose the remaining textures as cycleable block states

The blast door gets a single stitched atlas plus a CTM ``pattern`` mcmeta, so the parts
line up across a square of blocks. The grid size comes from ``BLASTDOOR_PARTS``.
"""

from collections import OrderedDict
from pathlib import Path
import json
import shutil

from PIL import Image


PROJECT = Path(__file__).resolve().parent
TEXTURE_SOURCE = PROJECT / "texture-source"
ASSETS = PROJECT / "src" / "main" / "resources" / "assets" / "hlblocks"

BLOCKSTATES = ASSETS / "blockstates"
BLOCK_MODELS = ASSETS / "models" / "block"
ITEM_MODELS = ASSETS / "models" / "item"
BLOCK_TEXTURES = ASSETS / "textures" / "blocks"
LANG = ASSETS / "lang"

GENERATED_DIRS = (BLOCKSTATES, BLOCK_MODELS, ITEM_MODELS, BLOCK_TEXTURES, LANG)


# One texture -> one block id.
SIMPLE_BLOCKS = OrderedDict([
    ("ca1x_con2", "Ca1x Con2"),
    ("drkmtlt_flr01", "Dark Metal Floor 01"),
    ("crate09", "Crate 09"),
    ("blastdoor", "Blast Door"),
])


# The original textures, grouped so one block id can be cycled through all of them with
# shift + mouse wheel (see ClientHandler).
GROUPS = OrderedDict([
    ("freezer", ["freezerc2", "freezerc3"]),
    ("fifties", ["fifties_cch1", "fifties_ceil1", "fifties_ceil5"]),
    ("crete", ["crete2_wall01", "crete3_ceil01", "crete3_flr04"]),
    ("duct", ["duct_wall01"]),
    ("lab", ["lab1_c4003", "lab1_dr4d", "lab1_floor4", "lab1_flr4c"]),
    ("tunnel", ["tnnl_flr4b", "tnnl_flr6", "tnnl_flr6b", "tnnl_plt1a"]),
    ("generic", ["generic015t", "generic015v", "generic80"]),
])


DISPLAY_NAMES = {
    "ca1x_con2": "Ca1x Con2",
    "crate09": "Crate 09",
    "blastdoor": "Blast Door",
    "drkmtlt_flr01": "Dark Metal Floor 01",
    "crete2_wall01": "Crete 2 Wall 01",
    "crete3_ceil01": "Crete 3 Ceiling 01",
    "crete3_flr04": "Crete 3 Floor 04",
    "duct_wall01": "Duct Wall 01",
    "fifties_cch1": "Fifties Cache 1",
    "fifties_ceil1": "Fifties Ceiling 1",
    "fifties_ceil5": "Fifties Ceiling 5",
    "freezerc2": "Freezer C2",
    "freezerc3": "Freezer C3",
    "generic015t": "Generic 015T",
    "generic015v": "Generic 015V",
    "generic80": "Generic 80",
    "lab1_c4003": "Lab 1 C4003",
    "lab1_dr4d": "Lab 1 Door 4D",
    "lab1_floor4": "Lab 1 Floor 4",
    "lab1_flr4c": "Lab 1 Floor 4C",
    "tnnl_flr4b": "Tunnel Floor 4B",
    "tnnl_flr6": "Tunnel Floor 6",
    "tnnl_flr6b": "Tunnel Floor 6B",
    "tnnl_plt1a": "Tunnel Plate 1A",
}


# The blast door parts, split out of one image and named by quadrant. Each entry is
# (source texture name, column, row) with 0,0 at the top left.
#
# Growing the door is a data change, not a code change: drop the new PNGs into
# texture-source/, add their entries here, and the atlas, its size and the mcmeta all
# follow. A 3x3 door is nine entries producing a 48x48 atlas with "size": 3.
BLASTDOOR_PARTS = (
    ("blastdoor_topleft", 0, 0),
    ("blastdoor_topright", 1, 0),
    ("blastdoor_bottomleft", 0, 1),
    ("blastdoor_bottomright", 1, 1),
)
BLASTDOOR_TILE = 16
BLASTDOOR_COLUMNS = max(column for _, column, _ in BLASTDOOR_PARTS) + 1
BLASTDOOR_ROWS = max(row for _, _, row in BLASTDOOR_PARTS) + 1
# ConnectedTexturesMod only takes a single "size" value, so the grid has to be square.
BLASTDOOR_SIZE = BLASTDOOR_ROWS
BLASTDOOR_X_OFFSET = 0
# Flip this to 1 if the finished door renders upside down in game.
BLASTDOOR_Y_OFFSET = 0


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def clean_generated_files():
    """Removes previously generated files so renamed blocks do not linger."""
    for directory in GENERATED_DIRS:
        directory.mkdir(parents=True, exist_ok=True)
        for entry in directory.iterdir():
            if entry.is_file():
                entry.unlink()


def copy_source_textures():
    skipped = {name + ".png" for name, _, _ in BLASTDOOR_PARTS}
    copied = 0
    for texture in sorted(TEXTURE_SOURCE.glob("*.png")):
        if texture.name in skipped:
            continue
        shutil.copy2(texture, BLOCK_TEXTURES / texture.name)
        copied += 1
    return copied


def build_blastdoor_texture():
    """Stitches the blast door parts into one square CTM pattern atlas."""
    if BLASTDOOR_COLUMNS != BLASTDOOR_ROWS:
        raise ValueError(
            "the blast door grid must be square, but the parts describe a %dx%d grid"
            % (BLASTDOOR_COLUMNS, BLASTDOOR_ROWS)
        )
    if len(BLASTDOOR_PARTS) != BLASTDOOR_COLUMNS * BLASTDOOR_ROWS:
        raise ValueError(
            "expected %d blast door parts for a %dx%d grid, found %d"
            % (BLASTDOOR_COLUMNS * BLASTDOOR_ROWS, BLASTDOOR_COLUMNS, BLASTDOOR_ROWS, len(BLASTDOOR_PARTS))
        )

    canvas = Image.new(
        "RGBA",
        (BLASTDOOR_TILE * BLASTDOOR_COLUMNS, BLASTDOOR_TILE * BLASTDOOR_ROWS),
        (0, 0, 0, 0),
    )

    for name, column, row in BLASTDOOR_PARTS:
        path = TEXTURE_SOURCE / (name + ".png")
        part = Image.open(path).convert("RGBA")
        if part.size != (BLASTDOOR_TILE, BLASTDOOR_TILE):
            raise ValueError(
                "%s is %s, expected %sx%s" % (path.name, part.size, BLASTDOOR_TILE, BLASTDOOR_TILE)
            )
        canvas.paste(part, (column * BLASTDOOR_TILE, row * BLASTDOOR_TILE))

    canvas.save(BLOCK_TEXTURES / "blastdoor.png")

    # ConnectedTexturesMod "pattern" CTM: each 16x16 tile of the atlas is drawn on its own
    # block, so a square of blocks rebuilds the original image.
    write_json(BLOCK_TEXTURES / "blastdoor.png.mcmeta", {
        "ctm": {
            "ctm_version": 1,
            "type": "pattern",
            "layer": "SOLID",
            "textures": [],
            "extra": {
                "size": BLASTDOOR_SIZE,
                "x_offset": BLASTDOOR_X_OFFSET,
                "y_offset": BLASTDOOR_Y_OFFSET,
            },
        },
    })
    return canvas.size


def simple_block_model(name):
    if name == "crate09":
        return {
            "parent": "block/cube_bottom_top",
            "textures": {
                "top": "hlblocks:blocks/crate09_top",
                "bottom": "hlblocks:blocks/crate09_top",
                "side": "hlblocks:blocks/crate09",
            },
        }
    return {
        "parent": "block/cube_all",
        "textures": {"all": "hlblocks:blocks/" + name},
    }


def write_simple_blocks(lang_lines):
    for name, display_name in SIMPLE_BLOCKS.items():
        if name == "crate09":
            # "bottom" is true while a second crate sits on top of this one.
            write_json(BLOCKSTATES / (name + ".json"), {
                "variants": {
                    "bottom=false": {"model": "hlblocks:crate09"},
                    "bottom=true": {"model": "hlblocks:crate09_bottom"},
                },
            })
            write_json(BLOCK_MODELS / "crate09.json", simple_block_model("crate09"))
            write_json(BLOCK_MODELS / "crate09_bottom.json", {
                "parent": "block/cube_bottom_top",
                "textures": {
                    "top": "hlblocks:blocks/crate09_top",
                    "bottom": "hlblocks:blocks/crate09_top",
                    "side": "hlblocks:blocks/crate09_bottom",
                },
            })
            write_json(ITEM_MODELS / "crate09.json", {"parent": "hlblocks:block/crate09"})
        else:
            write_json(BLOCKSTATES / (name + ".json"), {
                "variants": {"normal": {"model": "hlblocks:" + name}},
            })
            write_json(BLOCK_MODELS / (name + ".json"), simple_block_model(name))
            write_json(ITEM_MODELS / (name + ".json"), {"parent": "hlblocks:block/" + name})

        lang_lines.append("tile.hlblocks.%s.name=%s" % (name, display_name))
        lang_lines.append("item.hlblocks.%s.name=%s" % (name, display_name))


def write_groups(lang_lines):
    for group_name, variants in GROUPS.items():
        variants_json = OrderedDict()
        for variant in variants:
            variants_json["variant=" + variant] = {"model": "hlblocks:" + variant}
            write_json(BLOCK_MODELS / (variant + ".json"), {
                "parent": "block/cube_all",
                "textures": {"all": "hlblocks:blocks/" + variant},
            })

            display_name = DISPLAY_NAMES.get(variant, variant.replace("_", " ").title())
            lang_lines.append("tile.hlblocks.%s.%s.name=%s" % (group_name, variant, display_name))
            lang_lines.append("item.hlblocks.%s.%s.name=%s" % (group_name, variant, display_name))

        write_json(BLOCKSTATES / (group_name + ".json"), {"variants": variants_json})


def main():
    clean_generated_files()

    copied = copy_source_textures()
    atlas = build_blastdoor_texture()

    lang_lines = ["key.hlblocks.cycle=Cycle Texture Variant"]
    write_simple_blocks(lang_lines)
    write_groups(lang_lines)
    (LANG / "en_us.lang").write_text("\n".join(lang_lines) + "\n", encoding="utf-8")

    total_blocks = len(SIMPLE_BLOCKS) + len(GROUPS)
    total_variants = len(SIMPLE_BLOCKS) + sum(len(v) for v in GROUPS.values())
    print("Copied %d textures and built a %dx%d blast door atlas." % (copied, atlas[0], atlas[1]))
    print("Wrote resources for %d blocks (%d texture variants)." % (total_blocks, total_variants))


if __name__ == "__main__":
    main()
