package com.example.hlblocks.test;

import com.example.hlblocks.CrateBlock;
import com.example.hlblocks.ModBlocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

public class ServerTests {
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
