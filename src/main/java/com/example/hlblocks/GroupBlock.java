package com.example.hlblocks;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

/**
 * One block that holds a group of textures as variants. The variant is part of the block state and is
 * carried by the item in its block state component, which vanilla applies when the block is placed.
 */
public class GroupBlock extends Block {
	public static final String VARIANT = "variant";

	private final List<Variant> variants;
	// A block state property needs two values or more, so a group of one has none.
	private final @Nullable EnumProperty<Variant> property;

	public GroupBlock(List<Variant> variants, BlockBehaviour.Properties properties) {
		// Set before super(), which already asks for the block state definition.
		this.variants = List.copyOf(variants);
		this.property = variants.size() > 1 ? EnumProperty.create(VARIANT, Variant.class, variants) : null;
		super(properties);

		if (property != null) {
			registerDefaultState(defaultBlockState().setValue(property, variants.getFirst()));
		}
	}

	/** The value of the item's block state component for a variant. */
	public static BlockItemStateProperties itemState(Variant variant) {
		return new BlockItemStateProperties(Map.of(VARIANT, variant.getSerializedName()));
	}

	/** One item stack for each variant, in cycling order. */
	public List<ItemStack> variantStacks() {
		return variants.stream().map(variant -> {
			ItemStack stack = new ItemStack(this);
			stack.set(DataComponents.BLOCK_STATE, itemState(variant));
			return stack;
		}).toList();
	}

	/** The variant an item of this group stands for; the first one if the item names none of them. */
	public Variant variantOf(ItemStack stack) {
		String name = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
				.properties().get(VARIANT);

		for (Variant variant : variants) {
			if (variant.getSerializedName().equals(name)) {
				return variant;
			}
		}

		return variants.getFirst();
	}

	/** Changes which variant an item of this group stands for, leaving everything else about it alone. */
	void cycleVariant(ItemStack stack, int offset) {
		if (property == null) {
			return;
		}

		// The offset is reduced first, so that a huge one cannot overflow the sum.
		int index = variants.indexOf(variantOf(stack)) + Math.floorMod(offset, variants.size());
		Variant next = variants.get(index % variants.size());
		stack.update(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY, state -> state.with(property, next));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		if (property != null) {
			builder.add(property);
		}
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		ItemStack stack = super.getCloneItemStack(level, pos, state, includeData);
		stack.set(DataComponents.BLOCK_STATE,
				itemState(property == null ? variants.getFirst() : state.getValue(property)));
		return stack;
	}
}
