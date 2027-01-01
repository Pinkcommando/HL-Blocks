package com.example.hlblocks.test;

import com.example.hlblocks.ModBlocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

public class ServerTests {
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
