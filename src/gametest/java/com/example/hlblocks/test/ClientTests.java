package com.example.hlblocks.test;

import java.util.Objects;

import com.example.hlblocks.CycleVariantPayload;
import com.example.hlblocks.GroupBlockItem;
import com.example.hlblocks.ModBlocks;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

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
			context.waitTicks(5);

			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("clear @a");
			world.getServer().runCommand("item replace entity @a hotbar.0 with hlblocks:freezer");
			world.getServer().runCommand("item replace entity @a hotbar.1 with hlblocks:duct");
			world.getServer().runCommand("item replace entity @a weapon.offhand with hlblocks:lab");
			context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
			context.waitTicks(10);
			Checks.check("scroll_cycling", () -> scrollChecks(context));

			context.runOnClient(client -> client.gui.setScreen(
					new KeyBindsScreen(null, client.options)));
			context.waitTicks(5);
			context.getInput().setCursorPos(400, 200);
			context.getInput().scroll(-1000);
			context.waitTicks(5);
			Checks.check("controls_screen", () -> context.takeScreenshot("controls_screen"));
			context.runOnClient(client -> client.gui.setScreen(null));
		}
		Checks.finish();
	}

	private static void scrollChecks(ClientGameTestContext context) {
		TestInput input = context.getInput();
		expect(context, 0, "freezerc2", "lab1_c4003");

		input.holdKey(InputConstants.KEY_LSHIFT);
		context.waitTicks(5);
		context.runOnClient(client -> {
			if (!client.player.isShiftKeyDown()) {
				throw new AssertionError("not sneaking");
			}
		});
		scroll(context, 3);
		expect(context, 0, "freezerc3", "lab1_c4003");
		scroll(context, 0.25);
		expect(context, 0, "freezerc2", "lab1_c4003");
		scroll(context, -1);
		expect(context, 0, "freezerc3", "lab1_c4003");

		// Duct in the main hand has priority and nothing to cycle, but still holds the hotbar.
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
		context.waitTicks(3);
		scroll(context, 1);
		expect(context, 1, "duct_wall01", "lab1_c4003");

		// An empty main hand leaves the off hand.
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(4));
		context.waitTicks(3);
		scroll(context, -1);
		expect(context, 4, null, "lab1_flr4c");
		input.releaseKey(InputConstants.KEY_LSHIFT);
		context.waitTicks(3);

		// Without the key the wheel scrolls the hotbar.
		scroll(context, 1);
		expect(context, 3, null, "lab1_flr4c");

		context.runOnClient(client -> rebind(InputConstants.KEY_G));
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
		input.holdKey(InputConstants.KEY_G);
		context.waitTicks(3);
		scroll(context, 1);
		expect(context, 0, "freezerc2", "lab1_flr4c");
		input.releaseKey(InputConstants.KEY_G);
		input.holdKey(InputConstants.KEY_LSHIFT);
		context.waitTicks(3);
		scroll(context, -1);
		expect(context, 1, "duct_wall01", "lab1_flr4c");
		input.releaseKey(InputConstants.KEY_LSHIFT);
		context.runOnClient(client -> rebind(InputConstants.KEY_LSHIFT));
	}

	private static void rebind(int key) {
		KeyMapping.get("key.hlblocks.cycle").setKey(InputConstants.Type.KEYBOARD.getOrCreate(key));
		KeyMapping.resetMapping();
	}

	private static void scroll(ClientGameTestContext context, double amount) {
		context.getInput().scroll(amount);
		context.waitTicks(10);
	}

	private static void expect(ClientGameTestContext context, int slot, String main, String off) {
		context.runOnClient(client -> {
			int selected = client.player.getInventory().getSelectedSlot();
			String heldMain = variant(client.player.getMainHandItem());
			String heldOff = variant(client.player.getOffhandItem());

			if (selected != slot || !Objects.equals(heldMain, main) || !Objects.equals(heldOff, off)) {
				throw new AssertionError("slot " + selected + ", main " + heldMain + ", off " + heldOff);
			}
		});
	}

	private static String variant(ItemStack stack) {
		return stack.getItem() instanceof GroupBlockItem item
				? stack.get(DataComponents.BLOCK_STATE).properties().get("variant") : null;
	}
}
