# HL Blocks

Decorative building blocks for **Minecraft 1.12.2 / Forge**, generated from the HL texture
set. Adds a connected-texture blast door, a crate that changes texture when stacked, and
shift-scroll texture cycling for grouped blocks.

Current version: **1.1**

---

## Table of contents

- [Requirements](#requirements)
- [Installation](#installation)
- [Blocks](#blocks)
- [Texture art status](#texture-art-status)
- [In-game usage](#in-game-usage)
  - [Blast door (connected textures)](#blast-door-connected-textures)
  - [Crate](#crate)
  - [Shift-scroll cycling](#shift-scroll-cycling)
- [Directory structure](#directory-structure)
- [How the code works](#how-the-code-works)
  - [Registration](#1-registration-hlblocksjava)
  - [Block states and variants](#2-block-states-and-variants)
  - [The crate](#3-the-crate-blockcratejava)
  - [The blast door](#4-the-blast-door-ctm)
  - [Shift-scroll cycling](#5-shift-scroll-cycling)
  - [Assets](#6-assets)
- [Building](#building)
- [Regenerating the assets](#regenerating-the-assets)
  - [Changing the blast door grid](#changing-the-blast-door-grid)
- [Adding textures](#adding-textures)
- [Releasing](#releasing)
- [License](#license)

---

## Requirements

| | |
|---|---|
| Minecraft | 1.12.2 |
| Forge | 14.23.5.2855 or newer |
| Optional | [ConnectedTexturesMod](https://github.com/Chisel-Team/ConnectedTexturesMod) (CTM) for the blast door artwork |
| Build tools | JDK 8, Python 3 with Pillow (only to regenerate assets) |

The blast door block works without CTM, but its quadrants only line up into a complete
door when CTM is installed.

## Installation

1. Install Minecraft Forge for 1.12.2.
2. Drop `hl-blocks-1.1.jar` into the `mods/` folder.
3. For the blast door, also install ConnectedTexturesMod.

Cycling is applied server side, so on a multiplayer server the mod must be present on both
the client and the server.

## Blocks

| Block | Variants | Notes |
|---|---|---|
| `hlblocks:ca1x_con2` | 1 | standalone |
| `hlblocks:drkmtlt_flr01` | 1 | standalone |
| `hlblocks:crate09` | 2 | stacking behaviour |
| `hlblocks:blastdoor` | 1 | CTM 2x2 pattern |
| `hlblocks:freezer` | `freezerc2`, `freezerc3` | cycling |
| `hlblocks:fifties` | `fifties_cch1`, `fifties_ceil1`, `fifties_ceil5` | cycling |
| `hlblocks:crete` | `crete2_wall01`, `crete3_ceil01`, `crete3_flr04` | cycling |
| `hlblocks:duct` | `duct_wall01` | cycling (only one variant) |
| `hlblocks:lab` | `lab1_c4003`, `lab1_dr4d`, `lab1_floor4`, `lab1_flr4c` | cycling |
| `hlblocks:tunnel` | `tnnl_flr4b`, `tnnl_flr6`, `tnnl_flr6b`, `tnnl_plt1a` | cycling |
| `hlblocks:generic` | `generic015t`, `generic015v`, `generic80` | cycling |

The original per-texture look is exposed as **block states** on grouped blocks instead of
as separate block ids, so one item cycles through its whole family.

## In-game usage

### Blast door (connected textures)

`hlblocks:blastdoor` is a single block whose texture is a 2x2 CTM `pattern` atlas
(`blastdoor.png` + `blastdoor.png.mcmeta`). Place four of them in a **2x2 square** and the
four quadrants line up into one complete door.

Which quadrant lands where follows the block's world position, so if a door looks mirrored
or upside down, see [the flip note](#regenerating-the-assets).

The grid is data driven, and growing it (for example to 3x3) needs no code changes - see
[changing the blast door grid](#changing-the-blast-door-grid). The current art is a 2x2
draft; see [Texture art status](#texture-art-status).

### Crate

`hlblocks:crate09` is one block tall on its own. Place a second crate directly on top and
the **lower** one switches to its `bottom` state: its sides become `crate09_bottom` while
`crate09_top` stays on the top and bottom faces. Break the upper crate and it reverts.

The block renders in the translucent pass because `crate09_bottom` contains alpha.

### Shift-scroll cycling

Hold the modifier — **Left Shift** by default, rebindable under *Controls*, category
**HL Blocks** — and scroll the mouse wheel while holding a grouped block. The held stack
advances to the next or previous texture.

The main hand is preferred; the off hand is used if the main hand is not a grouped block.

## Texture art status

The artwork is **original, hand-drawn work** in a similar style to the source material it
takes its naming scheme from (`crate09`, `blastdoor_*`, `lab1_*` and so on). It is not
extracted from any released game, so it can live in this repository alongside the code and
under the same [license](#license).

The set is still **work in progress** and is expected to change:

| Planned change | What it takes |
|---|---|
| Blast door grows from 2x2 to 3x3 | nine part PNGs in `texture-source/`, nine entries in `BLASTDOOR_PARTS`; the atlas, the mcmeta `size` and the in-game door size all follow |
| Some textures redrawn | drop the new PNG in, re-run the generator |
| More textures added | new PNGs plus entries in `SIMPLE_BLOCKS` or `GROUPS`, and a registration in `HLBlocks.java` |
| Group contents rearranged | edit the group's list in `BlockGroup.java` and the matching list in `generate_assets.py` |

Because block ids come from `generate_assets.py` and the blast door grid is derived from
the parts list, most of these changes stay edits to data rather than to code. The generator
validates the grid (square, and every tile supplied) so a partial update fails loudly
instead of shipping a half-built door.

## Directory structure

## Directory structure

```
hl-blocks/                              <- repository root
├── .gitignore                          build outputs, run dir, IDE files
├── README.md
├── build.gradle                        ForgeGradle 3, mappings, jar task
├── gradle.properties                   JVM args, daemon off
├── gradlew / gradlew.bat               Gradle wrapper (4.9)
├── generate_assets.py                  asset generator (Python 3 + Pillow)
│
├── gradle/wrapper/                     wrapper jar + properties (committed)
│
├── texture-source/                     raw 16x16 PNGs, 29 files
│   ├── blastdoor_topleft.png           4 parts stitched into the CTM atlas
│   ├── blastdoor_topright.png
│   ├── blastdoor_bottomleft.png
│   ├── blastdoor_bottomright.png
│   ├── crate09.png                     crate sides
│   ├── crate09_bottom.png              crate sides when it is the lower half
│   ├── crate09_top.png                 crate top/bottom face
│   └── ...                             one PNG per remaining texture
│
└── src/main/
    ├── java/com/example/hlblocks/      ~730 lines total
    │   ├── HLBlocks.java               @Mod entry point, block registration
    │   ├── HLSoundBlock.java           Block subclass with a fixed SoundType
    │   ├── BlockGroup.java             abstract cycling block + group subclasses
    │   ├── BlockCrate.java             stacking crate logic
    │   ├── Variant.java                enum of every texture, implements IStringSerializable
    │   ├── ItemBlockGroup.java         ItemBlock with one metadata value per variant
    │   ├── ClientHandler.java          @SideOnly(CLIENT): keybind, models, mouse wheel
    │   ├── NetworkHandler.java         SimpleNetworkWrapper setup
    │   ├── CycleMessage.java           packet payload (hand, offset, slot)
    │   └── CycleHandler.java           server-side cycle application
    │
    └── resources/
        ├── mcmod.info                  mod metadata (1.12 format)
        ├── pack.mcmeta                 resource pack format 3
        └── assets/hlblocks/
            ├── blockstates/            11 files, one per block
            ├── models/block/           25 files: 20 variant cubes,
            │                            4 simple cubes, crate09_bottom
            ├── models/item/            4 files, one per standalone block
            ├── textures/blocks/        26 PNGs + blastdoor.png.mcmeta
            └── lang/en_us.lang         display names + keybind name
```

`build/`, `.gradle/`, `run/` and `logs/` are generated and are git-ignored.

## How the code works

### 1. Registration (`HLBlocks.java`)

The `@Mod` class holds two lists that the client later iterates:

```java
static final List<Block> SIMPLE_BLOCKS = new ArrayList<>();   // one texture, one block
static final List<BlockGroup> GROUP_BLOCKS = new ArrayList<>(); // cycleable textures
```

`preInit` calls `NetworkHandler.init()`, then registers each block through one of two
helpers:

| Helper | Used for | Item class |
|---|---|---|
| `registerSimple(block, name)` | `ca1x_con2`, `drkmtlt_flr01`, `crate09`, `blastdoor` | plain `ItemBlock` |
| `registerGroup(block, name)` | the seven cycling groups | `ItemBlockGroup` |

Each helper sets the registry name, unlocalized name and creative tab, then registers the
block and its item into `ForgeRegistries`. `applyStats` gives metal blocks
(`Material.IRON`) hardness 4 / resistance 12 and everything else 2 / 6.

### 2. Block states and variants

`Variant` is an enum of every texture name that can appear as a block state:

```java
public enum Variant implements IStringSerializable {
    FREEZERC2("freezerc2"), ...
    public static List<Variant> of(String... names) { ... }   // names -> enum values
}
```

`BlockGroup` is the abstract cycling block. It adds a single `variant` property and maps
metadata to it:

| Method | Purpose |
|---|---|
| `createBlockState()` | builds the container from the group's property |
| `getStateFromMeta(meta)` | `floorMod` so stray metadata can never produce an invalid state |
| `getMetaFromState(state)` | index of the variant in the group's list |
| `damageDropped(state)` | drops the block with the same variant you broke |

Each concrete group (`Freezer`, `Fifties`, `Crete`, `Duct`, `Lab`, `Tunnel`, `Generic`)
declares its own property and variant list:

```java
public static final class Lab extends BlockGroup {
    private static final List<Variant> VARIANTS =
        Variant.of("lab1_c4003", "lab1_dr4d", "lab1_floor4", "lab1_flr4c");
    private static final PropertyEnum<Variant> PROPERTY =
        PropertyEnum.create(VARIANT, Variant.class, VARIANTS);
    ...
}
```

> **Maintainer note.** Those fields are `static` on purpose. `Block`'s constructor calls
> `createBlockState()`, so the property has to exist *before* any instance field is
> assigned. Instance fields would be `null` at that moment and the mod would crash on
> load.

Because the property's allowed values are only that group's subset, metadata stays in
`0 .. count-1` and `blockstates/<group>.json` lists exactly that many variants.

`ItemBlockGroup` is the matching item: `setHasSubtypes(true)`, `getMetadata` passthrough,
one creative-tab stack per variant, and a display name built from the variant name
(`tile.hlblocks.<group>.<variant>.name`), so a tooltip reads `Lab 1 Door 4D` instead of a
number.

### 3. The crate (`BlockCrate.java`)

The crate has a `bottom` boolean property instead of a variant list.

```
onBlockPlacedBy / neighborChanged  (server only)
        |
        v
updateBottom(world, pos)
        |
        v
bottom = (block above == this)   ->  setBlockState(..., flag 2)
```

`flag 2` sends the change to clients without re-rendering neighbouring blocks. Both hooks
check `!world.isRemote` first, and `onBlockPlacedBy`/`neighborChanged` cover placement,
breaking and stacking from either side.

`getBlockLayer()` returns `BlockRenderLayer.TRANSLUCENT` on the client because
`crate09_bottom` has genuine alpha.

### 4. The blast door (CTM)

The four texture parts are stitched by `generate_assets.py` into one 32x32 atlas, with
`blastdoor.png.mcmeta` telling ConnectedTexturesMod to split it back up:

```json
{ "ctm": { "ctm_version": 1, "type": "pattern", "layer": "SOLID",
           "textures": [], "extra": { "size": 2, "x_offset": 0, "y_offset": 0 } } }
```

`type: pattern` with `size: 2` means "each 16x16 tile of this texture belongs to one
block", so four blocks in a square reproduce the original image. `x_offset` / `y_offset`
shift which tile a block gets and are the knob to turn if the door is mirrored or
inverted.

### 5. Shift-scroll cycling

Three classes, split by side:

```
mouse wheel while the modifier is held
        |
        v
ClientHandler.onMouseWheel            CLIENT  @SideOnly / @EventBusSubscriber
        |  no GUI open, main hand preferred, off hand as fallback,
        |  held item must be an ItemBlockGroup
        v
NetworkHandler.sendCycle(hand, +/-1, slot)
        |  CycleMessage: byte hand, byte offset, short slot
        v
CycleHandler.onMessage                SERVER
        |  hops to the server thread via addScheduledTask
        |  re-checks the hand is still in the same hotbar slot,
        |  the item is a group item, and the group has more than one variant
        v
held.setItemDamage(floorMod(meta + offset, count))
        |
        v
client picks the model from blockstates/<group>.json via "variant=<name>"
```

Key points:

- The **server** performs the change, so item data can never desync between sides.
- `MouseEvent` is cancelled so the wheel does not also change hotbar slot.
- The handler is defensive: bad slot, wrong item, or a single-variant group (like `duct`)
  all exit without touching anything.
- The modifier is a normal `KeyBinding`, so players can rebind it.

Model registration matches this: group items are bound with
`new ModelResourceLocation(registryName, "variant=<name>")` per metadata value, while
standalone blocks use the standard `"inventory"`.

### 6. Assets

`generate_assets.py` is the single source of truth for everything under
`src/main/resources/assets/hlblocks/`:

| Input | Output |
|---|---|
| `SIMPLE_BLOCKS` | `blockstates/<name>.json`, `models/block/<name>.json`, `models/item/<name>.json` |
| `GROUPS` | `blockstates/<group>.json` plus one `cube_all` model per variant |
| `DISPLAY_NAMES` | `lang/en_us.lang` |
| `blastdoor_*.png` | `textures/blocks/blastdoor.png` + `.mcmeta` |
| `texture-source/*.png` | copied into `textures/blocks/` |

The generated files are **committed**, so a plain `gradlew build` works without running
the script.

## Building

ForgeGradle 3 and the Gradle 4.9 wrapper require **Java 8**. If `JAVA_HOME` points at a
newer JDK the build fails with `Unrecognized option:
--enable-native-access=ALL-UNNAMED`.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Zulu\zulu-8'
$env:Path = 'C:\Program Files\Zulu\zulu-8\bin;' + $env:Path

.\gradlew.bat clean build
```

The mod jar lands in `build/libs/hl-blocks-<version>.jar`.

Convenience: put
`org.gradle.java.home=C:/Program Files/Zulu/zulu-8` in `gradle.properties` so the
*forked* Gradle JVM uses JDK 8 even if `JAVA_HOME` is wrong. Note the wrapper launcher
itself still reads `JAVA_HOME`, so the environment variable above is the reliable fix.

## Regenerating the assets

```powershell
py -3 generate_assets.py
```

Expected output:

```
Copied 25 textures and built a 32x32 blast door atlas.
Wrote resources for 11 blocks (24 texture variants).
```

The script clears the previously generated files first, so renamed or removed blocks do
not leave stale JSON behind.

If the finished blast door renders **upside down**, set `BLASTDOOR_Y_OFFSET = 1` at the
top of the script and re-run it. Available knobs:

| Constant | Meaning |
|---|---|
| `BLASTDOOR_X_OFFSET` | horizontal tile offset in the atlas |
| `BLASTDOOR_Y_OFFSET` | vertical tile offset (use `1` to flip the door) |
| `BLASTDOOR_TILE` | pixels per tile, 16 at vanilla resolution |

`BLASTDOOR_COLUMNS`, `BLASTDOOR_ROWS` and `BLASTDOOR_SIZE` are derived from
`BLASTDOOR_PARTS`. Do not set them by hand.

### Changing the blast door grid

Resizing the door is a source-art change, not a code change:

1. Draw the new tiles and save them in `texture-source/`, named per quadrant
   (`blastdoor_topleft.png`, `blastdoor_topcenter.png`, ...).
2. Replace `BLASTDOOR_PARTS` in `generate_assets.py` with one entry per tile, giving each
   its column and row, with `0,0` at the top left. A 3x3 door is nine entries.
3. Run `py -3 generate_assets.py`.

The atlas, the `size` written into `blastdoor.png.mcmeta`, and therefore how many blocks
the finished door spans, all follow from that list. No Java changes are involved.

The generator refuses to write a partial door: it raises if the grid is not square, or if
`BLASTDOOR_PARTS` does not describe every tile of the grid it implies.

For reference, the current draft configuration:

| | |
|---|---|
| parts | 4 |
| atlas | 32x32 |
| mcmeta `size` | 2 |
| blocks to place | 2x2 |

## Adding textures

1. Drop the PNGs into `texture-source/`.
2. Register them in `generate_assets.py`: add an entry to `SIMPLE_BLOCKS` for a
   standalone block, or extend a list in `GROUPS` for a cycling group.
3. Add display names to `DISPLAY_NAMES`.
4. Register the block in `HLBlocks.java` (`registerSimple` or `registerGroup`).
5. Run `py -3 generate_assets.py`, then `gradlew build`.

Block state count per group is limited by 4 bits of metadata, so keep groups at 16
variants or fewer.

## Releasing

1. Bump the version in `build.gradle`, `mcmod.info` and `HLBlocks.VERSION`.
2. `gradlew clean build`.
3. Tag the commit (`git tag -a v1.1`) and attach
   `build/libs/hl-blocks-1.1.jar` to a GitHub Release.

Do not commit the built jar to the repository.

## License

Released under the **GNU Lesser General Public License v3.0** - see
[`LICENSE.txt`](LICENSE.txt).

That covers the mod source in `src/main/java/`, the asset generator, and the artwork in
`texture-source/` and `src/main/resources/assets/`, which is original hand-drawn work (see
[Texture art status](#texture-art-status)).

Third-party notices: the project layout comes from the Minecraft Forge MDK, distributed
under the LGPL 2.1 by its authors, and the Gradle wrapper is part of Gradle, under the
Apache License 2.0. Neither Minecraft nor Forge is redistributed here.
