package com.example.hlblocks.client;

import com.example.hlblocks.CycleVariantPayload;
import com.example.hlblocks.GroupBlockItem;
import com.example.hlblocks.PortedMod;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;

/** The key that turns the mouse wheel into a variant selector for a held group item. */
public final class CycleControls {
	private static final KeyMapping CYCLE_KEY = new KeyMapping("key.hlblocks.cycle", InputConstants.Type.KEYBOARD,
			InputConstants.KEY_LSHIFT, KeyMapping.Category.register(PortedMod.id("general")));

	private CycleControls() {
	}

	public static void initialize() {
		KeyMappingHelper.registerKeyMapping(CYCLE_KEY, KeyMappingContext.IN_GAME);
	}

	/**
	 * Handles a wheel event that happens in game, before the hotbar sees it.
	 *
	 * @param direction positive for the next variant, negative for the previous one
	 * @return whether the event was used for cycling, so the hotbar must not scroll
	 */
	public static boolean onScroll(LocalPlayer player, double direction) {
		if (direction == 0 || !CYCLE_KEY.isDown()) {
			return false;
		}

		InteractionHand hand = InteractionHand.MAIN_HAND;

		if (!holdsGroupItem(player, hand)) {
			hand = InteractionHand.OFF_HAND;

			if (!holdsGroupItem(player, hand)) {
				return false;
			}
		}

		int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : -1;
		ClientPlayNetworking.send(new CycleVariantPayload(hand, direction > 0 ? 1 : -1, slot));
		return true;
	}

	private static boolean holdsGroupItem(LocalPlayer player, InteractionHand hand) {
		return player.getItemInHand(hand).getItem() instanceof GroupBlockItem;
	}
}
