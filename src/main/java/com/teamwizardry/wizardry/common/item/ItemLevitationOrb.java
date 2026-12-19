package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.lib.features.base.item.IItemColorProvider;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.property.Properties;

import java.awt.Color;
import java.util.function.BiFunction;

/** Slows its holder's fall until it runs out. */
public class ItemLevitationOrb extends ItemMod implements IItemColorProvider {
	public ItemLevitationOrb() {
		super("levitation_orb", new Properties().durability(60));
	}

	/** How full it looks, from 0 to 1. */
	public static float getFill(ItemStack stack) {
		return 1 - (float) stack.getDamageValue() / stack.getMaxDamage();
	}

	@Override
	public BiFunction<ItemStack, Integer, Integer> getItemColorFunction() {
		return (stack, tintIndex) -> tintIndex == 0 ? Color.ORANGE.getRGB() : 0xFFFFFF;
	}
}
