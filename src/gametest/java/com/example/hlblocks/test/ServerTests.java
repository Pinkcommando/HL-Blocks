package com.example.hlblocks.test;

import com.example.hlblocks.CrateBlock;
import com.example.hlblocks.CycleVariantPayload;
import com.example.hlblocks.GroupBlock;
import com.example.hlblocks.ModBlocks;
import com.example.hlblocks.Variant;
import com.example.hlblocks.VariantCycling;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

public class ServerTests {
	@GameTest
	public void creativeTabAndStats(GameTestHelper helper) {
		CreativeModeTabs.tryRebuildTabContents(helper.getLevel().enabledFeatures(), false,
				helper.getLevel().registryAccess());
		var listed = BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.BUILDING_BLOCKS)
				.getDisplayItems().stream()
				.filter(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("hlblocks"))
				.map(s -> s.getHoverName().getString()).toList();
		helper.assertTrue(listed.size() == 24, "entries: " + listed);
		System.out.println("HL tab: " + listed);

		for (Block block : BuiltInRegistries.BLOCK) {
			if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("hlblocks")) {
				continue;
			}
			boolean metal = block == ModBlocks.DRKMTLT_FLR01 || block == ModBlocks.BLASTDOOR || block == ModBlocks.DUCT;
			BlockState state = block.defaultBlockState();
			helper.assertTrue(state.getDestroySpeed(helper.getLevel(), BlockPos.ZERO) == (metal ? 4.0F : 2.0F), "hardness " + block);
			helper.assertTrue(block.getExplosionResistance() == (metal ? 7.2F : 3.6F), "resistance " + block);
			helper.assertTrue(state.requiresCorrectToolForDrops() == (block != ModBlocks.CRATE09), "tool " + block);
			helper.assertTrue(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state) == (block != ModBlocks.CRATE09),
					"pickaxe " + block);
		}

		helper.assertTrue(helper.getLevel().getServer().getRecipeManager().getRecipes().stream()
				.noneMatch(r -> r.id().identifier().getNamespace().equals("hlblocks")), "no recipes");
		helper.succeed();
	}

	@GameTest
	public void crateStacks(GameTestHelper helper) {
		BlockPos lower = new BlockPos(1, 1, 1);
		helper.setBlock(lower, ModBlocks.CRATE09);
		helper.setBlock(lower.above(), ModBlocks.CRATE09);
		helper.assertTrue(helper.getBlockState(lower).getValue(CrateBlock.BOTTOM), "lower is bottom");
		helper.setBlock(lower.above(), Blocks.STONE);
		helper.assertTrue(!helper.getBlockState(lower).getValue(CrateBlock.BOTTOM), "reverted");
		BlockPos furnacePos = new BlockPos(3, 1, 1);
		helper.setBlock(furnacePos, Blocks.FURNACE);
		FurnaceBlockEntity furnace = helper.getBlockEntity(furnacePos, FurnaceBlockEntity.class);
		furnace.setItem(0, new ItemStack(Items.COBBLESTONE));
		furnace.setItem(1, new ItemStack(ModBlocks.CRATE09));
		helper.runAfterDelay(5, () -> {
			var saved = furnace.saveWithoutMetadata(helper.getLevel().registryAccess());
			helper.assertTrue(saved.toString().contains("lit_total_time:300"), "burn time: " + saved);
			helper.succeed();
		});
	}

	@GameTest
	public void groupsKeepTheirVariant(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		for (GroupBlock block : new GroupBlock[] {ModBlocks.FREEZER, ModBlocks.FIFTIES, ModBlocks.CRETE,
				ModBlocks.DUCT, ModBlocks.LAB, ModBlocks.TUNNEL, ModBlocks.GENERIC}) {
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				helper.setBlock(pos, state);
				ItemStack picked = state.getCloneItemStack(helper.getLevel(), helper.absolutePos(pos), false);
				var drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(pos), null, null,
						new ItemStack(Items.WOODEN_PICKAXE));
				helper.assertTrue(drops.size() == 1 && ItemStack.isSameItemSameComponents(drops.get(0), picked),
						"drop equals pick: " + state);

				helper.setBlock(pos, Blocks.AIR);
				helper.setBlock(pos.below(), Blocks.STONE);
				player.setItemInHand(InteractionHand.MAIN_HAND, picked.copy());
				BlockPos floor = helper.absolutePos(pos.below());
				picked.copy().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
						new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
				helper.assertTrue(helper.getBlockState(pos) == state, "placed " + state + " got " + helper.getBlockState(pos));
				helper.setBlock(pos, Blocks.AIR);
			}
		}

		helper.succeed();
	}

	@GameTest
	public void cycleRequests(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		int slot = player.getInventory().getSelectedSlot();
		ItemStack stack = ModBlocks.LAB.variantStacks().get(0);
		stack.setCount(17);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("kept"));
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.setItemInHand(InteractionHand.OFF_HAND, ModBlocks.FREEZER.variantStacks().get(0));

		// offset, expected variant index afterwards (each applied to the result of the one before)
		int[][] requests = {{1, 1}, {-1, 0}, {-1, 3}, {1, 0}, {0, 0}, {Integer.MAX_VALUE, 3}, {Integer.MIN_VALUE, 3}};
		for (int[] request : requests) {
			VariantCycling.cycle(player, new CycleVariantPayload(InteractionHand.MAIN_HAND, request[0], slot));
			ItemStack held = player.getMainHandItem();
			helper.assertTrue(held == stack && held.getCount() == 17 && held.has(DataComponents.CUSTOM_NAME), "same stack");
			helper.assertTrue(ModBlocks.LAB.variantOf(held).ordinal() == Variant.LAB1_C4003.ordinal() + request[1],
					"offset " + request[0] + " gave " + ModBlocks.LAB.variantOf(held));
		}

		ItemStack before = stack.copy();
		for (int stale : new int[] {-1, slot + 1, Integer.MAX_VALUE}) {
			VariantCycling.cycle(player, new CycleVariantPayload(InteractionHand.MAIN_HAND, 1, stale));
		}
		VariantCycling.cycle(player, new CycleVariantPayload(InteractionHand.OFF_HAND, 1, slot));
		helper.assertTrue(ItemStack.matches(before, stack), "stale main hand");
		helper.assertTrue(ModBlocks.FREEZER.variantOf(player.getOffhandItem()) == Variant.FREEZERC2, "stale off hand");
		VariantCycling.cycle(player, new CycleVariantPayload(InteractionHand.OFF_HAND, 1, -1));
		helper.assertTrue(ModBlocks.FREEZER.variantOf(player.getOffhandItem()) == Variant.FREEZERC3, "off hand");

		for (ItemStack other : new ItemStack[] {ModBlocks.DUCT.variantStacks().get(0), new ItemStack(ModBlocks.CRATE09),
				new ItemStack(Items.STONE), ItemStack.EMPTY}) {
			ItemStack copy = other.copy();
			player.setItemInHand(InteractionHand.MAIN_HAND, other);
			VariantCycling.cycle(player, new CycleVariantPayload(InteractionHand.MAIN_HAND, 1, slot));
			helper.assertTrue(ItemStack.matches(copy, player.getMainHandItem()), "unchanged " + copy);
		}

		helper.succeed();
	}

	@GameTest
	public void plainBlocksDropThemselvesWithPickaxe(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		for (Block block : new Block[] {ModBlocks.CA1X_CON2, ModBlocks.DRKMTLT_FLR01, ModBlocks.BLASTDOOR}) {
			helper.setBlock(pos, block);
			ItemStack pickaxe = new ItemStack(Items.WOODEN_PICKAXE);
			helper.assertTrue(pickaxe.isCorrectToolForDrops(block.defaultBlockState()), "pickaxe tag");
			var drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(pos), null, null, pickaxe);
			helper.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()), "drops itself");
		}
		helper.succeed();
	}
}
