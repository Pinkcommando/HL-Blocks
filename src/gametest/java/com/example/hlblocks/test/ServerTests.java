package com.example.hlblocks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

public class ServerTests {
	@GameTest
	public void placesBlock(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.DIAMOND_BLOCK);
		helper.assertBlockPresent(Blocks.DIAMOND_BLOCK, new BlockPos(1, 1, 1));
		helper.succeed();
	}
}
