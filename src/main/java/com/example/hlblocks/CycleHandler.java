package com.example.hlblocks;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class CycleHandler implements IMessageHandler<CycleMessage, IMessage> {

    @Override
    public IMessage onMessage(final CycleMessage message, MessageContext ctx) {
        final EntityPlayerMP player = ctx.getServerHandler().player;
        FMLCommonHandler.instance().getMinecraftServerInstance().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                cycle(player, message);
            }
        });
        return null;
    }

    private static void cycle(EntityPlayer player, CycleMessage message) {
        EnumHand hand = message.getHand();

        // Make sure the player is still holding the same item in the same place.
        int heldSlot = hand == EnumHand.OFF_HAND ? -1 : player.inventory.currentItem;
        if (heldSlot != message.getSlot()) {
            return;
        }

        ItemStack held = player.getHeldItem(hand);
        if (held.isEmpty() || !(held.getItem() instanceof ItemBlockGroup)) {
            return;
        }

        ItemBlockGroup item = (ItemBlockGroup) held.getItem();
        int count = item.getVariantCount();
        if (count <= 1) {
            return;
        }
        held.setItemDamage(Math.floorMod(held.getMetadata() + message.getOffset(), count));
    }
}
