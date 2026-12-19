package com.teamwizardry.wizardry.crafting.irecipies;

import net.minecraft.core.component.DataComponents;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlSwappable;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModRecipes;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.function.Predicate;

public class RecipeUnmountPearl extends SpecialRecipe {
	private static final Predicate<ItemStack> STAFF = stack -> stack.getItem() instanceof IPearlSwappable && ItemMod.getVariant(stack) == 1;

	public RecipeUnmountPearl(CraftingBookCategory category) {
		super(category);
	}

	@Override
	public boolean matches(CraftingInput inv, Level world) {
		return isExactly(inv, STAFF);
	}

	@Override
	public ItemStack assemble(CraftingInput inv, HolderLookup.Provider registries) {
		ItemStack pearl = new ItemStack(ModItems.PEARL_NACRE);
		SpellUtils.copySpell(find(inv, STAFF), pearl);
		return pearl;
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput inv) {
		return remaining(inv, stack -> {
			ItemStack staff = stack.copyWithCount(1);
			SpellUtils.uninfuseSpell(staff);
			// The name goes with the pearl.
			staff.remove(DataComponents.CUSTOM_NAME);
			return ItemMod.setVariant(staff, 0);
		});
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return ModRecipes.UNMOUNT_PEARL;
	}
}
