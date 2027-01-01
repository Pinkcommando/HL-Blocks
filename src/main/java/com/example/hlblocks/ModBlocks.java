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
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public final class ModBlocks {
	public static final Block CA1X_CON2 = register("ca1x_con2", Block::new, rock());
	public static final Block DRKMTLT_FLR01 = register("drkmtlt_flr01", Block::new, metal());
	public static final Block BLASTDOOR = register("blastdoor", Block::new, metal());
	// Fuel for as long as a wooden block; 1.12.2 burned anything made of wood for 300 ticks.
	public static final Block CRATE09 = register("crate09", CrateBlock::new, wood(),
			new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));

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

	// Lava can start fires beside it, as it could beside any 1.12.2 wood, but fire does not consume it.
	private static BlockBehaviour.Properties wood() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.WOOD)
				.instrument(NoteBlockInstrument.BASS)
				.strength(2.0F, 3.6F)
				.sound(BlockSoundSets.WOOD)
				.ignitedByLava();
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		return register(name, factory, properties, new Item.Properties());
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties, Item.Properties itemProperties) {
		BlockItemId id = BlockItemId.create(PortedMod.id(name), PortedMod.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, id.block(), factory.apply(properties.setId(id.block())));
		BlockItem item = new BlockItem(block, itemProperties.useBlockDescriptionPrefix().setId(id.item()));
		Registry.register(BuiltInRegistries.ITEM, id.item(), item);
		return block;
	}
}
