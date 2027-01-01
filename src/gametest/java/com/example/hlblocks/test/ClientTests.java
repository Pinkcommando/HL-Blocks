package com.example.hlblocks.test;

import com.example.hlblocks.CycleVariantPayload;
import com.example.hlblocks.ModBlocks;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.InteractionHand;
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

			world.getServer().runCommand("fill -3 99 2 3 102 5 minecraft:air");
			world.getServer().runCommand("setblock -1 100 3 hlblocks:crate09");
			world.getServer().runCommand("setblock 1 100 3 hlblocks:crate09[bottom=true]");
			world.getServer().runCommand("setblock 1 101 3 hlblocks:crate09");
			world.getServer().runCommand("item replace entity @a hotbar.3 with hlblocks:crate09");
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();
			Checks.check("crates", () -> context.takeScreenshot("crates"));

			world.getServer().runCommand("fill -3 99 2 3 102 5 minecraft:air");
			String[] groups = {"freezer[variant=freezerc2]", "freezer[variant=freezerc3]",
					"fifties[variant=fifties_ceil1]", "crete[variant=crete3_flr04]", "duct",
					"lab[variant=lab1_dr4d]", "tunnel[variant=tnnl_plt1a]", "generic[variant=generic80]"};
			for (int i = 0; i < groups.length; i++) {
				world.getServer().runCommand("setblock " + (i % 4 * 2 - 3) + " " + (99 + i / 4 * 2) + " 4 hlblocks:" + groups[i]);
			}
			String[] items = {"freezer", "freezer[block_state={variant:'freezerc3'}]",
					"fifties[block_state={variant:'fifties_ceil5'}]", "crete", "duct",
					"lab[block_state={variant:'lab1_flr4c'}]", "tunnel", "generic[block_state={variant:'generic015v'}]",
					"lab[block_state={variant:'lab1_dr4d'}]"};
			for (int i = 0; i < items.length; i++) {
				world.getServer().runCommand("item replace entity @a hotbar." + i + " with hlblocks:" + items[i]);
			}
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();
			Checks.check("groups", () -> context.takeScreenshot("groups"));

			// Hotbar slot 0 holds the first freezer variant and is selected.
			context.runOnClient(client -> ClientPlayNetworking.send(
					new CycleVariantPayload(InteractionHand.MAIN_HAND, -1, client.player.getInventory().getSelectedSlot())));
			context.waitTicks(10);
			Checks.check("cycle_packet", () -> context.runOnClient(client -> {
				String name = ModBlocks.FREEZER.variantOf(client.player.getMainHandItem()).getSerializedName();
				if (!name.equals("freezerc3")) {
					throw new AssertionError("client holds " + name);
				}
			}));

			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			context.getInput().scroll(-1000);
			context.waitTicks(10);
			Checks.check("creative_tab", () -> context.takeScreenshot("creative_tab"));
			context.getInput().pressKey(options -> options.keyInventory);
		}
		Checks.finish();
	}
}
