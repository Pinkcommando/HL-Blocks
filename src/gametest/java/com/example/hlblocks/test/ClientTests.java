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
			world.getServer().runCommand("gamemode spectator @a");
			world.getServer().runCommand("tp @a -5 99.38 -8.5 0 0");
			context.waitTicks(20);
			// A 2x2x2 cube at negative coordinates shows one door on each of its six sides.
			world.getServer().runCommand("fill -6 100 -6 -5 101 -5 hlblocks:blastdoor");

			view(context, world, "door_north", "-5 99.38 -8.5 0 0");
			view(context, world, "door_south", "-5 99.38 -1.5 180 0");
			view(context, world, "door_west", "-8.5 99.38 -5 -90 0");
			view(context, world, "door_east", "-1.5 99.38 -5 90 0");
			view(context, world, "door_up", "-5 102.88 -5 180 90");
			view(context, world, "door_down", "-5 95.88 -5 180 -90");

			// A wall of four doors across the origin.
			world.getServer().runCommand("fill -2 100 0 1 103 0 hlblocks:blastdoor");
			view(context, world, "door_wall_origin", "0 100.38 -4 0 0");

			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("item replace entity @a hotbar.0 with hlblocks:blastdoor");
			view(context, world, "door_item", "-5 99.38 -8.5 0 0");
		}
		Checks.finish();
	}

	private static void view(ClientGameTestContext context, TestSingleplayerContext world, String name, String position) {
		world.getServer().runCommand("tp @a " + position);
		context.waitTicks(20);
		world.getConnection().waitForChunksRender();
		Checks.check(name, () -> context.takeScreenshot(name));
	}
}
