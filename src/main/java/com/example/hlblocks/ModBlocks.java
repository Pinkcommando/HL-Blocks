package com.example.hlblocks;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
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
	// Fuel for as long as a wooden block; 1.12.2 burned anything made of wood for 300 ticks.
	public static final Block CRATE09 = register("crate09", CrateBlock::new, wood(),
			new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Block BLASTDOOR = register("blastdoor", Block::new, metal());

	// The variants of each group are listed in their cycling order; the first one is the default.
	public static final GroupBlock FREEZER = registerGroup("freezer", rock(),
			Variant.FREEZERC2, Variant.FREEZERC3);
	public static final GroupBlock FIFTIES = registerGroup("fifties", rock(),
			Variant.FIFTIES_CCH1, Variant.FIFTIES_CEIL1, Variant.FIFTIES_CEIL5);
	public static final GroupBlock CRETE = registerGroup("crete", rock(),
			Variant.CRETE2_WALL01, Variant.CRETE3_CEIL01, Variant.CRETE3_FLR04);
	public static final GroupBlock DUCT = registerGroup("duct", metal(),
			Variant.DUCT_WALL01);
	public static final GroupBlock LAB = registerGroup("lab", rock(),
			Variant.LAB1_C4003, Variant.LAB1_DR4D, Variant.LAB1_FLOOR4, Variant.LAB1_FLR4C);
	public static final GroupBlock TUNNEL = registerGroup("tunnel", rock(),
			Variant.TNNL_FLR4B, Variant.TNNL_FLR6, Variant.TNNL_FLR6B, Variant.TNNL_PLT1A);
	public static final GroupBlock GENERIC = registerGroup("generic", rock(),
			Variant.GENERIC015T, Variant.GENERIC015V, Variant.GENERIC80);

	private ModBlocks() {
	}

	/** Registers the blocks and items by loading this class, and lists them in the creative inventory. */
	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(output -> {
			List.of(CA1X_CON2, DRKMTLT_FLR01, CRATE09, BLASTDOOR).forEach(output::accept);

			for (GroupBlock group : List.of(FREEZER, FIFTIES, CRETE, DUCT, LAB, TUNNEL, GENERIC)) {
				group.variantStacks().forEach(output::accept);
			}
		});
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
		return register(name, factory, properties, BlockItem::new, itemProperties);
	}

	private static GroupBlock registerGroup(String name, BlockBehaviour.Properties properties, Variant... variants) {
		return register(name, p -> new GroupBlock(List.of(variants), p), properties, GroupBlockItem::new,
				new Item.Properties().component(DataComponents.BLOCK_STATE, GroupBlock.itemState(variants[0])));
	}

	private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
			BlockBehaviour.Properties properties, BiFunction<T, Item.Properties, BlockItem> itemFactory,
			Item.Properties itemProperties) {
		BlockItemId id = BlockItemId.create(PortedMod.id(name), PortedMod.id(name));
		T block = Registry.register(BuiltInRegistries.BLOCK, id.block(), factory.apply(properties.setId(id.block())));
		BlockItem item = itemFactory.apply(block, itemProperties.useBlockDescriptionPrefix().setId(id.item()));
		Registry.register(BuiltInRegistries.ITEM, id.item(), item);
		return block;
	}
}
