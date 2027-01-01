package com.example.hlblocks.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

@SuppressWarnings("UnstableApiUsage")
public class ClientTests implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("tp @a 0.5 100 0.5 0 20");
			world.getServer().runCommand("setblock 0 99 0 minecraft:glass");
			world.getServer().runCommand("setblock 2 100 4 hlblocks:ca1x_con2");
			world.getServer().runCommand("setblock 0 100 4 hlblocks:drkmtlt_flr01");
			world.getServer().runCommand("setblock -2 100 4 hlblocks:blastdoor");
			world.getServer().runCommand("item replace entity @a hotbar.0 with hlblocks:ca1x_con2");
			world.getServer().runCommand("item replace entity @a hotbar.1 with hlblocks:drkmtlt_flr01");
			world.getServer().runCommand("item replace entity @a hotbar.2 with hlblocks:blastdoor");
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();
			Checks.check("plain_blocks", () -> context.takeScreenshot("plain_blocks"));
		}
		Checks.finish();
	}
}
