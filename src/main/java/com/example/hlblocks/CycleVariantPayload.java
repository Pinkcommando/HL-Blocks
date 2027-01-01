package com.example.hlblocks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

/**
 * Asks the server to move a held group item to another variant.
 *
 * @param hand the hand holding the item
 * @param offset how many variants to move on, negative to move back
 * @param slot the hotbar slot that held the item when the request was made, or -1 for the off hand
 */
public record CycleVariantPayload(InteractionHand hand, int offset, int slot) implements CustomPacketPayload {
	public static final Type<CycleVariantPayload> TYPE = new Type<>(PortedMod.id("cycle_variant"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CycleVariantPayload> CODEC = StreamCodec.composite(
			InteractionHand.STREAM_CODEC, CycleVariantPayload::hand,
			ByteBufCodecs.VAR_INT, CycleVariantPayload::offset,
			ByteBufCodecs.VAR_INT, CycleVariantPayload::slot,
			CycleVariantPayload::new);

	@Override
	public Type<CycleVariantPayload> type() {
		return TYPE;
	}
}
