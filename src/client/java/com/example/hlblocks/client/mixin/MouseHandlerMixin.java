package com.example.hlblocks.client.mixin;

import com.example.hlblocks.client.CycleControls;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	// Vanilla only gets here with no screen or overlay open and with a player. Fabric's hotbar scroll
	// event comes later, after small scroll amounts have been added up, so it would lose wheel events.
	@Inject(method = "onScroll", cancellable = true, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/ScrollWheelHandler;onMouseScroll(DD)Lorg/joml/Vector2i;"))
	private void hlblocks$cycleVariant(long handle, double xoffset, double yoffset, CallbackInfo ci) {
		// Some systems turn the wheel sideways while Shift is held. Vanilla reads it the same way.
		double direction = yoffset != 0 ? yoffset : -xoffset;

		if (CycleControls.onScroll(this.minecraft.player, direction)) {
			ci.cancel();
		}
	}
}
