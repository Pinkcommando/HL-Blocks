package com.example.hlblocks.client;

import net.fabricmc.api.ClientModInitializer;

public class PortedModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CycleControls.initialize();
	}
}
