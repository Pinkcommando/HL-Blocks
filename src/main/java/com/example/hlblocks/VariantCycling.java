package com.example.hlblocks;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The server side of changing the variant of a held group item. */
public final class VariantCycling {
	private VariantCycling() {
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(CycleVariantPayload.TYPE, CycleVariantPayload.CODEC);
		// The handler runs on the server thread.
		ServerPlayNetworking.registerGlobalReceiver(CycleVariantPayload.TYPE,
				(payload, context) -> cycle(context.player(), payload));
	}

	/** Applies a request, unless the player no longer holds the item where the request says. */
	public static void cycle(Player player, CycleVariantPayload request) {
		InteractionHand hand = request.hand();
		int heldSlot = hand == InteractionHand.OFF_HAND ? -1 : player.getInventory().getSelectedSlot();

		if (heldSlot != request.slot()) {
			return;
		}

		ItemStack held = player.getItemInHand(hand);

		if (!held.isEmpty() && held.getItem() instanceof GroupBlockItem item) {
			item.cycleVariant(held, request.offset());
		}
	}
}
