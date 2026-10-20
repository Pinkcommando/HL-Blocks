package com.example.hlblocks;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod(modid = HLBlocks.MODID, name = HLBlocks.NAME, version = HLBlocks.VERSION)
public class HLBlocks {

    public static final String MODID = "hlblocks";
    public static final String NAME = "HL Blocks";
    public static final String VERSION = "1.1";

    /** Blocks that map one texture to one block id. */
    static final List<Block> SIMPLE_BLOCKS = new ArrayList<>();

    /** Blocks that expose the original textures as cycling block states. */
    static final List<BlockGroup> GROUP_BLOCKS = new ArrayList<>();

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        NetworkHandler.init();

        // Standalone blocks.
        registerSimple(new HLSoundBlock(Material.ROCK, SoundType.STONE), "ca1x_con2");
        registerSimple(new HLSoundBlock(Material.IRON, SoundType.METAL), "drkmtlt_flr01");

        // The crate changes its side texture when a second crate is stacked on top of it.
        registerSimple(new BlockCrate(), "crate09");

        // The blast door is a single block whose texture is a 2x2 CTM pattern, so four of them
        // placed in a square form one complete door.
        registerSimple(new HLSoundBlock(Material.IRON, SoundType.METAL), "blastdoor");

        // Grouped blocks: each one cycles through the textures of its group.
        registerGroup(new BlockGroup.Freezer(), "freezer");
        registerGroup(new BlockGroup.Fifties(), "fifties");
        registerGroup(new BlockGroup.Crete(), "crete");
        registerGroup(new BlockGroup.Duct(), "duct");
        registerGroup(new BlockGroup.Lab(), "lab");
        registerGroup(new BlockGroup.Tunnel(), "tunnel");
        registerGroup(new BlockGroup.Generic(), "generic");
    }

    private static void registerSimple(Block block, String name) {
        applyStats(block);
        block.setRegistryName(MODID, name);
        block.setUnlocalizedName(MODID + "." + name);
        block.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);

        ItemBlock item = new ItemBlock(block);
        item.setRegistryName(block.getRegistryName());

        ForgeRegistries.BLOCKS.register(block);
        ForgeRegistries.ITEMS.register(item);
        SIMPLE_BLOCKS.add(block);
    }

    private static void registerGroup(BlockGroup block, String name) {
        applyStats(block);
        block.setRegistryName(MODID, name);
        block.setUnlocalizedName(MODID + "." + name);
        block.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);

        ItemBlockGroup item = new ItemBlockGroup(block);
        item.setRegistryName(block.getRegistryName());

        ForgeRegistries.BLOCKS.register(block);
        ForgeRegistries.ITEMS.register(item);
        GROUP_BLOCKS.add(block);
    }

    private static void applyStats(Block block) {
        boolean metal = block.getDefaultState().getMaterial() == Material.IRON;
        block.setHardness(metal ? 4.0F : 2.0F);
        block.setResistance(metal ? 12.0F : 6.0F);
    }
}
