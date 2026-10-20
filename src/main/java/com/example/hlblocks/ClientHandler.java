package com.example.hlblocks;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = HLBlocks.MODID, value = Side.CLIENT)
public final class ClientHandler {

    /** Modifier for scroll cycling, rebindable in the controls screen. */
    private static final KeyBinding SCROLL_MODIFIER = new KeyBinding(
        "key." + HLBlocks.MODID + ".cycle",
        KeyConflictContext.IN_GAME,
        Keyboard.KEY_LSHIFT,
        HLBlocks.NAME
    );

    static {
        ClientRegistry.registerKeyBinding(SCROLL_MODIFIER);
    }

    private ClientHandler() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        for (Block block : HLBlocks.SIMPLE_BLOCKS) {
            Item item = Item.getItemFromBlock(block);
            if (item != null) {
                ModelLoader.setCustomModelResourceLocation(item, 0,
                    new ModelResourceLocation(block.getRegistryName(), "inventory"));
            }
        }

        for (BlockGroup group : HLBlocks.GROUP_BLOCKS) {
            Item item = Item.getItemFromBlock(group);
            if (item == null) {
                continue;
            }
            int meta = 0;
            for (Variant variant : group.getVariants()) {
                ModelLoader.setCustomModelResourceLocation(item, meta,
                    new ModelResourceLocation(group.getRegistryName(), BlockGroup.VARIANT + "=" + variant.getName()));
                meta++;
            }
        }
    }

    @SubscribeEvent
    public static void onMouseWheel(MouseEvent event) {
        int scroll = event.getDwheel();
        if (scroll == 0 || !SCROLL_MODIFIER.isKeyDown()) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.player;
        if (player == null || minecraft.currentScreen != null) {
            return;
        }

        EnumHand hand = EnumHand.MAIN_HAND;
        if (!isGroupItem(player.getHeldItem(hand))) {
            hand = EnumHand.OFF_HAND;
        }
        if (!isGroupItem(player.getHeldItem(hand))) {
            return;
        }

        int slot = hand == EnumHand.MAIN_HAND ? player.inventory.currentItem : -1;
        NetworkHandler.sendCycle(hand, scroll > 0 ? 1 : -1, slot);

        if (event.isCancelable()) {
            event.setCanceled(true);
        }
    }

    private static boolean isGroupItem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ItemBlockGroup;
    }
}
