package com.teamwizardry.wizardry.crafting.irecipies;

import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModRecipes;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;

public class RecipeManaSyringe extends SpecialRecipe {
	public RecipeManaSyringe(CraftingBookCategory category) {
		super(category);
	}

	@Override
	public boolean matches(CraftingInput inv, Level world) {
		return isExactly(inv, is(ModItems.SYRINGE, 0), stack -> stack.is(ModFluids.MANA.source.getBucket()) || stack.is(ModItems.ORB) && ManaManager.isManaFull(stack));
	}

	@Override
	public ItemStack assemble(CraftingInput inv, HolderLookup.Provider registries) {
		return ItemMod.stack(ModItems.SYRINGE, 1, 1);
	}

	@Override
	public List<Ingredient> getShownIngredients() {
		return List.of(Ingredient.of(ModItems.SYRINGE), Ingredient.of(ModFluids.MANA.source.getBucket()));
	}

	@Override
	public ItemStack getShownResult() {
		return ItemMod.stack(ModItems.SYRINGE, 1, 1);
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return ModRecipes.MANA_SYRINGE;
	}
}
