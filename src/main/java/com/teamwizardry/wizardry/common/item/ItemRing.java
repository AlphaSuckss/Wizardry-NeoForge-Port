package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.api.item.INacreProduct;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;
import java.util.List;

public class ItemRing extends ItemMod implements INacreProduct {
	public ItemRing() {
		super("ring", new Properties(), "ring", "ring_pearl");
	}

	@Override
	public void onUpdate(ItemStack stack, Level world, @Nullable Entity entity, int slot, boolean selected) {
		colorableOnUpdate(stack, world);
	}

	@Override
	public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
		colorableOnEntityItemUpdate(entity);
		return false;
	}

	@Override
	public void getSubItems(List<ItemStack> stacks) {
		stacks.add(new ItemStack(this));
	}
}
