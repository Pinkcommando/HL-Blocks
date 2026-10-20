package com.example.hlblocks;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

/** Item of a {@link BlockGroup}: one metadata value per block state variant. */
public class ItemBlockGroup extends ItemBlock {

    private final BlockGroup group;

    public ItemBlockGroup(BlockGroup block) {
        super(block);
        this.group = block;
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    public BlockGroup getGroupBlock() {
        return this.group;
    }

    public int getVariantCount() {
        return this.group.getVariants().size();
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName() + "." + this.group.getVariants()
            .get(Math.floorMod(stack.getMetadata(), getVariantCount())).getName();
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) {
            return;
        }
        for (int meta = 0; meta < getVariantCount(); meta++) {
            items.add(new ItemStack(this, 1, meta));
        }
    }
}
