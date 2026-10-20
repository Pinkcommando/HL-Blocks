package com.example.hlblocks;

import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class NetworkHandler {

    private static final SimpleNetworkWrapper WRAPPER = new SimpleNetworkWrapper(HLBlocks.MODID);

    private NetworkHandler() {
    }

    public static void init() {
        WRAPPER.registerMessage(CycleHandler.class, CycleMessage.class, 0, Side.SERVER);
    }

    /**
     * Asks the server to move the held item to the next/previous variant. The change has to happen
     * server side so the item stays in sync with the rest of the inventory.
     */
    public static void sendCycle(EnumHand hand, int offset, int slot) {
        WRAPPER.sendToServer(new CycleMessage(hand, offset, slot));
    }
}
