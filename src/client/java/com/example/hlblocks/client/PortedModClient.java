package com.example.hlblocks.client;

import com.example.hlblocks.PortedMod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;

public class PortedModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CustomUnbakedBlockStateModel.register(PortedMod.id("blast_door"), BlastDoorModel.Unbaked.CODEC);
		CycleControls.initialize();
	}
}
