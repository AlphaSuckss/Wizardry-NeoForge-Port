package com.teamwizardry.wizardry.lib.features.base.item;

import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.function.BiFunction;

public interface IItemColorProvider {
	@Nullable
	BiFunction<ItemStack, Integer, Integer> getItemColorFunction();
}
