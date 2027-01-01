package com.example.hlblocks;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** The item of a {@link GroupBlock}, named after the variant it carries. */
public class GroupBlockItem extends BlockItem {
	private final GroupBlock group;

	public GroupBlockItem(GroupBlock group, Properties properties) {
		super(group, properties);
		this.group = group;
	}

	@Override
	public Component getName(ItemStack stack) {
		return Component.translatable(getDescriptionId() + "." + group.variantOf(stack).getSerializedName());
	}
}
