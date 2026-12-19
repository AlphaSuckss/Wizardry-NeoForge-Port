package com.teamwizardry.wizardry.crafting.irecipies;

import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlSwappable;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModRecipes;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.function.Predicate;

public class RecipeMountPearl extends SpecialRecipe {
	private static final Predicate<ItemStack> STAFF = stack -> stack.getItem() instanceof IPearlSwappable && ItemMod.getVariant(stack) == 0;
	private static final Predicate<ItemStack> PEARL = stack -> stack.is(ModItems.PEARL_NACRE) && NBTHelper.getBoolean(stack, "infused", false);

	public RecipeMountPearl(CraftingBookCategory category) {
		super(category);
	}

	@Override
	public boolean matches(CraftingInput inv, Level world) {
		return isExactly(inv, STAFF, PEARL);
	}

	@Override
	public ItemStack assemble(CraftingInput inv, HolderLookup.Provider registries) {
		ItemStack staff = find(inv, STAFF).copyWithCount(1);
		SpellUtils.copySpell(find(inv, PEARL), staff);
		return ItemMod.setVariant(staff, 1);
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return ModRecipes.MOUNT_PEARL;
	}
}
