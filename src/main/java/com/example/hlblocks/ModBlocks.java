package com.example.hlblocks;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
	public static final Block CA1X_CON2 = register("ca1x_con2", Block::new, rock());
	public static final Block DRKMTLT_FLR01 = register("drkmtlt_flr01", Block::new, metal());
	public static final Block BLASTDOOR = register("blastdoor", Block::new, metal());

	private ModBlocks() {
	}

	/** Registers the blocks and items by loading this class. */
	public static void initialize() {
	}

	// The explosion resistances are the values the 1.12.2 blocks ended up with: setResistance stored
	// three times its argument and explosions used a fifth of that.
	private static BlockBehaviour.Properties rock() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.STONE)
				.instrument(NoteBlockInstrument.BASEDRUM)
				.requiresCorrectToolForDrops()
				.strength(2.0F, 3.6F)
				.sound(BlockSoundSets.STONE);
	}

	private static BlockBehaviour.Properties metal() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.requiresCorrectToolForDrops()
				.strength(4.0F, 7.2F)
				.sound(BlockSoundSets.METAL);
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		BlockItemId id = BlockItemId.create(PortedMod.id(name), PortedMod.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, id.block(), factory.apply(properties.setId(id.block())));
		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(id.item()));
		Registry.register(BuiltInRegistries.ITEM, id.item(), item);
		return block;
	}
}
